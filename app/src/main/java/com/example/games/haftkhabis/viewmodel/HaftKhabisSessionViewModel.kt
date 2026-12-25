package com.example.games.haftkhabis.viewmodel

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
import com.example.games.haftkhabis.engine.HaftKhabisAction
import com.example.games.haftkhabis.engine.HaftKhabisBotEngine
import com.example.games.haftkhabis.engine.HaftKhabisDisconnectRecord
import com.example.games.haftkhabis.engine.HaftKhabisDisconnectSupport
import com.example.games.haftkhabis.engine.HaftKhabisEngine
import com.example.games.haftkhabis.engine.HaftKhabisMoveResult
import com.example.games.haftkhabis.engine.HaftKhabisStateCodec
import com.example.games.haftkhabis.model.HaftKhabisDifficulty
import com.example.games.haftkhabis.model.HaftKhabisEventKind
import com.example.games.haftkhabis.model.HaftKhabisLastEvent
import com.example.games.haftkhabis.model.HaftKhabisLobbyConfig
import com.example.games.haftkhabis.model.HaftKhabisMatchMode
import com.example.games.haftkhabis.model.HaftKhabisMatchState
import com.example.games.haftkhabis.model.HaftKhabisPhase
import com.example.games.haftkhabis.model.HaftKhabisPlayMode
import com.example.games.haftkhabis.model.HaftKhabisRules
import com.example.games.haftkhabis.model.HaftKhabisSeatDraft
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

data class HaftKhabisMatchCompletion(
    val sessionId: String,
    val mode: HaftKhabisPlayMode,
    val localPlayerId: String,
    val localPlayerName: String,
    val winnerName: String,
    val localRank: Int,
    val wonMatch: Boolean,
    val localTotalPoints: Int,
    val maxSevenStackPlayed: Boolean,
    val survivedBigSevenAndWon: Boolean,
    val catchesMade: Int,
    val wonWithJackOrTwo: Boolean,
    val onlineRoomCode: String? = null,
    val playerCount: Int = 4,
)

data class HaftKhabisDramaticCue(
    val id: String,
    val event: HaftKhabisLastEvent,
)

data class HaftKhabisUiState(
    val localPlayerId: String = "",
    val localDisplayName: String = "Guild Player",
    val localAvatarId: Int = 0,
    val playerCount: Int = HaftKhabisMatchState.DEFAULT_SEAT_COUNT,
    val matchMode: HaftKhabisMatchMode = HaftKhabisMatchMode.SINGLE_ROUND,
    val botDifficulty: HaftKhabisDifficulty = HaftKhabisDifficulty.MEDIUM,
    val deckSkin: ShelemDeckSkin = ShelemCosmetics.defaultDeckSkin,
    val rules: HaftKhabisRules = HaftKhabisRules.DEFAULT,
    val passAndPlaySeats: List<HaftKhabisSeatDraft> = emptyList(),
    val matchState: HaftKhabisMatchState? = null,
    val viewingSeat: Int? = null,
    val privacyCurtainSeat: Int? = null,
    val dramaticCue: HaftKhabisDramaticCue? = null,
    val nearbyRoster: List<LobbySeat> = emptyList(),
    val nearbyVoiceChatEnabled: Boolean = true,
    val activeOnlineRoomCode: String? = null,
    val activeOnlineHostUid: String? = null,
    val savedLocalMatch: SavedLocalMatchSummary? = null,
    val lastErrorEn: String? = null,
    val lastErrorFa: String? = null,
    val bannerEn: String? = null,
    val bannerFa: String? = null,
    val botThinking: Boolean = false,
) {
    val isOnline: Boolean get() = matchState?.mode == HaftKhabisPlayMode.ONLINE
    val isNearby: Boolean get() = matchState?.mode == HaftKhabisPlayMode.NEARBY
    val isPassAndPlay: Boolean get() = matchState?.mode == HaftKhabisPlayMode.PASS_AND_PLAY
}

class HaftKhabisSessionViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferencesStore(application)
    private val matchStore = ActiveMatchPersistenceStore(application)
    private val firestoreRepo by lazy { FirestoreOnlineRepository(application) }
    val nearbyManager = NearbyConnectionsManager(application)
    val nearbyState = nearbyManager.state

    private val cosmeticPrefs by lazy {
        application.getSharedPreferences("haft_khabis_cosmetics", Application.MODE_PRIVATE)
    }

    private val _uiState = MutableStateFlow(HaftKhabisUiState())
    val uiState: StateFlow<HaftKhabisUiState> = _uiState.asStateFlow()

    private val _missionEvents = MutableSharedFlow<MissionEvent>(extraBufferCapacity = 8)
    val missionEvents: SharedFlow<MissionEvent> = _missionEvents.asSharedFlow()

    private val _matchCompletions = MutableSharedFlow<HaftKhabisMatchCompletion>(extraBufferCapacity = 4)
    val matchCompletions: SharedFlow<HaftKhabisMatchCompletion> = _matchCompletions.asSharedFlow()

    private var soundManager: GuildSoundManager? = null
    private var botTurnJob: Job? = null
    private var onlineActionsJob: Job? = null
    private var onlineHeartbeatJob: Job? = null
    private var onlineWatchdogJob: Job? = null
    private var latestOnlineRoom: OnlineRoomSummary? = null
    private var activeOnlineRoster: List<LobbySeat> = emptyList()
    private val onlineMemberLastSeenMs = mutableMapOf<String, Long>()
    private var onlineDisconnectRecords: Map<String, HaftKhabisDisconnectRecord> = emptyMap()
    private val processedOnlineActionIds = mutableSetOf<String>()
    private val completedSessionIds = mutableSetOf<String>()
    private val nearbyEndpointToPlayerId = mutableMapOf<String, String>()
    private val isStartingOnlineMatch = AtomicBoolean(false)

    init {
        viewModelScope.launch {
            val localId = prefs.getOrCreateDevicePlayerId()
            val (saved, savedDeck) = withContext(Dispatchers.IO) {
                val match = matchStore.loadLocalMatchSummary(GameCatalog.HAFT_KHABIS_ID)
                val deck = ShelemCosmetics.deckSkin(cosmeticPrefs.getString(KEY_DECK, null))
                match to deck
            }
            _uiState.update { current ->
                current.copy(
                    localPlayerId = localId,
                    savedLocalMatch = saved,
                    deckSkin = savedDeck,
                    passAndPlaySeats = if (current.passAndPlaySeats.isEmpty()) {
                        defaultSeatsForCount(
                            count = current.playerCount,
                            localId = localId,
                            localName = current.localDisplayName,
                            localAvatar = current.localAvatarId,
                            difficulty = current.botDifficulty,
                        )
                    } else {
                        current.passAndPlaySeats.mapIndexed { idx, seat ->
                            if (idx == 0) seat.copy(playerId = localId) else seat
                        }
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
            val updatedSeats = if (current.passAndPlaySeats.isEmpty()) {
                defaultSeatsForCount(
                    count = current.playerCount,
                    localId = current.localPlayerId,
                    localName = clean,
                    localAvatar = avatarId,
                    difficulty = current.botDifficulty,
                )
            } else {
                current.passAndPlaySeats.mapIndexed { idx, seat ->
                    if (idx == 0) seat.copy(name = clean, avatarId = avatarId) else seat
                }
            }
            current.copy(
                localDisplayName = clean,
                localAvatarId = avatarId,
                passAndPlaySeats = updatedSeats,
            )
        }
    }

    // ------------------------------------------------------------------
    // Lobby Configuration & Cosmetics
    // ------------------------------------------------------------------

    fun setPlayerCount(count: Int) {
        val clamped = count.coerceIn(HaftKhabisMatchState.MIN_PLAYERS, HaftKhabisMatchState.MAX_PLAYERS)
        _uiState.update { current ->
            val existing = current.passAndPlaySeats
            val defaults = defaultSeatsForCount(
                count = clamped,
                localId = current.localPlayerId,
                localName = current.localDisplayName,
                localAvatar = current.localAvatarId,
                difficulty = current.botDifficulty,
            )
            val resized = List(clamped) { idx ->
                existing.getOrNull(idx)?.copy(seat = idx) ?: defaults[idx]
            }
            current.copy(
                playerCount = clamped,
                rules = current.rules.copy(playerCount = clamped),
                passAndPlaySeats = resized,
            )
        }
    }

    fun setMatchMode(mode: HaftKhabisMatchMode) {
        _uiState.update {
            it.copy(
                matchMode = mode,
                rules = it.rules.copy(matchMode = mode),
            )
        }
    }

    fun setBotDifficulty(difficulty: HaftKhabisDifficulty) {
        _uiState.update { current ->
            current.copy(
                botDifficulty = difficulty,
                rules = current.rules.copy(botDifficulty = difficulty),
                passAndPlaySeats = current.passAndPlaySeats.mapIndexed { idx, seat ->
                    if (idx > 0 && seat.isBot) seat.copy(difficulty = difficulty) else seat
                },
            )
        }
    }

    fun selectDeckSkin(skin: ShelemDeckSkin) {
        cosmeticPrefs.edit().putString(KEY_DECK, skin.storageKey).apply()
        _uiState.update { it.copy(deckSkin = skin) }
    }

    fun updateSeatName(index: Int, name: String) {
        _uiState.update { current ->
            if (index !in current.passAndPlaySeats.indices) return@update current
            val updated = current.passAndPlaySeats.toMutableList()
            updated[index] = updated[index].copy(name = name.take(18))
            current.copy(passAndPlaySeats = updated)
        }
    }

    fun toggleSeatBot(index: Int) {
        if (index == 0) return
        _uiState.update { current ->
            if (index !in current.passAndPlaySeats.indices) return@update current
            val updated = current.passAndPlaySeats.toMutableList()
            val prev = updated[index]
            val nowBot = !prev.isBot
            val botNames = listOf("Kourosh Bot", "Shirin Bot", "Darius Bot", "Parisa Bot")
            val humanNames = listOf("Player 2", "Player 3", "Player 4", "Player 5")
            updated[index] = prev.copy(
                isBot = nowBot,
                name = if (nowBot) botNames[(index - 1).coerceIn(0, botNames.lastIndex)]
                else humanNames[(index - 1).coerceIn(0, humanNames.lastIndex)],
            )
            current.copy(passAndPlaySeats = updated)
        }
    }

    fun setSeatDifficulty(index: Int, difficulty: HaftKhabisDifficulty) {
        _uiState.update { current ->
            if (index !in current.passAndPlaySeats.indices) return@update current
            val updated = current.passAndPlaySeats.toMutableList()
            updated[index] = updated[index].copy(difficulty = difficulty)
            current.copy(passAndPlaySeats = updated)
        }
    }

    fun setNearbyVoiceChatEnabled(enabled: Boolean) {
        _uiState.update { it.copy(nearbyVoiceChatEnabled = enabled) }
    }

    // ------------------------------------------------------------------
    // Pass-and-Play Lifecycle
    // ------------------------------------------------------------------

    fun startPassAndPlayMatch() {
        val current = _uiState.value
        val seats = current.passAndPlaySeats.ifEmpty {
            defaultSeatsForCount(
                count = current.playerCount,
                localId = current.localPlayerId,
                localName = current.localDisplayName,
                localAvatar = current.localAvatarId,
                difficulty = current.botDifficulty,
            )
        }
        val state = HaftKhabisEngine.createMatch(
            config = HaftKhabisLobbyConfig(
                mode = HaftKhabisPlayMode.PASS_AND_PLAY,
                rules = current.rules.copy(playerCount = seats.size),
                seats = seats,
            ),
        )
        detachOnlineRuntime()
        val firstHuman = state.players.firstOrNull { !it.isBot }?.seat ?: 0
        val humanCount = state.players.count { !it.isBot }
        val activeHuman = state.playerAt(state.currentSeat)?.takeIf { !it.isBot }?.seat ?: firstHuman
        val showCurtain = humanCount > 1 && state.playerAt(state.currentSeat)?.isBot == false
        _uiState.update {
            it.copy(
                matchState = state,
                viewingSeat = activeHuman,
                privacyCurtainSeat = if (showCurtain) activeHuman else null,
                dramaticCue = null,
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
        startPassAndPlayMatch()
    }

    fun dismissPrivacyCurtain() {
        _uiState.update { it.copy(privacyCurtainSeat = null) }
        scheduleBotsIfNeeded()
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

    fun leaveActiveMatch() {
        botTurnJob?.cancel()
        botTurnJob = null
        val active = _uiState.value.matchState
        if (active != null && active.mode == HaftKhabisPlayMode.PASS_AND_PLAY) {
            syncLocalPersistence(active)
        }
        if (active?.mode == HaftKhabisPlayMode.NEARBY) {
            stopNearbySession()
        }
        detachOnlineRuntime()
        _uiState.update {
            it.copy(
                matchState = null,
                viewingSeat = null,
                privacyCurtainSeat = null,
                dramaticCue = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                botThinking = false,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
    }

    // ------------------------------------------------------------------
    // Unified Action Dispatch
    // ------------------------------------------------------------------

    fun dispatchAction(action: HaftKhabisAction) {
        val current = _uiState.value
        val state = current.matchState ?: return
        if (state.phase == HaftKhabisPhase.MATCH_OVER) return

        if (action is HaftKhabisAction.NextRound) {
            if (!isAuthoritative(state)) return
            applyAuthoritativeAction(
                action = action,
                broadcastNearby = state.mode == HaftKhabisPlayMode.NEARBY && nearbyState.value.role == NearbyRole.HOST,
                onlineRoomCode = if (state.mode == HaftKhabisPlayMode.ONLINE) latestOnlineRoom?.roomCode else null,
            )
            return
        }

        // Tak-Kart declaration (when vulnerable at 1 card) and Catching an opponent can happen off-turn!
        val isOffTurnAllowed = action is HaftKhabisAction.DeclareTakKart || action is HaftKhabisAction.CatchTakKart
        if (!isOffTurnAllowed && !canLocalUserAct(current, state)) {
            postError("It is not your turn.", "نوبت شما نیست.")
            return
        }

        when (state.mode) {
            HaftKhabisPlayMode.PASS_AND_PLAY -> applyAuthoritativeAction(action)
            HaftKhabisPlayMode.NEARBY -> {
                if (nearbyState.value.role == NearbyRole.HOST) {
                    applyAuthoritativeAction(action, broadcastNearby = true)
                } else {
                    nearbyManager.sendGameActionJsonToHost(
                        GameCatalog.HAFT_KHABIS_ID,
                        HaftKhabisStateCodec.encodeAction(action),
                    )
                }
            }
            HaftKhabisPlayMode.ONLINE -> {
                val uid = currentUid()
                if (uid != null && latestOnlineRoom?.hostUid == uid) {
                    applyAuthoritativeAction(action, onlineRoomCode = latestOnlineRoom?.roomCode)
                } else {
                    val room = latestOnlineRoom ?: return
                    viewModelScope.launch {
                        firestoreRepo.submitRawRoomAction(
                            room = room,
                            actionType = "HAFT_KHABIS_ACTION",
                            payloadMap = mapOf("action" to HaftKhabisStateCodec.encodeActionPayloadMap(action)),
                        ).onFailure { err ->
                            postError(err.message ?: "Could not send move.", "ارسال حرکت ممکن نشد.")
                        }
                    }
                }
            }
        }
    }

    private fun applyAuthoritativeAction(
        action: HaftKhabisAction,
        broadcastNearby: Boolean = false,
        onlineRoomCode: String? = null,
    ) {
        val current = _uiState.value
        val state = current.matchState ?: return
        val result = HaftKhabisEngine.applyAction(state, action, rng = Random(System.nanoTime()))
        if (result is HaftKhabisMoveResult.Rejected) {
            postError(result.reasonEn, result.reasonFa)
            return
        }
        val next = (result as HaftKhabisMoveResult.Accepted).state
        val dramatic = deriveDramaticCue(next)
        val (view, curtain) = resolveViewAfterAction(current, next)

        _uiState.update {
            it.copy(
                matchState = next,
                viewingSeat = view,
                privacyCurtainSeat = curtain,
                dramaticCue = dramatic ?: if (action is HaftKhabisAction.NextRound) null else it.dramaticCue,
                botThinking = actionableBotSeat(next) != null,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }

        playActionSfx(next.lastEvent)
        syncLocalPersistence(next)
        if (broadcastNearby) sendNearbyStateToAll(next)
        if (onlineRoomCode != null) publishOnlineState(next, onlineRoomCode)

        if (next.phase == HaftKhabisPhase.MATCH_OVER) {
            if (next.mode == HaftKhabisPlayMode.NEARBY && nearbyState.value.role == NearbyRole.HOST) {
                nearbyManager.updateHostMatchStatus(false)
            }
            emitCompletion(next)
        } else {
            scheduleBotsIfNeeded()
        }
    }

    private fun isAuthoritative(state: HaftKhabisMatchState): Boolean = when (state.mode) {
        HaftKhabisPlayMode.PASS_AND_PLAY -> true
        HaftKhabisPlayMode.NEARBY -> nearbyState.value.role == NearbyRole.HOST
        HaftKhabisPlayMode.ONLINE -> currentUid() != null && latestOnlineRoom?.hostUid == currentUid()
    }

    private fun localActingSeat(ui: HaftKhabisUiState, state: HaftKhabisMatchState): Int? = when (state.mode) {
        HaftKhabisPlayMode.PASS_AND_PLAY -> ui.viewingSeat
        else -> {
            val uid = currentUid()
            state.players.firstOrNull { it.playerId == uid || it.playerId == ui.localPlayerId }?.seat
        }
    }

    private fun canLocalUserAct(ui: HaftKhabisUiState, state: HaftKhabisMatchState): Boolean {
        if (ui.privacyCurtainSeat != null && state.mode == HaftKhabisPlayMode.PASS_AND_PLAY) return false
        val seat = localActingSeat(ui, state) ?: return false
        val player = state.playerAt(seat) ?: return false
        if (player.effectiveIsBot) return false
        return when (state.phase) {
            HaftKhabisPhase.PLAYING -> state.currentSeat == seat
            HaftKhabisPhase.CHOOSE_SUIT, HaftKhabisPhase.CHOOSE_TARGET -> state.pendingActorSeat == seat
            else -> false
        }
    }

    private fun resolveViewAfterAction(previous: HaftKhabisUiState, next: HaftKhabisMatchState): Pair<Int?, Int?> {
        if (next.mode != HaftKhabisPlayMode.PASS_AND_PLAY) {
            val uid = currentUid()
            val seat = next.players.firstOrNull { it.playerId == uid || it.playerId == previous.localPlayerId }?.seat
                ?: previous.viewingSeat
                ?: 0
            return seat to null
        }
        val humans = next.players.filter { !it.isBot }
        if (humans.size <= 1) {
            return (humans.firstOrNull()?.seat ?: 0) to null
        }
        if (next.phase == HaftKhabisPhase.ROUND_SUMMARY || next.phase == HaftKhabisPhase.MATCH_OVER) {
            return (previous.viewingSeat ?: humans.first().seat) to null
        }
        val activeSeat = when (next.phase) {
            HaftKhabisPhase.CHOOSE_SUIT, HaftKhabisPhase.CHOOSE_TARGET -> next.pendingActorSeat ?: next.currentSeat
            else -> next.currentSeat
        }
        val activePlayer = next.playerAt(activeSeat)
        if (activePlayer == null || activePlayer.effectiveIsBot) {
            return previous.viewingSeat to null
        }
        val showCurtain = previous.viewingSeat != activeSeat && previous.privacyCurtainSeat == null
        return activeSeat to if (showCurtain) activeSeat else null
    }

    private fun actionableBotSeat(state: HaftKhabisMatchState): Int? = when (state.phase) {
        HaftKhabisPhase.CHOOSE_SUIT, HaftKhabisPhase.CHOOSE_TARGET ->
            state.playerAt(state.pendingActorSeat)?.takeIf { it.effectiveIsBot }?.seat
        HaftKhabisPhase.PLAYING ->
            state.playerAt(state.currentSeat)?.takeIf { it.effectiveIsBot }?.seat
        else -> null
    }

    private fun scheduleBotsIfNeeded() {
        val current = _uiState.value
        val state = current.matchState ?: return
        if (state.phase == HaftKhabisPhase.MATCH_OVER || state.phase == HaftKhabisPhase.ROUND_SUMMARY) return
        if (!isAuthoritative(state)) return
        if (current.privacyCurtainSeat != null) return
        val seat = actionableBotSeat(state) ?: return

        botTurnJob?.cancel()
        botTurnJob = viewModelScope.launch {
            val delayMs = computeHumanBotDelayMs(state, seat)
            delay(delayMs)
            val latest = _uiState.value.matchState ?: return@launch
            if (actionableBotSeat(latest) != seat) return@launch
            val action = withContext(Dispatchers.Default) {
                HaftKhabisBotEngine.chooseAction(latest, seat, rng = Random(System.nanoTime()))
            } ?: return@launch
            applyAuthoritativeAction(
                action = action,
                broadcastNearby = latest.mode == HaftKhabisPlayMode.NEARBY && nearbyState.value.role == NearbyRole.HOST,
                onlineRoomCode = if (latest.mode == HaftKhabisPlayMode.ONLINE) latestOnlineRoom?.roomCode else null,
            )
        }
    }

    private fun deriveDramaticCue(next: HaftKhabisMatchState): HaftKhabisDramaticCue? {
        val ev = next.lastEvent
        if (ev.kind == HaftKhabisEventKind.NONE) return null
        return HaftKhabisDramaticCue(
            id = "hk_${next.stateVersion}_${ev.kind.name}",
            event = ev,
        )
    }

    // ------------------------------------------------------------------
    // Local Auto-Save Persistence
    // ------------------------------------------------------------------

    fun persistActiveMatchOnBackground() {
        val state = _uiState.value.matchState ?: return
        if (state.mode == HaftKhabisPlayMode.PASS_AND_PLAY) syncLocalPersistence(state, immediate = true)
    }

    fun refreshSavedLocalMatch() {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                matchStore.loadLocalMatchSummary(GameCatalog.HAFT_KHABIS_ID)
            }
            _uiState.update { it.copy(savedLocalMatch = saved) }
        }
    }

    fun resumeSavedLocalMatch(): Boolean {
        val record = matchStore.loadLocalMatch(GameCatalog.HAFT_KHABIS_ID) ?: return false
        val decoded = HaftKhabisStateCodec.decodeState(record.stateJson) ?: run {
            matchStore.clearLocalMatch(GameCatalog.HAFT_KHABIS_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        if (decoded.phase == HaftKhabisPhase.MATCH_OVER || decoded.mode != HaftKhabisPlayMode.PASS_AND_PLAY) {
            matchStore.clearLocalMatch(GameCatalog.HAFT_KHABIS_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        val savedSeat = record.summary.viewingPlayerId?.let { savedId ->
            decoded.players.firstOrNull { it.playerId == savedId && !it.isBot }?.seat
        }
        val firstHuman = decoded.players.firstOrNull { !it.isBot }?.seat ?: 0
        val humanCount = decoded.players.count { !it.isBot }
        val currentHumanSeat = decoded.playerAt(decoded.currentSeat)?.takeIf { !it.isBot }?.seat
        val showSeat = currentHumanSeat ?: savedSeat ?: firstHuman
        val curtain = if (humanCount > 1 && currentHumanSeat != null) currentHumanSeat else null
        botTurnJob?.cancel()
        botTurnJob = null
        detachOnlineRuntime()
        _uiState.update {
            it.copy(
                matchState = decoded,
                viewingSeat = showSeat,
                privacyCurtainSeat = curtain,
                dramaticCue = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                playerCount = decoded.seatCount,
                rules = decoded.rules,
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
        viewModelScope.launch(Dispatchers.IO) {
            matchStore.clearLocalMatch(GameCatalog.HAFT_KHABIS_ID)
        }
        _uiState.update { it.copy(savedLocalMatch = null) }
    }

    private var localPersistJob: kotlinx.coroutines.Job? = null

    private fun syncLocalPersistence(state: HaftKhabisMatchState, immediate: Boolean = false) {
        if (state.mode != HaftKhabisPlayMode.PASS_AND_PLAY) return
        if (state.phase == HaftKhabisPhase.MATCH_OVER) {
            localPersistJob?.cancel()
            localPersistJob = null
            matchStore.clearLocalMatch(GameCatalog.HAFT_KHABIS_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return
        }
        val viewingPlayerId = state.playerAt(_uiState.value.viewingSeat)?.playerId
        fun buildHaftKhabisSummary(): SavedLocalMatchSummary = SavedLocalMatchSummary(
            gameId = GameCatalog.HAFT_KHABIS_ID,
            sessionId = state.sessionId,
            playMode = state.mode.name,
            viewingPlayerId = viewingPlayerId,
            playerNames = state.players.map { it.name },
            playerCount = state.seatCount,
            progressEn = "Round ${state.roundNumber} · ${state.seatCount}P · Stock ${state.drawStock.size}",
            progressFa = "دور ${state.roundNumber} · ${state.seatCount} نفره · دسته ${state.drawStock.size}",
            savedAtEpochMs = System.currentTimeMillis(),
        )
        if (immediate) {
            localPersistJob?.cancel()
            val summary = buildHaftKhabisSummary()
            val record = SavedLocalMatchRecord(
                summary = summary,
                stateJson = HaftKhabisStateCodec.encodeFullState(state),
            )
            runCatching { matchStore.saveLocalMatch(record) }
            _uiState.update { it.copy(savedLocalMatch = summary) }
            return
        }
        val needsInitialSummary = _uiState.value.savedLocalMatch?.sessionId != state.sessionId
        val initialSummary = if (needsInitialSummary) buildHaftKhabisSummary() else null
        if (initialSummary != null) {
            _uiState.update { it.copy(savedLocalMatch = initialSummary) }
        }
        localPersistJob?.cancel()
        localPersistJob = viewModelScope.launch(Dispatchers.IO) {
            val summary = initialSummary ?: buildHaftKhabisSummary()
            val record = SavedLocalMatchRecord(
                summary = summary,
                stateJson = HaftKhabisStateCodec.encodeFullState(state),
            )
            runCatching { matchStore.saveLocalMatch(record) }
        }
    }

    // ------------------------------------------------------------------
    // Online Cloud Firestore Sync
    // ------------------------------------------------------------------

    fun syncOnlineRoom(room: OnlineRoomSummary?) {
        if (room == null || room.gameId != GameCatalog.HAFT_KHABIS_ID) {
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
        val decoded = HaftKhabisStateCodec.decodeBoardMap(room.rawBoardState) ?: return
        val current = _uiState.value.matchState
        if (current != null && current.sessionId == decoded.sessionId && decoded.stateVersion <= current.stateVersion) {
            ensureOnlineHostRuntime(room, uid)
            return
        }
        val viewingSeat = decoded.players.firstOrNull { it.playerId == uid || it.playerId == _uiState.value.localPlayerId }?.seat ?: 0
        val dramatic = deriveDramaticCue(decoded)
        _uiState.update {
            it.copy(
                matchState = decoded,
                viewingSeat = viewingSeat,
                privacyCurtainSeat = null,
                dramaticCue = dramatic ?: it.dramaticCue,
                botThinking = actionableBotSeat(decoded) != null,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        ensureOnlineHostRuntime(room, uid)
        if (decoded.phase == HaftKhabisPhase.MATCH_OVER) emitCompletion(decoded) else scheduleBotsIfNeeded()
    }

    fun startOnlineMatchAsHost(room: OnlineRoomSummary, overrideSeats: List<LobbySeat>? = null) {
        val uid = currentUid() ?: run {
            postError("Sign in to start an online Haft Khabis table.", "برای شروع میز آنلاین هفت خبیث وارد شوید.")
            return
        }
        if (room.hostUid != uid || room.gameId != GameCatalog.HAFT_KHABIS_ID || room.status != "LOBBY") return
        if (!isStartingOnlineMatch.compareAndSet(false, true)) return

        val baseSeats = (overrideSeats ?: room.roster).ifEmpty { room.roster }
        val desiredCount = maxOf(
            baseSeats.size,
            _uiState.value.playerCount.coerceIn(HaftKhabisMatchState.MIN_PLAYERS, HaftKhabisMatchState.MAX_PLAYERS),
        ).coerceIn(HaftKhabisMatchState.MIN_PLAYERS, HaftKhabisMatchState.MAX_PLAYERS)
        val seats = padSeatsForCount(baseSeats, desiredCount, uid, _uiState.value.localDisplayName, _uiState.value.localAvatarId)
        val drafts = seats.mapIndexed { idx, seat ->
            HaftKhabisSeatDraft(
                seat = idx,
                playerId = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                difficulty = HaftKhabisDifficulty.entries.firstOrNull { it.name.equals(seat.botDifficulty, true) }
                    ?: _uiState.value.botDifficulty,
            )
        }
        val state = HaftKhabisEngine.createMatch(
            config = HaftKhabisLobbyConfig(
                mode = HaftKhabisPlayMode.ONLINE,
                rules = _uiState.value.rules.copy(playerCount = drafts.size),
                seats = drafts,
            ),
            sessionId = room.roomCode,
        )
        latestOnlineRoom = room
        activeOnlineRoster = seats
        onlineMemberLastSeenMs.clear()
        onlineDisconnectRecords = emptyMap()
        val nowMs = System.currentTimeMillis()
        state.players.filter { !it.isBot && it.playerId != uid }.forEach { onlineMemberLastSeenMs[it.playerId] = nowMs }
        _uiState.update {
            it.copy(
                matchState = state,
                viewingSeat = state.players.firstOrNull { p -> p.playerId == uid }?.seat ?: 0,
                privacyCurtainSeat = null,
                dramaticCue = null,
                activeOnlineRoomCode = room.roomCode,
                activeOnlineHostUid = room.hostUid,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        viewModelScope.launch {
            try {
                val memberUids = room.memberUids.ifEmpty { state.players.filter { !it.isBot }.map { it.playerId } }
                firestoreRepo.publishHostRawBoardState(
                    roomCode = room.roomCode,
                    status = "IN_PROGRESS",
                    turnNumber = state.roundNumber,
                    phase = state.phase.name,
                    revision = state.stateVersion.toInt(),
                    boardMap = HaftKhabisStateCodec.encodeBoardMap(state),
                    updatedRoster = seats,
                    gameId = GameCatalog.HAFT_KHABIS_ID,
                    privateSeatPayloads = HaftKhabisStateCodec.encodePrivateSeatPayloads(state, memberUids, room.hostUid),
                ).onFailure { err ->
                    postError(err.message ?: "Could not publish online Haft Khabis table.", "انتشار میز آنلاین هفت خبیث ممکن نشد.")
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
                if (state != null && (state.mode != HaftKhabisPlayMode.ONLINE || state.phase == HaftKhabisPhase.MATCH_OVER)) break
                firestoreRepo.submitRawRoomAction(
                    room = activeRoom,
                    actionType = "HAFT_KHABIS_HEARTBEAT",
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
                if (state.mode != HaftKhabisPlayMode.ONLINE || state.phase == HaftKhabisPhase.MATCH_OVER) break
                val now = System.currentTimeMillis()
                var records = onlineDisconnectRecords
                for (player in state.players) {
                    if (player.isBot || player.playerId == room.hostUid || player.botTakeoverActive) continue
                    val lastSeen = onlineMemberLastSeenMs[player.playerId]
                    if (lastSeen != null && (now - lastSeen) >= 35_000L && player.playerId !in records) {
                        records = HaftKhabisDisconnectSupport.markDisconnected(records, player.playerId, now)
                    }
                }
                val (updated, nextRecords) = HaftKhabisDisconnectSupport.evaluateTimeouts(state, records, now)
                onlineDisconnectRecords = nextRecords
                if (updated.stateVersion != state.stateVersion) {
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
                actionType = "HAFT_KHABIS_RECLAIM_SEAT",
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
        if (activeMatch.mode != HaftKhabisPlayMode.ONLINE || latestOnlineRoom?.roomCode != roomCode) return
        val pending = envelopes.filter { !it.processed && it.actionId !in processedOnlineActionIds }
        if (pending.isEmpty()) return

        var latest = activeMatch
        var changed = false
        val nowMs = System.currentTimeMillis()
        for (envelope in pending) {
            processedOnlineActionIds.add(envelope.actionId)
            when (envelope.action.actionType) {
                "HAFT_KHABIS_HEARTBEAT", "HAFT_KHABIS_RECLAIM_SEAT" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val (restored, cleaned) = HaftKhabisDisconnectSupport.markReconnected(
                        state = latest,
                        records = onlineDisconnectRecords,
                        playerId = envelope.senderUid,
                    )
                    onlineDisconnectRecords = cleaned
                    if (restored.stateVersion != latest.stateVersion) {
                        latest = restored
                        changed = true
                    }
                    firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
                    continue
                }
                "HAFT_KHABIS_DISCONNECT" -> {
                    onlineMemberLastSeenMs.remove(envelope.senderUid)
                    onlineDisconnectRecords = HaftKhabisDisconnectSupport.markDisconnected(
                        records = onlineDisconnectRecords,
                        playerId = envelope.senderUid,
                        nowMs = nowMs,
                    )
                    firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
                    continue
                }
                "HAFT_KHABIS_ACTION" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val (restored, cleaned) = HaftKhabisDisconnectSupport.markReconnected(
                        state = latest,
                        records = onlineDisconnectRecords,
                        playerId = envelope.senderUid,
                    )
                    onlineDisconnectRecords = cleaned
                    if (restored.stateVersion != latest.stateVersion) {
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
            val rawAction = HaftKhabisStateCodec.decodeActionPayloadMap(payload)
            val senderSeat = latest.players.firstOrNull { it.playerId == envelope.senderUid }?.seat
            val boundAction = if (rawAction != null && senderSeat != null) bindSeat(rawAction, senderSeat) else null
            if (boundAction != null) {
                val res = HaftKhabisEngine.applyAction(latest, boundAction, rng = Random(System.nanoTime()))
                if (res is HaftKhabisMoveResult.Accepted) {
                    latest = res.state
                    changed = true
                }
            }
            firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
        }
        if (!changed) return

        val dramatic = deriveDramaticCue(latest)
        _uiState.update {
            it.copy(
                matchState = latest,
                dramaticCue = dramatic ?: it.dramaticCue,
                botThinking = actionableBotSeat(latest) != null,
            )
        }
        publishOnlineState(latest, roomCode)
        if (latest.phase == HaftKhabisPhase.MATCH_OVER) emitCompletion(latest) else scheduleBotsIfNeeded()
    }

    private fun publishOnlineState(state: HaftKhabisMatchState, roomCode: String) {
        val room = latestOnlineRoom ?: return
        val finished = state.phase == HaftKhabisPhase.MATCH_OVER
        val memberUids = room.memberUids.ifEmpty { state.players.filter { !it.isBot }.map { it.playerId } }
        val winnerUids = if (finished) {
            val winner = state.playerAt(state.winnerSeat) ?: state.standingsOrder().firstOrNull()
            if (winner != null && !winner.isBot && !winner.playerId.startsWith("hk_bot_") && !winner.playerId.startsWith("bot_")) {
                listOf(winner.playerId)
            } else emptyList()
        } else null
        val finishedCount = if (finished) state.players.size else null
        viewModelScope.launch {
            firestoreRepo.publishHostRawBoardState(
                roomCode = roomCode,
                status = if (finished) "FINISHED" else "IN_PROGRESS",
                turnNumber = state.roundNumber,
                phase = state.phase.name,
                revision = state.stateVersion.toInt(),
                boardMap = HaftKhabisStateCodec.encodeBoardMap(state),
                updatedRoster = activeOnlineRoster.ifEmpty { room.roster },
                gameId = GameCatalog.HAFT_KHABIS_ID,
                privateSeatPayloads = HaftKhabisStateCodec.encodePrivateSeatPayloads(state, memberUids, room.hostUid),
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
                postError(err.message ?: "Could not publish Haft Khabis state.", "انتشار وضعیت هفت خبیث ممکن نشد.")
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
            playerId = ui.localPlayerId.ifBlank { "haft_khabis_host" },
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.HAFT_KHABIS_ID,
            onlineUid = currentUid(),
        )
    }

    fun scanNearbyTables() {
        val ui = _uiState.value
        nearbyManager.startScanning(
            guestDisplayName = ui.localDisplayName,
            playerId = ui.localPlayerId.ifBlank { "haft_khabis_guest" },
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.HAFT_KHABIS_ID,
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
        val hostId = current.localPlayerId.ifBlank { "haft_khabis_host" }
        val targetCount = maxOf(
            current.nearbyRoster.size + 1,
            current.playerCount.coerceIn(HaftKhabisMatchState.MIN_PLAYERS, HaftKhabisMatchState.MAX_PLAYERS),
        ).coerceIn(HaftKhabisMatchState.MIN_PLAYERS, HaftKhabisMatchState.MAX_PLAYERS)
        val roster = padSeatsForCount(
            seats = current.nearbyRoster,
            targetCount = targetCount,
            hostId = hostId,
            hostName = current.localDisplayName,
            hostAvatar = current.localAvatarId,
        )
        val drafts = roster.mapIndexed { idx, seat ->
            HaftKhabisSeatDraft(
                seat = idx,
                playerId = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                difficulty = current.botDifficulty,
            )
        }
        val state = HaftKhabisEngine.createMatch(
            config = HaftKhabisLobbyConfig(
                mode = HaftKhabisPlayMode.NEARBY,
                rules = current.rules.copy(playerCount = drafts.size),
                seats = drafts,
            ),
            sessionId = "hk_nearby_${UUID.randomUUID().toString().take(8)}",
        )
        detachOnlineRuntime()
        _uiState.update {
            it.copy(
                matchState = state,
                viewingSeat = state.players.firstOrNull { p -> p.playerId == hostId }?.seat ?: 0,
                privacyCurtainSeat = null,
                dramaticCue = null,
                nearbyRoster = roster,
                botThinking = actionableBotSeat(state) != null,
            )
        }
        nearbyManager.lockMatchSeats(
            allowedHumanPlayerIds = state.players.filterNot { it.isBot }.map { it.playerId }.toSet(),
            botPlayerIds = state.players.filter { it.isBot }.map { it.playerId }.toSet(),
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
                if (packet.gameId != GameCatalog.HAFT_KHABIS_ID) return@collect
                when (packet.type) {
                    "HELLO" -> handleNearbyHello(endpointId, packet)
                    "SEAT_ASSIGNED" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        val assigned = packet.assignedPlayerId?.takeIf { it.isNotBlank() } ?: return@collect
                        nearbyEndpointToPlayerId[endpointId] = assigned
                        _uiState.update { current ->
                            val view = current.matchState?.players?.firstOrNull { it.playerId == assigned }?.seat ?: current.viewingSeat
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
                        val raw = packet.stateJson ?: return@collect
                        val remote = HaftKhabisStateCodec.decodeState(raw) ?: return@collect
                        val previous = _uiState.value.matchState
                        if (previous != null && previous.sessionId == remote.sessionId && remote.stateVersion <= previous.stateVersion) {
                            return@collect
                        }
                        val localId = _uiState.value.localPlayerId
                        val view = remote.players.firstOrNull { it.playerId == localId }?.seat ?: 0
                        val dramatic = deriveDramaticCue(remote)
                        _uiState.update {
                            it.copy(
                                matchState = remote,
                                viewingSeat = view,
                                privacyCurtainSeat = null,
                                dramaticCue = dramatic ?: it.dramaticCue,
                                botThinking = actionableBotSeat(remote) != null,
                                lastErrorEn = null,
                                lastErrorFa = null,
                            )
                        }
                        if (remote.phase == HaftKhabisPhase.MATCH_OVER) emitCompletion(remote)
                    }
                    "PLAYER_ACTION" -> {
                        if (nearbyState.value.role != NearbyRole.HOST) return@collect
                        val rawActionJson = packet.actionJson ?: return@collect
                        val rawAction = HaftKhabisStateCodec.decodeAction(rawActionJson) ?: return@collect
                        val active = _uiState.value.matchState ?: return@collect
                        val senderId = nearbyEndpointToPlayerId[endpointId]
                            ?: nearbyManager.authenticatedPlayerIdForEndpoint(endpointId)
                            ?: return@collect
                        val senderSeat = active.players.firstOrNull { it.playerId == senderId }?.seat ?: return@collect
                        val bound = bindSeat(rawAction, senderSeat) ?: return@collect
                        applyAuthoritativeAction(bound, broadcastNearby = true)
                    }
                }
            }
        }
    }

    private fun handleNearbyHello(endpointId: String, packet: NearbyWirePacket) {
        if (nearbyState.value.role != NearbyRole.HOST) return
        val guestId = packet.senderPlayerId?.takeIf { it.isNotBlank() } ?: "hk_guest_${endpointId.take(6)}"
        val guestName = packet.senderName?.takeIf { it.isNotBlank() } ?: "Guest"
        val guestAvatar = packet.senderAvatarId ?: 1
        nearbyEndpointToPlayerId.entries.removeAll { it.value == guestId && it.key != endpointId }
        nearbyEndpointToPlayerId[endpointId] = guestId
        nearbyManager.replacePlayerEndpoint(guestId, endpointId)

        val current = _uiState.value
        val activeMatch = current.matchState
        if (activeMatch != null && activeMatch.mode == HaftKhabisPlayMode.NEARBY && activeMatch.phase != HaftKhabisPhase.MATCH_OVER) {
            val reconnectSeat = activeMatch.players.firstOrNull { it.playerId == guestId && !it.isBot }
            if (reconnectSeat != null) {
                val restored = activeMatch.copy(
                    players = activeMatch.players.map { p ->
                        if (p.seat == reconnectSeat.seat) p.copy(connected = true, botTakeoverActive = false) else p
                    },
                    stateVersion = activeMatch.stateVersion + 1L,
                )
                _uiState.update { it.copy(matchState = restored) }
                nearbyManager.sendSeatAssigned(endpointId, GameCatalog.HAFT_KHABIS_ID, guestId)
                sendNearbyStateToEndpoint(endpointId, restored, reconnectSeat.seat)
                return
            } else {
                nearbyManager.sendJoinRejected(
                    endpointId = endpointId,
                    gameId = GameCatalog.HAFT_KHABIS_ID,
                    message = "This Haft Khabis table is already full.",
                )
                nearbyManager.disconnectEndpoint(endpointId)
                return
            }
        }

        val updatedRoster = (current.nearbyRoster.filterNot { it.id == guestId } +
            LobbySeat(
                id = guestId,
                name = guestName,
                colorIndex = current.nearbyRoster.size % HaftKhabisMatchState.MAX_PLAYERS,
                ready = true,
                host = false,
                avatarId = guestAvatar,
                isBot = false,
                onlineUid = null,
            )).take(HaftKhabisMatchState.MAX_PLAYERS - 1)
        _uiState.update { it.copy(nearbyRoster = updatedRoster) }
        nearbyManager.sendSeatAssigned(endpointId, GameCatalog.HAFT_KHABIS_ID, guestId)
        nearbyManager.broadcastRoster(updatedRoster, current.nearbyVoiceChatEnabled)
    }

    private fun observeNearbyDisconnects() {
        viewModelScope.launch {
            nearbyManager.disconnectedPlayerIds.collect { disconnectedId ->
                nearbyEndpointToPlayerId.entries.removeAll { it.value == disconnectedId }
                val current = _uiState.value
                val active = current.matchState
                if (active == null) {
                    if (nearbyState.value.role == NearbyRole.HOST) {
                        val roster = current.nearbyRoster.filterNot { it.id == disconnectedId }
                        _uiState.update { it.copy(nearbyRoster = roster) }
                        nearbyManager.broadcastRoster(roster = roster, voiceChatEnabled = current.nearbyVoiceChatEnabled)
                    }
                    return@collect
                }
                if (active.mode != HaftKhabisPlayMode.NEARBY || nearbyState.value.role != NearbyRole.HOST) return@collect
                val updated = active.copy(
                    players = active.players.map { p ->
                        if (p.playerId == disconnectedId) p.copy(connected = false, botTakeoverActive = true) else p
                    },
                    stateVersion = active.stateVersion + 1L,
                )
                _uiState.update { it.copy(matchState = updated) }
                sendNearbyStateToAll(updated)
                scheduleBotsIfNeeded()
            }
        }
    }

    private fun sendNearbyStateToAll(state: HaftKhabisMatchState) {
        if (nearbyState.value.role != NearbyRole.HOST) return
        nearbyState.value.connectedEndpoints.keys.forEach { endpointId ->
            val playerId = nearbyEndpointToPlayerId[endpointId] ?: return@forEach
            val seat = state.players.firstOrNull { it.playerId == playerId }?.seat ?: return@forEach
            sendNearbyStateToEndpoint(endpointId, state, seat)
        }
    }

    private fun sendNearbyStateToEndpoint(endpointId: String, state: HaftKhabisMatchState, seat: Int) {
        nearbyManager.sendGameStateJsonToEndpoint(
            endpointId = endpointId,
            gameId = GameCatalog.HAFT_KHABIS_ID,
            stateJson = HaftKhabisStateCodec.encodeRedactedState(state, seat),
            voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
        )
    }

    // ------------------------------------------------------------------
    // Helpers, Audio & Completion Telemetry
    // ------------------------------------------------------------------

    private fun bindSeat(action: HaftKhabisAction, seat: Int): HaftKhabisAction? = when (action) {
        is HaftKhabisAction.PlayCard -> action.copy(seat = seat)
        is HaftKhabisAction.DrawFromStock -> action.copy(seat = seat)
        is HaftKhabisAction.PassAfterDraw -> action.copy(seat = seat)
        is HaftKhabisAction.EndBonusPlay -> action.copy(seat = seat)
        is HaftKhabisAction.ChooseSuit -> action.copy(seat = seat)
        is HaftKhabisAction.ChooseTarget -> action.copy(seat = seat)
        is HaftKhabisAction.DeclareTakKart -> action.copy(seat = seat)
        is HaftKhabisAction.CatchTakKart -> action.copy(catcherSeat = seat)
        // Host-only lifecycle action — never accepted from non-host network peers (GAME-08)
        is HaftKhabisAction.NextRound -> null
    }

    private fun playActionSfx(event: HaftKhabisLastEvent) {
        when (event.kind) {
            HaftKhabisEventKind.SEVEN_STACKED,
            HaftKhabisEventKind.TAK_KART_CAUGHT,
            HaftKhabisEventKind.SEVEN_PENALTY_DRAWN,
            -> playSfx(BoardSfx.TRADE_REJECTED)
            HaftKhabisEventKind.JACK_SUIT_CHANGED,
            HaftKhabisEventKind.EIGHT_BONUS,
            HaftKhabisEventKind.TAK_KART_DECLARED,
            -> playSfx(BoardSfx.MILESTONE_FANFARE)
            else -> playSfx(BoardSfx.TILE_PLACE)
        }
    }

    private fun playSfx(sfx: BoardSfx) {
        soundManager?.play(sfx)
    }

    private fun emitCompletion(state: HaftKhabisMatchState) {
        if (state.phase != HaftKhabisPhase.MATCH_OVER) return
        if (!completedSessionIds.add(state.sessionId)) return

        val ui = _uiState.value
        val uid = currentUid()
        val localPlayer = state.players.firstOrNull { it.playerId == uid || it.playerId == ui.localPlayerId }
            ?: state.players.firstOrNull { !it.isBot }
            ?: state.players.first()
        val standings = state.standingsOrder()
        val winner = state.playerAt(state.winnerSeat) ?: standings.first()
        val localRank = (standings.indexOfFirst { it.seat == localPlayer.seat } + 1).coerceAtLeast(1)
        val wonMatch = winner.seat == localPlayer.seat
        val winningCardId = state.lastRoundSummary?.winningCardId.orEmpty()
        val wonWithJackOrTwo = wonMatch && (winningCardId.endsWith("_J") || winningCardId.endsWith("_2"))

        _matchCompletions.tryEmit(
            HaftKhabisMatchCompletion(
                sessionId = state.sessionId,
                mode = state.mode,
                localPlayerId = localPlayer.playerId,
                localPlayerName = localPlayer.name,
                winnerName = winner.name,
                localRank = localRank,
                wonMatch = wonMatch,
                localTotalPoints = localPlayer.totalPoints,
                maxSevenStackPlayed = state.maxSevenStackThisMatch >= 4 && localPlayer.sevenStacksPlayed >= 1,
                survivedBigSevenAndWon = wonMatch && localPlayer.maxSevenPenaltySurvived >= 4,
                catchesMade = localPlayer.catchesMade,
                wonWithJackOrTwo = wonWithJackOrTwo,
                onlineRoomCode = ui.activeOnlineRoomCode,
                playerCount = state.seatCount.coerceIn(2, 6),
            ),
        )
        _missionEvents.tryEmit(
            MissionEvent.MatchFinished(
                gameId = GameCatalog.HAFT_KHABIS_ID,
                won = wonMatch,
                completedMonopolies = 0,
            ),
        )
        playSfx(BoardSfx.MILESTONE_FANFARE)
    }

    private fun postError(en: String, fa: String) {
        _uiState.update { it.copy(lastErrorEn = en, lastErrorFa = fa) }
        playSfx(BoardSfx.TRADE_REJECTED)
    }

    private fun currentUid(): String? = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()

    private fun defaultSeatsForCount(
        count: Int,
        localId: String,
        localName: String,
        localAvatar: Int,
        difficulty: HaftKhabisDifficulty,
    ): List<HaftKhabisSeatDraft> {
        val clamped = count.coerceIn(HaftKhabisMatchState.MIN_PLAYERS, HaftKhabisMatchState.MAX_PLAYERS)
        val botRoster = listOf(
            Triple("hk_bot_1", "Kourosh Bot", 2),
            Triple("hk_bot_2", "Shirin Bot", 5),
            Triple("hk_bot_3", "Darius Bot", 8),
            Triple("hk_bot_4", "Parisa Bot", 11),
        )
        return buildList(clamped) {
            add(
                HaftKhabisSeatDraft(
                    seat = 0,
                    playerId = localId.ifBlank { "local_player" },
                    name = localName.ifBlank { "Guild Player" },
                    avatarId = localAvatar,
                    isBot = false,
                    difficulty = difficulty,
                ),
            )
            for (i in 1 until clamped) {
                val (botId, botName, botAvatar) = botRoster[(i - 1) % botRoster.size]
                add(
                    HaftKhabisSeatDraft(
                        seat = i,
                        playerId = botId,
                        name = botName,
                        avatarId = botAvatar,
                        isBot = true,
                        difficulty = difficulty,
                    ),
                )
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
        val clamped = targetCount.coerceIn(HaftKhabisMatchState.MIN_PLAYERS, HaftKhabisMatchState.MAX_PLAYERS)
        val list = seats.toMutableList()
        if (list.none { it.id == hostId }) {
            list.add(
                0,
                LobbySeat(
                    id = hostId,
                    name = hostName.ifBlank { "Host" },
                    colorIndex = 0,
                    ready = true,
                    host = true,
                    avatarId = hostAvatar,
                    isBot = false,
                ),
            )
        }
        val botNames = listOf("Kourosh Bot", "Shirin Bot", "Darius Bot", "Parisa Bot")
        var botIndex = 0
        while (list.size < clamped) {
            list.add(
                LobbySeat(
                    id = "hk_bot_${list.size}_${UUID.randomUUID().toString().take(4)}",
                    name = botNames[botIndex % botNames.size],
                    colorIndex = list.size % HaftKhabisMatchState.MAX_PLAYERS,
                    ready = true,
                    host = false,
                    avatarId = (botIndex * 3 + 2) % 12,
                    isBot = true,
                    botDifficulty = _uiState.value.botDifficulty.name,
                ),
            )
            botIndex++
        }
        return list.take(clamped)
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
        if (state != null && state.phase != HaftKhabisPhase.MATCH_OVER) {
            if (botTurnJob?.isActive != true) {
                scheduleBotsIfNeeded()
            }
        }
    }

    companion object {
        private const val KEY_DECK = "deck_skin"
        private const val MAX_BOT_TURN_DELAY_MS = 2_100L

        /**
         * Human-paced bot turn delay that varies naturally with hand complexity, follow-up actions,
         * and recent tabletop special-card animations so players can easily follow every move.
         */
        internal fun computeHumanBotDelayMs(
            state: HaftKhabisMatchState,
            seat: Int,
            rng: Random = Random.Default,
        ): Long {
            val eventSettleMs = when (state.lastEvent.kind) {
                HaftKhabisEventKind.SEVEN_PENALTY_DRAWN,
                HaftKhabisEventKind.TWO_TARGETED,
                HaftKhabisEventKind.TAK_KART_CAUGHT,
                -> 420L

                HaftKhabisEventKind.SEVEN_STACKED,
                HaftKhabisEventKind.ACE_SKIPPED,
                HaftKhabisEventKind.TEN_REVERSED,
                HaftKhabisEventKind.JACK_SUIT_CHANGED,
                HaftKhabisEventKind.STOCK_RESHUFFLED,
                -> 260L

                else -> 0L
            }

            val baseThinkMs = when {
                state.phase == HaftKhabisPhase.CHOOSE_SUIT ||
                    state.phase == HaftKhabisPhase.CHOOSE_TARGET -> {
                    900L + rng.nextLong(0, 420)
                }

                state.lastEvent.kind == HaftKhabisEventKind.TAK_KART_DECLARED &&
                    state.lastEvent.actorSeat == seat -> {
                    // Crisp follow-up after announcing Tak-Kart before laying the card down
                    560L + rng.nextLong(0, 220)
                }

                state.drawnPlayableCardId != null -> {
                    // Wait for drawn card arrival and inspect whether to play or keep it
                    880L + rng.nextLong(0, 340)
                }

                state.bonusPlayActive -> {
                    // Confident but readable follow-up play after an 8
                    820L + rng.nextLong(0, 320)
                }

                state.pendingDrawPenalty > 0 -> {
                    // Reacting to an Evil 7 stack (checking for a counter-7 or drawing)
                    1_020L + rng.nextLong(0, 420)
                }

                else -> {
                    val handSize = state.playerAt(seat)?.hand?.size ?: 0
                    val legalCount = HaftKhabisEngine.legalCards(state, seat).size
                    when {
                        legalCount == 0 -> {
                            // Scanning hand before realizing no card fits and drawing from stock
                            980L + rng.nextLong(0, 420)
                        }
                        legalCount == 1 || handSize <= 2 -> {
                            // Clear or endgame play
                            880L + rng.nextLong(0, 340)
                        }
                        else -> {
                            // Weighing multiple playable cards in hand, with occasional brief hesitation
                            val handScanMs = handSize.coerceAtMost(8) * 25L
                            val hesitationMs = if (rng.nextFloat() < 0.16f) rng.nextLong(240, 420) else 0L
                            1_080L + rng.nextLong(0, 460) + handScanMs + hesitationMs
                        }
                    }
                }
            }

            return (baseThinkMs + eventSettleMs).coerceAtMost(MAX_BOT_TURN_DELAY_MS)
        }
    }
}
