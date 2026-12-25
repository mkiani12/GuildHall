package com.example.games.hearts.viewmodel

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
import com.example.games.hearts.engine.HeartsAction
import com.example.games.hearts.engine.HeartsBotEngine
import com.example.games.hearts.engine.HeartsDisconnectRecord
import com.example.games.hearts.engine.HeartsDisconnectSupport
import com.example.games.hearts.engine.HeartsEngine
import com.example.games.hearts.engine.HeartsStateCodec
import com.example.games.hearts.model.HeartsDifficulty
import com.example.games.hearts.model.HeartsLobbyConfig
import com.example.games.hearts.model.HeartsMatchState
import com.example.games.hearts.model.HeartsPassDirection
import com.example.games.hearts.model.HeartsPhase
import com.example.games.hearts.model.HeartsPlayMode
import com.example.games.hearts.model.HeartsRules
import com.example.games.hearts.model.HeartsSeatDraft
import com.example.games.hearts.model.HeartsTrick
import com.example.games.hearts.model.HeartsVariant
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

data class HeartsMatchCompletion(
    val sessionId: String,
    val mode: HeartsPlayMode,
    val localPlayerId: String,
    val localPlayerName: String,
    val winnerName: String,
    val localRank: Int,
    val wonMatch: Boolean,
    val localTotalScore: Int,
    val shotTheMoon: Boolean,
    val cleanZeroHand: Boolean,
    val dodgedQueenEntireMatch: Boolean,
    val capturedJackOfDiamonds: Boolean,
    val onlineRoomCode: String? = null,
    val playerCount: Int = 4,
)

enum class HeartsDramaticCueKind {
    HEARTS_BROKEN,
    QUEEN_OF_SPADES,
    JACK_OF_DIAMONDS,
    SHOOT_THE_MOON,
    TIE_BREAKER,
    TRICK_CANCELLED,
}

data class HeartsDramaticCue(
    val id: String,
    val kind: HeartsDramaticCueKind,
    val actorSeat: Int?,
    val detailValue: Int = 0,
)

data class HeartsPassFlightLeg(
    val fromSeat: Int,
    val toSeat: Int,
    val cardCount: Int,
)

data class HeartsPassSwapAnimation(
    val token: Long,
    val direction: HeartsPassDirection,
    val seatCount: Int,
    val cardCount: Int,
    val legs: List<HeartsPassFlightLeg> = buildFlightLegs(direction, seatCount, cardCount),
) {
    companion object {
        fun buildFlightLegs(
            direction: HeartsPassDirection,
            seatCount: Int,
            cardCount: Int,
        ): List<HeartsPassFlightLeg> {
            if (direction == HeartsPassDirection.HOLD || cardCount <= 0 || seatCount <= 1) return emptyList()
            return (0 until seatCount).mapNotNull { senderSeat ->
                val recipientSeat = direction.recipientSeat(senderSeat, seatCount)
                if (recipientSeat == senderSeat) null
                else HeartsPassFlightLeg(fromSeat = senderSeat, toSeat = recipientSeat, cardCount = cardCount)
            }
        }
    }
}

data class HeartsUiState(
    val localPlayerId: String = "",
    val localDisplayName: String = "Guild Player",
    val localAvatarId: Int = 0,
    val variant: HeartsVariant = HeartsVariant.CLASSIC,
    val playerCount: Int = HeartsMatchState.DEFAULT_SEAT_COUNT,
    val targetScore: Int = HeartsRules.DEFAULT_TARGET_SCORE,
    val jackOfDiamondsBonus: Boolean = false,
    val queenBreaksHearts: Boolean = false,
    val botDifficulty: HeartsDifficulty = HeartsDifficulty.MEDIUM,
    val deckSkin: ShelemDeckSkin = ShelemCosmetics.defaultDeckSkin,
    val rules: HeartsRules = HeartsRules.DEFAULT,
    val passAndPlaySeats: List<HeartsSeatDraft> = emptyList(),
    val selectedPassCardIds: Set<String> = emptySet(),
    val matchState: HeartsMatchState? = null,
    val viewingSeat: Int? = null,
    val privacyCurtainSeat: Int? = null,
    val heldCompletedTrick: HeartsTrick? = null,
    val trickSweepActive: Boolean = false,
    val passSwapAnimation: HeartsPassSwapAnimation? = null,
    val dramaticCue: HeartsDramaticCue? = null,
    val heartsBrokenEffectToken: Long = 0L,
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
    val isOnline: Boolean get() = matchState?.mode == HeartsPlayMode.ONLINE
    val isNearby: Boolean get() = matchState?.mode == HeartsPlayMode.NEARBY
    val isPassAndPlay: Boolean get() = matchState?.mode == HeartsPlayMode.PASS_AND_PLAY
}

class HeartsSessionViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferencesStore(application)
    private val matchStore = ActiveMatchPersistenceStore(application)
    private val firestoreRepo by lazy { FirestoreOnlineRepository(application) }
    val nearbyManager = NearbyConnectionsManager(application)
    val nearbyState = nearbyManager.state

    private val cosmeticPrefs by lazy {
        application.getSharedPreferences("hearts_cosmetics", Application.MODE_PRIVATE)
    }

    private val _uiState = MutableStateFlow(HeartsUiState())
    val uiState: StateFlow<HeartsUiState> = _uiState.asStateFlow()

    private val _missionEvents = MutableSharedFlow<MissionEvent>(extraBufferCapacity = 8)
    val missionEvents: SharedFlow<MissionEvent> = _missionEvents.asSharedFlow()

    private val _matchCompletions = MutableSharedFlow<HeartsMatchCompletion>(extraBufferCapacity = 4)
    val matchCompletions: SharedFlow<HeartsMatchCompletion> = _matchCompletions.asSharedFlow()

    private var soundManager: GuildSoundManager? = null
    private var botTurnJob: Job? = null
    private var trickHoldJob: Job? = null
    private var passSwapJob: Job? = null
    private var onlineActionsJob: Job? = null
    private var onlineHeartbeatJob: Job? = null
    private var onlineWatchdogJob: Job? = null
    private var latestOnlineRoom: OnlineRoomSummary? = null
    private var activeOnlineRoster: List<LobbySeat> = emptyList()
    private val onlineMemberLastSeenMs = mutableMapOf<String, Long>()
    private var onlineDisconnectRecords: Map<String, HeartsDisconnectRecord> = emptyMap()
    private val processedOnlineActionIds = mutableSetOf<String>()
    private val completionEmittedSessions = mutableSetOf<String>()
    private val isStartingOnlineMatch = AtomicBoolean(false)
    private val nearbyEndpointToPlayerId = mutableMapOf<String, String>()

    init {
        viewModelScope.launch {
            val id = prefs.getOrCreateDevicePlayerId()
            val (saved, savedDeck) = withContext(Dispatchers.IO) {
                val match = matchStore.loadLocalMatchSummary(GameCatalog.HEARTS_ID)
                val deck = ShelemCosmetics.deckSkin(cosmeticPrefs.getString(KEY_DECK, null))
                match to deck
            }
            _uiState.update { current ->
                current.copy(
                    localPlayerId = id,
                    savedLocalMatch = saved,
                    deckSkin = savedDeck,
                    passAndPlaySeats = if (current.passAndPlaySeats.isEmpty()) {
                        defaultSeatsForCount(
                            count = current.playerCount,
                            localId = id,
                            name = current.localDisplayName,
                            avatar = current.localAvatarId,
                            difficulty = current.botDifficulty,
                        )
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

    fun setVariant(variant: HeartsVariant) {
        _uiState.update { current ->
            if (current.variant == variant) return@update current
            val nextPlayerCount = when (variant) {
                HeartsVariant.CLASSIC -> current.playerCount.coerceIn(
                    HeartsMatchState.MIN_PLAYERS,
                    HeartsMatchState.MAX_PLAYERS_CLASSIC,
                )
                HeartsVariant.CANCELLING -> if (current.playerCount < HeartsMatchState.MIN_PLAYERS_CANCELLING) {
                    5
                } else {
                    current.playerCount.coerceIn(
                        HeartsMatchState.MIN_PLAYERS_CANCELLING,
                        HeartsMatchState.MAX_PLAYERS,
                    )
                }
            }
            val nextTarget = HeartsRules.defaultTargetScoreFor(variant)
            val nextJackBonus = if (variant == HeartsVariant.CANCELLING) true else current.jackOfDiamondsBonus
            val defaults = defaultSeatsForCount(
                count = nextPlayerCount,
                localId = current.localPlayerId.ifBlank { "hearts_local_0" },
                name = current.localDisplayName,
                avatar = current.localAvatarId,
                difficulty = current.botDifficulty,
            )
            val resized = defaults.mapIndexed { idx, fallback ->
                current.passAndPlaySeats.getOrNull(idx) ?: fallback
            }
            current.copy(
                variant = variant,
                playerCount = nextPlayerCount,
                targetScore = nextTarget,
                jackOfDiamondsBonus = nextJackBonus,
                rules = current.rules.copy(
                    variant = variant,
                    playerCount = nextPlayerCount,
                    targetScore = nextTarget,
                    jackOfDiamondsBonus = nextJackBonus,
                ),
                passAndPlaySeats = resized,
            )
        }
    }

    fun setPlayerCount(count: Int) {
        _uiState.update { current ->
            val safe = count.coerceIn(current.rules.minPlayers(), current.rules.maxPlayers())
            val defaults = defaultSeatsForCount(
                count = safe,
                localId = current.localPlayerId.ifBlank { "hearts_local_0" },
                name = current.localDisplayName,
                avatar = current.localAvatarId,
                difficulty = current.botDifficulty,
            )
            val resized = defaults.mapIndexed { idx, fallback ->
                current.passAndPlaySeats.getOrNull(idx) ?: fallback
            }
            current.copy(
                playerCount = safe,
                rules = current.rules.copy(playerCount = safe),
                passAndPlaySeats = resized,
            )
        }
    }

    fun setTargetScore(score: Int) {
        _uiState.update { current ->
            val valid = HeartsRules.targetScoreChoicesFor(current.variant)
            val safe = if (score in valid) score else HeartsRules.defaultTargetScoreFor(current.variant)
            current.copy(targetScore = safe, rules = current.rules.copy(targetScore = safe))
        }
    }

    fun setJackOfDiamondsBonus(enabled: Boolean) {
        _uiState.update {
            it.copy(
                jackOfDiamondsBonus = enabled,
                rules = it.rules.copy(jackOfDiamondsBonus = enabled),
            )
        }
    }

    fun setQueenBreaksHearts(enabled: Boolean) {
        _uiState.update {
            it.copy(
                queenBreaksHearts = enabled,
                rules = it.rules.copy(queenBreaksHearts = enabled),
            )
        }
    }

    fun setBotDifficulty(difficulty: HeartsDifficulty) {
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

    fun updatePassSeat(index: Int, name: String? = null, isBot: Boolean? = null, difficulty: HeartsDifficulty? = null) {
        _uiState.update { current ->
            if (index !in 1 until current.passAndPlaySeats.size) return@update current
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

    fun togglePassCard(cardId: String) {
        _uiState.update { current ->
            val state = current.matchState ?: return@update current
            if (state.phase != HeartsPhase.PASSING || current.passSwapAnimation != null) return@update current
            val seat = localActingSeat(current, state) ?: return@update current
            val player = state.playerAt(seat) ?: return@update current
            val requiredCount = state.passCardCount
            if (player.hasSubmittedPassFor(requiredCount) || player.effectiveIsBot) return@update current
            if (player.hand.none { it.id == cardId }) return@update current

            val nextSet = if (cardId in current.selectedPassCardIds) {
                current.selectedPassCardIds - cardId
            } else if (current.selectedPassCardIds.size < requiredCount) {
                current.selectedPassCardIds + cardId
            } else {
                current.selectedPassCardIds
            }
            current.copy(selectedPassCardIds = nextSet)
        }
    }

    fun clearPassSelection() {
        _uiState.update { it.copy(selectedPassCardIds = emptySet()) }
    }

    fun confirmPassSelection() {
        val current = _uiState.value
        val state = current.matchState ?: return
        if (state.phase != HeartsPhase.PASSING || current.passSwapAnimation != null) return
        val seat = localActingSeat(current, state) ?: return
        val requiredCount = state.passCardCount
        val selected = current.selectedPassCardIds.toList()
        if (selected.size != requiredCount) {
            postError("Select $requiredCount cards to pass.", "$requiredCount کارت برای پاس انتخاب کنید.")
            return
        }
        _uiState.update { it.copy(selectedPassCardIds = emptySet()) }
        dispatchAction(HeartsAction.SubmitPass(seat = seat, cardIds = selected))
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
        val targetCount = current.playerCount.coerceIn(current.rules.minPlayers(), current.rules.maxPlayers())
        val seats = if (current.passAndPlaySeats.size == targetCount) {
            current.passAndPlaySeats
        } else {
            defaultSeatsForCount(
                count = targetCount,
                localId = current.localPlayerId.ifBlank { "hearts_local_0" },
                name = current.localDisplayName,
                avatar = current.localAvatarId,
                difficulty = current.botDifficulty,
            )
        }
        val state = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(
                rules = current.rules.copy(playerCount = seats.size),
                seats = seats,
                mode = HeartsPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "hearts_local_${UUID.randomUUID().toString().take(8)}",
            random = Random.Default,
        )
        detachOnlineRuntime()
        passSwapJob?.cancel()
        passSwapJob = null
        val firstHuman = state.players.firstOrNull { !it.isBot }?.seat ?: 0
        _uiState.update {
            it.copy(
                matchState = state,
                viewingSeat = firstHuman,
                privacyCurtainSeat = null,
                selectedPassCardIds = emptySet(),
                heldCompletedTrick = null,
                trickSweepActive = false,
                passSwapAnimation = null,
                dramaticCue = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                lastErrorEn = null,
                lastErrorFa = null,
                bannerEn = null,
                bannerFa = null,
                botThinking = actionableBotSeat(state) != null,
            )
        }
        playSfx(BoardSfx.MILESTONE_FANFARE)
        syncLocalPersistence(state)
        scheduleBotsIfNeeded()
    }

    fun restartLocalMatch() {
        discardSavedLocalMatch()
        startPassAndPlayMatch()
    }

    fun dismissPrivacyCurtain() {
        val current = _uiState.value
        val target = current.privacyCurtainSeat ?: current.viewingSeat
        _uiState.update {
            it.copy(
                privacyCurtainSeat = null,
                viewingSeat = target ?: it.viewingSeat,
                selectedPassCardIds = emptySet(),
            )
        }
        scheduleBotsIfNeeded()
    }

    fun exitMatch() {
        botTurnJob?.cancel()
        trickHoldJob?.cancel()
        trickHoldJob = null
        passSwapJob?.cancel()
        passSwapJob = null
        detachOnlineRuntime()
        _uiState.update {
            it.copy(
                matchState = null,
                viewingSeat = null,
                privacyCurtainSeat = null,
                selectedPassCardIds = emptySet(),
                heldCompletedTrick = null,
                trickSweepActive = false,
                passSwapAnimation = null,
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

    fun dispatchAction(action: HeartsAction) {
        val current = _uiState.value
        val state = current.matchState ?: return
        if (state.phase == HeartsPhase.MATCH_OVER) return

        if (action is HeartsAction.NextHand) {
            if (!isAuthoritative(state)) return
            applyAuthoritativeAction(
                action = action,
                broadcastNearby = state.mode == HeartsPlayMode.NEARBY && nearbyState.value.role == NearbyRole.HOST,
                onlineRoomCode = if (state.mode == HeartsPlayMode.ONLINE) latestOnlineRoom?.roomCode else null,
            )
            return
        }

        if (!canLocalUserAct(current, state)) {
            postError("It is not your turn.", "نوبت شما نیست.")
            return
        }

        when (state.mode) {
            HeartsPlayMode.PASS_AND_PLAY -> applyAuthoritativeAction(action)
            HeartsPlayMode.NEARBY -> {
                if (nearbyState.value.role == NearbyRole.HOST) {
                    applyAuthoritativeAction(action, broadcastNearby = true)
                } else {
                    nearbyManager.sendGameActionJsonToHost(
                        GameCatalog.HEARTS_ID,
                        HeartsStateCodec.encodeActionJson(action),
                    )
                }
            }
            HeartsPlayMode.ONLINE -> {
                val uid = currentUid()
                if (uid != null && latestOnlineRoom?.hostUid == uid) {
                    applyAuthoritativeAction(action, onlineRoomCode = latestOnlineRoom?.roomCode)
                } else {
                    val room = latestOnlineRoom ?: return
                    viewModelScope.launch {
                        firestoreRepo.submitRawRoomAction(
                            room = room,
                            actionType = "HEARTS_ACTION",
                            payloadMap = mapOf("action" to HeartsStateCodec.encodeActionPayload(action)),
                        ).onFailure { err ->
                            postError(err.message ?: "Could not send move.", "ارسال حرکت ممکن نشد.")
                        }
                    }
                }
            }
        }
    }

    private fun applyAuthoritativeAction(
        action: HeartsAction,
        broadcastNearby: Boolean = false,
        onlineRoomCode: String? = null,
    ) {
        val current = _uiState.value
        val state = current.matchState ?: return
        val result = HeartsEngine.reduce(state, action, random = Random(System.nanoTime()))
        if (!result.accepted) {
            postError(
                result.errorEn ?: "That move is not legal.",
                result.errorFa ?: "این حرکت مجاز نیست.",
            )
            return
        }
        val next = result.state
        val trickJustCompleted = isTrickCompletionTransition(state, next)
        val passJustCompleted = isPassCompletionTransition(state, next)
        val heartsJustBroke = !state.heartsBroken && next.heartsBroken
        val dramatic = deriveDramaticCue(state, next)
        val (view, curtain) = resolveViewAfterAction(current, next)

        _uiState.update {
            it.copy(
                matchState = next,
                viewingSeat = view,
                privacyCurtainSeat = curtain,
                selectedPassCardIds = if (next.phase != HeartsPhase.PASSING || curtain != null || action is HeartsAction.NextHand) {
                    emptySet()
                } else {
                    it.selectedPassCardIds
                },
                heldCompletedTrick = if (action is HeartsAction.NextHand) null else it.heldCompletedTrick,
                trickSweepActive = if (action is HeartsAction.NextHand) false else it.trickSweepActive,
                passSwapAnimation = if (action is HeartsAction.NextHand) null else it.passSwapAnimation,
                dramaticCue = dramatic ?: if (action is HeartsAction.NextHand) null else it.dramaticCue,
                heartsBrokenEffectToken = if (heartsJustBroke) it.heartsBrokenEffectToken + 1L else it.heartsBrokenEffectToken,
                botThinking = !trickJustCompleted && !passJustCompleted && actionableBotSeat(next) != null,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }

        if (action is HeartsAction.NextHand) {
            trickHoldJob?.cancel()
            trickHoldJob = null
            passSwapJob?.cancel()
            passSwapJob = null
        }

        playActionSfx(action, next, dramatic)
        syncLocalPersistence(next)
        if (broadcastNearby) sendNearbyStateToAll(next)
        if (onlineRoomCode != null) publishOnlineState(next, onlineRoomCode)

        if (next.phase == HeartsPhase.MATCH_OVER) {
            if (next.mode == HeartsPlayMode.NEARBY && nearbyState.value.role == NearbyRole.HOST) {
                nearbyManager.updateHostMatchStatus(false)
            }
            emitCompletion(next)
        }

        when {
            trickJustCompleted -> startTrickHoldAndSweep(next)
            passJustCompleted -> startPassSwapAnimation(state.passDirection, state.seatCount, state.passCardCount)
            next.phase != HeartsPhase.MATCH_OVER -> scheduleBotsIfNeeded()
        }
    }

    private fun isAuthoritative(state: HeartsMatchState): Boolean = when (state.mode) {
        HeartsPlayMode.PASS_AND_PLAY -> true
        HeartsPlayMode.NEARBY -> nearbyState.value.role == NearbyRole.HOST
        HeartsPlayMode.ONLINE -> currentUid() != null && latestOnlineRoom?.hostUid == currentUid()
    }

    private fun localActingSeat(ui: HeartsUiState, state: HeartsMatchState): Int? = when (state.mode) {
        HeartsPlayMode.PASS_AND_PLAY -> ui.viewingSeat
        else -> {
            val uid = currentUid()
            state.players.firstOrNull { it.id == uid || it.id == ui.localPlayerId }?.seat
        }
    }

    private fun canLocalUserAct(ui: HeartsUiState, state: HeartsMatchState): Boolean {
        if (ui.heldCompletedTrick != null || ui.passSwapAnimation != null) return false
        if (ui.privacyCurtainSeat != null && state.mode == HeartsPlayMode.PASS_AND_PLAY) return false
        val seat = localActingSeat(ui, state) ?: return false
        val player = state.playerAt(seat) ?: return false
        if (player.effectiveIsBot) return false
        return when (state.phase) {
            HeartsPhase.PASSING -> !player.hasSubmittedPassFor(state.passCardCount)
            HeartsPhase.PLAYING -> state.currentSeat == seat
            HeartsPhase.MOON_DECISION -> state.moonShooterSeat == seat
            else -> false
        }
    }

    private fun resolveViewAfterAction(previous: HeartsUiState, next: HeartsMatchState): Pair<Int?, Int?> {
        if (next.mode != HeartsPlayMode.PASS_AND_PLAY) {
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
        if (next.phase == HeartsPhase.HAND_SUMMARY || next.phase == HeartsPhase.MATCH_OVER) {
            return (previous.viewingSeat ?: humans.first().seat) to null
        }
        if (next.phase == HeartsPhase.PASSING) {
            val requiredCount = next.passCardCount
            val nextPendingHuman = humans.firstOrNull { !it.hasSubmittedPassFor(requiredCount) }
            if (nextPendingHuman == null) return previous.viewingSeat to null
            val showCurtain = previous.viewingSeat != nextPendingHuman.seat && previous.privacyCurtainSeat == null
            return nextPendingHuman.seat to if (showCurtain) nextPendingHuman.seat else null
        }
        val activeSeat = when (next.phase) {
            HeartsPhase.MOON_DECISION -> next.moonShooterSeat ?: next.currentSeat
            else -> next.currentSeat
        }
        val activePlayer = next.playerAt(activeSeat)
        if (activePlayer == null || activePlayer.effectiveIsBot) {
            return previous.viewingSeat to null
        }
        val showCurtain = previous.viewingSeat != activeSeat && previous.privacyCurtainSeat == null
        return activeSeat to if (showCurtain) activeSeat else null
    }

    private fun actionableBotSeat(state: HeartsMatchState): Int? = when (state.phase) {
        HeartsPhase.PASSING -> {
            val requiredCount = state.passCardCount
            state.players.firstOrNull { it.effectiveIsBot && !it.hasSubmittedPassFor(requiredCount) }?.seat
        }
        HeartsPhase.PLAYING -> state.playerAt(state.currentSeat)?.takeIf { it.effectiveIsBot }?.seat
        HeartsPhase.MOON_DECISION -> state.playerAt(state.moonShooterSeat)?.takeIf { it.effectiveIsBot }?.seat
        else -> null
    }

    private fun scheduleBotsIfNeeded() {
        val current = _uiState.value
        val state = current.matchState ?: return
        if (state.phase == HeartsPhase.MATCH_OVER || state.phase == HeartsPhase.HAND_SUMMARY) return
        if (!isAuthoritative(state)) return
        if (current.privacyCurtainSeat != null) return
        if (current.heldCompletedTrick != null || current.passSwapAnimation != null) return
        val seat = actionableBotSeat(state) ?: return

        botTurnJob?.cancel()
        botTurnJob = viewModelScope.launch {
            val delayMs = if (state.phase == HeartsPhase.PASSING) {
                220L + Random.nextLong(0, 140)
            } else {
                460L + Random.nextLong(0, 220)
            }
            delay(delayMs)
            val latest = _uiState.value.matchState ?: return@launch
            if (actionableBotSeat(latest) != seat) return@launch
            val action = withContext(Dispatchers.Default) {
                val rng = Random(System.nanoTime())
                when (latest.phase) {
                    HeartsPhase.PASSING -> {
                        val ids = HeartsBotEngine.choosePassCards(latest, seat, rng)
                        if (ids.size == latest.passCardCount) {
                            HeartsAction.SubmitPass(seat, ids)
                        } else {
                            null
                        }
                    }
                    HeartsPhase.MOON_DECISION -> {
                        val sub = HeartsBotEngine.shouldSubtractMoonFromSelf(latest, seat)
                        HeartsAction.ResolveMoon(seat, sub)
                    }
                    HeartsPhase.PLAYING -> {
                        HeartsBotEngine.chooseCard(latest, seat, rng)?.let { HeartsAction.PlayCard(seat, it.id) }
                    }
                    else -> null
                }
            } ?: return@launch
            applyAuthoritativeAction(
                action = action,
                broadcastNearby = latest.mode == HeartsPlayMode.NEARBY && nearbyState.value.role == NearbyRole.HOST,
                onlineRoomCode = if (latest.mode == HeartsPlayMode.ONLINE) latestOnlineRoom?.roomCode else null,
            )
        }
    }

    private fun isPassCompletionTransition(previous: HeartsMatchState?, next: HeartsMatchState): Boolean {
        if (previous == null) return false
        if (previous.sessionId != next.sessionId || previous.roundNumber != next.roundNumber) return false
        return previous.phase == HeartsPhase.PASSING &&
            next.phase == HeartsPhase.PLAYING &&
            previous.passDirection != HeartsPassDirection.HOLD
    }

    private fun startPassSwapAnimation(direction: HeartsPassDirection, seatCount: Int, cardCount: Int) {
        if (direction == HeartsPassDirection.HOLD || cardCount <= 0) return
        botTurnJob?.cancel()
        passSwapJob?.cancel()
        val anim = HeartsPassSwapAnimation(
            token = System.nanoTime(),
            direction = direction,
            seatCount = seatCount,
            cardCount = cardCount,
        )
        _uiState.update {
            it.copy(
                passSwapAnimation = anim,
                botThinking = false,
            )
        }
        playSfx(BoardSfx.TILE_PLACE)
        passSwapJob = viewModelScope.launch {
            delay(1_120L)
            _uiState.update { current ->
                if (current.passSwapAnimation?.token != anim.token) return@update current
                current.copy(
                    passSwapAnimation = null,
                    botThinking = current.matchState?.let { actionableBotSeat(it) != null } == true,
                )
            }
            scheduleBotsIfNeeded()
        }
    }

    private fun isTrickCompletionTransition(previous: HeartsMatchState?, next: HeartsMatchState): Boolean {
        if (previous == null) return false
        if (previous.sessionId != next.sessionId || previous.roundNumber != next.roundNumber) return false
        val completed = next.lastTrick ?: return false
        return next.completedTricks.size > previous.completedTricks.size && completed.plays.isNotEmpty()
    }

    private fun startTrickHoldAndSweep(next: HeartsMatchState) {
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

    private fun deriveDramaticCue(previous: HeartsMatchState, next: HeartsMatchState): HeartsDramaticCue? {
        // 1. Tie-breaker triggered at hand summary
        val summary = next.lastRoundSummary
        if (summary != null && previous.lastRoundSummary != summary && summary.tieBreakerTriggered) {
            return HeartsDramaticCue(
                id = "hearts_tie_${next.roundNumber}",
                kind = HeartsDramaticCueKind.TIE_BREAKER,
                actorSeat = null,
            )
        }
        // 2. Shoot the Moon achieved!
        if (previous.phase != HeartsPhase.MOON_DECISION && next.phase == HeartsPhase.MOON_DECISION && next.moonShooterSeat != null) {
            return HeartsDramaticCue(
                id = "hearts_moon_${next.roundNumber}_${next.moonShooterSeat}",
                kind = HeartsDramaticCueKind.SHOOT_THE_MOON,
                actorSeat = next.moonShooterSeat,
                detailValue = next.rules.moonPoints,
            )
        }
        // 3. Trick just completed: All-Cancelled Kitty, Q♠ hit, or J♦ bonus
        if (next.completedTricks.size > previous.completedTricks.size) {
            val last = next.lastTrick
            if (last != null) {
                if (last.wasAllCancelled && last.winnerSeat == null) {
                    return HeartsDramaticCue(
                        id = "hearts_cancelled_${next.roundNumber}_${last.index}",
                        kind = HeartsDramaticCueKind.TRICK_CANCELLED,
                        actorSeat = last.leaderSeat,
                        detailValue = next.withheldCards.size,
                    )
                }
                val queenCount = last.plays.count { it.card.isQueenOfSpades }
                if (queenCount > 0) {
                    return HeartsDramaticCue(
                        id = "hearts_qs_${next.roundNumber}_${last.index}",
                        kind = HeartsDramaticCueKind.QUEEN_OF_SPADES,
                        actorSeat = last.winnerSeat,
                        detailValue = 13 * queenCount,
                    )
                }
                if (next.rules.jackOfDiamondsBonus && last.plays.any { it.card.isJackOfDiamonds }) {
                    val jackCount = last.plays.count { it.card.isJackOfDiamonds }
                    return HeartsDramaticCue(
                        id = "hearts_jd_${next.roundNumber}_${last.index}",
                        kind = HeartsDramaticCueKind.JACK_OF_DIAMONDS,
                        actorSeat = last.winnerSeat,
                        detailValue = HeartsMatchState.JACK_OF_DIAMONDS_BONUS * jackCount,
                    )
                }
            }
        }
        // 4. First time Hearts are broken this round!
        if (!previous.heartsBroken && next.heartsBroken) {
            val breaker = next.currentTrick?.plays?.lastOrNull()?.seat
                ?: next.lastTrick?.plays?.lastOrNull {
                    it.card.isHeart || (next.rules.queenBreaksHearts && it.card.isQueenOfSpades)
                }?.seat
            return HeartsDramaticCue(
                id = "hearts_broken_${next.roundNumber}",
                kind = HeartsDramaticCueKind.HEARTS_BROKEN,
                actorSeat = breaker,
            )
        }
        return null
    }

    // ------------------------------------------------------------------
    // Local Auto-Save Persistence
    // ------------------------------------------------------------------

    fun persistActiveMatchOnBackground() {
        val state = _uiState.value.matchState ?: return
        if (state.mode == HeartsPlayMode.PASS_AND_PLAY) syncLocalPersistence(state, immediate = true)
    }

    fun resumeSavedLocalMatch(): Boolean {
        val record = matchStore.loadLocalMatch(GameCatalog.HEARTS_ID) ?: return false
        val decoded = HeartsStateCodec.decodeState(record.stateJson) ?: run {
            matchStore.clearLocalMatch(GameCatalog.HEARTS_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        if (decoded.phase == HeartsPhase.MATCH_OVER || decoded.mode != HeartsPlayMode.PASS_AND_PLAY) {
            matchStore.clearLocalMatch(GameCatalog.HEARTS_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        val savedSeat = record.summary.viewingPlayerId?.let { savedId ->
            decoded.players.firstOrNull { it.id == savedId && !it.isBot }?.seat
        }
        val firstHuman = decoded.players.firstOrNull { !it.isBot }?.seat ?: 0
        val humanCount = decoded.players.count { !it.isBot }
        val activeHumanSeat = when (decoded.phase) {
            HeartsPhase.PASSING -> decoded.players.firstOrNull { !it.isBot && !it.hasSubmittedPass }?.seat
            else -> decoded.playerAt(decoded.currentSeat)?.takeIf { !it.isBot }?.seat
        }
        val showSeat = activeHumanSeat ?: savedSeat ?: firstHuman
        val curtain = if (humanCount > 1 && activeHumanSeat != null) activeHumanSeat else null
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
                passSwapAnimation = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                selectedPassCardIds = emptySet(),
                variant = decoded.rules.variant,
                playerCount = decoded.seatCount,
                rules = decoded.rules,
                targetScore = decoded.rules.targetScore,
                jackOfDiamondsBonus = decoded.rules.jackOfDiamondsBonus,
                queenBreaksHearts = decoded.rules.queenBreaksHearts,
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
        matchStore.clearLocalMatch(GameCatalog.HEARTS_ID)
        _uiState.update { it.copy(savedLocalMatch = null) }
    }

    private var localPersistJob: kotlinx.coroutines.Job? = null

    private fun syncLocalPersistence(state: HeartsMatchState, immediate: Boolean = false) {
        if (state.mode != HeartsPlayMode.PASS_AND_PLAY) return
        if (state.phase == HeartsPhase.MATCH_OVER) {
            localPersistJob?.cancel()
            localPersistJob = null
            matchStore.clearLocalMatch(GameCatalog.HEARTS_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return
        }
        val viewingPlayerId = state.playerAt(_uiState.value.viewingSeat)?.id
        fun buildHeartsSummary(): SavedLocalMatchSummary {
            val leader = state.standingsOrder().firstOrNull()
            return SavedLocalMatchSummary(
                gameId = GameCatalog.HEARTS_ID,
                sessionId = state.sessionId,
                playMode = state.mode.name,
                viewingPlayerId = viewingPlayerId,
                playerNames = state.players.map { it.name },
                playerCount = state.seatCount,
                progressEn = "Hand ${state.roundNumber} (${state.seatCount}P) · Lead: ${leader?.name ?: "-"} (${leader?.totalScore ?: 0}/${state.rules.targetScore})",
                progressFa = "دست ${state.roundNumber} (${state.seatCount} نفر) · پیشتاز: ${leader?.name ?: "-"} (${leader?.totalScore ?: 0}/${state.rules.targetScore})",
                savedAtEpochMs = System.currentTimeMillis(),
            )
        }
        if (immediate) {
            localPersistJob?.cancel()
            val summary = buildHeartsSummary()
            val record = SavedLocalMatchRecord(
                summary = summary,
                stateJson = HeartsStateCodec.encodeState(state),
            )
            runCatching { matchStore.saveLocalMatch(record) }
            _uiState.update { it.copy(savedLocalMatch = summary) }
            return
        }
        val needsInitialSummary = _uiState.value.savedLocalMatch?.sessionId != state.sessionId
        val initialSummary = if (needsInitialSummary) buildHeartsSummary() else null
        if (initialSummary != null) {
            _uiState.update { it.copy(savedLocalMatch = initialSummary) }
        }
        localPersistJob?.cancel()
        localPersistJob = viewModelScope.launch(Dispatchers.IO) {
            val summary = initialSummary ?: buildHeartsSummary()
            val record = SavedLocalMatchRecord(
                summary = summary,
                stateJson = HeartsStateCodec.encodeState(state),
            )
            runCatching { matchStore.saveLocalMatch(record) }
        }
    }

    // ------------------------------------------------------------------
    // Online Cloud Firestore Sync
    // ------------------------------------------------------------------

    fun syncOnlineRoom(room: OnlineRoomSummary?) {
        if (room == null || room.gameId != GameCatalog.HEARTS_ID) {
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
        val decoded = HeartsStateCodec.decodeBoardMap(room.rawBoardState) ?: return
        val current = _uiState.value.matchState
        if (current != null && current.sessionId == decoded.sessionId && decoded.revision <= current.revision) {
            ensureOnlineHostRuntime(room, uid)
            return
        }
        val viewingSeat = decoded.players.firstOrNull { it.id == uid || it.id == _uiState.value.localPlayerId }?.seat ?: 0
        val trickJustCompleted = isTrickCompletionTransition(current, decoded)
        val passJustCompleted = isPassCompletionTransition(current, decoded)
        val heartsJustBroke = current != null && current.roundNumber == decoded.roundNumber && !current.heartsBroken && decoded.heartsBroken
        val dramatic = if (current != null) deriveDramaticCue(current, decoded) else null

        _uiState.update {
            it.copy(
                matchState = decoded,
                viewingSeat = viewingSeat,
                privacyCurtainSeat = null,
                selectedPassCardIds = if (decoded.phase != HeartsPhase.PASSING) emptySet() else it.selectedPassCardIds,
                dramaticCue = dramatic ?: it.dramaticCue,
                heartsBrokenEffectToken = if (heartsJustBroke) it.heartsBrokenEffectToken + 1L else it.heartsBrokenEffectToken,
                botThinking = !trickJustCompleted && !passJustCompleted && actionableBotSeat(decoded) != null,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        ensureOnlineHostRuntime(room, uid)
        if (decoded.phase == HeartsPhase.MATCH_OVER) emitCompletion(decoded)
        when {
            trickJustCompleted -> startTrickHoldAndSweep(decoded)
            passJustCompleted && current != null -> startPassSwapAnimation(current.passDirection, current.seatCount, current.passCardCount)
            else -> scheduleBotsIfNeeded()
        }
    }

    fun startOnlineMatchAsHost(room: OnlineRoomSummary, overrideSeats: List<LobbySeat>? = null) {
        val uid = currentUid() ?: run {
            postError("Sign in to start an online Hearts table.", "برای شروع میز آنلاین هارتس وارد شوید.")
            return
        }
        if (room.hostUid != uid || room.gameId != GameCatalog.HEARTS_ID || room.status != "LOBBY") return
        if (!isStartingOnlineMatch.compareAndSet(false, true)) return

        val baseSeats = (overrideSeats ?: room.roster).ifEmpty { room.roster }
        val activeRules = _uiState.value.rules
        val onlineMaxPlayers = minOf(
            activeRules.maxPlayers(),
            GameCatalog.gameById(GameCatalog.HEARTS_ID)?.maxPlayers ?: 5,
        )
        val desiredCount = maxOf(
            baseSeats.size,
            _uiState.value.playerCount.coerceIn(activeRules.minPlayers(), onlineMaxPlayers),
        ).coerceIn(activeRules.minPlayers(), onlineMaxPlayers)
        val seats = padSeatsForCount(baseSeats, desiredCount, uid, _uiState.value.localDisplayName, _uiState.value.localAvatarId)
        val drafts = seats.map { seat ->
            HeartsSeatDraft(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                difficulty = HeartsDifficulty.entries.firstOrNull { it.name.equals(seat.botDifficulty, true) }
                    ?: _uiState.value.botDifficulty,
            )
        }
        val state = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(
                rules = _uiState.value.rules.copy(playerCount = drafts.size),
                seats = drafts,
                mode = HeartsPlayMode.ONLINE,
            ),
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
                selectedPassCardIds = emptySet(),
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
                    boardMap = HeartsStateCodec.encodeBoardMap(state),
                    updatedRoster = seats,
                    gameId = GameCatalog.HEARTS_ID,
                    privateSeatPayloads = HeartsStateCodec.encodePrivateSeatPayloads(state, memberUids, room.hostUid),
                ).onFailure { err ->
                    postError(err.message ?: "Could not publish online Hearts table.", "انتشار میز آنلاین هارتس ممکن نشد.")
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
                if (state != null && (state.mode != HeartsPlayMode.ONLINE || state.phase == HeartsPhase.MATCH_OVER)) break
                firestoreRepo.submitRawRoomAction(
                    room = activeRoom,
                    actionType = "HEARTS_HEARTBEAT",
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
                if (state.mode != HeartsPlayMode.ONLINE || state.phase == HeartsPhase.MATCH_OVER) break
                val now = System.currentTimeMillis()
                var records = onlineDisconnectRecords
                for (player in state.players) {
                    if (player.isBot || player.id == room.hostUid || player.disconnectedBotTakeover) continue
                    val lastSeen = onlineMemberLastSeenMs[player.id]
                    if (lastSeen != null && (now - lastSeen) >= 35_000L && player.id !in records) {
                        records = HeartsDisconnectSupport.markDisconnected(records, player.id, now)
                    }
                }
                val (updated, nextRecords) = HeartsDisconnectSupport.evaluateTimeouts(state, records, now)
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
                actionType = "HEARTS_RECLAIM_SEAT",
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
        if (activeMatch.mode != HeartsPlayMode.ONLINE || latestOnlineRoom?.roomCode != roomCode) return
        val pending = envelopes.filter { !it.processed && it.actionId !in processedOnlineActionIds }
        if (pending.isEmpty()) return

        var latest = activeMatch
        var changed = false
        val nowMs = System.currentTimeMillis()
        for (envelope in pending) {
            processedOnlineActionIds.add(envelope.actionId)
            when (envelope.action.actionType) {
                "HEARTS_HEARTBEAT", "HEARTS_RECLAIM_SEAT" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val (restored, cleaned) = HeartsDisconnectSupport.markReconnected(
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
                "HEARTS_DISCONNECT" -> {
                    onlineMemberLastSeenMs.remove(envelope.senderUid)
                    onlineDisconnectRecords = HeartsDisconnectSupport.markDisconnected(
                        records = onlineDisconnectRecords,
                        playerId = envelope.senderUid,
                        nowMs = nowMs,
                    )
                    firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
                    continue
                }
                "HEARTS_ACTION" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val (restored, cleaned) = HeartsDisconnectSupport.markReconnected(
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
            val rawAction = HeartsStateCodec.decodeActionPayload(payload)
            val senderSeat = latest.players.firstOrNull { it.id == envelope.senderUid }?.seat
            val boundAction = if (rawAction != null && senderSeat != null) bindSeat(rawAction, senderSeat) else null
            if (boundAction != null) {
                val res = HeartsEngine.reduce(latest, boundAction, random = Random(System.nanoTime()))
                if (res.accepted) {
                    latest = res.state
                    changed = true
                }
            }
            firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
        }
        if (!changed) return

        val trickJustCompleted = isTrickCompletionTransition(activeMatch, latest)
        val passJustCompleted = isPassCompletionTransition(activeMatch, latest)
        val heartsJustBroke = !activeMatch.heartsBroken && latest.heartsBroken
        val dramatic = deriveDramaticCue(activeMatch, latest)
        _uiState.update {
            it.copy(
                matchState = latest,
                dramaticCue = dramatic ?: it.dramaticCue,
                heartsBrokenEffectToken = if (heartsJustBroke) it.heartsBrokenEffectToken + 1L else it.heartsBrokenEffectToken,
                botThinking = !trickJustCompleted && !passJustCompleted && actionableBotSeat(latest) != null,
            )
        }
        publishOnlineState(latest, roomCode)
        if (latest.phase == HeartsPhase.MATCH_OVER) emitCompletion(latest)
        when {
            trickJustCompleted -> startTrickHoldAndSweep(latest)
            passJustCompleted -> startPassSwapAnimation(activeMatch.passDirection, activeMatch.seatCount, activeMatch.passCardCount)
            latest.phase != HeartsPhase.MATCH_OVER -> scheduleBotsIfNeeded()
        }
    }

    private fun publishOnlineState(state: HeartsMatchState, roomCode: String) {
        val room = latestOnlineRoom ?: return
        val finished = state.phase == HeartsPhase.MATCH_OVER
        val memberUids = room.memberUids.ifEmpty { state.players.filter { !it.isBot }.map { it.id } }
        val winnerUids = if (finished) {
            val winSeat = state.winnerSeat ?: state.standingsOrder().firstOrNull()?.seat
            val winner = winSeat?.let { state.playerAt(it) }
            if (winner != null && !winner.isBot && !winner.id.startsWith("hearts_bot_") && !winner.id.startsWith("bot_")) {
                listOf(winner.id)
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
                boardMap = HeartsStateCodec.encodeBoardMap(state),
                updatedRoster = activeOnlineRoster.ifEmpty { room.roster },
                gameId = GameCatalog.HEARTS_ID,
                privateSeatPayloads = HeartsStateCodec.encodePrivateSeatPayloads(state, memberUids, room.hostUid),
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
                postError(err.message ?: "Could not publish Hearts state.", "انتشار وضعیت هارتس ممکن نشد.")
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
            playerId = ui.localPlayerId.ifBlank { "hearts_host" },
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.HEARTS_ID,
            onlineUid = currentUid(),
        )
    }

    fun scanNearbyTables() {
        val ui = _uiState.value
        nearbyManager.startScanning(
            guestDisplayName = ui.localDisplayName,
            playerId = ui.localPlayerId.ifBlank { "hearts_guest" },
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.HEARTS_ID,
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

    private fun maxNearbySeats(rules: HeartsRules): Int = minOf(
        rules.maxPlayers(),
        GameCatalog.gameById(GameCatalog.HEARTS_ID)?.maxPlayers ?: 5,
        5,
    )

    fun startNearbyMatchAsHost() {
        val current = _uiState.value
        if (nearbyState.value.role != NearbyRole.HOST) return
        val hostId = current.localPlayerId.ifBlank { "hearts_host" }
        val maxSeats = maxNearbySeats(current.rules)
        val targetCount = maxOf(
            current.nearbyRoster.size + 1,
            current.playerCount.coerceIn(current.rules.minPlayers(), maxSeats),
        ).coerceIn(current.rules.minPlayers(), maxSeats)
        val roster = padSeatsForCount(
            seats = current.nearbyRoster,
            targetCount = targetCount,
            hostId = hostId,
            hostName = current.localDisplayName,
            hostAvatar = current.localAvatarId,
        )
        val drafts = roster.map { seat ->
            HeartsSeatDraft(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                difficulty = current.botDifficulty,
            )
        }
        val state = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(
                rules = current.rules.copy(playerCount = drafts.size),
                seats = drafts,
                mode = HeartsPlayMode.NEARBY,
            ),
            sessionId = "hearts_nearby_${UUID.randomUUID().toString().take(8)}",
            random = Random.Default,
        )
        detachOnlineRuntime()
        _uiState.update {
            it.copy(
                matchState = state,
                viewingSeat = state.players.firstOrNull { p -> p.id == hostId }?.seat ?: 0,
                privacyCurtainSeat = null,
                selectedPassCardIds = emptySet(),
                nearbyRoster = roster,
                botThinking = actionableBotSeat(state) != null,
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
        scheduleBotsIfNeeded()
    }

    private fun observeNearbyPackets() {
        viewModelScope.launch {
            nearbyManager.incomingPackets.collect { (endpointId, packet) ->
                if (packet.gameId != GameCatalog.HEARTS_ID) return@collect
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
                        val remote = HeartsStateCodec.decodeState(packet.stateJson) ?: return@collect
                        val previous = _uiState.value.matchState
                        if (previous != null && previous.sessionId == remote.sessionId && remote.revision <= previous.revision) {
                            return@collect
                        }
                        val localId = _uiState.value.localPlayerId
                        val view = remote.players.firstOrNull { it.id == localId }?.seat ?: 0
                        val trickJustCompleted = isTrickCompletionTransition(previous, remote)
                        val passJustCompleted = isPassCompletionTransition(previous, remote)
                        val heartsJustBroke = previous != null && previous.roundNumber == remote.roundNumber && !previous.heartsBroken && remote.heartsBroken
                        val dramatic = if (previous != null) deriveDramaticCue(previous, remote) else null
                        _uiState.update {
                            it.copy(
                                matchState = remote,
                                viewingSeat = view,
                                privacyCurtainSeat = null,
                                selectedPassCardIds = if (remote.phase != HeartsPhase.PASSING) emptySet() else it.selectedPassCardIds,
                                dramaticCue = dramatic ?: it.dramaticCue,
                                heartsBrokenEffectToken = if (heartsJustBroke) it.heartsBrokenEffectToken + 1L else it.heartsBrokenEffectToken,
                                botThinking = !trickJustCompleted && !passJustCompleted && actionableBotSeat(remote) != null,
                            )
                        }
                        if (remote.phase == HeartsPhase.MATCH_OVER) emitCompletion(remote)
                        when {
                            trickJustCompleted -> startTrickHoldAndSweep(remote)
                            passJustCompleted && previous != null -> startPassSwapAnimation(previous.passDirection, previous.seatCount, previous.passCardCount)
                        }
                    }
                    "PLAYER_ACTION" -> {
                        if (nearbyState.value.role != NearbyRole.HOST) return@collect
                        val decoded = HeartsStateCodec.decodeActionJson(packet.actionJson) ?: return@collect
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
                if (state.mode == HeartsPlayMode.NEARBY && nearbyState.value.role == NearbyRole.HOST) {
                    applyAuthoritativeAction(
                        HeartsAction.SetSeatDisconnected(playerId, true),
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
        if (active != null && active.phase != HeartsPhase.MATCH_OVER) {
            val existing = active.players.firstOrNull { it.id == playerId }
            if (existing != null) {
                if (existing.disconnectedBotTakeover) {
                    applyAuthoritativeAction(HeartsAction.ReclaimSeat(playerId), broadcastNearby = true)
                }
                val latest = _uiState.value.matchState ?: active
                nearbyManager.sendGameStateJsonToEndpoint(
                    endpointId = endpointId,
                    gameId = GameCatalog.HEARTS_ID,
                    stateJson = HeartsStateCodec.encodeRedactedState(latest, existing.seat),
                    voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
                )
            } else {
                nearbyManager.sendJoinRejected(
                    endpointId = endpointId,
                    gameId = GameCatalog.HEARTS_ID,
                    message = "This Hearts table is already full.",
                )
                nearbyManager.disconnectEndpoint(endpointId)
            }
            return
        }

        val existing = _uiState.value.nearbyRoster
        val maxGuests = (maxNearbySeats(_uiState.value.rules) - 1).coerceAtLeast(1)
        val withoutSender = existing.filterNot { it.id == playerId }
        if (withoutSender.size >= maxGuests) {
            nearbyManager.sendJoinRejected(
                endpointId = endpointId,
                gameId = GameCatalog.HEARTS_ID,
                message = "This Hearts table is already full.",
            )
            nearbyManager.disconnectEndpoint(endpointId)
            return
        }
        val candidate = LobbySeat(
            id = playerId,
            name = name,
            colorIndex = withoutSender.size % maxNearbySeats(_uiState.value.rules),
            ready = true,
            host = false,
            avatarId = avatar,
            isBot = false,
            onlineUid = null,
        )
        val roster = (withoutSender + candidate).take(maxGuests)
        _uiState.update { it.copy(nearbyRoster = roster) }
        nearbyManager.broadcastRoster(roster = roster, voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled)
        nearbyManager.sendSeatAssigned(endpointId, GameCatalog.HEARTS_ID, playerId)
    }

    private fun sendNearbyStateToAll(state: HeartsMatchState) {
        val voice = _uiState.value.nearbyVoiceChatEnabled
        nearbyState.value.connectedEndpoints.keys.forEach { endpointId ->
            val playerId = nearbyEndpointToPlayerId[endpointId]
            val seat = state.players.firstOrNull { it.id == playerId }?.seat
            nearbyManager.sendGameStateJsonToEndpoint(
                endpointId = endpointId,
                gameId = GameCatalog.HEARTS_ID,
                stateJson = HeartsStateCodec.encodeRedactedState(state, seat),
                voiceChatEnabled = voice,
            )
        }
    }

    private fun bindSeat(action: HeartsAction, seat: Int): HeartsAction? = when (action) {
        is HeartsAction.SubmitPass -> HeartsAction.SubmitPass(seat, action.cardIds)
        is HeartsAction.PlayCard -> HeartsAction.PlayCard(seat, action.cardId)
        is HeartsAction.ResolveMoon -> HeartsAction.ResolveMoon(seat, action.subtractFromSelf)
        else -> null
    }

    // ------------------------------------------------------------------
    // Match Completion & Audio Helpers
    // ------------------------------------------------------------------

    private fun emitCompletion(state: HeartsMatchState) {
        if (!completionEmittedSessions.add(state.sessionId)) return
        val winnerSeat = state.winnerSeat ?: state.standingsOrder().firstOrNull()?.seat ?: return
        val winner = state.playerAt(winnerSeat) ?: return
        val localPlayer = state.players.firstOrNull {
            it.id == _uiState.value.localPlayerId || it.id == currentUid()
        } ?: state.players.firstOrNull() ?: return

        val standings = state.standingsOrder()
        val localRank = (standings.indexOfFirst { it.seat == localPlayer.seat } + 1).coerceIn(1, state.seatCount)
        val won = localPlayer.seat == winnerSeat
        val localSeat = localPlayer.seat

        val shotTheMoon = state.roundHistory.any { it.moonShooterSeat == localSeat }
        val cleanZeroHand = state.roundHistory.any { summary ->
            val delta = summary.roundDeltas.getOrNull(localSeat) ?: 1
            delta <= 0
        }
        val dodgedQueenEntireMatch = state.roundHistory.isNotEmpty() &&
            state.roundHistory.none { summary ->
                if (summary.queenOfSpadesSeats.isNotEmpty()) localSeat in summary.queenOfSpadesSeats
                else summary.queenOfSpadesSeat == localSeat
            }
        val capturedJackOfDiamonds = state.rules.jackOfDiamondsBonus &&
            state.roundHistory.any { summary ->
                if (summary.jackOfDiamondsSeats.isNotEmpty()) localSeat in summary.jackOfDiamondsSeats
                else summary.jackOfDiamondsSeat == localSeat
            }

        _matchCompletions.tryEmit(
            HeartsMatchCompletion(
                sessionId = state.sessionId,
                mode = state.mode,
                localPlayerId = localPlayer.id,
                localPlayerName = localPlayer.name,
                winnerName = winner.name,
                localRank = localRank,
                wonMatch = won,
                localTotalScore = localPlayer.totalScore,
                shotTheMoon = shotTheMoon,
                cleanZeroHand = cleanZeroHand,
                dodgedQueenEntireMatch = dodgedQueenEntireMatch,
                capturedJackOfDiamonds = capturedJackOfDiamonds,
                onlineRoomCode = state.sessionId.takeIf { state.mode == HeartsPlayMode.ONLINE },
                playerCount = state.seatCount.coerceIn(2, 10),
            ),
        )
        _missionEvents.tryEmit(
            MissionEvent.MatchFinished(
                gameId = GameCatalog.HEARTS_ID,
                won = won,
                completedMonopolies = 0,
            ),
        )
        if (state.mode == HeartsPlayMode.PASS_AND_PLAY) {
            matchStore.clearLocalMatch(GameCatalog.HEARTS_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
        }
    }

    private fun playActionSfx(action: HeartsAction, next: HeartsMatchState, dramatic: HeartsDramaticCue?) {
        val sfx = when {
            dramatic?.kind == HeartsDramaticCueKind.SHOOT_THE_MOON -> BoardSfx.MILESTONE_FANFARE
            dramatic?.kind == HeartsDramaticCueKind.QUEEN_OF_SPADES -> BoardSfx.TRADE_REJECTED
            dramatic?.kind == HeartsDramaticCueKind.TRICK_CANCELLED -> BoardSfx.TRADE_REJECTED
            dramatic?.kind == HeartsDramaticCueKind.JACK_OF_DIAMONDS -> BoardSfx.TRADE_ACCEPTED
            dramatic?.kind == HeartsDramaticCueKind.HEARTS_BROKEN -> BoardSfx.TRADE_ACCEPTED
            next.phase == HeartsPhase.MATCH_OVER || next.phase == HeartsPhase.HAND_SUMMARY -> BoardSfx.MILESTONE_FANFARE
            action is HeartsAction.PlayCard -> BoardSfx.TILE_PLACE
            action is HeartsAction.SubmitPass -> BoardSfx.TRADE_ACCEPTED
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

    private fun defaultSeatsForCount(
        count: Int,
        localId: String,
        name: String,
        avatar: Int,
        difficulty: HeartsDifficulty,
    ): List<HeartsSeatDraft> {
        val safe = count.coerceIn(HeartsMatchState.MIN_PLAYERS, HeartsMatchState.MAX_PLAYERS)
        val botProfiles = listOf(
            Triple("hearts_bot_1", "Soraya", 6),
            Triple("hearts_bot_2", "Cyrus", 11),
            Triple("hearts_bot_3", "Leila", 17),
            Triple("hearts_bot_4", "Arman", 22),
            Triple("hearts_bot_5", "Tara", 3),
            Triple("hearts_bot_6", "Darius", 14),
            Triple("hearts_bot_7", "Nazanin", 25),
            Triple("hearts_bot_8", "Kaveh", 9),
            Triple("hearts_bot_9", "Shirin", 19),
        )
        return buildList {
            add(HeartsSeatDraft(id = localId, name = name, avatarId = avatar, isBot = false))
            for (i in 1 until safe) {
                val (botId, botName, botAvatar) = botProfiles.getOrElse(i - 1) {
                    Triple("hearts_bot_$i", "Bot $i", (i * 5) % 30)
                }
                add(HeartsSeatDraft(id = botId, name = botName, avatarId = botAvatar, isBot = true, difficulty = difficulty))
            }
        }
    }

    private fun padSeatsForCount(
        seats: List<LobbySeat>,
        targetCount: Int,
        hostId: String,
        hostName: String,
        hostAvatar: Int,
    ): List<LobbySeat> {
        val safeCount = targetCount.coerceIn(HeartsMatchState.MIN_PLAYERS, HeartsMatchState.MAX_PLAYERS)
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
        }.take(safeCount)
        if (base.size >= safeCount) return base
        val botNames = listOf("Soraya", "Cyrus", "Leila", "Arman", "Tara", "Darius", "Nazanin", "Kaveh", "Shirin")
        return buildList {
            addAll(base)
            while (size < safeCount) {
                val idx = size
                add(
                    LobbySeat(
                        id = "hearts_bot_${UUID.randomUUID().toString().take(6)}",
                        name = botNames.getOrElse(idx - 1) { "Bot $idx" },
                        colorIndex = idx,
                        ready = true,
                        isBot = true,
                        avatarId = (idx * 6 + 2) % 30,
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
        if (state != null && state.phase != HeartsPhase.MATCH_OVER) {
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
