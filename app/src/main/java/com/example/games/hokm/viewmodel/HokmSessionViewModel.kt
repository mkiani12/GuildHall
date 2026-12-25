package com.example.games.hokm.viewmodel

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
import com.example.core.profile.UserPreferencesStore
import com.example.core.registry.GameCatalog
import com.example.core.storage.ActiveMatchPersistenceStore
import com.example.core.storage.SavedLocalMatchRecord
import com.example.core.storage.SavedLocalMatchSummary
import com.example.games.hokm.engine.HokmAction
import com.example.games.hokm.engine.HokmBotEngine
import com.example.games.hokm.engine.HokmDisconnectRecord
import com.example.games.hokm.engine.HokmDisconnectSupport
import com.example.games.hokm.engine.HokmEngine
import com.example.games.hokm.engine.HokmStateCodec
import com.example.games.hokm.model.HokmDifficulty
import com.example.games.hokm.model.HokmHandOutcome
import com.example.games.hokm.model.HokmLobbyConfig
import com.example.games.hokm.model.HokmMatchState
import com.example.games.hokm.model.HokmPhase
import com.example.games.hokm.model.HokmPlayMode
import com.example.games.hokm.model.HokmRules
import com.example.games.hokm.model.HokmSeatDraft
import com.example.games.hokm.model.HokmTrick
import com.example.games.hokm.stats.HokmMatchRecord
import com.example.games.hokm.stats.HokmStatsAggregator
import com.example.core.cards.GuildCardCosmetics as ShelemCosmetics
import com.example.core.cards.GuildDeckSkin as ShelemDeckSkin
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
import kotlin.random.Random

data class HokmMatchCompletion(
    val sessionId: String,
    val mode: HokmPlayMode,
    val localPlayerId: String,
    val localPlayerName: String,
    val winnerName: String,
    val localRank: Int,
    val wonMatch: Boolean,
    val localTeamScore: Int,
    val wonWithKot: Boolean,
    val wonWithHakemKoti: Boolean,
    val wonWithBaam: Boolean,
    val wonNoTrumpHand: Boolean,
    val onlineRoomCode: String? = null,
    val matchRecord: HokmMatchRecord? = null,
)

enum class HokmDramaticCueKind {
    KOT,
    HAKEM_KOTI,
    BAAM,
    PAR_BAAM,
    FAILED_BAAM,
}

data class HokmDramaticCue(
    val id: String,
    val kind: HokmDramaticCueKind,
    val winningTeam: Int,
    val pointsAwarded: Int,
)

data class HokmUiState(
    val localPlayerId: String = "",
    val localDisplayName: String = "Guild Player",
    val localAvatarId: Int = 0,
    val targetScore: Int = HokmRules.DEFAULT_TARGET_SCORE,
    val allowNoTrumpModes: Boolean = false,
    val allowBaamPush: Boolean = true,
    val botDifficulty: HokmDifficulty = HokmDifficulty.MEDIUM,
    val deckSkin: ShelemDeckSkin = ShelemCosmetics.defaultDeckSkin,
    val rules: HokmRules = HokmRules.DEFAULT,
    val passAndPlaySeats: List<HokmSeatDraft> = emptyList(),
    val matchState: HokmMatchState? = null,
    val viewingSeat: Int? = null,
    val privacyCurtainSeat: Int? = null,
    val heldCompletedTrick: HokmTrick? = null,
    val trickSweepActive: Boolean = false,
    val dramaticCue: HokmDramaticCue? = null,
    val nearbyRoster: List<LobbySeat> = emptyList(),
    val nearbyVoiceChatEnabled: Boolean = true,
    val activeOnlineRoomCode: String? = null,
    val activeOnlineHostUid: String? = null,
    val isStartingOnlineMatch: Boolean = false,
    val savedLocalMatch: SavedLocalMatchSummary? = null,
    val lastErrorEn: String? = null,
    val lastErrorFa: String? = null,
    val bannerEn: String? = null,
    val bannerFa: String? = null,
    val botThinking: Boolean = false,
) {
    val isOnline: Boolean get() = matchState?.mode == HokmPlayMode.ONLINE
    val isNearby: Boolean get() = matchState?.mode == HokmPlayMode.NEARBY
    val isPassAndPlay: Boolean get() = matchState?.mode == HokmPlayMode.PASS_AND_PLAY
}

class HokmSessionViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferencesStore(application)
    private val matchStore = ActiveMatchPersistenceStore(application)
    private val firestoreRepo by lazy { FirestoreOnlineRepository(application) }
    val nearbyManager = NearbyConnectionsManager(application)
    val nearbyState = nearbyManager.state

    private val cosmeticPrefs by lazy {
        application.getSharedPreferences("hokm_cosmetics", Application.MODE_PRIVATE)
    }

    private val _uiState = MutableStateFlow(HokmUiState())
    val uiState: StateFlow<HokmUiState> = _uiState.asStateFlow()

    private val _missionEvents = MutableSharedFlow<MissionEvent>(extraBufferCapacity = 8)
    val missionEvents: SharedFlow<MissionEvent> = _missionEvents.asSharedFlow()

    private val _matchCompletions = MutableSharedFlow<HokmMatchCompletion>(extraBufferCapacity = 4)
    val matchCompletions: SharedFlow<HokmMatchCompletion> = _matchCompletions.asSharedFlow()

    private var soundManager: GuildSoundManager? = null
    private var botTurnJob: Job? = null
    private var trickHoldJob: Job? = null
    private var onlineActionsJob: Job? = null
    private var onlineHeartbeatJob: Job? = null
    private var onlineWatchdogJob: Job? = null
    private var latestOnlineRoom: OnlineRoomSummary? = null
    private var activeOnlineRoster: List<LobbySeat> = emptyList()
    private val onlineMemberLastSeenMs = mutableMapOf<String, Long>()
    private var onlineDisconnectRecords: Map<String, HokmDisconnectRecord> = emptyMap()
    private val processedOnlineActionIds = mutableSetOf<String>()
    private val completionEmittedSessions = mutableSetOf<String>()
    private val isStartingOnlineMatch = AtomicBoolean(false)
    private val nearbyEndpointToPlayerId = mutableMapOf<String, String>()

    init {
        viewModelScope.launch {
            val id = prefs.getOrCreateDevicePlayerId()
            val (saved, savedDeck) = withContext(Dispatchers.IO) {
                val match = matchStore.loadLocalMatchSummary(GameCatalog.HOKM_ID)
                val deck = ShelemCosmetics.deckSkin(cosmeticPrefs.getString(KEY_DECK, null))
                match to deck
            }
            _uiState.update { current ->
                current.copy(
                    localPlayerId = id,
                    savedLocalMatch = saved,
                    deckSkin = savedDeck,
                    passAndPlaySeats = if (current.passAndPlaySeats.isEmpty()) {
                        defaultFourSeats(id, current.localDisplayName, current.localAvatarId, current.botDifficulty)
                    } else {
                        current.passAndPlaySeats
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
        val safeName = displayName.trim().ifBlank { "Guild Player" }
        _uiState.update { current ->
            val seats = current.passAndPlaySeats.mapIndexed { idx, seat ->
                if (idx == 0) seat.copy(id = current.localPlayerId, name = safeName, avatarId = avatarId, isBot = false) else seat
            }
            current.copy(
                localDisplayName = safeName,
                localAvatarId = avatarId,
                passAndPlaySeats = seats,
            )
        }
    }

    fun setTargetScore(score: Int) {
        val safe = if (score in HokmRules.TARGET_SCORE_CHOICES) score else HokmRules.DEFAULT_TARGET_SCORE
        _uiState.update { it.copy(targetScore = safe, rules = it.rules.copy(targetScore = safe)) }
    }

    fun setAllowNoTrumpModes(enabled: Boolean) {
        _uiState.update { it.copy(allowNoTrumpModes = enabled, rules = it.rules.copy(allowNoTrumpModes = enabled)) }
    }

    fun setAllowBaamPush(enabled: Boolean) {
        _uiState.update { it.copy(allowBaamPush = enabled, rules = it.rules.copy(allowBaamPush = enabled)) }
    }

    fun setBotDifficulty(difficulty: HokmDifficulty) {
        _uiState.update { current ->
            current.copy(
                botDifficulty = difficulty,
                rules = current.rules.copy(botDifficulty = difficulty),
                passAndPlaySeats = current.passAndPlaySeats.map { s ->
                    if (s.isBot) s.copy(difficulty = difficulty) else s
                },
            )
        }
    }

    fun setDeckSkin(skin: ShelemDeckSkin) {
        cosmeticPrefs.edit().putString(KEY_DECK, skin.storageKey).apply()
        _uiState.update { it.copy(deckSkin = skin, rules = it.rules.copy(deckSkinId = skin.storageKey)) }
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

    fun updatePassSeat(index: Int, name: String? = null, isBot: Boolean? = null, difficulty: HokmDifficulty? = null) {
        if (index !in 1..3) return
        _uiState.update { current ->
            val updated = current.passAndPlaySeats.mapIndexed { idx, seat ->
                if (idx != index) seat else {
                    val nextBot = isBot ?: seat.isBot
                    val nextName = name ?: when {
                        nextBot && !seat.isBot -> "Bot $index"
                        !nextBot && seat.isBot -> "Player ${index + 1}"
                        else -> seat.name
                    }
                    seat.copy(
                        name = nextName,
                        isBot = nextBot,
                        difficulty = difficulty ?: seat.difficulty,
                    )
                }
            }
            current.copy(passAndPlaySeats = updated)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(lastErrorEn = null, lastErrorFa = null) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerEn = null, bannerFa = null) }
    }

    fun clearDramaticCue() {
        _uiState.update { it.copy(dramaticCue = null) }
    }

    // ------------------------------------------------------------------
    // Pass-and-Play Local Lifecycle
    // ------------------------------------------------------------------

    fun startPassAndPlayMatch() {
        val current = _uiState.value
        val seats = if (current.passAndPlaySeats.size == 4) {
            current.passAndPlaySeats
        } else {
            defaultFourSeats(
                current.localPlayerId.ifBlank { "hokm_local_0" },
                current.localDisplayName,
                current.localAvatarId,
                current.botDifficulty,
            )
        }
        val state = HokmEngine.createMatch(
            config = HokmLobbyConfig(
                rules = current.rules,
                seats = seats,
                mode = HokmPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "hokm_local_${UUID.randomUUID().toString().take(8)}",
            random = Random.Default,
        )
        detachOnlineRuntime()
        val firstHuman = state.players.firstOrNull { !it.isBot }?.seat ?: 0
        _uiState.update {
            it.copy(
                matchState = state,
                viewingSeat = firstHuman,
                privacyCurtainSeat = null,
                heldCompletedTrick = null,
                trickSweepActive = false,
                dramaticCue = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                lastErrorEn = null,
                lastErrorFa = null,
                bannerEn = null,
                bannerFa = null,
                botThinking = false,
            )
        }
        playSfx(BoardSfx.MILESTONE_FANFARE)
        syncLocalPersistence(state)
    }

    fun restartLocalMatch() {
        discardSavedLocalMatch()
        startPassAndPlayMatch()
    }

    fun dismissPrivacyCurtain() {
        val current = _uiState.value
        val target = current.privacyCurtainSeat ?: current.viewingSeat
        _uiState.update { it.copy(privacyCurtainSeat = null, viewingSeat = target ?: it.viewingSeat) }
        scheduleBotsIfNeeded()
    }

    fun exitMatch() {
        botTurnJob?.cancel()
        trickHoldJob?.cancel()
        trickHoldJob = null
        detachOnlineRuntime()
        _uiState.update {
            it.copy(
                matchState = null,
                viewingSeat = null,
                privacyCurtainSeat = null,
                heldCompletedTrick = null,
                trickSweepActive = false,
                dramaticCue = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                botThinking = false,
            )
        }
        if (nearbyState.value.role != NearbyRole.IDLE) {
            nearbyManager.stopAll()
        }
    }

    // ------------------------------------------------------------------
    // Unified Action Dispatch
    // ------------------------------------------------------------------

    fun dispatchAction(action: HokmAction) {
        val current = _uiState.value
        val state = current.matchState ?: return
        if (state.phase == HokmPhase.MATCH_OVER) return

        // Host/Authoritative lifecycle actions
        if (action is HokmAction.ConfirmHakemDraw || action is HokmAction.NextHand) {
            if (!isAuthoritative(state)) return
            applyAuthoritativeAction(
                action = action,
                broadcastNearby = state.mode == HokmPlayMode.NEARBY && nearbyState.value.role == NearbyRole.HOST,
                onlineRoomCode = if (state.mode == HokmPlayMode.ONLINE) latestOnlineRoom?.roomCode else null,
            )
            return
        }

        if (!canLocalUserAct(current, state)) {
            postError("It is not your turn.", "نوبت شما نیست.")
            return
        }

        when (state.mode) {
            HokmPlayMode.PASS_AND_PLAY -> applyAuthoritativeAction(action)
            HokmPlayMode.NEARBY -> {
                if (nearbyState.value.role == NearbyRole.HOST) {
                    applyAuthoritativeAction(action, broadcastNearby = true)
                } else {
                    nearbyManager.sendGameActionJsonToHost(
                        GameCatalog.HOKM_ID,
                        HokmStateCodec.encodeActionJson(action),
                    )
                }
            }
            HokmPlayMode.ONLINE -> {
                val uid = currentUid()
                if (uid != null && latestOnlineRoom?.hostUid == uid) {
                    applyAuthoritativeAction(action, onlineRoomCode = latestOnlineRoom?.roomCode)
                } else {
                    val room = latestOnlineRoom ?: return
                    viewModelScope.launch {
                        firestoreRepo.submitRawRoomAction(
                            room = room,
                            actionType = "HOKM_ACTION",
                            payloadMap = mapOf("action" to HokmStateCodec.encodeActionPayload(action)),
                        ).onFailure { err ->
                            postError(err.message ?: "Could not send move.", "ارسال حرکت ممکن نشد.")
                        }
                    }
                }
            }
        }
    }

    private fun applyAuthoritativeAction(
        action: HokmAction,
        broadcastNearby: Boolean = false,
        onlineRoomCode: String? = null,
    ) {
        val current = _uiState.value
        val state = current.matchState ?: return
        val result = HokmEngine.reduce(state, action, random = Random(System.nanoTime()))
        if (!result.accepted) {
            postError(
                result.errorEn ?: "That move is not legal.",
                result.errorFa ?: "این حرکت مجاز نیست.",
            )
            return
        }
        val next = result.state
        val trickJustCompleted = isTrickCompletionTransition(state, next)
        val dramatic = deriveDramaticCue(state, next)
        val (view, curtain) = resolveViewAfterAction(current, next)

        _uiState.update {
            it.copy(
                matchState = next,
                viewingSeat = view,
                privacyCurtainSeat = curtain,
                heldCompletedTrick = if (action is HokmAction.NextHand || action is HokmAction.ConfirmHakemDraw) null else it.heldCompletedTrick,
                trickSweepActive = if (action is HokmAction.NextHand || action is HokmAction.ConfirmHakemDraw) false else it.trickSweepActive,
                dramaticCue = dramatic ?: if (action is HokmAction.NextHand) null else it.dramaticCue,
                botThinking = !trickJustCompleted && actionableBotSeat(next) != null,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }

        if (action is HokmAction.NextHand) {
            trickHoldJob?.cancel()
            trickHoldJob = null
        }

        playActionSfx(action, next, dramatic)
        syncLocalPersistence(next)
        if (broadcastNearby) sendNearbyStateToAll(next)
        if (onlineRoomCode != null) publishOnlineState(next, onlineRoomCode)

        if (next.phase == HokmPhase.MATCH_OVER) {
            if (next.mode == HokmPlayMode.NEARBY && nearbyState.value.role == NearbyRole.HOST) {
                nearbyManager.updateHostMatchStatus(false)
            }
            emitCompletion(next)
        }

        if (trickJustCompleted) {
            startTrickHoldAndSweep(next)
        } else if (next.phase != HokmPhase.MATCH_OVER) {
            scheduleBotsIfNeeded()
        }
    }

    private fun isAuthoritative(state: HokmMatchState): Boolean = when (state.mode) {
        HokmPlayMode.PASS_AND_PLAY -> true
        HokmPlayMode.NEARBY -> nearbyState.value.role == NearbyRole.HOST
        HokmPlayMode.ONLINE -> currentUid() != null && latestOnlineRoom?.hostUid == currentUid()
    }

    private fun canLocalUserAct(ui: HokmUiState, state: HokmMatchState): Boolean {
        if (ui.heldCompletedTrick != null) return false
        if (ui.privacyCurtainSeat != null && state.mode == HokmPlayMode.PASS_AND_PLAY) return false
        val seat = when (state.mode) {
            HokmPlayMode.PASS_AND_PLAY -> ui.viewingSeat
            else -> {
                val uid = currentUid()
                state.players.firstOrNull { it.id == uid || it.id == ui.localPlayerId }?.seat
            }
        } ?: return false
        val player = state.playerAt(seat) ?: return false
        if (player.effectiveIsBot) return false
        return when (state.phase) {
            HokmPhase.TRUMP_SELECTION -> state.hakemSeat == seat
            HokmPhase.PLAYING -> state.currentSeat == seat
            HokmPhase.BAAM_DECISION -> {
                val decisionSeat = state.baamDecisionSeat ?: state.currentSeat
                seat == decisionSeat
            }
            else -> false
        }
    }

    private fun resolveViewAfterAction(previous: HokmUiState, next: HokmMatchState): Pair<Int?, Int?> {
        if (next.mode != HokmPlayMode.PASS_AND_PLAY) {
            val uid = currentUid()
            val seat = next.players.firstOrNull { it.id == uid || it.id == previous.localPlayerId }?.seat
                ?: previous.viewingSeat
                ?: 0
            return seat to null
        }
        val humans = next.players.filter { !it.isBot }
        if (humans.size <= 1) {
            return (humans.firstOrNull()?.seat ?: 0) to null
        }
        if (next.phase == HokmPhase.HAKEM_SELECTION || next.phase == HokmPhase.HAND_SUMMARY || next.phase == HokmPhase.MATCH_OVER) {
            return (previous.viewingSeat ?: humans.first().seat) to null
        }
        val activeSeat = when (next.phase) {
            HokmPhase.TRUMP_SELECTION -> next.hakemSeat
            HokmPhase.BAAM_DECISION -> next.baamDecisionSeat ?: next.currentSeat
            else -> next.currentSeat
        }
        val activePlayer = next.playerAt(activeSeat)
        if (activePlayer == null || activePlayer.effectiveIsBot) {
            return previous.viewingSeat to null
        }
        val showCurtain = previous.viewingSeat != activeSeat && previous.privacyCurtainSeat == null
        return activeSeat to if (showCurtain) activeSeat else null
    }

    private fun actionableBotSeat(state: HokmMatchState): Int? {
        val seat = when (state.phase) {
            HokmPhase.TRUMP_SELECTION -> state.hakemSeat
            HokmPhase.PLAYING -> state.currentSeat
            HokmPhase.BAAM_DECISION -> state.baamDecisionSeat ?: state.currentSeat
            else -> null
        } ?: return null
        val player = state.playerAt(seat) ?: return null
        return seat.takeIf { player.effectiveIsBot }
    }

    private fun scheduleBotsIfNeeded() {
        val current = _uiState.value
        val state = current.matchState ?: return
        if (state.phase == HokmPhase.MATCH_OVER || state.phase == HokmPhase.HAND_SUMMARY || state.phase == HokmPhase.HAKEM_SELECTION) return
        if (!isAuthoritative(state)) return
        if (current.privacyCurtainSeat != null) return
        if (current.heldCompletedTrick != null) return
        val seat = actionableBotSeat(state) ?: return

        botTurnJob?.cancel()
        botTurnJob = viewModelScope.launch {
            delay(480L + Random.nextLong(0, 240))
            val latest = _uiState.value.matchState ?: return@launch
            if (actionableBotSeat(latest) != seat) return@launch
            val action = withContext(Dispatchers.Default) {
                val rng = Random(System.nanoTime())
                when (latest.phase) {
                    HokmPhase.TRUMP_SELECTION ->
                        HokmAction.DeclareTrump(seat, HokmBotEngine.chooseTrump(latest, seat, rng))
                    HokmPhase.BAAM_DECISION ->
                        HokmAction.DecideBaam(seat, HokmBotEngine.decideBaam(latest, seat, rng))
                    HokmPhase.PLAYING ->
                        HokmBotEngine.chooseCard(latest, seat, rng)?.let { HokmAction.PlayCard(seat, it.id) }
                    else -> null
                }
            } ?: return@launch
            applyAuthoritativeAction(
                action = action,
                broadcastNearby = latest.mode == HokmPlayMode.NEARBY && nearbyState.value.role == NearbyRole.HOST,
                onlineRoomCode = if (latest.mode == HokmPlayMode.ONLINE) latestOnlineRoom?.roomCode else null,
            )
        }
    }

    private fun isTrickCompletionTransition(previous: HokmMatchState?, next: HokmMatchState): Boolean {
        if (previous == null) return false
        if (previous.sessionId != next.sessionId || previous.roundNumber != next.roundNumber) return false
        val completed = next.lastTrick ?: return false
        return next.completedTricks.size > previous.completedTricks.size && completed.plays.isNotEmpty()
    }

    private fun startTrickHoldAndSweep(next: HokmMatchState) {
        val completedTrick = next.lastTrick ?: return
        botTurnJob?.cancel()
        trickHoldJob?.cancel()
        _uiState.update {
            it.copy(
                heldCompletedTrick = completedTrick,
                trickSweepActive = false,
                botThinking = false,
            )
        }
        trickHoldJob = viewModelScope.launch {
            delay(780L)
            _uiState.update { it.copy(trickSweepActive = true) }
            delay(370L)
            _uiState.update { current ->
                current.copy(
                    heldCompletedTrick = null,
                    trickSweepActive = false,
                    botThinking = current.matchState?.let { actionableBotSeat(it) != null } == true,
                )
            }
            scheduleBotsIfNeeded()
        }
    }

    private fun deriveDramaticCue(previous: HokmMatchState, next: HokmMatchState): HokmDramaticCue? {
        val summary = next.lastRoundSummary ?: return null
        if (previous.lastRoundSummary == summary) return null
        val kind = when (summary.outcome) {
            HokmHandOutcome.KOT -> HokmDramaticCueKind.KOT
            HokmHandOutcome.HAKEM_KOTI -> HokmDramaticCueKind.HAKEM_KOTI
            HokmHandOutcome.BAAM -> HokmDramaticCueKind.BAAM
            HokmHandOutcome.PAR_BAAM -> HokmDramaticCueKind.PAR_BAAM
            HokmHandOutcome.FAILED_BAAM -> HokmDramaticCueKind.FAILED_BAAM
            HokmHandOutcome.NORMAL -> return null
        }
        return HokmDramaticCue(
            id = "hokm_cue_${next.roundNumber}_${kind.name}",
            kind = kind,
            winningTeam = summary.winningTeam,
            pointsAwarded = summary.pointsAwarded,
        )
    }

    // ------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------

    fun persistActiveMatchOnBackground() {
        val state = _uiState.value.matchState ?: return
        if (state.mode == HokmPlayMode.PASS_AND_PLAY) syncLocalPersistence(state, immediate = true)
    }

    fun resumeSavedLocalMatch(): Boolean {
        val record = matchStore.loadLocalMatch(GameCatalog.HOKM_ID) ?: return false
        val decoded = HokmStateCodec.decodeState(record.stateJson) ?: run {
            matchStore.clearLocalMatch(GameCatalog.HOKM_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        if (decoded.phase == HokmPhase.MATCH_OVER || decoded.mode != HokmPlayMode.PASS_AND_PLAY) {
            matchStore.clearLocalMatch(GameCatalog.HOKM_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        val savedSeat = record.summary.viewingPlayerId?.let { savedId ->
            decoded.players.firstOrNull { it.id == savedId && !it.isBot }?.seat
        }
        val firstHuman = decoded.players.firstOrNull { !it.isBot }?.seat ?: 0
        val humanCount = decoded.players.count { !it.isBot }
        val activeSeat = when (decoded.phase) {
            HokmPhase.TRUMP_SELECTION -> decoded.hakemSeat
            HokmPhase.PLAYING -> decoded.currentSeat
            else -> decoded.currentSeat
        }
        val currentHuman = decoded.playerAt(activeSeat)?.isBot == false
        val showSeat = if (currentHuman) activeSeat else (savedSeat ?: firstHuman)
        val curtain = if (humanCount > 1 && currentHuman) activeSeat else null
        botTurnJob?.cancel()
        trickHoldJob?.cancel()
        trickHoldJob = null
        detachOnlineRuntime()
        _uiState.update {
            it.copy(
                matchState = decoded,
                viewingSeat = showSeat,
                privacyCurtainSeat = curtain,
                heldCompletedTrick = null,
                trickSweepActive = false,
                dramaticCue = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                rules = decoded.rules,
                targetScore = decoded.rules.targetScore,
                allowNoTrumpModes = decoded.rules.allowNoTrumpModes,
                allowBaamPush = decoded.rules.allowBaamPush,
                savedLocalMatch = record.summary,
                botThinking = actionableBotSeat(decoded) != null,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        scheduleBotsIfNeeded()
        return true
    }

    fun discardSavedLocalMatch() {
        matchStore.clearLocalMatch(GameCatalog.HOKM_ID)
        _uiState.update { it.copy(savedLocalMatch = null) }
    }

    private var localPersistJob: kotlinx.coroutines.Job? = null

    private fun syncLocalPersistence(state: HokmMatchState, immediate: Boolean = false) {
        if (state.mode != HokmPlayMode.PASS_AND_PLAY) return
        if (state.phase == HokmPhase.MATCH_OVER) {
            localPersistJob?.cancel()
            localPersistJob = null
            matchStore.clearLocalMatch(GameCatalog.HOKM_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return
        }
        val viewingPlayerId = state.playerAt(_uiState.value.viewingSeat)?.id
        fun buildHokmSummary(): SavedLocalMatchSummary = SavedLocalMatchSummary(
            gameId = GameCatalog.HOKM_ID,
            sessionId = state.sessionId,
            playMode = state.mode.name,
            viewingPlayerId = viewingPlayerId,
            playerNames = state.players.map { it.name },
            playerCount = 4,
            progressEn = "Hand ${state.roundNumber} · ${state.teamScore(0)}–${state.teamScore(1)} (Goal ${state.rules.targetScore})",
            progressFa = "دست ${state.roundNumber} · ${state.teamScore(0)}–${state.teamScore(1)} (هدف ${state.rules.targetScore})",
            savedAtEpochMs = System.currentTimeMillis(),
        )
        if (immediate) {
            localPersistJob?.cancel()
            val summary = buildHokmSummary()
            val record = SavedLocalMatchRecord(
                summary = summary,
                stateJson = HokmStateCodec.encodeState(state),
            )
            runCatching { matchStore.saveLocalMatch(record) }
            _uiState.update { it.copy(savedLocalMatch = summary) }
            return
        }
        val needsInitialSummary = _uiState.value.savedLocalMatch?.sessionId != state.sessionId
        val initialSummary = if (needsInitialSummary) buildHokmSummary() else null
        if (initialSummary != null) {
            _uiState.update { it.copy(savedLocalMatch = initialSummary) }
        }
        localPersistJob?.cancel()
        localPersistJob = viewModelScope.launch(Dispatchers.IO) {
            val summary = initialSummary ?: buildHokmSummary()
            val record = SavedLocalMatchRecord(
                summary = summary,
                stateJson = HokmStateCodec.encodeState(state),
            )
            runCatching { matchStore.saveLocalMatch(record) }
        }
    }

    // ------------------------------------------------------------------
    // Online Cloud Firestore Sync
    // ------------------------------------------------------------------

    fun syncOnlineRoom(room: OnlineRoomSummary?) {
        if (room == null || room.gameId != GameCatalog.HOKM_ID) {
            detachOnlineRuntime()
            return
        }
        latestOnlineRoom = room
        activeOnlineRoster = room.roster
        val uid = currentUid()
        _uiState.update {
            it.copy(
                activeOnlineRoomCode = room.roomCode,
                activeOnlineHostUid = room.hostUid,
            )
        }
        if (room.status == "LOBBY") return
        val decoded = HokmStateCodec.decodeBoardMap(room.rawBoardState) ?: return
        val current = _uiState.value.matchState
        if (current != null && current.sessionId == decoded.sessionId && decoded.revision <= current.revision) {
            ensureOnlineHostRuntime(room, uid)
            return
        }
        val viewingSeat = decoded.players.firstOrNull { it.id == uid || it.id == _uiState.value.localPlayerId }?.seat ?: 0
        val trickJustCompleted = isTrickCompletionTransition(current, decoded)
        val dramatic = if (current != null) deriveDramaticCue(current, decoded) else null

        _uiState.update {
            it.copy(
                matchState = decoded,
                viewingSeat = viewingSeat,
                privacyCurtainSeat = null,
                dramaticCue = dramatic ?: it.dramaticCue,
                botThinking = !trickJustCompleted && actionableBotSeat(decoded) != null,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        ensureOnlineHostRuntime(room, uid)
        if (decoded.phase == HokmPhase.MATCH_OVER) emitCompletion(decoded)
        if (trickJustCompleted) {
            startTrickHoldAndSweep(decoded)
        } else {
            scheduleBotsIfNeeded()
        }
    }

    fun startOnlineMatchAsHost(room: OnlineRoomSummary, overrideSeats: List<LobbySeat>? = null) {
        val uid = currentUid() ?: run {
            postError("Sign in to start an online Hokm table.", "برای شروع میز آنلاین حکم وارد شوید.")
            return
        }
        if (room.hostUid != uid || room.gameId != GameCatalog.HOKM_ID || room.status != "LOBBY") return
        if (!isStartingOnlineMatch.compareAndSet(false, true)) return

        val baseSeats = (overrideSeats ?: room.roster).ifEmpty { room.roster }
        val seats = padToFourSeats(baseSeats, uid, _uiState.value.localDisplayName, _uiState.value.localAvatarId)
        val drafts = seats.map { seat ->
            HokmSeatDraft(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                difficulty = HokmDifficulty.entries.firstOrNull { it.name.equals(seat.botDifficulty, true) }
                    ?: _uiState.value.botDifficulty,
            )
        }
        val state = HokmEngine.createMatch(
            config = HokmLobbyConfig(rules = _uiState.value.rules, seats = drafts, mode = HokmPlayMode.ONLINE),
            sessionId = room.roomCode,
            random = Random.Default,
        )
        latestOnlineRoom = room
        activeOnlineRoster = seats
        onlineMemberLastSeenMs.clear()
        onlineDisconnectRecords = emptyMap()
        val nowMs = System.currentTimeMillis()
        state.players.filter { !it.isBot && it.id != uid }.forEach { onlineMemberLastSeenMs[it.id] = nowMs }
        _uiState.update {
            it.copy(
                matchState = state,
                viewingSeat = state.players.firstOrNull { p -> p.id == uid }?.seat ?: 0,
                privacyCurtainSeat = null,
                activeOnlineRoomCode = room.roomCode,
                activeOnlineHostUid = room.hostUid,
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
                    phase = state.phase.name,
                    revision = state.revision,
                    boardMap = HokmStateCodec.encodeBoardMap(state),
                    updatedRoster = seats,
                    gameId = GameCatalog.HOKM_ID,
                    privateSeatPayloads = HokmStateCodec.encodePrivateSeatPayloads(state, memberUids, room.hostUid),
                ).onFailure { err ->
                    postError(err.message ?: "Could not publish online Hokm table.", "انتشار میز آنلاین حکم ممکن نشد.")
                }
                startHostOnlineActionObserver(room.roomCode)
                ensureOnlineWatchdogRunning(room.roomCode)
                playSfx(BoardSfx.MILESTONE_FANFARE)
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
                if (state != null && (state.mode != HokmPlayMode.ONLINE || state.phase == HokmPhase.MATCH_OVER)) break
                firestoreRepo.submitRawRoomAction(
                    room = activeRoom,
                    actionType = "HOKM_HEARTBEAT",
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
                val state = _uiState.value.matchState ?: break
                if (state.mode != HokmPlayMode.ONLINE || state.phase == HokmPhase.MATCH_OVER) break
                val now = System.currentTimeMillis()
                var records = onlineDisconnectRecords
                for (player in state.players) {
                    if (player.isBot || player.id == room.hostUid || player.disconnectedBotTakeover) continue
                    val lastSeen = onlineMemberLastSeenMs[player.id]
                    if (lastSeen != null && (now - lastSeen) >= 35_000L && player.id !in records) {
                        records = HokmDisconnectSupport.markDisconnected(records, player.id, now)
                    }
                }
                val (updated, nextRecords) = HokmDisconnectSupport.evaluateTimeouts(state, records, now)
                onlineDisconnectRecords = nextRecords
                if (updated.revision != state.revision) {
                    _uiState.update {
                        it.copy(
                            matchState = updated,
                            botThinking = actionableBotSeat(updated) != null,
                        )
                    }
                    publishOnlineState(updated, roomCode)
                    scheduleBotsIfNeeded()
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
                actionType = "HOKM_RECLAIM_SEAT",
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
                    postError(err.message ?: "Lost online action feed.", "اتصال به حرکات آنلاین قطع شد.")
                }
                .collect { envelopes ->
                    processOnlineActions(roomCode, envelopes)
                }
        }
    }

    private suspend fun processOnlineActions(roomCode: String, envelopes: List<OnlineActionEnvelope>) {
        val activeMatch = _uiState.value.matchState ?: return
        if (activeMatch.mode != HokmPlayMode.ONLINE || latestOnlineRoom?.roomCode != roomCode) return
        val pending = envelopes.filter { !it.processed && it.actionId !in processedOnlineActionIds }
        if (pending.isEmpty()) return

        var latest = activeMatch
        var changed = false
        val nowMs = System.currentTimeMillis()
        for (envelope in pending) {
            processedOnlineActionIds.add(envelope.actionId)
            when (envelope.action.actionType) {
                "HOKM_HEARTBEAT", "HOKM_RECLAIM_SEAT" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val (restored, cleaned) = HokmDisconnectSupport.markReconnected(
                        state = latest,
                        records = onlineDisconnectRecords,
                        playerId = envelope.senderUid,
                        nowMs = nowMs,
                    )
                    onlineDisconnectRecords = cleaned
                    if (restored.revision != latest.revision) {
                        latest = restored
                        changed = true
                    }
                    firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
                    continue
                }
                "HOKM_DISCONNECT" -> {
                    onlineMemberLastSeenMs.remove(envelope.senderUid)
                    onlineDisconnectRecords = HokmDisconnectSupport.markDisconnected(
                        records = onlineDisconnectRecords,
                        playerId = envelope.senderUid,
                        nowMs = nowMs,
                    )
                    firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
                    continue
                }
                "HOKM_ACTION" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val (restored, cleaned) = HokmDisconnectSupport.markReconnected(
                        state = latest,
                        records = onlineDisconnectRecords,
                        playerId = envelope.senderUid,
                        nowMs = nowMs,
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
            val payload = envelope.rawPayload["action"] as? Map<String, Any?>
            val rawAction = HokmStateCodec.decodeActionPayload(payload)
            val senderSeat = latest.players.firstOrNull { it.id == envelope.senderUid }?.seat
            val boundAction = if (rawAction != null && senderSeat != null) bindSeat(rawAction, senderSeat) else null
            if (boundAction != null) {
                val res = HokmEngine.reduce(latest, boundAction, random = Random(System.nanoTime()))
                if (res.accepted) {
                    latest = res.state
                    changed = true
                }
            }
            firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
        }
        if (!changed) return

        val trickJustCompleted = isTrickCompletionTransition(activeMatch, latest)
        val dramatic = deriveDramaticCue(activeMatch, latest)
        _uiState.update {
            it.copy(
                matchState = latest,
                dramaticCue = dramatic ?: it.dramaticCue,
                botThinking = !trickJustCompleted && actionableBotSeat(latest) != null,
            )
        }
        publishOnlineState(latest, roomCode)
        if (latest.phase == HokmPhase.MATCH_OVER) emitCompletion(latest)
        if (trickJustCompleted) {
            startTrickHoldAndSweep(latest)
        } else if (latest.phase != HokmPhase.MATCH_OVER) {
            scheduleBotsIfNeeded()
        }
    }

    private fun publishOnlineState(state: HokmMatchState, roomCode: String) {
        val room = latestOnlineRoom ?: return
        val finished = state.phase == HokmPhase.MATCH_OVER
        val memberUids = room.memberUids.ifEmpty { state.players.filter { !it.isBot }.map { it.id } }
        val winnerUids = if (finished) {
            val winTeam = state.winnerTeam
            if (winTeam != null) {
                state.players.filter { it.teamId == winTeam && !it.isBot && !it.id.startsWith("hokm_bot_") && !it.id.startsWith("bot_") }.map { it.id }
            } else emptyList()
        } else null
        val finishedCount = if (finished) state.players.size else null
        viewModelScope.launch {
            firestoreRepo.publishHostRawBoardState(
                roomCode = roomCode,
                status = if (finished) "FINISHED" else "IN_PROGRESS",
                turnNumber = state.roundNumber,
                phase = state.phase.name,
                revision = state.revision,
                boardMap = HokmStateCodec.encodeBoardMap(state),
                updatedRoster = activeOnlineRoster.ifEmpty { room.roster },
                gameId = GameCatalog.HOKM_ID,
                privateSeatPayloads = HokmStateCodec.encodePrivateSeatPayloads(state, memberUids, room.hostUid),
                winnerUids = winnerUids,
                finishedPlayerCount = finishedCount,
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
                postError(err.message ?: "Could not publish Hokm state.", "انتشار وضعیت حکم ممکن نشد.")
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
        onlineMemberLastSeenMs.clear()
        onlineDisconnectRecords = emptyMap()
        latestOnlineRoom = null
        activeOnlineRoster = emptyList()
    }

    // ------------------------------------------------------------------
    // Nearby P2P Host / Guest
    // ------------------------------------------------------------------

    fun hostNearbyTable() {
        val ui = _uiState.value
        nearbyEndpointToPlayerId.clear()
        _uiState.update { it.copy(nearbyRoster = emptyList()) }
        nearbyManager.startHosting(
            hostDisplayName = ui.localDisplayName,
            playerId = ui.localPlayerId.ifBlank { "hokm_host" },
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.HOKM_ID,
            onlineUid = currentUid(),
        )
    }

    fun scanNearbyTables() {
        val ui = _uiState.value
        nearbyManager.startScanning(
            guestDisplayName = ui.localDisplayName,
            playerId = ui.localPlayerId.ifBlank { "hokm_guest" },
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.HOKM_ID,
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
        val current = _uiState.value
        if (nearbyState.value.role != NearbyRole.HOST) return
        val hostId = current.localPlayerId.ifBlank { "hokm_host" }
        val roster = padToFourSeats(
            seats = current.nearbyRoster,
            hostId = hostId,
            hostName = current.localDisplayName,
            hostAvatar = current.localAvatarId,
        )
        val drafts = roster.map { seat ->
            HokmSeatDraft(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                difficulty = current.botDifficulty,
            )
        }
        val state = HokmEngine.createMatch(
            config = HokmLobbyConfig(rules = current.rules, seats = drafts, mode = HokmPlayMode.NEARBY),
            sessionId = "hokm_nearby_${UUID.randomUUID().toString().take(8)}",
            random = Random.Default,
        )
        detachOnlineRuntime()
        _uiState.update {
            it.copy(
                matchState = state,
                viewingSeat = state.players.firstOrNull { p -> p.id == hostId }?.seat ?: 0,
                privacyCurtainSeat = null,
                nearbyRoster = roster,
                botThinking = false,
            )
        }
        nearbyManager.lockMatchSeats(
            allowedHumanPlayerIds = state.players.filterNot { it.isBot }.map { it.id }.toSet(),
            botPlayerIds = state.players.filter { it.isBot }.map { it.id }.toSet(),
        )
        nearbyManager.updateHostMatchStatus(true)
        sendNearbyStateToAll(state)
        nearbyManager.broadcastRoster(roster = roster, voiceChatEnabled = current.nearbyVoiceChatEnabled)
        playSfx(BoardSfx.MILESTONE_FANFARE)
    }

    private fun observeNearbyPackets() {
        viewModelScope.launch {
            nearbyManager.incomingPackets.collect { (endpointId, packet) ->
                if (packet.gameId != GameCatalog.HOKM_ID) return@collect
                when (packet.type) {
                    "HELLO" -> handleNearbyHello(endpointId, packet)
                    "SEAT_ASSIGNED" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        val assigned = packet.assignedPlayerId?.takeIf { it.isNotBlank() } ?: return@collect
                        nearbyEndpointToPlayerId[endpointId] = assigned
                        _uiState.update { current ->
                            val view = current.matchState?.players?.firstOrNull { it.id == assigned }?.seat ?: current.viewingSeat
                            current.copy(localPlayerId = assigned, viewingSeat = view)
                        }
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
                        val remote = HokmStateCodec.decodeState(packet.stateJson) ?: return@collect
                        val previous = _uiState.value.matchState
                        if (previous != null && previous.sessionId == remote.sessionId && remote.revision <= previous.revision) {
                            return@collect
                        }
                        val localId = _uiState.value.localPlayerId
                        val view = remote.players.firstOrNull { it.id == localId }?.seat ?: 0
                        val trickJustCompleted = isTrickCompletionTransition(previous, remote)
                        val dramatic = if (previous != null) deriveDramaticCue(previous, remote) else null
                        _uiState.update {
                            it.copy(
                                matchState = remote,
                                viewingSeat = view,
                                privacyCurtainSeat = null,
                                dramaticCue = dramatic ?: it.dramaticCue,
                                botThinking = !trickJustCompleted && actionableBotSeat(remote) != null,
                            )
                        }
                        if (remote.phase == HokmPhase.MATCH_OVER) emitCompletion(remote)
                        if (trickJustCompleted) startTrickHoldAndSweep(remote)
                    }
                    "PLAYER_ACTION" -> {
                        if (nearbyState.value.role != NearbyRole.HOST) return@collect
                        val decoded = HokmStateCodec.decodeActionJson(packet.actionJson) ?: return@collect
                        val current = _uiState.value.matchState ?: return@collect
                        val senderId = nearbyEndpointToPlayerId[endpointId]
                            ?: nearbyManager.authenticatedPlayerIdForEndpoint(endpointId)
                            ?: return@collect
                        val senderSeat = current.players.firstOrNull { it.id == senderId }?.seat ?: return@collect
                        val bound = bindSeat(decoded, senderSeat) ?: return@collect
                        applyAuthoritativeAction(bound, broadcastNearby = true)
                    }
                }
            }
        }
    }

    private fun observeNearbyDisconnects() {
        viewModelScope.launch {
            nearbyManager.disconnectedPlayerIds.collect { playerId ->
                nearbyEndpointToPlayerId.entries.removeAll { it.value == playerId }
                val current = _uiState.value
                val state = current.matchState
                if (state == null) {
                    if (nearbyState.value.role == NearbyRole.HOST) {
                        val roster = current.nearbyRoster.filterNot { it.id == playerId }
                        _uiState.update { it.copy(nearbyRoster = roster) }
                        nearbyManager.broadcastRoster(roster = roster, voiceChatEnabled = current.nearbyVoiceChatEnabled)
                    }
                    return@collect
                }
                if (state.mode == HokmPlayMode.NEARBY && nearbyState.value.role == NearbyRole.HOST) {
                    applyAuthoritativeAction(
                        HokmAction.SetSeatDisconnected(playerId, true),
                        broadcastNearby = true,
                    )
                }
            }
        }
    }

    private fun handleNearbyHello(endpointId: String, packet: NearbyWirePacket) {
        if (nearbyState.value.role != NearbyRole.HOST) return
        val playerId = packet.senderPlayerId?.takeIf { it.isNotBlank() } ?: endpointId
        val name = packet.senderName?.ifBlank { "Player" } ?: "Player"
        val avatar = packet.senderAvatarId ?: 0
        nearbyEndpointToPlayerId.entries.removeAll { it.value == playerId && it.key != endpointId }
        nearbyEndpointToPlayerId[endpointId] = playerId
        nearbyManager.replacePlayerEndpoint(playerId, endpointId)

        val active = _uiState.value.matchState
        if (active != null && active.phase != HokmPhase.MATCH_OVER) {
            val existing = active.players.firstOrNull { it.id == playerId }
            if (existing != null) {
                if (existing.disconnectedBotTakeover) {
                    applyAuthoritativeAction(HokmAction.ReclaimSeat(playerId), broadcastNearby = true)
                }
                val latest = _uiState.value.matchState ?: active
                nearbyManager.sendGameStateJsonToEndpoint(
                    endpointId = endpointId,
                    gameId = GameCatalog.HOKM_ID,
                    stateJson = HokmStateCodec.encodeRedactedState(latest, existing.seat),
                    voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
                )
            } else {
                nearbyManager.sendJoinRejected(
                    endpointId = endpointId,
                    gameId = GameCatalog.HOKM_ID,
                    message = "This Hokm table is already full.",
                )
                nearbyManager.disconnectEndpoint(endpointId)
            }
            return
        }

        val existing = _uiState.value.nearbyRoster
        val candidate = LobbySeat(
            id = playerId,
            name = name,
            colorIndex = existing.size % 4,
            ready = true,
            host = false,
            avatarId = avatar,
            isBot = false,
            onlineUid = null,
        )
        val roster = (existing.filterNot { it.id == playerId } + candidate).take(4)
        _uiState.update { it.copy(nearbyRoster = roster) }
        nearbyManager.broadcastRoster(roster = roster, voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled)
        nearbyManager.sendSeatAssigned(endpointId, GameCatalog.HOKM_ID, playerId)
    }

    private fun sendNearbyStateToAll(state: HokmMatchState) {
        val voice = _uiState.value.nearbyVoiceChatEnabled
        nearbyState.value.connectedEndpoints.keys.forEach { endpointId ->
            val playerId = nearbyEndpointToPlayerId[endpointId]
            val seat = state.players.firstOrNull { it.id == playerId }?.seat
            nearbyManager.sendGameStateJsonToEndpoint(
                endpointId = endpointId,
                gameId = GameCatalog.HOKM_ID,
                stateJson = HokmStateCodec.encodeRedactedState(state, seat),
                voiceChatEnabled = voice,
            )
        }
    }

    private fun bindSeat(action: HokmAction, seat: Int): HokmAction? = when (action) {
        is HokmAction.DeclareTrump -> HokmAction.DeclareTrump(seat, action.mode)
        is HokmAction.PlayCard -> HokmAction.PlayCard(seat, action.cardId)
        is HokmAction.DecideBaam -> HokmAction.DecideBaam(seat, action.pushForBaam)
        else -> null
    }

    // ------------------------------------------------------------------
    // Match Completion & Audio Helpers
    // ------------------------------------------------------------------

    private fun emitCompletion(state: HokmMatchState) {
        if (!completionEmittedSessions.add(state.sessionId)) return
        val winnerTeam = state.winnerTeam ?: return
        val localPlayer = state.players.firstOrNull {
            it.id == _uiState.value.localPlayerId || it.id == currentUid()
        } ?: state.players.firstOrNull() ?: return
        val localTeam = localPlayer.teamId
        val won = localTeam == winnerTeam
        val winnerNames = state.players.filter { it.teamId == winnerTeam }.joinToString(" & ") { it.name }
        val localWonRounds = state.roundHistory.filter { it.winningTeam == localTeam }
        val detailedRecord = HokmStatsAggregator.fromMatchState(
            state = state,
            localSeat = localPlayer.seat,
        )

        _matchCompletions.tryEmit(
            HokmMatchCompletion(
                sessionId = state.sessionId,
                mode = state.mode,
                localPlayerId = localPlayer.id,
                localPlayerName = localPlayer.name,
                winnerName = winnerNames.ifBlank { "Team ${winnerTeam + 1}" },
                localRank = if (won) 1 else 2,
                wonMatch = won,
                localTeamScore = state.teamScore(localTeam),
                wonWithKot = localWonRounds.any { it.outcome == HokmHandOutcome.KOT },
                wonWithHakemKoti = localWonRounds.any { it.outcome == HokmHandOutcome.HAKEM_KOTI },
                wonWithBaam = localWonRounds.any { it.outcome == HokmHandOutcome.BAAM || it.outcome == HokmHandOutcome.PAR_BAAM },
                wonNoTrumpHand = localWonRounds.any { it.trumpMode.isNoTrump },
                onlineRoomCode = state.sessionId.takeIf { state.mode == HokmPlayMode.ONLINE },
                matchRecord = detailedRecord,
            ),
        )
        _missionEvents.tryEmit(
            MissionEvent.MatchFinished(
                gameId = GameCatalog.HOKM_ID,
                won = won,
                completedMonopolies = 0,
            ),
        )
        if (state.mode == HokmPlayMode.PASS_AND_PLAY) {
            matchStore.clearLocalMatch(GameCatalog.HOKM_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
        }
    }

    private fun playActionSfx(action: HokmAction, next: HokmMatchState, dramatic: HokmDramaticCue?) {
        val sfx = when {
            dramatic?.kind == HokmDramaticCueKind.BAAM || dramatic?.kind == HokmDramaticCueKind.PAR_BAAM ->
                BoardSfx.MILESTONE_FANFARE
            dramatic?.kind == HokmDramaticCueKind.HAKEM_KOTI || dramatic?.kind == HokmDramaticCueKind.KOT ->
                BoardSfx.TRADE_ACCEPTED
            dramatic?.kind == HokmDramaticCueKind.FAILED_BAAM -> BoardSfx.TRADE_REJECTED
            next.phase == HokmPhase.MATCH_OVER || next.phase == HokmPhase.HAND_SUMMARY -> BoardSfx.MILESTONE_FANFARE
            action is HokmAction.PlayCard -> BoardSfx.TILE_PLACE
            action is HokmAction.DeclareTrump -> BoardSfx.TRADE_ACCEPTED
            else -> BoardSfx.BUTTON_CLICK
        }
        playSfx(sfx)
    }

    private fun playSfx(sfx: BoardSfx) {
        soundManager?.play(sfx, volumeScale = 0.82f)
    }

    private fun postError(en: String, fa: String) {
        _uiState.update { it.copy(lastErrorEn = en, lastErrorFa = fa) }
        soundManager?.play(BoardSfx.TRADE_REJECTED, volumeScale = 0.6f)
    }

    private fun currentUid(): String? =
        runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()?.takeIf { it.isNotBlank() }

    private fun defaultFourSeats(
        localId: String,
        name: String,
        avatar: Int,
        difficulty: HokmDifficulty,
    ): List<HokmSeatDraft> = listOf(
        HokmSeatDraft(id = localId, name = name, avatarId = avatar, isBot = false),
        HokmSeatDraft(id = "hokm_bot_1", name = "Darius", avatarId = 4, isBot = true, difficulty = difficulty),
        HokmSeatDraft(id = "hokm_bot_2", name = "Parisa", avatarId = 9, isBot = true, difficulty = difficulty),
        HokmSeatDraft(id = "hokm_bot_3", name = "Kaveh", avatarId = 14, isBot = true, difficulty = difficulty),
    )

    private fun padToFourSeats(
        seats: List<LobbySeat>,
        hostId: String,
        hostName: String,
        hostAvatar: Int,
    ): List<LobbySeat> {
        val base = buildList {
            if (seats.none { it.id == hostId }) {
                add(
                    LobbySeat(
                        id = hostId,
                        name = hostName,
                        colorIndex = 0,
                        ready = true,
                        host = true,
                        avatarId = hostAvatar,
                        isBot = false,
                    ),
                )
            }
            addAll(seats)
        }.take(4)
        if (base.size >= 4) return base
        val botNames = listOf("Darius", "Parisa", "Kaveh", "Niloofar")
        return buildList {
            addAll(base)
            while (size < 4) {
                val idx = size
                add(
                    LobbySeat(
                        id = "hokm_bot_${UUID.randomUUID().toString().take(6)}",
                        name = botNames.getOrElse(idx) { "Bot $idx" },
                        colorIndex = idx,
                        ready = true,
                        isBot = true,
                        avatarId = (idx * 5 + 3) % 30,
                        botDifficulty = _uiState.value.botDifficulty.name,
                    ),
                )
            }
        }
    }

    fun onAppForegrounded() {
        val room = latestOnlineRoom
        val uid = currentUid()
        if (room != null && room.status == "IN_PROGRESS" && uid != null) {
            ensureOnlineHostRuntime(room, uid)
            if (room.hostUid != uid) {
                reclaimLocalOnlineSeat()
            }
        }
        val state = _uiState.value.matchState
        if (state != null && state.phase != HokmPhase.MATCH_OVER) {
            if (_uiState.value.heldCompletedTrick != null && trickHoldJob?.isActive != true) {
                _uiState.update { it.copy(heldCompletedTrick = null, trickSweepActive = false) }
            }
            if (botTurnJob?.isActive != true) {
                scheduleBotsIfNeeded()
            }
        }
    }

    companion object {
        private const val KEY_DECK = "deck_skin"
    }
}
