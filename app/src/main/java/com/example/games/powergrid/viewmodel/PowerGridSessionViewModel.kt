package com.example.games.powergrid.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.GuildSoundManager
import com.example.core.missions.MissionEvent
import com.example.core.multiplayer.firebase.FirestoreOnlineRepository
import com.example.core.multiplayer.firebase.OnlineActionEnvelope
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.multiplayer.nearby.NearbyConnectionsManager
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.multiplayer.nearby.NearbySeatReconciler
import com.example.core.multiplayer.nearby.NearbyWirePacket
import com.example.core.profile.PlayerNameUtils
import com.example.core.profile.UserPreferencesStore
import com.example.core.registry.GameCatalog
import com.example.core.registry.GuildPlayMode
import com.example.core.storage.ActiveMatchPersistenceStore
import com.example.core.storage.SavedLocalMatchRecord
import com.example.core.storage.SavedLocalMatchSummary
import com.example.BuildConfig
import com.example.core.theme.PowerGridPalette
import com.example.games.powergrid.data.PowerGridMapCatalog
import com.example.games.powergrid.debug.PowerGridDebug
import com.example.games.powergrid.debug.PowerGridDebugCategory
import com.example.games.powergrid.engine.PowerGridBotAi
import com.example.games.powergrid.engine.PowerGridDisconnectSupport
import com.example.games.powergrid.engine.PowerGridEngine
import com.example.games.powergrid.engine.PowerGridScoring
import com.example.games.powergrid.engine.PowerGridSmartBotEngine
import com.example.games.powergrid.model.PowerGridAction
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridMapPack
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.model.PowerGridSeatConfig
import com.example.games.powergrid.model.PowerGridStateCodec
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

data class PowerGridSeatDraft(
    val id: String,
    val name: String,
    val avatarId: Int,
    val colorHex: Long,
    val isBot: Boolean,
    val botLevel: Int = 2,
)

data class PowerGridMatchCompletion(
    val matchId: String,
    val mode: GuildPlayMode,
    val localPlayerId: String,
    val localPlayerName: String,
    val localAvatarId: Int,
    val winnerName: String,
    val wonMatch: Boolean,
    val localRank: Int,
    val localPowerableCities: Int,
    val localMoney: Int,
    val localCities: Int,
    val mapId: String,
    val modulesUsed: Set<PowerGridModule>,
    val playerCount: Int,
    val onlineRoomCode: String? = null,
)

data class PowerGridUiState(
    val localPlayerId: String = "",
    val localPlayerName: String = "Engineer",
    val localAvatarId: Int = 0,
    val playMode: GuildPlayMode = GuildPlayMode.PASS_AND_PLAY,
    val selectedMapPack: PowerGridMapPack = PowerGridMapPack.BASE,
    val selectedMap: PowerGridMap = PowerGridMap.GERMANY,
    val modules: Set<PowerGridModule> = emptySet(),
    val selectedFabledCardId: String? = null,
    val seats: List<PowerGridSeatDraft> = defaultSeats(),
    val matchState: PowerGridMatchState? = null,
    val handoffPlayerName: String? = null,
    val isBotThinking: Boolean = false,
    val lastError: String? = null,
    val lastMessage: String? = null,
    val nearbyRoster: List<LobbySeat> = emptyList(),
    val nearbyVoiceChatEnabled: Boolean = true,
    val activeOnlineRoomCode: String? = null,
    val activeOnlineHostUid: String? = null,
    val disconnectedRecords: Map<String, PowerGridDisconnectSupport.DisconnectRecord> = emptyMap(),
    val savedLocalMatch: SavedLocalMatchSummary? = null,
    val debugAutoplayRunning: Boolean = false,
    val debugAutoplayStatus: String? = null,
) {
    val isOnline: Boolean get() = playMode == GuildPlayMode.ONLINE
    val isNearby: Boolean get() = playMode == GuildPlayMode.NEARBY_LOCAL
    val isPassAndPlay: Boolean get() = playMode == GuildPlayMode.PASS_AND_PLAY

    companion object {
        val SEAT_COLORS = PowerGridPalette.SEAT_COLOR_HEX
        val BOT_NAMES = listOf("Turbine", "Volta", "Ampere", "Copper", "Ohm")

        fun defaultSeats(): List<PowerGridSeatDraft> = List(3) { index ->
            PowerGridSeatDraft(
                id = "pg_$index",
                name = if (index == 0) "Engineer" else BOT_NAMES[index - 1],
                avatarId = (index * 6) % 30,
                colorHex = SEAT_COLORS[index % SEAT_COLORS.size],
                isBot = index != 0,
                botLevel = 2,
            )
        }
    }
}

/** Power Grid session coordinator across Pass-and-Play, Nearby P2P, and Firestore Online. */
class PowerGridSessionViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = UserPreferencesStore(application)
    private val matchStore = ActiveMatchPersistenceStore(application)
    private val firestoreRepo by lazy { FirestoreOnlineRepository(application) }
    val nearbyManager = NearbyConnectionsManager.shared(application)
    val nearbyState = nearbyManager.state

    private var soundManager: GuildSoundManager? = null
    private var botJob: Job? = null
    private var debugAutoplayJob: Job? = null
    private var persistJob: Job? = null
    private var disconnectTickerJob: Job? = null
    private var onlineActionsJob: Job? = null
    private var onlineHeartbeatJob: Job? = null
    private var onlineWatchdogJob: Job? = null
    private var onlinePublishJob: Job? = null
    private var pendingPublishSnapshot: Pair<PowerGridMatchState, String>? = null
    private var pendingPublishRevision: Int = -1

    private var latestOnlineRoom: OnlineRoomSummary? = null
    private var activeOnlineRoster: List<LobbySeat> = emptyList()
    private val processedOnlineActionIds = mutableSetOf<String>()
    private val onlineMemberLastSeenMs = mutableMapOf<String, Long>()
    private var onlineDisconnectRecords: Map<String, PowerGridDisconnectSupport.DisconnectRecord> = emptyMap()
    private val nearbyEndpointToPlayerId = mutableMapOf<String, String>()
    private val nearbyRawSeats = mutableListOf<LobbySeat>()
    private val humanPlayerIds = mutableSetOf<String>()
    private val completedMatchIds = mutableSetOf<String>()
    private val isStartingOnlineMatch = AtomicBoolean(false)
    private var currentStateRevision = 0

    private val _uiState = MutableStateFlow(PowerGridUiState())
    val uiState: StateFlow<PowerGridUiState> = _uiState.asStateFlow()

    private val _missionEvents = MutableSharedFlow<MissionEvent>(extraBufferCapacity = 8)
    val missionEvents: SharedFlow<MissionEvent> = _missionEvents.asSharedFlow()

    private val _matchCompletions = MutableSharedFlow<PowerGridMatchCompletion>(extraBufferCapacity = 4)
    val matchCompletions: SharedFlow<PowerGridMatchCompletion> = _matchCompletions.asSharedFlow()

    init {
        viewModelScope.launch {
            val localId = prefs.getOrCreateDevicePlayerId()
            val saved = withContext(Dispatchers.IO) {
                matchStore.loadLocalMatchSummary(GameCatalog.POWERGRID_ID)
            }
            val name = runCatching { prefs.displayName.first() }.getOrNull()
            _uiState.update { state ->
                val seats = state.seats.mapIndexed { idx, seat ->
                    if (idx == 0 && !name.isNullOrBlank()) seat.copy(name = name) else seat
                }
                state.copy(
                    localPlayerId = localId,
                    localPlayerName = name?.takeIf { it.isNotBlank() } ?: state.localPlayerName,
                    seats = seats,
                    savedLocalMatch = saved,
                )
            }
        }
        observeNearbyPackets()
        observeNearbyDisconnects()
    }

    fun attachSoundManager(manager: GuildSoundManager) {
        soundManager = manager
    }

    fun syncProfile(name: String, avatarId: Int) {
        _uiState.update { state ->
            if (state.localPlayerName == name && state.localAvatarId == avatarId) return@update state
            val seats = state.seats.mapIndexed { idx, seat ->
                if (idx == 0) seat.copy(name = name, avatarId = avatarId) else seat
            }
            state.copy(localPlayerName = name, localAvatarId = avatarId, seats = seats)
        }
    }

    // -------------------------------------------------------------------------
    // Lobby options
    // -------------------------------------------------------------------------

    fun selectMapPack(pack: PowerGridMapPack) {
        _uiState.update { state ->
            val maps = PowerGridMapCatalog.mapsInPack(pack)
            // Tapping the already-active pack chip must not silently swap the chosen map
            // (Base Game lists USA first, while the illustrated board is Germany).
            val nextMap = state.selectedMap.takeIf { it in maps } ?: maps.firstOrNull() ?: state.selectedMap
            state.copy(selectedMapPack = pack, selectedMap = nextMap, lastError = null)
        }
    }

    fun selectMap(map: PowerGridMap) {
        _uiState.update { state ->
            state.copy(selectedMapPack = map.pack, selectedMap = map, lastError = null)
        }
    }

    fun toggleModule(module: PowerGridModule) {
        _uiState.update { state ->
            val next = state.modules.toMutableSet()
            if (!next.add(module)) next.remove(module)
            state.copy(
                modules = next,
                selectedFabledCardId = if (PowerGridModule.FABLED in next) state.selectedFabledCardId else null,
                lastError = null,
            )
        }
    }

    fun selectAllModules() {
        _uiState.update { it.copy(modules = PowerGridModule.entries.toSet()) }
    }

    fun clearModules() {
        _uiState.update { it.copy(modules = emptySet(), selectedFabledCardId = null) }
    }

    /** Applies the host-published online room options to the local setup state. */
    fun setOnlineOptions(modules: Set<PowerGridModule>, fabledCardId: String?) {
        _uiState.update {
            it.copy(
                modules = modules,
                selectedFabledCardId = fabledCardId?.takeIf { _ -> PowerGridModule.FABLED in modules },
            )
        }
    }

    fun setFabledCardId(id: String?) {
        _uiState.update { state ->
            state.copy(selectedFabledCardId = id?.takeIf { PowerGridModule.FABLED in state.modules })
        }
    }

    fun setNearbyVoiceChatEnabled(enabled: Boolean) {
        _uiState.update { it.copy(nearbyVoiceChatEnabled = enabled) }
        if (nearbyState.value.role == NearbyRole.HOST) {
            nearbyManager.broadcastRoster(
                roster = _uiState.value.nearbyRoster,
                voiceChatEnabled = enabled,
            )
        }
    }

    fun setPlayerCount(count: Int) {
        val safe = count.coerceIn(2, 6)
        _uiState.update { state ->
            val existing = state.seats
            val seats = List(safe) { index ->
                existing.getOrNull(index) ?: PowerGridSeatDraft(
                    id = "pg_$index",
                    name = if (index == 0) state.localPlayerName else PowerGridUiState.BOT_NAMES[(index - 1) % PowerGridUiState.BOT_NAMES.size],
                    avatarId = if (index == 0) state.localAvatarId else (index * 6) % 30,
                    colorHex = PowerGridUiState.SEAT_COLORS[index % PowerGridUiState.SEAT_COLORS.size],
                    isBot = index != 0,
                    botLevel = 2,
                )
            }.mapIndexed { idx, seat ->
                if (idx == 0) seat.copy(isBot = false, name = seat.name.ifBlank { state.localPlayerName }) else seat
            }
            state.copy(seats = seats)
        }
    }

    fun updateSeatName(index: Int, name: String) {
        _uiState.update { state ->
            state.copy(seats = state.seats.mapIndexed { idx, seat -> if (idx == index) seat.copy(name = name.take(18)) else seat })
        }
    }

    fun toggleSeatBot(index: Int) {
        if (index == 0) return
        _uiState.update { state ->
            val seats = state.seats.mapIndexed { idx, seat ->
                if (idx != index) return@mapIndexed seat
                val nextBot = !seat.isBot
                val fallbackName = "Player ${idx + 1}"
                val botName = PowerGridUiState.BOT_NAMES[(idx - 1) % PowerGridUiState.BOT_NAMES.size]
                seat.copy(
                    isBot = nextBot,
                    name = if (nextBot && seat.name.startsWith("Player ")) botName else if (!nextBot && seat.name == botName) fallbackName else seat.name,
                )
            }
            state.copy(seats = seats)
        }
    }

    fun cycleSeatBotDifficulty(index: Int) {
        _uiState.update { state ->
            state.copy(seats = state.seats.mapIndexed { idx, seat ->
                if (idx == index) seat.copy(botLevel = if (seat.botLevel >= 3) 1 else seat.botLevel + 1) else seat
            })
        }
    }

    fun setSeatBotLevel(index: Int, level: Int) {
        if (index == 0) return
        _uiState.update { state ->
            state.copy(seats = state.seats.mapIndexed { idx, seat ->
                if (idx == index) seat.copy(botLevel = level.coerceIn(1, 3)) else seat
            })
        }
    }

    // -------------------------------------------------------------------------
    // Local Pass & Play lifecycle + auto-save
    // -------------------------------------------------------------------------

    fun refreshSavedLocalMatch() {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                matchStore.loadLocalMatchSummary(GameCatalog.POWERGRID_ID)
            }
            _uiState.update { it.copy(savedLocalMatch = saved) }
        }
    }

    fun discardSavedLocalMatch() {
        viewModelScope.launch(Dispatchers.IO) {
            matchStore.clearLocalMatch(GameCatalog.POWERGRID_ID)
        }
        _uiState.update { it.copy(savedLocalMatch = null) }
    }

    fun resumeSavedLocalMatch(): Boolean {
        val record = matchStore.loadLocalMatch(GameCatalog.POWERGRID_ID) ?: return false
        val decoded = PowerGridStateCodec.decodeEnvelope(record.stateJson) ?: run {
            matchStore.clearLocalMatch(GameCatalog.POWERGRID_ID)
            return false
        }
        if (decoded.state.phase == PowerGridPhase.GAME_OVER) {
            matchStore.clearLocalMatch(GameCatalog.POWERGRID_ID)
            return false
        }
        detachOnlineRuntime()
        botJob?.cancel()
        debugAutoplayJob?.cancel()
        currentStateRevision = decoded.revision
        humanPlayerIds.clear()
        humanPlayerIds.addAll(decoded.state.players.filter { !it.isBot }.map { it.id })
        val restoredSeats = decoded.state.players
            .filterNot { it.id == "powergrid_robot" }
            .map { player ->
                PowerGridSeatDraft(
                    id = player.id,
                    name = player.name,
                    avatarId = player.avatarId,
                    colorHex = player.colorHex,
                    isBot = player.isBot,
                    botLevel = player.botLevel,
                )
            }
        val firstActorId = PowerGridBotAi.currentActorId(decoded.state)
        val firstActor = firstActorId?.let { decoded.state.playerById(it) }
        val humanCount = decoded.state.players.count { !it.isBot }
        val resumeHandoff = if (humanCount > 1 && firstActor != null && !firstActor.isBot) firstActor.name else null
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.PASS_AND_PLAY,
                matchState = decoded.state,
                handoffPlayerName = resumeHandoff,
                isBotThinking = false,
                lastError = null,
                lastMessage = null,
                disconnectedRecords = emptyMap(),
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                selectedMap = decoded.state.map,
                selectedMapPack = decoded.state.map.pack,
                modules = decoded.state.modules,
                selectedFabledCardId = decoded.state.fabledCardId?.takeIf { PowerGridModule.FABLED in decoded.state.modules },
                seats = if (restoredSeats.isNotEmpty()) restoredSeats else it.seats,
            )
        }
        scheduleBotTurnsIfNeeded()
        return true
    }

    fun startMatch() = startPassAndPlayMatch()

    fun startPassAndPlayMatch() {
        botJob?.cancel()
        debugAutoplayJob?.cancel()
        detachOnlineRuntime()
        if (nearbyState.value.role == NearbyRole.HOST) nearbyManager.updateHostMatchStatus(false)
        if (nearbyState.value.role != NearbyRole.IDLE) nearbyManager.stopAll()
        val state = _uiState.value
        val deduped = PlayerNameUtils.deduplicateNames(
            items = state.seats,
            nameSelector = { it.name },
            fallbackPrefix = "Engineer",
            updater = { seat, unique -> seat.copy(name = unique) },
        )
        val configs = deduped.mapIndexed { idx, seat ->
            PowerGridSeatConfig(
                id = seat.id.ifBlank { "pg_$idx" },
                name = seat.name.ifBlank { "Player ${idx + 1}" },
                avatarId = seat.avatarId,
                colorHex = seat.colorHex,
                isBot = seat.isBot,
                botLevel = seat.botLevel,
            )
        }
        val match = PowerGridEngine.createMatch(
            matchId = UUID.randomUUID().toString(),
            seed = System.currentTimeMillis() xor matchIdHash(UUID.randomUUID().toString()),
            map = state.selectedMap,
            modules = state.modules,
            seats = configs,
            fabledCardId = state.selectedFabledCardId,
        )
        currentStateRevision = 0
        humanPlayerIds.clear()
        humanPlayerIds.addAll(match.players.filter { !it.isBot }.map { it.id })
        val firstActorId = PowerGridBotAi.currentActorId(match)
        val firstActor = firstActorId?.let { match.playerById(it) }
        val humanCount = match.players.count { !it.isBot }
        val firstHumanId = match.players.firstOrNull { !it.isBot }?.id
        val startHandoff = if (
            humanCount > 1 && firstActor != null && !firstActor.isBot && firstActor.id != firstHumanId
        ) {
            firstActor.name
        } else {
            null
        }
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.PASS_AND_PLAY,
                matchState = match,
                handoffPlayerName = startHandoff,
                isBotThinking = false,
                debugAutoplayRunning = false,
                debugAutoplayStatus = null,
                lastError = null,
                lastMessage = null,
                nearbyRoster = emptyList(),
                disconnectedRecords = emptyMap(),
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
            )
        }
        PowerGridDebug.log(
            PowerGridDebugCategory.ENGINE,
            "startPassAndPlay map=${match.map.id} players=${match.players.size} modules=${match.modules.joinToString(",")}",
            PowerGridDebug.stateSummary(match),
        )
        persistLocalMatch(match)
        scheduleBotTurnsIfNeeded()
    }

    private fun matchIdHash(raw: String): Long = raw.hashCode().toLong() * 2_654_435_761L

    fun leaveMatch(clearSavedLocal: Boolean = false) {
        botJob?.cancel()
        debugAutoplayJob?.cancel()
        disconnectTickerJob?.cancel()
        disconnectTickerJob = null
        if (_uiState.value.isNearby) {
            nearbyManager.updateHostMatchStatus(false)
            nearbyManager.stopAll()
            nearbyRawSeats.clear()
            nearbyEndpointToPlayerId.clear()
        }
        val roomToDisconnect = latestOnlineRoom?.takeIf { room ->
            _uiState.value.isOnline && currentUid()?.let { it != room.hostUid } == true
        }
        detachOnlineRuntime()
        if (roomToDisconnect != null) {
            viewModelScope.launch {
                firestoreRepo.submitRawRoomAction(
                    room = roomToDisconnect,
                    actionType = "POWERGRID_DISCONNECT",
                    payloadMap = mapOf("ts" to System.currentTimeMillis()),
                )
            }
        }
        if (clearSavedLocal) {
            viewModelScope.launch(Dispatchers.IO) { matchStore.clearLocalMatch(GameCatalog.POWERGRID_ID) }
        }
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.PASS_AND_PLAY,
                matchState = null,
                handoffPlayerName = null,
                isBotThinking = false,
                debugAutoplayRunning = false,
                debugAutoplayStatus = null,
                lastError = null,
                lastMessage = null,
                nearbyRoster = emptyList(),
                disconnectedRecords = emptyMap(),
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
            )
        }
    }

    private fun persistLocalMatch(state: PowerGridMatchState) {
        if (state.phase == PowerGridPhase.GAME_OVER) {
            persistJob?.cancel()
            viewModelScope.launch(Dispatchers.IO) { matchStore.clearLocalMatch(GameCatalog.POWERGRID_ID) }
            _uiState.update { it.copy(savedLocalMatch = null) }
            return
        }
        val json = PowerGridStateCodec.encodeState(state, currentStateRevision)
        val summary = ActiveMatchPersistenceStore.buildPowerGridSummary(
            state = state,
            viewingPlayerId = state.players.firstOrNull { !it.isBot }?.id,
        )
        persistJob?.cancel()
        persistJob = viewModelScope.launch(Dispatchers.IO) {
            matchStore.saveLocalMatch(SavedLocalMatchRecord(summary = summary, stateJson = json))
        }
        _uiState.update { it.copy(savedLocalMatch = summary) }
    }

    // -------------------------------------------------------------------------
    // Authoritative actions & bot pacing
    // -------------------------------------------------------------------------

    fun performAction(action: PowerGridAction) {
        val ui = _uiState.value
        val current = ui.matchState ?: return
        if (current.phase == PowerGridPhase.GAME_OVER) return
        if (ui.handoffPlayerName != null) return
        if (!canLocalUserControl(ui, current, action.playerId)) return
        if (isAuthoritative(ui)) {
            applyAuthoritativeAction(action)
        } else {
            submitRemoteAction(action, ui)
        }
    }

    private fun canLocalUserControl(ui: PowerGridUiState, state: PowerGridMatchState, playerId: String): Boolean {
        val player = state.playerById(playerId) ?: return false
        if (player.isBot) return false
        return when (ui.playMode) {
            GuildPlayMode.PASS_AND_PLAY -> true
            GuildPlayMode.NEARBY_LOCAL -> playerId == ui.localPlayerId
            GuildPlayMode.ONLINE -> playerId == currentUid() || playerId == ui.localPlayerId
        }
    }

    private fun isAuthoritative(ui: PowerGridUiState): Boolean = when (ui.playMode) {
        GuildPlayMode.PASS_AND_PLAY -> true
        GuildPlayMode.NEARBY_LOCAL -> nearbyState.value.role == NearbyRole.HOST
        GuildPlayMode.ONLINE -> {
            val uid = currentUid()
            uid != null && latestOnlineRoom?.hostUid == uid && latestOnlineRoom?.roomCode == ui.activeOnlineRoomCode
        }
    }

    private fun submitRemoteAction(action: PowerGridAction, ui: PowerGridUiState) {
        val actionJson = PowerGridStateCodec.encodeAction(action)
        when (ui.playMode) {
            GuildPlayMode.NEARBY_LOCAL -> {
                if (nearbyState.value.role != NearbyRole.GUEST) return
                nearbyManager.sendGameActionJsonToHost(GameCatalog.POWERGRID_ID, actionJson)
            }
            GuildPlayMode.ONLINE -> {
                val room = latestOnlineRoom ?: return
                viewModelScope.launch {
                    firestoreRepo.submitRawRoomAction(
                        room = room,
                        actionType = "POWERGRID_ACTION",
                        payloadMap = mapOf("actionJson" to actionJson),
                    ).onFailure { err -> postError(err.message ?: "Failed to send Power Grid action.") }
                }
            }
            GuildPlayMode.PASS_AND_PLAY -> Unit
        }
    }

    private fun applyAuthoritativeAction(action: PowerGridAction, senderId: String? = null) {
        val current = _uiState.value.matchState ?: return
        if (current.phase == PowerGridPhase.GAME_OVER) return
        val actorId = PowerGridBotAi.currentActorId(current)
        if (senderId != null && actorId != senderId) return
        val result = PowerGridEngine.applyAction(current, action)
        PowerGridDebug.logAction(
            stateBefore = current,
            action = action,
            result = result,
            source = if (senderId == null) "human" else "remote:$senderId",
        )
        if (!result.ok) {
            if (senderId == null) postError(result.error ?: "Invalid action.")
            return
        }
        commitAuthoritativeState(result.state, _uiState.value, result.message, scheduleBots = true)
    }

    private fun commitAuthoritativeState(
        next: PowerGridMatchState,
        prevUi: PowerGridUiState,
        message: String?,
        scheduleBots: Boolean = true,
    ) {
        currentStateRevision += 1
        val prevActor = prevUi.matchState?.let { PowerGridBotAi.currentActorId(it) }
        val nextActor = PowerGridBotAi.currentActorId(next)
        val nextPlayer = nextActor?.let { next.playerById(it) }
        val humanCount = next.players.count { !it.isBot }
        val shouldHandoff = prevUi.isPassAndPlay &&
            humanCount > 1 &&
            next.phase != PowerGridPhase.GAME_OVER &&
            nextPlayer != null && !nextPlayer.isBot && nextActor != prevActor
        _uiState.update {
            it.copy(
                matchState = next,
                handoffPlayerName = if (shouldHandoff) nextPlayer?.name else null,
                isBotThinking = false,
                lastError = null,
                lastMessage = message?.ifBlank { null } ?: it.lastMessage,
            )
        }
        if (prevUi.isPassAndPlay) persistLocalMatch(next)
        if (prevUi.isNearby && nearbyState.value.role == NearbyRole.HOST) {
            broadcastRedactedNearbyState(next, voiceChatEnabled = prevUi.nearbyVoiceChatEnabled)
        }
        if (prevUi.isOnline && latestOnlineRoom != null) {
            publishOnlineState(next, latestOnlineRoom!!.roomCode)
        }
        if (next.phase == PowerGridPhase.GAME_OVER) {
            emitMatchCompletion(next, prevUi)
        } else if (scheduleBots) {
            scheduleBotTurnsIfNeeded()
        }
    }

    private fun scheduleBotTurnsIfNeeded() {
        botJob?.cancel()
        val ui = _uiState.value
        if (!isAuthoritative(ui)) {
            if (ui.isBotThinking) _uiState.update { it.copy(isBotThinking = false) }
            return
        }
        val snapshot = ui.matchState
        val actor = snapshot?.let { PowerGridBotAi.currentActorId(it) }?.let { snapshot.playerById(it) }
        if (snapshot == null || snapshot.phase == PowerGridPhase.GAME_OVER || actor == null || !actor.isBot) {
            if (ui.isBotThinking) _uiState.update { it.copy(isBotThinking = false) }
            return
        }
        botJob = viewModelScope.launch {
            var burstCount = 0
            while (burstCount < MAX_BOT_BURST_ACTIONS) {
                burstCount++
                val latest = _uiState.value.matchState ?: break
                if (latest.phase == PowerGridPhase.GAME_OVER) break
                val actorId = PowerGridBotAi.currentActorId(latest) ?: break
                val actor = latest.playerById(actorId) ?: break
                if (!actor.isBot) break
                _uiState.update { it.copy(isBotThinking = true) }
                delay(450L)
                val turnState = _uiState.value.matchState ?: break
                if (turnState.phase == PowerGridPhase.GAME_OVER) break
                val liveActorId = PowerGridBotAi.currentActorId(turnState) ?: break
                val liveActor = turnState.playerById(liveActorId) ?: break
                if (!liveActor.isBot) break
                var chosenAction = PowerGridSmartBotEngine.chooseAction(turnState)
                var result = chosenAction?.let { PowerGridEngine.applyAction(turnState, it) }
                if (result == null || !result.ok) {
                    val fallback = safeFallbackBotAction(turnState, liveActor)
                    if (fallback != null) {
                        chosenAction = fallback
                        result = PowerGridEngine.applyAction(turnState, fallback)
                    }
                    if (result == null || !result.ok) {
                        if (chosenAction != null && result != null) {
                            PowerGridDebug.logAction(turnState, chosenAction, result, "bot_error")
                        }
                        postError(result?.error ?: "Bot action rejected.")
                        break
                    }
                }
                if (chosenAction != null) {
                    PowerGridDebug.logAction(turnState, chosenAction, result, "bot")
                }
                commitAuthoritativeState(result.state, _uiState.value, result.message, scheduleBots = false)
                if (result.state.phase == PowerGridPhase.GAME_OVER) break
            }
            val afterState = _uiState.value.matchState
            val nextActor = afterState?.let { PowerGridBotAi.currentActorId(it) }?.let { afterState.playerById(it) }
            if (burstCount >= MAX_BOT_BURST_ACTIONS &&
                afterState != null &&
                afterState.phase != PowerGridPhase.GAME_OVER &&
                nextActor?.isBot == true
            ) {
                botJob = null
                scheduleBotTurnsIfNeeded()
                return@launch
            }
            if (afterState?.phase != PowerGridPhase.GAME_OVER) {
                _uiState.update { it.copy(isBotThinking = false) }
            }
        }
    }

    internal fun safeFallbackBotAction(
        state: PowerGridMatchState,
        actor: com.example.games.powergrid.model.PowerGridPlayer,
    ): PowerGridAction? = computeSafeFallbackBotAction(state, actor)

    fun clearFeedback() {
        _uiState.update { it.copy(lastError = null, lastMessage = null) }
    }

    /** Loads a deterministic state for Robolectric screenshots and emulator design review. */
    fun debugLoadState(state: PowerGridMatchState) {
        botJob?.cancel()
        debugAutoplayJob?.cancel()
        detachOnlineRuntime()
        currentStateRevision = 0
        humanPlayerIds.clear()
        humanPlayerIds.addAll(state.players.filter { !it.isBot }.map { it.id })
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.PASS_AND_PLAY,
                localPlayerId = state.players.firstOrNull { !it.isBot }?.id ?: it.localPlayerId,
                matchState = state,
                handoffPlayerName = null,
                isBotThinking = false,
                debugAutoplayRunning = false,
                debugAutoplayStatus = null,
                lastError = null,
                lastMessage = null,
                selectedMap = state.map,
                selectedMapPack = state.map.pack,
                modules = state.modules,
                selectedFabledCardId = state.fabledCardId?.takeIf { PowerGridModule.FABLED in state.modules },
                disconnectedRecords = emptyMap(),
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
            )
        }
        PowerGridDebug.log(
            PowerGridDebugCategory.SCENARIO,
            "debugLoadState map=${state.map.id} R${state.round} S${state.step} ${state.phase.name}",
            PowerGridDebug.stateSummary(state),
        )
        PowerGridDebug.checkInvariants(state, "debugLoadState")
    }

    /** Runs invariant validation against the live Power Grid match state. */
    fun debugCheckInvariants(): List<String> {
        if (!BuildConfig.DEBUG) return emptyList()
        val state = _uiState.value.matchState ?: return emptyList()
        return PowerGridDebug.checkInvariants(state, "manual")
    }

    /** Stops any running debug autoplay coroutine. */
    fun stopDebugAutoplay() {
        debugAutoplayJob?.cancel()
        debugAutoplayJob = null
        _uiState.update { it.copy(debugAutoplayRunning = false, debugAutoplayStatus = null) }
    }

    /** Executes exactly one smart-bot action (for human or bot seat) in debug mode. */
    fun debugStepSingleAction() {
        if (!BuildConfig.DEBUG) return
        stopDebugAutoplay()
        botJob?.cancel()
        val executed = executeSingleDebugBotAction()
        if (!executed) {
            _uiState.update { it.copy(debugAutoplayStatus = "No further actions available") }
        }
    }

    /** Autoplays smart-bot decisions until the current Power Grid phase finishes. */
    fun debugAdvancePhase() {
        if (!BuildConfig.DEBUG) return
        val initial = _uiState.value.matchState ?: return
        if (initial.phase == PowerGridPhase.GAME_OVER) return
        val startPhase = initial.phase
        launchDebugAutoplay(
            label = "Advancing past ${startPhase.name}…",
            maxSteps = 90,
            stopPredicate = { st -> st.phase != startPhase || st.phase == PowerGridPhase.GAME_OVER },
        )
    }

    /** Autoplays smart-bot decisions until the next round begins (or game over). */
    fun debugAdvanceRound() {
        if (!BuildConfig.DEBUG) return
        val initial = _uiState.value.matchState ?: return
        if (initial.phase == PowerGridPhase.GAME_OVER) return
        val startRound = initial.round
        launchDebugAutoplay(
            label = "Advancing through Round $startRound…",
            maxSteps = 220,
            stopPredicate = { st -> st.round > startRound || st.phase == PowerGridPhase.GAME_OVER },
        )
    }

    /** Plays the current match from its current state all the way to GAME_OVER with debug invariants enabled. */
    fun debugRunFullMatchToFinish() {
        if (!BuildConfig.DEBUG) return
        val initial = _uiState.value.matchState ?: return
        if (initial.phase == PowerGridPhase.GAME_OVER) return
        PowerGridDebug.setEnabled(true)
        PowerGridDebug.log(
            PowerGridDebugCategory.BOT,
            "Starting full debug playthrough on ${initial.map.id} from R${initial.round} S${initial.step}",
            PowerGridDebug.stateSummary(initial),
        )
        launchDebugAutoplay(
            label = "Playing ${initial.map.titleEn} to finish…",
            maxSteps = 2000,
            stopPredicate = { st -> st.phase == PowerGridPhase.GAME_OVER },
        )
    }

    private fun launchDebugAutoplay(
        label: String,
        maxSteps: Int,
        stopPredicate: (PowerGridMatchState) -> Boolean,
    ) {
        debugAutoplayJob?.cancel()
        botJob?.cancel()
        _uiState.update {
            it.copy(
                handoffPlayerName = null,
                isBotThinking = false,
                debugAutoplayRunning = true,
                debugAutoplayStatus = label,
            )
        }
        debugAutoplayJob = viewModelScope.launch {
            var steps = 0
            var lastCheckedRound = _uiState.value.matchState?.round ?: 1
            try {
                while (steps < maxSteps) {
                    val cur = _uiState.value.matchState ?: break
                    if (cur.phase == PowerGridPhase.GAME_OVER) break
                    if (steps > 0 && stopPredicate(cur)) break
                    val ok = executeSingleDebugBotAction()
                    if (!ok) break
                    steps++
                    val after = _uiState.value.matchState ?: break
                    if (after.round != lastCheckedRound || after.phase == PowerGridPhase.GAME_OVER) {
                        lastCheckedRound = after.round
                        PowerGridDebug.checkInvariants(after, "autoplay_R${after.round}_S${after.step}")
                    }
                    if (steps % 8 == 0 || after.phase == PowerGridPhase.GAME_OVER) {
                        _uiState.update {
                            it.copy(
                                debugAutoplayStatus = "R${after.round} S${after.step} ${after.phase.name} · $steps actions",
                            )
                        }
                        delay(12L)
                    }
                    if (stopPredicate(after)) break
                }
                val finalState = _uiState.value.matchState
                val summary = if (finalState != null) {
                    if (finalState.phase == PowerGridPhase.GAME_OVER) {
                        val winner = finalState.finalScores.firstOrNull()?.playerName ?: "Winner"
                        "Finished in R${finalState.round} ($steps actions) · Winner: $winner"
                    } else {
                        "Reached R${finalState.round} S${finalState.step} ${finalState.phase.name} ($steps actions)"
                    }
                } else {
                    "Autoplay stopped"
                }
                PowerGridDebug.log(
                    PowerGridDebugCategory.BOT,
                    summary,
                    finalState?.let { PowerGridDebug.stateSummary(it) }.orEmpty(),
                )
                _uiState.update {
                    it.copy(
                        debugAutoplayRunning = false,
                        debugAutoplayStatus = summary,
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                PowerGridDebug.reportIssue("AUTOPLAY_EXCEPTION", "Autoplay exception: ${t.message}")
                _uiState.update {
                    it.copy(
                        debugAutoplayRunning = false,
                        debugAutoplayStatus = "Autoplay error: ${t.message}",
                    )
                }
            }
        }
    }

    private fun executeSingleDebugBotAction(): Boolean {
        val current = _uiState.value.matchState ?: return false
        if (current.phase == PowerGridPhase.GAME_OVER) return false
        val actorId = PowerGridBotAi.currentActorId(current) ?: return false
        val actor = current.playerById(actorId) ?: return false
        var action = PowerGridSmartBotEngine.chooseAction(current)
        var result = action?.let { PowerGridEngine.applyAction(current, it) }
        if (result == null || !result.ok) {
            val fallback = safeFallbackBotAction(current, actor)
            if (fallback != null) {
                action = fallback
                result = PowerGridEngine.applyAction(current, fallback)
            }
        }
        if (action == null || result == null || !result.ok) {
            if (action != null && result != null) {
                PowerGridDebug.logAction(current, action, result, "debug_autoplay_error")
            }
            postError(result?.error ?: "Debug autoplay could not find legal move.")
            return false
        }
        PowerGridDebug.logAction(current, action, result, "debug_autoplay")
        commitAuthoritativeState(result.state, _uiState.value, result.message, scheduleBots = false)
        return true
    }

    fun dismissHandoff() {
        _uiState.update { it.copy(handoffPlayerName = null) }
    }

    private fun emitMatchCompletion(state: PowerGridMatchState, ui: PowerGridUiState) {
        if (!completedMatchIds.add(state.matchId)) return
        val scores = if (state.finalScores.isNotEmpty()) state.finalScores else PowerGridScoring.finalScores(state)
        val localPlayer = when (ui.playMode) {
            GuildPlayMode.PASS_AND_PLAY -> state.players.firstOrNull { !it.isBot } ?: state.players.firstOrNull()
            else -> state.playerById(ui.localPlayerId) ?: state.players.firstOrNull { !it.isBot } ?: state.players.firstOrNull()
        } ?: return
        val champions = scores.filter { it.rank == 1 }
        val localScore = scores.firstOrNull { it.playerId == localPlayer.id }
        val localRank = localScore?.rank ?: (scores.indexOfFirst { it.playerId == localPlayer.id } + 1).coerceAtLeast(1)
        val won = localScore?.rank == 1
        val winnerLabel = champions.joinToString(" & ") { it.playerName }.ifBlank { localPlayer.name }
        _matchCompletions.tryEmit(
            PowerGridMatchCompletion(
                matchId = state.matchId,
                mode = ui.playMode,
                localPlayerId = localPlayer.id,
                localPlayerName = localPlayer.name,
                localAvatarId = localPlayer.avatarId,
                winnerName = winnerLabel,
                wonMatch = won,
                localRank = localRank,
                localPowerableCities = localScore?.powerableCities ?: 0,
                localMoney = localScore?.money ?: localPlayer.money,
                localCities = localPlayer.cityCount,
                mapId = state.map.id,
                modulesUsed = state.modules,
                playerCount = state.players.size,
                onlineRoomCode = ui.activeOnlineRoomCode,
            ),
        )
        _missionEvents.tryEmit(
            MissionEvent.MatchFinished(
                gameId = GameCatalog.POWERGRID_ID,
                won = won,
                completedMonopolies = localPlayer.cityCount,
            ),
        )
    }

    // -------------------------------------------------------------------------
    // Online Cloud Rooms (Firestore)
    // -------------------------------------------------------------------------

    fun syncOnlineRoom(room: OnlineRoomSummary?) {
        if (room == null || room.gameId != GameCatalog.POWERGRID_ID) {
            if (_uiState.value.isOnline) {
                val hadLiveMatch = _uiState.value.matchState?.phase != PowerGridPhase.GAME_OVER
                detachOnlineRuntime()
                _uiState.update {
                    it.copy(
                        playMode = GuildPlayMode.PASS_AND_PLAY,
                        matchState = null,
                        activeOnlineRoomCode = null,
                        activeOnlineHostUid = null,
                        disconnectedRecords = emptyMap(),
                        isBotThinking = false,
                        lastError = if (hadLiveMatch && it.matchState != null) {
                            "The online room was closed."
                        } else {
                            it.lastError
                        },
                    )
                }
            }
            return
        }
        attachToOnlineRoom(room)
    }

    fun onAppForegrounded() {
        refreshSavedLocalMatch()
        val room = latestOnlineRoom
        val uid = currentUid()
        if (room != null && _uiState.value.isOnline) {
            attachToOnlineRoom(room)
            if (uid != null && room.status == "IN_PROGRESS" && room.hostUid != uid) reclaimLocalOnlineSeat()
        }
    }

    /** Pauses guest heartbeats and notifies the host so the 90-second DisconnectGraceCore window starts. */
    fun onAppBackgrounded() {
        val ui = _uiState.value
        if (!ui.isOnline) return
        val room = latestOnlineRoom ?: return
        val uid = currentUid() ?: return
        if (room.hostUid == uid) return
        onlineHeartbeatJob?.cancel()
        onlineHeartbeatJob = null
        viewModelScope.launch {
            firestoreRepo.submitRawRoomAction(
                room = room,
                actionType = "POWERGRID_DISCONNECT",
                payloadMap = mapOf("ts" to System.currentTimeMillis()),
            )
        }
    }

    fun attachToOnlineRoom(room: OnlineRoomSummary) {
        val uid = currentUid()
        val previousRoomCode = latestOnlineRoom?.roomCode
        if (previousRoomCode != null && previousRoomCode != room.roomCode) {
            processedOnlineActionIds.clear()
            onlineMemberLastSeenMs.clear()
            onlineDisconnectRecords = emptyMap()
        }
        latestOnlineRoom = room
        activeOnlineRoster = room.roster
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.ONLINE,
                localPlayerId = uid ?: it.localPlayerId,
                activeOnlineRoomCode = room.roomCode,
                activeOnlineHostUid = room.hostUid,
            )
        }
        if (room.status == "LOBBY") {
            ensureOnlineHostRuntime(room, uid)
            return
        }
        val decoded = PowerGridStateCodec.fromFirestoreBoardState(room.rawBoardState)
        if (room.status == "FINISHED" &&
            (decoded == null || decoded.state.phase != PowerGridPhase.GAME_OVER)
        ) {
            // Host terminated the room mid-match without publishing a terminal GAME_OVER state.
            val hadLiveMatch = _uiState.value.matchState?.phase != PowerGridPhase.GAME_OVER
            detachOnlineRuntime()
            _uiState.update {
                it.copy(
                    playMode = GuildPlayMode.PASS_AND_PLAY,
                    matchState = null,
                    activeOnlineRoomCode = null,
                    activeOnlineHostUid = null,
                    disconnectedRecords = emptyMap(),
                    isBotThinking = false,
                    lastError = if (hadLiveMatch && it.matchState != null) "The host ended the online match." else it.lastError,
                )
            }
            return
        }
        if (decoded == null) {
            ensureOnlineHostRuntime(room, uid)
            return
        }
        val decodedIsRedacted = PowerGridStateCodec.isRedactedState(decoded.state) ||
            room.rawBoardState["publicRedacted"] == true
        if (uid != null && uid == room.hostUid && room.status == "IN_PROGRESS" && decodedIsRedacted) {
            // A host must never become authoritative from the public redacted board (its deck IDs are
            // placeholders); wait for the observer to hydrate the full privateSeat payload first.
            val currentFull = _uiState.value.matchState
            val hasAuthoritativeFull = currentFull != null &&
                currentFull.matchId == decoded.state.matchId &&
                !PowerGridStateCodec.isRedactedState(currentFull) &&
                currentStateRevision >= decoded.revision
            if (!hasAuthoritativeFull) return
        }
        val current = _uiState.value.matchState
        val upgradesRedactedToFull = current != null &&
            decoded.revision >= currentStateRevision &&
            PowerGridStateCodec.isRedactedState(current) &&
            !PowerGridStateCodec.isRedactedState(decoded.state)
        if (current != null && current.matchId == decoded.state.matchId &&
            decoded.revision <= currentStateRevision && !upgradesRedactedToFull
        ) {
            ensureOnlineHostRuntime(room, uid)
            return
        }
        currentStateRevision = decoded.revision
        humanPlayerIds.clear()
        // Room members stay human-eligible even if a bot currently pilots their seat after a
        // disconnect takeover, so a host restart can still restore their reclaimed seat.
        humanPlayerIds.addAll(decoded.state.players.filter { !it.isBot || it.id in room.memberUids }.map { it.id })
        if (uid != null && room.hostUid == uid && room.status == "IN_PROGRESS") {
            val nowMs = System.currentTimeMillis()
            decoded.state.players
                .filter { !it.isBot && it.id != uid && it.id !in onlineMemberLastSeenMs }
                .forEach { onlineMemberLastSeenMs[it.id] = nowMs }
        }
        val localSeat = decoded.state.players.firstOrNull { it.id == uid || it.id == _uiState.value.localPlayerId }?.id
            ?: decoded.state.players.firstOrNull { !it.isBot }?.id
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.ONLINE,
                localPlayerId = localSeat ?: it.localPlayerId,
                matchState = decoded.state,
                isBotThinking = false,
                lastError = null,
                lastMessage = null,
                activeOnlineRoomCode = room.roomCode,
                activeOnlineHostUid = room.hostUid,
                selectedMap = decoded.state.map,
                selectedMapPack = decoded.state.map.pack,
                modules = decoded.state.modules,
                selectedFabledCardId = decoded.state.fabledCardId?.takeIf { PowerGridModule.FABLED in decoded.state.modules },
            )
        }
        ensureOnlineHostRuntime(room, uid)
        if (decoded.state.phase == PowerGridPhase.GAME_OVER) {
            emitMatchCompletion(decoded.state, _uiState.value)
        } else {
            scheduleBotTurnsIfNeeded()
        }
    }

    fun startOnlineMatchAsHost(
        room: OnlineRoomSummary,
        overrideSeats: List<LobbySeat>? = null,
    ) {
        val uid = currentUid() ?: run {
            postError("Sign in to start an online Power Grid match.")
            return
        }
        if (room.hostUid != uid || room.gameId != GameCatalog.POWERGRID_ID || room.status != "LOBBY") return
        if (!isStartingOnlineMatch.compareAndSet(false, true)) return
        val base = (overrideSeats ?: room.roster).ifEmpty { room.roster }.toMutableList()
        if (base.none { it.id == uid }) {
            base.add(
                0,
                LobbySeat(
                    id = uid,
                    name = _uiState.value.localPlayerName,
                    colorIndex = 0,
                    avatarId = _uiState.value.localAvatarId,
                    host = true,
                ),
            )
        }
        if (base.size < 2) {
            isStartingOnlineMatch.set(false)
            postError("Power Grid needs at least 2 players. Invite another engineer before starting.")
            return
        }
        val seats = base.take(6).mapIndexed { idx, seat ->
            PowerGridSeatDraft(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                colorHex = PowerGridUiState.SEAT_COLORS[seat.colorIndex.coerceIn(0, PowerGridUiState.SEAT_COLORS.lastIndex)],
                isBot = seat.isBot,
                botLevel = 2,
            )
        }
        val deduped = PlayerNameUtils.deduplicateNames(
            items = seats,
            nameSelector = { it.name },
            fallbackPrefix = "Engineer",
            updater = { seat, unique -> seat.copy(name = unique) },
        )
        val specs = deduped.map {
            PowerGridSeatConfig(
                id = it.id,
                name = it.name,
                avatarId = it.avatarId,
                colorHex = it.colorHex,
                isBot = it.isBot,
                botLevel = it.botLevel,
            )
        }
        // Online rooms use the published room options when present; otherwise the room dialog's
        // promised Germany/base defaults — never stale Pass & Play lobby selections.
        val onlineMap = (room.rawBoardState["mapId"] as? String)
            ?.let { raw ->
                PowerGridMap.entries.firstOrNull {
                    it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true)
                }
            }
            ?: PowerGridMap.GERMANY
        val onlineModules = (room.rawBoardState["modules"] as? List<*>)
            ?.mapNotNull { raw -> (raw as? String)?.let { runCatching { PowerGridModule.valueOf(it) }.getOrNull() } }
            ?.toSet()
            ?: emptySet()
        val onlineFabledCardId = room.rawBoardState["fabledCardId"] as? String
        val prepOrder = overrideSeats != null
        val state = PowerGridEngine.createMatch(
            matchId = room.roomCode,
            seed = System.currentTimeMillis() xor matchIdHash(room.roomCode),
            map = onlineMap,
            modules = onlineModules,
            seats = specs,
            fabledCardId = onlineFabledCardId,
            fixedTurnOrder = if (prepOrder) specs.map { it.id } else null,
        )
        latestOnlineRoom = room
        activeOnlineRoster = deduped.mapIndexed { idx, seat ->
            val originalColor = base.firstOrNull { it.id == seat.id }?.colorIndex ?: idx
            LobbySeat(
                id = seat.id,
                name = seat.name,
                colorIndex = originalColor,
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                host = seat.id == uid,
            )
        }
        processedOnlineActionIds.clear()
        onlineMemberLastSeenMs.clear()
        onlineDisconnectRecords = emptyMap()
        val nowMs = System.currentTimeMillis()
        state.players.filter { !it.isBot && it.id != uid }.forEach { onlineMemberLastSeenMs[it.id] = nowMs }
        humanPlayerIds.clear()
        humanPlayerIds.addAll(state.players.filter { !it.isBot }.map { it.id })
        currentStateRevision = 1
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.ONLINE,
                localPlayerId = uid,
                matchState = state,
                isBotThinking = false,
                lastError = null,
                lastMessage = null,
                activeOnlineRoomCode = room.roomCode,
                activeOnlineHostUid = room.hostUid,
                disconnectedRecords = emptyMap(),
                selectedMap = onlineMap,
                selectedMapPack = onlineMap.pack,
                modules = onlineModules,
                selectedFabledCardId = onlineFabledCardId?.takeIf { PowerGridModule.FABLED in onlineModules },
            )
        }
        viewModelScope.launch {
            try {
                // Publish initial revision 1 through the conflated publisher so subsequent actions
                // cannot race ahead of revision 1 with an out-of-order Firestore write (GAME-04).
                publishOnlineState(state, room.roomCode)
                onlinePublishJob?.join()
                startHostOnlineActionObserver(room.roomCode)
                ensureOnlineWatchdogRunning(room.roomCode)
                scheduleBotTurnsIfNeeded()
            } finally {
                isStartingOnlineMatch.set(false)
            }
        }
    }

    private fun ensureOnlineHostRuntime(room: OnlineRoomSummary, uid: String?) {
        if (uid == null || room.status != "IN_PROGRESS") return
        if (room.hostUid == uid) {
            if (onlineActionsJob?.isActive != true) startHostOnlineActionObserver(room.roomCode)
            ensureOnlineWatchdogRunning(room.roomCode)
        } else {
            ensureOnlineClientHeartbeatRunning(room)
        }
    }

    private fun ensureOnlineClientHeartbeatRunning(room: OnlineRoomSummary) {
        if (onlineHeartbeatJob?.isActive == true && latestOnlineRoom?.roomCode == room.roomCode) return
        onlineHeartbeatJob?.cancel()
        onlineHeartbeatJob = viewModelScope.launch {
            while (true) {
                val activeRoom = latestOnlineRoom ?: break
                val state = _uiState.value.matchState
                if (state != null && (_uiState.value.playMode != GuildPlayMode.ONLINE || state.phase == PowerGridPhase.GAME_OVER)) break
                firestoreRepo.submitRawRoomAction(
                    room = activeRoom,
                    actionType = "POWERGRID_HEARTBEAT",
                    payloadMap = mapOf("ts" to System.currentTimeMillis()),
                )
                delay(20_000L)
            }
        }
    }

    private fun ensureOnlineWatchdogRunning(roomCode: String) {
        if (onlineWatchdogJob?.isActive == true) return
        onlineWatchdogJob = viewModelScope.launch {
            while (true) {
                delay(5_000L)
                val room = latestOnlineRoom ?: break
                val ui = _uiState.value
                val state = ui.matchState ?: break
                if (room.roomCode != roomCode || room.hostUid != currentUid()) break
                if (ui.playMode != GuildPlayMode.ONLINE || state.phase == PowerGridPhase.GAME_OVER) break
                val now = System.currentTimeMillis()
                var records = onlineDisconnectRecords
                for (player in state.players) {
                    if (player.isBot || player.id == room.hostUid || player.id !in humanPlayerIds) continue
                    val lastSeen = onlineMemberLastSeenMs[player.id]
                    if (lastSeen != null && (now - lastSeen) >= 35_000L && player.id !in records) {
                        records = PowerGridDisconnectSupport.markDisconnected(records, player.id, now)
                    }
                }
                val (updated, nextRecords) = PowerGridDisconnectSupport.evaluateTimeouts(state, records, now)
                onlineDisconnectRecords = nextRecords
                if (nextRecords != ui.disconnectedRecords) _uiState.update { it.copy(disconnectedRecords = nextRecords) }
                if (updated != state) commitAuthoritativeState(updated, _uiState.value, null, scheduleBots = true)
            }
        }
    }

    fun reclaimLocalOnlineSeat() {
        val room = latestOnlineRoom ?: return
        val uid = currentUid() ?: return
        if (room.hostUid == uid) return
        viewModelScope.launch {
            firestoreRepo.submitRawRoomAction(
                room = room,
                actionType = "POWERGRID_RECLAIM_SEAT",
                payloadMap = mapOf("ts" to System.currentTimeMillis()),
            )
        }
    }

    private fun startHostOnlineActionObserver(roomCode: String) {
        onlineActionsJob?.cancel()
        onlineActionsJob = viewModelScope.launch {
            firestoreRepo.observeRoomActions(roomCode)
                .catch { err ->
                    if (err is CancellationException) throw err
                    postError(err.message ?: "Lost online action feed.")
                }
                .collect { envelopes -> processOnlineActions(roomCode, envelopes) }
        }
    }

    private suspend fun processOnlineActions(roomCode: String, envelopes: List<OnlineActionEnvelope>) {
        val ui = _uiState.value
        val activeMatch = ui.matchState ?: return
        if (ui.playMode != GuildPlayMode.ONLINE || latestOnlineRoom?.roomCode != roomCode) return
        val pending = envelopes.filter { !it.processed && it.actionId !in processedOnlineActionIds }
        if (pending.isEmpty()) return
        var latest = activeMatch
        var changed = false
        val nowMs = System.currentTimeMillis()
        val idsToMarkProcessed = mutableListOf<String>()
        // Fold every pending envelope synchronously against `latest` before any Firestore await,
        // so bot/watchdog commits cannot interleave and get rolled back by a stale snapshot.
        for (envelope in pending) {
            processedOnlineActionIds.add(envelope.actionId)
            idsToMarkProcessed.add(envelope.actionId)
            when (envelope.action.actionType) {
                "POWERGRID_HEARTBEAT", "POWERGRID_RECLAIM_SEAT" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val (restored, cleaned) = PowerGridDisconnectSupport.markReconnected(
                        state = latest,
                        records = onlineDisconnectRecords,
                        playerId = envelope.senderUid,
                        restoreHumanSeat = envelope.senderUid in humanPlayerIds,
                    )
                    onlineDisconnectRecords = cleaned
                    if (restored != latest) {
                        latest = restored
                        changed = true
                    }
                    continue
                }
                "POWERGRID_DISCONNECT" -> {
                    onlineMemberLastSeenMs.remove(envelope.senderUid)
                    onlineDisconnectRecords = PowerGridDisconnectSupport.markDisconnected(
                        records = onlineDisconnectRecords,
                        playerId = envelope.senderUid,
                        nowMs = nowMs,
                    )
                    continue
                }
                "POWERGRID_ACTION" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val (restored, cleaned) = PowerGridDisconnectSupport.markReconnected(
                        state = latest,
                        records = onlineDisconnectRecords,
                        playerId = envelope.senderUid,
                        restoreHumanSeat = envelope.senderUid in humanPlayerIds,
                    )
                    onlineDisconnectRecords = cleaned
                    if (restored != latest) {
                        latest = restored
                        changed = true
                    }
                }
                else -> continue
            }
            val rawJson = envelope.rawPayload["actionJson"] as? String
            val decoded = rawJson?.let { PowerGridStateCodec.decodeAction(it) }
            if (decoded != null && decoded.playerId == envelope.senderUid) {
                val reduced = PowerGridEngine.applyAction(latest, decoded)
                if (reduced.ok && reduced.state != latest) {
                    latest = reduced.state
                    changed = true
                }
            }
        }
        if (onlineDisconnectRecords != _uiState.value.disconnectedRecords) {
            _uiState.update { it.copy(disconnectedRecords = onlineDisconnectRecords) }
        }
        if (changed) commitAuthoritativeState(latest, _uiState.value, null, scheduleBots = true)
        idsToMarkProcessed.forEach { actionId ->
            firestoreRepo.markActionProcessed(roomCode, actionId)
        }
    }

    private fun publishOnlineState(state: PowerGridMatchState, roomCode: String) {
        if (latestOnlineRoom == null) return
        pendingPublishSnapshot = state to roomCode
        pendingPublishRevision = currentStateRevision
        if (onlinePublishJob?.isActive == true) return
        onlinePublishJob = viewModelScope.launch {
            while (true) {
                val snapshot = pendingPublishSnapshot ?: break
                val revision = pendingPublishRevision
                pendingPublishSnapshot = null
                val (publishState, publishRoomCode) = snapshot
                val room = latestOnlineRoom ?: break
                if (room.roomCode != publishRoomCode) continue
                val finished = publishState.phase == PowerGridPhase.GAME_OVER
                val memberUids = room.memberUids.ifEmpty { publishState.players.filter { !it.isBot }.map { it.id } }
                val winnerUids = if (finished) {
                    val scores = if (publishState.finalScores.isNotEmpty()) {
                        publishState.finalScores
                    } else {
                        PowerGridScoring.finalScores(publishState)
                    }
                    scores.filter { it.rank == 1 }.map { it.playerId }.filter { it in memberUids }
                } else {
                    null
                }
                firestoreRepo.publishHostRawBoardState(
                    roomCode = publishRoomCode,
                    status = if (finished) "FINISHED" else "IN_PROGRESS",
                    turnNumber = publishState.round,
                    phase = publishState.phase.name,
                    revision = revision,
                    boardMap = PowerGridStateCodec.toFirestoreBoardState(publishState, revision),
                    updatedRoster = activeOnlineRoster.ifEmpty { room.roster },
                    gameId = GameCatalog.POWERGRID_ID,
                    privateSeatPayloads = PowerGridStateCodec.encodePrivateSeatPayloads(
                        state = publishState,
                        revision = revision,
                        memberUids = memberUids,
                        hostUid = room.hostUid,
                    ),
                    winnerUids = winnerUids,
                    finishedPlayerCount = if (finished) publishState.players.size else null,
                ).onSuccess {
                    if (finished) {
                        onlineActionsJob?.cancel()
                        onlineActionsJob = null
                        onlineWatchdogJob?.cancel()
                        onlineWatchdogJob = null
                        onlineHeartbeatJob?.cancel()
                        onlineHeartbeatJob = null
                    }
                }.onFailure { err -> postError(err.message ?: "Failed to sync Power Grid state.") }
            }
            onlinePublishJob = null
        }
    }

    private fun detachOnlineRuntime() {
        onlineActionsJob?.cancel()
        onlineActionsJob = null
        onlineHeartbeatJob?.cancel()
        onlineHeartbeatJob = null
        onlineWatchdogJob?.cancel()
        onlineWatchdogJob = null
        onlinePublishJob?.cancel()
        onlinePublishJob = null
        pendingPublishSnapshot = null
        pendingPublishRevision = -1
        latestOnlineRoom = null
        activeOnlineRoster = emptyList()
        processedOnlineActionIds.clear()
        onlineMemberLastSeenMs.clear()
        onlineDisconnectRecords = emptyMap()
    }

    // -------------------------------------------------------------------------
    // Nearby Local P2P
    // -------------------------------------------------------------------------

    fun hostNearbyTable() {
        val ui = _uiState.value
        val hostId = ui.localPlayerId.ifBlank { "powergrid_host" }
        nearbyRawSeats.clear()
        nearbyEndpointToPlayerId.clear()
        val hostSeat = LobbySeat(
            id = hostId,
            name = ui.localPlayerName,
            colorIndex = 0,
            ready = true,
            host = true,
            avatarId = ui.localAvatarId,
            onlineUid = currentUid(),
        )
        nearbyRawSeats += hostSeat
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.NEARBY_LOCAL,
                localPlayerId = hostId,
                nearbyRoster = listOf(hostSeat),
                matchState = it.matchState?.takeIf { state -> state.phase != PowerGridPhase.GAME_OVER },
                disconnectedRecords = emptyMap(),
                lastError = null,
                lastMessage = null,
            )
        }
        nearbyManager.startHosting(
            hostDisplayName = ui.localPlayerName,
            playerId = hostId,
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.POWERGRID_ID,
            onlineUid = currentUid(),
        )
    }

    fun scanNearbyTables() {
        val ui = _uiState.value
        nearbyRawSeats.clear()
        nearbyEndpointToPlayerId.clear()
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.NEARBY_LOCAL,
                nearbyRoster = emptyList(),
                matchState = it.matchState?.takeIf { state -> state.phase != PowerGridPhase.GAME_OVER },
                disconnectedRecords = emptyMap(),
                lastError = null,
                lastMessage = null,
            )
        }
        nearbyManager.startScanning(
            guestDisplayName = ui.localPlayerName,
            playerId = ui.localPlayerId.ifBlank { "powergrid_guest" },
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.POWERGRID_ID,
            onlineUid = currentUid(),
        )
    }

    fun connectToNearbyTable(endpointId: String, tableName: String, hostPlayerId: String? = null) {
        nearbyManager.connectToTable(endpointId, tableName, hostPlayerId)
    }

    fun stopNearbySession() {
        disconnectTickerJob?.cancel()
        disconnectTickerJob = null
        nearbyManager.stopAll()
        nearbyRawSeats.clear()
        nearbyEndpointToPlayerId.clear()
        _uiState.update {
            it.copy(
                nearbyRoster = emptyList(),
                disconnectedRecords = emptyMap(),
                matchState = it.matchState?.takeIf { state -> state.phase != PowerGridPhase.GAME_OVER },
            )
        }
    }

    fun reconnectToNearbyMatch() {
        val ui = _uiState.value
        if (ui.matchState == null || nearbyState.value.role != NearbyRole.GUEST) return
        viewModelScope.launch {
            val persistentId = _uiState.value.localPlayerId.ifBlank { prefs.getOrCreateDevicePlayerId() }
            nearbyManager.startQuickReconnect(
                guestDisplayName = _uiState.value.localPlayerName,
                playerId = persistentId,
                avatarId = _uiState.value.localAvatarId,
                gameId = GameCatalog.POWERGRID_ID,
                onlineUid = currentUid(),
            )
        }
    }

    fun startNearbyMatchAsHost() {
        val ui = _uiState.value
        if (nearbyState.value.role != NearbyRole.HOST) return
        val hostId = ui.localPlayerId.ifBlank { "powergrid_host" }
        if (nearbyRawSeats.none { it.host || it.id == hostId }) {
            nearbyRawSeats.add(
                0,
                LobbySeat(
                    id = hostId,
                    name = ui.localPlayerName,
                    colorIndex = 0,
                    ready = true,
                    host = true,
                    avatarId = ui.localAvatarId,
                    onlineUid = currentUid(),
                ),
            )
        }
        // Only currently connected endpoints may be seated; stale lobby entries must never
        // become unreachable human seats that stall the match.
        val connectedGuestIds = nearbyState.value.connectedEndpoints.keys
            .mapNotNull { epId -> nearbyEndpointToPlayerId[epId] ?: nearbyManager.authenticatedPlayerIdForEndpoint(epId) }
            .toSet()
        nearbyRawSeats.removeAll { seat -> !seat.host && seat.id != hostId && seat.id !in connectedGuestIds }
        val lobbySeats = NearbySeatReconciler.deduplicateLobbySeats(
            nearbyRawSeats.distinctBy { it.id }.take(6),
        )
        nearbyRawSeats.clear()
        nearbyRawSeats.addAll(lobbySeats)
        val guestSeats = lobbySeats
            .filterNot { it.isBot || it.host || it.id == hostId }
            .take(5)
            .mapIndexed { idx, seat ->
                PowerGridSeatDraft(
                    id = seat.id,
                    name = seat.name,
                    avatarId = seat.avatarId,
                    colorHex = PowerGridUiState.SEAT_COLORS[(idx + 1) % PowerGridUiState.SEAT_COLORS.size],
                    isBot = false,
                )
            }
        val targetCount = maxOf(1 + guestSeats.size, ui.seats.size).coerceIn(2, 6)
        val botSeats = List((targetCount - 1 - guestSeats.size).coerceAtLeast(0)) { offset ->
            val idx = guestSeats.size + 1 + offset
            PowerGridSeatDraft(
                id = "powergrid_bot_$idx",
                name = PowerGridUiState.BOT_NAMES[(idx - 1) % PowerGridUiState.BOT_NAMES.size],
                avatarId = (idx * 6) % 30,
                colorHex = PowerGridUiState.SEAT_COLORS[idx % PowerGridUiState.SEAT_COLORS.size],
                isBot = true,
                botLevel = ui.seats.getOrNull(idx)?.botLevel ?: 2,
            )
        }
        val hostSeat = PowerGridSeatDraft(
            id = hostId,
            name = ui.localPlayerName,
            avatarId = ui.localAvatarId,
            colorHex = PowerGridUiState.SEAT_COLORS[0],
            isBot = false,
        )
        val deduped = PlayerNameUtils.deduplicateNames(
            items = listOf(hostSeat) + guestSeats + botSeats,
            nameSelector = { it.name },
            fallbackPrefix = "Engineer",
            updater = { seat, unique -> seat.copy(name = unique) },
        )
        val specs = deduped.map {
            PowerGridSeatConfig(
                id = it.id,
                name = it.name,
                avatarId = it.avatarId,
                colorHex = it.colorHex,
                isBot = it.isBot,
                botLevel = it.botLevel,
            )
        }
        val state = PowerGridEngine.createMatch(
            matchId = "powergrid_nearby_${UUID.randomUUID().toString().take(8)}",
            seed = System.currentTimeMillis(),
            map = ui.selectedMap,
            modules = ui.modules,
            seats = specs,
            fabledCardId = ui.selectedFabledCardId,
        )
        detachOnlineRuntime()
        botJob?.cancel()
        currentStateRevision = 0
        humanPlayerIds.clear()
        humanPlayerIds.addAll(deduped.filter { !it.isBot }.map { it.id })
        val rosterSeats = deduped.mapIndexed { idx, seat ->
            LobbySeat(
                id = seat.id,
                name = seat.name,
                colorIndex = idx,
                ready = true,
                host = seat.id == hostId,
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                onlineUid = lobbySeats.firstOrNull { it.id == seat.id }?.onlineUid,
            )
        }
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.NEARBY_LOCAL,
                matchState = state,
                isBotThinking = false,
                nearbyRoster = rosterSeats,
                disconnectedRecords = emptyMap(),
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                lastError = null,
                lastMessage = null,
            )
        }
        nearbyManager.lockMatchSeats(
            allowedHumanPlayerIds = state.players.filterNot { it.isBot }.map { it.id }.toSet(),
            botPlayerIds = state.players.filter { it.isBot }.map { it.id }.toSet(),
        )
        nearbyManager.updateHostMatchStatus(true)
        nearbyManager.broadcastRoster(roster = rosterSeats, voiceChatEnabled = ui.nearbyVoiceChatEnabled)
        broadcastRedactedNearbyState(state, voiceChatEnabled = ui.nearbyVoiceChatEnabled)
        scheduleBotTurnsIfNeeded()
    }

    private fun syncNearbyRosterHost() {
        val ui = _uiState.value
        val reconciled = NearbySeatReconciler.deduplicateLobbySeats(
            nearbyRawSeats.distinctBy { it.id }.take(6),
        )
        nearbyRawSeats.clear()
        nearbyRawSeats.addAll(reconciled)
        _uiState.update { it.copy(nearbyRoster = reconciled) }
        nearbyManager.broadcastRoster(
            roster = reconciled,
            voiceChatEnabled = ui.nearbyVoiceChatEnabled,
        )
    }

    private fun broadcastRedactedNearbyState(state: PowerGridMatchState, voiceChatEnabled: Boolean? = null) {
        val endpoints = nearbyState.value.connectedEndpoints.keys.toList()
        if (endpoints.isEmpty()) return
        endpoints.forEach { epId ->
            val viewerId = nearbyEndpointToPlayerId[epId]
            nearbyManager.sendGameStateJsonToEndpoint(
                endpointId = epId,
                gameId = GameCatalog.POWERGRID_ID,
                stateJson = PowerGridStateCodec.encodeRedactedState(state, viewerPlayerId = viewerId, revision = currentStateRevision),
                voiceChatEnabled = voiceChatEnabled,
            )
        }
    }

    private fun observeNearbyPackets() {
        viewModelScope.launch {
            nearbyManager.incomingPackets.collect { (endpointId, packet) ->
                if (packet.gameId != GameCatalog.POWERGRID_ID) return@collect
                when (packet.type) {
                    "HELLO" -> handleNearbyHello(endpointId, packet)
                    "SEAT_ASSIGNED" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        val assigned = packet.assignedPlayerId?.takeIf { it.isNotBlank() } ?: return@collect
                        nearbyEndpointToPlayerId[endpointId] = assigned
                        _uiState.update { it.copy(localPlayerId = assigned) }
                    }
                    "JOIN_REJECTED" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        postError(packet.noticeMessage?.takeIf { it.isNotBlank() } ?: "Table is already in progress.")
                        stopNearbySession()
                    }
                    "ROSTER_SYNC" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        _uiState.update {
                            it.copy(
                                nearbyRoster = packet.roster ?: it.nearbyRoster,
                                nearbyVoiceChatEnabled = packet.voiceChatEnabled ?: it.nearbyVoiceChatEnabled,
                            )
                        }
                    }
                    "STATE_SYNC" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST) return@collect
                        val hostEp = nearbyState.value.hostEndpointId ?: return@collect
                        if (endpointId != hostEp) return@collect
                        val decoded = packet.stateJson?.let { PowerGridStateCodec.decodeEnvelope(it) } ?: return@collect
                        val prev = _uiState.value.matchState
                        if (prev != null && prev.matchId == decoded.state.matchId && decoded.revision <= currentStateRevision) return@collect
                        currentStateRevision = decoded.revision
                        _uiState.update {
                            it.copy(
                                playMode = GuildPlayMode.NEARBY_LOCAL,
                                matchState = decoded.state,
                                nearbyVoiceChatEnabled = packet.voiceChatEnabled ?: it.nearbyVoiceChatEnabled,
                                isBotThinking = false,
                                lastError = null,
                                lastMessage = null,
                            )
                        }
                        if (decoded.state.phase == PowerGridPhase.GAME_OVER) {
                            emitMatchCompletion(decoded.state, _uiState.value)
                        }
                    }
                    "PLAYER_ACTION", "GAME_ACTION" -> {
                        if (nearbyState.value.role != NearbyRole.HOST) return@collect
                        val decoded = packet.actionJson?.let { PowerGridStateCodec.decodeAction(it) } ?: return@collect
                        val senderId = nearbyEndpointToPlayerId[endpointId]
                            ?: nearbyManager.authenticatedPlayerIdForEndpoint(endpointId)
                            ?: return@collect
                        applyAuthoritativeAction(decoded, senderId = senderId)
                    }
                }
            }
        }
    }

    private fun handleNearbyHello(endpointId: String, packet: NearbyWirePacket) {
        if (nearbyState.value.role != NearbyRole.HOST) return
        val guestId = packet.senderPlayerId?.takeIf { it.isNotBlank() } ?: "nearby_${endpointId.take(6)}"
        val guestName = packet.senderName?.trim().takeUnless { it.isNullOrBlank() } ?: "Engineer"
        val guestAvatar = packet.senderAvatarId ?: 1
        val ui = _uiState.value
        val hostId = ui.localPlayerId.ifBlank { "powergrid_host" }
        val currentState = ui.matchState
        if (currentState != null && currentState.phase == PowerGridPhase.GAME_OVER) {
            nearbyManager.sendJoinRejected(endpointId, GameCatalog.POWERGRID_ID, "Match already finished.")
            nearbyManager.disconnectEndpoint(endpointId)
            return
        }
        if (currentState != null) {
            val candidates = currentState.players.map { player ->
                NearbySeatReconciler.LiveSeatCandidate(
                    playerId = player.id,
                    name = player.name,
                    avatarId = player.avatarId,
                    isHost = player.id == hostId,
                    isBot = player.isBot,
                    isOriginalHumanSeat = player.id in humanPlayerIds,
                    isDisconnected = player.id in ui.disconnectedRecords || (player.isBot && player.id in humanPlayerIds),
                    isEliminated = false,
                )
            }
            when (
                val match = NearbySeatReconciler.resolveLiveMatchReconnect(
                    seats = candidates,
                    incomingPlayerId = guestId,
                    incomingName = guestName,
                    incomingAvatarId = guestAvatar,
                )
            ) {
                is NearbySeatReconciler.LiveReconnectMatch.Reclaimed -> {
                    val canonicalId = match.canonicalPlayerId
                    val authorized = nearbyManager.replacePlayerEndpoint(
                        playerId = canonicalId,
                        newEndpointId = endpointId,
                        presentedToken = packet.sessionToken,
                    )
                    if (!authorized) {
                        nearbyManager.sendJoinRejected(
                            endpointId = endpointId,
                            gameId = GameCatalog.POWERGRID_ID,
                            message = "Seat identity verification failed.",
                        )
                        nearbyManager.disconnectEndpoint(endpointId)
                        return
                    }
                    nearbyEndpointToPlayerId.entries.removeAll { it.value == canonicalId && it.key != endpointId }
                    nearbyEndpointToPlayerId[endpointId] = canonicalId
                    val (restored, nextRecs) = PowerGridDisconnectSupport.markReconnected(
                        state = currentState,
                        records = ui.disconnectedRecords,
                        playerId = canonicalId,
                        restoreHumanSeat = canonicalId in humanPlayerIds,
                    )
                    _uiState.update { it.copy(disconnectedRecords = nextRecs) }
                    nearbyManager.sendSeatAssigned(endpointId, GameCatalog.POWERGRID_ID, canonicalId)
                    if (restored != currentState) {
                        commitAuthoritativeState(restored, _uiState.value, null, scheduleBots = true)
                    } else {
                        broadcastRedactedNearbyState(restored, voiceChatEnabled = ui.nearbyVoiceChatEnabled)
                    }
                }
                NearbySeatReconciler.LiveReconnectMatch.RejectedAlreadyInProgress -> {
                    nearbyManager.sendJoinRejected(endpointId, GameCatalog.POWERGRID_ID, "Match already started.")
                    nearbyManager.disconnectEndpoint(endpointId)
                }
            }
            return
        }
        if (nearbyRawSeats.size >= 6 && nearbyRawSeats.none { it.id == guestId }) {
            nearbyManager.sendJoinRejected(endpointId, GameCatalog.POWERGRID_ID, "Table is full (max 6).")
            nearbyManager.disconnectEndpoint(endpointId)
            return
        }
        nearbyEndpointToPlayerId.entries.removeAll { it.value == guestId && it.key != endpointId }
        nearbyEndpointToPlayerId[endpointId] = guestId
        nearbyManager.replacePlayerEndpoint(guestId, endpointId)
        val updated = NearbySeatReconciler.upsertLobbySeat(
            currentSeats = nearbyRawSeats.toList(),
            incomingPlayerId = guestId,
            incomingName = guestName,
            incomingAvatarId = guestAvatar,
            maxPlayers = 6,
            incomingOnlineUid = packet.senderOnlineUid,
        )
        nearbyRawSeats.clear()
        nearbyRawSeats.addAll(updated)
        nearbyManager.sendSeatAssigned(endpointId, GameCatalog.POWERGRID_ID, guestId)
        syncNearbyRosterHost()
    }

    private fun observeNearbyDisconnects() {
        viewModelScope.launch {
            nearbyManager.disconnectedEndpoints.collect { endpointId ->
                if (nearbyState.value.role != NearbyRole.HOST) return@collect
                val playerId = nearbyEndpointToPlayerId.remove(endpointId) ?: return@collect
                // A replaced stale endpoint must not mark the still-connected guest disconnected.
                if (nearbyEndpointToPlayerId.values.any { it == playerId }) return@collect
                val ui = _uiState.value
                val activeState = ui.matchState
                if (activeState != null && activeState.phase != PowerGridPhase.GAME_OVER) {
                    val nextRecs = PowerGridDisconnectSupport.markDisconnected(
                        ui.disconnectedRecords,
                        playerId,
                        System.currentTimeMillis(),
                    )
                    _uiState.update { it.copy(disconnectedRecords = nextRecs) }
                    ensureDisconnectTicker()
                } else {
                    nearbyRawSeats.removeAll { it.id == playerId && !it.host }
                    syncNearbyRosterHost()
                }
            }
        }
    }

    private fun ensureDisconnectTicker() {
        if (disconnectTickerJob?.isActive == true) return
        disconnectTickerJob = viewModelScope.launch {
            while (true) {
                delay(2_000L)
                val ui = _uiState.value
                val state = ui.matchState ?: break
                if (!ui.isNearby || nearbyState.value.role != NearbyRole.HOST) break
                if (state.phase == PowerGridPhase.GAME_OVER) break
                if (ui.disconnectedRecords.isEmpty()) continue
                val (updated, nextRecords) = PowerGridDisconnectSupport.evaluateTimeouts(
                    state = state,
                    records = ui.disconnectedRecords,
                    nowMs = System.currentTimeMillis(),
                )
                if (nextRecords != ui.disconnectedRecords) _uiState.update { it.copy(disconnectedRecords = nextRecords) }
                if (updated != state) commitAuthoritativeState(updated, _uiState.value, null, scheduleBots = true)
            }
        }
    }

    private fun currentUid(): String? =
        runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()

    private fun postError(message: String) {
        _uiState.update { it.copy(lastError = message, lastMessage = null) }
    }

    override fun onCleared() {
        botJob?.cancel()
        debugAutoplayJob?.cancel()
        persistJob?.cancel()
        disconnectTickerJob?.cancel()
        detachOnlineRuntime()
        super.onCleared()
    }

    companion object {
        private const val MAX_BOT_BURST_ACTIONS = 40

        internal fun computeSafeFallbackBotAction(
            state: PowerGridMatchState,
            actor: com.example.games.powergrid.model.PowerGridPlayer,
        ): PowerGridAction? {
            if (state.pendingDiscardPlayerId == actor.id) {
                return actor.plants.firstOrNull()?.let { PowerGridAction.DiscardPlant(actor.id, it.plantId) }
            }
            return when (state.phase) {
                PowerGridPhase.AUCTION -> if (state.auction != null) {
                    PowerGridAction.PassBid(actor.id)
                } else if (state.round == 1 && actor.plants.isEmpty()) {
                    val cheapest = state.marketCurrent
                        .mapNotNull { com.example.games.powergrid.data.PowerGridPlantCatalog.plantById(it) }
                        .filter { !it.isStep3Card }
                        .minByOrNull { PowerGridEngine.minBidFor(state, it) }
                    if (cheapest != null) {
                        val minBid = PowerGridEngine.minBidFor(state, cheapest)
                        if (actor.money >= minBid) {
                            PowerGridAction.StartAuction(actor.id, cheapest.id)
                        } else {
                            PowerGridAction.PassAuction(actor.id)
                        }
                    } else {
                        PowerGridAction.PassAuction(actor.id)
                    }
                } else {
                    PowerGridAction.PassAuction(actor.id)
                }
                PowerGridPhase.BUY_RESOURCES -> PowerGridAction.SkipBuy(actor.id)
                PowerGridPhase.BUILD_NETWORK -> PowerGridAction.EndBuildTurn(actor.id)
                PowerGridPhase.BUREAUCRACY -> PowerGridAction.ResolveBureaucracy(actor.id)
                PowerGridPhase.GAME_OVER -> null
            }
        }
    }
}
