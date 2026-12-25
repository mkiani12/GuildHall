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
import com.example.core.preparation.GamePreparationAction
import com.example.core.preparation.GamePreparationCodec
import com.example.core.preparation.GamePreparationEngine
import com.example.core.preparation.GamePreparationState
import com.example.core.preparation.PreparationActionTypes
import com.example.core.preparation.PreparationPhase
import com.example.core.profile.UserPreferencesStore
import com.example.core.registry.GameCatalog
import com.example.core.storage.ActiveMatchPersistenceStore
import com.example.core.storage.SavedLocalMatchRecord
import com.example.core.storage.SavedLocalMatchSummary
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.profile.PlayerNameUtils
import com.example.games.mars.engine.MarsBotAi
import com.example.games.mars.engine.MarsDisconnectManager
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsActionKind
import com.example.games.mars.model.MarsAward
import com.example.games.mars.model.MarsLifecycleActionTypes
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
    val preludeEnabled: Boolean = false,
    val bonusExpansionsEnabled: Boolean = false,
    val draftEnabled: Boolean = true,
    val passAndPlaySeats: List<LobbySeat> = listOf(
        LobbySeat("mp1", "Director", 0, ready = true, host = true, avatarId = 0, isBot = false),
        LobbySeat("mp2", "Ares Dynamics", 1, ready = true, host = false, avatarId = 6, isBot = true),
        LobbySeat("mp3", "Helios Corp", 2, ready = true, host = false, avatarId = 12, isBot = true),
    ),
    // Nearby Local Setup
    val nearbyRoster: List<LobbySeat> = emptyList(),
    val nearbyVoiceChatEnabled: Boolean = true,
    // Toggleable Game Preparation Stage
    val preparationStageEnabled: Boolean = false,
    val activePreparation: GamePreparationState? = null,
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
    val savedLocalMatch: SavedLocalMatchSummary? = null,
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

    fun encodeRedactedState(state: MarsMatchState, viewerPlayerId: String?): String {
        val isGameOver = state.phase == MarsPhase.MARS_GAME_OVER
        val redactedPrompt = state.pendingPrompt?.let { prompt ->
            val canSeePromptDetails = isGameOver || (
                viewerPlayerId != null && (
                    prompt.playerId == viewerPlayerId ||
                        state.players.any { it.id == prompt.playerId && it.onlineUid == viewerPlayerId }
                )
            )
            if (canSeePromptDetails) {
                prompt
            } else {
                prompt.copy(candidateCardIds = emptyList())
            }
        }
        val redacted = state.copy(
            deckIds = List(state.deckIds.size) { idx -> "HIDDEN_DECK_$idx" },
            preludeDeckIds = emptyList(),
            seed = 0L,
            pendingPrompt = redactedPrompt,
            players = state.players.map { p ->
                val canSee = isGameOver || (viewerPlayerId != null && (p.id == viewerPlayerId || p.onlineUid == viewerPlayerId))
                if (canSee) {
                    p.copy(onlineUid = null)
                } else {
                    p.copy(
                        onlineUid = null,
                        handCardIds = List(p.handCardIds.size) { idx -> "HIDDEN_${p.id}_$idx" },
                        offeredCorpIds = emptyList(),
                        offeredCardIds = emptyList(),
                        offeredPreludeIds = emptyList(),
                        pendingPreludeIds = emptyList(),
                        draftPackIds = emptyList(),
                        draftPickedIds = emptyList(),
                        draftSubmittedPickId = null,
                    )
                }
            },
        )
        return encodeState(redacted)
    }

    fun encodeBoardMap(state: MarsMatchState): Map<String, Any> = mapOf(
        "marsStateJson" to encodeRedactedState(state, viewerPlayerId = null),
        "publicRedacted" to true,
    )

    fun encodePrivateSeatPayloads(
        state: MarsMatchState,
        memberUids: List<String>,
        hostUid: String,
    ): Map<String, Map<String, Any>> = memberUids
        .filter { it.isNotBlank() && !it.startsWith("bot_") }
        .distinct()
        .associateWith { uid ->
            val json = if (uid == hostUid) {
                encodeState(state)
            } else {
                encodeRedactedState(state, viewerPlayerId = uid)
            }
            mapOf("marsStateJson" to json)
        }
}

class MarsSessionViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val ONLINE_HEARTBEAT_INTERVAL_MS = 20_000L
        private const val ONLINE_DISCONNECT_STALE_MS = 35_000L
        private const val WATCHDOG_TICK_MS = 1_000L

        val SEAT_COLORS = listOf(
            0xFFE08E45L, // Terracotta Copper
            0xFF3FA9F5L, // Orbital Cerulean
            0xFF4CC97EL, // Biosphere Emerald
            0xFFE05263L, // Crimson Mars
            0xFFB07CE8L, // Phobos Violet
        )
    }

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

    private val _uiState = MutableStateFlow(MarsUiState())
    val uiState: StateFlow<MarsUiState> = _uiState.asStateFlow()

    val nearbyState: StateFlow<NearbyConnectionUiState> = nearbyManager.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NearbyConnectionUiState())

    private val _missionEvents = MutableSharedFlow<MissionEvent>(extraBufferCapacity = 32)
    val missionEvents: SharedFlow<MissionEvent> = _missionEvents.asSharedFlow()

    private val _matchCompletions = MutableSharedFlow<MarsMatchCompletionSummary>(extraBufferCapacity = 8)
    val matchCompletions: SharedFlow<MarsMatchCompletionSummary> = _matchCompletions.asSharedFlow()

    private var botTurnJob: Job? = null
    private var prepBotJob: Job? = null
    private var onlineActionsJob: Job? = null
    private var disconnectWatchdogJob: Job? = null
    private var onlineHeartbeatJob: Job? = null
    private var latestOnlineRoom: OnlineRoomSummary? = null
    private val processedOnlineActionIds = mutableSetOf<String>()
    private val recordedCompletedSessionIds = mutableSetOf<String>()
    private val onlineMemberLastSeenMs = mutableMapOf<String, Long>()
    private val nearbyEndpointToPlayerId = mutableMapOf<String, String>()
    private val nearbyRawSeats = mutableListOf<LobbySeat>()
    private val isStartingOnlineMatch = AtomicBoolean(false)

    init {
        viewModelScope.launch {
            val persistentId = prefs.getOrCreateDevicePlayerId()
            val storedName = prefs.displayName.first().trim().ifBlank { "Mission Director" }
            val storedAvatar = prefs.avatarId.first()
            val savedSummary = withContext(Dispatchers.IO) {
                matchStore.loadLocalMatchSummary(GameCatalog.MARS_ID)
            }
            _uiState.update { cur ->
                val updatedSeats = if (cur.matchState == null) {
                    cur.passAndPlaySeats.mapIndexed { idx, seat ->
                        if (idx == 0 && !seat.isBot) seat.copy(name = storedName, avatarId = storedAvatar) else seat
                    }
                } else cur.passAndPlaySeats
                cur.copy(
                    localPlayerId = if (cur.matchState == null) persistentId else cur.localPlayerId,
                    localDisplayName = storedName,
                    localAvatarId = storedAvatar,
                    passAndPlaySeats = updatedSeats,
                    savedLocalMatch = cur.savedLocalMatch ?: savedSummary,
                )
            }
        }
        observeNearbyEvents()
        observeNearbyDisconnects()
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

    fun setPreludeEnabled(enabled: Boolean) {
        _uiState.update { it.copy(preludeEnabled = enabled) }
    }

    fun setBonusExpansionsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(bonusExpansionsEnabled = enabled) }
    }

    fun setDraftEnabled(enabled: Boolean) {
        _uiState.update { it.copy(draftEnabled = enabled) }
    }

    fun setPreparationStageEnabled(enabled: Boolean) {
        val ui = _uiState.value
        _uiState.update { it.copy(preparationStageEnabled = enabled) }
        if (nearbyManager.state.value.role == NearbyRole.HOST && ui.matchState == null && ui.activePreparation == null) {
            val reconciled = nearbyRawSeats.distinctBy { it.id }.take(5).ifEmpty { ui.nearbyRoster }
            nearbyManager.broadcastRoster(
                roster = reconciled,
                voiceChatEnabled = ui.nearbyVoiceChatEnabled,
                prepEnabled = enabled,
            )
        }
    }

    private fun beginLocalPreparation(seats: List<LobbySeat>, mode: MarsPlayMode) {
        prepBotJob?.cancel()
        val initial = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.MARS_ID,
            mode = mode.name,
            seats = seats,
        )
        _uiState.update { it.copy(activePreparation = initial, bannerMessage = null) }
        if (mode == MarsPlayMode.NEARBY_LOCAL && nearbyManager.state.value.role == NearbyRole.HOST) {
            nearbyManager.broadcastPreparationState(
                gameId = GameCatalog.MARS_ID,
                prepStateJson = GamePreparationCodec.encodeState(initial),
                voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
            )
        }
        schedulePrepBotIfNeeded(initial)
    }

    private fun applyAuthoritativePreparation(nextPrep: GamePreparationState) {
        _uiState.update { it.copy(activePreparation = nextPrep, bannerMessage = null) }
        if (nextPrep.mode == MarsPlayMode.NEARBY_LOCAL.name && nearbyManager.state.value.role == NearbyRole.HOST) {
            nearbyManager.broadcastPreparationState(
                gameId = GameCatalog.MARS_ID,
                prepStateJson = GamePreparationCodec.encodeState(nextPrep),
                voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
            )
        }
        schedulePrepBotIfNeeded(nextPrep)
    }

    private fun schedulePrepBotIfNeeded(prep: GamePreparationState) {
        val isHostOrPnp = prep.mode == MarsPlayMode.PASS_AND_PLAY.name ||
            (prep.mode == MarsPlayMode.NEARBY_LOCAL.name && nearbyManager.state.value.role == NearbyRole.HOST)
        if (!isHostOrPnp) return
        val botAction = GamePreparationEngine.nextBotAction(prep) ?: return
        prepBotJob?.cancel()
        prepBotJob = viewModelScope.launch {
            delay(360L)
            val latest = _uiState.value.activePreparation ?: return@launch
            if (latest.prepId != prep.prepId || latest.revision != prep.revision) return@launch
            GamePreparationEngine.applyAction(latest, botAction)
                .onSuccess { updated ->
                    sharedSoundManager?.play(BoardSfx.BUTTON_CLICK)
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
        if (prep.mode == MarsPlayMode.NEARBY_LOCAL.name && nearbyManager.state.value.role != NearbyRole.HOST) {
            if (seatId != _uiState.value.localPlayerId) return
            nearbyManager.sendPreparationActionToHost(GameCatalog.MARS_ID, GamePreparationCodec.encodeAction(action))
            sharedSoundManager?.play(BoardSfx.DICE_ROLL)
            return
        }
        GamePreparationEngine.applyAction(prep, action)
            .onSuccess { updated ->
                sharedSoundManager?.play(BoardSfx.DICE_ROLL)
                applyAuthoritativePreparation(updated)
            }
            .onFailure { err -> _uiState.update { it.copy(bannerMessage = err.message ?: "Unable to roll die.") } }
    }

    fun rollAllPendingPreparationDice() {
        val prep = _uiState.value.activePreparation ?: return
        if (prep.mode != MarsPlayMode.PASS_AND_PLAY.name) return
        GamePreparationEngine.rollAllPendingInRound(prep)
            .onSuccess { updated ->
                sharedSoundManager?.play(BoardSfx.DICE_ROLL)
                applyAuthoritativePreparation(updated)
            }
            .onFailure { err -> _uiState.update { it.copy(bannerMessage = err.message ?: "Unable to roll remaining dice.") } }
    }

    fun pickPreparationColor(seatId: String, colorIndex: Int) {
        val prep = _uiState.value.activePreparation ?: return
        val action = GamePreparationAction(
            seatId = seatId,
            type = PreparationActionTypes.PICK_COLOR,
            colorIndex = colorIndex,
        )
        if (prep.mode == MarsPlayMode.NEARBY_LOCAL.name && nearbyManager.state.value.role != NearbyRole.HOST) {
            if (seatId != _uiState.value.localPlayerId) return
            nearbyManager.sendPreparationActionToHost(GameCatalog.MARS_ID, GamePreparationCodec.encodeAction(action))
            sharedSoundManager?.play(BoardSfx.BUTTON_CLICK)
            return
        }
        GamePreparationEngine.applyAction(prep, action)
            .onSuccess { updated ->
                sharedSoundManager?.play(BoardSfx.BUTTON_CLICK)
                applyAuthoritativePreparation(updated)
            }
            .onFailure { err -> _uiState.update { it.copy(bannerMessage = err.message ?: "Unable to pick color.") } }
    }

    fun cancelPreparation() {
        prepBotJob?.cancel()
        val prev = _uiState.value.activePreparation
        _uiState.update { it.copy(activePreparation = null) }
        if (prev?.mode == MarsPlayMode.NEARBY_LOCAL.name && nearbyManager.state.value.role == NearbyRole.HOST) {
            nearbyManager.broadcastPreparationState(
                gameId = GameCatalog.MARS_ID,
                prepStateJson = null,
                voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
            )
        }
    }

    fun launchPreparedMatch() {
        val prep = _uiState.value.activePreparation ?: return
        if (prep.phaseEnum() != PreparationPhase.ORDER_REVEAL) return
        val finalSeats = GamePreparationEngine.buildFinalOrderedSeats(prep)
        prepBotJob?.cancel()
        when (prep.mode) {
            MarsPlayMode.PASS_AND_PLAY.name -> startLocalMatch(overrideSeats = finalSeats)
            MarsPlayMode.NEARBY_LOCAL.name -> {
                if (nearbyManager.state.value.role == NearbyRole.HOST) {
                    startNearbyMatch(overrideSeats = finalSeats)
                }
            }
        }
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
                    avatarId = (idx * 5) % 30,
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

    fun updatePassAndPlaySeatAvatar(index: Int, avatarId: Int) {
        val clamped = avatarId.coerceIn(0, 29)
        _uiState.update { cur ->
            cur.copy(
                passAndPlaySeats = cur.passAndPlaySeats.mapIndexed { idx, seat ->
                    if (idx == index) seat.copy(avatarId = clamped) else seat
                },
            )
        }
    }

    fun cyclePassAndPlaySeatColor(index: Int) {
        _uiState.update { cur ->
            val currentColor = cur.passAndPlaySeats.getOrNull(index)?.colorIndex ?: return@update cur
            val nextColor = (currentColor + 1) % SEAT_COLORS.size
            val swapIdx = cur.passAndPlaySeats.indexOfFirst { it.colorIndex == nextColor && it != cur.passAndPlaySeats[index] }
            cur.copy(
                passAndPlaySeats = cur.passAndPlaySeats.mapIndexed { idx, seat ->
                    when {
                        idx == index -> seat.copy(colorIndex = nextColor)
                        idx == swapIdx -> seat.copy(colorIndex = currentColor)
                        else -> seat
                    }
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

    private fun deduplicateLobbySeats(seats: List<LobbySeat>): List<LobbySeat> =
        PlayerNameUtils.deduplicateNames(
            items = seats,
            nameSelector = { it.name },
            fallbackPrefix = "Corp",
            updater = { seat, finalName -> seat.copy(name = finalName) },
        )

    fun startLocalMatch(overrideSeats: List<LobbySeat>? = null) {
        val ui = _uiState.value
        if (!ui.isSoloSelected && overrideSeats == null && ui.preparationStageEnabled && ui.passAndPlaySeats.size >= 2) {
            val prepSeats = deduplicateLobbySeats(
                ui.passAndPlaySeats.mapIndexed { idx, seat ->
                    seat.copy(
                        id = if (idx == 0 && !seat.isBot) ui.localPlayerId else seat.id,
                        name = seat.name.ifBlank { "Corp ${idx + 1}" },
                    )
                },
            )
            beginLocalPreparation(prepSeats, MarsPlayMode.PASS_AND_PLAY)
            return
        }
        val rawSeats = if (ui.isSoloSelected) {
            listOf(
                MarsSeatConfig(
                    id = ui.localPlayerId,
                    name = ui.localDisplayName,
                    avatarId = ui.localAvatarId,
                    colorHex = SEAT_COLORS[0],
                    isBot = false,
                ),
            )
        } else if (overrideSeats != null) {
            overrideSeats.map { seat ->
                MarsSeatConfig(
                    id = seat.id,
                    name = seat.name.ifBlank { "Corp" },
                    avatarId = seat.avatarId,
                    colorHex = SEAT_COLORS[seat.colorIndex.coerceIn(0, SEAT_COLORS.lastIndex)],
                    isBot = seat.isBot,
                )
            }
        } else {
            ui.passAndPlaySeats.mapIndexed { idx, seat ->
                MarsSeatConfig(
                    id = if (idx == 0) ui.localPlayerId else seat.id,
                    name = seat.name.ifBlank { "Corp ${idx + 1}" },
                    avatarId = seat.avatarId,
                    colorHex = SEAT_COLORS[seat.colorIndex.coerceIn(0, SEAT_COLORS.lastIndex)],
                    isBot = seat.isBot,
                )
            }
        }
        val seats = PlayerNameUtils.deduplicateNames(
            items = rawSeats,
            nameSelector = { it.name },
            fallbackPrefix = "Corp",
            updater = { s, finalName -> s.copy(name = finalName) },
        )
        val mode = if (ui.isSoloSelected) MarsPlayMode.SOLO_14_GEN else MarsPlayMode.PASS_AND_PLAY
        val match = MarsRulesEngine.createMatch(
            matchId = "mars_${UUID.randomUUID().toString().take(10)}",
            mode = mode,
            seats = seats,
            corporateEra = ui.corporateEraEnabled,
            draftEnabled = ui.draftEnabled,
            preludeEnabled = ui.preludeEnabled,
            bonusExpansionsEnabled = ui.bonusExpansionsEnabled,
        )
        val initialViewId = seats.firstOrNull { !it.isBot }?.id ?: seats.first().id
        sharedSoundManager?.play(BoardSfx.MILESTONE_FANFARE)
        _uiState.update {
            it.copy(
                activePreparation = null,
                matchState = match,
                viewingPlayerId = initialViewId,
                privacyCurtainForPlayerId = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                selectedTab = MarsDeckTab.HAND,
                bannerMessage = null,
            )
        }
        syncLocalPersistence(match, initialViewId)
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
                prepEnabled = _uiState.value.preparationStageEnabled,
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
            avatarId = (idx * 7) % 30,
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

    fun reconnectToNearbyMatch() {
        val state = _uiState.value.matchState ?: return
        if (state.mode != MarsPlayMode.NEARBY_LOCAL || nearbyManager.state.value.role == NearbyRole.HOST) return
        viewModelScope.launch {
            val persistentId = _uiState.value.localPlayerId.ifBlank { prefs.getOrCreateDevicePlayerId() }
            val ui = _uiState.value
            nearbyManager.startQuickReconnect(
                guestDisplayName = ui.localDisplayName,
                playerId = persistentId,
                avatarId = ui.localAvatarId,
                gameId = GameCatalog.MARS_ID,
                onlineUid = currentOnlineUser()?.uid,
            )
        }
    }

    fun startNearbyMatch(overrideSeats: List<LobbySeat>? = null) {
        if (nearbyManager.state.value.role != NearbyRole.HOST) return
        val ui = _uiState.value
        val roster = deduplicateLobbySeats(overrideSeats ?: ui.nearbyRoster)
        if (roster.size < 2) {
            _uiState.update { it.copy(bannerMessage = "Need at least 2 players (or add an AI bot).") }
            return
        }
        if (overrideSeats == null && ui.preparationStageEnabled) {
            beginLocalPreparation(roster, MarsPlayMode.NEARBY_LOCAL)
            return
        }
        val seats = roster.map { s ->
            MarsSeatConfig(
                id = s.id,
                name = s.name,
                avatarId = s.avatarId,
                colorHex = SEAT_COLORS[s.colorIndex.coerceIn(0, SEAT_COLORS.lastIndex)],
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
            preludeEnabled = ui.preludeEnabled,
            bonusExpansionsEnabled = ui.bonusExpansionsEnabled,
        )
        sharedSoundManager?.play(BoardSfx.MILESTONE_FANFARE)
        nearbyManager.lockMatchSeats(
            allowedHumanPlayerIds = match.players.filterNot { it.isBot }.map { it.id }.toSet(),
            botPlayerIds = match.players.filter { it.isBot }.map { it.id }.toSet(),
        )
        nearbyManager.updateHostMatchStatus(inMatch = true)
        _uiState.update {
            it.copy(
                activePreparation = null,
                matchState = match,
                viewingPlayerId = ui.localPlayerId,
                privacyCurtainForPlayerId = null,
                bannerMessage = null,
            )
        }
        broadcastRedactedNearbyState(match, ui.nearbyVoiceChatEnabled)
        ensureDisconnectWatchdogRunning()
        scheduleBotsIfNeeded(match)
    }

    private fun broadcastRedactedNearbyState(state: MarsMatchState, voiceChatEnabled: Boolean? = null) {
        val endpoints = nearbyManager.state.value.connectedEndpoints.keys.toList()
        if (endpoints.isEmpty()) return
        endpoints.forEach { epId ->
            val viewerId = nearbyEndpointToPlayerId[epId]
            nearbyManager.sendMarsStateToEndpoint(
                endpointId = epId,
                marsStateJson = MarsStateCodec.encodeRedactedState(state, viewerPlayerId = viewerId),
                voiceChatEnabled = voiceChatEnabled,
            )
        }
    }

    fun stopNearbySession() {
        prepBotJob?.cancel()
        disconnectWatchdogJob?.cancel()
        nearbyManager.stopAll()
        nearbyRawSeats.clear()
        nearbyEndpointToPlayerId.clear()
        _uiState.update { it.copy(nearbyRoster = emptyList(), activePreparation = null) }
    }

    private fun syncNearbyRosterHost() {
        val ui = _uiState.value
        val reconciled = deduplicateLobbySeats(nearbyRawSeats.distinctBy { it.id }.take(5))
        _uiState.update { it.copy(nearbyRoster = reconciled) }
        nearbyManager.broadcastRoster(
            roster = reconciled,
            voiceChatEnabled = ui.nearbyVoiceChatEnabled,
            prepEnabled = ui.preparationStageEnabled,
        )
    }

    private fun observeNearbyDisconnects() {
        viewModelScope.launch {
            nearbyManager.disconnectedEndpoints.collect { endpointId ->
                if (nearbyManager.state.value.role != NearbyRole.HOST) return@collect
                val pid = nearbyEndpointToPlayerId.remove(endpointId) ?: return@collect
                if (nearbyEndpointToPlayerId.values.any { it == pid }) return@collect
                val active = _uiState.value.matchState
                if (active != null && active.mode == MarsPlayMode.NEARBY_LOCAL && active.phase != MarsPhase.MARS_GAME_OVER) {
                    val marked = MarsDisconnectManager.markPlayerDisconnected(active, pid)
                    if (marked.revision != active.revision) {
                        val targetName = active.playerById(pid)?.name ?: "Player"
                        _uiState.update {
                            it.copy(
                                matchState = marked,
                                bannerMessage = "$targetName disconnected (1:30 countdown to Smart Bot).",
                            )
                        }
                        broadcastRedactedNearbyState(
                            marked,
                            _uiState.value.nearbyVoiceChatEnabled,
                        )
                        ensureDisconnectWatchdogRunning()
                    }
                } else {
                    nearbyRawSeats.removeAll { it.id == pid && !it.host }
                    val hadPrep = _uiState.value.activePreparation != null
                    _uiState.update { it.copy(activePreparation = null) }
                    syncNearbyRosterHost()
                    if (hadPrep) {
                        nearbyManager.broadcastPreparationState(
                            gameId = GameCatalog.MARS_ID,
                            prepStateJson = null,
                            voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
                        )
                    }
                }
            }
        }
    }

    private fun observeNearbyEvents() {
        viewModelScope.launch {
            nearbyManager.incomingPackets.collect { (endpointId, packet) ->
                if (packet.gameId != GameCatalog.MARS_ID) return@collect
                when (packet.type) {
                    "HELLO" -> {
                        if (nearbyManager.state.value.role == NearbyRole.HOST) {
                            val pid = packet.senderPlayerId ?: "guest_${endpointId.take(6)}"
                            val incomingName = packet.senderName ?: "Guest"
                            val incomingAvatar = packet.senderAvatarId ?: 1
                            val voiceEnabled = _uiState.value.nearbyVoiceChatEnabled
                            val existingMatch = _uiState.value.matchState
                            if (existingMatch != null) {
                                val hostPid = _uiState.value.localPlayerId
                                val candidates = existingMatch.players.map { p ->
                                    NearbySeatReconciler.LiveSeatCandidate(
                                        playerId = p.id,
                                        name = p.name,
                                        avatarId = p.avatarId,
                                        isHost = p.id == hostPid,
                                        isBot = p.isBot,
                                        isOriginalHumanSeat = !p.isBot || p.replacedByBotFromHuman,
                                        isDisconnected = p.disconnectedAtEpochMs != null || p.isBot,
                                        isEliminated = false,
                                    )
                                }
                                when (
                                    val match = NearbySeatReconciler.resolveLiveMatchReconnect(
                                        seats = candidates,
                                        incomingPlayerId = pid,
                                        incomingName = incomingName,
                                        incomingAvatarId = incomingAvatar,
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
                                                gameId = GameCatalog.MARS_ID,
                                                message = "Seat identity verification failed.",
                                            )
                                            nearbyManager.disconnectEndpoint(endpointId)
                                            return@collect
                                        }
                                        nearbyEndpointToPlayerId.entries.removeAll { it.value == canonicalId && it.key != endpointId }
                                        nearbyEndpointToPlayerId[endpointId] = canonicalId

                                        val seat = existingMatch.playerById(canonicalId)
                                        val restored = if (seat != null && seat.isBot && seat.replacedByBotFromHuman) {
                                            MarsDisconnectManager.reclaimSeatFromBot(existingMatch, canonicalId)
                                        } else {
                                            MarsDisconnectManager.markPlayerReconnected(existingMatch, canonicalId)
                                        }
                                        if (restored.revision != existingMatch.revision) {
                                            _uiState.update { it.copy(matchState = restored) }
                                            broadcastRedactedNearbyState(restored, voiceEnabled)
                                            scheduleBotsIfNeeded(restored)
                                        }
                                        nearbyManager.sendSeatAssigned(endpointId, GameCatalog.MARS_ID, canonicalId)
                                        nearbyManager.sendMarsStateToEndpoint(
                                            endpointId,
                                            MarsStateCodec.encodeRedactedState(restored, viewerPlayerId = canonicalId),
                                            voiceEnabled,
                                        )
                                    }
                                    NearbySeatReconciler.LiveReconnectMatch.RejectedAlreadyInProgress -> {
                                        nearbyManager.sendJoinRejected(endpointId, GameCatalog.MARS_ID, "Match already started.")
                                        nearbyManager.disconnectEndpoint(endpointId)
                                    }
                                }
                            } else if (nearbyRawSeats.size >= 5 && nearbyRawSeats.none { it.id == pid }) {
                                nearbyManager.sendJoinRejected(endpointId, GameCatalog.MARS_ID, "Table is full (max 5).")
                                nearbyManager.disconnectEndpoint(endpointId)
                            } else {
                                nearbyEndpointToPlayerId.entries.removeAll { it.value == pid && it.key != endpointId }
                                nearbyEndpointToPlayerId[endpointId] = pid
                                nearbyManager.replacePlayerEndpoint(pid, endpointId)
                                val updated = NearbySeatReconciler.upsertLobbySeat(
                                    currentSeats = nearbyRawSeats.toList(),
                                    incomingPlayerId = pid,
                                    incomingName = incomingName,
                                    incomingAvatarId = incomingAvatar,
                                    maxPlayers = 5,
                                    incomingOnlineUid = packet.senderOnlineUid,
                                )
                                nearbyRawSeats.clear()
                                nearbyRawSeats.addAll(updated)
                                nearbyManager.sendSeatAssigned(endpointId, GameCatalog.MARS_ID, pid)
                                syncNearbyRosterHost()
                                _uiState.value.activePreparation?.let { currentPrep ->
                                    val valid = currentPrep.seats.any { it.seatId == pid }
                                    if (!valid) {
                                        _uiState.update { it.copy(activePreparation = null) }
                                        nearbyManager.broadcastPreparationState(
                                            GameCatalog.MARS_ID,
                                            null,
                                            voiceEnabled,
                                        )
                                    } else {
                                        nearbyManager.sendPreparationStateToEndpoint(
                                            endpointId = endpointId,
                                            gameId = GameCatalog.MARS_ID,
                                            prepStateJson = GamePreparationCodec.encodeState(currentPrep),
                                            voiceChatEnabled = voiceEnabled,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    "ROSTER_SYNC" -> {
                        if (nearbyManager.state.value.role != NearbyRole.GUEST || endpointId != nearbyManager.state.value.hostEndpointId) return@collect
                        val roster = packet.roster ?: return@collect
                        _uiState.update {
                            it.copy(
                                nearbyRoster = roster,
                                nearbyVoiceChatEnabled = packet.voiceChatEnabled ?: it.nearbyVoiceChatEnabled,
                                preparationStageEnabled = packet.prepEnabled ?: it.preparationStageEnabled,
                            )
                        }
                    }
                    "PREP_SYNC" -> {
                        if (nearbyManager.state.value.role == NearbyRole.GUEST && endpointId == nearbyManager.state.value.hostEndpointId) {
                            val decodedPrep = packet.prepStateJson
                                ?.takeIf { it.isNotBlank() }
                                ?.let { GamePreparationCodec.decodeState(it) }
                            _uiState.update {
                                it.copy(
                                    activePreparation = decodedPrep,
                                    nearbyVoiceChatEnabled = packet.voiceChatEnabled ?: it.nearbyVoiceChatEnabled,
                                )
                            }
                        }
                    }
                    "PREP_ACTION" -> {
                        if (nearbyManager.state.value.role == NearbyRole.HOST) {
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
                                    sharedSoundManager?.play(BoardSfx.BUTTON_CLICK)
                                    applyAuthoritativePreparation(updated)
                                }
                        }
                    }
                    "SEAT_ASSIGNED" -> {
                        if (nearbyManager.state.value.role != NearbyRole.GUEST || endpointId != nearbyManager.state.value.hostEndpointId) return@collect
                        val assigned = packet.assignedPlayerId ?: return@collect
                        _uiState.update { it.copy(localPlayerId = assigned, viewingPlayerId = assigned) }
                    }
                    "STATE_SYNC" -> {
                        if (nearbyManager.state.value.role == NearbyRole.HOST) return@collect
                        val hostEp = nearbyManager.state.value.hostEndpointId
                        if (hostEp != null && endpointId != hostEp) return@collect
                        val raw = packet.marsStateJson ?: return@collect
                        val decoded = MarsStateCodec.decodeState(raw) ?: return@collect
                        val prev = _uiState.value.matchState
                        if (prev != null && prev.matchId == decoded.matchId && decoded.revision <= prev.revision) return@collect
                        _uiState.update {
                            it.copy(
                                activePreparation = null,
                                matchState = decoded,
                                viewingPlayerId = it.localPlayerId,
                                nearbyVoiceChatEnabled = packet.voiceChatEnabled ?: it.nearbyVoiceChatEnabled,
                            )
                        }
                        maybeEmitMatchCompletion(decoded)
                    }
                    "PLAYER_ACTION" -> {
                        if (nearbyManager.state.value.role == NearbyRole.HOST) {
                            val boundPlayerId = nearbyEndpointToPlayerId[endpointId] ?: return@collect
                            val raw = packet.marsActionJson ?: return@collect
                            val action = MarsStateCodec.decodeAction(raw) ?: return@collect
                            applyAuthoritativeAction(action.copy(playerId = boundPlayerId))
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
            onlineHeartbeatJob?.cancel()
            onlineHeartbeatJob = null
            disconnectWatchdogJob?.cancel()
            disconnectWatchdogJob = null
            onlineMemberLastSeenMs.clear()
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
            onlineHeartbeatJob?.cancel()
            disconnectWatchdogJob?.cancel()
            onlineMemberLastSeenMs.clear()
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
                    val nowMs = System.currentTimeMillis()
                    decoded.players.filter { !it.isBot && it.id != uid }.forEach {
                        onlineMemberLastSeenMs.putIfAbsent(it.id, nowMs)
                    }
                    scheduleBotsIfNeeded(decoded)
                }
            }
        }

        if (room.status == "IN_PROGRESS") {
            if (room.hostUid == uid) {
                if (onlineActionsJob?.isActive != true) {
                    startHostOnlineActionObserver(room.roomCode)
                }
                ensureDisconnectWatchdogRunning()
            } else {
                startOnlineClientHeartbeat(room)
            }
        } else {
            onlineHeartbeatJob?.cancel()
            disconnectWatchdogJob?.cancel()
        }
    }

    fun startOnlineMatchAsHost(
        room: OnlineRoomSummary,
        overrideSeats: List<LobbySeat>? = null,
    ) {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        if (room.hostUid != uid || room.gameId != GameCatalog.MARS_ID || room.status != "LOBBY") return
        if (!isStartingOnlineMatch.compareAndSet(false, true)) return
        val ui = _uiState.value
        val sourceRoster = deduplicateLobbySeats(overrideSeats ?: room.roster)
        val seats = sourceRoster.map { seat ->
            MarsSeatConfig(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                colorHex = SEAT_COLORS[seat.colorIndex.coerceIn(0, SEAT_COLORS.lastIndex)],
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
            mode = MarsPlayMode.ONLINE,
            seats = seats,
            corporateEra = ui.corporateEraEnabled,
            draftEnabled = ui.draftEnabled,
            preludeEnabled = ui.preludeEnabled,
            bonusExpansionsEnabled = ui.bonusExpansionsEnabled,
        )
        latestOnlineRoom = room
        val nowMs = System.currentTimeMillis()
        onlineMemberLastSeenMs.clear()
        match.players.filter { !it.isBot && it.id != uid }.forEach { onlineMemberLastSeenMs[it.id] = nowMs }
        viewModelScope.launch {
            try {
                val status = if (match.phase == MarsPhase.MARS_GAME_OVER) "FINISHED" else "IN_PROGRESS"
                val memberUids = room.memberUids.ifEmpty { match.players.filter { !it.isBot }.map { it.id } }
                repo.publishHostRawBoardState(
                    roomCode = room.roomCode,
                    status = status,
                    turnNumber = match.generation.coerceIn(1, 500),
                    phase = match.phase.name,
                    revision = match.revision,
                    boardMap = MarsStateCodec.encodeBoardMap(match),
                    updatedRoster = sourceRoster.ifEmpty { null },
                    gameId = GameCatalog.MARS_ID,
                    privateSeatPayloads = MarsStateCodec.encodePrivateSeatPayloads(match, memberUids, room.hostUid),
                ).onSuccess {
                    sharedSoundManager?.play(BoardSfx.MILESTONE_FANFARE)
                    _uiState.update {
                        it.copy(
                            matchState = match,
                            viewingPlayerId = uid,
                            activeOnlineRoomCode = room.roomCode,
                            activeOnlineHostUid = room.hostUid,
                        )
                    }
                    startHostOnlineActionObserver(room.roomCode)
                    ensureDisconnectWatchdogRunning()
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

    private fun startOnlineClientHeartbeat(room: OnlineRoomSummary) {
        if (onlineHeartbeatJob?.isActive == true && latestOnlineRoom?.roomCode == room.roomCode) return
        val repo = getFirestoreRepo() ?: return
        onlineHeartbeatJob?.cancel()
        onlineHeartbeatJob = viewModelScope.launch {
            while (true) {
                val activeRoom = latestOnlineRoom ?: break
                val state = _uiState.value.matchState
                if (state?.mode != MarsPlayMode.ONLINE || state.phase == MarsPhase.MARS_GAME_OVER) break
                repo.submitRawRoomAction(
                    room = activeRoom,
                    actionType = MarsLifecycleActionTypes.HEARTBEAT,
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
                val state = cur.matchState ?: break
                if (state.phase == MarsPhase.MARS_GAME_OVER) break

                val isAuthoritativeHost = when (state.mode) {
                    MarsPlayMode.NEARBY_LOCAL -> nearbyManager.state.value.role == NearbyRole.HOST
                    MarsPlayMode.ONLINE -> cur.activeOnlineHostUid == currentOnlineUser()?.uid
                    else -> false
                }
                if (!isAuthoritativeHost) break

                val nowMs = System.currentTimeMillis()
                var updated = state

                if (state.mode == MarsPlayMode.ONLINE) {
                    val hostUid = cur.activeOnlineHostUid
                    for (player in updated.players) {
                        if (player.id == hostUid || player.isBot || player.disconnectedAtEpochMs != null) continue
                        val lastSeen = onlineMemberLastSeenMs[player.id]
                        if (lastSeen != null && (nowMs - lastSeen) >= ONLINE_DISCONNECT_STALE_MS) {
                            updated = MarsDisconnectManager.markPlayerDisconnected(updated, player.id, nowMs)
                        }
                    }
                }

                updated = MarsDisconnectManager.processExpiredDisconnects(updated, nowMs)

                if (updated.revision != state.revision) {
                    _uiState.update { it.copy(matchState = updated) }
                    if (updated.mode == MarsPlayMode.NEARBY_LOCAL) {
                        broadcastRedactedNearbyState(updated, cur.nearbyVoiceChatEnabled)
                    } else if (updated.mode == MarsPlayMode.ONLINE) {
                        cur.activeOnlineRoomCode?.let { code -> commitOnlineStateToFirestore(code, updated) }
                    }
                    scheduleBotsIfNeeded(updated)
                }
            }
        }
    }

    private fun startHostOnlineActionObserver(roomCode: String) {
        onlineActionsJob?.cancel()
        val repo = getFirestoreRepo() ?: return
        onlineActionsJob = viewModelScope.launch {
            repo.observeRoomActions(roomCode)
                .catch { e ->
                    val fsErr = generateSequence(e) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && e is CancellationException) throw e
                }
                .collect { actions ->
                    val nowMs = System.currentTimeMillis()
                    for (env in actions) {
                        if (env.processed || env.actionId in processedOnlineActionIds) continue
                        processedOnlineActionIds += env.actionId
                        val currentMatch = _uiState.value.matchState
                        val senderSeat = currentMatch?.playerById(env.senderUid)
                        if (senderSeat == null || senderSeat.hostKicked) {
                            repo.markActionProcessed(roomCode, env.actionId)
                            continue
                        }
                        val actionType = env.action.actionType
                        when (actionType) {
                            MarsLifecycleActionTypes.HEARTBEAT -> {
                                onlineMemberLastSeenMs[env.senderUid] = nowMs
                                val cur = _uiState.value.matchState ?: continue
                                val seat = cur.playerById(env.senderUid)
                                val patched = if (seat != null && seat.isBot && seat.replacedByBotFromHuman && !seat.hostKicked) {
                                    MarsDisconnectManager.reclaimSeatFromBot(cur, env.senderUid)
                                } else {
                                    MarsDisconnectManager.markPlayerReconnected(cur, env.senderUid)
                                }
                                if (patched.revision != cur.revision) {
                                    _uiState.update { it.copy(matchState = patched) }
                                    commitOnlineStateToFirestore(roomCode, patched)
                                    scheduleBotsIfNeeded(patched)
                                }
                            }
                            MarsLifecycleActionTypes.DISCONNECT -> {
                                onlineMemberLastSeenMs.remove(env.senderUid)
                                val cur = _uiState.value.matchState ?: continue
                                val patched = MarsDisconnectManager.markPlayerDisconnected(cur, env.senderUid, nowMs)
                                if (patched.revision != cur.revision) {
                                    _uiState.update { it.copy(matchState = patched) }
                                    commitOnlineStateToFirestore(roomCode, patched)
                                }
                            }
                            MarsLifecycleActionTypes.RECLAIM_SEAT -> {
                                onlineMemberLastSeenMs[env.senderUid] = nowMs
                                val cur = _uiState.value.matchState ?: continue
                                val patched = MarsDisconnectManager.reclaimSeatFromBot(cur, env.senderUid)
                                if (patched.revision != cur.revision) {
                                    _uiState.update { it.copy(matchState = patched) }
                                    commitOnlineStateToFirestore(roomCode, patched)
                                    scheduleBotsIfNeeded(patched)
                                }
                            }
                            else -> {
                                if (senderSeat.isBot && !senderSeat.replacedByBotFromHuman) {
                                    repo.markActionProcessed(roomCode, env.actionId)
                                    continue
                                }
                                onlineMemberLastSeenMs[env.senderUid] = nowMs
                                val cur = _uiState.value.matchState
                                if (cur != null) {
                                    val seat = cur.playerById(env.senderUid)
                                    val reconnected = if (seat != null && seat.isBot && seat.replacedByBotFromHuman && !seat.hostKicked) {
                                        MarsDisconnectManager.reclaimSeatFromBot(cur, env.senderUid)
                                    } else {
                                        MarsDisconnectManager.markPlayerReconnected(cur, env.senderUid)
                                    }
                                    if (reconnected.revision != cur.revision) {
                                        _uiState.update { it.copy(matchState = reconnected) }
                                        commitOnlineStateToFirestore(roomCode, reconnected)
                                    }
                                }
                                val rawJson = env.rawPayload["marsActionJson"] as? String ?: continue
                                val parsed = MarsStateCodec.decodeAction(rawJson) ?: continue
                                applyAuthoritativeAction(parsed.copy(playerId = env.senderUid))
                            }
                        }
                        repo.markActionProcessed(roomCode, env.actionId)
                    }
                }
        }
    }

    fun kickPlayerAndReplaceWithBot(playerId: String) {
        val state = _uiState.value.matchState ?: return
        if (state.phase == MarsPhase.MARS_GAME_OVER) return
        val canKick = when (state.mode) {
            MarsPlayMode.NEARBY_LOCAL -> nearbyManager.state.value.role == NearbyRole.HOST && playerId != _uiState.value.localPlayerId
            MarsPlayMode.ONLINE -> _uiState.value.activeOnlineHostUid == currentOnlineUser()?.uid && playerId != currentOnlineUser()?.uid
            else -> false
        }
        if (!canKick) return
        val target = state.playerById(playerId) ?: return
        val updated = MarsDisconnectManager.replacePlayerWithBot(
            state = state,
            playerId = playerId,
            reasonEn = "${target.name} was handed over to Mars Smart Bot by Host.",
            reasonFa = "میزبان صندلی ${target.name} را به ربات هوشمند سپرد.",
            hostKicked = true,
        )
        if (updated.revision == state.revision) return
        _uiState.update { it.copy(matchState = updated) }
        if (state.mode == MarsPlayMode.NEARBY_LOCAL) {
            nearbyManager.revokeSeatAndDisconnect(playerId)
            broadcastRedactedNearbyState(updated, _uiState.value.nearbyVoiceChatEnabled)
        } else if (state.mode == MarsPlayMode.ONLINE) {
            onlineMemberLastSeenMs.remove(playerId)
            _uiState.value.activeOnlineRoomCode?.let { code ->
                commitOnlineStateToFirestore(code, updated, removedMemberUids = listOf(playerId))
            }
        }
        scheduleBotsIfNeeded(updated)
    }

    fun reclaimLocalSeat() {
        val state = _uiState.value.matchState ?: return
        val uid = when (state.mode) {
            MarsPlayMode.ONLINE -> currentOnlineUser()?.uid ?: return
            MarsPlayMode.NEARBY_LOCAL -> _uiState.value.localPlayerId
            else -> return
        }
        when (state.mode) {
            MarsPlayMode.ONLINE -> {
                if (_uiState.value.activeOnlineHostUid == uid) {
                    val patched = MarsDisconnectManager.reclaimSeatFromBot(state, uid)
                    if (patched.revision != state.revision) {
                        _uiState.update { it.copy(matchState = patched) }
                        _uiState.value.activeOnlineRoomCode?.let { code -> commitOnlineStateToFirestore(code, patched) }
                        scheduleBotsIfNeeded(patched)
                    }
                } else {
                    val room = latestOnlineRoom ?: return
                    val repo = getFirestoreRepo() ?: return
                    viewModelScope.launch {
                        repo.submitRawRoomAction(
                            room = room,
                            actionType = MarsLifecycleActionTypes.RECLAIM_SEAT,
                            payloadMap = mapOf("ts" to System.currentTimeMillis()),
                        )
                    }
                }
            }
            MarsPlayMode.NEARBY_LOCAL -> {
                if (nearbyManager.state.value.role == NearbyRole.HOST) {
                    val patched = MarsDisconnectManager.reclaimSeatFromBot(state, uid)
                    if (patched.revision != state.revision) {
                        _uiState.update { it.copy(matchState = patched) }
                        broadcastRedactedNearbyState(patched, _uiState.value.nearbyVoiceChatEnabled)
                        scheduleBotsIfNeeded(patched)
                    }
                } else {
                    reconnectToNearbyMatch()
                }
            }
        }
    }

    private fun commitOnlineStateToFirestore(
        roomCode: String,
        state: MarsMatchState,
        removedMemberUids: List<String> = emptyList(),
    ) {
        val repo = getFirestoreRepo() ?: return
        val status = if (state.phase == MarsPhase.MARS_GAME_OVER) "FINISHED" else "IN_PROGRESS"
        val hostUid = latestOnlineRoom?.hostUid ?: _uiState.value.activeOnlineHostUid ?: currentOnlineUser()?.uid.orEmpty()
        val kickedIds = (removedMemberUids + state.players.filter { it.hostKicked }.map { it.id }).toSet()
        val memberUids = (latestOnlineRoom?.memberUids?.takeIf { it.isNotEmpty() }
            ?: state.players.filter { !it.isBot || it.replacedByBotFromHuman }.map { it.id })
            .filterNot { it in kickedIds }
        val privatePayloads = MarsStateCodec.encodePrivateSeatPayloads(state, memberUids, hostUid)
        val winnerUids = if (status == "FINISHED") {
            val topRank = state.finalStandings.minOfOrNull { it.rank } ?: 1
            state.finalStandings
                .filter { it.rank == topRank }
                .map { it.playerId }
                .filter { !it.startsWith("bot_") && it !in kickedIds }
        } else null
        val finishedCount = if (status == "FINISHED") state.players.size else null
        viewModelScope.launch {
            repo.publishHostRawBoardState(
                roomCode = roomCode,
                status = status,
                turnNumber = state.generation.coerceIn(1, 500),
                phase = state.phase.name,
                revision = state.revision,
                boardMap = MarsStateCodec.encodeBoardMap(state),
                gameId = GameCatalog.MARS_ID,
                privateSeatPayloads = privatePayloads,
                winnerUids = winnerUids,
                finishedPlayerCount = finishedCount,
                removedMemberUids = removedMemberUids,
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
                    broadcastRedactedNearbyState(next, _uiState.value.nearbyVoiceChatEnabled)
                } else if (next.mode == MarsPlayMode.ONLINE) {
                    _uiState.value.activeOnlineRoomCode?.let { code -> commitOnlineStateToFirestore(code, next) }
                } else if (next.mode == MarsPlayMode.PASS_AND_PLAY || next.mode == MarsPlayMode.SOLO_14_GEN) {
                    syncLocalPersistence(next, _uiState.value.viewingPlayerId)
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
        if (next.isSolo) return next.players.firstOrNull()?.id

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
            state.phase == MarsPhase.MARS_PRELUDE ||
                state.phase == MarsPhase.MARS_ACTION ||
                state.phase == MarsPhase.MARS_FINAL_GREENERY -> {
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
            action.kind == MarsActionKind.PLAY_PROJECT_CARD || action.kind == MarsActionKind.PLAY_PRELUDE_CARD -> BoardSfx.DRAW_TILES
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
        if (state.mode == MarsPlayMode.NEARBY_LOCAL && nearbyState.value.role == NearbyRole.HOST) {
            nearbyManager.updateHostMatchStatus(inMatch = false)
        }
        if (!recordedCompletedSessionIds.add(state.matchId)) return
        val standings = state.finalStandings.ifEmpty { MarsRulesEngine.calculateVpStandings(state) }
        val viewerId = _uiState.value.viewingPlayerId ?: state.players.firstOrNull()?.id ?: return
        val localRow = if (state.mode == MarsPlayMode.PASS_AND_PLAY) {
            standings.firstOrNull { row -> state.playerById(row.playerId)?.isBot == false }
                ?: standings.firstOrNull { it.playerId == viewerId }
                ?: standings.firstOrNull()
                ?: return
        } else {
            standings.firstOrNull { it.playerId == viewerId } ?: standings.firstOrNull() ?: return
        }
        val localId = localRow.playerId
        val winner = standings.firstOrNull() ?: localRow
        val won = if (state.isSolo) state.soloVictory == true else localRow.rank == 1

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
                isSolo = state.isSolo,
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

    fun confirmCorpSelection(
        playerId: String,
        corpId: String,
        cardIds: List<String>,
        preludeIds: List<String> = emptyList(),
    ) {
        dispatchAction(
            MarsPlayerAction(
                kind = MarsActionKind.CONFIRM_CORP_AND_CARDS,
                playerId = playerId,
                corporationId = corpId,
                cardIds = cardIds,
                preludeIds = preludeIds,
            ),
        )
    }

    fun playPreludeCard(playerId: String, cardId: String) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.PLAY_PRELUDE_CARD, playerId = playerId, cardId = cardId))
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

    fun selectAwardForPrompt(playerId: String, award: MarsAward) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.RESOLVE_AWARD_PROMPT, playerId = playerId, award = award))
    }

    fun selectProductionForPrompt(playerId: String, resourceType: MarsResourceType) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.RESOLVE_PRODUCTION_PROMPT, playerId = playerId, resourceChoice = resourceType))
    }

    fun resolveOptionPrompt(playerId: String, optionKey: String) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.RESOLVE_OPTION_PROMPT, playerId = playerId, cardId = optionKey))
    }

    fun resolveKeepCardsPrompt(playerId: String, cardIds: List<String>) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.RESOLVE_KEEP_CARDS_PROMPT, playerId = playerId, cardIds = cardIds))
    }

    fun resolveRefreshActionPrompt(playerId: String, cardId: String) {
        dispatchAction(MarsPlayerAction(kind = MarsActionKind.RESOLVE_REFRESH_ACTION_PROMPT, playerId = playerId, cardId = cardId))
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
        val current = _uiState.value.matchState
        if (current != null && (current.mode == MarsPlayMode.PASS_AND_PLAY || current.mode == MarsPlayMode.SOLO_14_GEN)) {
            if (current.phase == MarsPhase.MARS_GAME_OVER) {
                matchStore.clearLocalMatch(GameCatalog.MARS_ID)
                _uiState.update { it.copy(savedLocalMatch = null) }
            } else {
                persistActiveMatchOnBackground()
            }
        } else if (current != null && current.mode == MarsPlayMode.ONLINE && current.phase != MarsPhase.MARS_GAME_OVER) {
            val uid = currentOnlineUser()?.uid
            val room = latestOnlineRoom
            val repo = getFirestoreRepo()
            if (uid != null && room != null && repo != null && uid != _uiState.value.activeOnlineHostUid) {
                viewModelScope.launch {
                    repo.submitRawRoomAction(
                        room = room,
                        actionType = MarsLifecycleActionTypes.DISCONNECT,
                        payloadMap = mapOf("ts" to System.currentTimeMillis()),
                    )
                }
            }
        } else if (current != null && current.mode == MarsPlayMode.NEARBY_LOCAL) {
            stopNearbySession()
        } else if (nearbyState.value.role != NearbyRole.IDLE) {
            stopNearbySession()
        }
        botTurnJob?.cancel()
        onlineActionsJob?.cancel()
        onlineActionsJob = null
        onlineHeartbeatJob?.cancel()
        onlineHeartbeatJob = null
        disconnectWatchdogJob?.cancel()
        disconnectWatchdogJob = null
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

    private fun syncLocalPersistence(state: MarsMatchState, viewingId: String?) {
        if (state.mode != MarsPlayMode.PASS_AND_PLAY && state.mode != MarsPlayMode.SOLO_14_GEN) return
        if (state.phase == MarsPhase.MARS_GAME_OVER) {
            _uiState.update { it.copy(savedLocalMatch = null) }
            viewModelScope.launch(Dispatchers.IO) {
                matchStore.clearLocalMatch(GameCatalog.MARS_ID)
            }
            return
        }
        val summary = ActiveMatchPersistenceStore.buildMarsSummary(state, viewingId)
        _uiState.update { it.copy(savedLocalMatch = summary) }
        val encoded = MarsStateCodec.encodeState(state)
        viewModelScope.launch(Dispatchers.IO) {
            matchStore.saveLocalMatch(SavedLocalMatchRecord(summary = summary, stateJson = encoded))
        }
    }

    fun persistActiveMatchOnBackground() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        if (state.mode != MarsPlayMode.PASS_AND_PLAY && state.mode != MarsPlayMode.SOLO_14_GEN) return
        if (state.phase == MarsPhase.MARS_GAME_OVER) {
            matchStore.clearLocalMatch(GameCatalog.MARS_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return
        }
        val summary = ActiveMatchPersistenceStore.buildMarsSummary(state, ui.viewingPlayerId)
        matchStore.saveLocalMatch(SavedLocalMatchRecord(summary = summary, stateJson = MarsStateCodec.encodeState(state)))
        _uiState.update { it.copy(savedLocalMatch = summary) }
    }

    fun resumeSavedLocalMatch(): Boolean {
        val record = matchStore.loadLocalMatch(GameCatalog.MARS_ID)
        if (record == null) {
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        val decoded = MarsStateCodec.decodeState(record.stateJson)
        if (decoded == null ||
            decoded.phase == MarsPhase.MARS_GAME_OVER ||
            (decoded.mode != MarsPlayMode.PASS_AND_PLAY && decoded.mode != MarsPlayMode.SOLO_14_GEN)
        ) {
            matchStore.clearLocalMatch(GameCatalog.MARS_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        botTurnJob?.cancel()
        val resolvedViewing = record.summary.viewingPlayerId
            ?.takeIf { id -> decoded.players.any { it.id == id && !it.isBot } }
            ?: resolveViewingPlayerId(decoded, decoded)
            ?: decoded.players.firstOrNull { !it.isBot }?.id
            ?: decoded.players.firstOrNull()?.id
        val showCurtain = decoded.mode == MarsPlayMode.PASS_AND_PLAY &&
            decoded.players.count { !it.isBot } >= 2 &&
            resolvedViewing != null
        _uiState.update {
            it.copy(
                matchState = decoded,
                viewingPlayerId = resolvedViewing,
                isSoloSelected = decoded.mode == MarsPlayMode.SOLO_14_GEN,
                privacyCurtainForPlayerId = if (showCurtain) resolvedViewing else null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                inspectedCardId = null,
                paymentDialogCardId = null,
                showRulesSheet = false,
                showLogSheet = false,
                showOpponentsSheet = false,
                isBotThinking = false,
                bannerMessage = null,
                savedLocalMatch = record.summary,
            )
        }
        scheduleBotsIfNeeded(decoded)
        return true
    }

    fun discardSavedLocalMatch() {
        matchStore.clearLocalMatch(GameCatalog.MARS_ID)
        _uiState.update { it.copy(savedLocalMatch = null) }
    }

    fun restartLocalMatch() {
        discardSavedLocalMatch()
        startLocalMatch()
    }

    fun onAppForegrounded() {
        val cur = _uiState.value
        val state = cur.matchState ?: return
        if (state.phase == MarsPhase.MARS_GAME_OVER) return
        if (botTurnJob?.isActive != true) {
            scheduleBotsIfNeeded(state)
        }
        if (state.mode == MarsPlayMode.NEARBY_LOCAL && nearbyManager.state.value.role == NearbyRole.HOST) {
            ensureDisconnectWatchdogRunning()
        }
        if (state.mode == MarsPlayMode.ONLINE) {
            val uid = currentOnlineUser()?.uid ?: return
            val code = cur.activeOnlineRoomCode
            val room = latestOnlineRoom
            if (cur.activeOnlineHostUid == uid && !code.isNullOrBlank()) {
                if (onlineActionsJob?.isActive != true) {
                    startHostOnlineActionObserver(code)
                }
                ensureDisconnectWatchdogRunning()
            } else if (room != null) {
                startOnlineClientHeartbeat(room)
                val repo = getFirestoreRepo()
                if (repo != null) {
                    viewModelScope.launch {
                        repo.submitRawRoomAction(
                            room = room,
                            actionType = MarsLifecycleActionTypes.HEARTBEAT,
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
        onlineActionsJob?.cancel()
        onlineHeartbeatJob?.cancel()
        disconnectWatchdogJob?.cancel()
    }
}
