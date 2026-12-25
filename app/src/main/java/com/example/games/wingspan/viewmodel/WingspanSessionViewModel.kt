package com.example.games.wingspan.viewmodel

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
import com.example.core.multiplayer.nearby.NearbyWirePacket
import com.example.core.profile.PlayerNameUtils
import com.example.core.profile.UserPreferencesStore
import com.example.core.registry.GameCatalog
import com.example.core.registry.GuildPlayMode
import com.example.core.storage.ActiveMatchPersistenceStore
import com.example.core.storage.SavedLocalMatchRecord
import com.example.core.storage.SavedLocalMatchSummary
import com.example.core.theme.WingspanArtPalette
import com.example.games.wingspan.debug.WingspanDebug
import com.example.games.wingspan.debug.WingspanDebugCategory
import com.example.games.wingspan.debug.WingspanDebugRunner
import com.example.games.wingspan.debug.WingspanDebugScenarios
import com.example.games.wingspan.engine.WingspanBotAi
import com.example.games.wingspan.engine.WingspanDisconnectSupport
import com.example.games.wingspan.engine.WingspanEngine
import com.example.games.wingspan.model.ActionResult
import com.example.games.wingspan.model.GamePhase
import com.example.games.wingspan.model.SeatConfig
import com.example.games.wingspan.model.WingspanAction
import com.example.games.wingspan.model.WingspanExpansion
import com.example.games.wingspan.model.WingspanMatchState
import com.example.games.wingspan.model.WingspanStateCodec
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

data class WingspanSeatDraft(
    val id: String,
    val name: String,
    val avatarId: Int,
    val colorHex: Long,
    val isBot: Boolean,
    val botLevel: Int = 2,
)

data class WingspanMatchCompletion(
    val matchId: String,
    val mode: GuildPlayMode,
    val localPlayerId: String,
    val localPlayerName: String,
    val localAvatarId: Int,
    val winnerName: String,
    val wonMatch: Boolean,
    val localRank: Int,
    val localTotalVp: Int,
    val birdsPlaced: Int,
    val eggsLaid: Int,
    val bonusMatches: Int,
    val playerCount: Int,
    val allExpansions: Boolean,
    val onlineRoomCode: String? = null,
)

data class WingspanUiState(
    val localPlayerId: String = "",
    val localPlayerName: String = "Naturalist",
    val localAvatarId: Int = 0,
    val playMode: GuildPlayMode = GuildPlayMode.PASS_AND_PLAY,
    val expansions: Set<WingspanExpansion> = WingspanExpansion.entries.toSet(),
    val seats: List<WingspanSeatDraft> = defaultSeats(),
    val matchState: WingspanMatchState? = null,
    val handoffPlayerName: String? = null,
    val isBotThinking: Boolean = false,
    val lastError: String? = null,
    val lastMessage: String? = null,
    val nearbyRoster: List<LobbySeat> = emptyList(),
    val nearbyVoiceChatEnabled: Boolean = true,
    val activeOnlineRoomCode: String? = null,
    val activeOnlineHostUid: String? = null,
    val disconnectedRecords: Map<String, WingspanDisconnectSupport.DisconnectRecord> = emptyMap(),
    val savedLocalMatch: SavedLocalMatchSummary? = null,
    // Debug engine state (debug builds only).
    val debugScenarioId: String? = null,
    val debugAutoplayActive: Boolean = false,
    val debugAutoplaySpeedMs: Long = 90L,
    val debugStepsPlayed: Int = 0,
    val debugRejected: Int = 0,
    val debugLastSummary: String? = null,
) {
    val isOnline: Boolean get() = playMode == GuildPlayMode.ONLINE
    val isNearby: Boolean get() = playMode == GuildPlayMode.NEARBY_LOCAL
    val isPassAndPlay: Boolean get() = playMode == GuildPlayMode.PASS_AND_PLAY

    companion object {
        val ALL_EXPANSIONS: Set<WingspanExpansion> = WingspanExpansion.entries.toSet()
        val SEAT_COLORS = WingspanArtPalette.SEAT_COLOR_HEX
        val BOT_NAMES = listOf("Aria", "Bram", "Cora", "Dax", "Elin")

        fun defaultSeats(): List<WingspanSeatDraft> = List(3) { index ->
            WingspanSeatDraft(
                id = "ws_$index",
                name = if (index == 0) "Naturalist" else BOT_NAMES[index - 1],
                avatarId = (index * 6) % 30,
                colorHex = SEAT_COLORS[index % SEAT_COLORS.size],
                isBot = index != 0,
                botLevel = 2,
            )
        }
    }
}

/**
 * Wingspan session coordinator: Pass-and-Play setup + bots, Nearby P2P table sync,
 * Cloud Firestore online rooms, 90-second disconnect grace with Smart Bot takeover,
 * and debug scenario/autoplay tooling.
 */
class WingspanSessionViewModel(application: Application) : AndroidViewModel(application) {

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

    private var latestOnlineRoom: OnlineRoomSummary? = null
    private var activeOnlineRoster: List<LobbySeat> = emptyList()
    private val processedOnlineActionIds = mutableSetOf<String>()
    private val onlineMemberLastSeenMs = mutableMapOf<String, Long>()
    private var onlineDisconnectRecords: Map<String, WingspanDisconnectSupport.DisconnectRecord> = emptyMap()
    private val nearbyEndpointToPlayerId = mutableMapOf<String, String>()
    private val humanPlayerIds = mutableSetOf<String>()
    private val completedMatchIds = mutableSetOf<String>()
    private val isStartingOnlineMatch = AtomicBoolean(false)
    private var currentStateRevision = 0

    private val _uiState = MutableStateFlow(WingspanUiState())
    val uiState: StateFlow<WingspanUiState> = _uiState.asStateFlow()

    private val _missionEvents = MutableSharedFlow<MissionEvent>(extraBufferCapacity = 8)
    val missionEvents: SharedFlow<MissionEvent> = _missionEvents.asSharedFlow()

    private val _matchCompletions = MutableSharedFlow<WingspanMatchCompletion>(extraBufferCapacity = 4)
    val matchCompletions: SharedFlow<WingspanMatchCompletion> = _matchCompletions.asSharedFlow()

    init {
        viewModelScope.launch {
            val localId = prefs.getOrCreateDevicePlayerId()
            val saved = withContext(Dispatchers.IO) {
                matchStore.loadLocalMatchSummary(GameCatalog.WINGSPAN_ID)
            }
            val name = runCatching { prefs.displayName.first() }.getOrNull()
            _uiState.update { state ->
                val updatedSeats = state.seats.mapIndexed { idx, seat ->
                    if (idx == 0 && !name.isNullOrBlank()) seat.copy(name = name) else seat
                }
                state.copy(
                    localPlayerId = localId,
                    localPlayerName = name?.takeIf { it.isNotBlank() } ?: state.localPlayerName,
                    seats = updatedSeats,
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
            if (state.debugScenarioId != null) {
                // Debug scenarios own the seat names/avatars; don't overwrite them mid-playtest.
                return@update state.copy(localPlayerName = name, localAvatarId = avatarId)
            }
            val seats = state.seats.mapIndexed { idx, seat ->
                if (idx == 0) seat.copy(name = name, avatarId = avatarId) else seat
            }
            state.copy(localPlayerName = name, localAvatarId = avatarId, seats = seats)
        }
    }

    // -------------------------------------------------------------------------
    // Lobby options
    // -------------------------------------------------------------------------

    fun setNearbyVoiceChatEnabled(enabled: Boolean) {
        _uiState.update { it.copy(nearbyVoiceChatEnabled = enabled) }
    }

    fun setPlayerCount(count: Int) {
        val safe = count.coerceIn(1, 5)
        _uiState.update { state ->
            val existing = state.seats
            val hadSeatZero = existing.isNotEmpty()
            val seats = List(safe) { index ->
                existing.getOrNull(index) ?: WingspanSeatDraft(
                    id = "ws_$index",
                    name = if (index == 0) state.localPlayerName else WingspanUiState.BOT_NAMES[(index - 1) % WingspanUiState.BOT_NAMES.size],
                    avatarId = if (index == 0) state.localAvatarId else (index * 6) % 30,
                    colorHex = WingspanUiState.SEAT_COLORS[index % WingspanUiState.SEAT_COLORS.size],
                    isBot = index != 0,
                    botLevel = 2,
                )
            }.mapIndexed { idx, seat ->
                if (idx == 0) {
                    seat.copy(
                        isBot = false,
                        name = seat.name.ifBlank { state.localPlayerName },
                        avatarId = if (hadSeatZero) seat.avatarId else state.localAvatarId,
                    )
                } else {
                    seat
                }
            }
            state.copy(seats = seats)
        }
    }

    fun updateSeatName(index: Int, name: String) {
        _uiState.update { state ->
            val seats = state.seats.mapIndexed { idx, seat ->
                if (idx == index) seat.copy(name = name.take(18)) else seat
            }
            state.copy(seats = seats)
        }
    }

    fun toggleSeatBot(index: Int) {
        if (index == 0) return
        _uiState.update { state ->
            val seats = state.seats.mapIndexed { idx, seat ->
                if (idx == index) {
                    val nextBot = !seat.isBot
                    val fallbackName = "Player ${idx + 1}"
                    val botName = WingspanUiState.BOT_NAMES[(idx - 1) % WingspanUiState.BOT_NAMES.size]
                    seat.copy(
                        isBot = nextBot,
                        name = if (nextBot && seat.name.startsWith("Player ")) botName else if (!nextBot && seat.name == botName) fallbackName else seat.name,
                    )
                } else seat
            }
            state.copy(seats = seats)
        }
    }

    fun cycleSeatBotDifficulty(index: Int) {
        _uiState.update { state ->
            val seats = state.seats.mapIndexed { idx, seat ->
                if (idx == index) seat.copy(botLevel = if (seat.botLevel >= 2) 1 else seat.botLevel + 1) else seat
            }
            state.copy(seats = seats)
        }
    }

    fun setSeatBotLevel(index: Int, level: Int) {
        if (index == 0) return
        _uiState.update { state ->
            val seats = state.seats.mapIndexed { idx, seat ->
                if (idx == index) seat.copy(botLevel = level.coerceIn(1, 2)) else seat
            }
            state.copy(seats = seats)
        }
    }

    // -------------------------------------------------------------------------
    // Local Pass & Play lifecycle + auto-save
    // -------------------------------------------------------------------------

    fun refreshSavedLocalMatch() {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                matchStore.loadLocalMatchSummary(GameCatalog.WINGSPAN_ID)
            }
            _uiState.update { it.copy(savedLocalMatch = saved) }
        }
    }

    fun discardSavedLocalMatch() {
        viewModelScope.launch(Dispatchers.IO) {
            matchStore.clearLocalMatch(GameCatalog.WINGSPAN_ID)
        }
        _uiState.update { it.copy(savedLocalMatch = null) }
    }

    fun resumeSavedLocalMatch(): Boolean {
        val record = matchStore.loadLocalMatch(GameCatalog.WINGSPAN_ID) ?: return false
        val decoded = WingspanStateCodec.decodeEnvelope(record.stateJson) ?: run {
            matchStore.clearLocalMatch(GameCatalog.WINGSPAN_ID)
            return false
        }
        if (decoded.state.phase == GamePhase.GAME_OVER || decoded.state.expansions != WingspanUiState.ALL_EXPANSIONS) {
            matchStore.clearLocalMatch(GameCatalog.WINGSPAN_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        detachOnlineRuntime()
        botJob?.cancel()
        debugAutoplayJob?.cancel()
        currentStateRevision = decoded.revision
        val resumedHumans = decoded.state.players.count { !it.isBot }
        val resumedActive = decoded.state.currentPlayer
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.PASS_AND_PLAY,
                expansions = WingspanUiState.ALL_EXPANSIONS,
                matchState = decoded.state,
                handoffPlayerName = if (resumedHumans > 1 && !resumedActive.isBot) resumedActive.name else null,
                isBotThinking = false,
                lastError = null,
                lastMessage = null,
                debugScenarioId = null,
                debugAutoplayActive = false,
                disconnectedRecords = emptyMap(),
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
            )
        }
        scheduleBotTurnsIfNeeded()
        return true
    }

    fun startMatch() {
        startPassAndPlayMatch()
    }

    fun startPassAndPlayMatch() {
        botJob?.cancel()
        debugAutoplayJob?.cancel()
        detachOnlineRuntime()
        if (nearbyState.value.role == NearbyRole.HOST) {
            nearbyManager.updateHostMatchStatus(false)
        }
        if (nearbyState.value.role != NearbyRole.IDLE) {
            nearbyManager.stopAll()
        }
        val state = _uiState.value
        val dedupedSeats = PlayerNameUtils.deduplicateNames(
            items = state.seats,
            nameSelector = { it.name },
            updater = { seat, uniqueName -> seat.copy(name = uniqueName) },
        )
        val seatConfigs = dedupedSeats.mapIndexed { idx, seat ->
            SeatConfig(
                id = seat.id.ifBlank { "ws_$idx" },
                name = seat.name.ifBlank { "Player ${idx + 1}" },
                avatarId = seat.avatarId,
                colorHex = seat.colorHex,
                isBot = seat.isBot,
                botLevel = seat.botLevel,
            )
        }
        val match = WingspanEngine.createMatch(
            matchId = UUID.randomUUID().toString(),
            seed = System.currentTimeMillis() xor matchIdHash(UUID.randomUUID().toString()),
            expansions = WingspanUiState.ALL_EXPANSIONS,
            seats = seatConfigs,
        )
        currentStateRevision = 0
        humanPlayerIds.clear()
        humanPlayerIds.addAll(match.players.filter { !it.isBot }.map { it.id })
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.PASS_AND_PLAY,
                expansions = WingspanUiState.ALL_EXPANSIONS,
                matchState = match,
                handoffPlayerName = null,
                isBotThinking = false,
                lastError = null,
                lastMessage = null,
                nearbyRoster = emptyList(),
                disconnectedRecords = emptyMap(),
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                debugScenarioId = null,
                debugAutoplayActive = false,
                debugStepsPlayed = 0,
                debugRejected = 0,
                debugLastSummary = null,
            )
        }
        persistLocalMatch(match)
        WingspanDebug.log(
            WingspanDebugCategory.SCENARIO,
            "Match created",
            WingspanDebug.stateSummary(match),
        )
        WingspanDebug.checkInvariants(match, origin = "startMatch")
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
            nearbyEndpointToPlayerId.clear()
        }
        detachOnlineRuntime()
        if (clearSavedLocal) {
            viewModelScope.launch(Dispatchers.IO) {
                matchStore.clearLocalMatch(GameCatalog.WINGSPAN_ID)
            }
        }
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.PASS_AND_PLAY,
                expansions = WingspanUiState.ALL_EXPANSIONS,
                matchState = null,
                handoffPlayerName = null,
                isBotThinking = false,
                lastError = null,
                lastMessage = null,
                nearbyRoster = emptyList(),
                disconnectedRecords = emptyMap(),
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                debugAutoplayActive = false,
                debugScenarioId = null,
                debugLastSummary = null,
            )
        }
    }

    private fun persistLocalMatch(state: WingspanMatchState) {
        if (state.phase == GamePhase.GAME_OVER) {
            persistJob?.cancel()
            viewModelScope.launch(Dispatchers.IO) {
                matchStore.clearLocalMatch(GameCatalog.WINGSPAN_ID)
            }
            _uiState.update { it.copy(savedLocalMatch = null) }
            return
        }
        val json = WingspanStateCodec.encodeState(state, currentStateRevision)
        val summary = ActiveMatchPersistenceStore.buildWingspanSummary(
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

    fun performAction(action: WingspanAction) {
        val current = _uiState.value.matchState ?: return
        val ui = _uiState.value
        if (current.phase != GamePhase.PLAYING) return
        if (ui.debugAutoplayActive) return
        if (ui.handoffPlayerName != null) return
        if (!canLocalUserControlActiveTurn(ui, current)) return
        if (isAuthoritative(ui)) {
            applyAuthoritativeAction(action)
        } else {
            submitRemoteAction(action, ui)
        }
    }

    private fun canLocalUserControlActiveTurn(ui: WingspanUiState, state: WingspanMatchState): Boolean {
        val active = state.currentPlayer
        if (active.isBot) return false
        return when (ui.playMode) {
            GuildPlayMode.PASS_AND_PLAY -> true
            GuildPlayMode.NEARBY_LOCAL -> active.id == ui.localPlayerId
            GuildPlayMode.ONLINE -> active.id == currentUid() || active.id == ui.localPlayerId
        }
    }

    private fun isAuthoritative(ui: WingspanUiState): Boolean = when (ui.playMode) {
        GuildPlayMode.PASS_AND_PLAY -> true
        GuildPlayMode.NEARBY_LOCAL -> nearbyState.value.role == NearbyRole.HOST
        GuildPlayMode.ONLINE -> {
            val uid = currentUid()
            uid != null && latestOnlineRoom?.hostUid == uid && latestOnlineRoom?.roomCode == ui.activeOnlineRoomCode
        }
    }

    private fun submitRemoteAction(action: WingspanAction, ui: WingspanUiState) {
        val actionJson = WingspanStateCodec.encodeAction(action)
        when (ui.playMode) {
            GuildPlayMode.NEARBY_LOCAL -> {
                if (nearbyState.value.role != NearbyRole.GUEST) return
                nearbyManager.sendGameActionJsonToHost(GameCatalog.WINGSPAN_ID, actionJson)
            }
            GuildPlayMode.ONLINE -> {
                val room = latestOnlineRoom ?: return
                viewModelScope.launch {
                    firestoreRepo.submitRawRoomAction(
                        room = room,
                        actionType = "WINGSPAN_ACTION",
                        payloadMap = mapOf("actionJson" to actionJson),
                    ).onFailure { err ->
                        postError(err.message ?: "Failed to send Wingspan action.")
                    }
                }
            }
            GuildPlayMode.PASS_AND_PLAY -> Unit
        }
    }

    private fun applyAuthoritativeAction(action: WingspanAction, senderId: String? = null) {
        val current = _uiState.value.matchState ?: return
        if (current.phase != GamePhase.PLAYING) return
        if (senderId != null) {
            val active = current.currentPlayer
            if (active.isBot || active.id != senderId) return
        }
        val startedAt = System.nanoTime()
        val result = WingspanEngine.applyAction(current, action)
        val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000L
        WingspanDebug.logAction(
            stateBefore = current,
            action = action,
            result = result,
            playerIndex = current.currentPlayerIndex,
            durationMs = elapsedMs,
            source = if (senderId == null) "human_ui" else "network",
        )
        if (!result.ok) {
            if (senderId == null) {
                _uiState.update { it.copy(lastError = result.error, lastMessage = null) }
            }
            return
        }
        WingspanDebug.checkInvariants(result.state, origin = "action#${current.actionCounter + 1}")
        commitAuthoritativeState(result.state, _uiState.value, result.message, scheduleBots = true)
    }

    private fun commitAuthoritativeState(
        next: WingspanMatchState,
        prevUi: WingspanUiState,
        message: String?,
        scheduleBots: Boolean = true,
    ) {
        currentStateRevision += 1
        val updatedUi = _uiState.value
        val prevActiveId = prevUi.matchState?.currentPlayer?.id
        val nextActive = next.currentPlayer
        val humanCount = next.players.count { !it.isBot }
        val shouldHandoff = prevUi.isPassAndPlay &&
            prevUi.debugScenarioId == null &&
            humanCount > 1 &&
            !nextActive.isBot &&
            nextActive.id != prevActiveId &&
            next.phase == GamePhase.PLAYING
        _uiState.update {
            it.copy(
                matchState = next,
                handoffPlayerName = if (shouldHandoff) nextActive.name else null,
                isBotThinking = false,
                lastError = null,
                lastMessage = message?.ifBlank { null } ?: it.lastMessage,
            )
        }
        if (prevUi.isPassAndPlay && prevUi.debugScenarioId == null) {
            persistLocalMatch(next)
        }
        if (prevUi.isNearby && nearbyState.value.role == NearbyRole.HOST) {
            broadcastRedactedNearbyState(next, voiceChatEnabled = updatedUi.nearbyVoiceChatEnabled)
            if (next.phase == GamePhase.GAME_OVER) {
                nearbyManager.updateHostMatchStatus(false)
            }
        }
        if (prevUi.isOnline && latestOnlineRoom != null) {
            publishOnlineState(next, latestOnlineRoom!!.roomCode)
        }
        if (next.phase == GamePhase.GAME_OVER) {
            emitMatchCompletion(next, updatedUi)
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
        if (ui.debugScenarioId != null || ui.debugAutoplayActive) {
            if (ui.isBotThinking) _uiState.update { it.copy(isBotThinking = false) }
            return
        }
        val snapshot = ui.matchState
        if (snapshot == null || snapshot.phase != GamePhase.PLAYING || !snapshot.currentPlayer.isBot) {
            if (ui.isBotThinking) _uiState.update { it.copy(isBotThinking = false) }
            return
        }
        botJob = viewModelScope.launch {
            while (true) {
                val latest = _uiState.value.matchState ?: break
                if (latest.phase != GamePhase.PLAYING) break
                if (!latest.currentPlayer.isBot) break
                if (_uiState.value.debugAutoplayActive) break
                _uiState.update { it.copy(isBotThinking = true) }
                delay(800L)
                if (_uiState.value.debugAutoplayActive) break
                val turnState = _uiState.value.matchState ?: break
                if (turnState.phase != GamePhase.PLAYING || !turnState.currentPlayer.isBot) break
                val action = WingspanBotAi.chooseAction(turnState)
                val startedAt = System.nanoTime()
                val result = if (action != null) {
                    WingspanEngine.applyAction(turnState, action)
                } else {
                    null
                }
                var chosenAction: WingspanAction? = action
                val resolved = if (result != null && result.ok) {
                    result
                } else {
                    WingspanDebug.reportIssue(
                        code = "BOT_ACTION_REJECTED",
                        message = "${turnState.currentPlayer.name} ${action?.let { WingspanDebug.describeAction(it) } ?: "null"} rejected: ${result?.error ?: "no action"}",
                        details = WingspanDebug.stateSummary(turnState),
                    )
                    // Guaranteed-safe fallback: gain food, then draw a card.
                    val fallback = WingspanEngine.applyAction(turnState, WingspanAction.GainFood())
                    if (fallback.ok) {
                        chosenAction = WingspanAction.GainFood()
                        fallback
                    } else {
                        chosenAction = WingspanAction.DrawCards()
                        WingspanEngine.applyAction(turnState, WingspanAction.DrawCards())
                    }
                }
                if (!resolved.ok) {
                    WingspanDebug.reportIssue(
                        code = "BOT_NO_LEGAL_ACTION",
                        message = "Bot turn failed with no legal fallback: ${resolved.error}",
                        details = WingspanDebug.stateSummary(turnState),
                    )
                    _uiState.update { it.copy(isBotThinking = false, lastError = resolved.error) }
                    break
                }
                val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000L
                WingspanDebug.logAction(
                    stateBefore = turnState,
                    action = chosenAction ?: WingspanAction.GainFood(),
                    result = resolved,
                    playerIndex = turnState.currentPlayerIndex,
                    durationMs = elapsedMs,
                    source = "bot_ui",
                )
                WingspanDebug.checkInvariants(resolved.state, origin = "bot_ui#${turnState.actionCounter + 1}")
                commitAuthoritativeState(
                    next = resolved.state,
                    prevUi = _uiState.value,
                    message = resolved.message.ifBlank { null },
                    scheduleBots = false,
                )
                if (resolved.state.phase == GamePhase.GAME_OVER) break
            }
            if (_uiState.value.matchState?.phase != GamePhase.GAME_OVER) {
                _uiState.update { it.copy(isBotThinking = false) }
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(lastError = null, lastMessage = null) }
    }

    fun dismissHandoff() {
        _uiState.update { it.copy(handoffPlayerName = null) }
    }

    private fun emitMatchCompletion(state: WingspanMatchState, ui: WingspanUiState) {
        if (!completedMatchIds.add(state.matchId)) return
        val scores = WingspanEngine.scoreMatch(state)
        val localPlayer = when (ui.playMode) {
            GuildPlayMode.PASS_AND_PLAY -> state.players.firstOrNull { !it.isBot } ?: state.players.firstOrNull()
            else -> state.playerById(ui.localPlayerId) ?: state.players.firstOrNull { !it.isBot } ?: state.players.firstOrNull()
        } ?: return
        val winner = scores.firstOrNull()
        val localScore = scores.firstOrNull { it.playerId == localPlayer.id }
        val localRank = (scores.indexOfFirst { it.playerId == localPlayer.id } + 1).coerceAtLeast(1)
        val won = winner?.playerId == localPlayer.id
        _matchCompletions.tryEmit(
            WingspanMatchCompletion(
                matchId = state.matchId,
                mode = ui.playMode,
                localPlayerId = localPlayer.id,
                localPlayerName = localPlayer.name,
                localAvatarId = localPlayer.avatarId,
                winnerName = winner?.playerName ?: localPlayer.name,
                wonMatch = won,
                localRank = localRank,
                localTotalVp = localScore?.total ?: 0,
                birdsPlaced = localPlayer.totalBirds(),
                eggsLaid = localPlayer.totalEggs(),
                bonusMatches = localScore?.bonusPoints ?: 0,
                playerCount = state.players.size,
                allExpansions = state.expansions.size == WingspanExpansion.entries.size,
                onlineRoomCode = ui.activeOnlineRoomCode,
            )
        )
        _missionEvents.tryEmit(
            MissionEvent.MatchFinished(
                gameId = GameCatalog.WINGSPAN_ID,
                won = won,
                completedMonopolies = 0,
            )
        )
    }

    // -------------------------------------------------------------------------
    // Online Cloud Rooms (Firestore)
    // -------------------------------------------------------------------------

    fun syncOnlineRoom(room: OnlineRoomSummary?) {
        if (room == null || room.gameId != GameCatalog.WINGSPAN_ID) {
            if (_uiState.value.isOnline) {
                detachOnlineRuntime()
                currentStateRevision = 0
                _uiState.update {
                    it.copy(
                        matchState = null,
                        activeOnlineRoomCode = null,
                        activeOnlineHostUid = null,
                        isBotThinking = false,
                        playMode = GuildPlayMode.PASS_AND_PLAY,
                    )
                }
            }
            return
        }
        val ui = _uiState.value
        if (ui.matchState != null && ui.playMode != GuildPlayMode.ONLINE) {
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
            if (uid != null && room.status == "IN_PROGRESS" && room.hostUid != uid) {
                reclaimLocalOnlineSeat()
            }
        }
    }

    fun attachToOnlineRoom(room: OnlineRoomSummary) {
        val uid = currentUid()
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
        if (room.status != "IN_PROGRESS" && room.status != "FINISHED") {
            val prevMatch = _uiState.value.matchState
            if ((prevMatch != null && prevMatch.matchId != room.roomCode) || (room.status == "LOBBY" && prevMatch != null)) {
                currentStateRevision = 0
                _uiState.update { it.copy(matchState = null, handoffPlayerName = null, lastError = null) }
            }
            ensureOnlineHostRuntime(room, uid)
            return
        }
        val decoded = WingspanStateCodec.fromFirestoreBoardState(room.rawBoardState)
        if (decoded == null) {
            ensureOnlineHostRuntime(room, uid)
            return
        }
        val current = _uiState.value.matchState
        if (current != null && current.matchId == decoded.state.matchId && decoded.revision <= currentStateRevision) {
            ensureOnlineHostRuntime(room, uid)
            return
        }
        currentStateRevision = decoded.revision
        humanPlayerIds.clear()
        humanPlayerIds.addAll(decoded.state.players.filter { !it.isBot }.map { it.id })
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
            )
        }
        ensureOnlineHostRuntime(room, uid)
        if (decoded.state.phase == GamePhase.GAME_OVER) {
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
            postError("Sign in to start an online Wingspan match.")
            return
        }
        if (room.hostUid != uid || room.gameId != GameCatalog.WINGSPAN_ID || room.status != "LOBBY") return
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
        val seats = base.take(5).mapIndexed { idx, seat ->
            WingspanSeatDraft(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                colorHex = WingspanUiState.SEAT_COLORS[idx % WingspanUiState.SEAT_COLORS.size],
                isBot = seat.isBot,
                botLevel = 2,
            )
        }
        val deduped = PlayerNameUtils.deduplicateNames(
            items = seats,
            nameSelector = { it.name },
            fallbackPrefix = "Naturalist",
            updater = { seat, unique -> seat.copy(name = unique) },
        )
        val specs = deduped.map {
            SeatConfig(
                id = it.id,
                name = it.name,
                avatarId = it.avatarId,
                colorHex = it.colorHex,
                isBot = it.isBot,
                botLevel = 2,
            )
        }
        val state = WingspanEngine.createMatch(
            matchId = room.roomCode,
            seed = System.currentTimeMillis() xor matchIdHash(room.roomCode),
            expansions = WingspanUiState.ALL_EXPANSIONS,
            seats = specs,
        )
        latestOnlineRoom = room
        activeOnlineRoster = deduped.mapIndexed { idx, seat ->
            LobbySeat(
                id = seat.id,
                name = seat.name,
                colorIndex = idx,
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                host = idx == 0,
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
                expansions = WingspanUiState.ALL_EXPANSIONS,
                matchState = state,
                isBotThinking = false,
                lastError = null,
                lastMessage = null,
                activeOnlineRoomCode = room.roomCode,
                activeOnlineHostUid = room.hostUid,
                disconnectedRecords = emptyMap(),
            )
        }
        viewModelScope.launch {
            try {
                val memberUids = room.memberUids.ifEmpty { state.players.filter { !it.isBot }.map { it.id } }
                firestoreRepo.publishHostRawBoardState(
                    roomCode = room.roomCode,
                    status = "IN_PROGRESS",
                    turnNumber = (state.actionCounter + 1).coerceIn(1, 500),
                    phase = state.phase.name,
                    revision = currentStateRevision,
                    boardMap = WingspanStateCodec.toFirestoreBoardState(state, currentStateRevision),
                    updatedRoster = activeOnlineRoster.ifEmpty { room.roster },
                    gameId = GameCatalog.WINGSPAN_ID,
                    privateSeatPayloads = WingspanStateCodec.encodePrivateSeatPayloads(
                        state = state,
                        revision = currentStateRevision,
                        memberUids = memberUids,
                        hostUid = room.hostUid,
                    ),
                ).onFailure { err ->
                    postError(err.message ?: "Failed to publish Wingspan match.")
                }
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
            if (onlineActionsJob?.isActive != true) {
                startHostOnlineActionObserver(room.roomCode)
            }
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
                if (state != null && (_uiState.value.playMode != GuildPlayMode.ONLINE || state.phase == GamePhase.GAME_OVER)) break
                firestoreRepo.submitRawRoomAction(
                    room = activeRoom,
                    actionType = "WINGSPAN_HEARTBEAT",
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
                if (ui.playMode != GuildPlayMode.ONLINE || state.phase == GamePhase.GAME_OVER) break
                val now = System.currentTimeMillis()
                var records = onlineDisconnectRecords
                for (player in state.players) {
                    if (player.isBot || player.id == room.hostUid || player.id !in humanPlayerIds) continue
                    val lastSeen = onlineMemberLastSeenMs[player.id]
                    if (lastSeen != null && (now - lastSeen) >= 35_000L && player.id !in records) {
                        records = WingspanDisconnectSupport.markDisconnected(records, player.id, now)
                    }
                }
                val (updated, nextRecords) = WingspanDisconnectSupport.evaluateTimeouts(state, records, now)
                onlineDisconnectRecords = nextRecords
                if (nextRecords != ui.disconnectedRecords) {
                    _uiState.update { it.copy(disconnectedRecords = nextRecords) }
                }
                if (updated != state) {
                    commitAuthoritativeState(updated, _uiState.value, null, scheduleBots = true)
                }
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
                actionType = "WINGSPAN_RECLAIM_SEAT",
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
                .collect { envelopes ->
                    processOnlineActions(roomCode, envelopes)
                }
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
        for (envelope in pending) {
            processedOnlineActionIds.add(envelope.actionId)
            when (envelope.action.actionType) {
                "WINGSPAN_HEARTBEAT", "WINGSPAN_RECLAIM_SEAT" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val (restored, cleaned) = WingspanDisconnectSupport.markReconnected(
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
                    firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
                    continue
                }
                "WINGSPAN_DISCONNECT" -> {
                    onlineMemberLastSeenMs.remove(envelope.senderUid)
                    onlineDisconnectRecords = WingspanDisconnectSupport.markDisconnected(
                        records = onlineDisconnectRecords,
                        playerId = envelope.senderUid,
                        nowMs = nowMs,
                    )
                    firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
                    continue
                }
                "WINGSPAN_ACTION" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val (restored, cleaned) = WingspanDisconnectSupport.markReconnected(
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
                else -> {
                    firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
                    continue
                }
            }
            val rawJson = envelope.rawPayload["actionJson"] as? String
            val decoded = rawJson?.let { WingspanStateCodec.decodeAction(it) }
            val active = latest.currentPlayer
            if (decoded != null && !active.isBot && active.id == envelope.senderUid) {
                val reduced = WingspanEngine.applyAction(latest, decoded)
                if (reduced.ok && reduced.state != latest) {
                    latest = reduced.state
                    changed = true
                }
            }
            firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
        }
        if (onlineDisconnectRecords != _uiState.value.disconnectedRecords) {
            _uiState.update { it.copy(disconnectedRecords = onlineDisconnectRecords) }
        }
        if (changed) {
            commitAuthoritativeState(latest, _uiState.value, null, scheduleBots = true)
        }
    }

    private fun publishOnlineState(state: WingspanMatchState, roomCode: String) {
        val room = latestOnlineRoom ?: return
        val finished = state.phase == GamePhase.GAME_OVER
        val memberUids = room.memberUids.ifEmpty { state.players.filter { !it.isBot }.map { it.id } }
        val revision = currentStateRevision
        val winnerUids = if (finished) {
            listOfNotNull(WingspanEngine.scoreMatch(state).firstOrNull()?.playerId).filter { it in memberUids }
        } else {
            null
        }
        viewModelScope.launch {
            firestoreRepo.publishHostRawBoardState(
                roomCode = roomCode,
                status = if (finished) "FINISHED" else "IN_PROGRESS",
                turnNumber = (state.actionCounter + 1).coerceIn(1, 500),
                phase = state.phase.name,
                revision = revision,
                boardMap = WingspanStateCodec.toFirestoreBoardState(state, revision),
                updatedRoster = activeOnlineRoster.ifEmpty { room.roster },
                gameId = GameCatalog.WINGSPAN_ID,
                privateSeatPayloads = WingspanStateCodec.encodePrivateSeatPayloads(
                    state = state,
                    revision = revision,
                    memberUids = memberUids,
                    hostUid = room.hostUid,
                ),
                winnerUids = winnerUids,
                finishedPlayerCount = if (finished) state.players.size else null,
            ).onSuccess {
                if (finished) {
                    onlineActionsJob?.cancel()
                    onlineActionsJob = null
                    onlineWatchdogJob?.cancel()
                    onlineWatchdogJob = null
                    onlineHeartbeatJob?.cancel()
                    onlineHeartbeatJob = null
                }
            }.onFailure { err ->
                postError(err.message ?: "Failed to sync Wingspan state.")
            }
        }
    }

    private fun detachOnlineRuntime() {
        onlineActionsJob?.cancel()
        onlineActionsJob = null
        onlineHeartbeatJob?.cancel()
        onlineHeartbeatJob = null
        onlineWatchdogJob?.cancel()
        onlineWatchdogJob = null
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
        nearbyEndpointToPlayerId.clear()
        _uiState.update { it.copy(playMode = GuildPlayMode.NEARBY_LOCAL, nearbyRoster = emptyList()) }
        nearbyManager.startHosting(
            hostDisplayName = ui.localPlayerName,
            playerId = ui.localPlayerId.ifBlank { "wingspan_host" },
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.WINGSPAN_ID,
            onlineUid = currentUid(),
        )
    }

    fun scanNearbyTables() {
        val ui = _uiState.value
        _uiState.update { it.copy(playMode = GuildPlayMode.NEARBY_LOCAL) }
        nearbyManager.startScanning(
            guestDisplayName = ui.localPlayerName,
            playerId = ui.localPlayerId.ifBlank { "wingspan_guest" },
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.WINGSPAN_ID,
            onlineUid = currentUid(),
        )
    }

    fun connectToNearbyTable(endpointId: String, tableName: String, hostPlayerId: String? = null) {
        nearbyManager.connectToTable(endpointId, tableName, hostPlayerId)
    }

    fun stopNearbySession() {
        nearbyManager.stopAll()
        nearbyEndpointToPlayerId.clear()
        _uiState.update { it.copy(nearbyRoster = emptyList()) }
    }

    fun startNearbyMatchAsHost() {
        val ui = _uiState.value
        if (nearbyState.value.role != NearbyRole.HOST) return
        val hostId = ui.localPlayerId.ifBlank { "wingspan_host" }
        val guestSeats = ui.nearbyRoster
            .filterNot { it.isBot || it.id == hostId }
            .take(4)
            .mapIndexed { idx, seat ->
                WingspanSeatDraft(
                    id = seat.id,
                    name = seat.name,
                    avatarId = seat.avatarId,
                    colorHex = WingspanUiState.SEAT_COLORS[(idx + 1) % WingspanUiState.SEAT_COLORS.size],
                    isBot = false,
                )
            }
        val targetCount = maxOf(1 + guestSeats.size, ui.seats.size).coerceIn(1, 5)
        val botSeats = List((targetCount - 1 - guestSeats.size).coerceAtLeast(0)) { offset ->
            val idx = guestSeats.size + 1 + offset
            WingspanSeatDraft(
                id = "wingspan_bot_$idx",
                name = WingspanUiState.BOT_NAMES[(idx - 1) % WingspanUiState.BOT_NAMES.size],
                avatarId = (idx * 6) % 30,
                colorHex = WingspanUiState.SEAT_COLORS[idx % WingspanUiState.SEAT_COLORS.size],
                isBot = true,
                botLevel = ui.seats.getOrNull(idx)?.botLevel ?: 2,
            )
        }
        val hostSeat = WingspanSeatDraft(
            id = hostId,
            name = ui.localPlayerName,
            avatarId = ui.localAvatarId,
            colorHex = WingspanUiState.SEAT_COLORS[0],
            isBot = false,
        )
        val deduped = PlayerNameUtils.deduplicateNames(
            items = listOf(hostSeat) + guestSeats + botSeats,
            nameSelector = { it.name },
            fallbackPrefix = "Naturalist",
            updater = { seat, unique -> seat.copy(name = unique) },
        )
        val specs = deduped.map {
            SeatConfig(
                id = it.id,
                name = it.name,
                avatarId = it.avatarId,
                colorHex = it.colorHex,
                isBot = it.isBot,
                botLevel = it.botLevel,
            )
        }
        val state = WingspanEngine.createMatch(
            matchId = "wingspan_nearby_${UUID.randomUUID().toString().take(8)}",
            seed = System.currentTimeMillis(),
            expansions = WingspanUiState.ALL_EXPANSIONS,
            seats = specs,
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
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                host = seat.id == hostId,
            )
        }
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.NEARBY_LOCAL,
                expansions = WingspanUiState.ALL_EXPANSIONS,
                matchState = state,
                isBotThinking = false,
                nearbyRoster = deduped.filter { seat -> seat.id != hostId }.mapIndexed { idx, seat ->
                    LobbySeat(
                        id = seat.id,
                        name = seat.name,
                        colorIndex = idx + 1,
                        avatarId = seat.avatarId,
                        isBot = seat.isBot,
                    )
                },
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

    private fun broadcastRedactedNearbyState(state: WingspanMatchState, voiceChatEnabled: Boolean? = null) {
        val endpoints = nearbyState.value.connectedEndpoints.keys.toList()
        if (endpoints.isEmpty()) return
        endpoints.forEach { epId ->
            val viewerId = nearbyEndpointToPlayerId[epId]
            nearbyManager.sendGameStateJsonToEndpoint(
                endpointId = epId,
                gameId = GameCatalog.WINGSPAN_ID,
                stateJson = WingspanStateCodec.encodeRedactedState(state, viewerPlayerId = viewerId, revision = currentStateRevision),
                voiceChatEnabled = voiceChatEnabled,
            )
        }
    }

    private fun observeNearbyPackets() {
        viewModelScope.launch {
            nearbyManager.incomingPackets.collect { (endpointId, packet) ->
                if (packet.gameId != GameCatalog.WINGSPAN_ID) return@collect
                when (packet.type) {
                    "HELLO" -> handleNearbyHello(endpointId, packet)
                    "SEAT_ASSIGNED" -> {
                        val assigned = packet.assignedPlayerId?.takeIf { it.isNotBlank() } ?: return@collect
                        nearbyEndpointToPlayerId[endpointId] = assigned
                        _uiState.update { it.copy(localPlayerId = assigned) }
                    }
                    "ROSTER_SYNC" -> {
                        _uiState.update {
                            it.copy(
                                nearbyRoster = packet.roster ?: it.nearbyRoster,
                                nearbyVoiceChatEnabled = packet.voiceChatEnabled ?: it.nearbyVoiceChatEnabled,
                            )
                        }
                    }
                    "STATE_SYNC" -> {
                        if (nearbyState.value.role == NearbyRole.HOST) return@collect
                        val hostEp = nearbyState.value.hostEndpointId
                        if (hostEp != null && endpointId != hostEp) return@collect
                        val decoded = packet.stateJson?.let { WingspanStateCodec.decodeEnvelope(it) } ?: return@collect
                        val prev = _uiState.value.matchState
                        if (prev != null && prev.matchId == decoded.state.matchId && decoded.revision <= currentStateRevision) return@collect
                        currentStateRevision = decoded.revision
                        _uiState.update {
                            it.copy(
                                playMode = GuildPlayMode.NEARBY_LOCAL,
                                matchState = decoded.state,
                                isBotThinking = false,
                                lastError = null,
                                lastMessage = null,
                            )
                        }
                        if (decoded.state.phase == GamePhase.GAME_OVER) {
                            emitMatchCompletion(decoded.state, _uiState.value)
                        }
                    }
                    "GAME_ACTION" -> {
                        if (nearbyState.value.role != NearbyRole.HOST) return@collect
                        val decoded = packet.actionJson?.let { WingspanStateCodec.decodeAction(it) } ?: return@collect
                        val senderId = nearbyEndpointToPlayerId[endpointId] ?: return@collect
                        applyAuthoritativeAction(decoded, senderId = senderId)
                    }
                }
            }
        }
    }

    private fun handleNearbyHello(endpointId: String, packet: NearbyWirePacket) {
        if (nearbyState.value.role != NearbyRole.HOST) return
        val guestId = packet.senderPlayerId?.takeIf { it.isNotBlank() } ?: "nearby_${endpointId.take(6)}"
        val guestName = packet.senderName?.trim().takeUnless { it.isNullOrBlank() } ?: "Naturalist"
        val guestAvatar = packet.senderAvatarId ?: 1

        val currentState = _uiState.value.matchState
        if (currentState != null) {
            val isKnownSeat = guestId in humanPlayerIds ||
                currentState.players.any { it.id == guestId && !it.isBot }
            if (!isKnownSeat) {
                nearbyEndpointToPlayerId.remove(endpointId)
                nearbyManager.disconnectEndpoint(endpointId)
                return
            }
            nearbyEndpointToPlayerId[endpointId] = guestId
            val (restored, nextRecs) = WingspanDisconnectSupport.markReconnected(
                state = currentState,
                records = _uiState.value.disconnectedRecords,
                playerId = guestId,
                restoreHumanSeat = guestId in humanPlayerIds,
            )
            _uiState.update { it.copy(disconnectedRecords = nextRecs) }
            nearbyManager.sendSeatAssigned(endpointId, GameCatalog.WINGSPAN_ID, guestId)
            if (restored != currentState) {
                commitAuthoritativeState(restored, _uiState.value, null, scheduleBots = true)
            } else {
                broadcastRedactedNearbyState(currentState, voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled)
            }
            return
        }

        nearbyEndpointToPlayerId[endpointId] = guestId

        _uiState.update { ui ->
            val withoutOld = ui.nearbyRoster.filterNot { it.id == guestId }
            val nextRoster = (
                withoutOld + LobbySeat(
                    id = guestId,
                    name = guestName,
                    colorIndex = (withoutOld.size + 1).coerceAtMost(4),
                    avatarId = guestAvatar,
                    isBot = false,
                )
            ).take(4)
            nearbyManager.sendSeatAssigned(endpointId, GameCatalog.WINGSPAN_ID, guestId)
            nearbyManager.broadcastRoster(nextRoster, ui.nearbyVoiceChatEnabled)
            ui.copy(nearbyRoster = nextRoster)
        }
    }

    private fun observeNearbyDisconnects() {
        viewModelScope.launch {
            nearbyManager.disconnectedEndpoints.collect { endpointId ->
                val playerId = nearbyEndpointToPlayerId.remove(endpointId) ?: return@collect
                val ui = _uiState.value
                if (ui.matchState != null && nearbyState.value.role == NearbyRole.HOST) {
                    val nextRecs = WingspanDisconnectSupport.markDisconnected(
                        ui.disconnectedRecords,
                        playerId,
                        System.currentTimeMillis(),
                    )
                    _uiState.update { it.copy(disconnectedRecords = nextRecs) }
                    ensureDisconnectTicker()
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
                if (state.phase == GamePhase.GAME_OVER) break
                if (ui.disconnectedRecords.isEmpty()) continue
                val (updated, nextRecords) = WingspanDisconnectSupport.evaluateTimeouts(
                    state = state,
                    records = ui.disconnectedRecords,
                    nowMs = System.currentTimeMillis(),
                )
                if (nextRecords != ui.disconnectedRecords) {
                    _uiState.update { it.copy(disconnectedRecords = nextRecords) }
                }
                if (updated != state) {
                    commitAuthoritativeState(updated, _uiState.value, null, scheduleBots = true)
                }
            }
        }
    }

    // -----------------------------------------------------------------------
    // Debug engine (debug builds): scenarios, live step, live autoplay
    // -----------------------------------------------------------------------

    fun loadDebugScenario(id: String): Boolean {
        if (!WingspanDebug.isDebugBuild) return false
        val scenario = WingspanDebugScenarios.build(id) ?: run {
            WingspanDebug.log(WingspanDebugCategory.SCENARIO, "Unknown scenario: $id")
            _uiState.update { it.copy(lastError = "Unknown debug scenario: $id") }
            return false
        }
        botJob?.cancel()
        debugAutoplayJob?.cancel()
        detachOnlineRuntime()
        currentStateRevision = 0
        val state = scenario.state
        humanPlayerIds.clear()
        humanPlayerIds.addAll(state.players.filter { !it.isBot }.map { it.id })
        val scenarioSeats = state.players.mapIndexed { idx, p ->
            WingspanSeatDraft(
                id = "ws_$idx",
                name = p.name,
                avatarId = p.avatarId,
                colorHex = p.colorHex,
                isBot = p.isBot,
                botLevel = p.botLevel,
            )
        }
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.PASS_AND_PLAY,
                localPlayerId = state.players.firstOrNull { !it.isBot }?.id ?: state.players.firstOrNull()?.id ?: it.localPlayerId,
                matchState = state,
                isBotThinking = false,
                lastError = null,
                lastMessage = null,
                debugScenarioId = id,
                debugAutoplayActive = false,
                debugStepsPlayed = 0,
                debugRejected = 0,
                debugLastSummary = null,
                expansions = state.expansions,
                seats = scenarioSeats,
            )
        }
        WingspanDebug.log(
            WingspanDebugCategory.SCENARIO,
            "Loaded scenario $id — ${scenario.info.titleEn}",
            WingspanDebug.stateSummary(state),
        )
        WingspanDebug.checkInvariants(state, origin = "scenario:$id")
        return true
    }

    /** Plays a single bot-driven action on the live UI table. */
    fun debugStepOnce(): ActionResult? {
        if (!WingspanDebug.isDebugBuild) return null
        val current = _uiState.value.matchState ?: return null
        if (current.phase != GamePhase.PLAYING) return null
        val result = WingspanDebugRunner.stepOnce(current, source = "debug_step") ?: return null
        _uiState.update {
            it.copy(
                matchState = result.state,
                isBotThinking = false,
                lastError = if (result.ok) null else result.error,
                lastMessage = result.message.ifBlank { null },
                debugStepsPlayed = it.debugStepsPlayed + 1,
                debugRejected = it.debugRejected + if (result.ok) 0 else 1,
            )
        }
        if (result.state.phase == GamePhase.GAME_OVER) {
            finalizeDebugFinishedMatchIfReal(result.state)
        }
        return result
    }

    /**
     * When debug stepping/autoplay finishes a real (non-scenario) local Pass-and-Play match,
     * clear the stale auto-save and publish match completion just like normalized play.
     */
    private fun finalizeDebugFinishedMatchIfReal(state: WingspanMatchState) {
        val ui = _uiState.value
        if (ui.debugScenarioId != null || ui.playMode != GuildPlayMode.PASS_AND_PLAY) return
        if (state.phase != GamePhase.GAME_OVER) return
        persistLocalMatch(state)
        emitMatchCompletion(state, ui)
    }

    /**
     * Runs the current table to GAME_OVER with the smart bot AI, updating the live UI state after
     * every single action so round banners, dialogs, logs and the final ceremony all render.
     */
    fun debugAutoPlayToEnd(speedMs: Long = _uiState.value.debugAutoplaySpeedMs) {
        if (!WingspanDebug.isDebugBuild) return
        botJob?.cancel()
        debugAutoplayJob?.cancel()
        val initial = _uiState.value.matchState ?: return
        if (initial.phase != GamePhase.PLAYING) {
            WingspanDebug.log(WingspanDebugCategory.SCENARIO, "Autoplay skipped: match already over")
            return
        }
        val delayMs = speedMs.coerceIn(10L, 2_000L)
        _uiState.update {
            it.copy(
                debugAutoplayActive = true,
                debugAutoplaySpeedMs = delayMs,
                isBotThinking = false,
                lastError = null,
            )
        }
        WingspanDebug.log(
            WingspanDebugCategory.SCENARIO,
            "Live autoplay start",
            "speed=${delayMs}ms " + WingspanDebug.stateSummary(initial),
        )
        debugAutoplayJob = viewModelScope.launch {
            var steps = 0
            var rejected = 0
            try {
                while (_uiState.value.debugAutoplayActive) {
                    val latest = _uiState.value.matchState ?: break
                    if (latest.phase != GamePhase.PLAYING) break
                    val result = WingspanDebugRunner.stepOnce(latest, source = "ui_autoplay")
                    if (result == null) {
                        rejected += 1
                        WingspanDebug.reportIssue(
                            code = "AUTOPLAY_STALLED",
                            message = "Autoplay stalled at ${WingspanDebug.stateSummary(latest)}",
                        )
                        break
                    }
                    if (!result.ok) rejected += 1
                    steps += 1
                    _uiState.update {
                        it.copy(
                            matchState = result.state,
                            debugStepsPlayed = it.debugStepsPlayed + 1,
                            debugRejected = it.debugRejected + if (result.ok) 0 else 1,
                            lastMessage = result.message.ifBlank { it.lastMessage },
                            lastError = null,
                        )
                    }
                    delay(delayMs)
                }
            } finally {
                val finalState = _uiState.value.matchState
                val over = finalState?.phase == GamePhase.GAME_OVER
                val summary = if (finalState != null) {
                    "steps=$steps rejected=$rejected phase=${finalState.phase} round=${finalState.round} " +
                        "scores=" + WingspanEngine.scoreMatch(finalState).joinToString { "#${it.rank} ${it.playerName}=${it.total}" } +
                        " issues=${WingspanDebug.issues.value.takeLast(6).joinToString("; ") { "[${it.code}] ${it.message}" }}"
                } else {
                    "steps=$steps rejected=$rejected state=null"
                }
                WingspanDebug.log(
                    WingspanDebugCategory.SCENARIO,
                    if (over) "Live autoplay finished: GAME_OVER" else "Live autoplay stopped",
                    summary,
                )
                _uiState.update {
                    it.copy(
                        debugAutoplayActive = false,
                        isBotThinking = false,
                        debugLastSummary = summary,
                    )
                }
                if (over && finalState != null) {
                    finalizeDebugFinishedMatchIfReal(finalState)
                }
            }
        }
    }

    fun debugStopAutoPlay() {
        if (!WingspanDebug.isDebugBuild) return
        debugAutoplayJob?.cancel()
        debugAutoplayJob = null
        _uiState.update { it.copy(debugAutoplayActive = false) }
        WingspanDebug.log(
            WingspanDebugCategory.SCENARIO,
            "Live autoplay stopped by user",
            WingspanDebug.stateSummary(_uiState.value.matchState ?: return),
        )
    }

    fun setDebugAutoplaySpeed(speedMs: Long) {
        _uiState.update { it.copy(debugAutoplaySpeedMs = speedMs.coerceIn(10L, 2_000L)) }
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
}
