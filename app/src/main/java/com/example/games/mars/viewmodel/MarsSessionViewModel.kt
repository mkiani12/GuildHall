package com.example.games.mars.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.BoardSfx
import com.example.core.audio.GuildSoundManager
import com.example.core.missions.MissionEvent
import com.example.core.multiplayer.firebase.FirestoreOnlineRepository
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyConnectionsManager
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.multiplayer.nearby.NearbySeatReconciler
import com.example.core.profile.UserPreferencesStore
import com.example.core.registry.GameCatalog
import com.example.games.chinatown.model.LobbySeat
import com.example.games.mars.engine.MarsBotAi
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsActionKind
import com.example.games.mars.model.MarsAward
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsMilestone
import com.example.games.mars.model.MarsPayment
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerAction
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsSeatConfig
import com.example.games.mars.model.MarsStandardProject
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

enum class MarsDeckTab {
    HAND,
    TABLEAU,
    PROJECTS,
    MILESTONES,
}

data class MarsMatchCompletionSummary(
    val sessionId: String,
    val mode: String,
    val localPlayerId: String,
    val localPlayerName: String,
    val winnerName: String,
    val localVp: Int,
    val localTr: Int,
    val localRank: Int,
    val playerCount: Int,
    val generationsPlayed: Int,
    val wonMatch: Boolean,
    val isSolo: Boolean,
    val onlineRoomCode: String? = null,
)

data class MarsUiState(
    val localPlayerId: String = "mars_${UUID.randomUUID().toString().take(8)}",
    val localDisplayName: String = "Mission Director",
    val localAvatarId: Int = 0,
    // Pass & Play / Solo Setup
    val isSoloSelected: Boolean = false,
    val corporateEraEnabled: Boolean = true,
    val draftEnabled: Boolean = true,
    val passAndPlaySeats: List<LobbySeat> = listOf(
        LobbySeat("mp1", "Director", 0, ready = true, host = true, avatarId = 0, isBot = false),
        LobbySeat("mp2", "Ares Dynamics", 1, ready = true, host = false, avatarId = 6, isBot = true),
        LobbySeat("mp3", "Helios Corp", 2, ready = true, host = false, avatarId = 12, isBot = true),
    ),
    // Nearby Local Setup
    val nearbyRoster: List<LobbySeat> = emptyList(),
    val nearbyVoiceChatEnabled: Boolean = true,
    // Active Match State
    val matchState: MarsMatchState? = null,
    val viewingPlayerId: String? = null,
    val privacyCurtainForPlayerId: String? = null,
    val activeOnlineRoomCode: String? = null,
    val activeOnlineHostUid: String? = null,
    // Interactive UI Panels
    val selectedTab: MarsDeckTab = MarsDeckTab.HAND,
    val inspectedCardId: String? = null,
    val paymentDialogCardId: String? = null,
    val showRulesSheet: Boolean = false,
    val showLogSheet: Boolean = false,
    val showOpponentsSheet: Boolean = false,
    val isBotThinking: Boolean = false,
    val bannerMessage: String? = null,
)

object MarsStateCodec {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val stateAdapter = moshi.adapter(MarsMatchState::class.java)
    private val actionAdapter = moshi.adapter(MarsPlayerAction::class.java)

    fun encodeState(state: MarsMatchState): String = stateAdapter.toJson(state)
    fun decodeState(raw: String): MarsMatchState? = runCatching { stateAdapter.fromJson(raw) }.getOrNull()
    fun encodeAction(action: MarsPlayerAction): String = actionAdapter.toJson(action)
    fun decodeAction(raw: String): MarsPlayerAction? = runCatching { actionAdapter.fromJson(raw) }.getOrNull()
}

class MarsSessionViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        val SEAT_COLORS = listOf(
            0xFFE08E45L, // Terracotta Copper
            0xFF3FA9F5L, // Orbital Cerulean
            0xFF4CC97EL, // Biosphere Emerald
            0xFFE05263L, // Crimson Mars
            0xFFB07CE8L, // Phobos Violet
        )
    }

    private val prefs = UserPreferencesStore(application)
    val nearbyManager = NearbyConnectionsManager.shared(application)
    private var cachedFirestoreRepo: FirestoreOnlineRepository? = null
    private var sharedSoundManager: GuildSoundManager? = null

    private fun getFirestoreRepo(): FirestoreOnlineRepository? {
        cachedFirestoreRepo?.let { return it }
        return runCatching { FirestoreOnlineRepository(getApplication()) }
            .getOrNull()
            ?.also { cachedFirestoreRepo = it }
    }

    private fun currentOnlineUser() = runCatching { Firebase.auth.currentUser }.getOrNull()

    private val _uiState = MutableStateFlow(MarsUiState())
    val uiState: StateFlow<MarsUiState> = _uiState.asStateFlow()

    val nearbyState: StateFlow<NearbyConnectionUiState> = nearbyManager.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NearbyConnectionUiState())

    private val _missionEvents = MutableSharedFlow<MissionEvent>(extraBufferCapacity = 32)
    val missionEvents: SharedFlow<MissionEvent> = _missionEvents.asSharedFlow()

    private val _matchCompletions = MutableSharedFlow<MarsMatchCompletionSummary>(extraBufferCapacity = 8)
    val matchCompletions: SharedFlow<MarsMatchCompletionSummary> = _matchCompletions.asSharedFlow()

    private var botTurnJob: Job? = null
    private var onlineActionsJob: Job? = null
    private var latestOnlineRoom: OnlineRoomSummary? = null
    private val processedOnlineActionIds = mutableSetOf<String>()
    private val recordedCompletedSessionIds = mutableSetOf<String>()
    private val nearbyEndpointToPlayerId = mutableMapOf<String, String>()
    private val nearbyRawSeats = mutableListOf<LobbySeat>()
    private val isStartingOnlineMatch = AtomicBoolean(false)

    init {
        viewModelScope.launch {
            val persistentId = prefs.getOrCreateDevicePlayerId()
            _uiState.update { cur ->
                if (cur.matchState == null) cur.copy(localPlayerId = persistentId) else cur
            }
        }
        observeNearbyEvents()
    }

    fun attachSoundManager(manager: GuildSoundManager) {
        sharedSoundManager = manager
    }

    fun syncProfile(displayName: String, avatarId: Int) {
        val clean = displayName.trim().ifBlank { "Mission Director" }
        _uiState.update { state ->
            val updatedSeats = state.passAndPlaySeats.mapIndexed { idx, seat ->
                if (idx == 0) seat.copy(name = clean, avatarId = avatarId) else seat
            }
            state.copy(
                localDisplayName = clean,
                localAvatarId = avatarId,
                passAndPlaySeats = updatedSeats,
            )
        }
    }

    // -------------------------------------------------------------------------
    // Setup & Lobby Controls (Solo, Pass & Play, Nearby Local)
    // -------------------------------------------------------------------------

    fun setSoloMode(solo: Boolean) {
        _uiState.update { it.copy(isSoloSelected = solo) }
    }

    fun setCorporateEra(enabled: Boolean) {
        _uiState.update { it.copy(corporateEraEnabled = enabled) }
    }

    fun setDraftEnabled(enabled: Boolean) {
        _uiState.update { it.copy(draftEnabled = enabled) }
    }

    fun setPassAndPlayPlayerCount(count: Int) {
        val clamped = count.coerceIn(2, 5)
        val botNames = listOf("Ares Dynamics", "Helios Corp", "Valles Syndicate", "Olympus Labs")
        _uiState.update { cur ->
            val existing = cur.passAndPlaySeats
            val next = (0 until clamped).map { idx ->
                existing.getOrNull(idx) ?: LobbySeat(
                    id = "mp${idx + 1}",
                    name = botNames.getOrElse(idx - 1) { "Corp ${idx + 1}" },
                    colorIndex = idx,
                    ready = true,
                    host = idx == 0,
                    avatarId = (idx * 5) % 24,
                    isBot = idx > 0,
                )
            }
            cur.copy(passAndPlaySeats = next, isSoloSelected = false)
        }
    }

    fun updatePassAndPlaySeatName(index: Int, name: String) {
        _uiState.update { cur ->
            cur.copy(
                passAndPlaySeats = cur.passAndPlaySeats.mapIndexed { idx, seat ->
                    if (idx == index) seat.copy(name = name.take(24)) else seat
                },
            )
        }
    }

    fun togglePassAndPlaySeatBot(index: Int) {
        if (index == 0) return
        _uiState.update { cur ->
            cur.copy(
                passAndPlaySeats = cur.passAndPlaySeats.mapIndexed { idx, seat ->
                    if (idx == index) seat.copy(isBot = !seat.isBot) else seat
                },
            )
        }
    }

    fun startLocalMatch() {
        val ui = _uiState.value
        val seats = if (ui.isSoloSelected) {
            listOf(
                MarsSeatConfig(
                    id = ui.localPlayerId,
                    name = ui.localDisplayName,
                    avatarId = ui.localAvatarId,
                    colorHex = SEAT_COLORS[0],
                    isBot = false,
                ),
            )
        } else {
            ui.passAndPlaySeats.mapIndexed { idx, seat ->
                MarsSeatConfig(
                    id = if (idx == 0) ui.localPlayerId else seat.id,
                    name = seat.name.ifBlank { "Corp ${idx + 1}" },
                    avatarId = seat.avatarId,
                    colorHex = SEAT_COLORS[idx % SEAT_COLORS.size],
                    isBot = seat.isBot,
                )
            }
        }
        val mode = if (ui.isSoloSelected) MarsPlayMode.SOLO_14_GEN else MarsPlayMode.PASS_AND_PLAY
        val match = MarsRulesEngine.createMatch(
            matchId = "mars_${UUID.randomUUID().toString().take(10)}",
            mode = mode,
            seats = seats,
            corporateEra = ui.corporateEraEnabled,
            draftEnabled = ui.draftEnabled,
        )
        sharedSoundManager?.play(BoardSfx.MILESTONE_FANFARE)
        _uiState.update {
            it.copy(
                matchState = match,
                viewingPlayerId = seats.first().id,
                privacyCurtainForPlayerId = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                selectedTab = MarsDeckTab.HAND,
                bannerMessage = null,
            )
        }
        scheduleBotsIfNeeded(match)
    }

    // -------------------------------------------------------------------------
    // Nearby Local P2P Hosting, Joining & Sync
    // -------------------------------------------------------------------------

    fun hostNearbyTable() {
        val ui = _uiState.value
        nearbyRawSeats.clear()
        nearbyEndpointToPlayerId.clear()
        val hostSeat = LobbySeat(
            id = ui.localPlayerId,
            name = ui.localDisplayName,
            colorIndex = 0,
            ready = true,
            host = true,
            avatarId = ui.localAvatarId,
            onlineUid = currentOnlineUser()?.uid,
        )
        nearbyRawSeats += hostSeat
        _uiState.update { it.copy(nearbyRoster = listOf(hostSeat)) }
        nearbyManager.startHosting(
            hostDisplayName = ui.localDisplayName,
            playerId = ui.localPlayerId,
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.MARS_ID,
            onlineUid = currentOnlineUser()?.uid,
        )
    }

    fun scanNearbyTables() {
        val ui = _uiState.value
        nearbyManager.startScanning(
            guestDisplayName = ui.localDisplayName,
            playerId = ui.localPlayerId,
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.MARS_ID,
            onlineUid = currentOnlineUser()?.uid,
        )
    }

    fun joinNearbyTable(endpointId: String, tableName: String = "Mars Table") {
        nearbyManager.connectToTable(
            endpointId = endpointId,
            tableName = tableName,
        )
    }

    fun toggleNearbyVoiceChat(enabled: Boolean) {
        _uiState.update { it.copy(nearbyVoiceChatEnabled = enabled) }
        if (nearbyManager.state.value.role == NearbyRole.HOST) {
            nearbyManager.broadcastRoster(
                roster = _uiState.value.nearbyRoster,
                voiceChatEnabled = enabled,
            )
        }
    }

    fun addNearbyBotSeat() {
        if (nearbyManager.state.value.role != NearbyRole.HOST) return
        if (nearbyRawSeats.size >= 5) return
        val idx = nearbyRawSeats.size
        val bot = LobbySeat(
            id = "mars_bot_$idx",
            name = "AI Corp $idx",
            colorIndex = idx,
            ready = true,
            host = false,
            avatarId = (idx * 7) % 24,
            isBot = true,
        )
        nearbyRawSeats += bot
        syncNearbyRosterHost()
    }

    fun removeNearbyBotSeat(playerId: String) {
        if (nearbyManager.state.value.role != NearbyRole.HOST) return
        nearbyRawSeats.removeAll { it.id == playerId && it.isBot }
        syncNearbyRosterHost()
    }

    fun startNearbyMatch() {
        if (nearbyManager.state.value.role != NearbyRole.HOST) return
        val ui = _uiState.value
        val roster = ui.nearbyRoster
        if (roster.size < 2) {
            _uiState.update { it.copy(bannerMessage = "Need at least 2 players (or add an AI bot).") }
            return
        }
        val seats = roster.mapIndexed { idx, s ->
            MarsSeatConfig(
                id = s.id,
                name = s.name,
                avatarId = s.avatarId,
                colorHex = SEAT_COLORS[idx % SEAT_COLORS.size],
                isBot = s.isBot,
                onlineUid = s.onlineUid,
            )
        }
        val match = MarsRulesEngine.createMatch(
            matchId = "mars_nearby_${UUID.randomUUID().toString().take(8)}",
            mode = MarsPlayMode.NEARBY_LOCAL,
            seats = seats,
            corporateEra = ui.corporateEraEnabled,
            draftEnabled = ui.draftEnabled,
        )
        nearbyManager.updateHostMatchStatus(inMatch = true)
        _uiState.update {
            it.copy(
                matchState = match,
                viewingPlayerId = ui.localPlayerId,
                privacyCurtainForPlayerId = null,
                bannerMessage = null,
            )
        }
        nearbyManager.broadcastMarsState(MarsStateCodec.encodeState(match), ui.nearbyVoiceChatEnabled)
        scheduleBotsIfNeeded(match)
    }

    fun stopNearbySession() {
        nearbyManager.stopAll()
        nearbyRawSeats.clear()
        nearbyEndpointToPlayerId.clear()
        _uiState.update { it.copy(nearbyRoster = emptyList()) }
    }

    private fun syncNearbyRosterHost() {
        val ui = _uiState.value
        val reconciled = nearbyRawSeats.distinctBy { it.id }.take(5)
        _uiState.update { it.copy(nearbyRoster = reconciled) }
        nearbyManager.broadcastRoster(
            roster = reconciled,
            voiceChatEnabled = ui.nearbyVoiceChatEnabled,
        )
    }

    private fun observeNearbyEvents() {
        viewModelScope.launch {
            nearbyManager.incomingPackets.collect { (endpointId, packet) ->
                if (packet.gameId != GameCatalog.MARS_ID) return@collect
                when (packet.type) {
                    "HELLO" -> {
                        if (nearbyManager.state.value.role == NearbyRole.HOST) {
                            val pid = packet.senderPlayerId ?: "guest_${endpointId.take(6)}"
                            val existingMatch = _uiState.value.matchState
                            if (existingMatch != null) {
                                // Allow reconnect if player was in match
                                if (existingMatch.players.any { it.id == pid }) {
                                    nearbyEndpointToPlayerId[endpointId] = pid
                                    nearbyManager.sendSeatAssigned(endpointId, GameCatalog.MARS_ID, pid)
                                    nearbyManager.sendMarsStateToEndpoint(
                                        endpointId,
                                        MarsStateCodec.encodeState(existingMatch),
                                        _uiState.value.nearbyVoiceChatEnabled,
                                    )
                                } else {
                                    nearbyManager.sendJoinRejected(endpointId, GameCatalog.MARS_ID, "Match already started.")
                                }
                            } else if (nearbyRawSeats.size >= 5) {
                                nearbyManager.sendJoinRejected(endpointId, GameCatalog.MARS_ID, "Table is full (max 5).")
                            } else {
                                val updated = NearbySeatReconciler.upsertLobbySeat(
                                    currentSeats = nearbyRawSeats.toList(),
                                    incomingPlayerId = pid,
                                    incomingName = packet.senderName ?: "Guest",
                                    incomingAvatarId = packet.senderAvatarId ?: 1,
                                    maxPlayers = 5,
                                    incomingOnlineUid = packet.senderOnlineUid,
                                )
                                nearbyRawSeats.clear()
                                nearbyRawSeats.addAll(updated)
                                nearbyEndpointToPlayerId[endpointId] = pid
                                nearbyManager.sendSeatAssigned(endpointId, GameCatalog.MARS_ID, pid)
                                syncNearbyRosterHost()
                            }
                        }
                    }
                    "ROSTER_SYNC" -> {
                        val roster = packet.roster ?: return@collect
                        _uiState.update {
                            it.copy(
                                nearbyRoster = roster,
                                nearbyVoiceChatEnabled = packet.voiceChatEnabled ?: it.nearbyVoiceChatEnabled,
                            )
                        }
                    }
                    "SEAT_ASSIGNED" -> {
                        val assigned = packet.assignedPlayerId ?: return@collect
                        _uiState.update { it.copy(localPlayerId = assigned, viewingPlayerId = assigned) }
                    }
                    "STATE_SYNC" -> {
                        val raw = packet.marsStateJson ?: return@collect
                        val decoded = MarsStateCodec.decodeState(raw) ?: return@collect
                        _uiState.update {
                            it.copy(
                                matchState = decoded,
                                viewingPlayerId = it.localPlayerId,
                                nearbyVoiceChatEnabled = packet.voiceChatEnabled ?: it.nearbyVoiceChatEnabled,
                            )
                        }
                        maybeEmitMatchCompletion(decoded)
                    }
                    "PLAYER_ACTION" -> {
                        if (nearbyManager.state.value.role == NearbyRole.HOST) {
                            val raw = packet.marsActionJson ?: return@collect
                            val action = MarsStateCodec.decodeAction(raw) ?: return@collect
                            applyAuthoritativeAction(action)
                        }
                    }
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Live Online Room Synchronization (Firestore)
    // -------------------------------------------------------------------------

    fun syncOnlineRoom(room: OnlineRoomSummary?) {
        latestOnlineRoom = room
        if (room == null || room.gameId != GameCatalog.MARS_ID) {
            onlineActionsJob?.cancel()
            onlineActionsJob = null
            if (_uiState.value.activeOnlineRoomCode != null || _uiState.value.matchState?.matchId?.startsWith("mars_online_") == true) {
                _uiState.update { cur ->
                    val clearedStale = if (
                        cur.matchState?.mode == MarsPlayMode.ONLINE ||
                        cur.matchState?.matchId?.startsWith("mars_online_") == true
                    ) {
                        null
                    } else {
                        cur.matchState
                    }
                    cur.copy(
                        activeOnlineRoomCode = null,
                        activeOnlineHostUid = null,
                        matchState = clearedStale,
                    )
                }
            }
            return
        }

        val uid = currentOnlineUser()?.uid ?: return
        if (room.status == "LOBBY") {
            _uiState.update { cur ->
                val clearedStale = if (
                    cur.matchState?.mode == MarsPlayMode.ONLINE ||
                    cur.matchState?.matchId?.startsWith("mars_online_") == true
                ) {
                    null
                } else {
                    cur.matchState
                }
                cur.copy(
                    activeOnlineRoomCode = room.roomCode,
                    activeOnlineHostUid = room.hostUid,
                    viewingPlayerId = uid,
                    matchState = clearedStale,
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                activeOnlineRoomCode = room.roomCode,
                activeOnlineHostUid = room.hostUid,
                viewingPlayerId = uid,
            )
        }

        // Decode remote state snapshot if room is IN_PROGRESS or FINISHED
        val marsJson = room.rawBoardState["marsStateJson"] as? String
        if (!marsJson.isNullOrBlank()) {
            val decoded = MarsStateCodec.decodeState(marsJson)
            val current = _uiState.value.matchState
            if (decoded != null && (current == null || decoded.revision >= current.revision || current.matchId != decoded.matchId)) {
                _uiState.update { it.copy(matchState = decoded, viewingPlayerId = uid) }
                maybeEmitMatchCompletion(decoded)
                if (room.hostUid == uid) {
                    scheduleBotsIfNeeded(decoded)
                }
            }
        }

        // If host, observe incoming online actions subcollection
        if (room.hostUid == uid && room.status == "IN_PROGRESS" && onlineActionsJob == null) {
            startHostOnlineActionObserver(room.roomCode)
        }
    }

    fun startOnlineMatchAsHost(room: OnlineRoomSummary) {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        if (room.hostUid != uid || room.gameId != GameCatalog.MARS_ID || room.status != "LOBBY") return
        if (!isStartingOnlineMatch.compareAndSet(false, true)) return
        val ui = _uiState.value
        val seats = room.roster.mapIndexed { idx, seat ->
            MarsSeatConfig(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                colorHex = SEAT_COLORS[idx % SEAT_COLORS.size],
                isBot = seat.isBot,
                onlineUid = seat.id.takeIf { !seat.isBot },
            )
        }.ifEmpty {
            listOf(
                MarsSeatConfig(uid, ui.localDisplayName, ui.localAvatarId, SEAT_COLORS[0], false, uid),
            )
        }

        val match = MarsRulesEngine.createMatch(
            matchId = "mars_online_${room.roomCode}",
            mode = if (seats.size == 1) MarsPlayMode.SOLO_14_GEN else MarsPlayMode.ONLINE,
            seats = seats,
            corporateEra = ui.corporateEraEnabled,
            draftEnabled = ui.draftEnabled,
        )
        viewModelScope.launch {
            try {
                val status = if (match.phase == MarsPhase.MARS_GAME_OVER) "FINISHED" else "IN_PROGRESS"
                repo.publishHostRawBoardState(
                    roomCode = room.roomCode,
                    status = status,
                    turnNumber = match.generation.coerceIn(1, 500),
                    phase = match.phase.name,
                    revision = match.revision,
                    boardMap = mapOf("marsStateJson" to MarsStateCodec.encodeState(match)),
                ).onSuccess {
                    _uiState.update {
                        it.copy(
                            matchState = match,
                            viewingPlayerId = uid,
                            activeOnlineRoomCode = room.roomCode,
                            activeOnlineHostUid = room.hostUid,
                        )
                    }
                    startHostOnlineActionObserver(room.roomCode)
                    scheduleBotsIfNeeded(match)
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(bannerMessage = err.message ?: "Failed to launch Terraforming Mars match.")
                    }
                }
            } finally {
                isStartingOnlineMatch.set(false)
            }
        }
    }

    private fun startHostOnlineActionObserver(roomCode: String) {
        onlineActionsJob?.cancel()
        val repo = getFirestoreRepo() ?: return
        onlineActionsJob = viewModelScope.launch {
            repo.observeRoomActions(roomCode)
                .catch { e -> if (e is CancellationException) throw e }
                .collect { actions ->
                    for (env in actions) {
                        if (env.processed || env.actionId in processedOnlineActionIds) continue
                        val rawJson = env.rawPayload["marsActionJson"] as? String ?: continue
                        val parsed = MarsStateCodec.decodeAction(rawJson) ?: continue
                        processedOnlineActionIds += env.actionId
                        applyAuthoritativeAction(parsed)
                        repo.markActionProcessed(roomCode, env.actionId)
                    }
                }
        }
    }

    private fun commitOnlineStateToFirestore(roomCode: String, state: MarsMatchState) {
        val repo = getFirestoreRepo() ?: return
        val status = if (state.phase == MarsPhase.MARS_GAME_OVER) "FINISHED" else "IN_PROGRESS"
        viewModelScope.launch {
            repo.publishHostRawBoardState(
                roomCode = roomCode,
                status = status,
                turnNumber = state.generation.coerceIn(1, 500),
                phase = state.phase.name,
                revision = state.revision,
                boardMap = mapOf("marsStateJson" to MarsStateCodec.encodeState(state)),
            )
        }
    }

    // -------------------------------------------------------------------------
    // Player Actions Dispatch (Routes Local / Nearby / Online Seamlessly)
    // -------------------------------------------------------------------------

    fun dispatchAction(action: MarsPlayerAction) {
        val state = _uiState.value.matchState ?: return
        when (state.mode) {
            MarsPlayMode.SOLO_14_GEN, MarsPlayMode.PASS_AND_PLAY -> applyAuthoritativeAction(action)
            MarsPlayMode.NEARBY_LOCAL -> {
                if (nearbyManager.state.value.role == NearbyRole.HOST) {
                    applyAuthoritativeAction(action)
                } else {
                    nearbyManager.sendMarsActionToHost(MarsStateCodec.encodeAction(action))
                }
            }
            MarsPlayMode.ONLINE -> {
                val roomCode = _uiState.value.activeOnlineRoomCode ?: return
                val uid = currentOnlineUser()?.uid ?: return
                if (_uiState.value.activeOnlineHostUid == uid) {
                    applyAuthoritativeAction(action)
                } else {
                    val room = latestOnlineRoom ?: return
                    val repo = getFirestoreRepo() ?: return
                    viewModelScope.launch {
                        repo.submitRawRoomAction(
                            room = room,
                            actionType = "MARS_${action.kind.name}",
                            payloadMap = mapOf("marsActionJson" to MarsStateCodec.encodeAction(action)),
                        )
                    }
                }
            }
        }
    }

    private fun applyAuthoritativeAction(action: MarsPlayerAction) {
        val current = _uiState.value.matchState ?: return
        val result = MarsRulesEngine.applyAction(current, action)
        result.fold(
            onSuccess = { next ->
                playAudioCueForTransition(current, next, action)
                emitMissionEventsForAction(current, next, action)

                // Handle Pass & Play privacy curtain between distinct human seats
                val nextHumanViewId = resolveViewingPlayerId(current, next)
                val showCurtain = next.mode == MarsPlayMode.PASS_AND_PLAY &&
                    next.players.count { !it.isBot } >= 2 &&
                    next.phase != MarsPhase.MARS_GAME_OVER &&
                    nextHumanViewId != null &&
                    nextHumanViewId != _uiState.value.viewingPlayerId

                _uiState.update {
                    it.copy(
                        matchState = next,
                        viewingPlayerId = nextHumanViewId ?: it.viewingPlayerId,
                        privacyCurtainForPlayerId = if (showCurtain) nextHumanViewId else null,
                        paymentDialogCardId = null,
                        inspectedCardId = null,
                        bannerMessage = null,
                    )
                }

                // Sync across network if needed
                if (next.mode == MarsPlayMode.NEARBY_LOCAL && nearbyManager.state.value.role == NearbyRole.HOST) {
                    nearbyManager.broadcastMarsState(MarsStateCodec.encodeState(next), _uiState.value.nearbyVoiceChatEnabled)
                } else if (next.mode == MarsPlayMode.ONLINE) {
                    _uiState.value.activeOnlineRoomCode?.let { code -> commitOnlineStateToFirestore(code, next) }
                }

                maybeEmitMatchCompletion(next)
                scheduleBotsIfNeeded(next)
            },
            onFailure = { err ->
                _uiState.update { it.copy(bannerMessage = err.message ?: "Action not allowed.") }
            },
        )
    }

    private fun resolveViewingPlayerId(prev: MarsMatchState, next: MarsMatchState): String? {
        if (next.mode == MarsPlayMode.NEARBY_LOCAL) return _uiState.value.localPlayerId
        if (next.mode == MarsPlayMode.ONLINE) return currentOnlineUser()?.uid ?: _uiState.value.viewingPlayerId
        if (next.mode == MarsPlayMode.SOLO_14_GEN) return next.players.firstOrNull()?.id

        // Pass & Play: follow the active human player!
        return when (next.phase) {
            MarsPhase.MARS_CORP_SELECT -> next.players.firstOrNull { !it.isBot && !it.setupConfirmed }?.id
                ?: next.players.firstOrNull { !it.isBot }?.id
            MarsPhase.MARS_RESEARCH_DRAFT -> next.players.firstOrNull { !it.isBot && it.draftSubmittedPickId == null && it.draftPackIds.isNotEmpty() }?.id
                ?: next.players.firstOrNull { !it.isBot }?.id
            MarsPhase.MARS_RESEARCH_BUY -> next.players.firstOrNull { !it.isBot && !it.researchConfirmed }?.id
                ?: next.players.firstOrNull { !it.isBot }?.id
            else -> {
                val active = next.activePlayer
                if (active != null && !active.isBot) active.id else _uiState.value.viewingPlayerId
            }
        }
    }

    private fun scheduleBotsIfNeeded(state: MarsMatchState) {
        botTurnJob?.cancel()
        if (state.phase == MarsPhase.MARS_GAME_OVER) return

        // Only host runs bots in networked modes
        if (state.mode == MarsPlayMode.NEARBY_LOCAL && nearbyManager.state.value.role != NearbyRole.HOST) return
        if (state.mode == MarsPlayMode.ONLINE && _uiState.value.activeOnlineHostUid != currentOnlineUser()?.uid) return

        val botToAct: String? = when {
            state.pendingPrompt != null -> {
                val p = state.playerById(state.pendingPrompt.playerId)
                if (p?.isBot == true) p.id else null
            }
            state.phase == MarsPhase.MARS_CORP_SELECT -> state.players.firstOrNull { it.isBot && !it.setupConfirmed }?.id
            state.phase == MarsPhase.MARS_RESEARCH_DRAFT -> state.players.firstOrNull { it.isBot && it.draftSubmittedPickId == null && it.draftPackIds.isNotEmpty() }?.id
            state.phase == MarsPhase.MARS_RESEARCH_BUY -> state.players.firstOrNull { it.isBot && !it.researchConfirmed }?.id
            state.phase == MarsPhase.MARS_ACTION || state.phase == MarsPhase.MARS_FINAL_GREENERY -> {
                val active = state.activePlayer
                if (active?.isBot == true) active.id else null
            }
            else -> null
        }

        if (botToAct == null) {
            _uiState.update { it.copy(isBotThinking = false) }
            return
        }

        _uiState.update { it.copy(isBotThinking = true) }
        botTurnJob = viewModelScope.launch {
            delay(550L)
            val latest = _uiState.value.matchState ?: return@launch
            val move = MarsBotAi.chooseNextAction(latest, botToAct)
            if (move != null) {
                applyAuthoritativeAction(move)
            } else {
                _uiState.update { it.copy(isBotThinking = false) }
            }
        }
    }

    private fun playAudioCueForTransition(prev: MarsMatchState, next: MarsMatchState, action: MarsPlayerAction) {
        val sfx = when {
            next.phase == MarsPhase.MARS_GAME_OVER -> BoardSfx.MILESTONE_FANFARE
            next.temperature > prev.temperature || next.oxygen > prev.oxygen || next.oceansPlaced > prev.oceansPlaced -> BoardSfx.MILESTONE_FANFARE
            action.kind == MarsActionKind.CLAIM_MILESTONE || action.kind == MarsActionKind.FUND_AWARD -> BoardSfx.TRADE_ACCEPTED
            action.kind == MarsActionKind.RESOLVE_HEX_PROMPT -> BoardSfx.TILE_PLACE
            action.kind == MarsActionKind.PLAY_PROJECT_CARD -> BoardSfx.DRAW_TILES
            next.generation > prev.generation -> BoardSfx.TRADE_ACCEPTED
            else -> BoardSfx.BUTTON_CLICK
        }
        sharedSoundManager?.play(sfx)
    }

    private fun emitMissionEventsForAction(prev: MarsMatchState, next: MarsMatchState, action: MarsPlayerAction) {
        val viewerId = _uiState.value.viewingPlayerId ?: return
        if (action.playerId != viewerId) return
        if (action.kind == MarsActionKind.PLAY_PROJECT_CARD) {
            _missionEvents.tryEmit(MissionEvent.MarsProjectPlayed(1))
        }
        val globalDelta = ((next.temperature - prev.temperature) / 2).coerceAtLeast(0) +
            (next.oxygen - prev.oxygen).coerceAtLeast(0) +
            (next.oceansPlaced - prev.oceansPlaced).coerceAtLeast(0)
        if (globalDelta > 0) {
            _missionEvents.tryEmit(MissionEvent.MarsTerraformRaised(globalDelta))
        }
        if (action.kind != MarsActionKind.UNDO_MILESTONE_OR_AWARD && next.pendingTurnAwardUndos.isEmpty()) {
            val finalizedMilestones = prev.pendingTurnAwardUndos.count {
                it.playerId == viewerId && it.milestone != null
            } + if (action.kind == MarsActionKind.CLAIM_MILESTONE &&
                prev.pendingTurnAwardUndos.none { it.playerId == viewerId && it.milestone == action.milestone }
            ) 1 else 0
            if (finalizedMilestones > 0) {
                _missionEvents.tryEmit(MissionEvent.MarsMilestoneClaimed(finalizedMilestones))
            }
        }
    }

    private fun maybeEmitMatchCompletion(state: MarsMatchState) {
        if (state.phase != MarsPhase.MARS_GAME_OVER) return
        if (!recordedCompletedSessionIds.add(state.matchId)) return
        val standings = state.finalStandings.ifEmpty { MarsRulesEngine.calculateVpStandings(state) }
        val localId = _uiState.value.viewingPlayerId ?: state.players.firstOrNull()?.id ?: return
        val localRow = standings.firstOrNull { it.playerId == localId } ?: standings.firstOrNull() ?: return
        val winner = standings.firstOrNull() ?: localRow
        val won = if (state.mode == MarsPlayMode.SOLO_14_GEN) state.soloVictory == true else localRow.rank == 1

        _missionEvents.tryEmit(
            MissionEvent.MatchFinished(
                gameId = GameCatalog.MARS_ID,
                won = won,
                completedMonopolies = 0,
            ),
        )
        _matchCompletions.tryEmit(
            MarsMatchCompletionSummary(
                sessionId = state.matchId,
                mode = state.mode.name,
                localPlayerId = localId,
                localPlayerName = localRow.playerName,
                winnerName = winner.playerName,
                localVp = localRow.totalVp,
                localTr = localRow.trVp,
                localRank = localRow.rank,
                playerCount = state.players.size,
                generationsPlayed = state.generation,
                wonMatch = won,
                isSolo = state.mode == MarsPlayMode.SOLO_14_GEN,
                onlineRoomCode = _uiState.value.activeOnlineRoomCode,
            ),
        )
    }

    // -------------------------------------------------------------------------
    // UI State Toggles & Helpers
    // -------------------------------------------------------------------------

    fun dismissPrivacyCurtain() = _uiState.update { it.copy(privacyCurtainForPlayerId = null) }
    fun selectTab(tab: MarsDeckTab) = _uiState.update { it.copy(selectedTab = tab) }
    fun inspectCard(cardId: String?) = _uiState.update { it.copy(inspectedCardId = cardId) }
    fun openPaymentDialog(cardId: String?) = _uiState.update { it.copy(paymentDialogCardId = cardId) }
    fun setRulesSheetVisible(visible: Boolean) = _uiState.update { it.copy(showRulesSheet = visible) }
    fun setLogSheetVisible(visible: Boolean) = _uiState.update { it.copy(showLogSheet = visible) }
    fun setOpponentsSheetVisible(visible: Boolean) = _uiState.update { it.copy(showOpponentsSheet = visible) }
    fun clearBanner() = _uiState.update { it.copy(bannerMessage = null) }
    fun playDeckFlipSound() { sharedSoundManager?.play(BoardSfx.DRAW_TILES) }

    fun confirmCorpSelection(playerId: String, corpId: String, cardIds: List<String>) {
        dispatchAction(
            MarsPlayerAction(
                kind = MarsActionKind.CONFIRM_CORP_AND_CARDS,
                playerId = playerId,
                corporationId = corpId,
                cardIds = cardIds,
            ),
        )
    }

    fun pickDraftCard(playerId: String, cardId: String) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.PICK_DRAFT_CARD, playerId = playerId, cardId = cardId))
    }

    fun confirmResearchBuy(playerId: String, cardIds: List<String>) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.CONFIRM_RESEARCH_BUY, playerId = playerId, cardIds = cardIds))
    }

    fun playCard(playerId: String, cardId: String, payment: MarsPayment) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.PLAY_PROJECT_CARD, playerId = playerId, cardId = cardId, payment = payment))
    }

    fun activateCardAction(playerId: String, cardId: String) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.ACTIVATE_CARD_ACTION, playerId = playerId, cardId = cardId))
    }

    fun useStandardProject(playerId: String, project: MarsStandardProject) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.USE_STANDARD_PROJECT, playerId = playerId, standardProject = project))
    }

    fun convertPlantsToGreenery(playerId: String) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.CONVERT_PLANTS_TO_GREENERY, playerId = playerId))
    }

    fun convertHeatToTemp(playerId: String) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.CONVERT_HEAT_TO_TEMP, playerId = playerId))
    }

    fun claimMilestone(playerId: String, milestone: MarsMilestone) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.CLAIM_MILESTONE, playerId = playerId, milestone = milestone))
    }

    fun fundAward(playerId: String, award: MarsAward) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.FUND_AWARD, playerId = playerId, award = award))
    }

    fun undoMilestoneOrAward(
        playerId: String,
        milestone: MarsMilestone? = null,
        award: MarsAward? = null,
    ) {
        dispatchAction(
            MarsPlayerAction(
                kind = MarsActionKind.UNDO_MILESTONE_OR_AWARD,
                playerId = playerId,
                milestone = milestone,
                award = award,
            ),
        )
    }

    fun selectHexForPrompt(playerId: String, hexId: String) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.RESOLVE_HEX_PROMPT, playerId = playerId, hexId = hexId))
    }

    fun selectTargetPlayerForPrompt(playerId: String, targetPlayerId: String) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.RESOLVE_TARGET_PLAYER_PROMPT, playerId = playerId, targetPlayerId = targetPlayerId))
    }

    fun selectCardForPrompt(playerId: String, cardId: String) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.RESOLVE_CARD_PROMPT, playerId = playerId, cardId = cardId))
    }

    fun resolveSellPatents(playerId: String, cardIds: List<String>) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.RESOLVE_SELL_PATENTS, playerId = playerId, cardIds = cardIds))
    }

    fun resolveElectroCatapult(playerId: String, choice: MarsResourceType) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.RESOLVE_ELECTRO_CATAPULT, playerId = playerId, resourceChoice = choice))
    }

    fun skipOptionalPrompt(playerId: String) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.SKIP_OPTIONAL_PROMPT, playerId = playerId))
    }

    fun endTurn(playerId: String) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.END_TURN, playerId = playerId))
    }

    fun passGeneration(playerId: String) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.PASS_GENERATION, playerId = playerId))
    }

    fun finishFinalGreenery(playerId: String) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.FINISH_FINAL_GREENERY, playerId = playerId))
    }

    fun leaveMatch() {
        botTurnJob?.cancel()
        onlineActionsJob?.cancel()
        onlineActionsJob = null
        _uiState.update {
            it.copy(
                matchState = null,
                privacyCurtainForPlayerId = null,
                inspectedCardId = null,
                paymentDialogCardId = null,
                isBotThinking = false,
                bannerMessage = null,
            )
        }
    }
}
