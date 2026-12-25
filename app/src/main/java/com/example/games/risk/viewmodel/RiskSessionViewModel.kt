package com.example.games.risk.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.BoardSfx
import com.example.core.audio.GuildSoundManager
import com.example.core.missions.MissionEvent
import com.example.core.multiplayer.firebase.FirestoreOnlineRepository
import com.example.core.multiplayer.firebase.OnlineActionEnvelope
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyConnectionsManager
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.multiplayer.nearby.NearbySeatReconciler
import com.example.core.preparation.GamePreparationAction
import com.example.core.preparation.GamePreparationCodec
import com.example.core.preparation.GamePreparationEngine
import com.example.core.preparation.GamePreparationState
import com.example.core.preparation.PreparationActionTypes
import com.example.core.preparation.PreparationPhase
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.profile.PlayerNameUtils
import com.example.core.profile.UserPreferencesStore
import com.example.core.registry.GameCatalog
import com.example.core.storage.ActiveMatchPersistenceStore
import com.example.core.storage.SavedLocalMatchRecord
import com.example.core.storage.SavedLocalMatchSummary
import com.example.games.risk.engine.RiskBotAi
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.engine.RiskStateCodec
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionOutcome
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskMatchOptions
import com.example.games.risk.model.RiskObjectiveCard
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTroopLimitMode
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.ui.components.RiskBattleAnimationEvent
import com.example.games.risk.ui.components.RiskTerritoryChargeDetector
import com.example.games.risk.ui.components.RiskTerritoryChargeEvent
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

data class RiskMatchCompletionSummary(
    val sessionId: String,
    val mode: String,
    val localPlayerId: String,
    val localPlayerName: String,
    val winnerName: String,
    val localRank: Int,
    val playerCount: Int,
    val territoriesHeld: Int,
    val territoriesConquered: Int,
    val battlesWon: Int,
    val continentsHeldPeak: Int,
    val cardSetsTraded: Int,
    val wonMatch: Boolean,
    val wonViaBlitz: Boolean,
    val onlineRoomCode: String? = null,
)

data class RiskUiState(
    val localPlayerId: String = "risk_${UUID.randomUUID().toString().take(8)}",
    val localDisplayName: String = "Guild Commander",
    val localAvatarId: Int = 0,
    // Pass-and-Play Setup
    val passAndPlaySeats: List<LobbySeat> = listOf(
        LobbySeat("rp1", "Commander", 0, ready = true, host = true, avatarId = 0, isBot = false),
        LobbySeat("rp2", "General Vance", 1, ready = true, host = false, avatarId = 5, isBot = true),
        LobbySeat("rp3", "Marshal Aria", 2, ready = true, host = false, avatarId = 11, isBot = true),
    ),
    val selectedVictoryMode: RiskVictoryMode = RiskVictoryMode.WORLD_DOMINATION,
    val selectedSetupStyle: RiskSetupStyle = RiskSetupStyle.AUTO_DEAL,
    val revisedStaticSetup: Boolean = false,
    val troopLimitMode: RiskTroopLimitMode = RiskTroopLimitMode.UNLIMITED,
    val selectedBotDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
    // Nearby Local Setup
    val nearbyRoster: List<LobbySeat> = emptyList(),
    val nearbyVoiceChatEnabled: Boolean = true,
    // Toggleable Game Preparation Stage
    val preparationStageEnabled: Boolean = false,
    val activePreparation: GamePreparationState? = null,
    // Active Match State
    val gameState: RiskGameState? = null,
    val viewingPlayerId: String? = null,
    val privacyCurtainForPlayerId: String? = null,
    val activeOnlineRoomCode: String? = null,
    val activeOnlineHostUid: String? = null,
    // Interactive Map & Command Dock State
    val selectedOriginId: String? = null,
    val selectedTargetId: String? = null,
    val deployBatchSize: Int = 1, // 1, 5, or -1 (All)
    val selectedAttackDice: Int = 3,
    val selectedCardIds: Set<String> = emptySet(),
    val showCardsSheet: Boolean = false,
    val showMissionDialog: Boolean = false,
    val showObjectivesSheet: Boolean = false,
    val showRulesDialog: Boolean = false,
    val showBattleLogSheet: Boolean = false,
    val showCommandersSheet: Boolean = false,
    val newlyRevealedObjective: RiskObjectiveCard? = null,
    val lastConqueredTerritoryId: String? = null,
    val activeBattleAnimation: RiskBattleAnimationEvent? = null,
    val activeTerritoryCharge: RiskTerritoryChargeEvent? = null,
    val activeEnemyTurnCharges: Map<String, Int> = emptyMap(),
    val mapAutoZoomEnabled: Boolean = true,
    val showOtherPlayersDiceRolls: Boolean = true,
    val showOwnerFlagsLayer: Boolean = true,
    val isBotThinking: Boolean = false,
    val bannerMessage: String? = null,
    val savedLocalMatch: SavedLocalMatchSummary? = null,
) {
    fun currentMatchOptions(): RiskMatchOptions = RiskMatchOptions(
        victoryMode = selectedVictoryMode,
        setupStyle = selectedSetupStyle,
        revisedStaticSetup = revisedStaticSetup,
        troopLimitMode = troopLimitMode,
        botDifficulty = selectedBotDifficulty,
        preparationStageEnabled = preparationStageEnabled,
    ).normalized()
}

class RiskSessionViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferencesStore(application)
    private val matchStore = ActiveMatchPersistenceStore(application)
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

    private val _uiState = MutableStateFlow(RiskUiState())
    val uiState: StateFlow<RiskUiState> = _uiState.asStateFlow()

    val nearbyState: StateFlow<NearbyConnectionUiState> = nearbyManager.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NearbyConnectionUiState())

    private val _missionEvents = MutableSharedFlow<MissionEvent>(extraBufferCapacity = 32)
    val missionEvents: SharedFlow<MissionEvent> = _missionEvents.asSharedFlow()

    private val _matchCompletions = MutableSharedFlow<RiskMatchCompletionSummary>(extraBufferCapacity = 8)
    val matchCompletions: SharedFlow<RiskMatchCompletionSummary> = _matchCompletions.asSharedFlow()

    private var botTurnJob: Job? = null
    private var prepBotJob: Job? = null
    private var chargeClearJob: Job? = null
    private var onlineActionsJob: Job? = null
    private var disconnectWatchdogJob: Job? = null
    private var onlineHeartbeatJob: Job? = null
    private var latestOnlineRoom: OnlineRoomSummary? = null
    private val processedOnlineActionIds = mutableSetOf<String>()
    private val recordedCompletedSessionIds = mutableSetOf<String>()
    private val onlineMemberLastSeenMs = mutableMapOf<String, Long>()
    private val isStartingOnlineMatch = AtomicBoolean(false)

    private val nearbyEndpointToPlayerId = mutableMapOf<String, String>()
    private val nearbyRawSeats = mutableListOf<LobbySeat>()

    companion object {
        private const val ONLINE_HEARTBEAT_INTERVAL_MS = 20_000L
        private const val ONLINE_DISCONNECT_STALE_MS = 35_000L
        private const val WATCHDOG_TICK_MS = 1_000L
    }

    init {
        viewModelScope.launch {
            val persistentId = prefs.getOrCreateDevicePlayerId()
            val savedSummary = withContext(Dispatchers.IO) {
                matchStore.loadLocalMatchSummary(GameCatalog.RISK_ID)
            }
            val savedMapOptions = withContext(Dispatchers.IO) {
                Triple(
                    prefs.riskMapAutoZoomEnabled.first(),
                    prefs.riskShowOtherPlayersDiceRolls.first(),
                    prefs.riskShowOwnerFlagsLayer.first(),
                )
            }
            _uiState.update { current ->
                current.copy(
                    localPlayerId = if (current.gameState == null) persistentId else current.localPlayerId,
                    savedLocalMatch = current.savedLocalMatch ?: savedSummary,
                    mapAutoZoomEnabled = savedMapOptions.first,
                    showOtherPlayersDiceRolls = savedMapOptions.second,
                    showOwnerFlagsLayer = savedMapOptions.third,
                )
            }
        }
        observeNearbyPackets()
        observeNearbyDisconnects()
    }

    fun attachSoundManager(soundManager: GuildSoundManager) {
        sharedSoundManager = soundManager
    }

    fun syncLocalProfile(displayName: String, avatarId: Int) {
        _uiState.update { current ->
            val updatedSeats = current.passAndPlaySeats.mapIndexed { idx, seat ->
                if (idx == 0 && !seat.isBot) {
                    seat.copy(
                        name = displayName.ifBlank { seat.name },
                        avatarId = avatarId,
                    )
                } else seat
            }
            current.copy(
                localDisplayName = displayName.ifBlank { "Guild Commander" },
                localAvatarId = avatarId,
                passAndPlaySeats = updatedSeats,
            )
        }
    }

    private fun playSfx(sfx: BoardSfx) {
        sharedSoundManager?.play(sfx)
    }

    // ==================== PASS-AND-PLAY LOBBY ====================

    fun updateMatchOptions(options: RiskMatchOptions) {
        val safe = options.normalized()
        _uiState.update {
            it.copy(
                selectedVictoryMode = safe.victoryMode,
                selectedSetupStyle = safe.setupStyle,
                revisedStaticSetup = safe.revisedStaticSetup,
                troopLimitMode = safe.troopLimitMode,
                selectedBotDifficulty = safe.botDifficulty,
                preparationStageEnabled = safe.preparationStageEnabled,
            )
        }
        val cur = _uiState.value
        if (nearbyState.value.role == NearbyRole.HOST && cur.gameState == null && cur.activePreparation == null) {
            val snapshot = nearbyRawSeats.toList().ifEmpty { cur.nearbyRoster }
            nearbyManager.broadcastRoster(
                roster = snapshot,
                voiceChatEnabled = cur.nearbyVoiceChatEnabled,
                prepEnabled = safe.preparationStageEnabled,
                riskOptionsJson = RiskStateCodec.optionsToJson(safe),
            )
        }
    }

    fun setVictoryMode(mode: RiskVictoryMode) {
        updateMatchOptions(_uiState.value.currentMatchOptions().copy(victoryMode = mode))
    }

    fun setSetupStyle(style: RiskSetupStyle) {
        updateMatchOptions(_uiState.value.currentMatchOptions().copy(setupStyle = style))
    }

    fun setRevisedStaticSetup(enabled: Boolean) {
        updateMatchOptions(_uiState.value.currentMatchOptions().copy(revisedStaticSetup = enabled))
    }

    fun setTroopLimitMode(mode: RiskTroopLimitMode) {
        updateMatchOptions(_uiState.value.currentMatchOptions().copy(troopLimitMode = mode))
    }

    fun setPreparationStageEnabled(enabled: Boolean) {
        updateMatchOptions(_uiState.value.currentMatchOptions().copy(preparationStageEnabled = enabled))
    }

    private fun beginLocalPreparation(
        seats: List<LobbySeat>,
        mode: GameMode,
        provisionalMatch: RiskGameState? = null,
    ) {
        // The draft owns the table until ORDER_REVEAL: stop any stray turn loop or FX job from a
        // previous match so no bot action or animation can touch the provisional board.
        botTurnJob?.cancel()
        botTurnJob = null
        chargeClearJob?.cancel()
        chargeClearJob = null
        disconnectWatchdogJob?.cancel()
        disconnectWatchdogJob = null
        prepBotJob?.cancel()
        val initial = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.RISK_ID,
            mode = mode.name,
            seats = seats,
        )
        val provisionalViewerId = provisionalMatch?.let { match ->
            when (mode) {
                GameMode.PASS_AND_PLAY -> match.players.firstOrNull { !it.isBot }?.id
                    ?: match.players.firstOrNull()?.id
                GameMode.NEARBY_LOCAL -> _uiState.value.localPlayerId
                else -> null
            }
        }
        _uiState.update { current ->
            current.copy(
                activePreparation = initial,
                gameState = provisionalMatch ?: current.gameState,
                viewingPlayerId = provisionalViewerId ?: current.viewingPlayerId,
                privacyCurtainForPlayerId = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                isBotThinking = false,
                selectedOriginId = null,
                selectedTargetId = null,
                selectedCardIds = emptySet(),
                lastConqueredTerritoryId = null,
                activeBattleAnimation = null,
                activeTerritoryCharge = null,
                activeEnemyTurnCharges = emptyMap(),
                bannerMessage = null,
            )
        }
        if (mode == GameMode.NEARBY_LOCAL && nearbyState.value.role == NearbyRole.HOST) {
            if (provisionalMatch != null) {
                nearbyManager.lockMatchSeats(
                    allowedHumanPlayerIds = provisionalMatch.players.filterNot { it.isBot }.map { it.id }.toSet(),
                    botPlayerIds = provisionalMatch.players.filter { it.isBot }.map { it.id }.toSet(),
                )
                nearbyManager.updateHostMatchStatus(inMatch = true)
                broadcastRedactedNearbyState(
                    provisionalMatch,
                    voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
                )
            }
            nearbyManager.broadcastPreparationState(
                gameId = GameCatalog.RISK_ID,
                prepStateJson = GamePreparationCodec.encodeState(initial),
                voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
            )
        }
        schedulePrepBotIfNeeded(initial)
    }

    private fun applyAuthoritativePreparation(nextPrep: GamePreparationState) {
        val previous = _uiState.value
        val isAuthoritative = nextPrep.mode == GameMode.PASS_AND_PLAY.name ||
            (nextPrep.mode == GameMode.NEARBY_LOCAL.name && nearbyState.value.role == NearbyRole.HOST)
        val recoloredBoard = if (isAuthoritative && previous.gameState != null) {
            RiskEngine.applyPreparationUpdate(previous.gameState, nextPrep)
        } else {
            previous.gameState
        }
        _uiState.update {
            it.copy(
                activePreparation = nextPrep,
                gameState = recoloredBoard,
                bannerMessage = null,
            )
        }
        if (nextPrep.mode == GameMode.NEARBY_LOCAL.name && nearbyState.value.role == NearbyRole.HOST) {
            if (recoloredBoard != null && recoloredBoard !== previous.gameState) {
                // Push live color choices so every guest's map recolors as the draft advances.
                broadcastRedactedNearbyState(
                    recoloredBoard,
                    voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
                )
            }
            nearbyManager.broadcastPreparationState(
                gameId = GameCatalog.RISK_ID,
                prepStateJson = GamePreparationCodec.encodeState(nextPrep),
                voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
            )
        }
        schedulePrepBotIfNeeded(nextPrep)
    }

    private fun schedulePrepBotIfNeeded(prep: GamePreparationState) {
        val isHostOrPnp = prep.mode == GameMode.PASS_AND_PLAY.name ||
            (prep.mode == GameMode.NEARBY_LOCAL.name && nearbyState.value.role == NearbyRole.HOST)
        if (!isHostOrPnp) return
        val botAction = GamePreparationEngine.nextBotAction(prep) ?: return
        prepBotJob?.cancel()
        prepBotJob = viewModelScope.launch {
            delay(360L)
            val latest = _uiState.value.activePreparation ?: return@launch
            if (latest.prepId != prep.prepId || latest.revision != prep.revision) return@launch
            GamePreparationEngine.applyAction(latest, botAction)
                .onSuccess { updated ->
                    playSfx(BoardSfx.BUTTON_CLICK)
                    applyAuthoritativePreparation(updated)
                }
        }
    }

    fun rollPreparationDie(seatId: String) {
        val prep = _uiState.value.activePreparation ?: return
        val action = GamePreparationAction(
            seatId = seatId,
            type = PreparationActionTypes.ROLL_DIE,
            expectedRound = prep.roundNumber,
        )
        if (prep.mode == GameMode.NEARBY_LOCAL.name && nearbyState.value.role != NearbyRole.HOST) {
            if (seatId != _uiState.value.localPlayerId) return
            nearbyManager.sendPreparationActionToHost(GameCatalog.RISK_ID, GamePreparationCodec.encodeAction(action))
            playSfx(BoardSfx.DICE_ROLL)
            return
        }
        GamePreparationEngine.applyAction(prep, action)
            .onSuccess { updated ->
                playSfx(BoardSfx.DICE_ROLL)
                applyAuthoritativePreparation(updated)
            }
            .onFailure { err -> postBanner(err.message ?: "Unable to roll preparation die.") }
    }

    fun rollAllPendingPreparationDice() {
        val prep = _uiState.value.activePreparation ?: return
        if (prep.mode != GameMode.PASS_AND_PLAY.name) return
        GamePreparationEngine.rollAllPendingInRound(prep)
            .onSuccess { updated ->
                playSfx(BoardSfx.DICE_ROLL)
                applyAuthoritativePreparation(updated)
            }
            .onFailure { err -> postBanner(err.message ?: "Unable to roll remaining dice.") }
    }

    fun pickPreparationColor(seatId: String, colorIndex: Int) {
        val prep = _uiState.value.activePreparation ?: return
        val action = GamePreparationAction(
            seatId = seatId,
            type = PreparationActionTypes.PICK_COLOR,
            colorIndex = colorIndex,
        )
        if (prep.mode == GameMode.NEARBY_LOCAL.name && nearbyState.value.role != NearbyRole.HOST) {
            if (seatId != _uiState.value.localPlayerId) return
            nearbyManager.sendPreparationActionToHost(GameCatalog.RISK_ID, GamePreparationCodec.encodeAction(action))
            playSfx(BoardSfx.BUTTON_CLICK)
            return
        }
        GamePreparationEngine.applyAction(prep, action)
            .onSuccess { updated ->
                playSfx(BoardSfx.BUTTON_CLICK)
                applyAuthoritativePreparation(updated)
            }
            .onFailure { err -> postBanner(err.message ?: "Unable to pick color.") }
    }

    fun cancelPreparation() {
        prepBotJob?.cancel()
        val prev = _uiState.value.activePreparation
        _uiState.update { it.copy(activePreparation = null) }
        if (prev?.mode == GameMode.NEARBY_LOCAL.name && nearbyState.value.role == NearbyRole.HOST) {
            nearbyManager.broadcastPreparationState(
                gameId = GameCatalog.RISK_ID,
                prepStateJson = null,
                voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
            )
        }
    }

    fun launchPreparedMatch() {
        val cur = _uiState.value
        val prep = cur.activePreparation ?: return
        if (prep.phaseEnum() != PreparationPhase.ORDER_REVEAL) return
        val finalSeats = GamePreparationEngine.buildFinalOrderedSeats(prep)
        prepBotJob?.cancel()
        val liveState = cur.gameState
        val canPatchLiveBoard = liveState != null && preparedOrderMatchesLiveState(liveState, finalSeats)
        when (prep.mode) {
            GameMode.PASS_AND_PLAY.name -> {
                if (liveState == null || !canPatchLiveBoard) {
                    startPassAndPlayMatch(overrideSeats = finalSeats)
                } else {
                    finishPreparedPassAndPlay(liveState, finalSeats)
                }
            }
            GameMode.NEARBY_LOCAL.name -> {
                if (nearbyState.value.role != NearbyRole.HOST) return
                if (liveState == null || !canPatchLiveBoard) {
                    startNearbyMatchAsHost(overrideSeats = finalSeats)
                } else {
                    finishPreparedNearbyMatch(liveState, finalSeats)
                }
            }
        }
    }

    private fun preparedOrderMatchesLiveState(
        liveState: RiskGameState,
        finalSeats: List<LobbySeat>,
    ): Boolean {
        if (liveState.players.size != finalSeats.size) return false
        val liveIds = liveState.players.map { it.id }.toSet()
        return finalSeats.all { it.id in liveIds }
    }

    private fun finishPreparedPassAndPlay(
        liveState: RiskGameState,
        finalSeats: List<LobbySeat>,
    ) {
        val finalized = RiskEngine.applyPreparedTurnOrder(liveState, finalSeats)
        val humanCount = finalized.players.count { !it.isBot }
        val firstPlayer = finalized.activePlayer()
        val showCurtain = humanCount > 1 && firstPlayer != null && !firstPlayer.isBot
        val viewingId = finalized.players.firstOrNull { !it.isBot }?.id ?: firstPlayer?.id
        val colorBySeatId = finalSeats.associate { it.id to it.colorIndex.coerceIn(0, 5) }
        playSfx(BoardSfx.MILESTONE_FANFARE)
        _uiState.update {
            it.copy(
                activePreparation = null,
                passAndPlaySeats = it.passAndPlaySeats.map { seat ->
                    colorBySeatId[seat.id]?.let { chosen -> seat.copy(colorIndex = chosen) } ?: seat
                },
                gameState = finalized,
                viewingPlayerId = viewingId,
                privacyCurtainForPlayerId = if (showCurtain) firstPlayer.id else null,
                selectedOriginId = null,
                selectedTargetId = null,
                selectedCardIds = emptySet(),
                bannerMessage = null,
            )
        }
        syncLocalPersistence(finalized, viewingId)
        maybeScheduleBotTurn()
    }

    private fun finishPreparedNearbyMatch(
        liveState: RiskGameState,
        finalSeats: List<LobbySeat>,
    ) {
        val finalized = RiskEngine.applyPreparedTurnOrder(liveState, finalSeats)
        playSfx(BoardSfx.MILESTONE_FANFARE)
        _uiState.update {
            it.copy(
                activePreparation = null,
                gameState = finalized,
                viewingPlayerId = it.localPlayerId,
                privacyCurtainForPlayerId = null,
                selectedOriginId = null,
                selectedTargetId = null,
                selectedCardIds = emptySet(),
            )
        }
        // Clear the draft on guests first, then publish the finalized board so nobody is left
        // staring at the preparation panel once the war begins.
        nearbyManager.broadcastPreparationState(
            gameId = GameCatalog.RISK_ID,
            prepStateJson = null,
            voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
        )
        broadcastRedactedNearbyState(
            finalized,
            voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
        )
        ensureDisconnectWatchdogRunning()
        maybeScheduleBotTurn()
    }

    fun setGlobalBotDifficulty(difficulty: RiskBotDifficulty) {
        updateMatchOptions(_uiState.value.currentMatchOptions().copy(botDifficulty = difficulty))
    }

    fun cyclePassAndPlaySeatBotDifficulty(seatId: String) {
        _uiState.update { cur ->
            cur.copy(
                passAndPlaySeats = cur.passAndPlaySeats.map { seat ->
                    if (seat.id != seatId) seat else {
                        val nextDifficulty = when (seat.botDifficulty) {
                            null -> RiskBotDifficulty.EASY.name
                            RiskBotDifficulty.EASY.name -> RiskBotDifficulty.MEDIUM.name
                            RiskBotDifficulty.MEDIUM.name -> RiskBotDifficulty.HARD.name
                            else -> null
                        }
                        seat.copy(botDifficulty = nextDifficulty)
                    }
                }
            )
        }
    }

    fun updatePassAndPlaySeatName(seatId: String, name: String) {
        _uiState.update { cur ->
            cur.copy(
                passAndPlaySeats = cur.passAndPlaySeats.map {
                    if (it.id == seatId) it.copy(name = name.take(24)) else it
                }
            )
        }
    }

    fun cyclePassAndPlaySeatColor(seatId: String) {
        _uiState.update { cur ->
            val target = cur.passAndPlaySeats.firstOrNull { it.id == seatId } ?: return@update cur
            val usedByOthers = cur.passAndPlaySeats
                .filter { it.id != seatId }
                .map { it.colorIndex }
                .toSet()
            val freeColor = (1 until 6)
                .map { (target.colorIndex + it) % 6 }
                .firstOrNull { it !in usedByOthers }
            if (freeColor != null) {
                cur.copy(
                    passAndPlaySeats = cur.passAndPlaySeats.map { seat ->
                        if (seat.id == seatId) seat.copy(colorIndex = freeColor) else seat
                    },
                )
            } else {
                // A full six-commander table uses every palette color, so swap with the next
                // commander instead of silently refusing to change the tapped seat's color.
                val nextColor = (target.colorIndex + 1) % 6
                val swapSeatId = cur.passAndPlaySeats
                    .firstOrNull { it.id != seatId && it.colorIndex == nextColor }
                    ?.id
                cur.copy(
                    passAndPlaySeats = cur.passAndPlaySeats.map { seat ->
                        when (seat.id) {
                            seatId -> seat.copy(colorIndex = nextColor)
                            swapSeatId -> seat.copy(colorIndex = target.colorIndex)
                            else -> seat
                        }
                    },
                )
            }
        }
    }

    fun updatePassAndPlaySeatAvatar(seatId: String, avatarId: Int) {
        _uiState.update { cur ->
            cur.copy(
                passAndPlaySeats = cur.passAndPlaySeats.map {
                    if (it.id == seatId) it.copy(avatarId = avatarId) else it
                }
            )
        }
    }

    fun togglePassAndPlaySeatBot(seatId: String) {
        _uiState.update { cur ->
            val target = cur.passAndPlaySeats.firstOrNull { it.id == seatId } ?: return@update cur
            // Keep at least 1 human player in Pass-and-Play
            val humanCount = cur.passAndPlaySeats.count { !it.isBot }
            if (!target.isBot && humanCount <= 1) {
                return@update cur.copy(bannerMessage = "Keep at least one human commander seated.")
            }
            cur.copy(
                passAndPlaySeats = cur.passAndPlaySeats.map {
                    if (it.id == seatId) it.copy(isBot = !it.isBot) else it
                }
            )
        }
    }

    fun addPassAndPlaySeat() {
        _uiState.update { cur ->
            if (cur.passAndPlaySeats.size >= 6) return@update cur
            val usedColors = cur.passAndPlaySeats.map { it.colorIndex }.toSet()
            val color = (0..5).firstOrNull { it !in usedColors } ?: (cur.passAndPlaySeats.size % 6)
            val botDefaults = listOf("Field Marshal", "Admiral Kael", "Captain Darius", "General Nova", "Colonel Raine")
            val nextIdx = cur.passAndPlaySeats.size
            val seat = LobbySeat(
                id = "rp_${UUID.randomUUID().toString().take(6)}",
                name = botDefaults[nextIdx % botDefaults.size],
                colorIndex = color,
                ready = true,
                host = false,
                avatarId = (nextIdx * 4 + 3) % 30,
                isBot = true,
            )
            cur.copy(passAndPlaySeats = cur.passAndPlaySeats + seat)
        }
    }

    fun removePassAndPlaySeat(seatId: String) {
        _uiState.update { cur ->
            if (cur.passAndPlaySeats.size <= 2) return@update cur
            val remaining = cur.passAndPlaySeats.filterNot { it.id == seatId }
            if (remaining.none { !it.isBot }) {
                return@update cur.copy(bannerMessage = "At least one human commander is required.")
            }
            cur.copy(passAndPlaySeats = remaining)
        }
    }

    fun startPassAndPlayMatch(overrideSeats: List<LobbySeat>? = null) {
        val cur = _uiState.value
        val seats = (overrideSeats ?: cur.passAndPlaySeats).take(6)
        if (seats.size < 2) return
        val options = cur.currentMatchOptions()
        if (overrideSeats == null && cur.preparationStageEnabled) {
            // Open the real board first: the preparation panel docks over the live map.
            val provisionalMatch = RiskEngine.createNewMatch(
                seats = seats,
                mode = GameMode.PASS_AND_PLAY,
                victoryMode = options.victoryMode,
                setupStyle = options.setupStyle,
                defaultBotDifficulty = options.botDifficulty,
                revisedStaticSetup = options.revisedStaticSetup,
                troopLimitPerPlayer = options.troopLimitPerPlayer,
            )
            beginLocalPreparation(seats, GameMode.PASS_AND_PLAY, provisionalMatch = provisionalMatch)
            return
        }
        val baseMatch = RiskEngine.createNewMatch(
            seats = seats,
            mode = GameMode.PASS_AND_PLAY,
            victoryMode = options.victoryMode,
            setupStyle = options.setupStyle,
            defaultBotDifficulty = options.botDifficulty,
            revisedStaticSetup = options.revisedStaticSetup,
            troopLimitPerPlayer = options.troopLimitPerPlayer,
        )
        // Prepared overrides already carry the drafted turn order + colors; project them onto the
        // freshly dealt match (critical for static Revised setup, where createNewMatch otherwise
        // restores chart order instead of the drafted first-player-to-last order).
        val match = if (overrideSeats != null) {
            RiskEngine.applyPreparedTurnOrder(baseMatch, overrideSeats)
        } else {
            baseMatch
        }
        val humanCount = match.players.count { !it.isBot }
        val firstPlayer = match.activePlayer()
        val showCurtain = humanCount > 1 && firstPlayer != null && !firstPlayer.isBot
        val initialViewId = match.players.firstOrNull { !it.isBot }?.id ?: firstPlayer?.id ?: seats.first().id
        val overrideColors = overrideSeats?.associate { it.id to it.colorIndex.coerceIn(0, 5) }.orEmpty()
        playSfx(BoardSfx.MILESTONE_FANFARE)
        _uiState.update {
            it.copy(
                activePreparation = null,
                passAndPlaySeats = if (overrideColors.isEmpty()) {
                    it.passAndPlaySeats
                } else {
                    it.passAndPlaySeats.map { seat ->
                        overrideColors[seat.id]?.let { color -> seat.copy(colorIndex = color) } ?: seat
                    }
                },
                gameState = match,
                viewingPlayerId = initialViewId,
                privacyCurtainForPlayerId = if (showCurtain) firstPlayer.id else null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                selectedOriginId = null,
                selectedTargetId = null,
                selectedCardIds = emptySet(),
                lastConqueredTerritoryId = null,
                activeBattleAnimation = null,
                activeTerritoryCharge = null,
                activeEnemyTurnCharges = emptyMap(),
                bannerMessage = null,
            )
        }
        syncLocalPersistence(match, initialViewId)
        maybeScheduleBotTurn()
    }

    // ==================== NEARBY LOCAL MULTIPLAYER ====================

    fun startNearbyHost() {
        viewModelScope.launch {
            val persistentId = prefs.getOrCreateDevicePlayerId()
            val onlineUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            _uiState.update { it.copy(localPlayerId = persistentId) }
            val cur = _uiState.value
            val hostSeat = LobbySeat(
                id = persistentId,
                name = cur.localDisplayName,
                colorIndex = 0,
                ready = true,
                host = true,
                avatarId = cur.localAvatarId,
                onlineUid = onlineUid,
            )
            nearbyEndpointToPlayerId.clear()
            nearbyRawSeats.clear()
            nearbyRawSeats.add(hostSeat)
            _uiState.update {
                it.copy(
                    localPlayerId = persistentId,
                    nearbyRoster = listOf(hostSeat),
                    nearbyVoiceChatEnabled = true,
                    bannerMessage = null,
                )
            }
            nearbyManager.startHosting(
                hostDisplayName = cur.localDisplayName,
                playerId = persistentId,
                avatarId = cur.localAvatarId,
                gameId = GameCatalog.RISK_ID,
                onlineUid = onlineUid,
            )
        }
    }

    fun startNearbyScan() {
        viewModelScope.launch {
            val persistentId = prefs.getOrCreateDevicePlayerId()
            val onlineUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            val cur = _uiState.value
            nearbyRawSeats.clear()
            _uiState.update {
                it.copy(
                    localPlayerId = persistentId,
                    nearbyRoster = emptyList(),
                    nearbyVoiceChatEnabled = true,
                    bannerMessage = null,
                )
            }
            nearbyManager.startScanning(
                guestDisplayName = cur.localDisplayName,
                playerId = persistentId,
                avatarId = cur.localAvatarId,
                gameId = GameCatalog.RISK_ID,
                onlineUid = onlineUid,
            )
        }
    }

    fun reconnectToNearbyMatch() {
        val state = _uiState.value.gameState ?: return
        if (state.modeEnum() != GameMode.NEARBY_LOCAL || nearbyState.value.role == NearbyRole.HOST) return
        viewModelScope.launch {
            val persistentId = _uiState.value.localPlayerId.ifBlank { prefs.getOrCreateDevicePlayerId() }
            val onlineUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            val cur = _uiState.value
            nearbyManager.startQuickReconnect(
                guestDisplayName = cur.localDisplayName,
                playerId = persistentId,
                avatarId = cur.localAvatarId,
                gameId = GameCatalog.RISK_ID,
                onlineUid = onlineUid,
            )
        }
    }

    fun setNearbyVoiceChatEnabled(enabled: Boolean) {
        // Host-only policy configurable strictly in the Nearby lobby before the match begins
        if (nearbyState.value.role != NearbyRole.HOST || _uiState.value.gameState != null) return
        _uiState.update { it.copy(nearbyVoiceChatEnabled = enabled) }
        val snapshot = nearbyRawSeats.toList().ifEmpty { _uiState.value.nearbyRoster }
        nearbyManager.broadcastRoster(
            roster = snapshot,
            voiceChatEnabled = enabled,
            prepEnabled = _uiState.value.preparationStageEnabled,
            riskOptionsJson = RiskStateCodec.optionsToJson(_uiState.value.currentMatchOptions()),
        )
    }

    fun connectToNearbyTable(endpointId: String, tableName: String) {
        nearbyManager.connectToTable(endpointId, tableName)
    }

    fun startNearbyMatchAsHost(overrideSeats: List<LobbySeat>? = null) {
        val cur = _uiState.value
        if (nearbyState.value.role != NearbyRole.HOST) return
        val deduplicatedSeats = PlayerNameUtils.deduplicateNames(
            items = (overrideSeats ?: cur.nearbyRoster.ifEmpty { nearbyRawSeats.toList() }),
            nameSelector = { it.name },
            fallbackPrefix = "Commander",
            updater = { seat, finalName -> seat.copy(name = finalName) },
        )
        val seats = deduplicatedSeats
        if (seats.size !in 2..6) {
            postBanner("Need 2 to 6 commanders connected to launch Risk.")
            return
        }
        val options = cur.currentMatchOptions()
        if (overrideSeats == null && cur.preparationStageEnabled) {
            // Show everyone the live board before the dice roll and color draft begin.
            val provisionalMatch = RiskEngine.createNewMatch(
                seats = seats,
                mode = GameMode.NEARBY_LOCAL,
                victoryMode = options.victoryMode,
                setupStyle = options.setupStyle,
                defaultBotDifficulty = options.botDifficulty,
                revisedStaticSetup = options.revisedStaticSetup,
                troopLimitPerPlayer = options.troopLimitPerPlayer,
            )
            beginLocalPreparation(seats, GameMode.NEARBY_LOCAL, provisionalMatch = provisionalMatch)
            return
        }
        val baseState = RiskEngine.createNewMatch(
            seats = seats,
            mode = GameMode.NEARBY_LOCAL,
            victoryMode = options.victoryMode,
            setupStyle = options.setupStyle,
            defaultBotDifficulty = options.botDifficulty,
            revisedStaticSetup = options.revisedStaticSetup,
            troopLimitPerPlayer = options.troopLimitPerPlayer,
        )
        val state = if (overrideSeats != null) {
            RiskEngine.applyPreparedTurnOrder(baseState, overrideSeats)
        } else {
            baseState
        }
        playSfx(BoardSfx.MILESTONE_FANFARE)
        _uiState.update {
            it.copy(
                activePreparation = null,
                gameState = state,
                viewingPlayerId = cur.localPlayerId,
                privacyCurtainForPlayerId = null,
                selectedOriginId = null,
                selectedTargetId = null,
                selectedCardIds = emptySet(),
            )
        }
        nearbyManager.lockMatchSeats(
            allowedHumanPlayerIds = state.players.filterNot { it.isBot }.map { it.id }.toSet(),
            botPlayerIds = state.players.filter { it.isBot }.map { it.id }.toSet(),
        )
        nearbyManager.updateHostMatchStatus(inMatch = true)
        nearbyManager.broadcastPreparationState(
            gameId = GameCatalog.RISK_ID,
            prepStateJson = null,
            voiceChatEnabled = cur.nearbyVoiceChatEnabled,
        )
        broadcastRedactedNearbyState(state, voiceChatEnabled = cur.nearbyVoiceChatEnabled)
        ensureDisconnectWatchdogRunning()
        maybeScheduleBotTurn()
    }

    private fun broadcastRedactedNearbyState(state: RiskGameState, voiceChatEnabled: Boolean? = null) {
        val endpoints = nearbyState.value.connectedEndpoints.keys.toList()
        if (endpoints.isEmpty()) return
        endpoints.forEach { epId ->
            val viewerId = nearbyEndpointToPlayerId[epId]
            nearbyManager.sendRiskStateToEndpoint(
                endpointId = epId,
                riskStateJson = RiskStateCodec.stateToRedactedJson(state, viewerPlayerId = viewerId),
                voiceChatEnabled = voiceChatEnabled,
            )
        }
    }

    fun stopNearbySession() {
        prepBotJob?.cancel()
        nearbyManager.stopAll()
        nearbyEndpointToPlayerId.clear()
        nearbyRawSeats.clear()
        _uiState.update {
            it.copy(
                nearbyRoster = emptyList(),
                nearbyVoiceChatEnabled = true,
                activePreparation = null,
            )
        }
    }

    private fun observeNearbyPackets() {
        viewModelScope.launch {
            nearbyManager.incomingPackets.collect { (endpointId, packet) ->
                if (packet.gameId != GameCatalog.RISK_ID) return@collect
                when (packet.type) {
                    "HELLO" -> {
                        if (nearbyState.value.role != NearbyRole.HOST) return@collect
                        val incomingPid = packet.senderPlayerId?.takeIf { it.isNotBlank() } ?: endpointId
                        val name = packet.senderName?.ifBlank { "Commander" } ?: "Commander"
                        val avatar = packet.senderAvatarId ?: 0
                        val voiceEnabled = _uiState.value.nearbyVoiceChatEnabled

                        val activeGame = _uiState.value.gameState
                        if (activeGame != null && activeGame.phaseEnum() != RiskPhase.GAME_OVER) {
                            val hostSeatId = _uiState.value.localPlayerId
                            val candidates = activeGame.players.map { p ->
                                NearbySeatReconciler.LiveSeatCandidate(
                                    playerId = p.id,
                                    name = p.name,
                                    avatarId = p.avatarId,
                                    isHost = p.id == hostSeatId,
                                    isBot = p.isBot,
                                    isOriginalHumanSeat = p.originalHumanSeat,
                                    isDisconnected = p.disconnectedAtEpochMs != null,
                                    isEliminated = p.isEliminated,
                                )
                            }
                            when (
                                val match = NearbySeatReconciler.resolveLiveMatchReconnect(
                                    seats = candidates,
                                    incomingPlayerId = incomingPid,
                                    incomingName = name,
                                    incomingAvatarId = avatar,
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
                                            gameId = GameCatalog.RISK_ID,
                                            message = "Seat identity verification failed.",
                                        )
                                        nearbyManager.disconnectEndpoint(endpointId)
                                        return@collect
                                    }
                                    nearbyEndpointToPlayerId.entries.removeAll { it.value == canonicalId && it.key != endpointId }
                                    nearbyEndpointToPlayerId[endpointId] = canonicalId

                                    if (match.reassignedId) {
                                        nearbyManager.sendSeatAssigned(endpointId, GameCatalog.RISK_ID, canonicalId)
                                    }

                                    var updatedGame = RiskEngine.markPlayerReconnected(activeGame, canonicalId)
                                    val seat = updatedGame.playerById(canonicalId)
                                    if (seat != null && seat.isBot && (seat.originalHumanSeat || seat.replacedByBotReason != null)) {
                                        updatedGame = RiskEngine.reclaimSeatFromBot(updatedGame, canonicalId)
                                    }

                                    val stateJson = RiskStateCodec.stateToRedactedJson(updatedGame, viewerPlayerId = canonicalId)
                                    if (updatedGame.revision != activeGame.revision) {
                                        publishAuthoritativeState(
                                            nextState = updatedGame,
                                            broadcastNearby = true,
                                            onlineRoomCode = null,
                                        )
                                    }
                                    nearbyManager.sendRiskStateToEndpoint(
                                        endpointId = endpointId,
                                        riskStateJson = stateJson,
                                        voiceChatEnabled = voiceEnabled,
                                    )
                                }
                                NearbySeatReconciler.LiveReconnectMatch.RejectedAlreadyInProgress -> {
                                    nearbyManager.sendJoinRejected(
                                        endpointId = endpointId,
                                        gameId = GameCatalog.RISK_ID,
                                        message = "This Risk match is already in progress.",
                                    )
                                    nearbyManager.disconnectEndpoint(endpointId)
                                }
                            }
                        } else {
                            // Pre-match lobby: deduplicated upsert by persistent playerId
                            nearbyEndpointToPlayerId.entries.removeAll { it.value == incomingPid && it.key != endpointId }
                            nearbyEndpointToPlayerId[endpointId] = incomingPid
                            nearbyManager.replacePlayerEndpoint(incomingPid, endpointId)

                            val updatedSeats = NearbySeatReconciler.upsertLobbySeat(
                                currentSeats = nearbyRawSeats,
                                incomingPlayerId = incomingPid,
                                incomingName = name,
                                incomingAvatarId = avatar,
                                maxPlayers = 6,
                                incomingOnlineUid = packet.senderOnlineUid,
                            )
                            nearbyRawSeats.clear()
                            nearbyRawSeats.addAll(updatedSeats)
                            _uiState.update { it.copy(nearbyRoster = updatedSeats) }
                            nearbyManager.broadcastRoster(
                                roster = updatedSeats,
                                voiceChatEnabled = voiceEnabled,
                                prepEnabled = _uiState.value.preparationStageEnabled,
                                riskOptionsJson = RiskStateCodec.optionsToJson(_uiState.value.currentMatchOptions()),
                            )
                            _uiState.value.activePreparation?.let { currentPrep ->
                                val valid = currentPrep.seats.any { it.seatId == incomingPid }
                                if (!valid) {
                                    _uiState.update { it.copy(activePreparation = null) }
                                    nearbyManager.broadcastPreparationState(GameCatalog.RISK_ID, null, voiceEnabled)
                                } else {
                                    nearbyManager.sendPreparationStateToEndpoint(
                                        endpointId = endpointId,
                                        gameId = GameCatalog.RISK_ID,
                                        prepStateJson = GamePreparationCodec.encodeState(currentPrep),
                                        voiceChatEnabled = voiceEnabled,
                                    )
                                }
                            }
                        }
                    }
                    "SEAT_ASSIGNED" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        val assigned = packet.assignedPlayerId?.takeIf { it.isNotBlank() } ?: return@collect
                        _uiState.update { current ->
                            current.copy(
                                localPlayerId = assigned,
                                viewingPlayerId = assigned,
                            )
                        }
                    }
                    "JOIN_REJECTED" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        val notice = packet.noticeMessage ?: "Match is already in progress."
                        postBanner(notice)
                        stopNearbySession()
                    }
                    "ROSTER_SYNC" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        val syncedOptions = packet.riskOptionsJson
                            ?.takeIf { it.isNotBlank() }
                            ?.let { RiskStateCodec.optionsFromJson(it) }
                        _uiState.update { current ->
                            current.copy(
                                nearbyRoster = packet.roster ?: current.nearbyRoster,
                                nearbyVoiceChatEnabled = packet.voiceChatEnabled ?: current.nearbyVoiceChatEnabled,
                                preparationStageEnabled = syncedOptions?.preparationStageEnabled
                                    ?: packet.prepEnabled
                                    ?: current.preparationStageEnabled,
                                selectedVictoryMode = syncedOptions?.victoryMode ?: current.selectedVictoryMode,
                                selectedSetupStyle = syncedOptions?.setupStyle ?: current.selectedSetupStyle,
                                revisedStaticSetup = syncedOptions?.revisedStaticSetup ?: current.revisedStaticSetup,
                                troopLimitMode = syncedOptions?.troopLimitMode ?: current.troopLimitMode,
                                selectedBotDifficulty = syncedOptions?.botDifficulty ?: current.selectedBotDifficulty,
                            )
                        }
                    }
                    "PREP_SYNC" -> {
                        if (nearbyState.value.role == NearbyRole.GUEST && endpointId == nearbyState.value.hostEndpointId) {
                            val decodedPrep = packet.prepStateJson
                                ?.takeIf { it.isNotBlank() }
                                ?.let { GamePreparationCodec.decodeState(it) }
                            _uiState.update { current ->
                                current.copy(
                                    activePreparation = decodedPrep,
                                    nearbyVoiceChatEnabled = packet.voiceChatEnabled ?: current.nearbyVoiceChatEnabled,
                                )
                            }
                        }
                    }
                    "PREP_ACTION" -> {
                        if (nearbyState.value.role == NearbyRole.HOST) {
                            val raw = packet.prepActionJson ?: return@collect
                            val action = GamePreparationCodec.decodeAction(raw) ?: return@collect
                            val boundPlayerId = nearbyEndpointToPlayerId[endpointId]
                                ?: nearbyManager.authenticatedPlayerIdForEndpoint(endpointId)
                                ?: return@collect
                            if (boundPlayerId != action.seatId) {
                                return@collect
                            }
                            val currentPrep = _uiState.value.activePreparation ?: return@collect
                            GamePreparationEngine.applyAction(currentPrep, action)
                                .onSuccess { updated ->
                                    playSfx(BoardSfx.BUTTON_CLICK)
                                    applyAuthoritativePreparation(updated)
                                }
                        }
                    }
                    "STATE_SYNC" -> {
                        if (nearbyState.value.role == NearbyRole.HOST) return@collect
                        val hostEp = nearbyState.value.hostEndpointId
                        if (hostEp != null && endpointId != hostEp) return@collect
                        val json = packet.riskStateJson ?: return@collect
                        val remoteState = RiskStateCodec.stateFromJson(json) ?: return@collect
                        val cur = _uiState.value
                        val prev = cur.gameState
                        if (prev != null && remoteState.revision <= prev.revision && remoteState.sessionId == prev.sessionId) {
                            return@collect
                        }
                        val preparationFinished = remoteState.battleLog.any { it.id.startsWith("log_prep_") }
                        _uiState.update {
                            it.copy(
                                // Live color/draft syncs must not wipe the draft panel; only a board
                                // carrying the preparation-complete marker closes it.
                                activePreparation = if (preparationFinished) null else it.activePreparation,
                                nearbyVoiceChatEnabled = packet.voiceChatEnabled ?: it.nearbyVoiceChatEnabled,
                            )
                        }
                        applySyncedState(remoteState, viewingId = cur.localPlayerId)
                    }
                    "PLAYER_ACTION" -> {
                        if (nearbyState.value.role != NearbyRole.HOST) return@collect
                        val boundSenderId = nearbyEndpointToPlayerId[endpointId] ?: return@collect
                        val actionJson = packet.riskActionJson ?: return@collect
                        val decodedAction = RiskStateCodec.actionFromJson(actionJson) ?: return@collect
                        val action = RiskStateCodec.sanitizeNetworkAction(decodedAction, boundSenderId = boundSenderId)
                        val currentState = _uiState.value.gameState ?: return@collect
                        if (action.actionType == RiskActionTypes.RECLAIM_SEAT) {
                            val reclaimed = RiskEngine.reclaimSeatFromBot(currentState, boundSenderId)
                            if (reclaimed.revision != currentState.revision) {
                                publishAuthoritativeState(
                                    nextState = reclaimed,
                                    broadcastNearby = true,
                                    onlineRoomCode = null,
                                )
                            }
                            return@collect
                        }
                        val outcome = RiskEngine.applyAction(currentState, action)
                        if (outcome.accepted) {
                            commitAuthoritativeOutcome(outcome, broadcastNearby = true, onlineRoomCode = null)
                        }
                    }
                }
            }
        }
    }

    private fun observeNearbyDisconnects() {
        viewModelScope.launch {
            nearbyManager.disconnectedEndpoints.collect { endpointId ->
                val disconnectedPlayerId = nearbyEndpointToPlayerId.remove(endpointId) ?: return@collect
                if (nearbyState.value.role != NearbyRole.HOST) return@collect
                // Ignore stale endpoint disconnect if this player already reconnected on a newer endpoint
                if (nearbyEndpointToPlayerId.values.any { it == disconnectedPlayerId }) return@collect

                val currentState = _uiState.value.gameState
                if (currentState != null && currentState.phaseEnum() != RiskPhase.GAME_OVER) {
                    val patched = RiskEngine.markPlayerDisconnected(
                        state = currentState,
                        playerId = disconnectedPlayerId,
                        nowEpochMs = System.currentTimeMillis(),
                    )
                    if (patched.revision != currentState.revision) {
                        publishAuthoritativeState(
                            nextState = patched,
                            broadcastNearby = true,
                            onlineRoomCode = null,
                        )
                        ensureDisconnectWatchdogRunning()
                    }
                } else {
                    // Still in lobby: remove disconnected guest cleanly so no ghost seat remains
                    nearbyRawSeats.removeAll { it.id == disconnectedPlayerId && !it.host }
                    val snapshot = nearbyRawSeats.toList()
                    val hadPrep = _uiState.value.activePreparation != null
                    _uiState.update { it.copy(nearbyRoster = snapshot, activePreparation = null) }
                    nearbyManager.broadcastRoster(
                        roster = snapshot,
                        voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
                        prepEnabled = _uiState.value.preparationStageEnabled,
                        riskOptionsJson = RiskStateCodec.optionsToJson(_uiState.value.currentMatchOptions()),
                    )
                    if (hadPrep) {
                        nearbyManager.broadcastPreparationState(
                            gameId = GameCatalog.RISK_ID,
                            prepStateJson = null,
                            voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
                        )
                    }
                }
            }
        }
    }

    // ==================== ONLINE FIRESTORE SYNC ====================

    /**
     * Called by MainActivity whenever [GameSessionViewModel]'s `activeOnlineRoom` updates.
     * Binds Risk state & host action processing automatically whenever the room is a `risk_world` match.
     */
    fun syncOnlineRoom(room: OnlineRoomSummary?) {
        val uid = currentOnlineUser()?.uid
        if (room == null || room.gameId != GameCatalog.RISK_ID) {
            if (_uiState.value.activeOnlineRoomCode != null) {
                onlineActionsJob?.cancel()
                onlineActionsJob = null
                disconnectWatchdogJob?.cancel()
                disconnectWatchdogJob = null
                onlineHeartbeatJob?.cancel()
                onlineHeartbeatJob = null
                onlineMemberLastSeenMs.clear()
                processedOnlineActionIds.clear()
                _uiState.update {
                    it.copy(
                        activeOnlineRoomCode = null,
                        activeOnlineHostUid = null,
                        gameState = if (it.gameState?.modeEnum() == GameMode.ONLINE) null else it.gameState,
                    )
                }
            }
            latestOnlineRoom = null
            return
        }

        latestOnlineRoom = room

        if (room.status == "LOBBY") {
            _uiState.update {
                it.copy(
                    activeOnlineRoomCode = room.roomCode,
                    activeOnlineHostUid = room.hostUid,
                    gameState = if (it.gameState?.modeEnum() == GameMode.ONLINE) null else it.gameState,
                )
            }
            return
        }

        val decoded = RiskStateCodec.decodeStateFromFirestoreMap(
            sessionId = room.roomCode,
            turnNumber = room.year.coerceAtLeast(1),
            phase = room.phase,
            revision = room.revision,
            map = room.rawBoardState,
        )
        if (decoded != null) {
            _uiState.update {
                it.copy(
                    activeOnlineRoomCode = room.roomCode,
                    activeOnlineHostUid = room.hostUid,
                )
            }
            applySyncedState(decoded, viewingId = uid ?: _uiState.value.localPlayerId)
        }

        if (uid != null && room.status == "IN_PROGRESS") {
            if (room.hostUid == uid) {
                val nowMs = System.currentTimeMillis()
                decoded?.players
                    ?.filter { !it.isBot && !it.isEliminated && it.id != uid && it.disconnectedAtEpochMs == null }
                    ?.forEach { p -> onlineMemberLastSeenMs.putIfAbsent(p.id, nowMs) }
                if (onlineActionsJob?.isActive != true) {
                    startHostOnlineActionProcessor(room.roomCode)
                }
                ensureDisconnectWatchdogRunning()
            } else {
                startOnlineClientHeartbeat(room)
            }
        }
    }

    fun startOnlineRiskMatchAsHost(
        room: OnlineRoomSummary,
        victoryMode: RiskVictoryMode = _uiState.value.selectedVictoryMode,
        overrideSeats: List<LobbySeat>? = null,
    ) {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        if (room.hostUid != uid || room.gameId != GameCatalog.RISK_ID || room.status != "LOBBY") return
        val seats = PlayerNameUtils.deduplicateNames(
            items = overrideSeats ?: room.roster,
            nameSelector = { it.name },
            fallbackPrefix = "Commander",
            updater = { seat, finalName -> seat.copy(name = finalName) },
        )
        if (seats.size !in 2..6) {
            postBanner("Need 2 to 6 commanders in the online lobby to start Risk.")
            return
        }
        if (!isStartingOnlineMatch.compareAndSet(false, true)) return
        val baseOptions = if (room.hasExplicitRiskOptions()) {
            room.riskMatchOptions()
        } else {
            _uiState.value.currentMatchOptions().copy(victoryMode = victoryMode).normalized()
        }
        val baseState = RiskEngine.createNewMatch(
            seats = seats,
            mode = GameMode.ONLINE,
            victoryMode = baseOptions.victoryMode,
            setupStyle = baseOptions.setupStyle,
            defaultBotDifficulty = baseOptions.botDifficulty,
            sessionId = room.roomCode,
            revisedStaticSetup = baseOptions.revisedStaticSetup,
            troopLimitPerPlayer = baseOptions.troopLimitPerPlayer,
        )
        val state = if (overrideSeats != null) {
            RiskEngine.applyPreparedTurnOrder(baseState, overrideSeats)
        } else {
            baseState
        }
        val rawMap = RiskStateCodec.encodeStateToFirestoreMap(state)
        latestOnlineRoom = room
        val nowMs = System.currentTimeMillis()
        onlineMemberLastSeenMs.clear()
        state.players.filter { !it.isBot && it.id != uid }.forEach { onlineMemberLastSeenMs[it.id] = nowMs }
        viewModelScope.launch {
            try {
                val memberUids = room.memberUids.ifEmpty { state.players.filter { !it.isBot }.map { it.id } }
                repo.publishHostRawBoardState(
                    roomCode = room.roomCode,
                    status = "IN_PROGRESS",
                    turnNumber = state.turnNumber,
                    phase = state.phase,
                    revision = state.revision,
                    boardMap = rawMap,
                    updatedRoster = seats,
                    gameId = GameCatalog.RISK_ID,
                    privateSeatPayloads = RiskStateCodec.encodePrivateSeatPayloads(state, memberUids, room.hostUid),
                ).onSuccess {
                    playSfx(BoardSfx.MILESTONE_FANFARE)
                    _uiState.update {
                        it.copy(
                            gameState = state,
                            viewingPlayerId = uid,
                            privacyCurtainForPlayerId = null,
                            activeOnlineRoomCode = room.roomCode,
                            activeOnlineHostUid = room.hostUid,
                            selectedOriginId = null,
                            selectedTargetId = null,
                            selectedCardIds = emptySet(),
                        )
                    }
                    startHostOnlineActionProcessor(room.roomCode)
                    ensureDisconnectWatchdogRunning()
                    maybeScheduleBotTurn()
                }.onFailure { err ->
                    postBanner(err.message ?: "Failed to launch online Risk match.")
                }
            } finally {
                isStartingOnlineMatch.set(false)
            }
        }
    }

    private fun startOnlineClientHeartbeat(room: OnlineRoomSummary) {
        if (onlineHeartbeatJob?.isActive == true && latestOnlineRoom?.roomCode == room.roomCode) return
        val repo = getFirestoreRepo() ?: return
        onlineHeartbeatJob?.cancel()
        onlineHeartbeatJob = viewModelScope.launch {
            while (true) {
                val activeRoom = latestOnlineRoom ?: break
                val st = _uiState.value.gameState
                if (st != null && st.phaseEnum() == RiskPhase.GAME_OVER) break
                repo.submitRawRoomAction(
                    room = activeRoom,
                    actionType = RiskActionTypes.HEARTBEAT,
                    payloadMap = mapOf("ts" to System.currentTimeMillis()),
                )
                delay(ONLINE_HEARTBEAT_INTERVAL_MS)
            }
        }
    }

    private fun ensureDisconnectWatchdogRunning() {
        if (disconnectWatchdogJob?.isActive == true) return
        disconnectWatchdogJob = viewModelScope.launch {
            while (true) {
                delay(WATCHDOG_TICK_MS)
                val cur = _uiState.value
                val state = cur.gameState ?: break
                if (state.phaseEnum() == RiskPhase.GAME_OVER) break

                val mode = state.modeEnum()
                val isAuthoritativeHost = when (mode) {
                    GameMode.NEARBY_LOCAL -> nearbyState.value.role == NearbyRole.HOST
                    GameMode.ONLINE -> cur.activeOnlineHostUid == currentOnlineUser()?.uid
                    GameMode.PASS_AND_PLAY -> false
                }
                if (!isAuthoritativeHost) break

                val nowMs = System.currentTimeMillis()
                var updated = state

                // Online stale-heartbeat detection: mark non-host humans disconnected after 35s silence
                if (mode == GameMode.ONLINE) {
                    val hostUid = cur.activeOnlineHostUid
                    for (player in updated.players) {
                        if (player.id == hostUid || player.isBot || player.isEliminated || player.disconnectedAtEpochMs != null) {
                            continue
                        }
                        val lastSeen = onlineMemberLastSeenMs[player.id]
                        if (lastSeen != null && (nowMs - lastSeen) >= ONLINE_DISCONNECT_STALE_MS) {
                            updated = RiskEngine.markPlayerDisconnected(updated, player.id, nowMs)
                        }
                    }
                }

                // Auto-convert any player whose 1:30 grace countdown has expired into a bot
                updated = RiskEngine.processExpiredDisconnects(updated, nowMs)

                if (updated.revision != state.revision) {
                    publishAuthoritativeState(
                        nextState = updated,
                        broadcastNearby = mode == GameMode.NEARBY_LOCAL,
                        onlineRoomCode = if (mode == GameMode.ONLINE) cur.activeOnlineRoomCode else null,
                    )
                }
            }
        }
    }

    private fun startHostOnlineActionProcessor(roomCode: String) {
        val repo = getFirestoreRepo() ?: return
        onlineActionsJob?.cancel()
        onlineActionsJob = viewModelScope.launch {
            repo.observeRoomActions(roomCode)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    postBanner((fsErr ?: error).message ?: "Error syncing Risk moves.")
                }
                .collect { envelopes ->
                    processPendingOnlineRiskActions(roomCode, envelopes)
                }
        }
    }

    private suspend fun processPendingOnlineRiskActions(
        roomCode: String,
        envelopes: List<OnlineActionEnvelope>,
    ) {
        val repo = getFirestoreRepo() ?: return
        val pending = envelopes.filter { !it.processed && it.actionId !in processedOnlineActionIds }
        if (pending.isEmpty()) return
        var latest = _uiState.value.gameState ?: return
        var latestOutcome: RiskActionOutcome? = null
        var seatStateChanged = false
        val nowMs = System.currentTimeMillis()

        for (env in pending) {
            processedOnlineActionIds.add(env.actionId)
            val senderSeat = latest.playerById(env.senderUid)
            val isHostKicked = senderSeat?.replacedByBotReason == RiskEngine.BOT_REASON_HOST_KICKED
            if (senderSeat == null || isHostKicked) {
                repo.markActionProcessed(roomCode, env.actionId)
                continue
            }
            val actionType = env.action.actionType
            when (actionType) {
                RiskActionTypes.HEARTBEAT -> {
                    onlineMemberLastSeenMs[env.senderUid] = nowMs
                    val patched = if (senderSeat.isBot && (senderSeat.originalHumanSeat || senderSeat.replacedByBotReason != null)) {
                        RiskEngine.reclaimSeatFromBot(latest, env.senderUid)
                    } else {
                        RiskEngine.markPlayerReconnected(latest, env.senderUid)
                    }
                    if (patched.revision != latest.revision) {
                        latest = patched
                        seatStateChanged = true
                    }
                }
                RiskActionTypes.DISCONNECT -> {
                    onlineMemberLastSeenMs.remove(env.senderUid)
                    val patched = RiskEngine.markPlayerDisconnected(latest, env.senderUid, nowMs)
                    if (patched.revision != latest.revision) {
                        latest = patched
                        seatStateChanged = true
                    }
                }
                RiskActionTypes.RECLAIM_SEAT -> {
                    onlineMemberLastSeenMs[env.senderUid] = nowMs
                    val patched = RiskEngine.reclaimSeatFromBot(latest, env.senderUid)
                    if (patched.revision != latest.revision) {
                        latest = patched
                        seatStateChanged = true
                    }
                }
                else -> {
                    if (senderSeat.isBot && !senderSeat.originalHumanSeat) {
                        repo.markActionProcessed(roomCode, env.actionId)
                        continue
                    }
                    onlineMemberLastSeenMs[env.senderUid] = nowMs
                    val reconnected = if (senderSeat.isBot && (senderSeat.originalHumanSeat || senderSeat.replacedByBotReason != null)) {
                        RiskEngine.reclaimSeatFromBot(latest, env.senderUid)
                    } else {
                        RiskEngine.markPlayerReconnected(latest, env.senderUid)
                    }
                    if (reconnected.revision != latest.revision) {
                        latest = reconnected
                        seatStateChanged = true
                    }
                    val action = RiskStateCodec.sanitizeNetworkAction(
                        RiskStateCodec.decodeAction(
                            actionId = env.actionId,
                            senderUid = env.senderUid,
                            actionType = actionType,
                            payload = env.rawPayload,
                        ),
                    )
                    val outcome = RiskEngine.applyAction(latest, action)
                    if (outcome.accepted) {
                        latest = outcome.state
                        latestOutcome = outcome
                    }
                }
            }
            repo.markActionProcessed(roomCode, env.actionId)
        }

        if (latestOutcome != null) {
            commitAuthoritativeOutcome(latestOutcome, broadcastNearby = false, onlineRoomCode = roomCode)
        } else if (seatStateChanged) {
            publishAuthoritativeState(latest, broadcastNearby = false, onlineRoomCode = roomCode)
        }
    }

    // ==================== INTERACTIVE MAP & COMMAND CONTROLS ====================

    fun onTerritoryTapped(territoryId: String) {
        val cur = _uiState.value
        if (cur.activePreparation != null) return
        val state = cur.gameState ?: return
        val active = state.activePlayer() ?: return
        if (!canLocalUserAct(cur, state)) {
            postBanner("Waiting for ${active.name}...")
            return
        }

        val tState = state.territories[territoryId] ?: return
        when (state.phaseEnum()) {
            RiskPhase.SETUP_CLAIM -> {
                if (tState.ownerId == null) {
                    dispatchAction(
                        RiskAction(
                            senderId = active.id,
                            actionType = RiskActionTypes.CLAIM_TERRITORY,
                            territoryId = territoryId,
                        )
                    )
                } else {
                    postBanner("Pick an unclaimed territory.")
                }
            }
            RiskPhase.SETUP_REINFORCE -> {
                if (tState.ownerId == active.id) {
                    dispatchAction(
                        RiskAction(
                            senderId = active.id,
                            actionType = RiskActionTypes.PLACE_TROOPS,
                            territoryId = territoryId,
                            count = 1,
                        )
                    )
                } else {
                    postBanner("Tap one of your own territories.")
                }
            }
            RiskPhase.SETUP_CAPITALS -> {
                if (tState.ownerId != active.id) {
                    postBanner("Tap one of your own territories to establish your Home Capital.")
                    return
                }
                if (state.isAnyCapital(territoryId)) {
                    postBanner("A Capital is already placed there.")
                    return
                }
                val hasNonCityOption = state.territories.values.any {
                    it.ownerId == active.id && !state.isCityTerritory(it.territoryId) && !state.isAnyCapital(it.territoryId)
                }
                if (hasNonCityOption && state.isCityTerritory(territoryId)) {
                    postBanner("Choose a non-city territory for your Home Capital.")
                    return
                }
                dispatchAction(
                    RiskAction(
                        senderId = active.id,
                        actionType = RiskActionTypes.PLACE_CAPITAL,
                        territoryId = territoryId,
                    )
                )
            }
            RiskPhase.PLACE_AIRFIELD -> {
                if (tState.ownerId != active.id) {
                    postBanner("Tap one of your own territories to deploy the Airfield.")
                    return
                }
                dispatchAction(
                    RiskAction(
                        senderId = active.id,
                        actionType = RiskActionTypes.PLACE_AIRFIELD,
                        territoryId = territoryId,
                    )
                )
            }
            RiskPhase.REINFORCE -> {
                if (RiskEngine.mustForceCardTrade(state, active)) {
                    _uiState.update { it.copy(showCardsSheet = true) }
                    postBanner("5+ War Cards held — trade a set first!")
                    return
                }
                if (tState.ownerId == active.id) {
                    if (active.reinforcementsRemaining <= 0) {
                        postBanner("All armies placed — tap Confirm or Undo to adjust.")
                        return
                    }
                    val count = when {
                        cur.deployBatchSize <= 0 -> active.reinforcementsRemaining
                        else -> cur.deployBatchSize.coerceAtMost(active.reinforcementsRemaining)
                    }.coerceAtLeast(1)
                    dispatchAction(
                        RiskAction(
                            senderId = active.id,
                            actionType = RiskActionTypes.PLACE_TROOPS,
                            territoryId = territoryId,
                            count = count,
                            autoFinalize = false,
                        )
                    )
                } else {
                    postBanner("Tap your own territory to deploy reinforcements.")
                }
            }
            RiskPhase.ATTACK -> {
                if (!state.isRevisedMode() && active.cards.size >= 6) {
                    _uiState.update { it.copy(showCardsSheet = true) }
                    return
                }
                val origin = cur.selectedOriginId
                if (tState.ownerId == active.id) {
                    if (tState.armies >= 2) {
                        playSfx(BoardSfx.BUTTON_CLICK)
                        val maxDice = (tState.armies - 1).coerceIn(1, 3)
                        _uiState.update {
                            it.copy(
                                selectedOriginId = territoryId,
                                selectedTargetId = null,
                                selectedAttackDice = maxDice,
                            )
                        }
                        if (state.modeEnum() != GameMode.PASS_AND_PLAY) {
                            dispatchAction(
                                RiskAction(
                                    senderId = active.id,
                                    actionType = RiskActionTypes.SELECT_ATTACK_FOCUS,
                                    fromId = territoryId,
                                    toId = null,
                                )
                            )
                        }
                    } else {
                        postBanner("Need at least 2 armies to attack from here.")
                    }
                } else if (origin != null && territoryId in RiskEngine.validAttackTargets(state, active.id, origin)) {
                    playSfx(BoardSfx.BUTTON_CLICK)
                    _uiState.update { it.copy(selectedTargetId = territoryId) }
                    if (state.modeEnum() != GameMode.PASS_AND_PLAY) {
                        dispatchAction(
                            RiskAction(
                                senderId = active.id,
                                actionType = RiskActionTypes.SELECT_ATTACK_FOCUS,
                                fromId = origin,
                                toId = territoryId,
                            )
                        )
                    }
                } else {
                    postBanner("Select one of your territories (2+ armies), then an adjacent enemy.")
                }
            }
            RiskPhase.STARTING_MANEUVER, RiskPhase.FORTIFY -> {
                val origin = cur.selectedOriginId
                if (tState.ownerId != active.id) {
                    postBanner("Maneuver moves armies between your own connected territories.")
                    return
                }
                if (origin == null) {
                    if (tState.armies >= 2) {
                        playSfx(BoardSfx.BUTTON_CLICK)
                        _uiState.update { it.copy(selectedOriginId = territoryId, selectedTargetId = null) }
                    } else {
                        postBanner("Choose a territory with at least 2 armies to move from.")
                    }
                } else if (origin == territoryId) {
                    _uiState.update { it.copy(selectedOriginId = null, selectedTargetId = null) }
                } else {
                    val reachable = RiskEngine.reachableFortifyTargets(state, active.id, origin)
                    if (territoryId in reachable) {
                        playSfx(BoardSfx.BUTTON_CLICK)
                        _uiState.update { it.copy(selectedTargetId = territoryId) }
                    } else if (tState.armies >= 2) {
                        // Switch fortify origin seamlessly
                        playSfx(BoardSfx.BUTTON_CLICK)
                        _uiState.update { it.copy(selectedOriginId = territoryId, selectedTargetId = null) }
                    } else {
                        postBanner("Territories must be connected through your empire.")
                    }
                }
            }
            RiskPhase.OCCUPY, RiskPhase.GAME_OVER -> Unit
        }
    }

    fun setDeployBatchSize(size: Int) {
        _uiState.update { it.copy(deployBatchSize = size) }
    }

    fun undoLastReinforcement() {
        val state = _uiState.value.gameState ?: return
        val active = state.activePlayer() ?: return
        dispatchAction(
            RiskAction(
                senderId = active.id,
                actionType = RiskActionTypes.UNDO_REINFORCE,
                count = 1,
            )
        )
    }

    fun undoAllReinforcements() {
        val state = _uiState.value.gameState ?: return
        val active = state.activePlayer() ?: return
        dispatchAction(
            RiskAction(
                senderId = active.id,
                actionType = RiskActionTypes.UNDO_REINFORCE,
                count = -1,
            )
        )
    }

    fun confirmReinforcements() {
        val state = _uiState.value.gameState ?: return
        val active = state.activePlayer() ?: return
        dispatchAction(
            RiskAction(
                senderId = active.id,
                actionType = RiskActionTypes.CONFIRM_REINFORCE,
            )
        )
    }

    fun dismissBattleAnimation() {
        _uiState.update { it.copy(activeBattleAnimation = null) }
    }

    fun setSelectedAttackDice(dice: Int) {
        _uiState.update { it.copy(selectedAttackDice = dice.coerceIn(1, 3)) }
    }

    fun executeManualAttack() {
        val cur = _uiState.value
        val state = cur.gameState ?: return
        val active = state.activePlayer() ?: return
        val fromId = cur.selectedOriginId ?: return
        val toId = cur.selectedTargetId ?: return
        dispatchAction(
            RiskAction(
                senderId = active.id,
                actionType = RiskActionTypes.ATTACK,
                fromId = fromId,
                toId = toId,
                attackDice = cur.selectedAttackDice,
            )
        )
    }

    fun executeAutoBlitz(stopAtArmies: Int = 1, maxRounds: Int? = null) {
        val cur = _uiState.value
        val state = cur.gameState ?: return
        val active = state.activePlayer() ?: return
        val fromId = cur.selectedOriginId ?: return
        val toId = cur.selectedTargetId ?: return
        dispatchAction(
            RiskAction(
                senderId = active.id,
                actionType = RiskActionTypes.BLITZ,
                fromId = fromId,
                toId = toId,
                attackDice = 3,
                stopAtArmies = stopAtArmies,
                maxRounds = maxRounds?.takeIf { it > 0 },
            )
        )
    }

    fun confirmOccupyArmies(count: Int) {
        val state = _uiState.value.gameState ?: return
        val active = state.activePlayer() ?: return
        dispatchAction(
            RiskAction(
                senderId = active.id,
                actionType = RiskActionTypes.OCCUPY,
                count = count,
            )
        )
    }

    fun endAttackPhase() {
        val state = _uiState.value.gameState ?: return
        val active = state.activePlayer() ?: return
        _uiState.update { it.copy(selectedOriginId = null, selectedTargetId = null) }
        dispatchAction(
            RiskAction(
                senderId = active.id,
                actionType = RiskActionTypes.END_ATTACK,
            )
        )
    }

    fun confirmFortify(count: Int) {
        val cur = _uiState.value
        val state = cur.gameState ?: return
        val active = state.activePlayer() ?: return
        val fromId = cur.selectedOriginId ?: return
        val toId = cur.selectedTargetId ?: return
        dispatchAction(
            RiskAction(
                senderId = active.id,
                actionType = RiskActionTypes.FORTIFY,
                fromId = fromId,
                toId = toId,
                count = count,
            )
        )
    }

    fun skipStartingManeuver() {
        val state = _uiState.value.gameState ?: return
        val active = state.activePlayer() ?: return
        _uiState.update { it.copy(selectedOriginId = null, selectedTargetId = null) }
        dispatchAction(
            RiskAction(
                senderId = active.id,
                actionType = RiskActionTypes.SKIP_STARTING_MANEUVER,
            )
        )
    }

    fun claimObjective(objectiveId: String) {
        val state = _uiState.value.gameState ?: return
        val active = state.activePlayer() ?: return
        dispatchAction(
            RiskAction(
                senderId = active.id,
                actionType = RiskActionTypes.CLAIM_OBJECTIVE,
                objectiveId = objectiveId,
            )
        )
    }

    fun skipFortifyAndEndTurn() {
        val state = _uiState.value.gameState ?: return
        val active = state.activePlayer() ?: return
        _uiState.update { it.copy(selectedOriginId = null, selectedTargetId = null) }
        dispatchAction(
            RiskAction(
                senderId = active.id,
                actionType = RiskActionTypes.SKIP_FORTIFY,
            )
        )
    }

    fun toggleCardSelection(cardId: String) {
        _uiState.update { cur ->
            val state = cur.gameState
            val next = cur.selectedCardIds.toMutableSet()
            if (cardId in next) {
                next.remove(cardId)
            } else if (state?.isRevisedMode() == true) {
                val player = state.playerById(cur.viewingPlayerId) ?: state.activePlayer()
                val currentStars = player?.cards?.filter { it.id in next }?.sumOf { it.stars } ?: 0
                val addedStars = player?.cards?.firstOrNull { it.id == cardId }?.stars ?: 1
                if (currentStars + addedStars <= 10) {
                    next.add(cardId)
                }
            } else if (next.size < 3) {
                next.add(cardId)
            }
            cur.copy(selectedCardIds = next)
        }
    }

    fun autoSelectBestCardSet() {
        val state = _uiState.value.gameState ?: return
        val player = state.playerById(_uiState.value.viewingPlayerId) ?: state.activePlayer() ?: return
        if (state.isRevisedMode()) {
            val bestStars = RiskEngine.findBestRevisedStarCards(player.cards)
            if (bestStars != null) {
                playSfx(BoardSfx.BUTTON_CLICK)
                _uiState.update { it.copy(selectedCardIds = bestStars.map { c -> c.id }.toSet()) }
            } else {
                postBanner("Need at least 2★ total across your War Cards to trade.")
            }
            return
        }
        val owned = state.territories.values.filter { it.ownerId == player.id }.map { it.territoryId }.toSet()
        val best = RiskEngine.findBestTradeableSet(player.cards, owned)
        if (best != null) {
            playSfx(BoardSfx.BUTTON_CLICK)
            _uiState.update { it.copy(selectedCardIds = best.map { c -> c.id }.toSet()) }
        } else {
            postBanner("No valid 3-card set available yet.")
        }
    }

    fun confirmTradeSelectedCards() {
        val cur = _uiState.value
        val state = cur.gameState ?: return
        val active = state.activePlayer() ?: return
        if (state.isRevisedMode()) {
            val chosen = active.cards.filter { it.id in cur.selectedCardIds }
            val stars = chosen.sumOf { it.stars }
            if (stars !in 2..10) return
        } else if (cur.selectedCardIds.size != 3) {
            return
        }
        dispatchAction(
            RiskAction(
                senderId = active.id,
                actionType = RiskActionTypes.TRADE_CARDS,
                cardIds = cur.selectedCardIds.toList(),
            )
        )
    }

    fun setCardsSheetOpen(open: Boolean) {
        _uiState.update { it.copy(showCardsSheet = open, selectedCardIds = if (!open) emptySet() else it.selectedCardIds) }
    }

    fun setMissionDialogOpen(open: Boolean) {
        _uiState.update { it.copy(showMissionDialog = open) }
    }

    fun setObjectivesSheetOpen(open: Boolean) {
        _uiState.update { it.copy(showObjectivesSheet = open) }
    }

    fun dismissRevealedObjective() {
        _uiState.update { it.copy(newlyRevealedObjective = null) }
    }

    fun setRulesDialogOpen(open: Boolean) {
        _uiState.update { it.copy(showRulesDialog = open) }
    }

    fun setBattleLogOpen(open: Boolean) {
        _uiState.update { it.copy(showBattleLogSheet = open) }
    }

    fun toggleBattleLogExpanded() {
        _uiState.update { it.copy(showBattleLogSheet = !it.showBattleLogSheet) }
    }

    fun toggleMapAutoZoom() {
        playSfx(BoardSfx.BUTTON_CLICK)
        val next = !_uiState.value.mapAutoZoomEnabled
        _uiState.update { it.copy(mapAutoZoomEnabled = next) }
        viewModelScope.launch { prefs.saveRiskMapAutoZoomEnabled(next) }
    }

    fun toggleShowOtherPlayersDiceRolls() {
        playSfx(BoardSfx.BUTTON_CLICK)
        val next = !_uiState.value.showOtherPlayersDiceRolls
        _uiState.update { it.copy(showOtherPlayersDiceRolls = next) }
        viewModelScope.launch { prefs.saveRiskShowOtherPlayersDiceRolls(next) }
    }

    fun toggleShowOwnerFlagsLayer() {
        playSfx(BoardSfx.BUTTON_CLICK)
        val next = !_uiState.value.showOwnerFlagsLayer
        _uiState.update { it.copy(showOwnerFlagsLayer = next) }
        viewModelScope.launch { prefs.saveRiskShowOwnerFlagsLayer(next) }
    }

    fun setCommandersSheetOpen(open: Boolean) {
        _uiState.update { it.copy(showCommandersSheet = open) }
    }

    fun kickPlayerAndReplaceWithBot(playerId: String) {
        val cur = _uiState.value
        val state = cur.gameState ?: return
        if (state.phaseEnum() == RiskPhase.GAME_OVER) return
        val mode = state.modeEnum()
        val canKick = when (mode) {
            GameMode.PASS_AND_PLAY -> {
                val remainingHumans = state.players.count { !it.isBot && !it.isEliminated && it.id != playerId }
                remainingHumans >= 1
            }
            GameMode.NEARBY_LOCAL -> nearbyState.value.role == NearbyRole.HOST && playerId != cur.localPlayerId
            GameMode.ONLINE -> {
                val uid = currentOnlineUser()?.uid
                uid != null && cur.activeOnlineHostUid == uid && playerId != uid
            }
        }
        if (!canKick) return

        val updated = RiskEngine.replacePlayerWithBot(
            state = state,
            playerId = playerId,
            reason = RiskEngine.BOT_REASON_HOST_KICKED,
        )
        if (updated.revision != state.revision) {
            if (mode == GameMode.NEARBY_LOCAL) {
                nearbyManager.revokeSeatAndDisconnect(playerId)
            } else if (mode == GameMode.ONLINE) {
                onlineMemberLastSeenMs.remove(playerId)
            }
            playSfx(BoardSfx.BUTTON_CLICK)
            publishAuthoritativeState(
                nextState = updated,
                broadcastNearby = mode == GameMode.NEARBY_LOCAL,
                onlineRoomCode = if (mode == GameMode.ONLINE) cur.activeOnlineRoomCode else null,
                removedMemberUids = if (mode == GameMode.ONLINE) listOf(playerId) else emptyList(),
            )
        }
    }

    fun reclaimLocalSeat() {
        val cur = _uiState.value
        val state = cur.gameState ?: return
        if (state.phaseEnum() == RiskPhase.GAME_OVER) return
        val mode = state.modeEnum()
        val localId = when (mode) {
            GameMode.PASS_AND_PLAY -> cur.viewingPlayerId ?: return
            GameMode.NEARBY_LOCAL -> cur.localPlayerId
            GameMode.ONLINE -> currentOnlineUser()?.uid ?: return
        }
        val seat = state.playerById(localId) ?: return
        if (!seat.isBot || !seat.originalHumanSeat || seat.isEliminated) return

        val isAuthoritative = when (mode) {
            GameMode.PASS_AND_PLAY -> true
            GameMode.NEARBY_LOCAL -> nearbyState.value.role == NearbyRole.HOST
            GameMode.ONLINE -> cur.activeOnlineHostUid == localId
        }
        if (isAuthoritative) {
            val reclaimed = RiskEngine.reclaimSeatFromBot(state, localId)
            if (reclaimed.revision != state.revision) {
                playSfx(BoardSfx.TRADE_ACCEPTED)
                publishAuthoritativeState(
                    nextState = reclaimed,
                    broadcastNearby = mode == GameMode.NEARBY_LOCAL,
                    onlineRoomCode = if (mode == GameMode.ONLINE) cur.activeOnlineRoomCode else null,
                )
            }
        } else if (mode == GameMode.NEARBY_LOCAL) {
            val action = RiskAction(
                actionId = UUID.randomUUID().toString(),
                senderId = localId,
                actionType = RiskActionTypes.RECLAIM_SEAT,
            )
            nearbyManager.sendRiskActionToHost(RiskStateCodec.actionToJson(action))
        } else if (mode == GameMode.ONLINE) {
            val repo = getFirestoreRepo() ?: return
            val roomSummary = latestOnlineRoom ?: return
            viewModelScope.launch {
                repo.submitRawRoomAction(
                    room = roomSummary,
                    actionType = RiskActionTypes.RECLAIM_SEAT,
                    payloadMap = mapOf("reclaim" to true),
                ).onFailure { err ->
                    postBanner(err.message ?: "Failed to reclaim seat.")
                }
            }
        }
    }

    fun revealPrivacyCurtain() {
        playSfx(BoardSfx.BUTTON_CLICK)
        _uiState.update { it.copy(privacyCurtainForPlayerId = null) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun clearSelection() {
        val cur = _uiState.value
        val state = cur.gameState
        val active = state?.activePlayer()
        _uiState.update { it.copy(selectedOriginId = null, selectedTargetId = null) }
        if (state != null &&
            active != null &&
            state.phaseEnum() == RiskPhase.ATTACK &&
            state.modeEnum() != GameMode.PASS_AND_PLAY &&
            canLocalUserAct(cur, state) &&
            (state.activeAttackOriginId != null || state.activeAttackTargetId != null)
        ) {
            dispatchAction(
                RiskAction(
                    senderId = active.id,
                    actionType = RiskActionTypes.SELECT_ATTACK_FOCUS,
                    fromId = null,
                    toId = null,
                )
            )
        }
    }

    fun exitMatchToHub() {
        val cur = _uiState.value
        val activeState = cur.gameState
        val roomSummary = latestOnlineRoom
        val uid = currentOnlineUser()?.uid
        if (activeState?.modeEnum() == GameMode.ONLINE &&
            activeState.phaseEnum() != RiskPhase.GAME_OVER &&
            roomSummary != null &&
            uid != null &&
            cur.activeOnlineHostUid != uid
        ) {
            // Immediately notify host so the 1:30 reconnect countdown begins right away
            val repo = getFirestoreRepo()
            if (repo != null) {
                viewModelScope.launch {
                    repo.submitRawRoomAction(
                        room = roomSummary,
                        actionType = RiskActionTypes.DISCONNECT,
                        payloadMap = mapOf("ts" to System.currentTimeMillis()),
                    )
                }
            }
        }

        if (activeState?.modeEnum() == GameMode.PASS_AND_PLAY) {
            if (activeState.phaseEnum() == RiskPhase.GAME_OVER) {
                matchStore.clearLocalMatch(GameCatalog.RISK_ID)
                _uiState.update { it.copy(savedLocalMatch = null) }
            } else if (cur.activePreparation == null) {
                persistActiveMatchOnBackground()
            }
        }
        prepBotJob?.cancel()
        prepBotJob = null
        botTurnJob?.cancel()
        botTurnJob = null
        chargeClearJob?.cancel()
        chargeClearJob = null
        onlineActionsJob?.cancel()
        onlineActionsJob = null
        disconnectWatchdogJob?.cancel()
        disconnectWatchdogJob = null
        onlineHeartbeatJob?.cancel()
        onlineHeartbeatJob = null
        onlineMemberLastSeenMs.clear()
        if (activeState?.modeEnum() == GameMode.NEARBY_LOCAL) {
            stopNearbySession()
        }
        _uiState.update {
            it.copy(
                activePreparation = null,
                gameState = null,
                viewingPlayerId = null,
                privacyCurtainForPlayerId = null,
                selectedOriginId = null,
                selectedTargetId = null,
                selectedCardIds = emptySet(),
                showCardsSheet = false,
                showMissionDialog = false,
                showObjectivesSheet = false,
                showRulesDialog = false,
                showBattleLogSheet = false,
                showCommandersSheet = false,
                newlyRevealedObjective = null,
                activeBattleAnimation = null,
                activeTerritoryCharge = null,
                activeEnemyTurnCharges = emptyMap(),
                bannerMessage = null,
            )
        }
    }

    // ==================== UNIFIED ACTION DISPATCH ====================

    private fun canLocalUserAct(ui: RiskUiState, state: RiskGameState): Boolean {
        if (ui.activePreparation != null) return false
        val active = state.activePlayer() ?: return false
        if (active.isBot) return false
        if (ui.privacyCurtainForPlayerId != null) return false
        return when (state.modeEnum()) {
            GameMode.PASS_AND_PLAY -> true
            GameMode.NEARBY_LOCAL -> active.id == ui.localPlayerId
            GameMode.ONLINE -> active.id == currentOnlineUser()?.uid
        }
    }

    private fun dispatchAction(rawAction: RiskAction) {
        val cur = _uiState.value
        if (cur.activePreparation != null) return
        val state = cur.gameState ?: return
        val action = rawAction.copy(
            actionId = rawAction.actionId.ifBlank { UUID.randomUUID().toString() },
        )

        when (state.modeEnum()) {
            GameMode.PASS_AND_PLAY -> {
                val outcome = RiskEngine.applyAction(state, action)
                if (outcome.accepted) {
                    commitAuthoritativeOutcome(outcome, broadcastNearby = false, onlineRoomCode = null)
                } else {
                    postBanner(outcome.errorMessage ?: "Invalid move.")
                }
            }
            GameMode.NEARBY_LOCAL -> {
                if (nearbyState.value.role == NearbyRole.HOST) {
                    val outcome = RiskEngine.applyAction(state, action)
                    if (outcome.accepted) {
                        commitAuthoritativeOutcome(outcome, broadcastNearby = true, onlineRoomCode = null)
                    } else {
                        postBanner(outcome.errorMessage ?: "Invalid move.")
                    }
                } else {
                    nearbyManager.sendRiskActionToHost(RiskStateCodec.actionToJson(action))
                }
            }
            GameMode.ONLINE -> {
                val roomCode = cur.activeOnlineRoomCode ?: return
                val uid = currentOnlineUser()?.uid ?: return
                if (cur.activeOnlineHostUid == uid) {
                    val outcome = RiskEngine.applyAction(state, action)
                    if (outcome.accepted) {
                        commitAuthoritativeOutcome(outcome, broadcastNearby = false, onlineRoomCode = roomCode)
                    } else {
                        postBanner(outcome.errorMessage ?: "Invalid move.")
                    }
                } else {
                    val repo = getFirestoreRepo() ?: return
                    val roomSummary = latestOnlineRoom ?: return
                    viewModelScope.launch {
                        repo.submitRawRoomAction(
                            room = roomSummary,
                            actionType = action.actionType,
                            payloadMap = RiskStateCodec.encodeActionPayload(action),
                        ).onFailure { err ->
                            postBanner(err.message ?: "Failed to submit move.")
                        }
                    }
                }
            }
        }
    }

    private fun commitAuthoritativeOutcome(
        outcome: RiskActionOutcome,
        broadcastNearby: Boolean,
        onlineRoomCode: String?,
    ) {
        val cur = _uiState.value
        val prev = cur.gameState
        val next = outcome.state
        val activeAfter = next.activePlayer()
        val prevActiveId = prev?.activePlayer()?.id
        val turnChanged = prevActiveId != null && activeAfter != null && prevActiveId != activeAfter.id
        val isAttackFocusOnly = next.phaseEnum() == RiskPhase.ATTACK &&
            !turnChanged &&
            outcome.battleReport == null &&
            outcome.territoryConqueredId == null &&
            outcome.claimedObjective == null &&
            !outcome.cardSetTraded &&
            next.lastBattleReport == prev?.lastBattleReport &&
            (next.activeAttackOriginId != prev?.activeAttackOriginId ||
                next.activeAttackTargetId != prev?.activeAttackTargetId)

        val localViewerId = when (next.modeEnum()) {
            GameMode.PASS_AND_PLAY -> null
            GameMode.NEARBY_LOCAL -> cur.localPlayerId
            GameMode.ONLINE -> currentOnlineUser()?.uid
        }
        val (resolvedActiveCharge, resolvedTurnCharges) = resolveChargeTransition(
            prev = prev,
            next = next,
            localViewerId = localViewerId,
            previousTurnCharges = cur.activeEnemyTurnCharges,
            turnChanged = turnChanged,
            hasNewBattle = outcome.battleReport != null,
            previousActiveCharge = cur.activeTerritoryCharge,
        )
        val hasNewCharge = resolvedActiveCharge != null && resolvedActiveCharge.eventId != cur.activeTerritoryCharge?.eventId

        // Sound effects
        if (!isAttackFocusOnly) {
            when {
                outcome.newlyFinished || outcome.claimedObjective != null -> playSfx(BoardSfx.MILESTONE_FANFARE)
                outcome.territoryConqueredId != null -> playSfx(BoardSfx.TRADE_ACCEPTED)
                outcome.cardSetTraded -> playSfx(BoardSfx.DRAW_TILES)
                outcome.battleReport != null || hasNewCharge -> playSfx(BoardSfx.TILE_PLACE)
                else -> playSfx(BoardSfx.BUTTON_CLICK)
            }
        }

        // Emit GuildHall Daily Mission events for human commander actions
        emitMissionEventsForOutcome(prev, outcome)

        val humanCount = next.players.count { !it.isBot && !it.isEliminated }

        val nextViewingId = when (next.modeEnum()) {
            // Never bind the local viewer identity to a bot in pass-and-play: keep showing the
            // last human commander (or the lone human seat) so cards/mission sheets never render
            // a bot's Crimson identity as if it were the player's own.
            GameMode.PASS_AND_PLAY -> activeAfter?.takeIf { !it.isBot }?.id
                ?: cur.viewingPlayerId?.takeIf { id -> next.playerById(id)?.isBot == false }
                ?: next.players.firstOrNull { !it.isBot }?.id
                ?: activeAfter?.id
            GameMode.NEARBY_LOCAL -> cur.localPlayerId
            GameMode.ONLINE -> currentOnlineUser()?.uid ?: cur.viewingPlayerId
        }
        val nextCurtain = if (
            next.modeEnum() == GameMode.PASS_AND_PLAY &&
            turnChanged &&
            humanCount > 1 &&
            !activeAfter.isBot &&
            next.phaseEnum() != RiskPhase.GAME_OVER
        ) {
            activeAfter.id
        } else null

        // Keep origin/target highlighted during multi-volley manual attack if still valid
        val stillAttackingSamePair = next.phaseEnum() == RiskPhase.ATTACK &&
            !turnChanged &&
            cur.selectedOriginId != null &&
            cur.selectedTargetId != null &&
            next.territories[cur.selectedOriginId]?.ownerId == activeAfter?.id &&
            (next.territories[cur.selectedOriginId]?.armies ?: 0) >= 2 &&
            next.territories[cur.selectedTargetId]?.ownerId != activeAfter?.id

        val newOrigin = when {
            isAttackFocusOnly -> cur.selectedOriginId
            stillAttackingSamePair -> cur.selectedOriginId
            outcome.territoryConqueredId != null && next.phaseEnum() == RiskPhase.ATTACK &&
                (next.territories[outcome.territoryConqueredId]?.armies ?: 0) >= 2 -> outcome.territoryConqueredId
            outcome.territoryConqueredId != null && next.phaseEnum() == RiskPhase.ATTACK &&
                cur.selectedOriginId != null &&
                next.territories[cur.selectedOriginId]?.ownerId == activeAfter?.id &&
                (next.territories[cur.selectedOriginId]?.armies ?: 0) >= 2 -> cur.selectedOriginId
            else -> null
        }

        val newTarget = when {
            isAttackFocusOnly -> cur.selectedTargetId
            stillAttackingSamePair -> cur.selectedTargetId
            else -> null
        }

        val maxDice = newOrigin?.let { ((next.territories[it]?.armies ?: 2) - 1).coerceIn(1, 3) } ?: 3

        val nextBattleAnim = outcome.battleReport?.let { report ->
            val atkPlayer = next.playerById(report.attackerId)
            val defPlayer = next.playerById(report.defenderId)
            val isManual = next.battleLog.lastOrNull()?.summary?.contains("(Manual ") == true
            RiskBattleAnimationEvent(
                eventId = "anim_${next.revision}_${UUID.randomUUID().toString().take(6)}",
                report = report,
                attackerName = atkPlayer?.name ?: "Attacker",
                attackerColorIndex = atkPlayer?.colorIndex ?: 0,
                defenderName = defPlayer?.name ?: "Defender",
                defenderColorIndex = defPlayer?.colorIndex ?: 2,
                isManualDice = isManual,
                preBattleState = prev,
            )
        }

        _uiState.update {
            it.copy(
                gameState = next,
                viewingPlayerId = nextViewingId,
                privacyCurtainForPlayerId = nextCurtain,
                selectedOriginId = newOrigin,
                selectedTargetId = newTarget,
                selectedAttackDice = cur.selectedAttackDice.coerceAtMost(maxDice),
                selectedCardIds = if (outcome.cardSetTraded) emptySet() else it.selectedCardIds,
                showCardsSheet = if (outcome.cardSetTraded && (next.isRevisedMode() || (activeAfter?.cards?.size ?: 0) < 5)) false else it.showCardsSheet,
                showObjectivesSheet = if (outcome.claimedObjective != null) false else it.showObjectivesSheet,
                newlyRevealedObjective = outcome.claimedObjective ?: it.newlyRevealedObjective,
                lastConqueredTerritoryId = if (isAttackFocusOnly) it.lastConqueredTerritoryId else outcome.territoryConqueredId,
                activeBattleAnimation = nextBattleAnim ?: if (turnChanged) null else it.activeBattleAnimation,
                activeTerritoryCharge = resolvedActiveCharge,
                activeEnemyTurnCharges = resolvedTurnCharges,
                bannerMessage = null,
            )
        }

        if (broadcastNearby) {
            broadcastRedactedNearbyState(next)
        }

        if (onlineRoomCode != null) {
            val repo = getFirestoreRepo()
            val status = if (next.phaseEnum() == RiskPhase.GAME_OVER) "FINISHED" else "IN_PROGRESS"
            val rawMap = RiskStateCodec.encodeStateToFirestoreMap(next)
            val hostUid = latestOnlineRoom?.hostUid ?: _uiState.value.activeOnlineHostUid ?: currentOnlineUser()?.uid.orEmpty()
            val kickedIds = next.players
                .filter { it.replacedByBotReason == RiskEngine.BOT_REASON_HOST_KICKED }
                .map { it.id }
                .toSet()
            val memberUids = (latestOnlineRoom?.memberUids?.takeIf { it.isNotEmpty() }
                ?: next.players.filter { !it.isBot || it.originalHumanSeat }.map { it.id })
                .filterNot { it in kickedIds }
            val privatePayloads = RiskStateCodec.encodePrivateSeatPayloads(next, memberUids, hostUid)
            val winnerUids = if (status == "FINISHED") listOfNotNull(next.winnerId).filter { !it.startsWith("bot_") && it !in kickedIds } else null
            val finishedCount = if (status == "FINISHED") next.players.size else null
            viewModelScope.launch {
                repo?.publishHostRawBoardState(
                    roomCode = onlineRoomCode,
                    status = status,
                    turnNumber = next.turnNumber,
                    phase = next.phase,
                    revision = next.revision,
                    boardMap = rawMap,
                    gameId = GameCatalog.RISK_ID,
                    privateSeatPayloads = privatePayloads,
                    winnerUids = winnerUids,
                    finishedPlayerCount = finishedCount,
                )?.onFailure { err ->
                    postBanner(err.message ?: "Failed to sync Risk room state.")
                }
            }
        }

        if (next.modeEnum() == GameMode.PASS_AND_PLAY) {
            syncLocalPersistence(next, nextViewingId)
        }

        if (next.phaseEnum() == RiskPhase.GAME_OVER) {
            maybeEmitMatchCompletion(next)
        } else {
            maybeScheduleBotTurn()
        }
    }

    private fun publishAuthoritativeState(
        nextState: RiskGameState,
        broadcastNearby: Boolean,
        onlineRoomCode: String?,
        removedMemberUids: List<String> = emptyList(),
    ) {
        _uiState.update { it.copy(gameState = nextState) }
        if (nextState.modeEnum() == GameMode.PASS_AND_PLAY) {
            syncLocalPersistence(nextState, _uiState.value.viewingPlayerId)
        }
        if (broadcastNearby) {
            broadcastRedactedNearbyState(nextState)
        }
        if (onlineRoomCode != null) {
            val repo = getFirestoreRepo()
            val status = if (nextState.phaseEnum() == RiskPhase.GAME_OVER) "FINISHED" else "IN_PROGRESS"
            val rawMap = RiskStateCodec.encodeStateToFirestoreMap(nextState)
            val hostUid = latestOnlineRoom?.hostUid ?: _uiState.value.activeOnlineHostUid ?: currentOnlineUser()?.uid.orEmpty()
            val kickedIds = (removedMemberUids + nextState.players
                .filter { it.replacedByBotReason == RiskEngine.BOT_REASON_HOST_KICKED }
                .map { it.id }).toSet()
            val memberUids = (latestOnlineRoom?.memberUids?.takeIf { it.isNotEmpty() }
                ?: nextState.players.filter { !it.isBot || it.originalHumanSeat }.map { it.id })
                .filterNot { it in kickedIds }
            val privatePayloads = RiskStateCodec.encodePrivateSeatPayloads(nextState, memberUids, hostUid)
            val winnerUids = if (status == "FINISHED") listOfNotNull(nextState.winnerId).filter { !it.startsWith("bot_") && it !in kickedIds } else null
            val finishedCount = if (status == "FINISHED") nextState.players.size else null
            viewModelScope.launch {
                repo?.publishHostRawBoardState(
                    roomCode = onlineRoomCode,
                    status = status,
                    turnNumber = nextState.turnNumber,
                    phase = nextState.phase,
                    revision = nextState.revision,
                    boardMap = rawMap,
                    gameId = GameCatalog.RISK_ID,
                    privateSeatPayloads = privatePayloads,
                    winnerUids = winnerUids,
                    finishedPlayerCount = finishedCount,
                    removedMemberUids = removedMemberUids,
                )?.onFailure { err ->
                    postBanner(err.message ?: "Failed to sync Risk room state.")
                }
            }
        }
        if (nextState.phaseEnum() == RiskPhase.GAME_OVER) {
            maybeEmitMatchCompletion(nextState)
        } else {
            maybeScheduleBotTurn()
        }
    }

    private fun applySyncedState(remoteState: RiskGameState, viewingId: String) {
        val prev = _uiState.value.gameState
        if (prev != null && remoteState.revision <= prev.revision && remoteState.sessionId == prev.sessionId) {
            return
        }
        val activeAfter = remoteState.activePlayer()
        val prevConquered = prev?.lastBattleReport?.toTerritoryId
        val newConquered = remoteState.lastBattleReport?.takeIf { it.conquered }?.toTerritoryId
        if (newConquered != null && newConquered != prevConquered) {
            playSfx(BoardSfx.TRADE_ACCEPTED)
        }
        val syncedBattleAnim = remoteState.lastBattleReport
            ?.takeIf { it != prev?.lastBattleReport }
            ?.let { report ->
                val atkPlayer = remoteState.playerById(report.attackerId)
                val defPlayer = remoteState.playerById(report.defenderId)
                val isManual = remoteState.battleLog.lastOrNull()?.summary?.contains("(Manual ") == true
                RiskBattleAnimationEvent(
                    eventId = "sync_anim_${remoteState.revision}",
                    report = report,
                    attackerName = atkPlayer?.name ?: "Attacker",
                    attackerColorIndex = atkPlayer?.colorIndex ?: 0,
                    defenderName = defPlayer?.name ?: "Defender",
                    defenderColorIndex = defPlayer?.colorIndex ?: 2,
                    isManualDice = isManual,
                    preBattleState = prev,
                )
            }
        val curUi = _uiState.value
        val remoteTurnChanged = prev?.activePlayer()?.id != null &&
            activeAfter?.id != null &&
            prev.activePlayer()?.id != activeAfter.id
        val (resolvedRemoteCharge, resolvedRemoteTurnCharges) = resolveChargeTransition(
            prev = prev,
            next = remoteState,
            localViewerId = viewingId,
            previousTurnCharges = curUi.activeEnemyTurnCharges,
            turnChanged = remoteTurnChanged,
            hasNewBattle = syncedBattleAnim != null,
            previousActiveCharge = curUi.activeTerritoryCharge,
        )
        if (resolvedRemoteCharge != null && resolvedRemoteCharge.eventId != curUi.activeTerritoryCharge?.eventId) {
            playSfx(BoardSfx.TILE_PLACE)
        }
        val prevClaimedIds = prev?.objectives?.filter { it.claimedByPlayerId != null }?.map { it.id }?.toSet().orEmpty()
        val newlyClaimedRemoteObj = remoteState.objectives.firstOrNull {
            it.claimedByPlayerId != null && it.id !in prevClaimedIds
        }
        if (newlyClaimedRemoteObj != null) {
            playSfx(BoardSfx.MILESTONE_FANFARE)
        }
        _uiState.update {
            it.copy(
                gameState = remoteState,
                viewingPlayerId = viewingId,
                privacyCurtainForPlayerId = null,
                lastConqueredTerritoryId = newConquered,
                activeBattleAnimation = syncedBattleAnim ?: it.activeBattleAnimation,
                activeTerritoryCharge = resolvedRemoteCharge,
                activeEnemyTurnCharges = resolvedRemoteTurnCharges,
                newlyRevealedObjective = newlyClaimedRemoteObj ?: it.newlyRevealedObjective,
                selectedOriginId = if (activeAfter?.id != viewingId) null else it.selectedOriginId,
                selectedTargetId = if (activeAfter?.id != viewingId) null else it.selectedTargetId,
            )
        }
        if (remoteState.phaseEnum() == RiskPhase.GAME_OVER) {
            maybeEmitMatchCompletion(remoteState)
        }
    }

    private fun emitMissionEventsForOutcome(prev: RiskGameState?, outcome: RiskActionOutcome) {
        val actor = prev?.activePlayer() ?: outcome.state.activePlayer() ?: return
        // Only credit missions for human players (and in online/nearby, only the local human!)
        if (actor.isBot) return
        val localId = when (outcome.state.modeEnum()) {
            GameMode.PASS_AND_PLAY -> actor.id
            GameMode.NEARBY_LOCAL -> _uiState.value.localPlayerId
            GameMode.ONLINE -> currentOnlineUser()?.uid ?: return
        }
        if (actor.id != localId) return

        if (outcome.territoryConqueredId != null) {
            _missionEvents.tryEmit(MissionEvent.TerritoriesConquered(count = 1))
        }
        val br = outcome.battleReport
        if (br != null && (br.conquered || br.defenderLosses > br.attackerLosses)) {
            _missionEvents.tryEmit(MissionEvent.BattleWon(count = 1))
        }
        if (outcome.cardSetTraded) {
            _missionEvents.tryEmit(MissionEvent.WarCardsTraded(count = 1))
        }
        if (outcome.continentsBonusEarnedCount > 0) {
            val nextActive = outcome.state.activePlayer()
            if (nextActive != null && !nextActive.isBot && nextActive.id == localId) {
                _missionEvents.tryEmit(MissionEvent.ContinentClaimed(count = outcome.continentsBonusEarnedCount))
            }
        }
    }

    private fun maybeEmitMatchCompletion(state: RiskGameState) {
        if (state.phaseEnum() != RiskPhase.GAME_OVER) return
        if (state.modeEnum() == GameMode.NEARBY_LOCAL && nearbyState.value.role == NearbyRole.HOST) {
            nearbyManager.updateHostMatchStatus(inMatch = false)
        }
        if (!recordedCompletedSessionIds.add(state.sessionId)) return

        val localId = when (state.modeEnum()) {
            GameMode.PASS_AND_PLAY -> state.players.firstOrNull { !it.isBot }?.id ?: state.players.firstOrNull()?.id
            GameMode.NEARBY_LOCAL -> _uiState.value.localPlayerId
            GameMode.ONLINE -> currentOnlineUser()?.uid ?: _uiState.value.localPlayerId
        } ?: return

        val me = state.playerById(localId) ?: state.players.firstOrNull() ?: return
        val winner = state.playerById(state.winnerId)
        val sorted = state.players.sortedWith(
            compareByDescending<com.example.games.risk.model.RiskPlayerState> { it.id == state.winnerId }
                .thenByDescending { !it.isEliminated }
                .thenByDescending { RiskEngine.territoryCountFor(state, it.id) }
                .thenByDescending { RiskEngine.totalArmiesFor(state, it.id) }
        )
        val rank = (sorted.indexOfFirst { it.id == me.id } + 1).coerceIn(1, state.players.size)
        val wonMatch = state.winnerId == me.id

        _missionEvents.tryEmit(
            MissionEvent.MatchFinished(
                gameId = GameCatalog.RISK_ID,
                won = wonMatch,
                completedMonopolies = 0,
            )
        )
        _matchCompletions.tryEmit(
            RiskMatchCompletionSummary(
                sessionId = state.sessionId,
                mode = state.mode,
                localPlayerId = me.id,
                localPlayerName = me.name,
                winnerName = winner?.name ?: sorted.firstOrNull()?.name ?: me.name,
                localRank = rank,
                playerCount = state.players.size,
                territoriesHeld = RiskEngine.territoryCountFor(state, me.id),
                territoriesConquered = me.territoriesConquered,
                battlesWon = me.battlesWon,
                continentsHeldPeak = me.continentsHeldPeak,
                cardSetsTraded = me.cardSetsTraded,
                wonMatch = wonMatch,
                wonViaBlitz = wonMatch && state.lastBattleReport?.wasBlitz == true,
                onlineRoomCode = _uiState.value.activeOnlineRoomCode,
            )
        )
    }

    // ==================== TACTICAL BOT LOOP ====================

    private fun maybeScheduleBotTurn() {
        botTurnJob?.cancel()
        val cur = _uiState.value
        if (cur.activePreparation != null) return
        val state = cur.gameState ?: return
        if (state.phaseEnum() == RiskPhase.GAME_OVER) return
        val active = state.activePlayer() ?: return
        if (!active.isBot) {
            _uiState.update { it.copy(isBotThinking = false) }
            return
        }

        // Only the authoritative machine runs bots
        val isAuthoritative = when (state.modeEnum()) {
            GameMode.PASS_AND_PLAY -> true
            GameMode.NEARBY_LOCAL -> nearbyState.value.role == NearbyRole.HOST
            GameMode.ONLINE -> cur.activeOnlineHostUid == currentOnlineUser()?.uid
        }
        if (!isAuthoritative) return

        botTurnJob = viewModelScope.launch {
            _uiState.update { it.copy(isBotThinking = true) }
            val pacingDelayMs = when {
                _uiState.value.activeBattleAnimation != null -> 1850L
                _uiState.value.activeTerritoryCharge != null -> 1150L
                else -> 520L
            }
            delay(pacingDelayMs)
            val latest = _uiState.value.gameState ?: return@launch
            if (latest.phaseEnum() == RiskPhase.GAME_OVER) {
                _uiState.update { it.copy(isBotThinking = false) }
                return@launch
            }
            val botPlayer = latest.activePlayer() ?: return@launch
            if (!botPlayer.isBot) {
                _uiState.update { it.copy(isBotThinking = false) }
                return@launch
            }
            val decision = RiskBotAi.chooseNextAction(latest)
            if (decision != null) {
                val outcome = RiskEngine.applyAction(latest, decision)
                if (outcome.accepted) {
                    val broadcastNearby = latest.modeEnum() == GameMode.NEARBY_LOCAL
                    val onlineCode = if (latest.modeEnum() == GameMode.ONLINE) _uiState.value.activeOnlineRoomCode else null
                    commitAuthoritativeOutcome(outcome, broadcastNearby = broadcastNearby, onlineRoomCode = onlineCode)
                } else {
                    _uiState.update { it.copy(isBotThinking = false) }
                }
            } else {
                _uiState.update { it.copy(isBotThinking = false) }
            }
        }
    }

    private fun scheduleChargeClear(eventId: String) {
        chargeClearJob?.cancel()
        chargeClearJob = viewModelScope.launch {
            delay(1180L)
            _uiState.update { cur ->
                if (cur.activeTerritoryCharge?.eventId == eventId) {
                    cur.copy(activeTerritoryCharge = null)
                } else cur
            }
        }
    }

    private fun resolveChargeTransition(
        prev: RiskGameState?,
        next: RiskGameState,
        localViewerId: String?,
        previousTurnCharges: Map<String, Int>,
        turnChanged: Boolean,
        hasNewBattle: Boolean,
        previousActiveCharge: RiskTerritoryChargeEvent?,
    ): Pair<RiskTerritoryChargeEvent?, Map<String, Int>> {
        val setupCompleted = prev?.phaseEnum() == RiskPhase.SETUP_REINFORCE && next.phaseEnum() == RiskPhase.REINFORCE
        val gameFinished = next.phaseEnum() == RiskPhase.GAME_OVER
        val chargeEvent = RiskTerritoryChargeDetector.detectEnemyCharge(
            prev = prev,
            next = next,
            localPlayerId = localViewerId,
            previousTurnCharges = previousTurnCharges,
        )
        val nextTurnCharges = when {
            turnChanged || setupCompleted || gameFinished -> emptyMap()
            chargeEvent != null ->
                previousTurnCharges + (chargeEvent.territoryId to chargeEvent.totalAddedThisTurnOnTerritory)
            else -> previousTurnCharges
        }
        val activeAfter = next.activePlayer()
        val nextActiveCharge = when {
            chargeEvent != null -> {
                scheduleChargeClear(chargeEvent.eventId)
                chargeEvent
            }
            hasNewBattle ||
                turnChanged ||
                setupCompleted ||
                gameFinished ||
                (activeAfter != null && !activeAfter.isBot && next.modeEnum() == GameMode.PASS_AND_PLAY) -> {
                chargeClearJob?.cancel()
                null
            }
            else -> previousActiveCharge
        }
        return nextActiveCharge to nextTurnCharges
    }

    private fun postBanner(message: String) {
        _uiState.update { it.copy(bannerMessage = message) }
    }

    private fun syncLocalPersistence(state: RiskGameState, viewingId: String?) {
        if (state.modeEnum() != GameMode.PASS_AND_PLAY) return
        if (_uiState.value.activePreparation != null) return
        if (state.phaseEnum() == RiskPhase.GAME_OVER) {
            _uiState.update { it.copy(savedLocalMatch = null) }
            viewModelScope.launch(Dispatchers.IO) {
                matchStore.clearLocalMatch(GameCatalog.RISK_ID)
            }
            return
        }
        val summary = ActiveMatchPersistenceStore.buildRiskSummary(state, viewingId)
        _uiState.update { it.copy(savedLocalMatch = summary) }
        val encoded = RiskStateCodec.stateToJson(state)
        viewModelScope.launch(Dispatchers.IO) {
            matchStore.saveLocalMatch(SavedLocalMatchRecord(summary = summary, stateJson = encoded))
        }
    }

    fun persistActiveMatchOnBackground() {
        val ui = _uiState.value
        val state = ui.gameState ?: return
        if (ui.activePreparation != null) return
        if (state.modeEnum() != GameMode.PASS_AND_PLAY) return
        if (state.phaseEnum() == RiskPhase.GAME_OVER) {
            matchStore.clearLocalMatch(GameCatalog.RISK_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return
        }
        val summary = ActiveMatchPersistenceStore.buildRiskSummary(state, ui.viewingPlayerId)
        matchStore.saveLocalMatch(
            SavedLocalMatchRecord(
                summary = summary,
                stateJson = RiskStateCodec.stateToJson(state),
            ),
        )
        _uiState.update { it.copy(savedLocalMatch = summary) }
    }

    fun resumeSavedLocalMatch(): Boolean {
        val record = matchStore.loadLocalMatch(GameCatalog.RISK_ID)
        if (record == null) {
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        val decoded = RiskStateCodec.stateFromJson(record.stateJson)
        if (decoded == null ||
            decoded.phaseEnum() == RiskPhase.GAME_OVER ||
            decoded.modeEnum() != GameMode.PASS_AND_PLAY
        ) {
            matchStore.clearLocalMatch(GameCatalog.RISK_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        botTurnJob?.cancel()
        botTurnJob = null
        chargeClearJob?.cancel()
        chargeClearJob = null
        val activePlayer = decoded.activePlayer()
        val resolvedViewing = activePlayer?.takeIf { !it.isBot }?.id
            ?: record.summary.viewingPlayerId?.takeIf { id ->
                val seat = decoded.playerById(id)
                seat != null && !seat.isBot
            }
            ?: decoded.players.firstOrNull { !it.isBot }?.id
            ?: activePlayer?.id
            ?: decoded.players.firstOrNull()?.id
        val activeHumanCount = decoded.players.count { !it.isBot && !it.isEliminated }
        val showCurtain = activeHumanCount > 1 && activePlayer != null && !activePlayer.isBot
        val savedColorsById = decoded.players.associate { it.id to it.colorIndex.coerceIn(0, 5) }
        _uiState.update {
            it.copy(
                gameState = decoded,
                passAndPlaySeats = it.passAndPlaySeats.map { seat ->
                    savedColorsById[seat.id]?.let { color -> seat.copy(colorIndex = color) } ?: seat
                },
                viewingPlayerId = resolvedViewing,
                privacyCurtainForPlayerId = if (showCurtain) activePlayer.id else null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                selectedOriginId = null,
                selectedTargetId = null,
                selectedCardIds = emptySet(),
                showCardsSheet = false,
                showMissionDialog = false,
                showObjectivesSheet = false,
                showRulesDialog = false,
                showBattleLogSheet = false,
                showCommandersSheet = false,
                newlyRevealedObjective = null,
                lastConqueredTerritoryId = null,
                activeBattleAnimation = null,
                activeTerritoryCharge = null,
                activeEnemyTurnCharges = emptyMap(),
                isBotThinking = false,
                bannerMessage = null,
                savedLocalMatch = record.summary,
            )
        }
        maybeScheduleBotTurn()
        return true
    }

    fun discardSavedLocalMatch() {
        matchStore.clearLocalMatch(GameCatalog.RISK_ID)
        _uiState.update { it.copy(savedLocalMatch = null) }
    }

    fun restartLocalMatch() {
        discardSavedLocalMatch()
        startPassAndPlayMatch()
    }

    fun onAppForegrounded() {
        val cur = _uiState.value
        val state = cur.gameState ?: return
        if (state.phaseEnum() == RiskPhase.GAME_OVER) return
        if (cur.activeBattleAnimation != null) {
            dismissBattleAnimation()
        }
        if (cur.activeTerritoryCharge != null) {
            chargeClearJob?.cancel()
            _uiState.update { it.copy(activeTerritoryCharge = null) }
        }
        if (botTurnJob?.isActive != true) {
            maybeScheduleBotTurn()
        }
        if (state.modeEnum() == GameMode.ONLINE) {
            val uid = currentOnlineUser()?.uid ?: return
            val roomCode = cur.activeOnlineRoomCode
            val room = latestOnlineRoom
            if (cur.activeOnlineHostUid == uid && !roomCode.isNullOrBlank()) {
                if (onlineActionsJob?.isActive != true) {
                    startHostOnlineActionProcessor(roomCode)
                }
                ensureDisconnectWatchdogRunning()
            } else if (room != null) {
                startOnlineClientHeartbeat(room)
                val repo = getFirestoreRepo()
                if (repo != null) {
                    viewModelScope.launch {
                        repo.submitRawRoomAction(
                            room = room,
                            actionType = RiskActionTypes.HEARTBEAT,
                            payloadMap = mapOf("ts" to System.currentTimeMillis()),
                        )
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        botTurnJob?.cancel()
        prepBotJob?.cancel()
        chargeClearJob?.cancel()
        onlineActionsJob?.cancel()
        disconnectWatchdogJob?.cancel()
        onlineHeartbeatJob?.cancel()
        nearbyManager.stopAll()
    }
}
