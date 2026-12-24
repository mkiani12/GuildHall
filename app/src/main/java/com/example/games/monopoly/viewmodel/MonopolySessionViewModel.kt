package com.example.games.monopoly.viewmodel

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
import com.example.games.monopoly.engine.MonopolyAudioCueDetector
import com.example.games.monopoly.engine.MonopolyDisconnectRecord
import com.example.games.monopoly.engine.MonopolyDisconnectSupport
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.engine.MonopolySeatSpec
import com.example.games.monopoly.engine.MonopolySmartBotEngine
import com.example.games.monopoly.model.MonopolyBoardData
import com.example.games.monopoly.model.MonopolyBotDifficulty
import com.example.games.monopoly.model.MonopolyColorGroup
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolyMatchConfig
import com.example.games.monopoly.model.MonopolyPhase
import com.example.games.monopoly.model.MonopolyPlayerAction
import com.example.games.monopoly.model.MonopolyStateCodec
import com.example.games.monopoly.model.MonopolyToken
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

data class MonopolySeatDraft(
    val id: String,
    val name: String,
    val avatarId: Int,
    val isBot: Boolean,
    val token: MonopolyToken,
)

data class MonopolyTradeDraft(
    val open: Boolean = false,
    val partnerPlayerId: String? = null,
    val offerSpaces: Set<Int> = emptySet(),
    val requestSpaces: Set<Int> = emptySet(),
    val offerCash: Int = 0,
    val requestCash: Int = 0,
    val offerJailCards: Int = 0,
    val requestJailCards: Int = 0,
    val showEquityCalculator: Boolean = false,
)

data class MonopolyMatchCompletion(
    val matchId: String,
    val mode: GuildPlayMode,
    val localPlayerId: String,
    val localPlayerName: String,
    val localAvatarId: Int,
    val winnerName: String,
    val wonMatch: Boolean,
    val localRank: Int,
    val localNetWorth: Int,
    val ownedRailroads: Int,
    val auctionsWon: Int,
    val highestHotelsOwned: Int,
    val everMortgaged: Boolean,
    val playerCount: Int,
    val onlineRoomCode: String? = null,
)

data class MonopolyUiState(
    val localPlayerId: String = "",
    val localDisplayName: String = "Guild Player",
    val localAvatarId: Int = 0,
    val playMode: GuildPlayMode = GuildPlayMode.PASS_AND_PLAY,
    val playerCount: Int = 4,
    val config: MonopolyMatchConfig = MonopolyMatchConfig(),
    val passAndPlaySeats: List<MonopolySeatDraft> = emptyList(),
    val matchState: MonopolyGameState? = null,
    val viewingPlayerId: String? = null,
    val handoffPlayerName: String? = null,
    val inspectedSpaceIndex: Int? = null,
    val dismissedCardSeq: Int = 0,
    val tradeDraft: MonopolyTradeDraft = MonopolyTradeDraft(),
    val showLogsDialog: Boolean = false,
    val showRulesDialog: Boolean = false,
    val nearbyRoster: List<LobbySeat> = emptyList(),
    val nearbyVoiceChatEnabled: Boolean = true,
    val activeOnlineRoomCode: String? = null,
    val activeOnlineHostUid: String? = null,
    val disconnectedRecords: Map<String, MonopolyDisconnectRecord> = emptyMap(),
    val savedLocalMatch: SavedLocalMatchSummary? = null,
    val botThinking: Boolean = false,
    val lastErrorEn: String? = null,
    val lastErrorFa: String? = null,
) {
    val isOnline: Boolean get() = playMode == GuildPlayMode.ONLINE
    val isNearby: Boolean get() = playMode == GuildPlayMode.NEARBY_LOCAL
    val isPassAndPlay: Boolean get() = playMode == GuildPlayMode.PASS_AND_PLAY
}

class MonopolySessionViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferencesStore(application)
    private val matchStore = ActiveMatchPersistenceStore(application)
    private val firestoreRepo by lazy { FirestoreOnlineRepository(application) }
    val nearbyManager = NearbyConnectionsManager.shared(application)
    val nearbyState = nearbyManager.state

    private val _uiState = MutableStateFlow(MonopolyUiState())
    val uiState: StateFlow<MonopolyUiState> = _uiState.asStateFlow()

    private val _missionEvents = MutableSharedFlow<MissionEvent>(extraBufferCapacity = 8)
    val missionEvents: SharedFlow<MissionEvent> = _missionEvents.asSharedFlow()

    private val _matchCompletions = MutableSharedFlow<MonopolyMatchCompletion>(extraBufferCapacity = 4)
    val matchCompletions: SharedFlow<MonopolyMatchCompletion> = _matchCompletions.asSharedFlow()

    private var soundManager: GuildSoundManager? = null
    private var botJob: Job? = null
    private var disconnectTickerJob: Job? = null
    private var onlineActionsJob: Job? = null
    private var onlineHeartbeatJob: Job? = null
    private var onlineWatchdogJob: Job? = null
    private var latestOnlineRoom: OnlineRoomSummary? = null
    private var activeOnlineRoster: List<LobbySeat> = emptyList()
    private val processedOnlineActionIds = mutableSetOf<String>()
    private val onlineMemberLastSeenMs = mutableMapOf<String, Long>()
    private var onlineDisconnectRecords: Map<String, MonopolyDisconnectRecord> = emptyMap()
    private val completedMatchIds = mutableSetOf<String>()
    private val nearbyEndpointToPlayerId = mutableMapOf<String, String>()
    private val isStartingOnlineMatch = AtomicBoolean(false)

    init {
        viewModelScope.launch {
            val localId = prefs.getOrCreateDevicePlayerId()
            val saved = withContext(Dispatchers.IO) {
                matchStore.loadLocalMatchSummary(GameCatalog.MONOPOLY_ID)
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
    // Lobby Configuration & Match Settings
    // -------------------------------------------------------------------------

    fun setPlayerCount(count: Int) {
        val clamped = count.coerceIn(2, 6)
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
            val list = current.passAndPlaySeats.toMutableList()
            list[index] = list[index].copy(name = name.take(18))
            current.copy(passAndPlaySeats = list)
        }
    }

    fun toggleSeatBot(index: Int) {
        if (index == 0) return
        _uiState.update { current ->
            if (index !in current.passAndPlaySeats.indices) return@update current
            val list = current.passAndPlaySeats.toMutableList()
            val cur = list[index]
            list[index] = cur.copy(isBot = !cur.isBot)
            current.copy(passAndPlaySeats = list)
        }
    }

    fun cycleSeatToken(index: Int) {
        _uiState.update { current ->
            if (index !in current.passAndPlaySeats.indices) return@update current
            val list = current.passAndPlaySeats.toMutableList()
            val cur = list[index]
            val entries = MonopolyToken.entries
            val nextToken = entries[(cur.token.ordinal + 1) % entries.size]
            list[index] = cur.copy(token = nextToken)
            current.copy(passAndPlaySeats = list)
        }
    }

    fun updateMatchConfig(transform: (MonopolyMatchConfig) -> MonopolyMatchConfig) {
        _uiState.update { it.copy(config = transform(it.config)) }
    }

    fun setAuctionsEnabled(enabled: Boolean) = updateMatchConfig { it.copy(auctionsEnabled = enabled) }
    fun setFreeParkingJackpotEnabled(enabled: Boolean) = updateMatchConfig { it.copy(freeParkingJackpotEnabled = enabled) }
    fun setDoubleGoBonusEnabled(enabled: Boolean) = updateMatchConfig { it.copy(doubleGoBonusEnabled = enabled) }
    fun setBotDifficulty(difficulty: MonopolyBotDifficulty) = updateMatchConfig { it.copy(botDifficulty = difficulty.name) }
    fun setNearbyVoiceChatEnabled(enabled: Boolean) {
        _uiState.update { it.copy(nearbyVoiceChatEnabled = enabled) }
    }

    // -------------------------------------------------------------------------
    // Start Pass-and-Play Match
    // -------------------------------------------------------------------------

    fun startPassAndPlayMatch() {
        val current = _uiState.value
        val deduped = PlayerNameUtils.deduplicateNames(
            items = current.passAndPlaySeats.take(current.playerCount.coerceIn(2, 6)),
            nameSelector = { it.name },
            fallbackPrefix = "Tycoon",
            updater = { seat, uniqueName -> seat.copy(name = uniqueName) },
        )
        val specs = deduped.map {
            MonopolySeatSpec(
                id = it.id,
                name = it.name,
                avatarId = it.avatarId,
                isBot = it.isBot,
                token = it.token,
            )
        }
        val state = MonopolyEngine.createMatch(
            seats = specs,
            config = current.config,
            matchId = "monopoly_pnp_${UUID.randomUUID().toString().take(8)}",
        )
        botJob?.cancel()
        detachOnlineRuntime()
        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.PASS_AND_PLAY,
                matchState = state,
                viewingPlayerId = state.players.firstOrNull { p -> !p.isBot }?.id ?: state.players.first().id,
                handoffPlayerName = null,
                inspectedSpaceIndex = null,
                dismissedCardSeq = 0,
                tradeDraft = MonopolyTradeDraft(),
                showLogsDialog = false,
                showRulesDialog = false,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        persistLocalMatch(state, immediate = true)
        playSfx(BoardSfx.MILESTONE_FANFARE)
        scheduleBotsIfNeeded()
    }

    // -------------------------------------------------------------------------
    // Local Auto-Save Persistence
    // -------------------------------------------------------------------------

    fun persistActiveMatchOnBackground() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        if (ui.playMode == GuildPlayMode.PASS_AND_PLAY) {
            persistLocalMatch(state, immediate = true)
        }
    }

    fun refreshSavedLocalMatch() {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                matchStore.loadLocalMatchSummary(GameCatalog.MONOPOLY_ID)
            }
            _uiState.update { it.copy(savedLocalMatch = saved) }
        }
    }

    fun resumeSavedLocalMatch(): Boolean {
        val record = matchStore.loadLocalMatch(GameCatalog.MONOPOLY_ID) ?: return false
        val state = MonopolyStateCodec.fromJson(record.stateJson) ?: run {
            matchStore.clearLocalMatch(GameCatalog.MONOPOLY_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        if (state.phaseEnum() == MonopolyPhase.GAME_OVER) {
            matchStore.clearLocalMatch(GameCatalog.MONOPOLY_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        botJob?.cancel()
        detachOnlineRuntime()
        val viewId = record.summary.viewingPlayerId
            ?.takeIf { id -> state.players.any { it.id == id } }
            ?: state.activePlayer?.takeIf { !it.isBot }?.id
            ?: state.players.firstOrNull { !it.isBot }?.id
            ?: state.players.firstOrNull()?.id

        _uiState.update {
            it.copy(
                playMode = GuildPlayMode.PASS_AND_PLAY,
                matchState = state,
                viewingPlayerId = viewId,
                handoffPlayerName = null,
                inspectedSpaceIndex = null,
                dismissedCardSeq = state.lastDrawnCard?.seq ?: 0,
                tradeDraft = MonopolyTradeDraft(),
                config = state.config,
                playerCount = state.players.size,
                savedLocalMatch = record.summary,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        scheduleBotsIfNeeded()
        return true
    }

    fun discardSavedLocalMatch() {
        viewModelScope.launch(Dispatchers.IO) {
            matchStore.clearLocalMatch(GameCatalog.MONOPOLY_ID)
        }
        _uiState.update { it.copy(savedLocalMatch = null) }
    }

    private fun persistLocalMatch(state: MonopolyGameState, immediate: Boolean = false) {
        if (_uiState.value.playMode != GuildPlayMode.PASS_AND_PLAY) return
        if (state.phaseEnum() == MonopolyPhase.GAME_OVER) {
            discardSavedLocalMatch()
            return
        }
        val summary = ActiveMatchPersistenceStore.buildMonopolySummary(
            state = state,
            viewingPlayerId = _uiState.value.viewingPlayerId,
        )
        val record = SavedLocalMatchRecord(
            summary = summary,
            stateJson = MonopolyStateCodec.toJson(state),
        )
        _uiState.update { it.copy(savedLocalMatch = summary) }
        if (immediate) {
            matchStore.saveLocalMatch(record)
        } else {
            viewModelScope.launch(Dispatchers.IO) { matchStore.saveLocalMatch(record) }
        }
    }

    // -------------------------------------------------------------------------
    // UI Interactions: Board Inspection, Tap-on-Board Trade Drawer, Dialogs
    // -------------------------------------------------------------------------

    fun onBoardSpaceTapped(spaceIndex: Int) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val trade = ui.tradeDraft
        if (trade.open) {
            toggleTradeSpaceOnBoard(state, trade, spaceIndex)
        } else {
            playSfx(BoardSfx.BUTTON_CLICK)
            _uiState.update { it.copy(inspectedSpaceIndex = spaceIndex) }
        }
    }

    fun dismissInspectedSpace() {
        _uiState.update { it.copy(inspectedSpaceIndex = null) }
    }

    fun dismissHandoff() {
        _uiState.update { it.copy(handoffPlayerName = null) }
    }

    fun dismissDrawnCard() {
        val currentSeq = _uiState.value.matchState?.lastDrawnCard?.seq ?: return
        _uiState.update { it.copy(dismissedCardSeq = currentSeq) }
    }

    fun reopenLastDrawnCard() {
        if (_uiState.value.matchState?.lastDrawnCard == null) return
        playSfx(BoardSfx.MONOPOLY_CARD_DRAW)
        _uiState.update { it.copy(dismissedCardSeq = -1) }
    }

    fun toggleLogsDialog(show: Boolean) {
        _uiState.update { it.copy(showLogsDialog = show) }
    }

    fun toggleRulesDialog(show: Boolean) {
        _uiState.update { it.copy(showRulesDialog = show) }
    }

    fun openTradeDrawer(initialPartnerId: String? = null) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        val partner = initialPartnerId
            ?.takeIf { id -> id != actorId && state.playerById(id)?.bankrupt == false }
            ?: state.activeNonBankruptPlayers.firstOrNull { it.id != actorId }?.id
            ?: return
        playSfx(BoardSfx.BUTTON_CLICK)
        _uiState.update {
            it.copy(
                inspectedSpaceIndex = null,
                tradeDraft = MonopolyTradeDraft(open = true, partnerPlayerId = partner),
            )
        }
    }

    fun closeTradeDrawer() {
        _uiState.update { it.copy(tradeDraft = MonopolyTradeDraft()) }
    }

    fun selectTradePartner(partnerId: String) {
        _uiState.update {
            it.copy(
                tradeDraft = it.tradeDraft.copy(
                    partnerPlayerId = partnerId,
                    requestSpaces = emptySet(),
                    requestCash = 0,
                    requestJailCards = 0,
                ),
            )
        }
    }

    fun setTradeOfferCash(amount: Int) {
        _uiState.update { it.copy(tradeDraft = it.tradeDraft.copy(offerCash = amount.coerceAtLeast(0))) }
    }

    fun setTradeRequestCash(amount: Int) {
        _uiState.update { it.copy(tradeDraft = it.tradeDraft.copy(requestCash = amount.coerceAtLeast(0))) }
    }

    fun setTradeOfferJailCards(count: Int) {
        _uiState.update { it.copy(tradeDraft = it.tradeDraft.copy(offerJailCards = count.coerceAtLeast(0))) }
    }

    fun setTradeRequestJailCards(count: Int) {
        _uiState.update { it.copy(tradeDraft = it.tradeDraft.copy(requestJailCards = count.coerceAtLeast(0))) }
    }

    fun toggleTradeEquityCalculator(show: Boolean? = null) {
        playSfx(BoardSfx.BUTTON_CLICK)
        _uiState.update {
            val next = show ?: !it.tradeDraft.showEquityCalculator
            it.copy(tradeDraft = it.tradeDraft.copy(showEquityCalculator = next))
        }
    }

    fun applyTradeCashBalance(offerCash: Int, requestCash: Int) {
        playSfx(BoardSfx.SLIDER_TICK)
        _uiState.update {
            it.copy(
                tradeDraft = it.tradeDraft.copy(
                    offerCash = offerCash.coerceAtLeast(0),
                    requestCash = requestCash.coerceAtLeast(0),
                ),
            )
        }
    }

    private fun toggleTradeSpaceOnBoard(
        state: MonopolyGameState,
        trade: MonopolyTradeDraft,
        spaceIndex: Int,
    ) {
        val actorId = actingPlayerId(_uiState.value, state) ?: return
        val partnerId = trade.partnerPlayerId ?: return
        val prop = state.properties[spaceIndex] ?: return
        when (prop.ownerId) {
            actorId -> {
                if (!MonopolyEngine.canTradeProperty(state, actorId, spaceIndex)) {
                    postError("Sell buildings on this color set before trading.", "پیش از معامله، ساختمان‌های این رنگ را بفروشید.")
                    return
                }
                playSfx(BoardSfx.TILE_PLACE)
                val updated = if (spaceIndex in trade.offerSpaces) trade.offerSpaces - spaceIndex else trade.offerSpaces + spaceIndex
                _uiState.update { it.copy(tradeDraft = it.tradeDraft.copy(offerSpaces = updated)) }
            }
            partnerId -> {
                if (!MonopolyEngine.canTradeProperty(state, partnerId, spaceIndex)) {
                    postError("Partner must sell buildings on this color set first.", "طرف مقابل ابتدا باید ساختمان‌های این رنگ را بفروشد.")
                    return
                }
                playSfx(BoardSfx.TILE_PLACE)
                val updated = if (spaceIndex in trade.requestSpaces) trade.requestSpaces - spaceIndex else trade.requestSpaces + spaceIndex
                _uiState.update { it.copy(tradeDraft = it.tradeDraft.copy(requestSpaces = updated)) }
            }
            else -> {
                // Tapping another player's owned deed switches partner cleanly!
                val otherOwner = prop.ownerId
                if (otherOwner != null && otherOwner != actorId && MonopolyEngine.canTradeProperty(state, otherOwner, spaceIndex)) {
                    playSfx(BoardSfx.TILE_PLACE)
                    _uiState.update {
                        it.copy(
                            tradeDraft = it.tradeDraft.copy(
                                partnerPlayerId = otherOwner,
                                requestSpaces = setOf(spaceIndex),
                                requestCash = 0,
                                requestJailCards = 0,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun submitTradeDraft() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        val draft = ui.tradeDraft
        val partnerId = draft.partnerPlayerId ?: return
        dispatchAction(
            MonopolyPlayerAction(
                type = "PROPOSE_TRADE",
                playerId = actorId,
                targetPlayerId = partnerId,
                offerSpaces = draft.offerSpaces.toList(),
                requestSpaces = draft.requestSpaces.toList(),
                offerCash = draft.offerCash,
                requestCash = draft.requestCash,
                offerJailCards = draft.offerJailCards,
                requestJailCards = draft.requestJailCards,
            ),
        )
        _uiState.update { it.copy(tradeDraft = MonopolyTradeDraft()) }
    }

    // -------------------------------------------------------------------------
    // Player Gameplay Actions
    // -------------------------------------------------------------------------

    fun onRollDice() = dispatchCurrentPlayerAction("ROLL_DICE")
    fun onPayJailBail() = dispatchCurrentPlayerAction("PAY_BAIL")
    fun onUseJailCard() = dispatchCurrentPlayerAction("USE_JAIL_CARD")
    fun onBuyProperty() = dispatchCurrentPlayerAction("BUY")
    fun onDeclineProperty() = dispatchCurrentPlayerAction("DECLINE")
    fun onSettleDebt() = dispatchCurrentPlayerAction("SETTLE_DEBT")
    fun onDeclareBankruptcy() = dispatchCurrentPlayerAction("BANKRUPTCY")
    fun onEndTurn() = dispatchCurrentPlayerAction("END_TURN")

    fun onPlaceAuctionBid(amount: Int) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val bidderId = actingAuctionBidderId(ui, state) ?: return
        dispatchAction(MonopolyPlayerAction(type = "BID", playerId = bidderId, amount = amount))
    }

    fun onPassAuction() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val bidderId = actingAuctionBidderId(ui, state) ?: return
        dispatchAction(MonopolyPlayerAction(type = "PASS_AUCTION", playerId = bidderId))
    }

    fun onBuildHouse(spaceIndex: Int) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        dispatchAction(MonopolyPlayerAction(type = "BUILD", playerId = actorId, spaceIndex = spaceIndex))
    }

    fun onSellHouse(spaceIndex: Int) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        dispatchAction(MonopolyPlayerAction(type = "SELL", playerId = actorId, spaceIndex = spaceIndex))
    }

    fun onMortgageProperty(spaceIndex: Int) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        dispatchAction(MonopolyPlayerAction(type = "MORTGAGE", playerId = actorId, spaceIndex = spaceIndex))
    }

    fun onUnmortgageProperty(spaceIndex: Int) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        dispatchAction(MonopolyPlayerAction(type = "UNMORTGAGE", playerId = actorId, spaceIndex = spaceIndex))
    }

    fun onRespondToTrade(accept: Boolean) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val trade = state.pendingTrade ?: return
        val responderId = if (ui.playMode == GuildPlayMode.PASS_AND_PLAY) {
            trade.toPlayerId
        } else {
            val localId = currentLocalSeatId(ui, state) ?: return
            if (localId == trade.toPlayerId || localId == trade.fromPlayerId) localId else return
        }
        dispatchAction(MonopolyPlayerAction(type = "RESPOND_TRADE", playerId = responderId, accept = accept))
    }

    fun onConcludeByNetWorth() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        if (!isAuthoritative(ui)) return
        val next = MonopolyEngine.concludeMatchByNetWorth(state)
        commitAuthoritativeState(next, ui)
    }

    private fun dispatchCurrentPlayerAction(type: String) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val actorId = actingPlayerId(ui, state) ?: return
        dispatchAction(MonopolyPlayerAction(type = type, playerId = actorId))
    }

    private fun dispatchAction(action: MonopolyPlayerAction) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        when (ui.playMode) {
            GuildPlayMode.PASS_AND_PLAY -> applyAuthoritativeAction(action)
            GuildPlayMode.NEARBY_LOCAL -> {
                if (nearbyState.value.role == NearbyRole.HOST) {
                    applyAuthoritativeAction(action)
                } else {
                    nearbyManager.sendGameActionJsonToHost(
                        GameCatalog.MONOPOLY_ID,
                        MonopolyPlayerAction.toJson(action),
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
                            actionType = "MONOPOLY_ACTION",
                            payloadMap = mapOf("action" to MonopolyPlayerAction.toMap(action)),
                        ).onFailure { err ->
                            postError(err.message ?: "Failed to send Monopoly action.", "ارسال حرکت مونوپولی ناموفق بود.")
                        }
                    }
                }
            }
        }
    }

    private fun applyAuthoritativeAction(action: MonopolyPlayerAction) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val next = reduceAction(state, action)
        if (next == state) return
        playSfxForAction(action)
        commitAuthoritativeState(next, ui)
    }

    private fun reduceAction(state: MonopolyGameState, action: MonopolyPlayerAction): MonopolyGameState =
        when (action.type) {
            "ROLL_DICE" -> MonopolyEngine.rollDice(state, action.playerId)
            "PAY_BAIL" -> MonopolyEngine.payJailBail(state, action.playerId)
            "USE_JAIL_CARD" -> MonopolyEngine.useJailCard(state, action.playerId)
            "BUY" -> MonopolyEngine.buyCurrentProperty(state, action.playerId)
            "DECLINE" -> MonopolyEngine.declineCurrentProperty(state, action.playerId)
            "BID" -> MonopolyEngine.placeAuctionBid(state, action.playerId, action.amount)
            "PASS_AUCTION" -> MonopolyEngine.passAuction(state, action.playerId)
            "BUILD" -> MonopolyEngine.buildHouse(state, action.playerId, action.spaceIndex)
            "SELL" -> MonopolyEngine.sellHouse(state, action.playerId, action.spaceIndex)
            "MORTGAGE" -> MonopolyEngine.mortgageProperty(state, action.playerId, action.spaceIndex)
            "UNMORTGAGE" -> MonopolyEngine.unmortgageProperty(state, action.playerId, action.spaceIndex)
            "PROPOSE_TRADE" -> MonopolyEngine.proposeTrade(
                state = state,
                fromPlayerId = action.playerId,
                toPlayerId = action.targetPlayerId,
                offerSpaces = action.offerSpaces,
                requestSpaces = action.requestSpaces,
                offerCash = action.offerCash,
                requestCash = action.requestCash,
                offerJailCards = action.offerJailCards,
                requestJailCards = action.requestJailCards,
            )
            "RESPOND_TRADE" -> MonopolyEngine.respondToTrade(state, action.playerId, action.accept)
            "SETTLE_DEBT" -> MonopolyEngine.settlePendingDebt(state, action.playerId)
            "BANKRUPTCY" -> MonopolyEngine.declareBankruptcy(state, action.playerId)
            "END_TURN" -> MonopolyEngine.endTurn(state, action.playerId)
            else -> state
        }

    private fun commitAuthoritativeState(next: MonopolyGameState, prevUi: MonopolyUiState) {
        val prevActiveId = prevUi.matchState?.activePlayer?.id
        val nextActive = next.activePlayer
        val humanCount = next.players.count { !it.isBot && !it.bankrupt }
        val handoff = if (
            prevUi.playMode == GuildPlayMode.PASS_AND_PLAY &&
            humanCount > 1 &&
            nextActive != null &&
            !nextActive.isBot &&
            nextActive.id != prevActiveId &&
            next.phaseEnum() == MonopolyPhase.ROLL_DICE
        ) {
            nextActive.name
        } else {
            null
        }
        val nextViewing = when (prevUi.playMode) {
            GuildPlayMode.PASS_AND_PLAY -> {
                if (nextActive != null && !nextActive.isBot) nextActive.id else prevUi.viewingPlayerId
            }
            else -> currentLocalSeatId(prevUi, next) ?: prevUi.viewingPlayerId
        }

        playTransitionAudioCues(prevUi.matchState, next)

        _uiState.update {
            it.copy(
                matchState = next,
                viewingPlayerId = nextViewing,
                handoffPlayerName = handoff,
                botThinking = MonopolySmartBotEngine.nextAction(next) != null,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }

        persistLocalMatch(next)

        if (prevUi.playMode == GuildPlayMode.NEARBY_LOCAL && nearbyState.value.role == NearbyRole.HOST) {
            nearbyManager.broadcastGameStateJson(
                gameId = GameCatalog.MONOPOLY_ID,
                stateJson = MonopolyStateCodec.toRedactedJson(next),
                voiceChatEnabled = prevUi.nearbyVoiceChatEnabled,
            )
            if (next.phaseEnum() == MonopolyPhase.GAME_OVER) {
                nearbyManager.updateHostMatchStatus(false)
            }
        }
        if (prevUi.playMode == GuildPlayMode.ONLINE && latestOnlineRoom != null) {
            publishOnlineState(next, latestOnlineRoom!!.roomCode)
        }

        if (next.phaseEnum() == MonopolyPhase.GAME_OVER) {
            emitMatchCompletion(next, prevUi)
        } else {
            scheduleBotsIfNeeded()
        }
    }

    // -------------------------------------------------------------------------
    // Smart Bot Execution Loop
    // -------------------------------------------------------------------------

    private fun scheduleBotsIfNeeded() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        if (!isAuthoritative(ui)) return
        if (ui.handoffPlayerName != null) return
        if (state.phaseEnum() == MonopolyPhase.GAME_OVER) return
        if (MonopolySmartBotEngine.nextAction(state) == null) return

        botJob?.cancel()
        botJob = viewModelScope.launch {
            val delayMs = when (state.phaseEnum()) {
                MonopolyPhase.AUCTION -> 750L
                MonopolyPhase.RESOLVE_SPACE -> 850L
                MonopolyPhase.ROLL_DICE -> 900L
                else -> 650L
            }
            delay(delayMs)
            val latestUi = _uiState.value
            val latestState = latestUi.matchState ?: return@launch
            if (latestUi.handoffPlayerName != null) return@launch
            val action = withContext(Dispatchers.Default) {
                MonopolySmartBotEngine.nextAction(latestState)
            } ?: return@launch
            val next = MonopolySmartBotEngine.applyAction(latestState, action)
            if (next != latestState) {
                when (action) {
                    is com.example.games.monopoly.engine.MonopolyBotAction.BuildHouse -> playSfx(BoardSfx.TILE_PLACE)
                    is com.example.games.monopoly.engine.MonopolyBotAction.PlaceAuctionBid -> playSfx(BoardSfx.BUTTON_CLICK)
                    else -> Unit
                }
                commitAuthoritativeState(next, latestUi)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Online Cloud Rooms (Firestore)
    // -------------------------------------------------------------------------

    fun syncOnlineRoom(room: OnlineRoomSummary?) {
        if (room == null || room.gameId != GameCatalog.MONOPOLY_ID) {
            if (_uiState.value.isOnline) {
                detachOnlineRuntime()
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
        val decoded = MonopolyStateCodec.fromFirestoreBoardState(room.rawBoardState) ?: return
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
                botThinking = MonopolySmartBotEngine.nextAction(decoded) != null,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        ensureOnlineHostRuntime(room, uid)
        if (decoded.phaseEnum() == MonopolyPhase.GAME_OVER) {
            emitMatchCompletion(decoded, _uiState.value)
        } else {
            scheduleBotsIfNeeded()
        }
    }

    fun startOnlineMatchAsHost(room: OnlineRoomSummary, overrideSeats: List<LobbySeat>? = null) {
        val uid = currentUid() ?: run {
            postError("Sign in to start an online Monopoly match.", "برای شروع بازی آنلاین مونوپولی وارد شوید.")
            return
        }
        if (room.hostUid != uid || room.gameId != GameCatalog.MONOPOLY_ID || room.status != "LOBBY") return
        if (!isStartingOnlineMatch.compareAndSet(false, true)) return

        val base = (overrideSeats ?: room.roster).ifEmpty { room.roster }
        val targetCount = maxOf(base.size, 2).coerceIn(2, 6)
        val padded = padOnlineSeats(base, targetCount, uid, _uiState.value.localDisplayName, _uiState.value.localAvatarId)
        val deduped = PlayerNameUtils.deduplicateNames(
            items = padded,
            nameSelector = { it.name },
            fallbackPrefix = "Tycoon",
            updater = { seat, unique -> seat.copy(name = unique) },
        )
        val specs = deduped.mapIndexed { idx, seat ->
            MonopolySeatSpec(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                token = MonopolyToken.forSeat(idx),
            )
        }
        val state = MonopolyEngine.createMatch(
            seats = specs,
            config = _uiState.value.config,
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
                    turnNumber = state.roundNumber,
                    phase = state.phase,
                    revision = state.revision,
                    boardMap = MonopolyStateCodec.toFirestoreBoardState(state),
                    updatedRoster = deduped,
                    gameId = GameCatalog.MONOPOLY_ID,
                    privateSeatPayloads = MonopolyStateCodec.encodePrivateSeatPayloads(state, memberUids, room.hostUid),
                ).onFailure { err ->
                    postError(err.message ?: "Failed to publish Monopoly board.", "انتشار تخته مونوپولی ناموفق بود.")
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
                if (state != null && (_uiState.value.playMode != GuildPlayMode.ONLINE || state.phaseEnum() == MonopolyPhase.GAME_OVER)) break
                firestoreRepo.submitRawRoomAction(
                    room = activeRoom,
                    actionType = "MONOPOLY_HEARTBEAT",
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
                if (ui.playMode != GuildPlayMode.ONLINE || state.phaseEnum() == MonopolyPhase.GAME_OVER) break
                val now = System.currentTimeMillis()
                var records = onlineDisconnectRecords
                for (player in state.players) {
                    if (player.isBot || player.bankrupt || player.id == room.hostUid || player.disconnectedBotTakeover) continue
                    val lastSeen = onlineMemberLastSeenMs[player.id]
                    if (lastSeen != null && (now - lastSeen) >= 35_000L && player.id !in records) {
                        records = MonopolyDisconnectSupport.markDisconnected(records, player.id, now)
                    }
                }
                val (updated, nextRecords) = MonopolyDisconnectSupport.evaluateTimeouts(state, records, now)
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
                actionType = "MONOPOLY_RECLAIM_SEAT",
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
                "MONOPOLY_HEARTBEAT", "MONOPOLY_RECLAIM_SEAT" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val (restored, cleaned) = MonopolyDisconnectSupport.markReconnected(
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
                "MONOPOLY_DISCONNECT" -> {
                    onlineMemberLastSeenMs.remove(envelope.senderUid)
                    onlineDisconnectRecords = MonopolyDisconnectSupport.markDisconnected(
                        records = onlineDisconnectRecords,
                        playerId = envelope.senderUid,
                        nowMs = nowMs,
                    )
                    firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
                    continue
                }
                "MONOPOLY_ACTION" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val (restored, cleaned) = MonopolyDisconnectSupport.markReconnected(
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
            @Suppress("UNCHECKED_CAST")
            val rawMap = envelope.rawPayload["action"] as? Map<String, Any?>
            val rawAction = MonopolyPlayerAction.fromMap(rawMap)
            if (rawAction != null && latest.players.any { it.id == envelope.senderUid }) {
                val bound = rawAction.copy(playerId = envelope.senderUid)
                val reduced = reduceAction(latest, bound)
                if (reduced != latest) {
                    latest = reduced
                    changed = true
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

    private fun publishOnlineState(state: MonopolyGameState, roomCode: String) {
        val room = latestOnlineRoom ?: return
        val finished = state.phaseEnum() == MonopolyPhase.GAME_OVER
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
                turnNumber = state.roundNumber,
                phase = state.phase,
                revision = state.revision,
                boardMap = MonopolyStateCodec.toFirestoreBoardState(state),
                updatedRoster = activeOnlineRoster.ifEmpty { room.roster },
                gameId = GameCatalog.MONOPOLY_ID,
                privateSeatPayloads = MonopolyStateCodec.encodePrivateSeatPayloads(state, memberUids, room.hostUid),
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
                postError(err.message ?: "Failed to sync Monopoly state.", "همگام‌سازی وضعیت مونوپولی ناموفق بود.")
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
            playerId = ui.localPlayerId.ifBlank { "monopoly_host" },
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.MONOPOLY_ID,
            onlineUid = currentUid(),
        )
    }

    fun scanNearbyTables() {
        val ui = _uiState.value
        _uiState.update { it.copy(playMode = GuildPlayMode.NEARBY_LOCAL) }
        nearbyManager.startScanning(
            guestDisplayName = ui.localDisplayName,
            playerId = ui.localPlayerId.ifBlank { "monopoly_guest" },
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.MONOPOLY_ID,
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
        val hostId = ui.localPlayerId.ifBlank { "monopoly_host" }
        val targetCount = maxOf(ui.nearbyRoster.size + 1, ui.playerCount).coerceIn(2, 6)
        val padded = padOnlineSeats(ui.nearbyRoster, targetCount, hostId, ui.localDisplayName, ui.localAvatarId)
        val deduped = PlayerNameUtils.deduplicateNames(
            items = padded,
            nameSelector = { it.name },
            fallbackPrefix = "Tycoon",
            updater = { seat, unique -> seat.copy(name = unique) },
        )
        val specs = deduped.mapIndexed { idx, seat ->
            MonopolySeatSpec(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                token = MonopolyToken.forSeat(idx),
            )
        }
        val state = MonopolyEngine.createMatch(
            seats = specs,
            config = ui.config,
            matchId = "monopoly_nearby_${UUID.randomUUID().toString().take(8)}",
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
        nearbyManager.broadcastGameStateJson(
            gameId = GameCatalog.MONOPOLY_ID,
            stateJson = MonopolyStateCodec.toRedactedJson(state),
            voiceChatEnabled = ui.nearbyVoiceChatEnabled,
        )
        playSfx(BoardSfx.MILESTONE_FANFARE)
        scheduleBotsIfNeeded()
    }

    private fun observeNearbyPackets() {
        viewModelScope.launch {
            nearbyManager.incomingPackets.collect { (endpointId, packet) ->
                if (packet.gameId != GameCatalog.MONOPOLY_ID) return@collect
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
                        val remote = MonopolyStateCodec.fromJson(packet.stateJson) ?: return@collect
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
                                botThinking = MonopolySmartBotEngine.nextAction(remote) != null,
                            )
                        }
                        if (remote.phaseEnum() == MonopolyPhase.GAME_OVER) {
                            emitMatchCompletion(remote, _uiState.value)
                        }
                    }
                    "PLAYER_ACTION" -> {
                        if (nearbyState.value.role != NearbyRole.HOST) return@collect
                        val action = MonopolyPlayerAction.fromJson(packet.actionJson) ?: return@collect
                        val senderId = nearbyEndpointToPlayerId[endpointId]
                            ?: nearbyManager.authenticatedPlayerIdForEndpoint(endpointId)
                            ?: return@collect
                        applyAuthoritativeAction(action.copy(playerId = senderId))
                    }
                }
            }
        }
    }

    private fun handleNearbyHello(endpointId: String, packet: NearbyWirePacket) {
        if (nearbyState.value.role != NearbyRole.HOST) return
        val guestId = packet.senderPlayerId?.takeIf { it.isNotBlank() } ?: "mono_guest_${endpointId.take(6)}"
        val guestName = packet.senderName?.takeIf { it.isNotBlank() } ?: "Guest"
        val guestAvatar = packet.senderAvatarId ?: 1

        val current = _uiState.value
        val activeMatch = current.matchState
        if (activeMatch != null && current.playMode == GuildPlayMode.NEARBY_LOCAL && activeMatch.phaseEnum() != MonopolyPhase.GAME_OVER) {
            val knownSeat = activeMatch.players.firstOrNull {
                it.id == guestId && (!it.isBot || it.id in current.disconnectedRecords)
            }
            if (knownSeat == null) {
                nearbyEndpointToPlayerId.remove(endpointId)
                nearbyManager.sendJoinRejected(endpointId, GameCatalog.MONOPOLY_ID, "Match already in progress.")
                nearbyManager.disconnectEndpoint(endpointId)
                return
            }
            nearbyEndpointToPlayerId.entries.removeAll { it.value == guestId && it.key != endpointId }
            nearbyEndpointToPlayerId[endpointId] = guestId
            nearbyManager.replacePlayerEndpoint(guestId, endpointId, packet.sessionToken)
            val (restored, cleanedRecords) = MonopolyDisconnectSupport.markReconnected(
                activeMatch,
                current.disconnectedRecords,
                guestId,
            )
            _uiState.update { it.copy(matchState = restored, disconnectedRecords = cleanedRecords) }
            nearbyManager.sendSeatAssigned(endpointId, GameCatalog.MONOPOLY_ID, guestId)
            nearbyManager.sendGameStateJsonToEndpoint(
                endpointId = endpointId,
                gameId = GameCatalog.MONOPOLY_ID,
                stateJson = MonopolyStateCodec.toRedactedJson(restored),
                voiceChatEnabled = current.nearbyVoiceChatEnabled,
            )
            return
        }

        nearbyEndpointToPlayerId.entries.removeAll { it.value == guestId && it.key != endpointId }
        nearbyEndpointToPlayerId[endpointId] = guestId
        nearbyManager.replacePlayerEndpoint(guestId, endpointId, packet.sessionToken)

        val nextRoster = (current.nearbyRoster.filterNot { it.id == guestId } + LobbySeat(
            id = guestId,
            name = guestName,
            colorIndex = (current.nearbyRoster.size + 1) % 6,
            avatarId = guestAvatar,
            isBot = false,
            ready = true,
        )).take(5)
        _uiState.update { it.copy(nearbyRoster = nextRoster) }
        nearbyManager.sendSeatAssigned(endpointId, GameCatalog.MONOPOLY_ID, guestId)
        nearbyManager.broadcastRoster(roster = nextRoster, voiceChatEnabled = current.nearbyVoiceChatEnabled)
    }

    private fun observeNearbyDisconnects() {
        viewModelScope.launch {
            nearbyManager.disconnectedEndpoints.collect { endpointId ->
                if (nearbyState.value.role != NearbyRole.HOST) return@collect
                val lostId = nearbyEndpointToPlayerId.remove(endpointId) ?: return@collect
                val current = _uiState.value
                val match = current.matchState
                if (match != null && current.playMode == GuildPlayMode.NEARBY_LOCAL && match.phaseEnum() != MonopolyPhase.GAME_OVER) {
                    val updatedRecords = MonopolyDisconnectSupport.markDisconnected(current.disconnectedRecords, lostId)
                    _uiState.update { it.copy(disconnectedRecords = updatedRecords) }
                    ensureDisconnectGraceTicker()
                } else {
                    val pruned = current.nearbyRoster.filterNot { it.id == lostId }
                    _uiState.update { it.copy(nearbyRoster = pruned) }
                    nearbyManager.broadcastRoster(roster = pruned, voiceChatEnabled = current.nearbyVoiceChatEnabled)
                }
            }
        }
    }

    private fun ensureDisconnectGraceTicker() {
        if (disconnectTickerJob?.isActive == true) return
        disconnectTickerJob = viewModelScope.launch {
            while (true) {
                delay(2_000L)
                val ui = _uiState.value
                val match = ui.matchState
                if (match == null || ui.disconnectedRecords.isEmpty() || match.phaseEnum() == MonopolyPhase.GAME_OVER) {
                    break
                }
                val (updatedState, updatedRecords) = MonopolyDisconnectSupport.evaluateTimeouts(
                    match,
                    ui.disconnectedRecords,
                )
                if (updatedState != match) {
                    _uiState.update { it.copy(disconnectedRecords = updatedRecords) }
                    commitAuthoritativeState(updatedState, ui)
                }
            }
        }
    }

    fun leaveActiveMatch() {
        botJob?.cancel()
        disconnectTickerJob?.cancel()
        detachOnlineRuntime()
        if (_uiState.value.playMode == GuildPlayMode.NEARBY_LOCAL) {
            stopNearbySession()
        }
        _uiState.update {
            it.copy(
                matchState = null,
                handoffPlayerName = null,
                inspectedSpaceIndex = null,
                tradeDraft = MonopolyTradeDraft(),
                showLogsDialog = false,
                showRulesDialog = false,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                disconnectedRecords = emptyMap(),
                botThinking = false,
            )
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    fun canLocalUserControlActiveTurn(ui: MonopolyUiState, state: MonopolyGameState): Boolean {
        if (ui.handoffPlayerName != null) return false
        val controller = if (state.phaseEnum() == MonopolyPhase.DEBT_RECOVERY) {
            state.pendingDebt?.debtorId?.let { state.playerById(it) }
        } else {
            state.activePlayer
        } ?: return false
        if (controller.bankrupt || controller.isBot || controller.disconnectedBotTakeover) return false
        return if (ui.playMode == GuildPlayMode.PASS_AND_PLAY) {
            true
        } else {
            controller.id == currentLocalSeatId(ui, state)
        }
    }

    fun canLocalUserBidInAuction(ui: MonopolyUiState, state: MonopolyGameState): Boolean {
        val auction = state.activeAuction ?: return false
        val bidder = state.playerById(auction.currentTurnBidderId) ?: return false
        if (bidder.isBot || bidder.disconnectedBotTakeover) return false
        return if (ui.playMode == GuildPlayMode.PASS_AND_PLAY) {
            true
        } else {
            bidder.id == currentLocalSeatId(ui, state)
        }
    }

    private fun actingPlayerId(ui: MonopolyUiState, state: MonopolyGameState): String? {
        if (state.phaseEnum() == MonopolyPhase.DEBT_RECOVERY) {
            val debtorId = state.pendingDebt?.debtorId ?: return null
            val debtor = state.playerById(debtorId) ?: return null
            if (debtor.isBot || debtor.disconnectedBotTakeover) return null
            return if (ui.playMode == GuildPlayMode.PASS_AND_PLAY || debtorId == currentLocalSeatId(ui, state)) {
                debtorId
            } else {
                null
            }
        }
        val active = state.activePlayer ?: return null
        if (active.isBot || active.disconnectedBotTakeover) return null
        return if (ui.playMode == GuildPlayMode.PASS_AND_PLAY || active.id == currentLocalSeatId(ui, state)) {
            active.id
        } else {
            null
        }
    }

    private fun actingAuctionBidderId(ui: MonopolyUiState, state: MonopolyGameState): String? {
        val bidderId = state.activeAuction?.currentTurnBidderId ?: return null
        val bidder = state.playerById(bidderId) ?: return null
        if (bidder.isBot || bidder.disconnectedBotTakeover) return null
        return if (ui.playMode == GuildPlayMode.PASS_AND_PLAY || bidderId == currentLocalSeatId(ui, state)) {
            bidderId
        } else {
            null
        }
    }

    private fun currentLocalSeatId(ui: MonopolyUiState, state: MonopolyGameState): String? {
        val uid = currentUid()
        return state.players.firstOrNull { it.id == uid || it.id == ui.localPlayerId }?.id
    }

    private fun isAuthoritative(ui: MonopolyUiState): Boolean = when (ui.playMode) {
        GuildPlayMode.PASS_AND_PLAY -> true
        GuildPlayMode.NEARBY_LOCAL -> nearbyState.value.role == NearbyRole.HOST
        GuildPlayMode.ONLINE -> currentUid() != null && latestOnlineRoom?.hostUid == currentUid()
    }

    private fun currentUid(): String? = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()

    private fun emitMatchCompletion(state: MonopolyGameState, ui: MonopolyUiState) {
        if (!completedMatchIds.add(state.matchId)) return
        val ranked = MonopolyEngine.rankPlayers(state)
        val winner = ranked.firstOrNull() ?: return
        val localPlayer = state.playerById(currentLocalSeatId(ui, state))
            ?: state.players.firstOrNull { !it.isBot }
            ?: winner
        val localRank = (ranked.indexOfFirst { it.id == localPlayer.id }.takeIf { it >= 0 } ?: 0) + 1
        val ownedRailroads = MonopolyBoardData.railroadIndices.count { state.properties[it]?.ownerId == localPlayer.id }

        _matchCompletions.tryEmit(
            MonopolyMatchCompletion(
                matchId = state.matchId,
                mode = ui.playMode,
                localPlayerId = localPlayer.id,
                localPlayerName = localPlayer.name,
                localAvatarId = localPlayer.avatarId,
                winnerName = winner.name,
                wonMatch = winner.id == localPlayer.id,
                localRank = localRank,
                localNetWorth = MonopolyEngine.calculateNetWorth(state, localPlayer.id),
                ownedRailroads = ownedRailroads,
                auctionsWon = localPlayer.auctionsWon,
                highestHotelsOwned = localPlayer.highestHotelsOwned,
                everMortgaged = localPlayer.everMortgaged,
                playerCount = state.players.size,
                onlineRoomCode = ui.activeOnlineRoomCode,
            ),
        )
        val completedMonopolies = MonopolyColorGroup.entries
            .filter { it.isBuildableStreet() }
            .count { MonopolyEngine.ownsFullColorGroup(state, localPlayer.id, it) }
        _missionEvents.tryEmit(
            MissionEvent.MatchFinished(
                gameId = GameCatalog.MONOPOLY_ID,
                won = winner.id == localPlayer.id,
                completedMonopolies = completedMonopolies,
                dealsClosed = localPlayer.tradesCompleted,
            ),
        )
        playSfx(BoardSfx.MILESTONE_FANFARE)
    }

    private fun playTransitionAudioCues(previous: MonopolyGameState?, next: MonopolyGameState) {
        val cues = MonopolyAudioCueDetector.detectCues(previous, next)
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

    private fun playSfxForAction(action: MonopolyPlayerAction) {
        when (action.type) {
            // ROLL_DICE, BUY (and Pass GO / Pay Rent / Card Draw) are handled by MonopolyAudioCueDetector
            "ROLL_DICE", "BUY" -> Unit
            "BUILD", "UNMORTGAGE" -> playSfx(BoardSfx.TILE_PLACE)
            "PROPOSE_TRADE" -> playSfx(BoardSfx.TRADE_PROPOSE)
            "RESPOND_TRADE" -> playSfx(if (action.accept) BoardSfx.TRADE_ACCEPTED else BoardSfx.TRADE_REJECTED)
            "SETTLE_DEBT" -> playSfx(BoardSfx.MONOPOLY_PAY_RENT)
            "BID", "PAY_BAIL" -> playSfx(BoardSfx.BUTTON_CLICK)
            "BANKRUPTCY" -> playSfx(BoardSfx.CONTRACT_BROKEN)
            else -> playSfx(BoardSfx.BUTTON_CLICK)
        }
    }

    private fun playSfx(sfx: BoardSfx) {
        soundManager?.play(sfx)
    }

    private fun postError(en: String, fa: String) {
        _uiState.update { it.copy(lastErrorEn = en, lastErrorFa = fa) }
    }

    private fun defaultSeats(
        count: Int,
        localId: String,
        localName: String,
        localAvatar: Int,
    ): List<MonopolySeatDraft> {
        val botNames = listOf("Arthur Vance", "Clara Sterling", "Victor Hale", "Evelyn Ward", "Miles Corbin")
        return List(count.coerceIn(2, 6)) { idx ->
            if (idx == 0) {
                MonopolySeatDraft(
                    id = localId.ifBlank { "mono_p1" },
                    name = localName.ifBlank { "Guild Player" },
                    avatarId = localAvatar,
                    isBot = false,
                    token = MonopolyToken.forSeat(0),
                )
            } else {
                MonopolySeatDraft(
                    id = "mono_seat_${idx + 1}",
                    name = botNames[(idx - 1) % botNames.size],
                    avatarId = (idx * 4 + 2) % 30,
                    isBot = true,
                    token = MonopolyToken.forSeat(idx),
                )
            }
        }
    }

    private fun padOnlineSeats(
        existing: List<LobbySeat>,
        targetCount: Int,
        hostId: String,
        hostName: String,
        hostAvatar: Int,
    ): List<LobbySeat> {
        val list = mutableListOf<LobbySeat>()
        if (existing.none { it.id == hostId }) {
            list.add(LobbySeat(id = hostId, name = hostName, colorIndex = 0, avatarId = hostAvatar, isBot = false, ready = true, host = true))
        }
        list.addAll(existing)
        val botNames = listOf("Arthur Vance", "Clara Sterling", "Victor Hale", "Evelyn Ward", "Miles Corbin")
        var botIdx = 0
        while (list.size < targetCount) {
            list.add(
                LobbySeat(
                    id = "mono_bot_${list.size + 1}",
                    name = botNames[botIdx++ % botNames.size],
                    colorIndex = list.size % 6,
                    avatarId = (list.size * 5 + 3) % 30,
                    isBot = true,
                    ready = true,
                ),
            )
        }
        return list.take(targetCount)
    }

    override fun onCleared() {
        botJob?.cancel()
        disconnectTickerJob?.cancel()
        detachOnlineRuntime()
        super.onCleared()
    }
}
