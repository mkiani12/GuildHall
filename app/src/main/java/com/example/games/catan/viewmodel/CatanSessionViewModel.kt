package com.example.games.catan.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.BoardSfx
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
import com.example.games.catan.engine.CatanAudioCueDetector
import com.example.games.catan.engine.CatanDisconnectSupport
import com.example.games.catan.engine.CatanEngine
import com.example.games.catan.engine.CatanSeatSpec
import com.example.games.catan.engine.CatanSmartBotEngine
import com.example.games.catan.model.CatanAction
import com.example.games.catan.model.CatanBoardPreset
import com.example.games.catan.model.CatanBotDifficulty
import com.example.games.catan.model.CatanBuildingKind
import com.example.games.catan.model.CatanCosts
import com.example.games.catan.model.CatanDevCardType
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.model.CatanPhase
import com.example.games.catan.model.CatanResource
import com.example.games.catan.model.CatanRulesConfig
import com.example.games.catan.model.CatanStateCodec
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

enum class CatanBuildTool {
    NONE,
    ROAD,
    SETTLEMENT,
    CITY,
}

enum class CatanTradeTab {
    PLAYER_TRADE,
    MARITIME_BANK,
}

sealed interface CatanBoardPin {
    data class Vertex(val vertexId: Int) : CatanBoardPin
    data class Edge(val edgeId: Int) : CatanBoardPin
    data class Hex(val hexId: Int) : CatanBoardPin
}

data class CatanSeatDraft(
    val id: String,
    val name: String,
    val avatarId: Int,
    val colorIndex: Int,
    val isBot: Boolean,
)

data class CatanTradeDraft(
    val open: Boolean = false,
    val tab: CatanTradeTab = CatanTradeTab.PLAYER_TRADE,
    val targetPlayerId: String? = null, // null = All rivals
    val offering: Map<CatanResource, Int> = emptyMap(),
    val requesting: Map<CatanResource, Int> = emptyMap(),
    val maritimeGive: CatanResource = CatanResource.LUMBER,
    val maritimeReceive: CatanResource = CatanResource.ORE,
    val counterToTradeId: String? = null,
    val counterActorId: String? = null,
) {
    val isCounterMode: Boolean get() = counterToTradeId != null
}

data class CatanMatchCompletion(
    val matchId: String,
    val mode: GuildPlayMode,
    val localPlayerId: String,
    val localPlayerName: String,
    val localAvatarId: Int,
    val winnerName: String,
    val wonMatch: Boolean,
    val localRank: Int,
    val localVictoryPoints: Int,
    val hadLongestRoad: Boolean,
    val hadLargestArmy: Boolean,
    val citiesBuilt: Int,
    val tradesCompleted: Int,
    val playerCount: Int,
    val onlineRoomCode: String? = null,
)

data class CatanUiState(
    val localPlayerId: String = "",
    val localDisplayName: String = "Guild Player",
    val localAvatarId: Int = 0,
    val playMode: GuildPlayMode = GuildPlayMode.PASS_AND_PLAY,
    val playerCount: Int = 4,
    val rules: CatanRulesConfig = CatanRulesConfig(),
    val passAndPlaySeats: List<CatanSeatDraft> = emptyList(),
    val matchState: CatanGameState? = null,
    val viewingPlayerId: String? = null,
    val handoffPlayerName: String? = null,
    val selectedBuildTool: CatanBuildTool = CatanBuildTool.NONE,
    val tradeDraft: CatanTradeDraft = CatanTradeDraft(),
    val showDevCardsSheet: Boolean = false,
    val pendingDevPrompt: CatanDevCardType? = null, // YEAR_OF_PLENTY or MONOPOLY resource picker
    val dismissedDevRevealSeq: Int = 0,
    val showLogsDialog: Boolean = false,
    val showRulesDialog: Boolean = false,
    val showBuildCostsDialog: Boolean = false,
    val showPipHeatmap: Boolean = false,
    val showTacticalStatsSheet: Boolean = false,
    val pendingBoardPin: CatanBoardPin? = null,
    val nearbyRoster: List<LobbySeat> = emptyList(),
    val nearbyVoiceChatEnabled: Boolean = true,
    val activeOnlineRoomCode: String? = null,
    val activeOnlineHostUid: String? = null,
    val disconnectedRecords: Map<String, CatanDisconnectSupport.DisconnectRecord> = emptyMap(),
    val savedLocalMatch: SavedLocalMatchSummary? = null,
    val botThinking: Boolean = false,
    val lastErrorEn: String? = null,
    val lastErrorFa: String? = null,
) {
    val isOnline: Boolean get() = playMode == GuildPlayMode.ONLINE
    val isNearby: Boolean get() = playMode == GuildPlayMode.NEARBY_LOCAL
    val isPassAndPlay: Boolean get() = playMode == GuildPlayMode.PASS_AND_PLAY
}

class CatanSessionViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferencesStore(application)
    private val matchStore = ActiveMatchPersistenceStore(application)
    private val firestoreRepo by lazy { FirestoreOnlineRepository(application) }
    val nearbyManager = NearbyConnectionsManager.shared(application)
    val nearbyState = nearbyManager.state

    private val _uiState = MutableStateFlow(CatanUiState())
    val uiState: StateFlow<CatanUiState> = _uiState.asStateFlow()

    private val _missionEvents = MutableSharedFlow<MissionEvent>(extraBufferCapacity = 8)
    val missionEvents: SharedFlow<MissionEvent> = _missionEvents.asSharedFlow()

    private val _matchCompletions = MutableSharedFlow<CatanMatchCompletion>(extraBufferCapacity = 4)
    val matchCompletions: SharedFlow<CatanMatchCompletion> = _matchCompletions.asSharedFlow()

    private var soundManager: GuildSoundManager? = null
    private var botJob: Job? = null
    private var persistJob: Job? = null
    private var disconnectTickerJob: Job? = null
    private var onlineActionsJob: Job? = null
    private var onlineHeartbeatJob: Job? = null
    private var onlineWatchdogJob: Job? = null
    private var latestOnlineRoom: OnlineRoomSummary? = null
    private var activeOnlineRoster: List<LobbySeat> = emptyList()
    private val processedOnlineActionIds = mutableSetOf<String>()
    private val onlineMemberLastSeenMs = mutableMapOf<String, Long>()
    private var onlineDisconnectRecords: Map<String, CatanDisconnectSupport.DisconnectRecord> = emptyMap()
    private val completedMatchIds = mutableSetOf<String>()
    private val nearbyEndpointToPlayerId = mutableMapOf<String, String>()
    private val isStartingOnlineMatch = AtomicBoolean(false)

    init {
        viewModelScope.launch {
            val localId = prefs.getOrCreateDevicePlayerId()
            val saved = withContext(Dispatchers.IO) {
                matchStore.loadLocalMatchSummary(GameCatalog.CATAN_ID)
            }
            _uiState.update { current ->
                current.copy(
                    localPlayerId = localId,
                    savedLocalMatch = saved,
                    passAndPlaySeats = if (current.passAndPlaySeats.isEmpty()) {
                        defaultSeats(current.playerCount, localId, current.localDisplayName, current.localAvatarId)
                    } else {
                        current.passAndPlaySeats.mapIndexed { idx, s -> if (idx == 0) s.copy(id = localId) else s }
                    },
                )
            }
        }
        observeNearbyPackets()
        observeNearbyDisconnects()
    }

    fun attachSoundManager(manager: GuildSoundManager) {
        soundManager = manager
    }

    fun syncProfile(displayName: String, avatarId: Int) {
        val clean = displayName.trim().ifBlank { "Guild Player" }
        _uiState.update { current ->
            val updated = if (current.passAndPlaySeats.isEmpty()) {
                defaultSeats(current.playerCount, current.localPlayerId, clean, avatarId)
            } else {
                current.passAndPlaySeats.mapIndexed { idx, seat ->
                    if (idx == 0) seat.copy(name = clean, avatarId = avatarId) else seat
                }
            }
            current.copy(localDisplayName = clean, localAvatarId = avatarId, passAndPlaySeats = updated)
        }
    }

    // -------------------------------------------------------------------------
    // Lobby & Rules Settings
    // -------------------------------------------------------------------------

    fun setPlayerCount(count: Int) {
        val clamped = count.coerceIn(3, 6)
        _uiState.update { current ->
            val defaults = defaultSeats(clamped, current.localPlayerId, current.localDisplayName, current.localAvatarId)
            val resized = List(clamped) { idx ->
                current.passAndPlaySeats.getOrNull(idx) ?: defaults[idx]
            }
            current.copy(playerCount = clamped, passAndPlaySeats = resized)
        }
    }

    fun updateSeatName(index: Int, name: String) {
        _uiState.update { current ->
            if (index !in current.passAndPlaySeats.indices) return@update current
            current.copy(
                passAndPlaySeats = current.passAndPlaySeats.mapIndexed { i, s ->
                    if (i == index) s.copy(name = name) else s
                },
            )
        }
    }

    fun toggleSeatBot(index: Int) {
        _uiState.update { current ->
            if (index <= 0 || index !in current.passAndPlaySeats.indices) return@update current
            current.copy(
                passAndPlaySeats = current.passAndPlaySeats.mapIndexed { i, s ->
                    if (i == index) s.copy(isBot = !s.isBot) else s
                },
            )
        }
    }

    fun setBoardPreset(preset: CatanBoardPreset) {
        _uiState.update { it.copy(rules = it.rules.copy(boardPreset = preset)) }
    }

    fun setFriendlyRobber(enabled: Boolean) {
        _uiState.update { it.copy(rules = it.rules.copy(friendlyRobber = enabled)) }
    }

    fun setHarborMasterEnabled(enabled: Boolean) {
        _uiState.update { it.copy(rules = it.rules.copy(harborMasterEnabled = enabled)) }
    }

    fun setGoldHexesEnabled(enabled: Boolean) {
        _uiState.update { it.copy(rules = it.rules.copy(goldHexesEnabled = enabled)) }
    }

    fun setTargetVictoryPoints(vp: Int) {
        _uiState.update { it.copy(rules = it.rules.copy(targetVictoryPoints = vp.coerceIn(8, 14))) }
    }

    fun setBotDifficulty(difficulty: CatanBotDifficulty) {
        _uiState.update { it.copy(rules = it.rules.copy(botDifficulty = difficulty)) }
    }

    fun setNearbyVoiceChatEnabled(enabled: Boolean) {
        _uiState.update { it.copy(nearbyVoiceChatEnabled = enabled) }
    }

    // -------------------------------------------------------------------------
    // Local Pass & Play Lifecycle & Persistence
    // -------------------------------------------------------------------------

    fun refreshSavedLocalMatch() {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                matchStore.loadLocalMatchSummary(GameCatalog.CATAN_ID)
            }
            _uiState.update { it.copy(savedLocalMatch = saved) }
        }
    }

    fun discardSavedLocalMatch() {
        viewModelScope.launch(Dispatchers.IO) {
            matchStore.clearLocalMatch(GameCatalog.CATAN_ID)
        }
        _uiState.update { it.copy(savedLocalMatch = null) }
    }

    fun resumeSavedLocalMatch(): Boolean {
        val record = matchStore.loadLocalMatch(GameCatalog.CATAN_ID) ?: return false
        val decoded = CatanStateCodec.decodeState(record.stateJson) ?: run {
            matchStore.clearLocalMatch(GameCatalog.CATAN_ID)
            return false
        }
        if (decoded.phase == CatanPhase.GAME_OVER) {
            matchStore.clearLocalMatch(GameCatalog.CATAN_ID)
            return false
        }
        detachOnlineRuntime()
        val activeHuman = decoded.players.firstOrNull { it.id == decoded.activePlayer.id && !it.isBot }
            ?: decoded.players.firstOrNull { !it.isBot }
            ?: decoded.players.first()
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.PASS_AND_PLAY,
                matchState = decoded,
                viewingPlayerId = activeHuman.id,
                handoffPlayerName = null,
                selectedBuildTool = CatanBuildTool.NONE,
                tradeDraft = CatanTradeDraft(),
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        scheduleBotsIfNeeded()
        return true
    }

    fun startPassAndPlayMatch() {
        val ui = _uiState.value
        val seats = ui.passAndPlaySeats.ifEmpty {
            defaultSeats(ui.playerCount, ui.localPlayerId, ui.localDisplayName, ui.localAvatarId)
        }.take(ui.playerCount)

        val specs = seats.mapIndexed { idx, s ->
            CatanSeatSpec(
                id = s.id.ifBlank { "catan_p$idx" },
                name = s.name,
                avatarId = s.avatarId,
                colorIndex = idx,
                isBot = s.isBot,
            )
        }
        val state = CatanEngine.createMatch(
            seats = specs,
            rules = ui.rules,
            matchId = "catan_local_${UUID.randomUUID().toString().take(8)}",
        )
        detachOnlineRuntime()
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.PASS_AND_PLAY,
                matchState = state,
                viewingPlayerId = state.players.firstOrNull { p -> !p.isBot }?.id ?: state.players.first().id,
                handoffPlayerName = null,
                selectedBuildTool = CatanBuildTool.NONE,
                tradeDraft = CatanTradeDraft(),
                dismissedDevRevealSeq = 0,
                showDevCardsSheet = false,
                pendingDevPrompt = null,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        persistLocalMatch(state)
        playSfx(BoardSfx.MILESTONE_FANFARE)
        scheduleBotsIfNeeded()
    }

    fun leaveMatch(clearSavedLocal: Boolean = false) {
        botJob?.cancel()
        disconnectTickerJob?.cancel()
        if (_uiState.value.isNearby) {
            nearbyManager.updateHostMatchStatus(false)
            nearbyManager.stopAll()
        }
        detachOnlineRuntime()
        if (clearSavedLocal) {
            viewModelScope.launch(Dispatchers.IO) {
                matchStore.clearLocalMatch(GameCatalog.CATAN_ID)
            }
        }
        _uiState.update {
            it.copy(
                matchState = null,
                handoffPlayerName = null,
                selectedBuildTool = CatanBuildTool.NONE,
                tradeDraft = CatanTradeDraft(),
                showDevCardsSheet = false,
                pendingDevPrompt = null,
                showLogsDialog = false,
                showRulesDialog = false,
                showBuildCostsDialog = false,
                savedLocalMatch = if (clearSavedLocal) null else it.savedLocalMatch,
            )
        }
    }

    // -------------------------------------------------------------------------
    // UI Controls & Direct Tap-on-Board Actions
    // -------------------------------------------------------------------------

    fun dismissHandoff() {
        _uiState.update { it.copy(handoffPlayerName = null) }
        scheduleBotsIfNeeded()
    }

    fun selectBuildTool(tool: CatanBuildTool) {
        _uiState.update { current ->
            val nextTool = if (current.selectedBuildTool == tool) CatanBuildTool.NONE else tool
            current.copy(selectedBuildTool = nextTool, pendingBoardPin = null)
        }
    }

    fun togglePipHeatmap() {
        _uiState.update { it.copy(showPipHeatmap = !it.showPipHeatmap) }
    }

    fun setShowTacticalStatsSheet(show: Boolean) {
        _uiState.update { it.copy(showTacticalStatsSheet = show) }
    }

    fun cancelPendingBoardPin() {
        _uiState.update { it.copy(pendingBoardPin = null) }
    }

    fun openTradeDrawer(tab: CatanTradeTab = CatanTradeTab.PLAYER_TRADE) {
        _uiState.update {
            it.copy(
                tradeDraft = it.tradeDraft.copy(
                    open = true,
                    tab = tab,
                    counterToTradeId = null,
                    counterActorId = null,
                ),
                selectedBuildTool = CatanBuildTool.NONE,
                pendingBoardPin = null,
            )
        }
    }

    fun openCounterTrade(responderId: String, trade: com.example.games.catan.model.CatanTradeOffer) {
        val state = _uiState.value.matchState ?: return
        val responder = state.playerById(responderId) ?: return
        // Pre-populate counter offer: responder gives what proposer wanted (clamped to hand) & asks for what proposer offered
        val initialOffering = trade.requesting.mapNotNull { (res, qty) ->
            val capped = qty.coerceAtMost(responder.resourceCount(res))
            if (capped > 0) res to capped else null
        }.toMap()
        val initialRequesting = trade.offering.filterValues { it > 0 }
        _uiState.update {
            it.copy(
                tradeDraft = it.tradeDraft.copy(
                    open = true,
                    tab = CatanTradeTab.PLAYER_TRADE,
                    targetPlayerId = trade.proposerId,
                    offering = initialOffering,
                    requesting = initialRequesting,
                    counterToTradeId = trade.id,
                    counterActorId = responderId,
                ),
                selectedBuildTool = CatanBuildTool.NONE,
                pendingBoardPin = null,
            )
        }
    }

    fun openMaritimeTradeForHarbor(harbor: com.example.games.catan.model.CatanHarbor) {
        val state = _uiState.value.matchState ?: return
        val actorId = actingPlayerId(_uiState.value, state)
        val actor = actorId?.let { state.playerById(it) }
        val preferredGive = harbor.type.resource() ?: run {
            actor?.let { p ->
                CatanResource.entries.maxByOrNull { res ->
                    val rate = CatanEngine.bestMaritimeRate(state, p.id, res)
                    val count = p.resourceCount(res)
                    (if (count >= rate) 100 else 0) + count * 4 - rate
                }
            } ?: _uiState.value.tradeDraft.maritimeGive
        }
        val preferredReceive = if (_uiState.value.tradeDraft.maritimeReceive == preferredGive) {
            CatanResource.entries.first { it != preferredGive }
        } else {
            _uiState.value.tradeDraft.maritimeReceive
        }
        _uiState.update {
            it.copy(
                tradeDraft = it.tradeDraft.copy(
                    open = true,
                    tab = CatanTradeTab.MARITIME_BANK,
                    maritimeGive = preferredGive,
                    maritimeReceive = preferredReceive,
                    counterToTradeId = null,
                    counterActorId = null,
                ),
                selectedBuildTool = CatanBuildTool.NONE,
                pendingBoardPin = null,
            )
        }
    }

    fun closeTradeDrawer() {
        _uiState.update {
            it.copy(
                tradeDraft = it.tradeDraft.copy(
                    open = false,
                    counterToTradeId = null,
                    counterActorId = null,
                ),
            )
        }
    }

    fun setTradeTab(tab: CatanTradeTab) {
        _uiState.update { it.copy(tradeDraft = it.tradeDraft.copy(tab = tab)) }
    }

    fun setTradeTarget(targetPlayerId: String?) {
        _uiState.update { it.copy(tradeDraft = it.tradeDraft.copy(targetPlayerId = targetPlayerId)) }
    }

    fun adjustTradeOffering(resource: CatanResource, delta: Int) {
        val state = _uiState.value.matchState ?: return
        val actorId = _uiState.value.tradeDraft.counterActorId ?: actingPlayerId(_uiState.value, state) ?: return
        val maxAvail = state.playerById(actorId)?.resourceCount(resource) ?: 0
        _uiState.update { ui ->
            val cur = ui.tradeDraft.offering[resource] ?: 0
            val next = (cur + delta).coerceIn(0, maxAvail)
            val map = ui.tradeDraft.offering.toMutableMap()
            if (next == 0) map.remove(resource) else map[resource] = next
            ui.copy(tradeDraft = ui.tradeDraft.copy(offering = map))
        }
    }

    fun adjustTradeRequesting(resource: CatanResource, delta: Int) {
        _uiState.update { ui ->
            val cur = ui.tradeDraft.requesting[resource] ?: 0
            val next = (cur + delta).coerceIn(0, 8)
            val map = ui.tradeDraft.requesting.toMutableMap()
            if (next == 0) map.remove(resource) else map[resource] = next
            ui.copy(tradeDraft = ui.tradeDraft.copy(requesting = map))
        }
    }

    fun setMaritimeGive(resource: CatanResource) {
        _uiState.update { ui ->
            val recv = if (ui.tradeDraft.maritimeReceive == resource) {
                CatanResource.entries.first { it != resource }
            } else {
                ui.tradeDraft.maritimeReceive
            }
            ui.copy(tradeDraft = ui.tradeDraft.copy(maritimeGive = resource, maritimeReceive = recv))
        }
    }

    fun setMaritimeReceive(resource: CatanResource) {
        _uiState.update { ui ->
            if (resource == ui.tradeDraft.maritimeGive) ui
            else ui.copy(tradeDraft = ui.tradeDraft.copy(maritimeReceive = resource))
        }
    }

    fun setShowDevCardsSheet(show: Boolean) {
        _uiState.update { it.copy(showDevCardsSheet = show) }
    }

    fun openDevCardPrompt(type: CatanDevCardType?) {
        _uiState.update { it.copy(pendingDevPrompt = type, showDevCardsSheet = false) }
    }

    fun dismissDevRevealDialog() {
        val seq = _uiState.value.matchState?.lastDevCardReveal?.seq ?: return
        _uiState.update { it.copy(dismissedDevRevealSeq = seq) }
    }

    fun setShowLogsDialog(show: Boolean) {
        _uiState.update { it.copy(showLogsDialog = show) }
    }

    fun setShowRulesDialog(show: Boolean) {
        _uiState.update { it.copy(showRulesDialog = show) }
    }

    fun setShowBuildCostsDialog(show: Boolean) {
        _uiState.update { it.copy(showBuildCostsDialog = show) }
    }

    fun clearError() {
        _uiState.update { it.copy(lastErrorEn = null, lastErrorFa = null) }
    }

    // -------------------------------------------------------------------------
    // Player Gameplay Actions (with Tap-to-Pin + Second-Tap / Confirm Bar)
    // -------------------------------------------------------------------------

    fun onBoardVertexTapped(vertexId: Int) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        if (state.activePlayer.id != actorId) return

        val action = resolveVertexAction(ui, state, actorId, vertexId) ?: return
        val pin = CatanBoardPin.Vertex(vertexId)
        if (ui.pendingBoardPin == pin) {
            _uiState.update { it.copy(pendingBoardPin = null) }
            executeResolvedBoardAction(action)
        } else {
            _uiState.update { it.copy(pendingBoardPin = pin) }
        }
    }

    fun onBoardEdgeTapped(edgeId: Int) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        if (state.activePlayer.id != actorId) return

        val action = resolveEdgeAction(ui, state, actorId, edgeId) ?: return
        val pin = CatanBoardPin.Edge(edgeId)
        if (ui.pendingBoardPin == pin) {
            _uiState.update { it.copy(pendingBoardPin = null) }
            executeResolvedBoardAction(action)
        } else {
            _uiState.update { it.copy(pendingBoardPin = pin) }
        }
    }

    fun onBoardHexTapped(hexId: Int) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        if (state.phase != CatanPhase.MOVE_ROBBER || state.activePlayer.id != actorId) return
        if (hexId !in CatanEngine.legalRobberHexIds(state, actorId)) return

        val pin = CatanBoardPin.Hex(hexId)
        if (ui.pendingBoardPin == pin) {
            _uiState.update { it.copy(pendingBoardPin = null) }
            dispatchAction(CatanAction.MoveRobber(actorId, hexId))
        } else {
            _uiState.update { it.copy(pendingBoardPin = pin) }
        }
    }

    fun confirmPendingBoardPin() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        val pin = ui.pendingBoardPin ?: return
        _uiState.update { it.copy(pendingBoardPin = null) }

        val action = when (pin) {
            is CatanBoardPin.Vertex -> resolveVertexAction(ui, state, actorId, pin.vertexId)
            is CatanBoardPin.Edge -> resolveEdgeAction(ui, state, actorId, pin.edgeId)
            is CatanBoardPin.Hex -> if (state.phase == CatanPhase.MOVE_ROBBER && pin.hexId in CatanEngine.legalRobberHexIds(state, actorId)) {
                CatanAction.MoveRobber(actorId, pin.hexId)
            } else null
        } ?: return
        executeResolvedBoardAction(action)
    }

    private fun resolveVertexAction(
        ui: CatanUiState,
        state: CatanGameState,
        actorId: String,
        vertexId: Int,
    ): CatanAction? = when (state.phase) {
        CatanPhase.SETUP_SETTLEMENT_1, CatanPhase.SETUP_SETTLEMENT_2 ->
            if (vertexId in CatanEngine.legalSetupSettlementVertices(state)) {
                CatanAction.PlaceSetupSettlement(actorId, vertexId)
            } else null
        CatanPhase.MAIN_TURN -> {
            val player = state.playerById(actorId) ?: return null
            val canUpgradeHere = vertexId in CatanEngine.legalCityVertices(state, actorId) &&
                player.hasResources(CatanCosts.CITY)
            val canSettleHere = vertexId in CatanEngine.legalSettlementVertices(state, actorId) &&
                player.hasResources(CatanCosts.SETTLEMENT)
            when (ui.selectedBuildTool) {
                CatanBuildTool.CITY -> if (canUpgradeHere) CatanAction.UpgradeCity(actorId, vertexId) else null
                CatanBuildTool.SETTLEMENT -> if (canSettleHere) CatanAction.BuildSettlement(actorId, vertexId) else null
                CatanBuildTool.NONE -> when {
                    canUpgradeHere -> CatanAction.UpgradeCity(actorId, vertexId)
                    canSettleHere -> CatanAction.BuildSettlement(actorId, vertexId)
                    else -> null
                }
                CatanBuildTool.ROAD -> null
            }
        }
        else -> null
    }

    private fun resolveEdgeAction(
        ui: CatanUiState,
        state: CatanGameState,
        actorId: String,
        edgeId: Int,
    ): CatanAction? = when (state.phase) {
        CatanPhase.SETUP_ROAD_1, CatanPhase.SETUP_ROAD_2 ->
            if (edgeId in CatanEngine.legalSetupRoadEdges(state)) {
                CatanAction.PlaceSetupRoad(actorId, edgeId)
            } else null
        CatanPhase.ROAD_BUILDING_FREE ->
            if (edgeId in CatanEngine.legalRoadEdges(state, actorId)) {
                CatanAction.BuildRoad(actorId, edgeId)
            } else null
        CatanPhase.MAIN_TURN -> {
            val player = state.playerById(actorId) ?: return null
            if ((ui.selectedBuildTool == CatanBuildTool.ROAD || ui.selectedBuildTool == CatanBuildTool.NONE) &&
                player.hasResources(CatanCosts.ROAD) &&
                edgeId in CatanEngine.legalRoadEdges(state, actorId)
            ) {
                CatanAction.BuildRoad(actorId, edgeId)
            } else null
        }
        else -> null
    }

    private fun executeResolvedBoardAction(action: CatanAction) {
        dispatchAction(action)
        if (action is CatanAction.UpgradeCity || action is CatanAction.BuildSettlement) {
            _uiState.update { it.copy(selectedBuildTool = CatanBuildTool.NONE) }
        }
    }

    fun undoSetupSettlement() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        _uiState.update { it.copy(pendingBoardPin = null) }
        dispatchAction(CatanAction.UndoSetupSettlement(actorId))
    }

    fun claimGoldResources(chosen: Map<CatanResource, Int>) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val goldActor = if (ui.isPassAndPlay) {
            state.pendingGoldPicks.keys.firstOrNull { id -> state.playerById(id)?.effectiveBot() != true }
        } else {
            actingPlayerId(ui, state)
        } ?: return
        dispatchAction(CatanAction.ClaimGoldResources(goldActor, chosen))
    }

    fun rollDice() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        _uiState.update { it.copy(pendingBoardPin = null) }
        dispatchAction(CatanAction.RollDice(actorId))
    }

    fun submitDiscard(discarded: Map<CatanResource, Int>) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val discardActor = if (ui.isPassAndPlay) {
            state.pendingDiscardPlayerIds.firstOrNull { id -> state.playerById(id)?.effectiveBot() != true }
        } else {
            actingPlayerId(ui, state)
        } ?: return
        dispatchAction(CatanAction.DiscardResources(discardActor, discarded))
    }

    fun stealFromPlayer(victimId: String) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        dispatchAction(CatanAction.StealFromPlayer(actorId, victimId))
    }

    fun buyDevCard() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        dispatchAction(CatanAction.BuyDevCard(actorId))
    }

    fun playKnight() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        _uiState.update { it.copy(showDevCardsSheet = false) }
        dispatchAction(CatanAction.PlayKnight(actorId))
    }

    fun playRoadBuilding() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        _uiState.update { it.copy(showDevCardsSheet = false, selectedBuildTool = CatanBuildTool.ROAD) }
        dispatchAction(CatanAction.PlayRoadBuilding(actorId))
    }

    fun playYearOfPlenty(resourceA: CatanResource, resourceB: CatanResource) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        _uiState.update { it.copy(pendingDevPrompt = null, showDevCardsSheet = false) }
        dispatchAction(CatanAction.PlayYearOfPlenty(actorId, resourceA, resourceB))
    }

    fun playMonopoly(resource: CatanResource) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        _uiState.update { it.copy(pendingDevPrompt = null, showDevCardsSheet = false) }
        dispatchAction(CatanAction.PlayMonopoly(actorId, resource))
    }

    fun executeMaritimeTrade() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        dispatchAction(
            CatanAction.MaritimeTrade(
                actorId = actorId,
                giveResource = ui.tradeDraft.maritimeGive,
                receiveResource = ui.tradeDraft.maritimeReceive,
            ),
        )
    }

    fun submitPlayerTradeOffer() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val counterId = ui.tradeDraft.counterToTradeId
        if (counterId != null) {
            val counterActor = ui.tradeDraft.counterActorId ?: actingPlayerId(ui, state) ?: return
            dispatchAction(
                CatanAction.CounterTrade(
                    actorId = counterActor,
                    tradeId = counterId,
                    offering = ui.tradeDraft.offering,
                    requesting = ui.tradeDraft.requesting,
                ),
            )
        } else {
            val actorId = actingPlayerId(ui, state) ?: return
            dispatchAction(
                CatanAction.ProposeTrade(
                    actorId = actorId,
                    targetPlayerId = ui.tradeDraft.targetPlayerId,
                    offering = ui.tradeDraft.offering,
                    requesting = ui.tradeDraft.requesting,
                ),
            )
        }
        _uiState.update {
            it.copy(
                tradeDraft = it.tradeDraft.copy(
                    open = false,
                    offering = emptyMap(),
                    requesting = emptyMap(),
                    counterToTradeId = null,
                    counterActorId = null,
                ),
            )
        }
    }

    fun respondToTrade(responderId: String, accept: Boolean) {
        val trade = _uiState.value.matchState?.activeTrade ?: return
        dispatchAction(CatanAction.RespondTrade(responderId, trade.id, accept))
    }

    fun finalizeTradeWith(partnerId: String) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val trade = state.activeTrade ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        dispatchAction(CatanAction.FinalizeTrade(actorId, trade.id, partnerId))
    }

    fun cancelActiveTrade() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        dispatchAction(CatanAction.CancelTrade(actorId))
    }

    fun endTurn() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        _uiState.update {
            it.copy(
                selectedBuildTool = CatanBuildTool.NONE,
                tradeDraft = it.tradeDraft.copy(open = false),
                showDevCardsSheet = false,
            )
        }
        dispatchAction(CatanAction.EndTurn(actorId))
    }

    // -------------------------------------------------------------------------
    // Authoritative Dispatch & State Sync
    // -------------------------------------------------------------------------

    private fun dispatchAction(action: CatanAction) {
        val ui = _uiState.value
        if (ui.matchState == null) return
        when (ui.playMode) {
            GuildPlayMode.PASS_AND_PLAY -> applyAuthoritativeAction(action)
            GuildPlayMode.NEARBY_LOCAL -> {
                if (nearbyState.value.role == NearbyRole.HOST) {
                    applyAuthoritativeAction(action)
                } else {
                    nearbyManager.sendGameActionJsonToHost(
                        GameCatalog.CATAN_ID,
                        CatanStateCodec.encodeAction(action),
                    )
                }
            }
            GuildPlayMode.ONLINE -> {
                val uid = currentUid()
                if (uid != null && latestOnlineRoom?.hostUid == uid) {
                    applyAuthoritativeAction(action)
                } else {
                    val room = latestOnlineRoom ?: return
                    viewModelScope.launch {
                        firestoreRepo.submitRawRoomAction(
                            room = room,
                            actionType = "CATAN_ACTION",
                            payloadMap = mapOf("actionJson" to CatanStateCodec.encodeAction(action)),
                        ).onFailure { err ->
                            postError(err.message ?: "Failed to send Catan action.", "ارسال حرکت کاتان ناموفق بود.")
                        }
                    }
                }
            }
        }
    }

    private fun applyAuthoritativeAction(action: CatanAction) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val result = CatanEngine.applyAction(state, action)
        result.onSuccess { next ->
            if (next != state) {
                commitAuthoritativeState(next, ui)
            }
        }.onFailure { err ->
            postError(err.message ?: "Action not permitted.", "این حرکت مجاز نیست.")
        }
    }

    private fun commitAuthoritativeState(next: CatanGameState, prevUi: CatanUiState) {
        val prevState = prevUi.matchState
        val prevActiveId = prevState?.activePlayer?.id
        val nextActive = next.activePlayer
        val humanCount = next.players.count { !it.isBot }

        val shouldHandoff = prevUi.playMode == GuildPlayMode.PASS_AND_PLAY &&
            humanCount > 1 &&
            !nextActive.isBot &&
            nextActive.id != prevActiveId &&
            (next.phase == CatanPhase.PRE_ROLL ||
                next.phase == CatanPhase.SETUP_SETTLEMENT_1 ||
                next.phase == CatanPhase.SETUP_SETTLEMENT_2)

        val handoff = if (shouldHandoff) nextActive.name else null
        val nextViewing = when (prevUi.playMode) {
            GuildPlayMode.PASS_AND_PLAY -> {
                if (next.phase == CatanPhase.DISCARD_SEVEN) {
                    next.pendingDiscardPlayerIds.firstOrNull { id -> next.playerById(id)?.effectiveBot() != true }
                        ?: prevUi.viewingPlayerId
                } else if (next.phase == CatanPhase.GOLD_HARVEST_CHOICE) {
                    next.pendingGoldPicks.keys.firstOrNull { id -> next.playerById(id)?.effectiveBot() != true }
                        ?: prevUi.viewingPlayerId
                } else if (!nextActive.isBot) {
                    nextActive.id
                } else {
                    prevUi.viewingPlayerId
                }
            }
            else -> currentLocalSeatId(prevUi, next) ?: prevUi.viewingPlayerId
        }

        playTransitionAudioCues(prevState, next)

        _uiState.update {
            it.copy(
                matchState = next,
                viewingPlayerId = nextViewing,
                handoffPlayerName = handoff,
                pendingBoardPin = null,
                selectedBuildTool = if (next.phase == CatanPhase.ROAD_BUILDING_FREE) CatanBuildTool.ROAD
                else if (next.phase != CatanPhase.MAIN_TURN) CatanBuildTool.NONE
                else it.selectedBuildTool,
                botThinking = CatanSmartBotEngine.nextAction(next) != null,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }

        persistLocalMatch(next)

        if (prevUi.playMode == GuildPlayMode.NEARBY_LOCAL && nearbyState.value.role == NearbyRole.HOST) {
            broadcastRedactedNearbyState(next, voiceChatEnabled = prevUi.nearbyVoiceChatEnabled)
            if (next.phase == CatanPhase.GAME_OVER) {
                nearbyManager.updateHostMatchStatus(false)
            }
        }
        if (prevUi.playMode == GuildPlayMode.ONLINE && latestOnlineRoom != null) {
            publishOnlineState(next, latestOnlineRoom!!.roomCode)
        }

        if (next.phase == CatanPhase.GAME_OVER) {
            emitMatchCompletion(next, prevUi)
        } else {
            scheduleBotsIfNeeded()
        }
    }

    // -------------------------------------------------------------------------
    // Smart Bot Scheduler
    // -------------------------------------------------------------------------

    private fun scheduleBotsIfNeeded() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        if (!isAuthoritative(ui)) return
        if (ui.handoffPlayerName != null) return
        if (state.phase == CatanPhase.GAME_OVER) return
        if (CatanSmartBotEngine.nextAction(state) == null) return

        botJob?.cancel()
        botJob = viewModelScope.launch {
            val delayMs = when (state.phase) {
                CatanPhase.SETUP_SETTLEMENT_1, CatanPhase.SETUP_SETTLEMENT_2 -> 680L
                CatanPhase.SETUP_ROAD_1, CatanPhase.SETUP_ROAD_2 -> 520L
                CatanPhase.PRE_ROLL -> 850L
                CatanPhase.MOVE_ROBBER, CatanPhase.STEAL_CARD -> 780L
                else -> 640L
            }
            delay(delayMs)
            val latestUi = _uiState.value
            val latestState = latestUi.matchState ?: return@launch
            if (latestUi.handoffPlayerName != null) return@launch
            val action = withContext(Dispatchers.Default) {
                CatanSmartBotEngine.nextAction(latestState)
            } ?: return@launch
            CatanEngine.applyAction(latestState, action).onSuccess { next ->
                if (next != latestState) {
                    commitAuthoritativeState(next, latestUi)
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Online Cloud Rooms (Firestore)
    // -------------------------------------------------------------------------

    fun syncOnlineRoom(room: OnlineRoomSummary?) {
        if (room == null || room.gameId != GameCatalog.CATAN_ID) {
            if (_uiState.value.isOnline) detachOnlineRuntime()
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
                activeOnlineRoomCode = room.roomCode,
                activeOnlineHostUid = room.hostUid,
            )
        }
        val decoded = CatanStateCodec.fromFirestoreBoardState(room.rawBoardState) ?: return
        val current = _uiState.value.matchState
        if (current != null && current.matchId == decoded.matchId && decoded.revision <= current.revision) {
            ensureOnlineHostRuntime(room, uid)
            return
        }
        val localSeat = decoded.players.firstOrNull { it.id == uid || it.id == _uiState.value.localPlayerId }?.id
            ?: decoded.players.firstOrNull()?.id
        playTransitionAudioCues(current, decoded)
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.ONLINE,
                matchState = decoded,
                viewingPlayerId = localSeat,
                handoffPlayerName = null,
                botThinking = CatanSmartBotEngine.nextAction(decoded) != null,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        ensureOnlineHostRuntime(room, uid)
        if (decoded.phase == CatanPhase.GAME_OVER) {
            emitMatchCompletion(decoded, _uiState.value)
        } else {
            scheduleBotsIfNeeded()
        }
    }

    fun startOnlineMatchAsHost(room: OnlineRoomSummary, overrideSeats: List<LobbySeat>? = null) {
        val uid = currentUid() ?: run {
            postError("Sign in to start an online Catan match.", "برای شروع بازی آنلاین کاتان وارد شوید.")
            return
        }
        if (room.hostUid != uid || room.gameId != GameCatalog.CATAN_ID || room.status != "LOBBY") return
        if (!isStartingOnlineMatch.compareAndSet(false, true)) return

        val base = (overrideSeats ?: room.roster).ifEmpty { room.roster }
        val targetCount = maxOf(base.size, 3).coerceIn(3, 6)
        val padded = padSeats(base, targetCount, uid, _uiState.value.localDisplayName, _uiState.value.localAvatarId)
        val deduped = PlayerNameUtils.deduplicateNames(
            items = padded,
            nameSelector = { it.name },
            fallbackPrefix = "Settler",
            updater = { seat, unique -> seat.copy(name = unique) },
        )
        val specs = deduped.mapIndexed { idx, seat ->
            CatanSeatSpec(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                colorIndex = idx,
                isBot = seat.isBot,
            )
        }
        val state = CatanEngine.createMatch(
            seats = specs,
            rules = _uiState.value.rules,
            matchId = room.roomCode,
        )
        latestOnlineRoom = room
        activeOnlineRoster = deduped
        onlineMemberLastSeenMs.clear()
        onlineDisconnectRecords = emptyMap()
        val nowMs = System.currentTimeMillis()
        state.players.filter { !it.isBot && it.id != uid }.forEach { onlineMemberLastSeenMs[it.id] = nowMs }
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.ONLINE,
                matchState = state,
                viewingPlayerId = uid,
                handoffPlayerName = null,
                activeOnlineRoomCode = room.roomCode,
                activeOnlineHostUid = room.hostUid,
                disconnectedRecords = emptyMap(),
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        viewModelScope.launch {
            try {
                val memberUids = room.memberUids.ifEmpty { state.players.filter { !it.isBot }.map { it.id } }
                firestoreRepo.publishHostRawBoardState(
                    roomCode = room.roomCode,
                    status = "IN_PROGRESS",
                    turnNumber = state.turnNumber,
                    phase = state.phase.name,
                    revision = state.revision,
                    boardMap = CatanStateCodec.toFirestoreBoardState(state),
                    updatedRoster = deduped,
                    gameId = GameCatalog.CATAN_ID,
                    privateSeatPayloads = CatanStateCodec.encodePrivateSeatPayloads(state, memberUids, room.hostUid),
                ).onFailure { err ->
                    postError(err.message ?: "Failed to publish Catan island.", "انتشار نقشه کاتان ناموفق بود.")
                }
                startHostOnlineActionObserver(room.roomCode)
                ensureOnlineWatchdogRunning(room.roomCode)
                playSfx(BoardSfx.MILESTONE_FANFARE)
                scheduleBotsIfNeeded()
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
                if (state != null && (_uiState.value.playMode != GuildPlayMode.ONLINE || state.phase == CatanPhase.GAME_OVER)) break
                firestoreRepo.submitRawRoomAction(
                    room = activeRoom,
                    actionType = "CATAN_HEARTBEAT",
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
                if (room.roomCode != roomCode || room.hostUid != currentUid()) break
                val ui = _uiState.value
                val state = ui.matchState ?: break
                if (ui.playMode != GuildPlayMode.ONLINE || state.phase == CatanPhase.GAME_OVER) break
                val now = System.currentTimeMillis()
                var records = onlineDisconnectRecords
                for (player in state.players) {
                    if (player.isBot || player.id == room.hostUid || player.disconnectedBotTakeover) continue
                    val lastSeen = onlineMemberLastSeenMs[player.id]
                    if (lastSeen != null && (now - lastSeen) >= 35_000L && player.id !in records) {
                        records = CatanDisconnectSupport.markDisconnected(records, player.id, now)
                    }
                }
                val (updated, nextRecords) = CatanDisconnectSupport.evaluateTimeouts(state, records, now)
                onlineDisconnectRecords = nextRecords
                if (nextRecords != ui.disconnectedRecords) {
                    _uiState.update { it.copy(disconnectedRecords = nextRecords) }
                }
                if (updated.revision != state.revision) {
                    commitAuthoritativeState(updated, _uiState.value)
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
                actionType = "CATAN_RECLAIM_SEAT",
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
                    postError(err.message ?: "Lost online action feed.", "ارتباط با حرکات آنلاین قطع شد.")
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
                "CATAN_HEARTBEAT", "CATAN_RECLAIM_SEAT" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val (restored, cleaned) = CatanDisconnectSupport.markReconnected(
                        state = latest,
                        records = onlineDisconnectRecords,
                        playerId = envelope.senderUid,
                    )
                    onlineDisconnectRecords = cleaned
                    if (restored.revision != latest.revision) {
                        latest = restored
                        changed = true
                    }
                    firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
                    continue
                }
                "CATAN_DISCONNECT" -> {
                    onlineMemberLastSeenMs.remove(envelope.senderUid)
                    onlineDisconnectRecords = CatanDisconnectSupport.markDisconnected(
                        records = onlineDisconnectRecords,
                        playerId = envelope.senderUid,
                        nowMs = nowMs,
                    )
                    firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
                    continue
                }
                "CATAN_ACTION" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val (restored, cleaned) = CatanDisconnectSupport.markReconnected(
                        state = latest,
                        records = onlineDisconnectRecords,
                        playerId = envelope.senderUid,
                    )
                    onlineDisconnectRecords = cleaned
                    if (restored.revision != latest.revision) {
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
            val decoded = rawJson?.let { CatanStateCodec.decodeAction(it) }
            val sanitized = decoded?.let(CatanStateCodec::sanitizeNetworkAction)
            if (sanitized != null && sanitized.actorId == envelope.senderUid && latest.players.any { it.id == envelope.senderUid }) {
                CatanEngine.applyAction(latest, sanitized).onSuccess { reduced ->
                    if (reduced != latest) {
                        latest = reduced
                        changed = true
                    }
                }
            }
            firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
        }
        if (onlineDisconnectRecords != _uiState.value.disconnectedRecords) {
            _uiState.update { it.copy(disconnectedRecords = onlineDisconnectRecords) }
        }
        if (changed) {
            commitAuthoritativeState(latest, _uiState.value)
        }
    }

    private fun publishOnlineState(state: CatanGameState, roomCode: String) {
        val room = latestOnlineRoom ?: return
        val finished = state.phase == CatanPhase.GAME_OVER
        val memberUids = room.memberUids.ifEmpty { state.players.filter { !it.isBot }.map { it.id } }
        val winnerUids = if (finished) {
            listOfNotNull(state.winnerId).filter { it in memberUids }
        } else {
            null
        }
        viewModelScope.launch {
            firestoreRepo.publishHostRawBoardState(
                roomCode = roomCode,
                status = if (finished) "FINISHED" else "IN_PROGRESS",
                turnNumber = state.turnNumber,
                phase = state.phase.name,
                revision = state.revision,
                boardMap = CatanStateCodec.toFirestoreBoardState(state),
                updatedRoster = activeOnlineRoster.ifEmpty { room.roster },
                gameId = GameCatalog.CATAN_ID,
                privateSeatPayloads = CatanStateCodec.encodePrivateSeatPayloads(state, memberUids, room.hostUid),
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
                postError(err.message ?: "Failed to sync Catan state.", "همگام‌سازی وضعیت کاتان ناموفق بود.")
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
            hostDisplayName = ui.localDisplayName,
            playerId = ui.localPlayerId.ifBlank { "catan_host" },
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.CATAN_ID,
            onlineUid = currentUid(),
        )
    }

    fun scanNearbyTables() {
        val ui = _uiState.value
        _uiState.update { it.copy(playMode = GuildPlayMode.NEARBY_LOCAL) }
        nearbyManager.startScanning(
            guestDisplayName = ui.localDisplayName,
            playerId = ui.localPlayerId.ifBlank { "catan_guest" },
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.CATAN_ID,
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
        val hostId = ui.localPlayerId.ifBlank { "catan_host" }
        val targetCount = maxOf(ui.nearbyRoster.size + 1, ui.playerCount).coerceIn(3, 6)
        val padded = padSeats(ui.nearbyRoster, targetCount, hostId, ui.localDisplayName, ui.localAvatarId)
        val deduped = PlayerNameUtils.deduplicateNames(
            items = padded,
            nameSelector = { it.name },
            fallbackPrefix = "Settler",
            updater = { seat, unique -> seat.copy(name = unique) },
        )
        val specs = deduped.mapIndexed { idx, seat ->
            CatanSeatSpec(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                colorIndex = idx,
                isBot = seat.isBot,
            )
        }
        val state = CatanEngine.createMatch(
            seats = specs,
            rules = ui.rules,
            matchId = "catan_nearby_${UUID.randomUUID().toString().take(8)}",
        )
        detachOnlineRuntime()
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.NEARBY_LOCAL,
                matchState = state,
                viewingPlayerId = hostId,
                handoffPlayerName = null,
                nearbyRoster = deduped,
                disconnectedRecords = emptyMap(),
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        nearbyManager.lockMatchSeats(
            allowedHumanPlayerIds = state.players.filterNot { it.isBot }.map { it.id }.toSet(),
            botPlayerIds = state.players.filter { it.isBot }.map { it.id }.toSet(),
        )
        nearbyManager.updateHostMatchStatus(true)
        nearbyManager.broadcastRoster(roster = deduped, voiceChatEnabled = ui.nearbyVoiceChatEnabled)
        broadcastRedactedNearbyState(state, voiceChatEnabled = ui.nearbyVoiceChatEnabled)
        playSfx(BoardSfx.MILESTONE_FANFARE)
        scheduleBotsIfNeeded()
    }

    private fun broadcastRedactedNearbyState(state: CatanGameState, voiceChatEnabled: Boolean? = null) {
        val endpoints = nearbyState.value.connectedEndpoints.keys.toList()
        if (endpoints.isEmpty()) return
        endpoints.forEach { epId ->
            val viewerId = nearbyEndpointToPlayerId[epId]
            nearbyManager.sendGameStateJsonToEndpoint(
                endpointId = epId,
                gameId = GameCatalog.CATAN_ID,
                stateJson = CatanStateCodec.encodeRedactedState(state, viewerPlayerId = viewerId),
                voiceChatEnabled = voiceChatEnabled,
            )
        }
    }

    private fun observeNearbyPackets() {
        viewModelScope.launch {
            nearbyManager.incomingPackets.collect { (endpointId, packet) ->
                if (packet.gameId != GameCatalog.CATAN_ID) return@collect
                when (packet.type) {
                    "HELLO" -> handleNearbyHello(endpointId, packet)
                    "SEAT_ASSIGNED" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        val assigned = packet.assignedPlayerId?.takeIf { it.isNotBlank() } ?: return@collect
                        nearbyEndpointToPlayerId[endpointId] = assigned
                        _uiState.update { it.copy(localPlayerId = assigned, viewingPlayerId = assigned) }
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
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        val remote = packet.stateJson?.let { CatanStateCodec.decodeState(it) } ?: return@collect
                        val prev = _uiState.value.matchState
                        if (prev != null && prev.matchId == remote.matchId && remote.revision <= prev.revision) return@collect
                        val localId = _uiState.value.localPlayerId
                        playTransitionAudioCues(prev, remote)
                        _uiState.update {
                            it.copy(
                                playMode = GuildPlayMode.NEARBY_LOCAL,
                                matchState = remote,
                                viewingPlayerId = remote.players.firstOrNull { p -> p.id == localId }?.id ?: it.viewingPlayerId,
                                handoffPlayerName = null,
                            )
                        }
                        if (remote.phase == CatanPhase.GAME_OVER) {
                            emitMatchCompletion(remote, _uiState.value)
                        }
                    }
                    "GAME_ACTION", "PLAYER_ACTION" -> {
                        if (nearbyState.value.role != NearbyRole.HOST) return@collect
                        val decoded = packet.actionJson?.let { CatanStateCodec.decodeAction(it) } ?: return@collect
                        val senderId = nearbyEndpointToPlayerId[endpointId]
                            ?: nearbyManager.authenticatedPlayerIdForEndpoint(endpointId)
                            ?: return@collect
                        val sanitized = CatanStateCodec.sanitizeNetworkAction(decoded)
                        if (senderId == sanitized.actorId) {
                            applyAuthoritativeAction(sanitized)
                        }
                    }
                }
            }
        }
    }

    private fun handleNearbyHello(endpointId: String, packet: NearbyWirePacket) {
        if (nearbyState.value.role != NearbyRole.HOST) return
        val guestId = packet.senderPlayerId?.takeIf { it.isNotBlank() } ?: "nearby_${endpointId.take(6)}"
        val guestName = packet.senderName?.trim().takeUnless { it.isNullOrBlank() } ?: "Settler"
        val guestAvatar = packet.senderAvatarId ?: 1

        val currentState = _uiState.value.matchState
        if (currentState != null) {
            val knownHumanSeat = currentState.players.firstOrNull {
                it.id == guestId && (!it.isBot || it.id in _uiState.value.disconnectedRecords)
            }
            if (knownHumanSeat == null) {
                nearbyEndpointToPlayerId.remove(endpointId)
                nearbyManager.sendJoinRejected(endpointId, GameCatalog.CATAN_ID, "Match already in progress.")
                nearbyManager.disconnectEndpoint(endpointId)
                return
            }
            nearbyEndpointToPlayerId[endpointId] = guestId
            val (restored, nextRecs) = CatanDisconnectSupport.markReconnected(
                currentState,
                _uiState.value.disconnectedRecords,
                guestId,
            )
            _uiState.update { it.copy(disconnectedRecords = nextRecs) }
            nearbyManager.sendSeatAssigned(endpointId, GameCatalog.CATAN_ID, guestId)
            broadcastRedactedNearbyState(restored, voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled)
            if (restored != currentState) {
                commitAuthoritativeState(restored, _uiState.value)
            }
            return
        }

        nearbyEndpointToPlayerId[endpointId] = guestId

        _uiState.update { ui ->
            val withoutOld = ui.nearbyRoster.filterNot { it.id == guestId }
            val nextRoster = (withoutOld + LobbySeat(
                id = guestId,
                name = guestName,
                colorIndex = (withoutOld.size + 1).coerceAtMost(5),
                avatarId = guestAvatar,
                isBot = false,
            )).take(5)
            nearbyManager.sendSeatAssigned(endpointId, GameCatalog.CATAN_ID, guestId)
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
                    val nextRecs = CatanDisconnectSupport.markDisconnected(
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
                delay(5_000L)
                val ui = _uiState.value
                val state = ui.matchState ?: break
                if (ui.disconnectedRecords.isEmpty()) break
                val (updated, remaining) = CatanDisconnectSupport.evaluateTimeouts(
                    state,
                    ui.disconnectedRecords,
                    System.currentTimeMillis(),
                )
                _uiState.update { it.copy(disconnectedRecords = remaining) }
                if (updated != state) {
                    commitAuthoritativeState(updated, ui)
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Helpers, Audio Cues, Persistence & Achievements
    // -------------------------------------------------------------------------

    private fun playTransitionAudioCues(prev: CatanGameState?, next: CatanGameState) {
        val cues = CatanAudioCueDetector.detectCues(prev, next)
        if (cues.isEmpty()) return
        for (cue in cues) {
            if (cue.delayMs <= 0L) {
                playSfx(cue.sfx)
            } else {
                viewModelScope.launch {
                    delay(cue.delayMs)
                    playSfx(cue.sfx)
                }
            }
        }
    }

    private fun persistLocalMatch(state: CatanGameState) {
        if (_uiState.value.playMode != GuildPlayMode.PASS_AND_PLAY) return
        persistJob?.cancel()
        persistJob = viewModelScope.launch(Dispatchers.IO) {
            if (state.phase == CatanPhase.GAME_OVER) {
                matchStore.clearLocalMatch(GameCatalog.CATAN_ID)
                _uiState.update { it.copy(savedLocalMatch = null) }
            } else {
                val summary = ActiveMatchPersistenceStore.buildCatanSummary(
                    state = state,
                    viewingPlayerId = _uiState.value.viewingPlayerId,
                )
                val record = SavedLocalMatchRecord(
                    summary = summary,
                    stateJson = CatanStateCodec.encodeState(state),
                )
                matchStore.saveLocalMatch(record)
                _uiState.update { it.copy(savedLocalMatch = summary) }
            }
        }
    }

    private fun emitMatchCompletion(state: CatanGameState, ui: CatanUiState) {
        if (!completedMatchIds.add(state.matchId)) return
        val ranked = CatanEngine.rankPlayers(state)
        val localId = currentLocalSeatId(ui, state) ?: state.players.firstOrNull { !it.isBot }?.id ?: state.players.first().id
        val localPlayer = state.playerById(localId) ?: state.players.first()
        val winner = ranked.firstOrNull() ?: localPlayer
        val rank = (ranked.indexOfFirst { it.id == localPlayer.id } + 1).coerceAtLeast(1)
        val localVp = state.totalVictoryPoints(localPlayer.id)
        val cities = state.buildings.values.count { it.ownerId == localPlayer.id && it.kind == CatanBuildingKind.CITY }

        _matchCompletions.tryEmit(
            CatanMatchCompletion(
                matchId = state.matchId,
                mode = ui.playMode,
                localPlayerId = localPlayer.id,
                localPlayerName = localPlayer.name,
                localAvatarId = localPlayer.avatarId,
                winnerName = winner.name,
                wonMatch = winner.id == localPlayer.id,
                localRank = rank,
                localVictoryPoints = localVp,
                hadLongestRoad = state.longestRoadHolderId == localPlayer.id,
                hadLargestArmy = state.largestArmyHolderId == localPlayer.id,
                citiesBuilt = cities,
                tradesCompleted = localPlayer.tradesCompleted,
                playerCount = state.players.size,
                onlineRoomCode = ui.activeOnlineRoomCode,
            ),
        )
        _missionEvents.tryEmit(
            MissionEvent.MatchFinished(
                gameId = GameCatalog.CATAN_ID,
                won = winner.id == localPlayer.id,
                completedMonopolies = 0,
            ),
        )
    }

    private fun actingPlayerId(ui: CatanUiState, state: CatanGameState): String? {
        return when (ui.playMode) {
            GuildPlayMode.PASS_AND_PLAY -> ui.viewingPlayerId ?: state.activePlayer.id
            else -> currentLocalSeatId(ui, state)
        }
    }

    private fun currentLocalSeatId(ui: CatanUiState, state: CatanGameState): String? {
        val uid = currentUid()
        return state.players.firstOrNull { it.id == uid || it.id == ui.localPlayerId }?.id
    }

    private fun isAuthoritative(ui: CatanUiState): Boolean = when (ui.playMode) {
        GuildPlayMode.PASS_AND_PLAY -> true
        GuildPlayMode.NEARBY_LOCAL -> nearbyState.value.role == NearbyRole.HOST
        GuildPlayMode.ONLINE -> currentUid() != null && latestOnlineRoom?.hostUid == currentUid()
    }

    private fun currentUid(): String? = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()

    private fun playSfx(sfx: BoardSfx) {
        soundManager?.play(sfx)
    }

    private fun postError(en: String, fa: String) {
        _uiState.update { it.copy(lastErrorEn = en, lastErrorFa = fa) }
    }

    private fun padSeats(
        existing: List<LobbySeat>,
        targetCount: Int,
        hostId: String,
        hostName: String,
        hostAvatarId: Int,
    ): List<LobbySeat> {
        val out = mutableListOf<LobbySeat>()
        if (existing.none { it.id == hostId }) {
            out.add(LobbySeat(id = hostId, name = hostName, colorIndex = 0, avatarId = hostAvatarId, host = true))
        }
        existing.forEach { seat ->
            if (out.none { it.id == seat.id } && out.size < targetCount) {
                out.add(seat.copy(colorIndex = out.size.coerceAtMost(5)))
            }
        }
        val botNames = listOf(
            "Captain Darius",
            "Lady Shirin",
            "Navigator Rostam",
            "Merchant Soraya",
            "Admiral Bahram",
        )
        var botIdx = 0
        while (out.size < targetCount) {
            out.add(
                LobbySeat(
                    id = "catan_bot_${out.size}",
                    name = botNames[botIdx % botNames.size],
                    colorIndex = out.size.coerceAtMost(5),
                    avatarId = ((hostAvatarId + out.size * 5) % 30),
                    isBot = true,
                ),
            )
            botIdx++
        }
        return out
    }

    private fun defaultSeats(
        count: Int,
        localId: String,
        localName: String,
        localAvatarId: Int,
    ): List<CatanSeatDraft> {
        val botNames = listOf(
            "Captain Darius",
            "Lady Shirin",
            "Navigator Rostam",
            "Merchant Soraya",
            "Admiral Bahram",
        )
        return List(count) { idx ->
            if (idx == 0) {
                CatanSeatDraft(
                    id = localId.ifBlank { "catan_local_0" },
                    name = localName,
                    avatarId = localAvatarId,
                    colorIndex = 0,
                    isBot = false,
                )
            } else {
                CatanSeatDraft(
                    id = "catan_seat_$idx",
                    name = botNames[(idx - 1) % botNames.size],
                    avatarId = (localAvatarId + idx * 6) % 30,
                    colorIndex = idx.coerceAtMost(5),
                    isBot = true,
                )
            }
        }
    }

    override fun onCleared() {
        botJob?.cancel()
        persistJob?.cancel()
        disconnectTickerJob?.cancel()
        detachOnlineRuntime()
        super.onCleared()
    }
}
