package com.example.games.deadofwinter.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.BoardSfx
import com.example.core.audio.GuildSoundManager
import com.example.core.missions.MissionEvent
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
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.debug.DowDebug
import com.example.games.deadofwinter.debug.DowDebugCategory
import com.example.games.deadofwinter.debug.DowDebugRunner
import com.example.games.deadofwinter.debug.DowDebugSimulationResult
import com.example.games.deadofwinter.debug.DowDebugScenarios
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
import kotlinx.coroutines.withContext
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

/** One exposure-die cinematic occurrence tied to the story of the action that rolled it. */
@androidx.compose.runtime.Immutable
data class DowExposureRollState(
    val id: Long,
    val roll: DowDiceRoll,
    val contextEn: String = "",
    val contextFa: String = "",
)

data class DowUiState(
    val localPlayerId: String = "dow_local",
    val localDisplayName: String = "Survivor",
    val localAvatarId: Int = 0,
    val passAndPlaySeats: List<LobbySeat> = emptyList(),
    val settings: DowGameSettings = DowGameSettings(
        includedSets = listOf(DowSet.BASE.name, DowSet.LONG_NIGHT.name, DowSet.WARRING_COLONIES.name),
        modules = listOf(DowModule.RAXXON.name, DowModule.IMPROVEMENTS.name, DowModule.BANDITS.name, DowModule.RANDOM_ITEMS.name),
        variants = emptyList(),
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
    /** Survivor whose multi-die ability picker is open (James Meyers), or null. */
    val abilityDicePickerSurvivorId: String? = null,
    val abilityDicePickerIndices: List<Int> = emptyList(),
    /** Survivor whose ability is waiting for the player to choose a card from hand. */
    val abilityCardPickerSurvivorId: String? = null,
    val abilityCardPickerDieIndex: Int = -1,
    /** Optional once-per-round search specialist prompt (e.g. Jenny Clark). */
    val searchBonusPromptSurvivorId: String? = null,
    val searchBonusPromptDieIndex: Int = -1,
    val searchBonusPromptNoise: Int = 0,
    val searchBonusPromptCards: Int = 0,
    val searchBonusPromptLabel: String = "",
    /** Private Crisis-deck intel just revealed to the local player by a CRISIS_STUDY ability. */
    val crisisIntelReveal: List<String> = emptyList(),
    val isBotThinking: Boolean = false,
    val presentationPaused: Boolean = false,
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
    val actionFocus: DowActionFocus? = null,
    /** Bot actions queued for the lone human in pass-and-play. */
    val botActionNotices: List<DowBotActionNotice> = emptyList(),
    /** Pacing beat (ms) aligned 1:1 with [botActionNotices]; drives the ticker auto-advance. */
    val botActionNoticeBeatsMs: List<Long> = emptyList(),
    /** Queued 7-second story moments for every accepted action by any player. */
    val actionStories: List<DowActionStory> = emptyList(),
    /** d12 exposure cinematic currently playing before the front story's result card. */
    val activeExposureRoll: DowExposureRollState? = null,
    /** Remaining d12 rolls for the front story when an action rolled exposure more than once. */
    val pendingExposureRolls: List<DowExposureRollState> = emptyList(),
    val savedLocalMatch: SavedLocalMatchSummary? = null,
    val preparationStageEnabled: Boolean = false,
    val activePreparation: GamePreparationState? = null,
    val isStartingOnlineMatch: Boolean = false,
)

/**
 * Readable pacing for bot actions in Dead of Winter.
 *
 * Bots used to resolve on a flat 650ms delay, which read as a blur: the board, the focus pulse
 * and the ticker all changed before a human could register what happened. One beat lives here so
 * the ViewModel (between bot actions) and the ticker (auto-advance) speak the same timing.
 *
 * | Action                                         | Beat   |
 * |------------------------------------------------|--------|
 * | Plain action, focus camera on                  | 1500ms |
 * | Each changed category (zombies/morale/wounds)  | +400ms |
 * | A Crossroads card fired                        | +300ms |
 * | Hard cap                                       | 2600ms |
 * | Focus camera disabled (fast table)             | 1200ms base |
 *
 * The 1200ms fast base is deliberate rather than a literal divisor: 750ms was still too quick to
 * read the board, while 1200ms keeps the game brisk for a player who turned the camera off.
 */
object DowBotPacing {
    const val BASE_BEAT_MS = 1_500L
    const val FAST_BEAT_MS = 1_200L
    const val BOARD_CHANGE_BONUS_MS = 400L
    const val CROSSROADS_BONUS_MS = 300L
    const val MAX_BEAT_MS = 3_600L

    /**
     * Every bot action now holds its animated scene for an extra second, so each motion can be
     * read at a glance before the board advances.
     */
    const val ANIMATION_DELAY_MS = 1_000L

    /** Full length of one action scene: the 900ms motion plus the extra reading second. */
    const val ACTION_ANIMATION_MS = 1_900L

    /** Visible "bot is planning a move…" beat before each animated bot action. */
    const val BOT_THINKING_MS = 2_000L

    /** Pure helper: [beatMs] for one accepted action, with each board change counted separately. */
    fun beatMs(
        zombiesChanged: Boolean = false,
        moraleChanged: Boolean = false,
        woundsChanged: Boolean = false,
        crossroadsFired: Boolean = false,
        actionFocusEnabled: Boolean = true,
    ): Long {
        var beat = if (actionFocusEnabled) BASE_BEAT_MS else FAST_BEAT_MS
        if (zombiesChanged) beat += BOARD_CHANGE_BONUS_MS
        if (moraleChanged) beat += BOARD_CHANGE_BONUS_MS
        if (woundsChanged) beat += BOARD_CHANGE_BONUS_MS
        if (crossroadsFired) beat += CROSSROADS_BONUS_MS
        return (beat + ANIMATION_DELAY_MS).coerceAtMost(MAX_BEAT_MS)
    }

    /** Derives the changed-category flags from the states around one committed action. */
    fun beatMs(
        previous: DowGameState?,
        next: DowGameState,
        crossroadsFired: Boolean = false,
    ): Long {
        val zombiesChanged = previous != null &&
            DowActionFeedback.totalZombies(previous) != DowActionFeedback.totalZombies(next)
        val moraleChanged = previous != null && previous.colony.morale != next.colony.morale
        val woundsChanged = previous != null && totalWounds(previous) != totalWounds(next)
        return beatMs(
            zombiesChanged = zombiesChanged,
            moraleChanged = moraleChanged,
            woundsChanged = woundsChanged,
            crossroadsFired = crossroadsFired,
            actionFocusEnabled = next.settings.actionFocusEnabled,
        )
    }

    private fun totalWounds(state: DowGameState): Int =
        state.players.sumOf { player -> player.survivors.sumOf { it.wounds } }
}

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

    private val _dailyMissionEvents = MutableSharedFlow<MissionEvent>(extraBufferCapacity = 32)
    val dailyMissionEvents: SharedFlow<MissionEvent> = _dailyMissionEvents.asSharedFlow()

    private val _matchCompletions = MutableSharedFlow<DowMatchCompletionSummary>(extraBufferCapacity = 8)
    val matchCompletions: SharedFlow<DowMatchCompletionSummary> = _matchCompletions.asSharedFlow()

    private var botTurnJob: Job? = null
    /**
     * Beat before the next bot action: the pacing of the action that just resolved.
     * Null means no action has resolved yet, so the base (or focus-off fast) beat applies.
     */
    private var nextBotActionDelayMs: Long? = null
    private var botBeatJob: Job? = null
    private var nearbyWatchdogJob: Job? = null
    private var onlineActionsJob: Job? = null
    private var onlineHeartbeatJob: Job? = null
    private var onlineWatchdogJob: Job? = null
    private var latestOnlineRoom: OnlineRoomSummary? = null
    private val onlineMemberLastSeenMs = mutableMapOf<String, Long>()
    private val onlineReclaimThrottle = OnlineReclaimThrottle()
    private val processedOnlineActionIds = mutableSetOf<String>()
    private val recordedCompletedSessionIds = mutableSetOf<String>()
    private val isStartingOnlineMatch = AtomicBoolean(false)
    private var focusSequence = 0L
    private var botNoticeSequence = 0L
    private var actionStorySequence = 0L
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
            val saved = withContext(Dispatchers.IO) {
                matchStore.loadLocalMatchSummary(GameCatalog.DEAD_OF_WINTER_ID)
            }
            val animationsPref = prefs.dowAnimationsEnabled.first()
            val displayName = prefs.displayName.first().ifBlank { "Survivor" }
            val avatarId = prefs.avatarId.first()
            _uiState.update { state ->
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
                variants.remove(DowVariant.MORALE_EXILE_TRIAL.name)
                if (variant.name in variants) variants.remove(variant.name) else variants.add(variant.name)
            }
            DowVariant.BETRAYAL -> {
                variants.remove(DowVariant.COOP.name)
                variants.remove(DowVariant.PRISONERS_DILEMMA.name)
                if (variant.name in variants) {
                    variants.remove(variant.name)
                    variants.remove(DowVariant.MORALE_EXILE_TRIAL.name)
                } else {
                    variants.add(variant.name)
                }
            }
            DowVariant.PRISONERS_DILEMMA -> {
                variants.remove(DowVariant.COOP.name)
                variants.remove(DowVariant.BETRAYAL.name)
                variants.remove(DowVariant.MORALE_EXILE_TRIAL.name)
                if (variant.name in variants) variants.remove(variant.name) else variants.add(variant.name)
            }
            DowVariant.MORALE_EXILE_TRIAL -> {
                // The trial is a betrayal house rule, so enabling it also enables Betrayal.
                variants.remove(DowVariant.COOP.name)
                variants.remove(DowVariant.PRISONERS_DILEMMA.name)
                if (variant.name in variants) {
                    variants.remove(variant.name)
                } else {
                    if (DowVariant.BETRAYAL.name !in variants) variants.add(DowVariant.BETRAYAL.name)
                    variants.add(variant.name)
                }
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

    fun setActionFocusEnabled(enabled: Boolean) = _uiState.update { state ->
        state.copy(
            settings = state.settings.copy(actionFocusEnabled = enabled),
            actionFocus = if (enabled) state.actionFocus else null,
        )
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
        detachOnlineRuntimeForLocalMode()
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
        val initial = maybeAdvanceCrossroadsAuto(match, null).state
        val viewer = firstHumanViewer(initial)
        val activeHuman = initial.activePlayer()?.takeIf { !it.isBot }
        _uiState.update {
            it.copy(
                gameState = initial,
                viewingPlayerId = viewer,
                privacyCurtainForPlayerId = if (initial.players.count { p -> !p.isBot } > 1 && activeHuman != null && activeHuman.id != viewer) activeHuman.id else null,
                bannerMessage = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                selectedSurvivorId = null,
                selectedLocationId = null,
                selectedDieIndex = -1,
                selectedCardIds = emptyList(),
                abilityDicePickerSurvivorId = null,
                abilityDicePickerIndices = emptyList(),
                abilityCardPickerSurvivorId = null,
                abilityCardPickerDieIndex = -1,
                searchBonusPromptSurvivorId = null,
                searchBonusPromptDieIndex = -1,
                searchBonusPromptNoise = 0,
                searchBonusPromptCards = 0,
                searchBonusPromptLabel = "",
                colonyReport = null,
                presentationPaused = false,
                colonyPhaseSequence = null,
                activeBotBeat = null,
                manualExileDialogOpen = false,
                crisisBoardOverlayRound = if (match.currentCrisisId != null) match.round else null,
                moraleTargetedExilePrompt = null,
                lastExileVerdict = null,
                searchReveal = emptyList(),
                crisisIntelReveal = emptyList(),
                actionFocus = null,
                botActionNotices = emptyList(),
                botActionNoticeBeatsMs = emptyList(),
                actionStories = emptyList(),
                activeExposureRoll = null,
                pendingExposureRolls = emptyList(),
                isBotThinking = false,
            )
        }
        nextBotActionDelayMs = null
        syncLocalPersistence(initial, viewer)
        playSfx(BoardSfx.DRAW_TILES)
        if (initial.activeCrossroads != null) playSfx(BoardSfx.DOW_CROSSROADS)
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
                actionFocus = if (enabled) state.actionFocus else null,
                botActionNotices = if (enabled) state.botActionNotices else emptyList(),
                botActionNoticeBeatsMs = if (enabled) state.botActionNoticeBeatsMs else emptyList(),
                actionStories = if (enabled) state.actionStories else emptyList(),
                activeExposureRoll = if (enabled) state.activeExposureRoll else null,
                pendingExposureRolls = if (enabled) state.pendingExposureRolls else emptyList(),
            )
        }
        nextBotActionDelayMs = null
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

    private fun scheduleBeatAutoClear(beat: DowBotActionBeat?) {
        botBeatJob?.cancel()
        if (beat == null) return
        botBeatJob = viewModelScope.launch {
            delay(beat.durationMs.coerceAtLeast(350L))
            _uiState.update { current ->
                if (current.activeBotBeat?.id == beat.id) current.copy(activeBotBeat = null) else current
            }
            maybeScheduleBotTurn()
        }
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
            val nextViewer = state.privacyCurtainForPlayerId ?: state.viewingPlayerId
            val filteredStories = state.actionStories.filter { story ->
                story.privateToPlayerId == null || story.privateToPlayerId == nextViewer
            }
            state.copy(
                viewingPlayerId = nextViewer,
                privacyCurtainForPlayerId = null,
                actionStories = filteredStories,
                searchReveal = emptyList(),
                crisisIntelReveal = emptyList(),
                activeExposureRoll = null,
                pendingExposureRolls = emptyList(),
            )
        }
        maybeScheduleBotTurn()
    }

    fun dismissColonyReport() {
        _uiState.update {
            it.copy(
                colonyReport = null,
                colonyPhaseSequence = null,
                starvationPenaltyReport = null,
            )
        }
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

    fun setPresentationPaused(paused: Boolean) {
        _uiState.update { it.copy(presentationPaused = paused) }
        maybeScheduleBotTurn()
    }

    fun dismissSearchReveal() = _uiState.update { it.copy(searchReveal = emptyList()) }

    /** The next board action waits until this exact notice has finished on screen. */
    fun dismissBotActionNotice() = _uiState.update {
        it.copy(
            botActionNotices = it.botActionNotices.drop(1),
            botActionNoticeBeatsMs = it.botActionNoticeBeatsMs.drop(1),
            actionFocus = null,
        )
    }

    private fun exposureContextEn(story: DowActionStory, rollIndex: Int, rollCount: Int): String {
        val name = story.survivorNameEn ?: story.actorName
        val location = story.toLocationId?.takeIf { it.isNotBlank() }?.let { DowBoard.nameFor(it, false) }
        val base = listOfNotNull(story.labelEn, name, location)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" · ")
        return if (rollCount > 1) "$base · Roll ${rollIndex + 1}/$rollCount" else base
    }

    private fun exposureContextFa(story: DowActionStory, rollIndex: Int, rollCount: Int): String {
        val name = story.survivorNameFa ?: story.actorName
        val location = story.toLocationId?.takeIf { it.isNotBlank() }?.let { DowBoard.nameFor(it, true) }
        val base = listOfNotNull(story.labelFa, name, location)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" · ")
        return if (rollCount > 1) "$base · تاس ${rollIndex + 1} از $rollCount" else base
    }

    /**
     * Handles one story card phase:
     * - PRE_ROLL (4 s, spoiler-free): switches the same story to RESULT (hidden while rolling) and
     *   starts the exposure d12 roll(s) from the engine outcome, per the rulebook's roll-after-action order.
     * - RESULT: removes the story card; bots then resume after their 2-second thinking beat.
     */
    fun consumeActionStory(id: Long) {
        _uiState.update { state ->
            val story = state.actionStories.firstOrNull { it.id == id } ?: return@update state
            if (story.phase == DowStoryPhase.PRE_ROLL && story.exposureRolls.isNotEmpty()) {
                val updatedStories = state.actionStories.map {
                    if (it.id == id) it.copy(phase = DowStoryPhase.RESULT) else it
                }
                val rollCount = story.exposureRolls.size
                val rollStates = story.exposureRolls.mapIndexed { index, roll ->
                    DowExposureRollState(
                        id = story.id * 100L + index,
                        roll = roll,
                        contextEn = exposureContextEn(story, index, rollCount),
                        contextFa = exposureContextFa(story, index, rollCount),
                    )
                }
                val combined = state.pendingExposureRolls + rollStates
                val active = state.activeExposureRoll ?: combined.first()
                val pending = if (state.activeExposureRoll == null) combined.drop(1) else combined
                return@update state.copy(
                    actionStories = updatedStories,
                    activeExposureRoll = active,
                    pendingExposureRolls = pending,
                )
            }
            val remaining = if (state.actionStories.firstOrNull()?.id == id) {
                state.actionStories.drop(1)
            } else {
                state.actionStories.filterNot { it.id == id }
            }
            state.copy(actionStories = remaining)
        }
        maybeScheduleBotTurn()
    }

    /** Clears the active d12 cinematic (or chains the next exposure roll) before the story shows. */
    fun consumeActiveExposureRoll(id: Long) {
        _uiState.update { state ->
            if (state.activeExposureRoll?.id != id) return@update state
            val next = state.pendingExposureRolls.firstOrNull()
            state.copy(
                activeExposureRoll = next,
                pendingExposureRolls = if (next != null) state.pendingExposureRolls.drop(1) else emptyList(),
            )
        }
        maybeScheduleBotTurn()
    }

    /** Tap-to-skip control for the active story popup. */
    fun skipActiveActionStory() {
        val id = _uiState.value.actionStories.firstOrNull()?.id ?: return
        consumeActionStory(id)
    }
    // -----------------------------------------------------------------------
    // Debug Mode (dev builds): scenario injection + autoplay
    // -----------------------------------------------------------------------

    /** Loads a deterministic debug scenario board directly into the workspace. */
    fun loadDebugScenario(id: String): Boolean {
        if (!DowDebug.isDebugBuild) return false
        val scenario = DowDebugScenarios.build(id) ?: run {
            DowDebug.log(DowDebugCategory.SCENARIO, "Unknown scenario: $id")
            showBanner("Unknown debug scenario: $id")
            return false
        }
        botTurnJob?.cancel()
        nearbyWatchdogJob?.cancel()
        onlineActionsJob?.cancel()
        onlineHeartbeatJob?.cancel()
        onlineWatchdogJob?.cancel()
        latestOnlineRoom = null
        processedOnlineActionIds.clear()
        nextBotActionDelayMs = null
        val state = scenario.state.copy(revision = 0)
        val humanId = state.players.firstOrNull { !it.isBot }?.id ?: DowDebugScenarios.P1
        val human = state.playerById(humanId)
        val selected = human?.livingSurvivors()?.firstOrNull()
        _uiState.update {
            it.copy(
                gameState = state,
                viewingPlayerId = humanId,
                localPlayerId = humanId,
                privacyCurtainForPlayerId = null,
                bannerMessage = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                selectedSurvivorId = selected?.instanceId,
                selectedLocationId = selected?.locationId,
                selectedDieIndex = -1,
                selectedCardIds = emptyList(),
                abilityDicePickerSurvivorId = null,
                abilityDicePickerIndices = emptyList(),
                abilityCardPickerSurvivorId = null,
                abilityCardPickerDieIndex = -1,
                searchBonusPromptSurvivorId = null,
                searchBonusPromptDieIndex = -1,
                searchBonusPromptNoise = 0,
                searchBonusPromptCards = 0,
                searchBonusPromptLabel = "",
                colonyReport = null,
                colonyPhaseSequence = null,
                activeBotBeat = null,
                presentationPaused = false,
                crisisBoardOverlayRound = null,
                starvationPenaltyReport = null,
                moraleTargetedExilePrompt = null,
                lastExileVerdict = null,
                lastRolls = emptyList(),
                searchReveal = emptyList(),
                crisisIntelReveal = emptyList(),
                actionFocus = null,
                botActionNotices = emptyList(),
                botActionNoticeBeatsMs = emptyList(),
                actionStories = emptyList(),
                activeExposureRoll = null,
                pendingExposureRolls = emptyList(),
                isBotThinking = false,
            )
        }
        DowDebug.log(
            DowDebugCategory.SCENARIO,
            "Loaded scenario ${scenario.info.id} — ${scenario.info.titleEn}",
            "group=${scenario.info.group} phase=${state.phase} round=${state.round}/${state.maxRounds} " +
                "active=${state.activePlayer()?.name} scripted=${scenario.scriptedAction?.actionType ?: "none"} " +
                "players=${state.players.joinToString { "${it.name}${if (it.isBot) "(bot)" else ""}" }}",
        )
        if (!state.isOver() && state.activePlayer()?.isBot == true) maybeScheduleBotTurn()
        return true
    }

    /** Executes a scenario's scripted action through the normal accepted-action pipeline. */
    fun debugRunScriptedAction(action: DowAction) {
        if (!DowDebug.isDebugBuild) return
        DowDebug.log(
            DowDebugCategory.SCENARIO,
            "Run scripted action ${action.actionType}",
            "sender=${action.senderId} survivor=${action.survivorId} vs=${action.targetSurvivorId} item=${action.itemId}",
        )
        sendLocalAction(action)
    }

    /** Runs the current board to a natural conclusion with the bot AI (debug helper). */
    fun debugAutoPlayToEnd(seed: Long = 12_345L): DowDebugSimulationResult? {
        if (!DowDebug.isDebugBuild) return null
        val match = _uiState.value.gameState ?: return null
        val result = DowDebugRunner.simulateToEnd(match, seed = seed)
        botTurnJob?.cancel()
        nextBotActionDelayMs = null
        val humanId = _uiState.value.viewingPlayerId.ifBlank {
            match.players.firstOrNull { !it.isBot }?.id ?: match.players.firstOrNull()?.id.orEmpty()
        }
        val human = result.state.playerById(humanId) ?: result.state.players.firstOrNull()
        val selected = human?.livingSurvivors()?.firstOrNull()
        _uiState.update {
            it.copy(
                gameState = result.state.copy(revision = it.gameState?.revision ?: 0),
                viewingPlayerId = humanId,
                privacyCurtainForPlayerId = null,
                bannerMessage = null,
                selectedSurvivorId = selected?.instanceId,
                selectedLocationId = selected?.locationId,
                selectedDieIndex = -1,
                selectedCardIds = emptyList(),
                colonyReport = null,
                colonyPhaseSequence = null,
                activeBotBeat = null,
                actionFocus = null,
                botActionNotices = emptyList(),
                botActionNoticeBeatsMs = emptyList(),
                actionStories = emptyList(),
                activeExposureRoll = null,
                pendingExposureRolls = emptyList(),
                lastRolls = emptyList(),
                searchReveal = emptyList(),
                crisisBoardOverlayRound = null,
                starvationPenaltyReport = null,
                moraleTargetedExilePrompt = null,
                lastExileVerdict = null,
                isBotThinking = false,
            )
        }
        DowDebug.log(
            DowDebugCategory.SCENARIO,
            "Autoplay applied to workspace",
            "steps=${result.steps} rejected=${result.rejected} ended=${result.ended} victory=${result.state.victoryType}",
        )
        return result
    }

    /**
     * Board mode narration drain: advances the bot notice queue without clearing the camera
     * focus, which the board director consumes when its hold ends. Without this the bot loop
     * (gated on notices/focus being read) would stall as soon as the board is open.
     */
    fun consumeBotActionNotice() = _uiState.update {
        if (it.botActionNotices.isEmpty()) it else it.copy(
            botActionNotices = it.botActionNotices.drop(1),
            botActionNoticeBeatsMs = it.botActionNoticeBeatsMs.drop(1),
        )
    }

    fun clearBotActionNotices() = _uiState.update {
        it.copy(botActionNotices = emptyList(), botActionNoticeBeatsMs = emptyList(), actionFocus = null)
    }

    fun dismissActionFocus(sequence: Long) = _uiState.update { state ->
        if (state.actionFocus?.sequence == sequence) state.copy(actionFocus = null) else state
    }

    // -----------------------------------------------------------------------
    // Action dispatch
    // -----------------------------------------------------------------------

    /**
     * Human dice actions never auto-pick a die. Every dispatcher below requires an explicit
     * `selectedDieIndex` from the action-dice tray (or a visibly selected die in the inspector)
     * and rejects the tap with a plain-language banner when no qualifying die is armed.
     */
    private fun viewerForDieChoice(): Pair<DowGameState, DowPlayerState>? {
        val state = _uiState.value
        val match = state.gameState ?: return null
        val viewer = match.playerById(state.viewingPlayerId) ?: match.activePlayer() ?: return null
        return match to viewer
    }

    private fun requireSelectedDie(required: Int, label: String): Int? {
        val (_, viewer) = viewerForDieChoice() ?: return null
        val index = _uiState.value.selectedDieIndex
        val value = viewer.unusedDice.getOrNull(index)
        if (index < 0 || value == null) {
            showBanner("$label: choose which Action Die to spend first (dice tray below).")
            return null
        }
        if (value < required) {
            showBanner("$label needs a die of $required+. The selected die is $value.")
            return null
        }
        return index
    }

    private fun selectedSurvivor(): DowSurvivorState? {
        val (match, viewer) = viewerForDieChoice() ?: return null
        return viewer.survivorById(_uiState.value.selectedSurvivorId)
            ?: viewer.livingSurvivors().firstOrNull()
            ?: match.activePlayer()?.livingSurvivors()?.firstOrNull()
    }

    /**
     * The survivor a travel tap acts for: the explicit selection, else the viewer's first living
     * survivor. This mirrors the inspector, which shows that acting survivor by name.
     */
    private fun actingSurvivorFor(match: DowGameState, viewer: DowPlayerState): DowSurvivorState? =
        viewer.survivorById(_uiState.value.selectedSurvivorId)?.takeIf { !it.isDead }
            ?: viewer.livingSurvivors().firstOrNull()
            ?: match.activePlayer()?.livingSurvivors()?.firstOrNull()

    /**
     * Why this travel tap cannot be sent, or null when it is legal. Capacity is checked here, before
     * the action leaves the device, so the player gets a banner instead of an inspector that
     * appears to do nothing (and never loses a fuel card to a full destination).
     */
    private fun moveBlockedReason(
        match: DowGameState,
        viewer: DowPlayerState,
        survivor: DowSurvivorState,
        destinationId: String,
        fuelItemId: String?,
    ): String? {
        if (destinationId == survivor.locationId) return "That survivor is already at that location."
        if (destinationId == DowBoard.LONE_WOLF_DEN && !viewer.isLoneWolf) {
            return "Only the Lone Wolf may enter the den."
        }
        if (destinationId != DowBoard.COLONY_ID && match.locations[destinationId] == null) {
            return "Unknown destination."
        }
        if (DowEngine.destinationIsFull(match, destinationId)) {
            return DowEngine.destinationFullMessage(match, destinationId)
        }
        if (survivor.movedThisTurn) return "This survivor has already moved this turn."
        if (fuelItemId != null) {
            val fuelCard = DowContent.itemById(fuelItemId)
            if (fuelItemId !in viewer.hand || fuelCard?.playEffect != DowPlayEffect.FUEL_MOVE) {
                return "That fuel card is no longer in your hand."
            }
        }
        return null
    }

    fun moveSelected(destinationId: String, fuelItemId: String? = null) {
        // Tapping a location without a previously selected survivor used to send a null id,
        // which the engine rejected behind the open inspector: it looked like nothing happened.
        val context = viewerForDieChoice() ?: run {
            showBanner("No match is active.")
            return
        }
        val (match, viewer) = context
        val survivor = actingSurvivorFor(match, viewer) ?: run {
            showBanner("No living survivor is available to travel.")
            return
        }
        val blockReason = moveBlockedReason(match, viewer, survivor, destinationId, fuelItemId)
        if (blockReason != null) {
            showBanner(blockReason)
            return
        }
        // Adopt the acting survivor so the board/inspector reflect who actually travelled.
        _uiState.update { it.copy(selectedSurvivorId = survivor.instanceId) }
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.MOVE,
                survivorId = survivor.instanceId,
                destinationId = destinationId,
                itemId = fuelItemId,
                autoPick = false,
            ),
        )
    }

    /** Preferred fuel entry point: spend [itemId] on a MOVE to [destinationId], never on a bank. */
    fun moveWithFuel(itemId: String, destinationId: String) = moveSelected(destinationId, fuelItemId = itemId)

    fun attackZombie() {
        val (_, viewer) = viewerForDieChoice() ?: return
        val survivor = selectedSurvivor() ?: return
        val required = DowEngine.effectiveAttack(_uiState.value.gameState!!, viewer, survivor)
        val die = requireSelectedDie(required, "Attack") ?: return
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.ATTACK_ZOMBIE,
                survivorId = survivor.instanceId,
                dieIndex = die,
                autoPick = false,
            ),
        )
    }

    fun attackSurvivor(targetPlayerId: String, targetSurvivorId: String) {
        val (match, viewer) = viewerForDieChoice() ?: return
        val survivor = selectedSurvivor() ?: return
        val required = DowEngine.effectiveAttack(match, viewer, survivor)
        val die = requireSelectedDie(required, "Attack") ?: return
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.ATTACK_SURVIVOR,
                survivorId = survivor.instanceId,
                targetPlayerId = targetPlayerId,
                targetSurvivorId = targetSurvivorId,
                dieIndex = die,
                autoPick = false,
            ),
        )
    }

    fun attackBandit() {
        val survivor = selectedSurvivor() ?: return
        val die = requireSelectedDie(4, "Attack Bandit") ?: return
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.ATTACK_BANDIT,
                survivorId = survivor.instanceId,
                dieIndex = die,
                autoPick = false,
            ),
        )
    }

    fun search(noise: Int = 0) {
        val survivor = selectedSurvivor() ?: return
        startSearch(survivor.instanceId, noise)
    }

    fun searchWithSurvivor(survivorId: String, noise: Int = 0) {
        if (noise == DowSearchRequests.REPEAT_NOISE_SENTINEL) {
            repeatSearch(survivorId)
            return
        }
        _uiState.update { it.copy(selectedSurvivorId = survivorId) }
        startSearch(survivorId, noise)
    }

    private fun startSearch(survivorId: String, noise: Int) {
        val (match, viewer) = viewerForDieChoice() ?: return
        val survivor = viewer.survivorById(survivorId) ?: return
        val required = DowEngine.effectiveSearch(match, viewer, survivor)
        val die = requireSelectedDie(required, "Search") ?: return
        val offer = DowEngine.searchExtraOffer(match, viewer, survivor)
        if (offer != null) {
            _uiState.update {
                it.copy(
                    selectedSurvivorId = survivorId,
                    searchBonusPromptSurvivorId = survivorId,
                    searchBonusPromptDieIndex = die,
                    searchBonusPromptNoise = noise,
                    searchBonusPromptCards = offer.first,
                    searchBonusPromptLabel = offer.second,
                )
            }
            return
        }
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.SEARCH,
                survivorId = survivorId,
                dieIndex = die,
                noise = noise,
                autoPick = false,
            ),
        )
    }

    /** Player chose whether to spend the optional once-per-round search specialist bonus now. */
    fun confirmSearchBonus(useBonus: Boolean) {
        val state = _uiState.value
        val survivorId = state.searchBonusPromptSurvivorId ?: return
        val die = state.searchBonusPromptDieIndex
        val noise = state.searchBonusPromptNoise
        _uiState.update {
            it.copy(
                searchBonusPromptSurvivorId = null,
                searchBonusPromptDieIndex = -1,
                searchBonusPromptNoise = 0,
                searchBonusPromptCards = 0,
                searchBonusPromptLabel = "",
            )
        }
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.SEARCH,
                survivorId = survivorId,
                dieIndex = die,
                noise = noise,
                useAbilityBonus = useBonus,
                autoPick = false,
            ),
        )
    }

    fun dismissSearchBonusPrompt() = _uiState.update {
        it.copy(
            searchBonusPromptSurvivorId = null,
            searchBonusPromptDieIndex = -1,
            searchBonusPromptNoise = 0,
            searchBonusPromptCards = 0,
            searchBonusPromptLabel = "",
        )
    }

    /**
     * Free repeat draw at the survivor's current outskirt location after a resolved search.
     * No die is required; the engine enforces the four-draw cap, current-actor and pending-search
     * checks and adds the repeat noise token on resolution.
     */
    fun repeatSearch(survivorId: String? = _uiState.value.selectedSurvivorId) {
        val survivor = survivorId ?: selectedSurvivor()?.instanceId ?: return
        _uiState.update { it.copy(selectedSurvivorId = survivor) }
        if (viewerForDieChoice() == null) return
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.REPEAT_SEARCH,
                survivorId = survivor,
                autoPick = false,
            ),
        )
    }

    fun resolveSearch(keepIndex: Int) {
        val pending = _uiState.value.gameState?.pendingSearch
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.RESOLVE_SEARCH,
                survivorId = pending?.survivorId,
                keepIndex = keepIndex,
            ),
        )
    }

    /** Rulebook search step: make noise at the searched location to reveal one more card. */
    fun makeSearchNoise() {
        val pending = _uiState.value.gameState?.pendingSearch ?: return
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.REPEAT_SEARCH,
                survivorId = pending.survivorId,
                autoPick = false,
            ),
        )
    }

    fun dismissCrisisIntelReveal() = _uiState.update { it.copy(crisisIntelReveal = emptyList()) }

    fun drawScavengerGear(survivorId: String? = _uiState.value.selectedSurvivorId) {
        val die = requireSelectedDie(3, "Scavenger Gear") ?: return
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.DRAW_SCAVENGER_GEAR,
                survivorId = survivorId,
                dieIndex = die,
                autoPick = false,
            ),
        )
    }

    fun resolveScavengerGear(keepIndex: Int, equipImmediately: Boolean = false) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.RESOLVE_SCAVENGER_GEAR,
            keepIndex = keepIndex,
            equipImmediately = equipImmediately,
        ),
    )

    fun barricade(entranceIndex: Int = -1) {
        val survivor = selectedSurvivor() ?: return
        val die = requireSelectedDie(1, "Barricade") ?: return
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.BARRICADE,
                survivorId = survivor.instanceId,
                dieIndex = die,
                entranceIndex = entranceIndex,
                autoPick = false,
            ),
        )
    }

    fun cleanWaste() {
        val survivor = selectedSurvivor() ?: return
        val die = requireSelectedDie(1, "Clean Waste") ?: return
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.CLEAN_WASTE,
                survivorId = survivor.instanceId,
                dieIndex = die,
                autoPick = false,
            ),
        )
    }

    fun attract(sourceLocationId: String) {
        val survivor = selectedSurvivor() ?: return
        val die = requireSelectedDie(1, "Attract") ?: return
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.ATTRACT,
                survivorId = survivor.instanceId,
                locationId = sourceLocationId,
                dieIndex = die,
                autoPick = false,
            ),
        )
    }

    fun playItem(itemId: String, targetSurvivorId: String? = null, locationId: String? = null) {
        val item = DowContent.itemById(itemId)
        if (item?.playEffect == DowPlayEffect.FUEL_MOVE) {
            // The HUD item sheet sends the chosen destination through the existing onPlayItem
            // second slot (String?), so a fuel play becomes a real MOVE with this card attached.
            val destinationId = targetSurvivorId?.takeIf { candidate ->
                candidate == DowBoard.COLONY_ID || DowBoard.locationById(candidate) != null
            }
            if (destinationId != null) {
                moveWithFuel(itemId, destinationId)
                return
            }
            val context = viewerForDieChoice()
            val survivor = context?.let { (match, viewer) -> actingSurvivorFor(match, viewer) }
            val hasLegalDestination = context != null && survivor != null &&
                DowEngine.legalMoveDestinations(context.first, context.second, survivor).isNotEmpty()
            showBanner(
                if (hasLegalDestination) {
                    "Fuel is spent by moving: choose a destination for the fuel move. The card was not used."
                } else {
                    "Nowhere to travel: every location is full or this survivor already moved, so the fuel card was not spent."
                },
            )
            return
        }
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.PLAY_ITEM,
                itemId = itemId,
                targetSurvivorId = targetSurvivorId,
                locationId = locationId,
                autoPick = false,
            ),
        )
    }

    fun addSelectedCardsToCrisis() = addCardsToCrisis(_uiState.value.selectedCardIds)

    fun addCardsToCrisis(cardIds: List<String>) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.ADD_TO_CRISIS,
            cardIds = cardIds,
        ),
    )

    fun spendFood(amount: Int, dieIndex: Int) {
        val selected = _uiState.value.selectedDieIndex
        if (selected < 0) {
            showBanner("Spend Food: choose which Action Die to raise first (dice tray below).")
            return
        }
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.SPEND_FOOD,
                amount = amount,
                dieIndex = selected,
                autoPick = false,
            ),
        )
    }

    fun useAbility(survivorId: String) {
        val survivor = abilitySurvivor(survivorId)
        val def = survivor?.let { DowContent.survivorById(it.cardId) }
        // James Meyers rerolls one OR MORE dice: open a multi-select picker instead of
        // dispatching the ability with whatever single die happened to be armed.
        if (def?.abilityKind == DowAbilityKind.REROLL_DICE || def?.id == "fernanda_suarez") {
            openAbilityDicePicker(survivorId, def.name)
            return
        }
        // A single-die reroll ability always targets one specific unused die, even when free.
        // Forwarding -1 for a zero-cost reroll leaves the engine with nothing to reroll.
        val die = when {
            def == null -> -1
            def.abilityKind == DowAbilityKind.REROLL_DIE -> {
                requireSelectedDie(1, def.name) ?: return
            }
            def.abilityCost > 0 -> requireSelectedDie(def.abilityCost, def.name) ?: return
            else -> -1
        }
        if (def?.abilityNeedsCard == true) {
            val viewer = viewerForDieChoice()?.second ?: return
            val eligible = viewer.hand.mapNotNull { DowContent.itemById(it) }.filter { item ->
                item.kind != com.example.games.deadofwinter.model.DowItemKind.EXPERIMENT &&
                    (def.abilityCardKind == null || item.kind == def.abilityCardKind)
            }
            if (eligible.isEmpty()) {
                val label = when (def.abilityCardKind) {
                    com.example.games.deadofwinter.model.DowItemKind.MEDICINE -> "Medicine"
                    com.example.games.deadofwinter.model.DowItemKind.JUNK -> "Junk"
                    else -> "item"
                }
                showBanner("${def.name} needs a $label card from your hand.")
                return
            }
            _uiState.update {
                it.copy(
                    abilityCardPickerSurvivorId = survivorId,
                    abilityCardPickerDieIndex = die,
                )
            }
            return
        }
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = survivorId,
                dieIndex = die,
                autoPick = false,
            ),
        )
    }

    /** Confirms which hand card is spent/used for the pending ability (never auto-picked). */
    fun confirmAbilityCard(itemId: String) {
        val state = _uiState.value
        val survivorId = state.abilityCardPickerSurvivorId ?: return
        val die = state.abilityCardPickerDieIndex
        _uiState.update {
            it.copy(
                abilityCardPickerSurvivorId = null,
                abilityCardPickerDieIndex = -1,
                searchBonusPromptSurvivorId = null,
                searchBonusPromptDieIndex = -1,
                searchBonusPromptNoise = 0,
                searchBonusPromptCards = 0,
                searchBonusPromptLabel = "",
            )
        }
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = survivorId,
                dieIndex = die,
                itemId = itemId,
                autoPick = false,
            ),
        )
    }

    fun dismissAbilityCardPicker() = _uiState.update {
        it.copy(
            abilityCardPickerSurvivorId = null,
            abilityCardPickerDieIndex = -1,
        )
    }

    private fun abilitySurvivor(survivorId: String): DowSurvivorState? =
        selectedSurvivor()?.takeIf { it.instanceId == survivorId }
            ?: _uiState.value.gameState?.let { match ->
                val viewer = match.playerById(_uiState.value.viewingPlayerId) ?: match.activePlayer()
                viewer?.survivorById(survivorId)
            }

    private fun openAbilityDicePicker(survivorId: String, abilityName: String) {
        val viewer = viewerForDieChoice()?.second ?: return
        val def = viewer.survivorById(survivorId)?.let { DowContent.survivorById(it.cardId) }
        val needed = if (def?.id == "fernanda_suarez") 2 else 1
        if (viewer.unusedDice.size < needed) {
            showBanner(
                if (needed == 2) "$abilityName: choose 2 unused action dice."
                else "$abilityName: no unused action dice to reroll.",
            )
            return
        }
        val preselected = _uiState.value.selectedDieIndex
            .takeIf { it in viewer.unusedDice.indices }
        _uiState.update {
            it.copy(
                abilityDicePickerSurvivorId = survivorId,
                abilityDicePickerIndices = listOfNotNull(preselected),
            )
        }
    }

    /** Toggle one unspent die in the multi-die ability picker (James Meyers). */
    fun toggleAbilityDie(index: Int) = _uiState.update { state ->
        if (state.abilityDicePickerSurvivorId == null) {
            state
        } else {
            val viewer = state.gameState?.playerById(state.viewingPlayerId)
            if (viewer == null || index !in viewer.unusedDice.indices) {
                state
            } else {
                val next = if (index in state.abilityDicePickerIndices) {
                    state.abilityDicePickerIndices - index
                } else {
                    state.abilityDicePickerIndices + index
                }
                state.copy(abilityDicePickerIndices = next.sorted())
            }
        }
    }

    fun confirmAbilityDice() {
        val state = _uiState.value
        val survivorId = state.abilityDicePickerSurvivorId ?: return
        val indices = state.abilityDicePickerIndices.distinct().sorted()
        val viewer = viewerForDieChoice()?.second
        val def = viewer?.survivorById(survivorId)?.let { DowContent.survivorById(it.cardId) }
        if (def?.id == "fernanda_suarez") {
            if (indices.size != 2) {
                showBanner("Fernanda Suarez must spend exactly 2 unused action dice.")
                return
            }
        } else if (indices.isEmpty()) {
            showBanner("Choose at least one unused action die to reroll.")
            return
        }
        _uiState.update {
            it.copy(abilityDicePickerSurvivorId = null, abilityDicePickerIndices = emptyList())
        }
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = survivorId,
                dieIndices = indices,
                autoPick = false,
            ),
        )
    }

    fun dismissAbilityDicePicker() = _uiState.update {
        it.copy(abilityDicePickerSurvivorId = null, abilityDicePickerIndices = emptyList())
    }

    fun handOff(fromSurvivorId: String, toSurvivorId: String, itemId: String) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.HAND_OFF,
            survivorId = fromSurvivorId,
            targetSurvivorId = toSurvivorId,
            itemId = itemId,
        ),
    )

    /** Formal Request action: ask a player who shares this survivor's location for a card. */
    fun requestCard(targetPlayerId: String) {
        val survivor = selectedSurvivor() ?: return
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.REQUEST_CARD,
                survivorId = survivor.instanceId,
                targetPlayerId = targetPlayerId,
            ),
        )
    }

    /** Answer a pending request: [itemId] null declines, otherwise that card is handed over. */
    fun respondCardRequest(itemId: String?, fromSurvivorId: String? = null) = sendLocalAction(
        DowAction(
            senderId = localActorId(),
            actionType = DowActionTypes.RESPOND_CARD_REQUEST,
            survivorId = fromSurvivorId,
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

    fun buildImprovement() {
        val survivor = selectedSurvivor() ?: return
        val die = requireSelectedDie(3, "Build Improvement") ?: return
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.BUILD_IMPROVEMENT,
                survivorId = survivor.instanceId,
                dieIndex = die,
                autoPick = false,
            ),
        )
    }

    fun containRaxxon() {
        val survivor = selectedSurvivor() ?: return
        val die = requireSelectedDie(1, "Contain Raxxon") ?: return
        sendLocalAction(
            DowAction(
                senderId = localActorId(),
                actionType = DowActionTypes.CONTAIN_RAXXON,
                survivorId = survivor.instanceId,
                dieIndex = die,
                autoPick = false,
            ),
        )
    }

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
        if (state.colonyReport != null || state.colonyPhaseSequence != null) return
        when (match.modeEnum()) {
            GameMode.PASS_AND_PLAY -> {
                val outcome = DowEngine.applyAction(match, action)
                commitOutcome(outcome, broadcastNearby = false, onlineRoomCode = null, sourceAction = action)
            }
            GameMode.NEARBY_LOCAL -> {
                if (nearbyState.value.role == NearbyRole.HOST) {
                    val authoritativeAction = action.copy(senderId = action.senderId.ifBlank { state.localPlayerId })
                    val outcome = DowEngine.applyAction(match, authoritativeAction)
                    commitOutcome(outcome, broadcastNearby = true, onlineRoomCode = null, sourceAction = authoritativeAction)
                } else {
                    nearbyManager.sendDowActionToHost(DowStateCodec.actionToJson(action.copy(senderId = action.senderId.ifBlank { state.viewingPlayerId })))
                }
            }
            GameMode.ONLINE -> {
                val room = latestOnlineRoom
                if (room == null) return
                val uid = currentOnlineUser()?.uid ?: return
                if (room.hostUid == uid) {
                    val authoritativeAction = action.copy(senderId = uid)
                    val outcome = DowEngine.applyAction(match, authoritativeAction)
                    commitOutcome(outcome, broadcastNearby = false, onlineRoomCode = room.roomCode, sourceAction = authoritativeAction)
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
            DowDebug.log(
                DowDebugCategory.ACTION,
                "Rejected ${sourceAction?.actionType ?: "unknown"} — ${outcome.errorMessage}",
                "sender=${sourceAction?.senderId}",
            )
            _uiState.update { it.copy(bannerMessage = outcome.errorMessage ?: "That action is not allowed.") }
            return
        }
        val previous = _uiState.value.gameState
        val animationsEnabled = _uiState.value.animationsEnabled
        var next = outcome.state
        if (previous != null && next.sessionId == previous.sessionId) {
            next = next.copy(revision = previous.revision + 1)
        }
        // Automatic Crossroads watch: after every accepted turn/action transition, evaluate the
        // armed card and unfold its modal the moment DowCrossroadsEngine criteria match.
        val autoCrossroads = maybeAdvanceCrossroadsAuto(
            state = next,
            selectedSurvivorId = _uiState.value.selectedSurvivorId,
            previous = previous,
        )
        next = autoCrossroads.state
        var viewer = resolveViewer(next, previous)
        var curtain = buildCurtain(next, previous, viewer)
        val humanCount = next.players.count { !it.isBot }
        if (next.modeEnum() == GameMode.PASS_AND_PLAY) {
            val pending = next.pendingExile
            if (pending != null) {
                val waitingHuman = pending.waitingFor.firstOrNull { id -> next.playerById(id)?.isBot == false }
                if (waitingHuman != null) {
                    viewer = waitingHuman
                    // Only show a pass-the-device curtain when multiple humans share the
                    // device and it is not already in the right player's hands.
                    curtain = waitingHuman.takeIf {
                        humanCount > 1 && it != _uiState.value.viewingPlayerId
                    }
                }
            } else if (previous?.pendingExile != null) {
                val active = next.activePlayer()
                if (active != null && !active.isBot) {
                    viewer = active.id
                    curtain = active.id.takeIf {
                        humanCount > 1 && it != _uiState.value.viewingPlayerId
                    }
                }
            } else if (next.pendingCardRequest != null) {
                // Pass the device to the human who has to answer the request, then hand it back.
                val target = next.playerById(next.pendingCardRequest.targetPlayerId)
                if (target != null && !target.isBot) {
                    viewer = target.id
                    curtain = target.id
                }
            } else if (previous?.pendingCardRequest != null) {
                val active = next.activePlayer()
                if (active != null && !active.isBot) {
                    viewer = active.id
                    curtain = active.id.takeIf {
                        humanCount > 1 && it != _uiState.value.viewingPlayerId
                    }
                }
            } else if (next.pendingBite != null) {
                // Pass the device to the human controller who must choose Kill or Roll Exposure.
                val pendingBite = next.pendingBite
                val target = next.playerById(pendingBite.waitingForPlayerId ?: pendingBite.targetPlayerId)
                if (target != null && !target.isBot) {
                    viewer = target.id
                    curtain = target.id.takeIf { humanCount > 1 && it != _uiState.value.viewingPlayerId }
                }
            } else if (previous?.pendingBite != null) {
                val active = next.activePlayer()
                if (active != null && !active.isBot) {
                    viewer = active.id
                    curtain = active.id.takeIf { humanCount > 1 && it != _uiState.value.viewingPlayerId }
                }
            }
            val activeCrossroads = next.activeCrossroads
            if (activeCrossroads != null && next.crossroadsIsVote(activeCrossroads)) {
                val waitingHuman = next.crossroadsWaitingFor(activeCrossroads)
                    .firstOrNull { next.playerById(it)?.isBot == false }
                if (waitingHuman != null) {
                    viewer = waitingHuman
                    curtain = waitingHuman.takeIf { humanCount > 1 && it != _uiState.value.viewingPlayerId }
                }
            } else if (previous?.activeCrossroads != null && activeCrossroads == null) {
                val active = next.activePlayer()
                if (active != null && !active.isBot) {
                    viewer = active.id
                    curtain = active.id.takeIf { humanCount > 1 && it != _uiState.value.viewingPlayerId }
                }
            }
        }
        val newRoundCrisisRevealed = next.currentCrisisId != null && !next.isOver() &&
            (previous == null || next.round > previous.round || next.currentCrisisId != previous.currentCrisisId)
        val moraleAlert = DowColonyFlowEngine.detectMoraleTargetAlert(previous, next, viewer)
        // A lone human in pass-and-play needs to see what each bot just did, one tick at a time.
        val soloHumanTable = next.modeEnum() == GameMode.PASS_AND_PLAY &&
            next.players.count { !it.isBot && !it.isEliminated } == 1
        val botActor = sourceAction?.let { action -> next.playerById(action.senderId)?.takeIf { it.isBot } }
        val botNotice = if (animationsEnabled && soloHumanTable && botActor != null) {
            val (labelEn, labelFa) = DowActionFeedback.label(sourceAction.actionType)
            val locationId = sourceAction.locationId
                ?: sourceAction.destinationId
                ?: botActor.livingSurvivors().firstOrNull()?.locationId
            val survivorDef = sourceAction.survivorId
                ?.let { id -> botActor.survivorById(id) }
                ?.let { survivor -> DowContent.survivorById(survivor.cardId) }
            val previousZombies = previous?.let(DowActionFeedback::totalZombies) ?: DowActionFeedback.totalZombies(next)
            val previousWounds = previous?.let(::totalWounds) ?: totalWounds(next)
            val previousBarricades = previous?.let(::totalBarricades) ?: totalBarricades(next)
            DowBotActionNotice(
                id = ++botNoticeSequence,
                actionType = sourceAction.actionType,
                survivorCardId = survivorDef?.id,
                playerColorIndex = botActor.colorIndex,
                fromLocationId = previous?.playerById(sourceAction.senderId)?.survivorById(sourceAction.survivorId ?: "")?.locationId,
                toLocationId = sourceAction.destinationId ?: locationId,
                zombiesDelta = DowActionFeedback.totalZombies(next) - previousZombies,
                woundsDelta = totalWounds(next) - previousWounds,
                moraleDelta = next.colony.morale - (previous?.colony?.morale ?: next.colony.morale),
                barricadesDelta = totalBarricades(next) - previousBarricades,
                wasteDelta = next.colony.waste.size - (previous?.colony?.waste?.size ?: next.colony.waste.size),
                foodDelta = next.colony.food - (previous?.colony?.food ?: next.colony.food),
                itemId = sourceAction.itemId,
                playerName = botActor.name,
                labelEn = labelEn,
                labelFa = labelFa,
                detailEn = listOfNotNull(
                    locationId?.takeIf { it != DowBoard.COLONY_ID }?.let { DowBoard.nameFor(it, false) },
                    survivorDef?.name,
                ).joinToString(" · "),
                detailFa = listOfNotNull(
                    locationId?.takeIf { it != DowBoard.COLONY_ID }?.let { DowBoard.nameFor(it, true) },
                    survivorDef?.nameFa,
                ).joinToString(" · "),
            )
        } else {
            null
        }
        // Intermediate Crossroads ballots are logged and recorded; the full story card plays once
        // the table vote resolves so it doesn't cover the voting modal.
        val isIntermediateCrossroadsVote = sourceAction?.actionType == DowActionTypes.RESOLVE_CROSSROADS &&
            next.activeCrossroads != null
        // Universal story moment for every accepted action (local human, bot, remote).
        val actionStory = if (animationsEnabled && sourceAction != null && !next.isOver() && !isIntermediateCrossroadsVote) {
            DowActionFeedback.storyFor(
                sequence = ++actionStorySequence,
                previous = previous,
                next = next,
                action = sourceAction,
                outcome = outcome,
                localPlayerId = viewer,
            )
        } else {
            null
        }
        // A fired Crossroads card is a second thing to read, so it earns extra pacing time.
        val crossroadsFired = autoCrossroads.triggered ||
            outcome.triggeredCrossroadsId != null ||
            (next.activeCrossroads?.cardId != previous?.activeCrossroads?.cardId &&
                next.activeCrossroads != null)
        val botBeatMs = DowBotPacing.beatMs(previous, next, crossroadsFired)
        // The beat before the next bot action is the beat of the action that just resolved.
        // Any human action resets the table to the base beat for the next bot turn.
        nextBotActionDelayMs = if (botActor != null) {
            botBeatMs
        } else {
            DowBotPacing.beatMs(actionFocusEnabled = next.settings.actionFocusEnabled)
        }
        // Own actions still publish a focus, tagged with ownAction: the portrait workspace keeps
        // ignoring them (a blocking pulse would eat the next tap), while the board camera
        // animates the local player's own moves too. A Crossroads modal remains the single lead.
        val actedByViewer = sourceAction?.senderId == viewer && next.playerById(viewer)?.isBot != true
        val stageBeat = if (
            animationsEnabled &&
            previous != null &&
            sourceAction != null &&
            !actedByViewer &&
            !next.isOver() &&
            !(autoCrossroads.changed && next.activeCrossroads != null)
        ) {
            DowPacingDirector.extractBotActionBeat(
                previous = previous,
                action = sourceAction,
                outcome = outcome,
                token = ++focusSequence,
                allowRemoteHuman = sourceAction.senderId != viewer,
            )
        } else {
            null
        }
        val focus = if (
            animationsEnabled && next.settings.actionFocusEnabled &&
            sourceAction != null &&
            !(autoCrossroads.changed && next.activeCrossroads != null) &&
            !isIntermediateCrossroadsVote
        ) {
            DowActionFeedback.focusFor(++focusSequence, previous, next, sourceAction)
                ?.copy(ownAction = actedByViewer)
        } else {
            null
        }
        val nextColonySequence = if (outcome.colonyReport != null && animationsEnabled && !next.isOver()) {
            DowColonyPhaseSequence(id = ++focusSequence, report = outcome.colonyReport)
        } else {
            null
        }
        val previousIntel = previous?.playerById(viewer ?: "")?.privateIntel.orEmpty()
        val nextIntel = next.playerById(viewer ?: "")?.privateIntel.orEmpty()
        val revealedIntel = if (nextIntel.size > previousIntel.size) nextIntel.drop(previousIntel.size) else emptyList()
        val effectiveBotNotice = if (stageBeat != null) null else botNotice
        DowDebug.log(
            DowDebugCategory.ENGINE,
            "Commit ${sourceAction?.actionType ?: "state"} rev=${next.revision}",
            "viewer=$viewer curtain=$curtain phase=${next.phase} round=${next.round} " +
                "story=${actionStory?.actionType ?: "-"} storyId=${actionStory?.id ?: "-"} " +
                "botBeat=${stageBeat?.id ?: "-"} focus=${focus?.sequence ?: "-"}",
        )
        _uiState.update {
            it.copy(
                gameState = next,
                viewingPlayerId = viewer,
                privacyCurtainForPlayerId = curtain,
                // Fuel is never banked as a free move anymore; it is spent inside the MOVE action,
                // so no post-play "free move ready" banner is needed.
                bannerMessage = null,
                selectedDieIndex = -1,
                selectedCardIds = emptyList(),
                abilityDicePickerSurvivorId = null,
                abilityDicePickerIndices = emptyList(),
                abilityCardPickerSurvivorId = null,
                abilityCardPickerDieIndex = -1,
                searchBonusPromptSurvivorId = null,
                searchBonusPromptDieIndex = -1,
                searchBonusPromptNoise = 0,
                searchBonusPromptCards = 0,
                searchBonusPromptLabel = "",
                lastRolls = outcome.rolls,
                searchReveal = outcome.searchCards,
                crisisIntelReveal = if (revealedIntel.isNotEmpty()) revealedIntel else it.crisisIntelReveal,
                activeBotBeat = when {
                    next.isOver() || !animationsEnabled -> null
                    stageBeat != null -> stageBeat
                    sourceAction != null -> null
                    else -> it.activeBotBeat
                },
                actionFocus = if (sourceAction != null) focus else it.actionFocus,
                botActionNotices = if (effectiveBotNotice != null) {
                    (it.botActionNotices + effectiveBotNotice).takeLast(6)
                } else {
                    it.botActionNotices
                },
                botActionNoticeBeatsMs = if (effectiveBotNotice != null) {
                    (it.botActionNoticeBeatsMs + botBeatMs).takeLast(6)
                } else {
                    it.botActionNoticeBeatsMs
                },
                actionStories = run {
                    val base = if (curtain != null) {
                        it.actionStories.filter { s -> s.privateToPlayerId == null }
                    } else {
                        it.actionStories.filter { s -> s.privateToPlayerId == null || s.privateToPlayerId == viewer }
                    }
                    val keepNewStory = actionStory != null && (
                        curtain == null || actionStory.privateToPlayerId == null
                    )
                    if (keepNewStory) (base + actionStory!!).takeLast(12) else base
                },
                colonyPhaseSequence = when {
                    next.isOver() -> null
                    outcome.colonyReport != null -> nextColonySequence
                    else -> it.colonyPhaseSequence
                },
                colonyReport = when {
                    next.isOver() -> null
                    outcome.colonyReport != null && !animationsEnabled -> outcome.colonyReport
                    outcome.colonyReport != null -> null
                    else -> it.colonyReport
                },
                starvationPenaltyReport = when {
                    next.isOver() -> null
                    outcome.colonyReport?.starved == true && nextColonySequence == null -> outcome.colonyReport
                    else -> it.starvationPenaltyReport
                },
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
        if (stageBeat != null) {
            scheduleBeatAutoClear(stageBeat)
        } else if (sourceAction != null) {
            botBeatJob?.cancel()
        }
        if (actedByViewer) {
            when (sourceAction.actionType) {
                DowActionTypes.ATTACK_ZOMBIE -> {
                    val prevZombies = previous?.let(DowActionFeedback::totalZombies) ?: 0
                    val nextZombies = DowActionFeedback.totalZombies(next)
                    val killed = (prevZombies - nextZombies).coerceAtLeast(1)
                    _dailyMissionEvents.tryEmit(MissionEvent.DowZombiesEliminated(count = killed))
                }
                DowActionTypes.SEARCH, DowActionTypes.RESOLVE_SEARCH, DowActionTypes.REPEAT_SEARCH -> {
                    _dailyMissionEvents.tryEmit(MissionEvent.DowSuppliesScavenged(count = 1))
                }
                DowActionTypes.ADD_TO_CRISIS -> {
                    val added = sourceAction.cardIds.size.coerceAtLeast(1)
                    _dailyMissionEvents.tryEmit(MissionEvent.DowCrisisContributed(count = added))
                }
            }
        }
        outcome.rolls.forEach { roll ->
            if (roll.face == DowExposureFace.BITTEN.name) playSfx(BoardSfx.TRADE_REJECTED)
            else playSfx(BoardSfx.DICE_ROLL)
        }
        DowActionFeedback.sfxFor(previous, next, sourceAction, outcome).forEach(::playSfx)
        if (autoCrossroads.changed && autoCrossroads.triggered && BoardSfx.DOW_CROSSROADS !in
            DowActionFeedback.sfxFor(previous, next, sourceAction, outcome)
        ) {
            playSfx(BoardSfx.DOW_CROSSROADS)
        }
        if (outcome.gameEnded || next.isOver()) {
            botBeatJob?.cancel()
            playSfx(BoardSfx.MILESTONE_FANFARE)
            maybeEmitCompletion(next)
        }
        syncLocalPersistence(next, viewer)
        if (broadcastNearby && nearbyState.value.role == NearbyRole.HOST) {
            broadcastRedactedNearbyState(next, _uiState.value.nearbyVoiceChatEnabled)
        }
        if (onlineRoomCode != null && latestOnlineRoom?.hostUid == currentOnlineUser()?.uid) {
            viewModelScope.launch {
                publishDowOnlineState(onlineRoomCode, next)
            }
        }
        maybeScheduleBotTurn()
    }

    private suspend fun publishDowOnlineState(
        roomCode: String,
        state: DowGameState,
        updatedRoster: List<LobbySeat>? = null,
        removedMemberUids: List<String> = emptyList(),
    ) {
        val room = latestOnlineRoom
        val hostUid = room?.hostUid ?: _uiState.value.activeOnlineHostUid ?: currentOnlineUser()?.uid.orEmpty()
        val kickedIds = (removedMemberUids + state.players
            .filter { it.replacedByBotReason == "HOST_KICKED" }
            .map { it.id }).toSet()
        val memberUids = (room?.memberUids?.takeIf { it.isNotEmpty() }
            ?: state.players.filter { !it.isBot || it.originalHumanSeat }.map { it.id })
            .filterNot { it in kickedIds }
        val status = if (state.isOver()) "FINISHED" else "IN_PROGRESS"
        val winnerUids = if (status == "FINISHED") state.winnerIds.filter { !it.startsWith("bot_") && it !in kickedIds } else null
        val finishedCount = if (status == "FINISHED") state.players.size else null
        getFirestoreRepo()?.publishHostRawBoardState(
            roomCode = roomCode,
            status = status,
            turnNumber = state.round,
            phase = state.phase,
            revision = state.revision,
            boardMap = DowStateCodec.encodeStateToFirestoreMap(state),
            updatedRoster = updatedRoster,
            gameId = GameCatalog.DEAD_OF_WINTER_ID,
            privateSeatPayloads = DowStateCodec.encodePrivateSeatPayloads(state, memberUids, hostUid),
            winnerUids = winnerUids,
            finishedPlayerCount = finishedCount,
            removedMemberUids = removedMemberUids,
        )
    }

    private data class AutoCrossroadsResult(
        val state: DowGameState,
        val changed: Boolean = false,
        val triggered: Boolean = false,
    )

    /**
     * Draws the turn watch card (if the turn began without one) and re-evaluates its live criteria
     * after each action. The drawer is therefore review/history only: no player taps a Draw button.
     */
    private fun maybeAdvanceCrossroadsAuto(
        state: DowGameState,
        selectedSurvivorId: String?,
        previous: DowGameState? = null,
    ): AutoCrossroadsResult {
        val authoritative = when (state.modeEnum()) {
            GameMode.PASS_AND_PLAY -> true
            GameMode.NEARBY_LOCAL -> nearbyState.value.role == NearbyRole.HOST
            GameMode.ONLINE -> {
                val uid = currentOnlineUser()?.uid
                uid != null && latestOnlineRoom?.hostUid == uid
            }
        }
        if (!authoritative) return AutoCrossroadsResult(state)
        if (!state.settings.crossroadsEnabled || state.isOver()) return AutoCrossroadsResult(state)
        if (state.phaseEnum() != DowPhase.PLAYER_TURNS) return AutoCrossroadsResult(state)
        if (state.pendingSearch != null || state.pendingExile != null || state.pendingBite != null ||
            state.activePanic != null || state.activeCrossroads != null ||
            state.pendingScavenge != null
        ) {
            return AutoCrossroadsResult(state)
        }
        val turnStart = previous == null ||
            previous.round != state.round ||
            previous.activePlayer()?.id != state.activePlayer()?.id
        val outcome = DowEngine.drawOrEvaluateCrossroadsWatch(
            state = state,
            selectedSurvivorId = selectedSurvivorId,
            drawIfMissing = turnStart,
        )
        if (!outcome.accepted || outcome.state == state) return AutoCrossroadsResult(state)
        val updated = outcome.state.copy(revision = state.revision + 1)
        val drew = updated.drawnCrossroadsId != state.drawnCrossroadsId
        return AutoCrossroadsResult(
            state = updated,
            changed = true,
            triggered = drew || updated.activeCrossroads?.cardId != state.activeCrossroads?.cardId,
        )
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

    private fun totalWounds(state: DowGameState): Int =
        state.players.sumOf { player -> player.survivors.sumOf { it.wounds } }

    private fun totalBarricades(state: DowGameState): Int =
        state.locations.values.sumOf { it.barricades } + state.colony.entranceBarricades.sum()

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
            nearbyManager.revokeSeatAndDisconnect(playerId)
            broadcastRedactedNearbyState(updated, _uiState.value.nearbyVoiceChatEnabled)
        }
        latestOnlineRoom?.let { room ->
            if (room.hostUid == currentOnlineUser()?.uid && playerId != room.hostUid) {
                onlineMemberLastSeenMs.remove(playerId)
                viewModelScope.launch {
                    publishDowOnlineState(room.roomCode, updated, removedMemberUids = listOf(playerId))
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
        val crossroadsBotVotePending = state.activeCrossroads?.let { active ->
            state.crossroadsIsVote(active) &&
                state.crossroadsWaitingFor(active).any { state.playerById(it)?.isBot == true }
        } == true

        val shouldRun = botCanVoteExileNow ||
            pendingBiteBot ||
            isColonyPhase ||
            crossroadsBotVotePending ||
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
            // Wait for the visible action and any human decision before changing the board.
            _uiState.first { !DowPresentationGate.blocksBots(it) }
            _uiState.update { it.copy(isBotThinking = true) }
            val decisionState = _uiState.value.gameState
            delay(if (!_uiState.value.animationsEnabled) waitMs else when {
                decisionState?.pendingExile != null -> 1_800L
                decisionState?.activeCrossroads != null || decisionState?.activePanic != null -> 2_600L
                isColonyPhase -> 700L
                else -> DowBotPacing.BOT_THINKING_MS
            })
            _uiState.first { !DowPresentationGate.blocksBots(it) }
            val latest = _uiState.value.gameState ?: return@launch
            val action = DowBotAi.chooseNextAction(latest) ?: run {
                DowDebug.log(DowDebugCategory.BOT, "No AI action available", "phase=${latest.phase} active=${latest.activePlayer()?.id}")
                _uiState.update { it.copy(isBotThinking = false) }
                return@launch
            }
            DowDebug.log(
                DowDebugCategory.BOT,
                "AI chose ${action.actionType}",
                "sender=${action.senderId} survivor=${action.survivorId} dest=${action.destinationId} item=${action.itemId} die=${action.dieIndex}",
            )
            val outcome = DowEngine.applyAction(latest, action)
            if (outcome.accepted) {
                commitOutcome(
                    outcome,
                    broadcastNearby = latest.modeEnum() == GameMode.NEARBY_LOCAL,
                    onlineRoomCode = latestOnlineRoom?.roomCode,
                    sourceAction = action,
                )
            } else {
                DowDebug.log(
                    DowDebugCategory.BOT,
                    "AI action rejected: ${outcome.errorMessage}",
                    "action=${action.actionType} sender=${action.senderId}",
                )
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
        detachOnlineRuntimeForLocalMode()
        val match = DowEngine.createNewMatch(
            seats = nearbyRawSeats.toList(),
            mode = GameMode.NEARBY_LOCAL,
            settings = _uiState.value.settings,
            defaultBotDifficulty = _uiState.value.selectedBotDifficulty,
            sessionId = "dow_nearby_${UUID.randomUUID().toString().take(6)}",
        )
        val initial = maybeAdvanceCrossroadsAuto(match, null).state
        _uiState.update {
            it.copy(
                gameState = initial,
                viewingPlayerId = it.localPlayerId,
                bannerMessage = null,
                privacyCurtainForPlayerId = null,
                selectedSurvivorId = null,
                selectedLocationId = null,
                crisisBoardOverlayRound = if (initial.currentCrisisId != null) initial.round else null,
            )
        }
        nearbyManager.lockMatchSeats(
            allowedHumanPlayerIds = initial.players.filterNot { it.isBot }.map { it.id }.toSet(),
            botPlayerIds = initial.players.filter { it.isBot }.map { it.id }.toSet(),
        )
        nearbyManager.updateHostMatchStatus(true)
        broadcastRedactedNearbyState(initial, _uiState.value.nearbyVoiceChatEnabled)
        if (initial.activeCrossroads != null) playSfx(BoardSfx.DOW_CROSSROADS)
        maybeScheduleBotTurn()
    }

    private fun broadcastRedactedNearbyState(state: DowGameState, voiceChatEnabled: Boolean? = null) {
        val endpoints = nearbyState.value.connectedEndpoints.keys.toList()
        if (endpoints.isEmpty()) return
        endpoints.forEach { epId ->
            val viewerId = nearbyEndpointToPlayerId[epId]
            nearbyManager.sendDowStateToEndpoint(
                endpointId = epId,
                dowStateJson = DowStateCodec.stateToRedactedJson(state, viewerPlayerId = viewerId),
                voiceChatEnabled = voiceChatEnabled,
            )
        }
    }

    private fun observeNearbyPackets() {
        viewModelScope.launch {
            nearbyManager.incomingPackets.collect { (endpointId, packet) ->
                if (packet.gameId != GameCatalog.DEAD_OF_WINTER_ID) return@collect
                when (packet.type) {
                    "HELLO" -> handleNearbyHello(endpointId, packet)
                    "ROSTER_SYNC" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        val roster = packet.roster.orEmpty()
                        _uiState.update {
                            it.copy(
                                nearbyRoster = roster,
                                nearbyVoiceChatEnabled = packet.voiceChatEnabled ?: it.nearbyVoiceChatEnabled,
                            )
                        }
                    }
                    "SEAT_ASSIGNED" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        val assigned = packet.assignedPlayerId ?: return@collect
                        _uiState.update { it.copy(localPlayerId = assigned, viewingPlayerId = assigned) }
                    }
                    "JOIN_REJECTED" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        showBanner(packet.noticeMessage ?: "The host rejected the connection.")
                        nearbyManager.stopAll()
                    }
                    "STATE_SYNC" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        val json = packet.dowStateJson ?: return@collect
                        val decoded = DowStateCodec.stateFromJson(json) ?: return@collect
                        val current = _uiState.value.gameState
                        if (current != null && decoded.sessionId == current.sessionId && decoded.revision <= current.revision) return@collect
                        val newCrisisRevealed = decoded.currentCrisisId != null && !decoded.isOver() &&
                            (current == null || decoded.round > current.round || decoded.currentCrisisId != current.currentCrisisId)
                        val nearbyMoraleAlert = DowColonyFlowEngine.detectMoraleTargetAlert(current, decoded, _uiState.value.localPlayerId)
                        val nearbyRemoteBeat = if (current != null && _uiState.value.animationsEnabled && !decoded.isOver()) {
                            DowPacingDirector.extractRemoteStateBeat(
                                previous = current,
                                next = decoded,
                                localPlayerId = _uiState.value.localPlayerId,
                                token = ++focusSequence,
                            )
                        } else {
                            null
                        }
                        val nearbyStory = if (nearbyRemoteBeat != null && _uiState.value.animationsEnabled && !decoded.isOver()) {
                            DowActionFeedback.storyForBeat(
                                sequence = ++actionStorySequence,
                                previous = current,
                                next = decoded,
                                beat = nearbyRemoteBeat,
                                localPlayerId = _uiState.value.localPlayerId,
                            )
                        } else {
                            null
                        }
                        _uiState.update {
                            it.copy(
                                gameState = decoded,
                                viewingPlayerId = it.localPlayerId,
                                privacyCurtainForPlayerId = null,
                                actionStories = if (nearbyStory != null) {
                                    (it.actionStories + nearbyStory).takeLast(12)
                                } else {
                                    it.actionStories
                                },
                                activeBotBeat = when {
                                    decoded.isOver() || !it.animationsEnabled -> null
                                    nearbyRemoteBeat != null -> nearbyRemoteBeat
                                    else -> it.activeBotBeat
                                },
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
                        if (nearbyRemoteBeat != null) {
                            scheduleBeatAutoClear(nearbyRemoteBeat)
                        }
                        if (current != null) {
                            DowActionFeedback.sfxFor(current, decoded, null, DowActionOutcome(decoded)).forEach(::playSfx)
                        }
                        if (decoded.isOver()) maybeEmitCompletion(decoded)
                    }
                    "PLAYER_ACTION" -> {
                        if (nearbyState.value.role != NearbyRole.HOST) return@collect
                        val boundSenderId = nearbyEndpointToPlayerId[endpointId] ?: return@collect
                        val actionJson = packet.dowActionJson ?: return@collect
                        val decodedAction = DowStateCodec.actionFromJson(actionJson) ?: return@collect
                        val action = decodedAction.copy(senderId = boundSenderId)
                        val current = _uiState.value.gameState ?: return@collect
                        val targetPlayer = current.playerById(boundSenderId)
                        if (targetPlayer == null || (targetPlayer.isBot && targetPlayer.replacedByBotReason == null)) {
                            return@collect
                        }
                        if (action.actionType == DowActionTypes.RECLAIM_SEAT) {
                            val restored = DowEngine.reclaimSeatFromBot(current, boundSenderId)
                            _uiState.update { it.copy(gameState = restored) }
                            broadcastRedactedNearbyState(restored)
                            return@collect
                        }
                        val outcome = DowEngine.applyAction(current, action)
                        commitOutcome(outcome, broadcastNearby = true, onlineRoomCode = null, sourceAction = action)
                    }
                }
            }
        }
    }

    private fun handleNearbyHello(endpointId: String, packet: com.example.core.multiplayer.nearby.NearbyWirePacket) {
        if (nearbyState.value.role != NearbyRole.HOST) return
        val playerId = packet.senderPlayerId ?: return
        val state = _uiState.value
        val match = state.gameState
        if (match != null && match.modeEnum() == GameMode.NEARBY_LOCAL) {
            val player = match.playerById(playerId)
            val isPureBotSeat = player != null && player.isBot && player.replacedByBotReason == null
            if (player != null && !isPureBotSeat && playerId != state.localPlayerId) {
                nearbyEndpointToPlayerId[endpointId] = playerId
                val remapped = match.copy(
                    players = match.players.map {
                        if (it.id == playerId) it.copy(isBot = false, replacedByBotReason = null, disconnectedAtEpochMs = null) else it
                    },
                )
                _uiState.update { it.copy(gameState = remapped) }
                nearbyManager.sendSeatAssigned(endpointId, GameCatalog.DEAD_OF_WINTER_ID, playerId)
                nearbyManager.sendDowStateToEndpoint(
                    endpointId,
                    DowStateCodec.stateToRedactedJson(remapped, viewerPlayerId = playerId),
                )
                maybeScheduleBotTurn()
            } else {
                nearbyManager.sendJoinRejected(
                    endpointId,
                    GameCatalog.DEAD_OF_WINTER_ID,
                    "This match is already in progress and that seat cannot be claimed.",
                )
                nearbyManager.disconnectEndpoint(endpointId)
            }
            return
        }
        nearbyEndpointToPlayerId[endpointId] = playerId
        if (nearbyRawSeats.none { it.id == playerId } && nearbyRawSeats.size < 5) {
            val used = nearbyRawSeats.map { it.colorIndex }.toSet()
            val color = (0..4).firstOrNull { it !in used } ?: nearbyRawSeats.size
            nearbyRawSeats.add(
                LobbySeat(
                    id = playerId,
                    name = packet.senderName ?: "Survivor",
                    colorIndex = color,
                    avatarId = packet.senderAvatarId ?: 0,
                    onlineUid = null,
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
                    broadcastRedactedNearbyState(disconnected)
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
            broadcastRedactedNearbyState(updated)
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
                latestOnlineRoom = room.copy(status = "IN_PROGRESS", revision = match.revision, roster = seats)
                val initial = maybeAdvanceCrossroadsAuto(match, null).state
                publishDowOnlineState(room.roomCode, initial, updatedRoster = seats)
                latestOnlineRoom = room.copy(status = "IN_PROGRESS", revision = initial.revision, roster = seats)
                onlineMemberLastSeenMs.clear()
                val now = System.currentTimeMillis()
                seats.filter { it.id != uid }.forEach { onlineMemberLastSeenMs[it.id] = now }
                _uiState.update {
                    it.copy(
                        gameState = initial,
                        viewingPlayerId = uid,
                        activeOnlineRoomCode = room.roomCode,
                        activeOnlineHostUid = uid,
                        isStartingOnlineMatch = false,
                        privacyCurtainForPlayerId = null,
                        crisisBoardOverlayRound = if (initial.currentCrisisId != null) initial.round else null,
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

    private fun detachOnlineRuntimeForLocalMode() {
        onlineActionsJob?.cancel()
        onlineHeartbeatJob?.cancel()
        onlineWatchdogJob?.cancel()
        onlineMemberLastSeenMs.clear()
        latestOnlineRoom = null
        processedOnlineActionIds.clear()
        _uiState.update { it.copy(activeOnlineRoomCode = null, activeOnlineHostUid = null, isStartingOnlineMatch = false) }
    }

    fun syncOnlineRoom(room: OnlineRoomSummary?) {
        val existing = _uiState.value.gameState
        if (room == null || room.gameId != GameCatalog.DEAD_OF_WINTER_ID) {
            if (existing == null || existing.modeEnum() == GameMode.ONLINE) {
                onlineActionsJob?.cancel()
                onlineHeartbeatJob?.cancel()
                onlineWatchdogJob?.cancel()
                onlineMemberLastSeenMs.clear()
                latestOnlineRoom = null
                processedOnlineActionIds.clear()
                _uiState.update {
                    it.copy(
                        gameState = if (existing?.modeEnum() == GameMode.ONLINE) null else it.gameState,
                        activeOnlineRoomCode = null,
                        activeOnlineHostUid = null,
                        isStartingOnlineMatch = false,
                    )
                }
            }
            return
        }
        if (existing != null && existing.modeEnum() != GameMode.ONLINE) {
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
        if (current != null && current.modeEnum() != GameMode.ONLINE) return
        if (current != null && decoded.sessionId == current.sessionId && decoded.revision <= current.revision) return
        val uid = currentOnlineUser()?.uid ?: _uiState.value.localPlayerId
        val newOnlineCrisisRevealed = decoded.currentCrisisId != null && !decoded.isOver() &&
            (current == null || decoded.round > current.round || decoded.currentCrisisId != current.currentCrisisId)
        val onlineMoraleAlert = DowColonyFlowEngine.detectMoraleTargetAlert(current, decoded, uid)
        val onlineRemoteBeat = if (current != null && _uiState.value.animationsEnabled && !decoded.isOver()) {
            DowPacingDirector.extractRemoteStateBeat(
                previous = current,
                next = decoded,
                localPlayerId = uid,
                token = ++focusSequence,
            )
        } else {
            null
        }
        val onlineStory = if (onlineRemoteBeat != null && _uiState.value.animationsEnabled && !decoded.isOver()) {
            DowActionFeedback.storyForBeat(
                sequence = ++actionStorySequence,
                previous = current,
                next = decoded,
                beat = onlineRemoteBeat,
                localPlayerId = uid,
            )
        } else {
            null
        }
        _uiState.update {
            it.copy(
                gameState = decoded,
                viewingPlayerId = uid,
                privacyCurtainForPlayerId = null,
                actionStories = if (onlineStory != null) {
                    (it.actionStories + onlineStory).takeLast(12)
                } else {
                    it.actionStories
                },
                activeBotBeat = when {
                    decoded.isOver() || !it.animationsEnabled -> null
                    onlineRemoteBeat != null -> onlineRemoteBeat
                    else -> it.activeBotBeat
                },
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
        if (onlineRemoteBeat != null) {
            scheduleBeatAutoClear(onlineRemoteBeat)
        }
        if (current != null) {
            DowActionFeedback.sfxFor(current, decoded, null, DowActionOutcome(decoded)).forEach(::playSfx)
        }
        if (room.hostUid == uid) {
            startHostOnlineActionProcessor(room.roomCode)
            ensureOnlineWatchdog(room.roomCode)
        } else {
            startOnlineHeartbeat(room)
            val localSeat = decoded.playerById(uid)
            val needsReclaim = !decoded.isOver() && localSeat != null && (
                (localSeat.isBot && localSeat.originalHumanSeat && localSeat.replacedByBotReason != "HOST_KICKED") ||
                    localSeat.disconnectedAtEpochMs != null
                )
            if (needsReclaim) {
                reclaimLocalOnlineSeat(room)
            }
        }
        if (decoded.isOver()) maybeEmitCompletion(decoded)
    }

    fun reclaimLocalOnlineSeat(roomOverride: OnlineRoomSummary? = null) {
        val room = roomOverride ?: latestOnlineRoom ?: return
        val uid = currentOnlineUser()?.uid ?: return
        if (room.hostUid == uid) return
        val repo = getFirestoreRepo() ?: return
        val nowMs = System.currentTimeMillis()
        if (!onlineReclaimThrottle.tryAcquire(room.roomCode, nowMs)) return
        viewModelScope.launch {
            val result = repo.submitRawRoomAction(
                room = room,
                actionType = DowActionTypes.RECLAIM_SEAT,
                payloadMap = mapOf("ts" to nowMs),
            )
            if (result.isFailure) {
                onlineReclaimThrottle.onSubmitFailure(room.roomCode)
            }
        }
    }

    internal class OnlineReclaimThrottle(private val cooldownMs: Long = 3_000L) {
        private var lastRoomCode: String? = null
        private var lastRequestMs: Long = 0L

        fun tryAcquire(roomCode: String, nowMs: Long): Boolean {
            if (lastRoomCode == roomCode && lastRequestMs > 0L && nowMs - lastRequestMs < cooldownMs) {
                return false
            }
            lastRoomCode = roomCode
            lastRequestMs = nowMs
            return true
        }

        fun onSubmitFailure(roomCode: String) {
            if (lastRoomCode == roomCode) {
                lastRequestMs = 0L
            }
        }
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
            val liveState = _uiState.value.gameState
            val senderSeat = liveState?.playerById(envelope.senderUid)
            if (senderSeat == null || senderSeat.replacedByBotReason == "HOST_KICKED") {
                getFirestoreRepo()?.markActionProcessed(room.roomCode, envelope.actionId)
                return@forEach
            }
            val action = DowStateCodec.decodeAction(
                actionId = envelope.actionId,
                senderUid = envelope.senderUid,
                actionType = envelope.action.actionType,
                payload = envelope.rawPayload,
            )
            if (action.actionType == DowActionTypes.RECLAIM_SEAT) {
                val current = _uiState.value.gameState
                onlineMemberLastSeenMs[envelope.senderUid] = System.currentTimeMillis()
                if (current != null && senderSeat.replacedByBotReason != "HOST_KICKED" &&
                    (senderSeat.originalHumanSeat || senderSeat.disconnectedAtEpochMs != null)
                ) {
                    val restored = DowEngine.reclaimSeatFromBot(current, envelope.senderUid)
                    if (restored != current) {
                        _uiState.update { it.copy(gameState = restored) }
                        publishDowOnlineState(room.roomCode, restored)
                    }
                }
                getFirestoreRepo()?.markActionProcessed(room.roomCode, envelope.actionId)
                return@forEach
            }
            if (senderSeat.isBot) {
                getFirestoreRepo()?.markActionProcessed(room.roomCode, envelope.actionId)
                return@forEach
            }
            if (action.actionType == DowActionTypes.HEARTBEAT) {
                onlineMemberLastSeenMs[envelope.senderUid] = System.currentTimeMillis()
                val current = _uiState.value.gameState
                if (current != null && senderSeat.disconnectedAtEpochMs != null) {
                    val reconnected = DowEngine.markPlayerReconnected(current, envelope.senderUid)
                    if (reconnected != current) {
                        _uiState.update { it.copy(gameState = reconnected) }
                        publishDowOnlineState(room.roomCode, reconnected)
                    }
                }
                getFirestoreRepo()?.markActionProcessed(room.roomCode, envelope.actionId)
                return@forEach
            }
            if (action.actionType == DowActionTypes.DISCONNECT) {
                val current = _uiState.value.gameState
                if (current != null) {
                    val disconnected = DowEngine.markPlayerDisconnected(current, envelope.senderUid, System.currentTimeMillis())
                    _uiState.update { it.copy(gameState = disconnected) }
                    publishDowOnlineState(room.roomCode, disconnected)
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
            commitOutcome(outcome, broadcastNearby = false, onlineRoomCode = room.roomCode, sourceAction = action)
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
                if (current.modeEnum() != GameMode.ONLINE || current.sessionId != roomCode) break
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
                    publishDowOnlineState(roomCode, next)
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

    private fun syncLocalPersistence(state: DowGameState, viewer: String, immediate: Boolean = false) {
        if (state.modeEnum() != GameMode.PASS_AND_PLAY) return
        if (state.isOver()) {
            matchStore.clearLocalMatch(GameCatalog.DEAD_OF_WINTER_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return
        }
        val summary = ActiveMatchPersistenceStore.buildDowSummary(state, viewer)
        val json = DowStateCodec.stateToJson(state)
        val record = SavedLocalMatchRecord(summary, json)
        _uiState.update { it.copy(savedLocalMatch = summary) }
        if (immediate) {
            runCatching { matchStore.saveLocalMatch(record) }
        } else {
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { matchStore.saveLocalMatch(record) }
            }
        }
    }

    fun persistActiveMatchOnBackground() {
        val state = _uiState.value
        val match = state.gameState ?: return
        if (match.modeEnum() == GameMode.PASS_AND_PLAY && !match.isOver()) {
            syncLocalPersistence(match, state.viewingPlayerId, immediate = true)
        }
    }

    fun resumeSavedLocalMatch(): Boolean {
        val record = matchStore.loadLocalMatch(GameCatalog.DEAD_OF_WINTER_ID) ?: return false
        val decoded = DowStateCodec.stateFromJson(record.stateJson) ?: run {
            matchStore.clearLocalMatch(GameCatalog.DEAD_OF_WINTER_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        if (decoded.phaseEnum() == DowPhase.GAME_OVER || decoded.modeEnum() != GameMode.PASS_AND_PLAY) {
            matchStore.clearLocalMatch(GameCatalog.DEAD_OF_WINTER_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        val viewer = when {
            decoded.activePlayer()?.isBot == false -> decoded.activePlayer()!!.id
            !record.summary.viewingPlayerId.isNullOrBlank() &&
                decoded.players.any { it.id == record.summary.viewingPlayerId && !it.isBot } ->
                record.summary.viewingPlayerId
            else -> firstHumanViewer(decoded)
        }
        botTurnJob?.cancel()
        nearbyWatchdogJob?.cancel()
        onlineActionsJob?.cancel()
        onlineHeartbeatJob?.cancel()
        onlineWatchdogJob?.cancel()
        latestOnlineRoom = null
        processedOnlineActionIds.clear()
        _uiState.update {
            it.copy(
                gameState = decoded,
                viewingPlayerId = viewer,
                privacyCurtainForPlayerId = if (decoded.players.count { p -> !p.isBot } > 1) viewer else null,
                bannerMessage = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                savedLocalMatch = record.summary,
                selectedSurvivorId = null,
                selectedLocationId = null,
                selectedDieIndex = -1,
                selectedCardIds = emptyList(),
                abilityDicePickerSurvivorId = null,
                abilityDicePickerIndices = emptyList(),
                abilityCardPickerSurvivorId = null,
                abilityCardPickerDieIndex = -1,
                searchBonusPromptSurvivorId = null,
                searchBonusPromptDieIndex = -1,
                searchBonusPromptNoise = 0,
                searchBonusPromptCards = 0,
                searchBonusPromptLabel = "",
                colonyReport = null,
                colonyPhaseSequence = null,
                activeBotBeat = null,
                presentationPaused = false,
                crisisBoardOverlayRound = null,
                moraleTargetedExilePrompt = null,
                lastExileVerdict = null,
                searchReveal = emptyList(),
                crisisIntelReveal = emptyList(),
                actionFocus = null,
                botActionNotices = emptyList(),
                botActionNoticeBeatsMs = emptyList(),
                actionStories = emptyList(),
                activeExposureRoll = null,
                pendingExposureRolls = emptyList(),
                isBotThinking = false,
            )
        }
        nextBotActionDelayMs = null
        val resumed = maybeAdvanceCrossroadsAuto(decoded, null).state
        if (resumed != decoded) _uiState.update { it.copy(gameState = resumed) }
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
                abilityDicePickerSurvivorId = null,
                abilityDicePickerIndices = emptyList(),
                abilityCardPickerSurvivorId = null,
                abilityCardPickerDieIndex = -1,
                searchBonusPromptSurvivorId = null,
                searchBonusPromptDieIndex = -1,
                searchBonusPromptNoise = 0,
                searchBonusPromptCards = 0,
                searchBonusPromptLabel = "",
                colonyReport = null,
                colonyPhaseSequence = null,
                activeBotBeat = null,
                presentationPaused = false,
                crisisBoardOverlayRound = null,
                moraleTargetedExilePrompt = null,
                lastExileVerdict = null,
                searchReveal = emptyList(),
                crisisIntelReveal = emptyList(),
                actionFocus = null,
                botActionNotices = emptyList(),
                botActionNoticeBeatsMs = emptyList(),
                actionStories = emptyList(),
                activeExposureRoll = null,
                pendingExposureRolls = emptyList(),
                isBotThinking = false,
            )
        }
        nextBotActionDelayMs = null
        nearbyManager.stopAll()
    }

    fun onAppForegrounded() {
        val activeMatch = _uiState.value.gameState
        if (activeMatch != null && !activeMatch.isOver() && botTurnJob?.isActive != true) {
            maybeScheduleBotTurn()
        }
        latestOnlineRoom?.let { room ->
            val uid = currentOnlineUser()?.uid
            val isActiveOnlineMatch = activeMatch != null &&
                activeMatch.modeEnum() == GameMode.ONLINE &&
                activeMatch.sessionId == room.roomCode &&
                !activeMatch.isOver()
            if (isActiveOnlineMatch && room.status == "IN_PROGRESS" && uid != null) {
                if (room.hostUid == uid) {
                    if (onlineActionsJob?.isActive != true) {
                        startHostOnlineActionProcessor(room.roomCode)
                    }
                    if (onlineWatchdogJob?.isActive != true) {
                        ensureOnlineWatchdog(room.roomCode)
                    }
                } else {
                    if (onlineHeartbeatJob?.isActive != true) {
                        startOnlineHeartbeat(room)
                    }
                    val localSeat = activeMatch.playerById(uid)
                    val needsReclaim = localSeat != null && (
                        (localSeat.isBot && localSeat.originalHumanSeat && localSeat.replacedByBotReason != "HOST_KICKED") ||
                            localSeat.disconnectedAtEpochMs != null
                        )
                    if (needsReclaim) {
                        reclaimLocalOnlineSeat(room)
                    }
                }
            }
        }
    }

    private fun maybeEmitCompletion(state: DowGameState) {
        if (state.modeEnum() == GameMode.NEARBY_LOCAL && nearbyState.value.role == NearbyRole.HOST) {
            nearbyManager.updateHostMatchStatus(false)
        }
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
