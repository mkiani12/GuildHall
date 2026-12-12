package com.example.games.deadofwinter.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.BoardSfx
import com.example.core.audio.GuildSoundManager
import com.example.core.multiplayer.firebase.FirestoreOnlineRepository
import com.example.core.multiplayer.firebase.OnlineActionEnvelope
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.multiplayer.nearby.NearbyConnectionsManager
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.preparation.GamePreparationCodec
import com.example.core.preparation.GamePreparationEngine
import com.example.core.preparation.GamePreparationState
import com.example.core.preparation.PreparationPhase
import com.example.core.profile.PlayerNameUtils
import com.example.core.profile.UserPreferencesStore
import com.example.core.registry.GameCatalog
import com.example.core.storage.ActiveMatchPersistenceStore
import com.example.core.storage.SavedLocalMatchRecord
import com.example.core.storage.SavedLocalMatchSummary
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowBotActionBeat
import com.example.games.deadofwinter.engine.DowBotAi
import com.example.games.deadofwinter.engine.DowBiteChoice
import com.example.games.deadofwinter.engine.DowColonyFlowEngine
import com.example.games.deadofwinter.engine.DowColonyPhaseSequence
import com.example.games.deadofwinter.engine.DowColonyPhaseStep
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.engine.DowMoraleTargetAlert
import com.example.games.deadofwinter.engine.DowPacingDirector
import com.example.games.deadofwinter.engine.DowStateCodec
import com.example.games.deadofwinter.model.*
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

data class DowMatchCompletionSummary(
    val sessionId: String,
    val mode: String,
    val localPlayerId: String,
    val localPlayerName: String,
    val winnerNames: List<String>,
    val localRank: Int,
    val playerCount: Int,
    val won: Boolean,
    val wasBetrayer: Boolean,
    val morale: Int,
    val roundsSurvived: Int,
    val zombiesKilled: Int,
    val searches: Int,
    val barricadesBuilt: Int,
    val survivorsLost: Int,
    val itemsFound: Int,
    val onlineRoomCode: String? = null,
)

data class DowUiState(
    val localPlayerId: String = "dow_local",
    val localDisplayName: String = "Survivor",
    val localAvatarId: Int = 0,
    val passAndPlaySeats: List<LobbySeat> = emptyList(),
    val settings: DowGameSettings = DowGameSettings(
        includedSets = listOf(DowSet.BASE.name, DowSet.LONG_NIGHT.name, DowSet.WARRING_COLONIES.name),
        modules = listOf(DowModule.RAXXON.name, DowModule.IMPROVEMENTS.name, DowModule.BANDITS.name, DowModule.RANDOM_ITEMS.name),
        variants = listOf(DowVariant.BETRAYAL.name),
        crossroadsEnabled = true,
    ),
    val selectedBotDifficulty: DowBotDifficulty = DowBotDifficulty.MEDIUM,
    val gameState: DowGameState? = null,
    val viewingPlayerId: String = "",
    val privacyCurtainForPlayerId: String? = null,
    val bannerMessage: String? = null,
    val nearbyRoster: List<LobbySeat> = emptyList(),
    val nearbyVoiceChatEnabled: Boolean = true,
    val activeOnlineRoomCode: String? = null,
    val activeOnlineHostUid: String? = null,
    val selectedSurvivorId: String? = null,
    val selectedLocationId: String? = null,
    val selectedDieIndex: Int = -1,
    val selectedCardIds: List<String> = emptyList(),
    val isBotThinking: Boolean = false,
    val animationsEnabled: Boolean = true,
    val activeBotBeat: DowBotActionBeat? = null,
    val colonyPhaseSequence: DowColonyPhaseSequence? = null,
    val manualExileDialogOpen: Boolean = false,
    val colonyReport: DowColonyReport? = null,
    val starvationPenaltyReport: DowColonyReport? = null,
    val crisisBoardOverlayRound: Int? = null,
    val moraleTargetedExilePrompt: DowMoraleTargetAlert? = null,
    val lastExileVerdict: DowExileVerdict? = null,
    val lastRolls: List<DowDiceRoll> = emptyList(),
    val searchReveal: List<String> = emptyList(),
    val savedLocalMatch: SavedLocalMatchSummary? = null,
    val preparationStageEnabled: Boolean = false,
    val activePreparation: GamePreparationState? = null,
    val isStartingOnlineMatch: Boolean = false,
)

class DowSessionViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferencesStore(application)
    private val matchStore = ActiveMatchPersistenceStore(application)
    val nearbyManager = NearbyConnectionsManager.shared(application)
    private var cachedFirestoreRepo: FirestoreOnlineRepository? = null
    private var sharedSoundManager: GuildSoundManager? = null
    private var settingsJob: Job? = null

    private val _uiState = MutableStateFlow(
        DowUiState(
            passAndPlaySeats = listOf(
                LobbySeat("dow_local", "Survivor", 0, host = true, avatarId = 0),
                LobbySeat("dow_local_bot1", "Winter Bot", 1, avatarId = 7, isBot = true, botDifficulty = DowBotDifficulty.MEDIUM.name),
                LobbySeat("dow_local_bot2", "Quiet Bot", 2, avatarId = 11, isBot = true, botDifficulty = DowBotDifficulty.MEDIUM.name),
            ),
        ),
    )
    val uiState: StateFlow<DowUiState> = _uiState.asStateFlow()

    val nearbyState: StateFlow<com.example.core.multiplayer.nearby.NearbyConnectionUiState> =
        nearbyManager.state

    private val _missionEvents = MutableSharedFlow<DowMissionEvent>(extraBufferCapacity = 32)
    val missionEvents: SharedFlow<DowMissionEvent> = _missionEvents.asSharedFlow()

    private val _matchCompletions = MutableSharedFlow<DowMatchCompletionSummary>(extraBufferCapacity = 8)
    val matchCompletions: SharedFlow<DowMatchCompletionSummary> = _matchCompletions.asSharedFlow()

    private var botTurnJob: Job? = null
    private var botBeatJob: Job? = null
    private var nearbyWatchdogJob: Job? = null
    private var onlineActionsJob: Job? = null
    private var onlineHeartbeatJob: Job? = null
    private var onlineWatchdogJob: Job? = null
    private var latestOnlineRoom: OnlineRoomSummary? = null
    private val onlineMemberLastSeenMs = mutableMapOf<String, Long>()
    private val processedOnlineActionIds = mutableSetOf<String>()
    private val recordedCompletedSessionIds = mutableSetOf<String>()
    private val isStartingOnlineMatch = AtomicBoolean(false)
    private var nearbyEndpointToPlayerId: MutableMap<String, String> = mutableMapOf()
    private var nearbyRawSeats: MutableList<LobbySeat> = mutableListOf()

    private fun getFirestoreRepo(): FirestoreOnlineRepository? {
        return cachedFirestoreRepo ?: runCatching { FirestoreOnlineRepository(getApplication()) }
            .onSuccess { cachedFirestoreRepo = it }
            .getOrNull()
    }

    private fun currentOnlineUser() = runCatching { Firebase.auth.currentUser }.getOrNull()

    init {
        viewModelScope.launch {
            val persistentId = prefs.getOrCreateDevicePlayerId()
            val saved = matchStore.loadLocalMatchSummary(GameCatalog.DEAD_OF_WINTER_ID)
            val animationsPref = prefs.dowAnimationsEnabled.first()
            _uiState.update { state ->
                val displayName = prefs.displayName.first().ifBlank { "Survivor" }
                val avatarId = prefs.avatarId.first()
                state.copy(
                    localPlayerId = persistentId,
                    localDisplayName = displayName,
                    localAvatarId = avatarId,
                    animationsEnabled = animationsPref,
                    savedLocalMatch = saved,
                    passAndPlaySeats = state.passAndPlaySeats.mapIndexed { index, seat ->
                        if (index == 0 && !seat.isBot) {
                            seat.copy(id = persistentId, name = displayName, avatarId = avatarId)
                        } else seat
                    }.ifEmpty {
                        listOf(
                            LobbySeat(persistentId, displayName, 0, host = true, avatarId = avatarId),
                            LobbySeat("${persistentId}_bot1", "Winter Bot", 1, avatarId = 7, isBot = true, botDifficulty = DowBotDifficulty.MEDIUM.name),
                            LobbySeat("${persistentId}_bot2", "Quiet Bot", 2, avatarId = 11, isBot = true, botDifficulty = DowBotDifficulty.MEDIUM.name),
                        )
                    },
                )
            }
        }
        observeNearbyPackets()
        observeNearbyDisconnects()
    }

    fun attachSoundManager(manager: GuildSoundManager) {
        sharedSoundManager = manager
    }

    fun syncLocalProfile(displayName: String, avatarId: Int) {
        _uiState.update { state ->
            val seats = state.passAndPlaySeats.mapIndexed { index, seat ->
                if (index == 0 && !seat.isBot) seat.copy(name = displayName, avatarId = avatarId) else seat
            }
            state.copy(localDisplayName = displayName, localAvatarId = avatarId, passAndPlaySeats = seats)
        }
    }

    fun dismissBanner() = _uiState.update { it.copy(bannerMessage = null) }

    fun showBanner(message: String) = _uiState.update { it.copy(bannerMessage = message) }

    // -----------------------------------------------------------------------
    // Settings and seating
    // -----------------------------------------------------------------------

    fun setScenario(scenarioId: String?) = _uiState.update { state ->
        state.copy(settings = state.settings.copy(scenarioId = scenarioId))
    }

    fun setBotDifficulty(difficulty: DowBotDifficulty) = _uiState.update { state ->
        state.copy(
            selectedBotDifficulty = difficulty,
            settings = state.settings.copy(defaultBotDifficulty = difficulty.name),
            passAndPlaySeats = state.passAndPlaySeats.map {
                if (it.isBot) it.copy(botDifficulty = difficulty.name) else it
            },
        )
    }

    fun toggleSet(set: DowSet) = _uiState.update { state ->
        val included = state.settings.includedSets.toMutableList()
        if (set.name in included) {
            if (included.size > 1) included.remove(set.name)
        } else {
            included.add(set.name)
        }
        state.copy(settings = state.settings.copy(includedSets = included))
    }

    fun toggleModule(module: DowModule) = _uiState.update { state ->
        val modules = state.settings.modules.toMutableList()
        if (module.name in modules) modules.remove(module.name) else modules.add(module.name)
        state.copy(settings = state.settings.copy(modules = modules))
    }

    fun toggleVariant(variant: DowVariant) = _uiState.update { state ->
        val variants = state.settings.variants.toMutableList()
        when (variant) {
            DowVariant.COOP -> {
                variants.remove(DowVariant.BETRAYAL.name)
                variants.remove(DowVariant.PRISONERS_DILEMMA.name)
                if (variant.name in variants) variants.remove(variant.name) else variants.add(variant.name)
            }
            DowVariant.BETRAYAL -> {
                variants.remove(DowVariant.COOP.name)
                variants.remove(DowVariant.PRISONERS_DILEMMA.name)
                if (variant.name in variants) variants.remove(variant.name) else variants.add(variant.name)
            }
            DowVariant.PRISONERS_DILEMMA -> {
                variants.remove(DowVariant.COOP.name)
                variants.remove(DowVariant.BETRAYAL.name)
                if (variant.name in variants) variants.remove(variant.name) else variants.add(variant.name)
            }
            else -> if (variant.name in variants) variants.remove(variant.name) else variants.add(variant.name)
        }
        state.copy(settings = state.settings.copy(variants = variants))
    }

    fun setCrossroadsEnabled(enabled: Boolean) = _uiState.update { state ->
        state.copy(settings = state.settings.copy(crossroadsEnabled = enabled))
    }

    fun setMatureContentEnabled(enabled: Boolean) = _uiState.update { state ->
        state.copy(settings = state.settings.copy(matureContentEnabled = enabled))
    }

    fun setBetrayalGuaranteed(enabled: Boolean) = _uiState.update { state ->
        state.copy(settings = state.settings.copy(betrayalGuaranteed = enabled))
    }

    fun updatePassAndPlaySeatName(seatId: String, name: String) = _uiState.update { state ->
        state.copy(passAndPlaySeats = state.passAndPlaySeats.map { if (it.id == seatId) it.copy(name = name) else it })
    }

    fun updatePassAndPlaySeatAvatar(seatId: String, avatarId: Int) = _uiState.update { state ->
        state.copy(passAndPlaySeats = state.passAndPlaySeats.map { if (it.id == seatId) it.copy(avatarId = avatarId) else it })
    }

    fun cyclePassAndPlaySeatColor(seatId: String) = _uiState.update { state ->
        state.copy(passAndPlaySeats = state.passAndPlaySeats.map {
            if (it.id == seatId) it.copy(colorIndex = (it.colorIndex + 1) % 5) else it
        })
    }

    fun togglePassAndPlaySeatBot(seatId: String) = _uiState.update { state ->
        state.copy(passAndPlaySeats = state.passAndPlaySeats.map {
            if (it.id == seatId) it.copy(
                isBot = !it.isBot,
                botDifficulty = if (!it.isBot) state.selectedBotDifficulty.name else null,
            ) else it
        })
    }

    fun cyclePassAndPlaySeatBotDifficulty(seatId: String) = _uiState.update { state ->
        state.copy(passAndPlaySeats = state.passAndPlaySeats.map { seat ->
            if (seat.id != seatId || !seat.isBot) seat else {
                val current = DowBotDifficulty.fromNameSafe(seat.botDifficulty)
                val next = DowBotDifficulty.entries[(current.ordinal + 1) % DowBotDifficulty.entries.size]
                seat.copy(botDifficulty = next.name)
            }
        })
    }

    fun addPassAndPlaySeat() = _uiState.update { state ->
        if (state.passAndPlaySeats.size >= 5) state else {
            val used = state.passAndPlaySeats.map { it.colorIndex }.toSet()
            val color = (0..4).firstOrNull { it !in used } ?: state.passAndPlaySeats.size
            state.copy(
                passAndPlaySeats = state.passAndPlaySeats + LobbySeat(
                    id = "${state.localPlayerId}_seat${state.passAndPlaySeats.size}",
                    name = "Survivor ${state.passAndPlaySeats.size + 1}",
                    colorIndex = color,
                    avatarId = (state.passAndPlaySeats.size * 7) % 30,
                    isBot = true,
                    botDifficulty = state.selectedBotDifficulty.name,
                ),
            )
        }
    }

    fun removePassAndPlaySeat(seatId: String) = _uiState.update { state ->
        if (state.passAndPlaySeats.size <= 2) state else state.copy(
            passAndPlaySeats = state.passAndPlaySeats.filterNot { it.id == seatId },
        )
    }

    fun setPreparationStageEnabled(enabled: Boolean) = _uiState.update { it.copy(preparationStageEnabled = enabled) }

    fun rollPreparationDie(seatId: String) {
        val prep = _uiState.value.activePreparation ?: return
        val result = GamePreparationEngine.rollDie(prep, seatId)
        result.getOrNull()?.let { _uiState.update { state -> state.copy(activePreparation = it) } }
        maybeAdvancePreparationBots()
    }

    fun rollAllPendingPreparationDice() {
        var prep = _uiState.value.activePreparation ?: return
        prep.seats.filter { prep.canSeatRoll(it.seatId) }.forEach { seat ->
            prep = GamePreparationEngine.rollDie(prep, seat.seatId).getOrDefault(prep)
        }
        _uiState.update { it.copy(activePreparation = prep) }
        maybeAdvancePreparationBots()
    }

    fun pickPreparationColor(seatId: String, colorIndex: Int) {
        val prep = _uiState.value.activePreparation ?: return
        GamePreparationEngine.pickColor(prep, seatId, colorIndex).getOrNull()?.let {
            _uiState.update { state -> state.copy(activePreparation = it) }
        }
        maybeAdvancePreparationBots()
    }

    private fun maybeAdvancePreparationBots() {
        val prep = _uiState.value.activePreparation ?: return
        val advanced = GamePreparationEngine.autoAdvanceBots(prep)
        if (advanced != prep) _uiState.update { it.copy(activePreparation = advanced) }
    }

    fun cancelPreparation() = _uiState.update { it.copy(activePreparation = null) }

    fun launchPreparedMatch() {
        val prep = _uiState.value.activePreparation ?: return
        if (prep.phaseEnum() != PreparationPhase.ORDER_REVEAL) return
        val seats = GamePreparationEngine.buildFinalOrderedSeats(prep)
        _uiState.update { it.copy(activePreparation = null) }
        startPassAndPlayMatch(overrideSeats = seats)
    }

    // -----------------------------------------------------------------------
    // Match start
    // -----------------------------------------------------------------------

    fun startPassAndPlayMatch(overrideSeats: List<LobbySeat>? = null) {
        val state = _uiState.value
        var seats = overrideSeats ?: state.passAndPlaySeats
        if (seats.size < 2) {
            showBanner("Dead of Winter needs at least 2 players.")
            return
        }
        seats = PlayerNameUtils.deduplicateNames(
            items = seats.take(5),
            nameSelector = { it.name },
            fallbackPrefix = "Survivor",
            updater = { seat, name -> seat.copy(name = name) },
        )
        if (seats.none { !it.isBot }) {
            showBanner("At least one human player is required.")
            return
        }
        if (state.preparationStageEnabled && overrideSeats == null) {
            val prep = GamePreparationEngine.createPreparation(
                gameId = GameCatalog.DEAD_OF_WINTER_ID,
                mode = GameMode.PASS_AND_PLAY.name,
                seats = seats,
            )
            _uiState.update { it.copy(activePreparation = GamePreparationEngine.autoAdvanceBots(prep)) }
            return
        }
        val matchSettings = state.settings.copy(
            scenarioId = state.settings.scenarioId ?: DowContent.scenariosFor(state.settings).randomOrNull()?.id,
            defaultBotDifficulty = state.selectedBotDifficulty.name,
        )
        val match = DowEngine.createNewMatch(
            seats = seats,
            mode = GameMode.PASS_AND_PLAY,
            settings = matchSettings,
            defaultBotDifficulty = state.selectedBotDifficulty,
            sessionId = "dow_${UUID.randomUUID().toString().take(8)}",
        )
        val viewer = firstHumanViewer(match)
        val activeHuman = match.activePlayer()?.takeIf { !it.isBot }
        _uiState.update {
            it.copy(
                gameState = match,
                viewingPlayerId = viewer,
                privacyCurtainForPlayerId = if (match.players.count { p -> !p.isBot } > 1 && activeHuman != null && activeHuman.id != viewer) activeHuman.id else null,
                bannerMessage = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                selectedSurvivorId = null,
                selectedLocationId = null,
                selectedDieIndex = -1,
                selectedCardIds = emptyList(),
                colonyReport = null,
                colonyPhaseSequence = null,
                activeBotBeat = null,
                manualExileDialogOpen = false,
                crisisBoardOverlayRound = if (match.currentCrisisId != null) match.round else null,
                moraleTargetedExilePrompt = null,
                lastExileVerdict = null,
                searchReveal = emptyList(),
                isBotThinking = false,
            )
        }
        syncLocalPersistence(match, viewer)
        playSfx(BoardSfx.DRAW_TILES)
        maybeScheduleBotTurn()
    }

    fun restartLocalMatch() {
        discardSavedLocalMatch()
        startPassAndPlayMatch()
    }

    private fun firstHumanViewer(match: DowGameState): String {
        val active = match.activePlayer()
        if (active != null && !active.isBot) return active.id
        return match.players.firstOrNull { !it.isBot }?.id ?: match.players.firstOrNull()?.id.orEmpty()
    }

    // -----------------------------------------------------------------------
    // UI selection
    // -----------------------------------------------------------------------

    fun selectSurvivor(survivorId: String?) = _uiState.update { it.copy(selectedSurvivorId = survivorId) }
    fun selectLocation(locationId: String?) = _uiState.update { it.copy(selectedLocationId = locationId) }
    fun selectDie(index: Int) = _uiState.update { it.copy(selectedDieIndex = index) }
    fun toggleCardSelection(itemId: String) = _uiState.update { state ->
        val cards = state.selectedCardIds.toMutableList()
        if (itemId in cards) cards.remove(itemId) else cards.add(itemId)
        state.copy(selectedCardIds = cards)
    }
    fun clearCardSelection() = _uiState.update { it.copy(selectedCardIds = emptyList()) }
    fun clearSelection() = _uiState.update { it.copy(selectedSurvivorId = null, selectedLocationId = null, selectedDieIndex = -1, selectedCardIds = emptyList()) }

    fun setAnimationsEnabled(enabled: Boolean) {
        if (!enabled) {
            botBeatJob?.cancel()
        }
        _uiState.update { state ->
            val convertedReport = if (!enabled && state.colonyPhaseSequence != null) {
                state.colonyPhaseSequence.report
            } else {
                state.colonyReport
            }
            state.copy(
                animationsEnabled = enabled,
                activeBotBeat = if (enabled) state.activeBotBeat else null,
                colonyPhaseSequence = if (enabled) state.colonyPhaseSequence else null,
                colonyReport = convertedReport,
            )
        }
        viewModelScope.launch {
            prefs.saveDowAnimationsEnabled(enabled)
        }
        maybeScheduleBotTurn()
    }

    fun skipActiveBotBeat() {
        botBeatJob?.cancel()
        _uiState.update { it.copy(activeBotBeat = null) }
        maybeScheduleBotTurn()
    }

    fun advanceColonyPhaseStep() {
        val currentSeq = _uiState.value.colonyPhaseSequence ?: return
        val nextSeq = currentSeq.advanceOrNull()
        _uiState.update {
            it.copy(
                colonyPhaseSequence = nextSeq,
                colonyReport = null,
                starvationPenaltyReport = null,
            )
        }
        if (nextSeq == null) {
            maybeScheduleBotTurn()
        }
    }

    fun skipColonyPhaseSequence() {
        _uiState.update {
            it.copy(
                colonyPhaseSequence = null,
                colonyReport = null,
                starvationPenaltyReport = null,
            )
        }
        maybeScheduleBotTurn()
    }

    fun setManualExileOverlayOpen(open: Boolean) {
        _uiState.update { it.copy(manualExileDialogOpen = open) }
        if (open) {
            botTurnJob?.cancel()
            _uiState.update { it.copy(isBotThinking = false) }
        } else {
            maybeScheduleBotTurn()
        }
    }

    fun revealPrivacyCurtain() {
        _uiState.update { state ->
            state.copy(
                viewingPlayerId = state.privacyCurtainForPlayerId ?: state.viewingPlayerId,
                privacyCurtainForPlayerId = null,
            )
        }
        maybeScheduleBotTurn()
    }

    fun dismissColonyReport() {
        _uiState.update { it.copy(colonyReport = null, colonyPhaseSequence = null, starvationPenaltyReport = null) }
        maybeScheduleBotTurn()
    }

    fun dismissStarvationPenalty() {
        _uiState.update { it.copy(starvationPenaltyReport = null) }
        maybeScheduleBotTurn()
    }

    fun dismissCrisisBoardOverlay() {
        _uiState.update { it.copy(crisisBoardOverlayRound = null) }
        maybeScheduleBotTurn()
    }

    fun dismissMoraleExilePrompt() {
        _uiState.update { it.copy(moraleTargetedExilePrompt = null) }
        maybeScheduleBotTurn()
    }

    fun dismissExileVerdict() {
        _uiState.update { it.copy(lastExileVerdict = null) }
        maybeScheduleBotTurn()
    }

    fun dismissSearchReveal() = _uiState.update { it.copy(searchReveal = emptyList()) }

    // -----------------------------------------------------------------------
    // Action dispatch
    // -----------------------------------------------------------------------

    fun moveSelected(destinationId: String, fuelItemId: String? = null) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.MOVE,
            survivorId = _uiState.value.selectedSurvivorId,
            destinationId = destinationId,
            itemId = fuelItemId,
        ),
    )

    fun attackZombie() = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.ATTACK_ZOMBIE,
            survivorId = _uiState.value.selectedSurvivorId,
            dieIndex = _uiState.value.selectedDieIndex,
        ),
    )

    fun attackSurvivor(targetPlayerId: String, targetSurvivorId: String) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.ATTACK_SURVIVOR,
            survivorId = _uiState.value.selectedSurvivorId,
            targetPlayerId = targetPlayerId,
            targetSurvivorId = targetSurvivorId,
            dieIndex = _uiState.value.selectedDieIndex,
        ),
    )

    fun attackBandit() = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.ATTACK_BANDIT,
            survivorId = _uiState.value.selectedSurvivorId,
            dieIndex = _uiState.value.selectedDieIndex,
        ),
    )

    fun search(noise: Int = 0) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.SEARCH,
            survivorId = _uiState.value.selectedSurvivorId,
            dieIndex = _uiState.value.selectedDieIndex,
            noise = noise,
        ),
    )

    fun searchWithSurvivor(survivorId: String, noise: Int = 0) {
        _uiState.update { it.copy(selectedSurvivorId = survivorId) }
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.SEARCH,
                survivorId = survivorId,
                dieIndex = _uiState.value.selectedDieIndex,
                noise = noise,
            ),
        )
    }

    fun resolveSearch(keepIndex: Int) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.RESOLVE_SEARCH,
            keepIndex = keepIndex,
        ),
    )

    fun drawScavengerGear(survivorId: String? = _uiState.value.selectedSurvivorId) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.DRAW_SCAVENGER_GEAR,
            survivorId = survivorId,
            dieIndex = _uiState.value.selectedDieIndex,
        ),
    )

    fun resolveScavengerGear(keepIndex: Int, equipImmediately: Boolean = false) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.RESOLVE_SCAVENGER_GEAR,
            keepIndex = keepIndex,
            equipImmediately = equipImmediately,
        ),
    )

    fun barricade(entranceIndex: Int = -1) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.BARRICADE,
            survivorId = _uiState.value.selectedSurvivorId,
            dieIndex = _uiState.value.selectedDieIndex,
            entranceIndex = entranceIndex,
        ),
    )

    fun cleanWaste() = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.CLEAN_WASTE,
            survivorId = _uiState.value.selectedSurvivorId,
            dieIndex = _uiState.value.selectedDieIndex,
        ),
    )

    fun attract(sourceLocationId: String) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.ATTRACT,
            survivorId = _uiState.value.selectedSurvivorId,
            locationId = sourceLocationId,
            dieIndex = _uiState.value.selectedDieIndex,
        ),
    )

    fun playItem(itemId: String, targetSurvivorId: String? = null, locationId: String? = null) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.PLAY_ITEM,
            itemId = itemId,
            targetSurvivorId = targetSurvivorId,
            locationId = locationId,
        ),
    )

    fun addSelectedCardsToCrisis() = addCardsToCrisis(_uiState.value.selectedCardIds)

    fun addCardsToCrisis(cardIds: List<String>) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.ADD_TO_CRISIS,
            cardIds = cardIds,
        ),
    )

    fun spendFood(amount: Int, dieIndex: Int) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.SPEND_FOOD,
            amount = amount,
            dieIndex = dieIndex,
        ),
    )

    fun useAbility(survivorId: String) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.USE_ABILITY,
            survivorId = survivorId,
            dieIndex = _uiState.value.selectedDieIndex,
        ),
    )

    fun handOff(fromSurvivorId: String, toSurvivorId: String, itemId: String) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.HAND_OFF,
            survivorId = fromSurvivorId,
            targetSurvivorId = toSurvivorId,
            itemId = itemId,
        ),
    )

    fun voteToExile(targetPlayerId: String, reason: String? = null) {
        _uiState.update { it.copy(moraleTargetedExilePrompt = null, lastExileVerdict = null) }
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.VOTE_TO_EXILE,
                targetPlayerId = targetPlayerId,
                exileReason = reason,
            ),
        )
    }

    fun castExileVote(voteYes: Boolean) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.CAST_EXILE_VOTE,
            voteYes = voteYes,
        ),
    )

    fun resolveCrossroads(optionIndex: Int) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.RESOLVE_CROSSROADS,
            optionIndex = optionIndex,
            survivorId = _uiState.value.selectedSurvivorId,
        ),
    )

    fun drawPanicCard() = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.DRAW_PANIC_CARD,
        ),
    )

    fun resolvePanic(optionIndex: Int) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.RESOLVE_PANIC,
            optionIndex = optionIndex,
        ),
    )

    fun toggleSurvivorRest(survivorId: String) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.TOGGLE_REST,
            survivorId = survivorId,
        ),
    )

    /**
     * Interactive Crossroads Deck Drawer trigger: draws a fresh watch card when none is armed
     * and evaluates live tabletop criteria, opening the parchment Crossroads Event Modal if met.
     */
    fun drawOrEvaluateCrossroadsWatch() {
        val state = _uiState.value
        val match = state.gameState ?: return
        if (!isAuthoritative()) {
            showBanner("Only the table host can draw a new Crossroads watch card.")
            return
        }
        val outcome = DowEngine.drawOrEvaluateCrossroadsWatch(
            state = match,
            selectedSurvivorId = state.selectedSurvivorId,
        )
        commitOutcome(
            outcome = outcome,
            broadcastNearby = match.modeEnum() == GameMode.NEARBY_LOCAL,
            onlineRoomCode = latestOnlineRoom?.roomCode,
        )
    }

    fun buildImprovement() = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.BUILD_IMPROVEMENT,
            survivorId = _uiState.value.selectedSurvivorId,
            dieIndex = _uiState.value.selectedDieIndex,
        ),
    )

    fun containRaxxon() = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.CONTAIN_RAXXON,
            survivorId = _uiState.value.selectedSurvivorId,
            dieIndex = _uiState.value.selectedDieIndex,
        ),
    )

    fun endTurn() = sendLocalAction(
        DowAction(senderId = localActorId(), actionType = DowActionTypes.END_TURN),
    )

    fun resolveColonyPhase() = sendLocalAction(
        DowAction(senderId = localActorId(), actionType = DowActionTypes.RESOLVE_COLONY_PHASE),
    )

    /**
     * Answers a pending bite spread. The engine auto-resolves chains during normal play, but a
     * decoded or future state may pause on `pendingBite`; without this dispatcher the match would
     * reject every other action and soft-lock.
     */
    fun chooseBiteSpread(choice: DowBiteChoice) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.CHOOSE_BITE_SPREAD,
            biteChoice = choice.name,
        ),
    )

    private fun localActorId(): String {
        val state = _uiState.value
        return when (state.gameState?.modeEnum()) {
            GameMode.ONLINE -> currentOnlineUser()?.uid ?: state.localPlayerId
            GameMode.NEARBY_LOCAL -> if (nearbyState.value.role == NearbyRole.HOST) {
                state.localPlayerId
            } else {
                state.viewingPlayerId.ifBlank { state.localPlayerId }
            }
            else -> state.viewingPlayerId.ifBlank { state.localPlayerId }
        }
    }

    private fun sendLocalAction(action: DowAction) {
        val state = _uiState.value
        val match = state.gameState ?: return
        when (match.modeEnum()) {
            GameMode.PASS_AND_PLAY -> {
                val outcome = DowEngine.applyAction(match, action)
                commitOutcome(outcome, broadcastNearby = false, onlineRoomCode = null)
            }
            GameMode.NEARBY_LOCAL -> {
                if (nearbyState.value.role == NearbyRole.HOST) {
                    val outcome = DowEngine.applyAction(match, action.copy(senderId = action.senderId.ifBlank { state.localPlayerId }))
                    commitOutcome(outcome, broadcastNearby = true, onlineRoomCode = null)
                } else {
                    nearbyManager.sendDowActionToHost(DowStateCodec.actionToJson(action.copy(senderId = action.senderId.ifBlank { state.viewingPlayerId })))
                }
            }
            GameMode.ONLINE -> {
                val room = latestOnlineRoom
                if (room == null) return
                val uid = currentOnlineUser()?.uid ?: return
                if (room.hostUid == uid) {
                    val outcome = DowEngine.applyAction(match, action.copy(senderId = uid))
                    commitOutcome(outcome, broadcastNearby = false, onlineRoomCode = room.roomCode)
                } else {
                    viewModelScope.launch {
                        getFirestoreRepo()?.submitRawRoomAction(
                            room = room,
                            actionType = action.actionType,
                            payloadMap = DowStateCodec.encodeActionPayload(action.copy(senderId = uid)),
                        )?.onFailure { error ->
                            _uiState.update { it.copy(bannerMessage = error.message ?: "Could not send action.") }
                        }
                    }
                }
            }
        }
    }

    private fun commitOutcome(
        outcome: DowActionOutcome,
        broadcastNearby: Boolean,
        onlineRoomCode: String?,
        sourceAction: DowAction? = null,
    ) {
        if (!outcome.accepted) {
            _uiState.update { it.copy(bannerMessage = outcome.errorMessage ?: "That action is not allowed.") }
            return
        }
        val previous = _uiState.value.gameState
        val animationsEnabled = _uiState.value.animationsEnabled
        var next = outcome.state
        if (previous != null && next.sessionId == previous.sessionId) {
            next = next.copy(revision = previous.revision + 1)
        }
        var viewer = resolveViewer(next, previous)
        var curtain = buildCurtain(next, previous, viewer)
        val humanCount = next.players.count { !it.isBot }
        if (next.modeEnum() == GameMode.PASS_AND_PLAY) {
            val pending = next.pendingExile
            if (pending != null) {
                val waitingHuman = pending.waitingFor.firstOrNull { id -> next.playerById(id)?.isBot == false }
                if (waitingHuman != null) {
                    viewer = waitingHuman
                    // Only show a pass-the-device curtain when multiple humans share the device.
                    curtain = if (humanCount > 1) waitingHuman else null
                }
            } else if (previous?.pendingExile != null) {
                val active = next.activePlayer()
                if (active != null && !active.isBot) {
                    viewer = active.id
                    curtain = if (humanCount > 1 && active.id != _uiState.value.viewingPlayerId) active.id else null
                }
            }
        }
        val newRoundCrisisRevealed = next.currentCrisisId != null && !next.isOver() &&
            (previous == null || next.round > previous.round || next.currentCrisisId != previous.currentCrisisId)
        val moraleAlert = DowColonyFlowEngine.detectMoraleTargetAlert(previous, next, viewer)

        val incomingColonyReport = outcome.colonyReport?.takeIf { !next.isOver() }
        val nextColonySequence = if (incomingColonyReport != null && animationsEnabled) {
            DowColonyPhaseSequence(
                id = System.nanoTime(),
                report = incomingColonyReport,
                step = DowColonyPhaseStep.FOOD,
            )
        } else {
            null
        }
        val nextCompactColonyReport = if (incomingColonyReport != null && !animationsEnabled) {
            incomingColonyReport
        } else {
            null
        }

        // Extract animated bot beat when animations are ON and no blocking Exile/Colony overlay takes precedence
        val nextBotBeat = if (
            animationsEnabled &&
            previous != null &&
            sourceAction != null &&
            !next.isOver() &&
            incomingColonyReport == null &&
            next.pendingExile == null &&
            outcome.exileVerdict == null
        ) {
            DowPacingDirector.extractBotActionBeat(previous, sourceAction, outcome)
        } else {
            null
        }

        if (nextBotBeat != null) {
            botBeatJob?.cancel()
        }

        _uiState.update {
            it.copy(
                gameState = next,
                viewingPlayerId = viewer,
                privacyCurtainForPlayerId = curtain,
                bannerMessage = null,
                selectedDieIndex = -1,
                selectedCardIds = emptyList(),
                lastRolls = outcome.rolls,
                searchReveal = outcome.searchCards,
                activeBotBeat = nextBotBeat,
                colonyPhaseSequence = nextColonySequence ?: if (next.isOver()) null else it.colonyPhaseSequence,
                colonyReport = nextCompactColonyReport ?: if (next.isOver() || nextColonySequence != null) null else it.colonyReport,
                starvationPenaltyReport = null,
                crisisBoardOverlayRound = when {
                    next.isOver() -> null
                    newRoundCrisisRevealed -> next.round
                    else -> it.crisisBoardOverlayRound
                },
                moraleTargetedExilePrompt = when {
                    next.isOver() || next.pendingExile != null || outcome.exileVerdict != null -> null
                    moraleAlert != null -> moraleAlert
                    else -> it.moraleTargetedExilePrompt
                },
                lastExileVerdict = when {
                    next.isOver() -> null
                    outcome.exileVerdict != null -> outcome.exileVerdict
                    next.pendingExile != null -> null
                    else -> it.lastExileVerdict
                },
                isBotThinking = false,
                selectedSurvivorId = it.selectedSurvivorId?.takeIf { id -> next.players.any { p -> p.survivors.any { s -> s.instanceId == id } } },
            )
        }
        outcome.rolls.forEach { roll ->
            if (roll.face == DowExposureFace.BITTEN.name) playSfx(BoardSfx.TRADE_REJECTED)
            else playSfx(BoardSfx.DICE_ROLL)
        }
        if (outcome.gameEnded || next.isOver()) {
            botBeatJob?.cancel()
            playSfx(BoardSfx.MILESTONE_FANFARE)
            maybeEmitCompletion(next)
        }
        syncLocalPersistence(next, viewer)
        if (broadcastNearby && nearbyState.value.role == NearbyRole.HOST) {
            nearbyManager.broadcastDowState(DowStateCodec.stateToJson(next), _uiState.value.nearbyVoiceChatEnabled)
        }
        if (onlineRoomCode != null && latestOnlineRoom?.hostUid == currentOnlineUser()?.uid) {
            viewModelScope.launch {
                getFirestoreRepo()?.publishHostRawBoardState(
                    roomCode = onlineRoomCode,
                    status = if (next.isOver()) "FINISHED" else "IN_PROGRESS",
                    turnNumber = next.round,
                    phase = next.phase,
                    revision = next.revision,
                    boardMap = DowStateCodec.encodeStateToFirestoreMap(next),
                )
            }
        }
        if (nextBotBeat != null) {
            botBeatJob = viewModelScope.launch {
                delay(nextBotBeat.durationMs)
                _uiState.update { current ->
                    if (current.activeBotBeat?.id != nextBotBeat.id) current
                    else current.copy(activeBotBeat = null)
                }
                maybeScheduleBotTurn()
            }
        } else {
            maybeScheduleBotTurn()
        }
    }

    private fun resolveViewer(next: DowGameState, previous: DowGameState?): String {
        val state = _uiState.value
        return when (next.modeEnum()) {
            GameMode.PASS_AND_PLAY -> {
                val active = next.activePlayer()
                val previousActive = previous?.activePlayer()
                when {
                    active == null -> state.viewingPlayerId
                    // During a bot turn in a multi-human hotseat, hide every human's secret hand.
                    active.isBot -> if (next.players.count { p -> !p.isBot } > 1) active.id
                        else state.viewingPlayerId.ifBlank { firstHumanViewer(next) }
                    previousActive == null || previousActive.id != active.id -> state.viewingPlayerId.ifBlank { active.id }
                    else -> state.viewingPlayerId
                }
            }
            GameMode.ONLINE -> currentOnlineUser()?.uid ?: state.viewingPlayerId
            GameMode.NEARBY_LOCAL -> if (nearbyState.value.role == NearbyRole.HOST) state.localPlayerId else state.viewingPlayerId
        }
    }

    private fun buildCurtain(next: DowGameState, previous: DowGameState?, viewer: String): String? {
        if (next.modeEnum() != GameMode.PASS_AND_PLAY) return null
        val humans = next.players.filter { !it.isBot }
        if (humans.size <= 1) return null
        val active = next.activePlayer() ?: return null
        if (active.isBot) return null
        if (previous?.activePlayer()?.id == active.id) return null
        return if (active.id != viewer) active.id else null
    }

    // -----------------------------------------------------------------------
    // Bots
    // -----------------------------------------------------------------------

    private fun isAuthoritative(): Boolean = when (_uiState.value.gameState?.modeEnum()) {
        GameMode.PASS_AND_PLAY -> true
        GameMode.NEARBY_LOCAL -> nearbyState.value.role == NearbyRole.HOST
        GameMode.ONLINE -> {
            val uid = currentOnlineUser()?.uid
            uid != null && latestOnlineRoom?.hostUid == uid
        }
        null -> false
    }

    fun kickPlayerAndReplaceWithBot(playerId: String) {
        if (!isAuthoritative()) return
        val state = _uiState.value.gameState ?: return
        val updated = DowEngine.replacePlayerWithBot(state, playerId, "HOST_KICKED")
        _uiState.update { it.copy(gameState = updated) }
        if (state.modeEnum() == GameMode.NEARBY_LOCAL) {
            nearbyManager.broadcastDowState(DowStateCodec.stateToJson(updated), _uiState.value.nearbyVoiceChatEnabled)
        }
        latestOnlineRoom?.let { room ->
            if (room.hostUid == currentOnlineUser()?.uid) {
                viewModelScope.launch {
                    getFirestoreRepo()?.publishHostRawBoardState(
                        roomCode = room.roomCode,
                        status = "IN_PROGRESS",
                        turnNumber = updated.round,
                        phase = updated.phase,
                        revision = updated.revision,
                        boardMap = DowStateCodec.encodeStateToFirestoreMap(updated),
                    )
                }
            }
        }
        maybeScheduleBotTurn()
    }

    fun maybeScheduleBotTurn() {
        botTurnJob?.cancel()
        val ui = _uiState.value
        val state = ui.gameState ?: return
        if (state.isOver() || !isAuthoritative()) return

        // Strict modal & animation pause gate: NEVER run bots behind open dialogs or while human must vote!
        val paused = DowPacingDirector.shouldPauseBotLoop(
            state = state,
            privacyCurtainOpen = ui.privacyCurtainForPlayerId != null,
            colonySequenceActive = ui.colonyPhaseSequence != null,
            colonyReportOpen = ui.colonyReport != null,
            starvationOverlayOpen = ui.starvationPenaltyReport != null,
            crisisOverlayOpen = ui.crisisBoardOverlayRound != null,
            moraleExilePromptOpen = ui.moraleTargetedExilePrompt != null,
            exileVerdictOpen = ui.lastExileVerdict != null,
            manualExileOverlayOpen = ui.manualExileDialogOpen,
            activeBotBeatPlaying = ui.activeBotBeat != null,
        )
        if (paused) {
            if (ui.isBotThinking) {
                _uiState.update { it.copy(isBotThinking = false) }
            }
            return
        }

        val pendingBitePlayer = state.pendingBite?.let { pending ->
            pending.waitingForPlayerId ?: pending.targetPlayerId
        }
        val pendingBiteBot = pendingBitePlayer != null && state.playerById(pendingBitePlayer)?.isBot == true
        val botCanVoteExileNow = DowPacingDirector.canBotCastExileVoteNow(state)
        val isColonyPhase = state.phaseEnum() == DowPhase.COLONY_PHASE

        val shouldRun = botCanVoteExileNow ||
            pendingBiteBot ||
            isColonyPhase ||
            (state.pendingExile == null && state.activePlayer()?.isBot == true)
        if (!shouldRun) {
            if (ui.isBotThinking) _uiState.update { it.copy(isBotThinking = false) }
            return
        }

        val waitMs = if (botCanVoteExileNow) {
            DowPacingDirector.botVoteDelayMs(ui.animationsEnabled)
        } else {
            DowPacingDirector.botTurnDelayMs(ui.animationsEnabled, isColonyPhase)
        }

        botTurnJob = viewModelScope.launch {
            _uiState.update { it.copy(isBotThinking = true) }
            delay(waitMs)
            val currentUi = _uiState.value
            val latest = currentUi.gameState ?: return@launch
            // Re-check pause gate after delay in case the player opened a dialog mid-wait
            if (DowPacingDirector.shouldPauseBotLoop(
                    state = latest,
                    privacyCurtainOpen = currentUi.privacyCurtainForPlayerId != null,
                    colonySequenceActive = currentUi.colonyPhaseSequence != null,
                    colonyReportOpen = currentUi.colonyReport != null,
                    starvationOverlayOpen = currentUi.starvationPenaltyReport != null,
                    crisisOverlayOpen = currentUi.crisisBoardOverlayRound != null,
                    moraleExilePromptOpen = currentUi.moraleTargetedExilePrompt != null,
                    exileVerdictOpen = currentUi.lastExileVerdict != null,
                    manualExileOverlayOpen = currentUi.manualExileDialogOpen,
                    activeBotBeatPlaying = currentUi.activeBotBeat != null,
                )
            ) {
                _uiState.update { it.copy(isBotThinking = false) }
                return@launch
            }
            val action = DowBotAi.chooseNextAction(latest) ?: return@launch
            val outcome = DowEngine.applyAction(latest, action)
            if (outcome.accepted) {
                commitOutcome(
                    outcome = outcome,
                    broadcastNearby = latest.modeEnum() == GameMode.NEARBY_LOCAL,
                    onlineRoomCode = latestOnlineRoom?.roomCode,
                    sourceAction = action,
                )
            } else {
                // Never deadlock on a malformed bot decision: end the turn / resolve the phase.
                val fallback = when {
                    latest.pendingBite != null -> {
                        val pending = latest.pendingBite
                        DowAction(
                            senderId = pending.waitingForPlayerId ?: pending.targetPlayerId,
                            actionType = DowActionTypes.CHOOSE_BITE_SPREAD,
                            biteChoice = DowBiteChoice.KILL.name,
                        )
                    }
                    latest.phaseEnum() == DowPhase.COLONY_PHASE -> DowAction(senderId = action.senderId, actionType = DowActionTypes.RESOLVE_COLONY_PHASE)
                    latest.activePlayer()?.isBot == true -> DowAction(senderId = latest.activePlayer()!!.id, actionType = DowActionTypes.END_TURN)
                    else -> null
                }
                if (fallback != null) {
                    val fallbackOutcome = DowEngine.applyAction(latest, fallback)
                    if (fallbackOutcome.accepted) {
                        commitOutcome(
                            outcome = fallbackOutcome,
                            broadcastNearby = latest.modeEnum() == GameMode.NEARBY_LOCAL,
                            onlineRoomCode = latestOnlineRoom?.roomCode,
                            sourceAction = fallback,
                        )
                    }
                }
            }
        }
    }

    // -----------------------------------------------------------------------
    // Nearby
    // -----------------------------------------------------------------------

    fun startNearbyHost() {
        viewModelScope.launch {
            val state = _uiState.value
            val id = prefs.getOrCreateDevicePlayerId()
            val uid = currentOnlineUser()?.uid
            nearbyRawSeats = mutableListOf(
                LobbySeat(id, state.localDisplayName, 0, host = true, avatarId = state.localAvatarId, onlineUid = uid),
            )
            nearbyEndpointToPlayerId.clear()
            _uiState.update { it.copy(localPlayerId = id, nearbyRoster = nearbyRawSeats.toList()) }
            nearbyManager.startHosting(
                hostDisplayName = state.localDisplayName,
                playerId = id,
                avatarId = state.localAvatarId,
                gameId = GameCatalog.DEAD_OF_WINTER_ID,
                onlineUid = uid,
            )
        }
    }

    fun startNearbyScan() {
        viewModelScope.launch {
            val state = _uiState.value
            val id = prefs.getOrCreateDevicePlayerId()
            val uid = currentOnlineUser()?.uid
            _uiState.update { it.copy(localPlayerId = id) }
            nearbyManager.startScanning(
                guestDisplayName = state.localDisplayName,
                playerId = id,
                avatarId = state.localAvatarId,
                gameId = GameCatalog.DEAD_OF_WINTER_ID,
                onlineUid = uid,
            )
        }
    }

    fun connectToNearbyTable(endpointId: String, tableName: String) {
        nearbyManager.connectToTable(endpointId, tableName)
    }

    fun stopNearbySession() {
        nearbyManager.stopAll()
        nearbyRawSeats.clear()
        nearbyEndpointToPlayerId.clear()
        _uiState.update { it.copy(nearbyRoster = emptyList()) }
    }

    fun reconnectToNearbyMatch() {
        viewModelScope.launch {
            val state = _uiState.value
            nearbyManager.startQuickReconnect(
                guestDisplayName = state.localDisplayName,
                playerId = prefs.getOrCreateDevicePlayerId(),
                avatarId = state.localAvatarId,
                gameId = GameCatalog.DEAD_OF_WINTER_ID,
                onlineUid = currentOnlineUser()?.uid,
            )
        }
    }

    fun setNearbyVoiceChatEnabled(enabled: Boolean) {
        if (nearbyState.value.role != NearbyRole.HOST) return
        _uiState.update { it.copy(nearbyVoiceChatEnabled = enabled) }
        nearbyManager.broadcastRoster(_uiState.value.nearbyRoster, enabled)
    }

    fun addNearbyBot() {
        if (nearbyState.value.role != NearbyRole.HOST) return
        if (nearbyRawSeats.size >= 5) return
        val used = nearbyRawSeats.map { it.colorIndex }.toSet()
        val color = (0..4).firstOrNull { it !in used } ?: nearbyRawSeats.size
        val bot = LobbySeat(
            id = "dow_nearby_bot_${nearbyRawSeats.size}_${UUID.randomUUID().toString().take(4)}",
            name = "Winter Bot ${nearbyRawSeats.size}",
            colorIndex = color,
            avatarId = (nearbyRawSeats.size * 9) % 30,
            isBot = true,
            botDifficulty = _uiState.value.selectedBotDifficulty.name,
        )
        nearbyRawSeats.add(bot)
        _uiState.update { it.copy(nearbyRoster = nearbyRawSeats.toList()) }
        nearbyManager.broadcastRoster(nearbyRawSeats.toList(), _uiState.value.nearbyVoiceChatEnabled)
    }

    fun removeNearbyBot(playerId: String) {
        if (nearbyState.value.role != NearbyRole.HOST) return
        if (!nearbyRawSeats.any { it.id == playerId && it.isBot }) return
        nearbyRawSeats.removeAll { it.id == playerId }
        _uiState.update { it.copy(nearbyRoster = nearbyRawSeats.toList()) }
        nearbyManager.broadcastRoster(nearbyRawSeats.toList(), _uiState.value.nearbyVoiceChatEnabled)
    }

    fun startNearbyMatchAsHost() {
        if (nearbyState.value.role != NearbyRole.HOST) return
        if (nearbyRawSeats.size < 2) {
            showBanner("Connect at least one more player or add a bot.")
            return
        }
        val match = DowEngine.createNewMatch(
            seats = nearbyRawSeats.toList(),
            mode = GameMode.NEARBY_LOCAL,
            settings = _uiState.value.settings,
            defaultBotDifficulty = _uiState.value.selectedBotDifficulty,
            sessionId = "dow_nearby_${UUID.randomUUID().toString().take(6)}",
        )
        _uiState.update {
            it.copy(
                gameState = match,
                viewingPlayerId = it.localPlayerId,
                bannerMessage = null,
                privacyCurtainForPlayerId = null,
                selectedSurvivorId = null,
                selectedLocationId = null,
                crisisBoardOverlayRound = if (match.currentCrisisId != null) match.round else null,
            )
        }
        nearbyManager.updateHostMatchStatus(true)
        nearbyManager.broadcastDowState(DowStateCodec.stateToJson(match), _uiState.value.nearbyVoiceChatEnabled)
        maybeScheduleBotTurn()
    }

    private fun observeNearbyPackets() {
        viewModelScope.launch {
            nearbyManager.incomingPackets.collect { (endpointId, packet) ->
                if (packet.gameId != GameCatalog.DEAD_OF_WINTER_ID) return@collect
                when (packet.type) {
                    "HELLO" -> handleNearbyHello(endpointId, packet)
                    "ROSTER_SYNC" -> {
                        val roster = packet.roster.orEmpty()
                        _uiState.update {
                            it.copy(
                                nearbyRoster = roster,
                                nearbyVoiceChatEnabled = packet.voiceChatEnabled ?: it.nearbyVoiceChatEnabled,
                            )
                        }
                        packet.senderPlayerId?.let { id -> nearbyEndpointToPlayerId[endpointId] = id }
                    }
                    "SEAT_ASSIGNED" -> {
                        val assigned = packet.assignedPlayerId ?: return@collect
                        _uiState.update { it.copy(localPlayerId = assigned, viewingPlayerId = assigned) }
                    }
                    "JOIN_REJECTED" -> {
                        showBanner(packet.noticeMessage ?: "The host rejected the connection.")
                        nearbyManager.stopAll()
                    }
                    "STATE_SYNC" -> {
                        val json = packet.dowStateJson ?: return@collect
                        val decoded = DowStateCodec.stateFromJson(json) ?: return@collect
                        val current = _uiState.value.gameState
                        if (current != null && decoded.sessionId == current.sessionId && decoded.revision < current.revision) return@collect
                        val newCrisisRevealed = decoded.currentCrisisId != null && !decoded.isOver() &&
                            (current == null || decoded.round > current.round || decoded.currentCrisisId != current.currentCrisisId)
                        val nearbyMoraleAlert = DowColonyFlowEngine.detectMoraleTargetAlert(current, decoded, _uiState.value.localPlayerId)
                        _uiState.update {
                            it.copy(
                                gameState = decoded,
                                viewingPlayerId = it.localPlayerId,
                                privacyCurtainForPlayerId = null,
                                crisisBoardOverlayRound = when {
                                    decoded.isOver() -> null
                                    newCrisisRevealed -> decoded.round
                                    else -> it.crisisBoardOverlayRound
                                },
                                moraleTargetedExilePrompt = when {
                                    decoded.isOver() || decoded.pendingExile != null -> null
                                    nearbyMoraleAlert != null -> nearbyMoraleAlert
                                    else -> it.moraleTargetedExilePrompt
                                },
                                isBotThinking = false,
                            )
                        }
                        if (decoded.isOver()) maybeEmitCompletion(decoded)
                    }
                    "PLAYER_ACTION" -> {
                        if (nearbyState.value.role != NearbyRole.HOST) return@collect
                        val actionJson = packet.dowActionJson ?: return@collect
                        val action = DowStateCodec.actionFromJson(actionJson) ?: return@collect
                        val current = _uiState.value.gameState ?: return@collect
                        if (action.actionType == DowActionTypes.RECLAIM_SEAT) {
                            val restored = DowEngine.reclaimSeatFromBot(current, action.senderId)
                            _uiState.update { it.copy(gameState = restored) }
                            nearbyManager.broadcastDowState(DowStateCodec.stateToJson(restored))
                            return@collect
                        }
                        val outcome = DowEngine.applyAction(current, action)
                        commitOutcome(outcome, broadcastNearby = true, onlineRoomCode = null)
                    }
                }
            }
        }
    }

    private fun handleNearbyHello(endpointId: String, packet: com.example.core.multiplayer.nearby.NearbyWirePacket) {
        val playerId = packet.senderPlayerId ?: return
        nearbyEndpointToPlayerId[endpointId] = playerId
        val state = _uiState.value
        val match = state.gameState
        if (match != null && match.modeEnum() == GameMode.NEARBY_LOCAL) {
            val player = match.playerById(playerId)
            if (player != null) {
                val remapped = match.copy(
                    players = match.players.map {
                        if (it.id == playerId) it.copy(isBot = false, replacedByBotReason = null, disconnectedAtEpochMs = null) else it
                    },
                )
                _uiState.update { it.copy(gameState = remapped) }
                nearbyManager.sendSeatAssigned(endpointId, GameCatalog.DEAD_OF_WINTER_ID, playerId)
                nearbyManager.sendDowStateToEndpoint(endpointId, DowStateCodec.stateToJson(remapped))
                maybeScheduleBotTurn()
            }
            return
        }
        if (nearbyState.value.role != NearbyRole.HOST) return
        if (nearbyRawSeats.none { it.id == playerId } && nearbyRawSeats.size < 5) {
            val used = nearbyRawSeats.map { it.colorIndex }.toSet()
            val color = (0..4).firstOrNull { it !in used } ?: nearbyRawSeats.size
            nearbyRawSeats.add(
                LobbySeat(
                    id = playerId,
                    name = packet.senderName ?: "Survivor",
                    colorIndex = color,
                    avatarId = packet.senderAvatarId ?: 0,
                    onlineUid = packet.senderOnlineUid,
                ),
            )
            _uiState.update { it.copy(nearbyRoster = nearbyRawSeats.toList()) }
            nearbyManager.sendSeatAssigned(endpointId, GameCatalog.DEAD_OF_WINTER_ID, playerId)
            nearbyManager.broadcastRoster(nearbyRawSeats.toList(), _uiState.value.nearbyVoiceChatEnabled)
        }
    }

    private fun observeNearbyDisconnects() {
        viewModelScope.launch {
            nearbyManager.disconnectedEndpoints.collect { endpointId ->
                val playerId = nearbyEndpointToPlayerId.remove(endpointId) ?: return@collect
                val state = _uiState.value
                val match = state.gameState
                if (match != null && match.modeEnum() == GameMode.NEARBY_LOCAL && nearbyState.value.role == NearbyRole.HOST) {
                    val disconnected = match.copy(
                        players = match.players.map {
                            if (it.id == playerId) it.copy(disconnectedAtEpochMs = System.currentTimeMillis()) else it
                        },
                    )
                    _uiState.update { it.copy(gameState = disconnected) }
                    nearbyManager.broadcastDowState(DowStateCodec.stateToJson(disconnected))
                    scheduleNearbyBotTakeover(playerId)
                } else {
                    nearbyRawSeats.removeAll { it.id == playerId }
                    _uiState.update { it.copy(nearbyRoster = nearbyRawSeats.toList()) }
                    if (nearbyState.value.role == NearbyRole.HOST) {
                        nearbyManager.broadcastRoster(nearbyRawSeats.toList(), _uiState.value.nearbyVoiceChatEnabled)
                    }
                }
            }
        }
    }

    private fun scheduleNearbyBotTakeover(playerId: String) {
        viewModelScope.launch {
            delay(DowEngine.RECONNECT_GRACE_MS)
            val current = _uiState.value.gameState ?: return@launch
            if (current.modeEnum() != GameMode.NEARBY_LOCAL) return@launch
            val player = current.playerById(playerId) ?: return@launch
            if (player.isBot || player.disconnectedAtEpochMs == null) return@launch
            val updated = DowEngine.replacePlayerWithBot(current, playerId, "DISCONNECT_TIMEOUT")
            _uiState.update { it.copy(gameState = updated) }
            nearbyManager.broadcastDowState(DowStateCodec.stateToJson(updated))
            maybeScheduleBotTurn()
        }
    }

    // -----------------------------------------------------------------------
    // Online
    // -----------------------------------------------------------------------

    fun startOnlineDowMatchAsHost(room: OnlineRoomSummary, overrideSeats: List<LobbySeat>? = null) {
        if (!isStartingOnlineMatch.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                val uid = currentOnlineUser()?.uid ?: run {
                    showBanner("Sign in to start an online match.")
                    return@launch
                }
                val repo = getFirestoreRepo() ?: run {
                    showBanner("Online services are unavailable.")
                    return@launch
                }
                val seats = (overrideSeats ?: room.roster.ifEmpty { _uiState.value.passAndPlaySeats }).take(5)
                if (seats.size < 2) {
                    showBanner("The room needs at least 2 players.")
                    return@launch
                }
                val match = DowEngine.createNewMatch(
                    seats = seats,
                    mode = GameMode.ONLINE,
                    settings = _uiState.value.settings,
                    defaultBotDifficulty = _uiState.value.selectedBotDifficulty,
                    sessionId = room.roomCode,
                )
                repo.publishHostRawBoardState(
                    roomCode = room.roomCode,
                    status = "IN_PROGRESS",
                    turnNumber = match.round,
                    phase = match.phase,
                    revision = match.revision,
                    boardMap = DowStateCodec.encodeStateToFirestoreMap(match),
                    updatedRoster = seats,
                )
                latestOnlineRoom = room.copy(status = "IN_PROGRESS", revision = match.revision, roster = seats)
                onlineMemberLastSeenMs.clear()
                val now = System.currentTimeMillis()
                seats.filter { it.id != uid }.forEach { onlineMemberLastSeenMs[it.id] = now }
                _uiState.update {
                    it.copy(
                        gameState = match,
                        viewingPlayerId = uid,
                        activeOnlineRoomCode = room.roomCode,
                        activeOnlineHostUid = uid,
                        isStartingOnlineMatch = false,
                        privacyCurtainForPlayerId = null,
                        crisisBoardOverlayRound = if (match.currentCrisisId != null) match.round else null,
                    )
                }
                startHostOnlineActionProcessor(room.roomCode)
                startOnlineHeartbeat(room)
                ensureOnlineWatchdog(room.roomCode)
                maybeScheduleBotTurn()
            } finally {
                isStartingOnlineMatch.set(false)
            }
        }
    }

    fun syncOnlineRoom(room: OnlineRoomSummary?) {
        if (room == null || room.gameId != GameCatalog.DEAD_OF_WINTER_ID) {
            if (_uiState.value.gameState?.modeEnum() == GameMode.ONLINE) {
                onlineActionsJob?.cancel()
                onlineHeartbeatJob?.cancel()
                onlineWatchdogJob?.cancel()
                onlineMemberLastSeenMs.clear()
                latestOnlineRoom = null
                processedOnlineActionIds.clear()
                _uiState.update { it.copy(gameState = null, activeOnlineRoomCode = null, activeOnlineHostUid = null, isStartingOnlineMatch = false) }
            }
            return
        }
        latestOnlineRoom = room
        _uiState.update {
            it.copy(
                activeOnlineRoomCode = room.roomCode,
                activeOnlineHostUid = room.hostUid,
                isStartingOnlineMatch = it.isStartingOnlineMatch && room.status == "LOBBY",
            )
        }
        if (room.status == "LOBBY") {
            if (_uiState.value.gameState?.modeEnum() == GameMode.ONLINE &&
                _uiState.value.gameState?.sessionId != room.roomCode
            ) {
                _uiState.update { it.copy(gameState = null) }
            }
            return
        }
        val decoded = DowStateCodec.decodeStateFromFirestoreMap(
            sessionId = room.roomCode,
            turnNumber = room.year.coerceAtLeast(1),
            phase = room.phase,
            revision = room.revision,
            map = room.rawBoardState,
        ) ?: return
        val current = _uiState.value.gameState
        if (current != null && decoded.sessionId == current.sessionId && decoded.revision <= current.revision) return
        val uid = currentOnlineUser()?.uid ?: _uiState.value.localPlayerId
        val newOnlineCrisisRevealed = decoded.currentCrisisId != null && !decoded.isOver() &&
            (current == null || decoded.round > current.round || decoded.currentCrisisId != current.currentCrisisId)
        val onlineMoraleAlert = DowColonyFlowEngine.detectMoraleTargetAlert(current, decoded, uid)
        _uiState.update {
            it.copy(
                gameState = decoded,
                viewingPlayerId = uid,
                privacyCurtainForPlayerId = null,
                crisisBoardOverlayRound = when {
                    decoded.isOver() -> null
                    newOnlineCrisisRevealed -> decoded.round
                    else -> it.crisisBoardOverlayRound
                },
                moraleTargetedExilePrompt = when {
                    decoded.isOver() || decoded.pendingExile != null -> null
                    onlineMoraleAlert != null -> onlineMoraleAlert
                    else -> it.moraleTargetedExilePrompt
                },
                isBotThinking = false,
            )
        }
        if (room.hostUid == uid) {
            startHostOnlineActionProcessor(room.roomCode)
            ensureOnlineWatchdog(room.roomCode)
        } else {
            startOnlineHeartbeat(room)
        }
        if (decoded.isOver()) maybeEmitCompletion(decoded)
    }

    private fun startHostOnlineActionProcessor(roomCode: String) {
        onlineActionsJob?.cancel()
        val repo = getFirestoreRepo() ?: return
        onlineActionsJob = viewModelScope.launch {
            repo.observeRoomActions(roomCode).collect { envelopes ->
                processOnlineActions(envelopes)
            }
        }
    }

    private suspend fun processOnlineActions(envelopes: List<OnlineActionEnvelope>) {
        val room = latestOnlineRoom ?: return
        envelopes.forEach { envelope ->
            if (envelope.actionId in processedOnlineActionIds) return@forEach
            if (envelope.processed) {
                processedOnlineActionIds.add(envelope.actionId)
                return@forEach
            }
            processedOnlineActionIds.add(envelope.actionId)
            val action = DowStateCodec.decodeAction(
                actionId = envelope.actionId,
                senderUid = envelope.senderUid,
                actionType = envelope.action.actionType,
                payload = envelope.rawPayload,
            )
            if (action.actionType == DowActionTypes.HEARTBEAT) {
                onlineMemberLastSeenMs[envelope.senderUid] = System.currentTimeMillis()
                getFirestoreRepo()?.markActionProcessed(room.roomCode, envelope.actionId)
                return@forEach
            }
            if (action.actionType == DowActionTypes.DISCONNECT) {
                val current = _uiState.value.gameState
                if (current != null) {
                    val disconnected = DowEngine.markPlayerDisconnected(current, envelope.senderUid, System.currentTimeMillis())
                    _uiState.update { it.copy(gameState = disconnected) }
                    getFirestoreRepo()?.publishHostRawBoardState(
                        roomCode = room.roomCode,
                        status = "IN_PROGRESS",
                        turnNumber = disconnected.round,
                        phase = disconnected.phase,
                        revision = disconnected.revision,
                        boardMap = DowStateCodec.encodeStateToFirestoreMap(disconnected),
                    )
                }
                getFirestoreRepo()?.markActionProcessed(room.roomCode, envelope.actionId)
                return@forEach
            }
            if (action.actionType == DowActionTypes.RECLAIM_SEAT) {
                val current = _uiState.value.gameState
                if (current != null) {
                    val restored = DowEngine.reclaimSeatFromBot(current, envelope.senderUid)
                    _uiState.update { it.copy(gameState = restored) }
                    getFirestoreRepo()?.publishHostRawBoardState(
                        roomCode = room.roomCode,
                        status = "IN_PROGRESS",
                        turnNumber = restored.round,
                        phase = restored.phase,
                        revision = restored.revision,
                        boardMap = DowStateCodec.encodeStateToFirestoreMap(restored),
                    )
                }
                getFirestoreRepo()?.markActionProcessed(room.roomCode, envelope.actionId)
                return@forEach
            }
            val current = _uiState.value.gameState
            if (current == null) {
                getFirestoreRepo()?.markActionProcessed(room.roomCode, envelope.actionId)
                return@forEach
            }
            val outcome = DowEngine.applyAction(current, action)
            commitOutcome(outcome, broadcastNearby = false, onlineRoomCode = room.roomCode)
            getFirestoreRepo()?.markActionProcessed(room.roomCode, envelope.actionId)
        }
    }

    private fun ensureOnlineWatchdog(roomCode: String) {
        onlineWatchdogJob?.cancel()
        onlineWatchdogJob = viewModelScope.launch {
            while (true) {
                delay(5_000L)
                val room = latestOnlineRoom ?: break
                if (room.roomCode != roomCode) break
                val current = _uiState.value.gameState ?: break
                if (current.isOver()) break
                val now = System.currentTimeMillis()
                var next = current
                current.players
                    .filter { !it.isBot && it.id != room.hostUid }
                    .forEach { player ->
                        val lastSeen = onlineMemberLastSeenMs[player.id] ?: now
                        if (player.disconnectedAtEpochMs == null && now - lastSeen > 35_000L) {
                            next = DowEngine.markPlayerDisconnected(next, player.id, now)
                        }
                    }
                next = DowEngine.processExpiredDisconnects(next, now)
                if (next != current) {
                    _uiState.update { it.copy(gameState = next) }
                    getFirestoreRepo()?.publishHostRawBoardState(
                        roomCode = roomCode,
                        status = "IN_PROGRESS",
                        turnNumber = next.round,
                        phase = next.phase,
                        revision = next.revision,
                        boardMap = DowStateCodec.encodeStateToFirestoreMap(next),
                    )
                    maybeScheduleBotTurn()
                }
            }
        }
    }

    private fun startOnlineHeartbeat(room: OnlineRoomSummary) {
        onlineHeartbeatJob?.cancel()
        val repo = getFirestoreRepo() ?: return
        onlineHeartbeatJob = viewModelScope.launch {
            while (true) {
                if (_uiState.value.gameState?.isOver() == true) break
                repo.submitRawRoomAction(room, DowActionTypes.HEARTBEAT, mapOf("ts" to System.currentTimeMillis()))
                delay(20_000L)
            }
        }
    }

    // -----------------------------------------------------------------------
    // Persistence / completion / lifecycle
    // -----------------------------------------------------------------------

    private fun syncLocalPersistence(state: DowGameState, viewer: String) {
        if (state.modeEnum() != GameMode.PASS_AND_PLAY) return
        if (state.isOver()) {
            matchStore.clearLocalMatch(GameCatalog.DEAD_OF_WINTER_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return
        }
        val summary = ActiveMatchPersistenceStore.buildDowSummary(state, viewer)
        val json = DowStateCodec.stateToJson(state)
        _uiState.update { it.copy(savedLocalMatch = summary) }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { matchStore.saveLocalMatch(SavedLocalMatchRecord(summary, json)) }
        }
    }

    fun persistActiveMatchOnBackground() {
        val state = _uiState.value
        val match = state.gameState ?: return
        if (match.modeEnum() == GameMode.PASS_AND_PLAY && !match.isOver()) {
            syncLocalPersistence(match, state.viewingPlayerId)
        }
    }

    fun resumeSavedLocalMatch(): Boolean {
        val record = matchStore.loadLocalMatch(GameCatalog.DEAD_OF_WINTER_ID) ?: return false
        val decoded = DowStateCodec.stateFromJson(record.stateJson) ?: return false
        if (decoded.phaseEnum() == DowPhase.GAME_OVER || decoded.modeEnum() != GameMode.PASS_AND_PLAY) return false
        val viewer = when {
            decoded.activePlayer()?.isBot == false -> decoded.activePlayer()!!.id
            !record.summary.viewingPlayerId.isNullOrBlank() -> record.summary.viewingPlayerId
            else -> firstHumanViewer(decoded)
        }
        _uiState.update {
            it.copy(
                gameState = decoded,
                viewingPlayerId = viewer,
                privacyCurtainForPlayerId = if (decoded.players.count { p -> !p.isBot } > 1) viewer else null,
                bannerMessage = null,
                savedLocalMatch = record.summary,
                selectedSurvivorId = null,
                selectedLocationId = null,
            )
        }
        maybeScheduleBotTurn()
        return true
    }

    fun discardSavedLocalMatch() {
        matchStore.clearLocalMatch(GameCatalog.DEAD_OF_WINTER_ID)
        _uiState.update { it.copy(savedLocalMatch = null) }
    }

    fun exitMatchToHub() {
        val state = _uiState.value
        val match = state.gameState
        if (match != null && match.modeEnum() == GameMode.PASS_AND_PLAY && !match.isOver()) {
            syncLocalPersistence(match, state.viewingPlayerId)
        }
        botTurnJob?.cancel()
        nearbyWatchdogJob?.cancel()
        onlineActionsJob?.cancel()
        onlineHeartbeatJob?.cancel()
        onlineWatchdogJob?.cancel()
        onlineMemberLastSeenMs.clear()
        if (match?.modeEnum() == GameMode.NEARBY_LOCAL) stopNearbySession()
        if (match?.modeEnum() == GameMode.ONLINE) {
            val room = latestOnlineRoom
            val uid = currentOnlineUser()?.uid
            if (room != null && uid != null && room.hostUid != uid) {
                viewModelScope.launch {
                    getFirestoreRepo()?.submitRawRoomAction(
                        room = room,
                        actionType = DowActionTypes.DISCONNECT,
                        payloadMap = mapOf("ts" to System.currentTimeMillis()),
                    )
                }
            }
        }
        latestOnlineRoom = null
        processedOnlineActionIds.clear()
        _uiState.update {
            it.copy(
                gameState = null,
                viewingPlayerId = "",
                privacyCurtainForPlayerId = null,
                bannerMessage = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                selectedSurvivorId = null,
                selectedLocationId = null,
                selectedDieIndex = -1,
                selectedCardIds = emptyList(),
                colonyReport = null,
                crisisBoardOverlayRound = null,
                moraleTargetedExilePrompt = null,
                lastExileVerdict = null,
                searchReveal = emptyList(),
                isBotThinking = false,
            )
        }
        nearbyManager.stopAll()
    }

    fun onAppForegrounded() {
        maybeScheduleBotTurn()
        latestOnlineRoom?.let { room ->
            val uid = currentOnlineUser()?.uid
            if (room.status == "IN_PROGRESS" && uid != null) {
                if (room.hostUid == uid) startHostOnlineActionProcessor(room.roomCode) else startOnlineHeartbeat(room)
            }
        }
    }

    private fun maybeEmitCompletion(state: DowGameState) {
        if (state.sessionId in recordedCompletedSessionIds) return
        recordedCompletedSessionIds.add(state.sessionId)
        val localId = when (state.modeEnum()) {
            GameMode.ONLINE -> currentOnlineUser()?.uid ?: _uiState.value.viewingPlayerId
            GameMode.NEARBY_LOCAL -> _uiState.value.localPlayerId
            else -> _uiState.value.viewingPlayerId
        }
        val player = state.playerById(localId) ?: state.players.firstOrNull { !it.isBot } ?: return
        val winners = state.winnerIds.mapNotNull { state.playerById(it)?.name }
        val won = localId in state.winnerIds
        val rank = if (won) 1 else state.players.count { it.id in state.winnerIds } + 1
        val totalZombies = state.players.sumOf { it.stats.zombiesKilled }
        val totalSearches = state.players.sumOf { it.stats.searches }
        val totalBarricades = state.players.sumOf { it.stats.barricadesBuilt }
        val totalLost = state.players.sumOf { it.stats.survivorsLost }
        val totalFound = state.players.sumOf { it.stats.itemsFound }
        val summary = DowMatchCompletionSummary(
            sessionId = state.sessionId,
            mode = state.mode,
            localPlayerId = localId,
            localPlayerName = player.name,
            winnerNames = winners,
            localRank = rank,
            playerCount = state.players.size,
            won = won,
            wasBetrayer = player.isBetrayer,
            morale = state.colony.morale,
            roundsSurvived = state.round,
            zombiesKilled = totalZombies,
            searches = totalSearches,
            barricadesBuilt = totalBarricades,
            survivorsLost = totalLost,
            itemsFound = totalFound,
            onlineRoomCode = _uiState.value.activeOnlineRoomCode,
        )
        viewModelScope.launch {
            _matchCompletions.emit(summary)
            _missionEvents.emit(DowMissionEvent.MatchFinished(state.sessionId, won, summary))
        }
    }

    private fun playSfx(sfx: BoardSfx) {
        sharedSoundManager?.play(sfx)
    }

    override fun onCleared() {
        botTurnJob?.cancel()
        nearbyWatchdogJob?.cancel()
        onlineActionsJob?.cancel()
        onlineHeartbeatJob?.cancel()
        onlineWatchdogJob?.cancel()
        super.onCleared()
    }
}

sealed interface DowMissionEvent {
    data class MatchFinished(val sessionId: String, val won: Boolean, val summary: DowMatchCompletionSummary) : DowMissionEvent
}
