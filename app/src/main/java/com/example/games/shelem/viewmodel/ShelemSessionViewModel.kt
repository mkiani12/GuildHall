package com.example.games.shelem.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.BoardSfx
import com.example.core.audio.GuildSoundManager
import com.example.core.missions.MissionEvent
import com.example.core.multiplayer.firebase.FirestoreOnlineRepository
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.multiplayer.nearby.NearbyConnectionsManager
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.i18n.AppLanguage
import com.example.core.profile.UserPreferencesStore
import com.example.core.registry.GameCatalog
import com.example.core.storage.ActiveMatchPersistenceStore
import com.example.core.storage.SavedLocalMatchRecord
import com.example.core.storage.SavedLocalMatchSummary
import com.example.core.multiplayer.model.LobbySeat
import com.example.games.shelem.engine.ShelemAction
import com.example.games.shelem.engine.ShelemBotEngine
import com.example.games.shelem.engine.ShelemDisconnectSupport
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.engine.ShelemStateCodec
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemLogKind
import com.example.games.shelem.model.ShelemBotNames
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import com.example.games.shelem.model.ShelemTrick
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.theme.ShelemCosmetics
import com.example.games.shelem.ui.theme.ShelemDealEvent
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemTableTheme
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.random.Random

data class ShelemMatchCompletion(
    val sessionId: String,
    val mode: ShelemPlayMode,
    val localPlayerId: String,
    val localPlayerName: String,
    val winnerName: String,
    val localRank: Int,
    val playerCount: Int,
    val wonMatch: Boolean,
    val finalScore: Int = 0,
    val madeGrandSlam: Boolean = false,
    val forcedDoubleNegative: Boolean = false,
    val onlineRoomCode: String? = null,
)

enum class ShelemDramaticCueKind {
    CONTRACT_BROKEN,
    DOUBLE_PENALTY,
}

data class ShelemDramaticCue(
    val id: String,
    val kind: ShelemDramaticCueKind,
    val defendingPoints: Int,
    val threshold: Int,
    val bid: Int,
    val totalPoints: Int,
    val penaltyAmount: Int,
)

data class ShelemUiState(
    val localPlayerId: String = "",
    val localDisplayName: String = "Guild Player",
    val localAvatarId: Int = 0,
    val selectedPlayerCount: ShelemPlayerCount = ShelemPlayerCount.FOUR,
    val selectedDeckVariant: ShelemDeckVariant = ShelemDeckVariant.JOKERS,
    val selectedTargetScore: Int = ShelemRules.DEFAULT_TARGET_SCORE,
    val doubleNegativeEnabled: Boolean = true,
    val fivePlayerPartnerEnabled: Boolean = true,
    val freezeRuleEnabled: Boolean = false,
    val scoreSpreadWinEnabled: Boolean = false,
    val contractOnlyScoringEnabled: Boolean = false,
    val startingBid: Int = ShelemRules.MINIMUM_BID,
    val bidStep: Int = ShelemRules.DEFAULT_BID_STEP,
    val rules: ShelemRules = ShelemRules.DEFAULT,
    val passAndPlaySeats: List<ShelemSeatDraft> = emptyList(),
    val matchState: ShelemMatchState? = null,
    val viewingSeat: Int? = null,
    val privacyCurtainSeat: Int? = null,
    val heldCompletedTrick: ShelemTrick? = null,
    val trickSweepActive: Boolean = false,
    val dramaticCue: ShelemDramaticCue? = null,
    val nearbyRoster: List<LobbySeat> = emptyList(),
    val nearbyVoiceChatEnabled: Boolean = true,
    val deckSkin: ShelemDeckSkin = ShelemCosmetics.defaultDeckSkin,
    val tableTheme: ShelemTableTheme = ShelemCosmetics.defaultTableTheme,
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
    val isOnline: Boolean get() = matchState?.mode == ShelemPlayMode.ONLINE
    val isNearby: Boolean get() = matchState?.mode == ShelemPlayMode.NEARBY
    val isPassAndPlay: Boolean get() = matchState?.mode == ShelemPlayMode.PASS_AND_PLAY
    val onlineRoomCode: String? get() = activeOnlineRoomCode
}

class ShelemSessionViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferencesStore(application)
    private val matchStore = ActiveMatchPersistenceStore(application)
    private val firestoreRepo by lazy { FirestoreOnlineRepository(application) }
    val nearbyManager = NearbyConnectionsManager(application)
    val nearbyState = nearbyManager.state

    private val cosmeticPrefs by lazy {
        application.getSharedPreferences("shelem_cosmetics", Application.MODE_PRIVATE)
    }

    // Stored values are read asynchronously on Dispatchers.IO in init so Frame 0 never blocks
    // on SharedPreferences XML disk I/O. Missing keys keep the Cinema Majlis default.
    private val _uiState = MutableStateFlow(ShelemUiState())
    val uiState: StateFlow<ShelemUiState> = _uiState.asStateFlow()

    private val _missionEvents = MutableSharedFlow<MissionEvent>(extraBufferCapacity = 8)
    val missionEvents: SharedFlow<MissionEvent> = _missionEvents.asSharedFlow()

    private val _matchCompletions = MutableSharedFlow<ShelemMatchCompletion>(extraBufferCapacity = 4)
    val matchCompletions: SharedFlow<ShelemMatchCompletion> = _matchCompletions.asSharedFlow()

    /**
     * One block-deal signal per fresh BIDDING hand. CONFLATED so an event
     * emitted from the lobby still reaches the match screen if it is composed
     * a moment later, while a newer hand replaces a stale event instead of
     * queueing a replay. Only the UI consumes this; it never gates dispatch.
     */
    private val dealChannel = Channel<ShelemDealEvent>(Channel.CONFLATED)
    val dealEvents: Flow<ShelemDealEvent> = dealChannel.receiveAsFlow()

    private var soundManager: GuildSoundManager? = null
    private var lastDealEventToken: String? = null
    private var devicePlayerId: String = ""
    private var botTurnJob: Job? = null
    private var trickHoldJob: Job? = null
    private var onlineActionsJob: Job? = null
    private var onlineHeartbeatJob: Job? = null
    private var onlineWatchdogJob: Job? = null
    private var latestOnlineRoom: OnlineRoomSummary? = null
    private var activeOnlineRoster: List<LobbySeat> = emptyList()
    private var latestOnlineStateRevision: Int = -1
    private val processedOnlineActionIds = mutableSetOf<String>()
    private val onlineMemberLastSeenMs = mutableMapOf<String, Long>()
    private val completionEmittedSessions = mutableSetOf<String>()
    private val isStartingOnlineMatch = AtomicBoolean(false)
    private val nearbyEndpointToPlayerId = mutableMapOf<String, String>()
    private var lastNearbyReconnectAttemptMs = 0L
    private var disconnectGraceJob: Job? = null
    private val grandSlamSessions = mutableSetOf<String>()
    private val doubleNegDefenderSessions = mutableSetOf<String>()
    private val recordedContractMissionKeys = mutableSetOf<String>()
    private val recordedTrickMissionKeys = mutableSetOf<String>()
    private val contractBrokenAlertedHands = mutableSetOf<String>()
    private val doublePenaltyAlertedHands = mutableSetOf<String>()
    private var isPersianLanguage: Boolean = resolveSystemIsPersian()

    private fun resolveSystemIsPersian(): Boolean {
        val locales = getApplication<Application>().resources.configuration.locales
        val systemLang = if (!locales.isEmpty) locales[0]?.language else null
        return (systemLang ?: Locale.getDefault().language).equals("fa", ignoreCase = true)
    }

    init {
        viewModelScope.launch {
            prefs.appLanguage.collect { language ->
                val isPersian = when (language) {
                    AppLanguage.PERSIAN -> true
                    AppLanguage.ENGLISH -> false
                    AppLanguage.SYSTEM -> resolveSystemIsPersian()
                }
                isPersianLanguage = isPersian
                _uiState.update { current ->
                    current.copy(
                        passAndPlaySeats = current.passAndPlaySeats.map { seat ->
                            if (seat.isBot) {
                                seat.copy(name = ShelemBotNames.displayName(seat.name, isPersian))
                            } else {
                                seat
                            }
                        },
                        nearbyRoster = current.nearbyRoster.map { seat ->
                            if (seat.isBot) {
                                seat.copy(name = ShelemBotNames.displayName(seat.name, isPersian))
                            } else {
                                seat
                            }
                        },
                    )
                }
            }
        }
        viewModelScope.launch {
            val id = prefs.getOrCreateDevicePlayerId()
            val (saved, savedDeck, savedTable) = withContext(Dispatchers.IO) {
                val match = matchStore.loadLocalMatchSummary(GameCatalog.SHELEM_ID)
                val deck = ShelemCosmetics.deckSkin(cosmeticPrefs.getString(KEY_DECK, null))
                val table = ShelemCosmetics.tableTheme(cosmeticPrefs.getString(KEY_TABLE, null))
                Triple(match, deck, table)
            }
            devicePlayerId = id
            _uiState.update { current ->
                current.copy(
                    localPlayerId = id,
                    savedLocalMatch = saved,
                    deckSkin = savedDeck,
                    tableTheme = savedTable,
                    rules = current.rules.copy(tableFeltId = savedTable.storageKey),
                    passAndPlaySeats = if (current.passAndPlaySeats.isEmpty()) {
                        defaultSeats(current.selectedPlayerCount.seats, id, current.localDisplayName, current.localAvatarId)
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
            val seats = current.passAndPlaySeats.mapIndexed { index, seat ->
                if (index == 0) {
                    seat.copy(id = current.localPlayerId, name = safeName, avatarId = avatarId, isBot = false)
                } else {
                    seat
                }
            }
            current.copy(
                localDisplayName = safeName,
                localAvatarId = avatarId,
                passAndPlaySeats = seats,
            )
        }
    }

    fun setSelectedPlayerCount(count: ShelemPlayerCount) {
        _uiState.update { current ->
            val target = syncedTargetScore(
                oldCount = current.selectedPlayerCount,
                oldVariant = current.selectedDeckVariant,
                currentTarget = current.selectedTargetScore,
                newCount = count,
                newVariant = current.selectedDeckVariant,
            )
            // Five-player tables have no deck variant: they always use jokers + Barcode.
            val variant = if (count == ShelemPlayerCount.FIVE) {
                ShelemDeckVariant.JOKERS
            } else {
                current.selectedDeckVariant
            }
            val rules = rulesFor(count, variant, target)
            current.copy(
                selectedPlayerCount = count,
                selectedDeckVariant = variant,
                selectedTargetScore = target,
                rules = rules,
                passAndPlaySeats = adjustSeats(
                    current.passAndPlaySeats,
                    count.seats,
                    current.localPlayerId,
                    current.localDisplayName,
                    current.localAvatarId,
                ),
            )
        }
    }

    fun setSelectedDeckVariant(variant: ShelemDeckVariant) {
        _uiState.update { current ->
            val target = syncedTargetScore(
                oldCount = current.selectedPlayerCount,
                oldVariant = current.selectedDeckVariant,
                currentTarget = current.selectedTargetScore,
                newCount = current.selectedPlayerCount,
                newVariant = variant,
            )
            current.copy(
                selectedDeckVariant = variant,
                selectedTargetScore = target,
                rules = rulesFor(current.selectedPlayerCount, variant, target),
            )
        }
    }

    /**
     * Keeps the chosen match length (short / standard / long) when the table's point pool
     * changes, e.g. switching a four-player table to jokers moves 330/660/990 to 400/800/1200.
     */
    private fun syncedTargetScore(
        oldCount: ShelemPlayerCount,
        oldVariant: ShelemDeckVariant,
        currentTarget: Int,
        newCount: ShelemPlayerCount,
        newVariant: ShelemDeckVariant,
    ): Int {
        return ShelemRules.syncedTargetScore(
            currentTarget = currentTarget,
            oldCount = oldCount,
            newCount = newCount,
            newVariant = newVariant,
        )
    }

    fun setSelectedTargetScore(score: Int) {
        _uiState.update { current ->
            val safe = ShelemRules.safeTargetScore(score)
            current.copy(
                selectedTargetScore = safe,
                rules = rulesFor(
                    count = current.selectedPlayerCount,
                    variant = current.selectedDeckVariant,
                    target = safe,
                    doubleNegative = current.doubleNegativeEnabled,
                    fivePlayerPartner = current.fivePlayerPartnerEnabled,
                    freezeRule = current.freezeRuleEnabled,
                    scoreSpreadWin = current.scoreSpreadWinEnabled,
                    contractOnlyScoring = current.contractOnlyScoringEnabled,
                    startingBid = current.startingBid,
                    bidStep = current.bidStep,
                ),
            )
        }
    }

    fun setDoubleNegativeEnabled(enabled: Boolean) {
        _uiState.update { current ->
            current.copy(
                doubleNegativeEnabled = enabled,
                rules = rulesFor(
                    count = current.selectedPlayerCount,
                    variant = current.selectedDeckVariant,
                    target = current.selectedTargetScore,
                    doubleNegative = enabled,
                    fivePlayerPartner = current.fivePlayerPartnerEnabled,
                    freezeRule = current.freezeRuleEnabled,
                    scoreSpreadWin = current.scoreSpreadWinEnabled,
                    contractOnlyScoring = current.contractOnlyScoringEnabled,
                    startingBid = current.startingBid,
                    bidStep = current.bidStep,
                ),
            )
        }
    }

    fun setFivePlayerPartnerEnabled(enabled: Boolean) {
        _uiState.update { current ->
            current.copy(
                fivePlayerPartnerEnabled = enabled,
                rules = rulesFor(
                    count = current.selectedPlayerCount,
                    variant = current.selectedDeckVariant,
                    target = current.selectedTargetScore,
                    doubleNegative = current.doubleNegativeEnabled,
                    fivePlayerPartner = enabled,
                    freezeRule = current.freezeRuleEnabled,
                    scoreSpreadWin = current.scoreSpreadWinEnabled,
                    contractOnlyScoring = current.contractOnlyScoringEnabled,
                    startingBid = current.startingBid,
                    bidStep = current.bidStep,
                ),
            )
        }
    }

    fun setFreezeRuleEnabled(enabled: Boolean) {
        _uiState.update { current ->
            current.copy(
                freezeRuleEnabled = enabled,
                rules = rulesFor(
                    count = current.selectedPlayerCount,
                    variant = current.selectedDeckVariant,
                    target = current.selectedTargetScore,
                    doubleNegative = current.doubleNegativeEnabled,
                    fivePlayerPartner = current.fivePlayerPartnerEnabled,
                    freezeRule = enabled,
                    scoreSpreadWin = current.scoreSpreadWinEnabled,
                    contractOnlyScoring = current.contractOnlyScoringEnabled,
                    startingBid = current.startingBid,
                    bidStep = current.bidStep,
                ),
            )
        }
    }

    fun setScoreSpreadWinEnabled(enabled: Boolean) {
        _uiState.update { current ->
            current.copy(
                scoreSpreadWinEnabled = enabled,
                rules = rulesFor(
                    count = current.selectedPlayerCount,
                    variant = current.selectedDeckVariant,
                    target = current.selectedTargetScore,
                    doubleNegative = current.doubleNegativeEnabled,
                    fivePlayerPartner = current.fivePlayerPartnerEnabled,
                    freezeRule = current.freezeRuleEnabled,
                    scoreSpreadWin = enabled,
                    contractOnlyScoring = current.contractOnlyScoringEnabled,
                    startingBid = current.startingBid,
                    bidStep = current.bidStep,
                ),
            )
        }
    }

    fun setContractOnlyScoringEnabled(enabled: Boolean) {
        _uiState.update { current ->
            current.copy(
                contractOnlyScoringEnabled = enabled,
                rules = rulesFor(
                    count = current.selectedPlayerCount,
                    variant = current.selectedDeckVariant,
                    target = current.selectedTargetScore,
                    doubleNegative = current.doubleNegativeEnabled,
                    fivePlayerPartner = current.fivePlayerPartnerEnabled,
                    freezeRule = current.freezeRuleEnabled,
                    scoreSpreadWin = current.scoreSpreadWinEnabled,
                    contractOnlyScoring = enabled,
                    startingBid = current.startingBid,
                    bidStep = current.bidStep,
                ),
            )
        }
    }

    fun setStartingBid(bid: Int) {
        _uiState.update { current ->
            val safeBid = bid.coerceIn(80, 140)
            current.copy(
                startingBid = safeBid,
                rules = rulesFor(
                    count = current.selectedPlayerCount,
                    variant = current.selectedDeckVariant,
                    target = current.selectedTargetScore,
                    doubleNegative = current.doubleNegativeEnabled,
                    fivePlayerPartner = current.fivePlayerPartnerEnabled,
                    freezeRule = current.freezeRuleEnabled,
                    scoreSpreadWin = current.scoreSpreadWinEnabled,
                    contractOnlyScoring = current.contractOnlyScoringEnabled,
                    startingBid = safeBid,
                    bidStep = current.bidStep,
                ),
            )
        }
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

    fun setDeckSkin(skin: ShelemDeckSkin) {
        persistLook(deck = skin, table = null)
        _uiState.update { it.copy(deckSkin = skin) }
    }

    fun setTableTheme(theme: ShelemTableTheme) {
        val snapshot = _uiState.value
        val active = snapshot.matchState
        val canHostEditActiveFelt = when (active?.mode) {
            null -> true
            ShelemPlayMode.PASS_AND_PLAY -> true
            ShelemPlayMode.NEARBY -> nearbyState.value.role == NearbyRole.HOST
            ShelemPlayMode.ONLINE -> snapshot.activeOnlineHostUid != null && snapshot.activeOnlineHostUid == currentUid()
        }
        if (active != null && !canHostEditActiveFelt) {
            postError(
                "Only the match host can change the table felt color.",
                "تنها میزبان بازی می‌تواند رنگ ماهوت میز را تغییر دهد.",
            )
            return
        }
        persistLook(deck = null, table = theme)
        val updatedMatch = active?.let { ShelemEngine.updateTableFelt(it, theme.storageKey) }
        _uiState.update {
            it.copy(
                tableTheme = theme,
                rules = it.rules.copy(tableFeltId = theme.storageKey),
                matchState = updatedMatch ?: it.matchState,
            )
        }
        if (updatedMatch != null && updatedMatch.revision != active.revision) {
            when (updatedMatch.mode) {
                ShelemPlayMode.PASS_AND_PLAY -> syncLocalPersistence(updatedMatch)
                ShelemPlayMode.NEARBY -> sendNearbyStateToAll(updatedMatch)
                ShelemPlayMode.ONLINE -> {
                    val roomCode = snapshot.activeOnlineRoomCode
                    if (!roomCode.isNullOrBlank()) {
                        latestOnlineStateRevision = updatedMatch.revision
                        publishOnlineState(updatedMatch, roomCode)
                    }
                }
            }
        }
    }

    fun applyCosmetics(skin: ShelemDeckSkin, theme: ShelemTableTheme) {
        applyLook(skin, theme)
    }

    /**
     * Commits a whole look (deck + table) in one write so the in-match
     * projection booth cannot leave the two preferences out of sync.
     */
    fun applyLook(skin: ShelemDeckSkin, theme: ShelemTableTheme) {
        setDeckSkin(skin)
        setTableTheme(theme)
    }

    /**
     * Keeps the original `deck_skin` / `table_theme` keys byte-for-byte and
     * stamps `look_version` only on the first cosmetics write after the
     * redesign. Existing values are never rewritten by this helper.
     */
    private fun persistLook(deck: ShelemDeckSkin?, table: ShelemTableTheme?) {
        val editor = cosmeticPrefs.edit()
        deck?.let { editor.putString(KEY_DECK, it.storageKey) }
        table?.let { editor.putString(KEY_TABLE, it.storageKey) }
        if (!cosmeticPrefs.contains(KEY_LOOK_VERSION)) {
            editor.putInt(KEY_LOOK_VERSION, LOOK_VERSION)
        }
        editor.apply()
    }

    fun updatePassAndPlaySeatName(seatIndex: Int, name: String) {
        _uiState.update { current ->
            current.copy(
                passAndPlaySeats = current.passAndPlaySeats.mapIndexed { index, seat ->
                    if (index == seatIndex) seat.copy(name = name) else seat
                },
            )
        }
    }

    fun togglePassAndPlaySeatBot(seatIndex: Int) {
        _uiState.update { current ->
            current.copy(
                passAndPlaySeats = current.passAndPlaySeats.mapIndexed { index, seat ->
                    if (index != seatIndex || index == 0) seat
                    else seat.copy(isBot = !seat.isBot)
                },
            )
        }
    }

    fun setPassAndPlaySeatDifficulty(seatIndex: Int, difficulty: ShelemDifficulty) {
        _uiState.update { current ->
            current.copy(
                passAndPlaySeats = current.passAndPlaySeats.mapIndexed { index, seat ->
                    if (index == seatIndex) seat.copy(difficulty = difficulty) else seat
                },
            )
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
    // Pass & play
    // ------------------------------------------------------------------

    fun startPassAndPlayMatch() {
        val current = _uiState.value
        val seats = adjustSeats(
            current.passAndPlaySeats,
            current.selectedPlayerCount.seats,
            current.localPlayerId.ifBlank { "local_player" },
            current.localDisplayName,
            current.localAvatarId,
        )
        val rules = rulesFor(
            ShelemPlayerCount.fromSeats(seats.size),
            current.selectedDeckVariant,
            current.selectedTargetScore,
        )
        val state = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(rules = rules, seats = seats, mode = ShelemPlayMode.PASS_AND_PLAY),
            sessionId = "shelem_local_${UUID.randomUUID().toString().take(8)}",
            random = Random.Default,
        )
        installLocalState(state)
        // The opening hand: queued on the conflated channel so the match
        // screen receives it even though navigation happens after this call.
        emitDealEvent(state)
        playSfx(BoardSfx.MILESTONE_FANFARE)
        syncLocalPersistence(state)
        scheduleBotsIfNeeded()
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
    }

    private fun installLocalState(state: ShelemMatchState) {
        trickHoldJob?.cancel()
        trickHoldJob = null
        detachOnlineRuntime()
        val (view, curtain) = initialPassView(state)
        _uiState.update {
            it.copy(
                matchState = state,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                viewingSeat = view,
                privacyCurtainSeat = curtain,
                heldCompletedTrick = null,
                trickSweepActive = false,
                dramaticCue = null,
                botThinking = state.playerAt(state.currentSeat)?.isBot == true,
                lastErrorEn = null,
                lastErrorFa = null,
                bannerEn = null,
                bannerFa = null,
            )
        }
    }

    fun dismissPrivacyCurtain() {
        val current = _uiState.value
        val state = current.matchState ?: return
        if (state.mode != ShelemPlayMode.PASS_AND_PLAY) {
            _uiState.update { it.copy(privacyCurtainSeat = null) }
            return
        }
        val target = current.privacyCurtainSeat ?: current.viewingSeat
        _uiState.update {
            it.copy(
                privacyCurtainSeat = null,
                viewingSeat = target ?: it.viewingSeat,
            )
        }
        scheduleBotsIfNeeded()
    }

    fun restartLocalMatch() {
        discardSavedLocalMatch()
        startPassAndPlayMatch()
    }

    fun exitMatch() {
        botTurnJob?.cancel()
        trickHoldJob?.cancel()
        trickHoldJob = null
        onlineActionsJob?.cancel()
        latestOnlineRoom = null
        activeOnlineRoster = emptyList()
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
    // Dispatch / authoritative actions
    // ------------------------------------------------------------------

    fun dispatchAction(action: ShelemAction) {
        val current = _uiState.value
        val state = current.matchState ?: return
        if (state.phase == ShelemPhase.MATCH_OVER) return
        if (action is ShelemAction.NextHand || action is ShelemAction.Redeal) {
            if (!isAuthoritative(state)) return
            applyAuthoritativeAction(
                action = action,
                broadcastNearby = state.mode == ShelemPlayMode.NEARBY &&
                    nearbyState.value.role == NearbyRole.HOST,
                onlineRoomCode = if (state.mode == ShelemPlayMode.ONLINE) {
                    latestOnlineRoom?.roomCode
                } else {
                    null
                },
            )
            return
        }
        if (!canLocalUserAct(current, state)) {
            postError("It is not your turn.", "نوبت شما نیست.")
            return
        }
        when (state.mode) {
            ShelemPlayMode.PASS_AND_PLAY -> applyAuthoritativeAction(action)
            ShelemPlayMode.NEARBY -> {
                if (nearbyState.value.role == NearbyRole.HOST) {
                    applyAuthoritativeAction(action, broadcastNearby = true)
                } else {
                    nearbyManager.sendGameActionJsonToHost(
                        GameCatalog.SHELEM_ID,
                        ShelemStateCodec.encodeActionJson(action),
                    )
                }
            }
            ShelemPlayMode.ONLINE -> {
                val uid = currentUid()
                if (uid != null && latestOnlineRoom?.hostUid == uid) {
                    applyAuthoritativeAction(action, onlineRoomCode = latestOnlineRoom?.roomCode)
                } else {
                    val room = latestOnlineRoom ?: return
                    viewModelScope.launch {
                        firestoreRepo.submitRawRoomAction(
                            room = room,
                            actionType = "SHELEM_ACTION",
                            payloadMap = mapOf("action" to ShelemStateCodec.encodeAction(action)),
                        ).onFailure { err ->
                            postError(err.message ?: "Could not send the move.", "ارسال حرکت ممکن نشد.")
                        }
                    }
                }
            }
        }
    }

    /**
     * Emits at most one block-deal event for a fresh hand. The token is the
     * hand identity (`session:round:revision:dealer`), so a duplicate emission
     * from an online/nearby sync is ignored by [lastDealEventToken] and again
     * by the screen's exactly-once token.
     */
    private fun emitDealEvent(state: ShelemMatchState) {
        if (state.phase != ShelemPhase.BIDDING) return
        val seatCount = state.seatCount
        if (seatCount <= 0 || state.players.none { it.hand.isNotEmpty() }) return
        val dealerSeat = state.dealerSeat.coerceIn(0, seatCount - 1)
        val token = "${state.sessionId}:${state.roundNumber}:${state.revision}:$dealerSeat"
        if (token == lastDealEventToken) return
        lastDealEventToken = token
        dealChannel.trySend(
            ShelemDealEvent(
                token = token,
                seatCount = seatCount,
                dealerSeat = dealerSeat,
                startSeat = (dealerSeat + 1) % seatCount,
                cardsPerPlayer = state.rules.cardsPerPlayer,
                widowSize = state.rules.widowSize,
            ),
        )
    }

    /**
     * True when a snapshot delivers a fresh deal this client has not seen:
     * a first BIDDING snapshot, a new round in BIDDING, or a redeal entry
     * appended since [previous]. A guest joining mid-hand is not a deal.
     */
    private fun isNewDealSnapshot(
        previous: ShelemMatchState?,
        next: ShelemMatchState,
    ): Boolean {
        if (next.phase != ShelemPhase.BIDDING) return false
        if (next.players.none { it.hand.isNotEmpty() }) return false
        if (previous == null || previous.sessionId != next.sessionId) return true
        if (next.roundNumber > previous.roundNumber) return true
        val known = previous.log.mapTo(HashSet()) { it.id }
        return next.log.any { it.kind == ShelemLogKind.REDEAL && it.id !in known }
    }

    private fun applyAuthoritativeAction(
        action: ShelemAction,
        broadcastNearby: Boolean = false,
        onlineRoomCode: String? = null,
    ) {
        val current = _uiState.value
        val state = current.matchState ?: return
        val result = ShelemEngine.reduce(state, action, random = Random(System.nanoTime()))
        if (!result.accepted) {
            postError(
                result.errorEn ?: "That move is not legal.",
                result.errorFa ?: "این حرکت مجاز نیست.",
            )
            return
        }
        val next = result.state
        val trickJustCompleted = isTrickCompletionTransition(state, next)
        val (view, curtain) = resolveViewAfterAction(current, next)
        _uiState.update {
            it.copy(
                matchState = next,
                viewingSeat = view,
                privacyCurtainSeat = curtain,
                heldCompletedTrick = if (action is ShelemAction.NextHand || action is ShelemAction.Redeal) null else it.heldCompletedTrick,
                trickSweepActive = if (action is ShelemAction.NextHand || action is ShelemAction.Redeal) false else it.trickSweepActive,
                dramaticCue = if (action is ShelemAction.NextHand || action is ShelemAction.Redeal) null else it.dramaticCue,
                botThinking = !trickJustCompleted && next.playerAt(next.currentSeat)?.isBot == true,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        // A fresh hand is the only deal trigger: an accepted NextHand/Redeal,
        // or the all-pass redeal the engine appends after a Pass. Mid-hand
        // actions never emit, so resume and snapshots cannot replay a deal.
        if (action is ShelemAction.NextHand ||
            action is ShelemAction.Redeal ||
            next.log.lastOrNull()?.kind == ShelemLogKind.REDEAL
        ) {
            trickHoldJob?.cancel()
            trickHoldJob = null
            emitDealEvent(next)
        }
        playActionSfx(
            action,
            next,
            trickJustCompleted = trickJustCompleted,
            trumpEstablishedNow = state.trumpSuit == null && next.trumpSuit != null,
        )
        syncLocalPersistence(next)
        if (broadcastNearby) {
            sendNearbyStateToAll(next)
        }
        if (onlineRoomCode != null) {
            publishOnlineState(next, onlineRoomCode)
        }
        if (next.phase == ShelemPhase.HAND_SCORING || next.phase == ShelemPhase.MATCH_OVER) {
            trackRoundMilestones(next)
        }
        if (next.phase == ShelemPhase.MATCH_OVER) {
            if (next.mode == ShelemPlayMode.NEARBY && nearbyState.value.role == NearbyRole.HOST) {
                nearbyManager.updateHostMatchStatus(false)
            }
            emitCompletion(next)
        }
        if (trickJustCompleted) {
            startTrickHoldAndSweep(next)
        } else if (next.phase != ShelemPhase.MATCH_OVER) {
            scheduleBotsIfNeeded()
        }
    }

    private fun canLocalUserAct(ui: ShelemUiState, state: ShelemMatchState): Boolean {
        if (ui.heldCompletedTrick != null) return false
        if (ui.privacyCurtainSeat != null && state.mode == ShelemPlayMode.PASS_AND_PLAY) return false
        val seat = when (state.mode) {
            ShelemPlayMode.PASS_AND_PLAY -> ui.viewingSeat
            else -> {
                val uid = currentUid()
                val fallback = if (state.mode == ShelemPlayMode.NEARBY) "shelem_host" else null
                state.players.firstOrNull { player ->
                    player.id == uid ||
                        player.id == ui.localPlayerId ||
                        (fallback != null && player.id == fallback)
                }?.seat
            }
        } ?: return false
        val player = state.playerAt(seat) ?: return false
        if (state.phase == ShelemPhase.BIDDING &&
            (state.bidding?.hasPassed(seat) == true || player.hasPassed)
        ) {
            return false
        }
        return state.currentSeat == seat && !player.isBot
    }

    private fun isAuthoritative(state: ShelemMatchState): Boolean = when (state.mode) {
        ShelemPlayMode.PASS_AND_PLAY -> true
        ShelemPlayMode.NEARBY -> nearbyState.value.role == NearbyRole.HOST
        ShelemPlayMode.ONLINE -> currentUid() != null && latestOnlineRoom?.hostUid == currentUid()
    }

    private fun resolveViewAfterAction(
        previous: ShelemUiState,
        next: ShelemMatchState,
    ): Pair<Int?, Int?> {
        if (next.mode != ShelemPlayMode.PASS_AND_PLAY) {
            val seat = when (next.mode) {
                ShelemPlayMode.ONLINE -> {
                    val uid = currentUid()
                    next.players.firstOrNull { it.id == uid }?.seat
                }
                ShelemPlayMode.NEARBY -> next.players.firstOrNull {
                    it.id == previous.localPlayerId ||
                        (previous.localPlayerId.isBlank() && it.id == "shelem_host")
                }?.seat
                ShelemPlayMode.PASS_AND_PLAY -> previous.viewingSeat
            }
            return seat to null
        }
        if (next.phase == ShelemPhase.HAND_SCORING || next.phase == ShelemPhase.MATCH_OVER) {
            return next.players.firstOrNull { !it.isBot }?.seat to null
        }
        val currentPlayer = next.playerAt(next.currentSeat)
        val humanCount = next.players.count { !it.isBot }
        val newHand = next.phase == ShelemPhase.BIDDING &&
            previous.matchState?.roundNumber != next.roundNumber
        if (newHand && humanCount > 1) {
            val starter = next.playerAt(next.bidding?.currentSeat ?: next.currentSeat)
            if (starter != null && !starter.isBot) {
                return starter.seat to starter.seat
            }
        }
        if (currentPlayer == null || currentPlayer.isBot) {
            return previous.viewingSeat to null
        }
        val showCurtain = humanCount > 1 &&
            previous.viewingSeat != currentPlayer.seat &&
            previous.privacyCurtainSeat == null
        return currentPlayer.seat to if (showCurtain) currentPlayer.seat else null
    }

    private fun scheduleBotsIfNeeded() {
        val current = _uiState.value
        val state = current.matchState
        if (state == null || state.phase == ShelemPhase.MATCH_OVER) return
        if (!isAuthoritative(state)) return
        if (current.privacyCurtainSeat != null) return
        if (current.heldCompletedTrick != null) return
        val seat = actionableBotSeat(state) ?: return
        botTurnJob?.cancel()
        botTurnJob = viewModelScope.launch {
            delay(520L + Random.nextLong(0, 280))
            val latest = _uiState.value.matchState ?: return@launch
            if (latest.phase == ShelemPhase.MATCH_OVER) return@launch
            if (actionableBotSeat(latest) != seat) return@launch
            val action = withContext(Dispatchers.Default) {
                ShelemBotEngine.bidForBotIfNeeded(
                    state = latest,
                    seat = seat,
                    random = Random(System.nanoTime()),
                )
            } ?: return@launch
            _uiState.update { it.copy(botThinking = true) }
            applyAuthoritativeAction(
                action = action,
                broadcastNearby = latest.mode == ShelemPlayMode.NEARBY &&
                    nearbyState.value.role == NearbyRole.HOST,
                onlineRoomCode = if (latest.mode == ShelemPlayMode.ONLINE) {
                    latestOnlineRoom?.roomCode
                } else {
                    null
                },
            )
        }
    }

    private fun actionableBotSeat(state: ShelemMatchState): Int? {
        val seat = when (state.phase) {
            ShelemPhase.BIDDING -> state.bidding?.currentSeat
            ShelemPhase.PARTNER_SELECTION -> state.declarerSeat
            ShelemPhase.PARTNER_RESPONSE -> state.partnerState?.pendingCandidateSeat
            ShelemPhase.WIDOW_DISCARD,
            ShelemPhase.SOLO_TRUMP,
            ShelemPhase.PLAYING,
            -> state.currentSeat
            ShelemPhase.HAND_SCORING,
            ShelemPhase.MATCH_OVER,
            -> null
        } ?: return null
        val player = state.playerAt(seat) ?: return null
        return seat.takeIf { player.isBot }
    }

    // ------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------

    fun persistActiveMatchOnBackground() {
        val state = _uiState.value.matchState ?: return
        if (state.mode == ShelemPlayMode.PASS_AND_PLAY) {
            syncLocalPersistence(state, immediate = true)
        }
    }

    fun resumeSavedLocalMatch(): Boolean {
        val record = matchStore.loadLocalMatch(GameCatalog.SHELEM_ID) ?: return false
        val decoded = ShelemStateCodec.decodeJson(record.stateJson)
            ?.let(ShelemEngine::migrateLegacyTrumpPhase)
            ?: run {
                matchStore.clearLocalMatch(GameCatalog.SHELEM_ID)
                _uiState.update { it.copy(savedLocalMatch = null) }
                return false
            }
        if (decoded.phase == ShelemPhase.MATCH_OVER || decoded.mode != ShelemPlayMode.PASS_AND_PLAY) {
            matchStore.clearLocalMatch(GameCatalog.SHELEM_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        val savedSeat = record.summary.viewingPlayerId?.let { savedId ->
            decoded.players.firstOrNull { it.id == savedId && !it.isBot }?.seat
        }
        val localSeat = decoded.players.firstOrNull { it.id == _uiState.value.localPlayerId }?.seat
            ?: savedSeat
            ?: decoded.players.firstOrNull { !it.isBot }?.seat
            ?: 0
        val humanCount = decoded.players.count { !it.isBot }
        val currentHuman = decoded.playerAt(decoded.currentSeat)?.isBot == false
        val showSeat = if (currentHuman) decoded.currentSeat else localSeat
        val curtain = if (humanCount > 1 && currentHuman) decoded.currentSeat else null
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
                botThinking = decoded.playerAt(decoded.currentSeat)?.isBot == true,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                savedLocalMatch = record.summary,
                selectedPlayerCount = decoded.rules.playerCount,
                selectedDeckVariant = decoded.rules.deckVariant,
                selectedTargetScore = decoded.rules.targetScore,
                rules = decoded.rules,
                passAndPlaySeats = decoded.players.map { player ->
                    ShelemSeatDraft(
                        id = player.id,
                        name = player.name,
                        avatarId = player.avatarId,
                        isBot = player.isBot,
                        difficulty = player.difficulty,
                    )
                },
            )
        }
        scheduleBotsIfNeeded()
        return true
    }

    fun discardSavedLocalMatch() {
        matchStore.clearLocalMatch(GameCatalog.SHELEM_ID)
        _uiState.update { it.copy(savedLocalMatch = null) }
    }

    private var localPersistJob: kotlinx.coroutines.Job? = null

    private fun syncLocalPersistence(state: ShelemMatchState, immediate: Boolean = false) {
        if (state.mode != ShelemPlayMode.PASS_AND_PLAY) return
        if (state.phase == ShelemPhase.MATCH_OVER) {
            localPersistJob?.cancel()
            localPersistJob = null
            matchStore.clearLocalMatch(GameCatalog.SHELEM_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return
        }
        val viewingSeat = _uiState.value.viewingSeat
        if (immediate) {
            localPersistJob?.cancel()
            val summary = buildSummary(state, viewingSeat)
            val record = SavedLocalMatchRecord(
                summary = summary,
                stateJson = ShelemStateCodec.encodeJson(state),
            )
            runCatching { matchStore.saveLocalMatch(record) }
            _uiState.update { it.copy(savedLocalMatch = summary) }
            return
        }
        val needsInitialSummary = _uiState.value.savedLocalMatch?.sessionId != state.sessionId
        val initialSummary = if (needsInitialSummary) buildSummary(state, viewingSeat) else null
        if (initialSummary != null) {
            _uiState.update { it.copy(savedLocalMatch = initialSummary) }
        }
        localPersistJob?.cancel()
        localPersistJob = viewModelScope.launch(Dispatchers.IO) {
            val summary = initialSummary ?: buildSummary(state, viewingSeat)
            val record = SavedLocalMatchRecord(
                summary = summary,
                stateJson = ShelemStateCodec.encodeJson(state),
            )
            runCatching { matchStore.saveLocalMatch(record) }
        }
    }

    private fun buildSummary(
        state: ShelemMatchState,
        viewing: Int? = _uiState.value.viewingSeat,
    ): SavedLocalMatchSummary {
        val phaseEn = state.phase.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
        val phaseFa = ShelemStringBundle(true).phaseLabel(state.phase)
        val individual = state.usesIndividualScores()
        val scoreEn = if (individual) {
            "leader ${state.seatScores.maxOrNull() ?: 0}"
        } else {
            "${state.teamScores.getOrElse(0) { 0 }}–${state.teamScores.getOrElse(1) { 0 }}"
        }
        val scoreFa = if (individual) {
            "صدر ${ShelemStringBundle(true).digits(state.seatScores.maxOrNull() ?: 0)}"
        } else {
            "${ShelemStringBundle(true).digits(state.teamScores.getOrElse(0) { 0 })}–${ShelemStringBundle(true).digits(state.teamScores.getOrElse(1) { 0 })}"
        }
        return SavedLocalMatchSummary(
            gameId = GameCatalog.SHELEM_ID,
            sessionId = state.sessionId,
            playMode = state.mode.name,
            viewingPlayerId = state.playerAt(viewing)?.id,
            playerNames = state.players.map { it.name },
            playerCount = state.players.size,
            progressEn = "Hand ${state.roundNumber} · $phaseEn · $scoreEn",
            progressFa = "دست ${ShelemStringBundle(true).digits(state.roundNumber)} · $phaseFa · $scoreFa",
            savedAtEpochMs = System.currentTimeMillis(),
        )
    }

    // ------------------------------------------------------------------
    // Online
    // ------------------------------------------------------------------

    fun syncOnlineRoom(room: OnlineRoomSummary?) {
        val activeMatch = _uiState.value.matchState
        if (activeMatch != null && activeMatch.mode != ShelemPlayMode.ONLINE) {
            // A local/nearby match owns the table; never let a stale online
            // room snapshot or action feed overwrite it.
            return
        }
        val uid = currentUid()
        if (room == null || room.gameId != GameCatalog.SHELEM_ID) {
            if (_uiState.value.activeOnlineRoomCode != null) {
                onlineActionsJob?.cancel()
                onlineActionsJob = null
                processedOnlineActionIds.clear()
                latestOnlineRoom = null
                _uiState.update {
                    it.copy(
                        activeOnlineRoomCode = null,
                        activeOnlineHostUid = null,
                        matchState = if (it.matchState?.mode == ShelemPlayMode.ONLINE) null else it.matchState,
                        viewingSeat = if (it.matchState?.mode == ShelemPlayMode.ONLINE) null else it.viewingSeat,
                        privacyCurtainSeat = null,
                    )
                }
            }
            return
        }
        latestOnlineRoom = room
        _uiState.update {
            it.copy(
                activeOnlineRoomCode = room.roomCode,
                activeOnlineHostUid = room.hostUid,
            )
        }
        if (room.status == "LOBBY") {
            val optimistic = _uiState.value.matchState
            // The host can start before the first IN_PROGRESS snapshot lands;
            // never wipe the optimistic match for the same room.
            if (optimistic?.mode == ShelemPlayMode.ONLINE &&
                optimistic.sessionId == room.roomCode
            ) {
                return
            }
            _uiState.update {
                it.copy(
                    matchState = if (it.matchState?.mode == ShelemPlayMode.ONLINE) null else it.matchState,
                    viewingSeat = if (it.matchState?.mode == ShelemPlayMode.ONLINE) null else it.viewingSeat,
                    privacyCurtainSeat = null,
                )
            }
            return
        }
        if (activeOnlineRoster.isEmpty() || _uiState.value.matchState == null) {
            activeOnlineRoster = room.roster
        }
        val decoded = ShelemStateCodec.decodeBoardMap(room.rawBoardState) ?: return
        val current = _uiState.value.matchState
        if (current != null &&
            current.sessionId == decoded.sessionId &&
            decoded.revision <= current.revision
        ) {
            ensureOnlineHostRuntime(room, uid)
            return
        }
        val viewingSeat = decoded.players.firstOrNull {
            it.id == uid || it.id == _uiState.value.localPlayerId
        }?.seat
        val freshDeal = isNewDealSnapshot(current, decoded)
        val trickJustCompleted = isTrickCompletionTransition(current, decoded)
        val syncedFelt = ShelemCosmetics.tableTheme(decoded.rules.tableFeltId)
        _uiState.update {
            it.copy(
                matchState = decoded,
                tableTheme = syncedFelt,
                viewingSeat = viewingSeat,
                privacyCurtainSeat = null,
                botThinking = !trickJustCompleted && decoded.playerAt(decoded.currentSeat)?.isBot == true,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        // A guest joining during BIDDING (or a guest whose host opened the
        // next hand / redealt) gets exactly one block deal for the snapshot
        // it just received. Mid-hand snapshots never emit.
        if (freshDeal) emitDealEvent(decoded)
        latestOnlineStateRevision = decoded.revision
        ensureOnlineHostRuntime(room, uid)
        if (decoded.phase == ShelemPhase.MATCH_OVER) emitCompletion(decoded)
        if (trickJustCompleted) {
            startTrickHoldAndSweep(decoded)
        } else {
            scheduleBotsIfNeeded()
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
                if (state != null && (state.mode != ShelemPlayMode.ONLINE || state.phase == ShelemPhase.MATCH_OVER)) break
                firestoreRepo.submitRawRoomAction(
                    room = activeRoom,
                    actionType = "SHELEM_HEARTBEAT",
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
                if (state.mode != ShelemPlayMode.ONLINE || state.phase == ShelemPhase.MATCH_OVER) break
                val now = System.currentTimeMillis()
                var updated = state
                for (player in state.players) {
                    if (player.isBot || player.id == room.hostUid || player.disconnectedAtEpochMs != null) continue
                    val lastSeen = onlineMemberLastSeenMs[player.id]
                    if (lastSeen != null && (now - lastSeen) >= 35_000L) {
                        updated = ShelemDisconnectSupport.markPlayerDisconnected(updated, player.id, now)
                    }
                }
                updated = ShelemDisconnectSupport.processExpiredDisconnects(updated, now)
                if (updated.revision != state.revision) {
                    _uiState.update {
                        it.copy(
                            matchState = updated,
                            botThinking = updated.playerAt(updated.currentSeat)?.isBot == true,
                        )
                    }
                    latestOnlineStateRevision = updated.revision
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
                actionType = "SHELEM_RECLAIM_SEAT",
                payloadMap = mapOf("ts" to System.currentTimeMillis()),
            )
        }
    }

    fun startOnlineMatchAsHost(
        room: OnlineRoomSummary,
        overrideSeats: List<LobbySeat>? = null,
    ) {
        val uid = currentUid() ?: run {
            postError("Sign in to start an online table.", "برای شروع میز آنلاین وارد شوید.")
            return
        }
        if (room.hostUid != uid || room.gameId != GameCatalog.SHELEM_ID || room.status != "LOBBY") return
        if (!isStartingOnlineMatch.compareAndSet(false, true)) return
        val baseSeats = (overrideSeats ?: room.roster).ifEmpty { room.roster }
        val seats = padOnlineSeats(baseSeats, uid, _uiState.value.localDisplayName, _uiState.value.localAvatarId)
        if (seats.size !in 3..5) {
            postError("Shelem needs 3 to 5 seats.", "شلم به ۳ تا ۵ صندلی نیاز دارد.")
            isStartingOnlineMatch.set(false)
            return
        }
        val count = ShelemPlayerCount.fromSeats(seats.size)
        val rules = rulesFor(count, _uiState.value.selectedDeckVariant, _uiState.value.selectedTargetScore)
        val drafts = seats.map { seat ->
            ShelemSeatDraft(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                difficulty = difficultyFromString(seat.botDifficulty),
            )
        }
        val state = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(rules = rules, seats = drafts, mode = ShelemPlayMode.ONLINE),
            sessionId = room.roomCode,
            random = Random.Default,
        )
        latestOnlineRoom = room
        activeOnlineRoster = seats
        latestOnlineStateRevision = state.revision
        onlineMemberLastSeenMs.clear()
        val nowMs = System.currentTimeMillis()
        state.players.filter { !it.isBot && it.id != uid }.forEach { onlineMemberLastSeenMs[it.id] = nowMs }
        _uiState.update {
            it.copy(
                matchState = state,
                viewingSeat = state.players.firstOrNull { p -> p.id == uid }?.seat ?: 0,
                privacyCurtainSeat = null,
                activeOnlineRoomCode = room.roomCode,
                activeOnlineHostUid = room.hostUid,
                selectedPlayerCount = count,
                rules = rules,
                lastErrorEn = null,
                lastErrorFa = null,
            )
        }
        emitDealEvent(state)
        viewModelScope.launch {
            try {
                val memberUids = room.memberUids.ifEmpty { state.players.filter { !it.isBot }.map { it.id } }
                firestoreRepo.publishHostRawBoardState(
                    roomCode = room.roomCode,
                    status = "IN_PROGRESS",
                    turnNumber = state.roundNumber,
                    phase = state.phase.name,
                    revision = state.revision,
                    boardMap = ShelemStateCodec.encodeBoardMap(state),
                    updatedRoster = seats,
                    gameId = GameCatalog.SHELEM_ID,
                    privateSeatPayloads = ShelemStateCodec.encodePrivateSeatPayloads(state, memberUids, room.hostUid),
                ).onFailure { err ->
                    postError(err.message ?: "Could not publish the online table.", "انتشار میز آنلاین ممکن نشد.")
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

    private fun startHostOnlineActionObserver(roomCode: String) {
        val repo = firestoreRepo
        onlineActionsJob?.cancel()
        onlineActionsJob = viewModelScope.launch {
            repo.observeRoomActions(roomCode)
                .catch { error ->
                    if (error is kotlinx.coroutines.CancellationException) throw error
                    postError(error.message ?: "Lost the online action feed.", "اتصال به جریان حرکات آنلاین قطع شد.")
                }
                .collect { envelopes ->
                    processOnlineActions(roomCode, envelopes)
                }
        }
    }

    private suspend fun processOnlineActions(
        roomCode: String,
        envelopes: List<com.example.core.multiplayer.firebase.OnlineActionEnvelope>,
    ) {
        val activeMatch = _uiState.value.matchState ?: return
        if (activeMatch.mode != ShelemPlayMode.ONLINE) return
        if (latestOnlineRoom?.roomCode != roomCode) return
        val pending = envelopes.filter { !it.processed && it.actionId !in processedOnlineActionIds }
        if (pending.isEmpty()) return
        var latest = activeMatch
        var changed = false
        val nowMs = System.currentTimeMillis()
        for (envelope in pending) {
            processedOnlineActionIds.add(envelope.actionId)
            when (envelope.action.actionType) {
                "SHELEM_HEARTBEAT", "SHELEM_RECLAIM_SEAT" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val restored = ShelemDisconnectSupport.reclaimSeatFromBot(latest, envelope.senderUid, nowMs)
                    if (restored.revision != latest.revision) {
                        latest = restored
                        changed = true
                    }
                    firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
                    continue
                }
                "SHELEM_DISCONNECT" -> {
                    onlineMemberLastSeenMs.remove(envelope.senderUid)
                    val marked = ShelemDisconnectSupport.markPlayerDisconnected(latest, envelope.senderUid, nowMs)
                    if (marked.revision != latest.revision) {
                        latest = marked
                        changed = true
                    }
                    firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
                    continue
                }
                "SHELEM_ACTION" -> {
                    onlineMemberLastSeenMs[envelope.senderUid] = nowMs
                    val restored = ShelemDisconnectSupport.markPlayerReconnected(latest, envelope.senderUid, nowMs)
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
            val payload = (envelope.rawPayload["action"] as? Map<*, *>)
                ?.entries
                ?.mapNotNull { (key, value) -> (key as? String)?.let { it to value } }
                ?.toMap()
            val rawAction = payload?.let(ShelemStateCodec::decodeAction) ?: run {
                firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
                continue
            }
            if (rawAction is ShelemAction.NextHand || rawAction is ShelemAction.Redeal) {
                firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
                continue
            }
            val senderSeat = latest.players.firstOrNull { it.id == envelope.senderUid }?.seat
            val action = when (rawAction) {
                is ShelemAction.Bid -> senderSeat?.let { ShelemAction.Bid(it, rawAction.amount) }
                is ShelemAction.Pass -> senderSeat?.let { ShelemAction.Pass(it) }
                is ShelemAction.ProposePartner -> senderSeat?.let {
                    ShelemAction.ProposePartner(it, rawAction.candidateSeat)
                }
                is ShelemAction.RespondPartner -> senderSeat?.let {
                    ShelemAction.RespondPartner(it, rawAction.accept)
                }
                is ShelemAction.GoSolo -> senderSeat?.let { ShelemAction.GoSolo(it) }
                is ShelemAction.DiscardWidow -> senderSeat?.let {
                    ShelemAction.DiscardWidow(it, rawAction.cardIds)
                }
                is ShelemAction.DeclareTrump -> senderSeat?.let {
                    ShelemAction.DeclareTrump(it, rawAction.suit)
                }
                is ShelemAction.PlayCard -> senderSeat?.let {
                    ShelemAction.PlayCard(it, rawAction.cardId)
                }
                is ShelemAction.NextHand,
                is ShelemAction.Redeal,
                -> null
            }
            if (action != null) {
                val result = ShelemEngine.reduce(latest, action, random = Random(System.nanoTime()))
                if (result.accepted) {
                    latest = result.state
                    changed = true
                }
            }
            firestoreRepo.markActionProcessed(roomCode, envelope.actionId)
        }
        if (!changed) return
        val trickJustCompleted = isTrickCompletionTransition(activeMatch, latest)
        val (view, curtain) = resolveViewAfterAction(_uiState.value, latest)
        _uiState.update {
            it.copy(
                matchState = latest,
                viewingSeat = view,
                privacyCurtainSeat = curtain,
                botThinking = !trickJustCompleted && latest.playerAt(latest.currentSeat)?.isBot == true,
            )
        }
        latestOnlineStateRevision = latest.revision
        publishOnlineState(latest, roomCode)
        if (latest.phase == ShelemPhase.MATCH_OVER) emitCompletion(latest)
        if (trickJustCompleted) {
            startTrickHoldAndSweep(latest)
        } else if (latest.phase != ShelemPhase.MATCH_OVER) {
            scheduleBotsIfNeeded()
        }
    }

    private fun publishOnlineState(state: ShelemMatchState, roomCode: String) {
        val room = latestOnlineRoom ?: return
        val finished = state.phase == ShelemPhase.MATCH_OVER
        val memberUids = room.memberUids.ifEmpty {
            state.players.filter { !it.isBot || it.replacedByBotFromHuman }.map { it.id }
        }
        val winnerUids = if (finished) {
            if (state.usesIndividualScores()) {
                state.winnerSeat?.let { seat -> state.playerAt(seat)?.id }
                    ?.takeIf { it in memberUids }
                    ?.let(::listOf)
                    .orEmpty()
            } else {
                state.players
                    .filter { it.teamId == state.winnerTeam && it.id in memberUids }
                    .map { it.id }
            }
        } else {
            null
        }
        viewModelScope.launch {
            firestoreRepo.publishHostRawBoardState(
                roomCode = roomCode,
                status = if (finished) "FINISHED" else "IN_PROGRESS",
                turnNumber = state.roundNumber,
                phase = state.phase.name,
                revision = state.revision,
                boardMap = ShelemStateCodec.encodeBoardMap(state),
                updatedRoster = activeOnlineRoster.ifEmpty { room.roster },
                gameId = GameCatalog.SHELEM_ID,
                privateSeatPayloads = ShelemStateCodec.encodePrivateSeatPayloads(state, memberUids, room.hostUid),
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
                postError(err.message ?: "Could not publish the table state.", "انتشار وضعیت میز ممکن نشد.")
            }
        }
    }

    // ------------------------------------------------------------------
    // Nearby
    // ------------------------------------------------------------------

    fun hostNearbyTable() {
        val ui = _uiState.value
        nearbyEndpointToPlayerId.clear()
        _uiState.update { it.copy(nearbyRoster = emptyList()) }
        nearbyManager.startHosting(
            hostDisplayName = ui.localDisplayName,
            playerId = ui.localPlayerId.ifBlank { "shelem_host" },
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.SHELEM_ID,
            onlineUid = currentUid(),
        )
    }

    fun scanNearbyTables() {
        val ui = _uiState.value
        nearbyManager.startScanning(
            guestDisplayName = ui.localDisplayName,
            playerId = ui.localPlayerId.ifBlank { "shelem_guest" },
            avatarId = ui.localAvatarId,
            gameId = GameCatalog.SHELEM_ID,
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

    fun addNearbyBotSeat() {
        val current = _uiState.value
        if (current.nearbyRoster.size >= 5) return
        val botIndex = current.nearbyRoster.count { it.isBot } + 1
        val bot = LobbySeat(
            id = "shelem_bot_${UUID.randomUUID().toString().take(6)}",
            name = ShelemBotNames.forSlot(botIndex, isPersian = isPersianLanguage),
            colorIndex = current.nearbyRoster.size % 5,
            ready = true,
            isBot = true,
            botDifficulty = ShelemDifficulty.MEDIUM.name,
        )
        val roster = current.nearbyRoster + bot
        _uiState.update { it.copy(nearbyRoster = roster) }
        nearbyManager.broadcastRoster(
            roster = roster,
            voiceChatEnabled = current.nearbyVoiceChatEnabled,
        )
    }

    fun removeNearbyBotSeat() {
        val current = _uiState.value
        val lastBot = current.nearbyRoster.lastOrNull { it.isBot } ?: return
        val roster = current.nearbyRoster.filterNot { it.id == lastBot.id }
        _uiState.update { it.copy(nearbyRoster = roster) }
        nearbyManager.broadcastRoster(
            roster = roster,
            voiceChatEnabled = current.nearbyVoiceChatEnabled,
        )
    }

    fun startNearbyMatchAsHost() {
        val current = _uiState.value
        if (nearbyState.value.role != NearbyRole.HOST) return
        val hostId = current.localPlayerId.ifBlank { "shelem_host" }
        val hostSeat = LobbySeat(
            id = hostId,
            name = current.localDisplayName,
            colorIndex = 0,
            ready = true,
            host = true,
            avatarId = current.localAvatarId,
        )
        val roster = buildList {
            add(hostSeat)
            current.nearbyRoster
                .filterNot { it.id == hostSeat.id }
                .forEach(::add)
        }.let { seats ->
            if (seats.size >= 3) seats.take(5) else {
                buildList {
                    addAll(seats)
                    while (size < 3) {
                        add(
                            LobbySeat(
                                id = "shelem_bot_${UUID.randomUUID().toString().take(6)}",
                                name = ShelemBotNames.forSlot(size, isPersian = isPersianLanguage),
                                colorIndex = size % 5,
                                ready = true,
                                isBot = true,
                                botDifficulty = ShelemDifficulty.MEDIUM.name,
                            ),
                        )
                    }
                }
            }
        }
        val count = ShelemPlayerCount.fromSeats(roster.size)
        val rules = rulesFor(count, current.selectedDeckVariant, current.selectedTargetScore)
        val drafts = roster.map { seat ->
            ShelemSeatDraft(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                difficulty = difficultyFromString(seat.botDifficulty),
            )
        }
        val state = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(rules = rules, seats = drafts, mode = ShelemPlayMode.NEARBY),
            sessionId = "shelem_nearby_${UUID.randomUUID().toString().take(8)}",
            random = Random.Default,
        )
        detachOnlineRuntime()
        _uiState.update {
            it.copy(
                matchState = state,
                viewingSeat = state.players.firstOrNull { p -> p.id == hostId }?.seat ?: 0,
                privacyCurtainSeat = null,
                activeOnlineRoomCode = null,
                activeOnlineHostUid = null,
                nearbyRoster = roster,
                selectedPlayerCount = count,
                rules = rules,
                botThinking = state.playerAt(state.currentSeat)?.isBot == true,
            )
        }
        emitDealEvent(state)
        nearbyManager.lockMatchSeats(
            allowedHumanPlayerIds = state.players.filterNot { it.isBot }.map { it.id }.toSet(),
            botPlayerIds = state.players.filter { it.isBot }.map { it.id }.toSet(),
        )
        nearbyManager.updateHostMatchStatus(true)
        sendNearbyStateToAll(state)
        nearbyManager.broadcastRoster(
            roster = roster,
            voiceChatEnabled = current.nearbyVoiceChatEnabled,
        )
        playSfx(BoardSfx.MILESTONE_FANFARE)
        scheduleBotsIfNeeded()
    }

    private fun observeNearbyPackets() {
        viewModelScope.launch {
            nearbyManager.incomingPackets.collect { (endpointId, packet) ->
                if (packet.gameId != GameCatalog.SHELEM_ID) return@collect
                when (packet.type) {
                    "HELLO" -> handleNearbyHello(endpointId, packet)
                    "SEAT_ASSIGNED" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        val assigned = packet.assignedPlayerId?.takeIf { it.isNotBlank() } ?: return@collect
                        nearbyEndpointToPlayerId[endpointId] = assigned
                        _uiState.update { current ->
                            val match = current.matchState
                            current.copy(
                                localPlayerId = assigned,
                                viewingSeat = match?.players?.firstOrNull { it.id == assigned }?.seat
                                    ?: current.viewingSeat,
                            )
                        }
                    }
                    "JOIN_REJECTED" -> {
                        if (nearbyState.value.role != NearbyRole.GUEST || endpointId != nearbyState.value.hostEndpointId) return@collect
                        postError(
                            packet.noticeMessage ?: "The nearby table is already in progress.",
                            "میز نزدیک در حال بازی است.",
                        )
                        stopNearbySession()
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
                        val json = packet.stateJson ?: packet.marsStateJson ?: return@collect
                        val remote = ShelemStateCodec.decodeJson(json) ?: return@collect
                        val previous = _uiState.value.matchState
                        if (previous != null &&
                            previous.sessionId == remote.sessionId &&
                            remote.revision <= previous.revision
                        ) {
                            return@collect
                        }
                        val localId = _uiState.value.localPlayerId
                        val view = remote.players.firstOrNull { it.id == localId }?.seat
                        val freshDeal = isNewDealSnapshot(previous, remote)
                        val trickJustCompleted = isTrickCompletionTransition(previous, remote)
                        val syncedFelt = ShelemCosmetics.tableTheme(remote.rules.tableFeltId)
                        _uiState.update {
                            it.copy(
                                matchState = remote,
                                tableTheme = syncedFelt,
                                viewingSeat = view,
                                privacyCurtainSeat = null,
                                botThinking = !trickJustCompleted && remote.playerAt(remote.currentSeat)?.isBot == true,
                            )
                        }
                        if (freshDeal) emitDealEvent(remote)
                        if (remote.phase == ShelemPhase.MATCH_OVER) emitCompletion(remote)
                        if (trickJustCompleted) {
                            startTrickHoldAndSweep(remote)
                        }
                    }
                    "PLAYER_ACTION" -> {
                        if (nearbyState.value.role != NearbyRole.HOST) return@collect
                        val raw = packet.actionJson ?: return@collect
                        val decoded = ShelemStateCodec.decodeActionJson(raw) ?: return@collect
                        val current = _uiState.value.matchState ?: return@collect
                        val senderId = nearbyEndpointToPlayerId[endpointId]
                            ?: nearbyManager.authenticatedPlayerIdForEndpoint(endpointId)
                            ?: return@collect
                        val senderSeat = current.players.firstOrNull { it.id == senderId }?.seat
                            ?: return@collect
                        val action = bindSeat(decoded, senderSeat) ?: return@collect
                        applyAuthoritativeAction(action, broadcastNearby = true)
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
                        if (roster.size != current.nearbyRoster.size) {
                            _uiState.update { it.copy(nearbyRoster = roster) }
                            nearbyManager.broadcastRoster(
                                roster = roster,
                                voiceChatEnabled = current.nearbyVoiceChatEnabled,
                            )
                        }
                    }
                    return@collect
                }
                if (state.mode != ShelemPlayMode.NEARBY) return@collect
                if (nearbyState.value.role == NearbyRole.HOST) {
                    val player = state.players.firstOrNull { it.id == playerId } ?: return@collect
                    if (player.isBot) return@collect
                    val now = System.currentTimeMillis()
                    val marked = ShelemDisconnectSupport.markPlayerDisconnected(state, player.id, now)
                    _uiState.update {
                        it.copy(
                            matchState = marked,
                            bannerEn = "${player.name} disconnected. 90s to reconnect before Smart Bot takeover.",
                            bannerFa = "${player.name} قطع شد. ۹۰ ثانیه فرصت بازگشت پیش از جایگزینی ربات هوشمند.",
                        )
                    }
                    sendNearbyStateToAll(marked)
                    scheduleDisconnectGraceExpiry()
                } else if (nearbyState.value.role == NearbyRole.GUEST) {
                    maybeAutoReconnectNearby()
                }
            }
        }
        viewModelScope.launch {
            nearbyManager.disconnectedEndpoints.collect { endpointId ->
                nearbyEndpointToPlayerId.remove(endpointId)
                if (nearbyState.value.role == NearbyRole.GUEST &&
                    _uiState.value.matchState?.mode == ShelemPlayMode.NEARBY
                ) {
                    maybeAutoReconnectNearby()
                }
            }
        }
    }

    private fun maybeAutoReconnectNearby() {
        val now = System.currentTimeMillis()
        if (now - lastNearbyReconnectAttemptMs < 4_000L) return
        lastNearbyReconnectAttemptMs = now
        viewModelScope.launch {
            delay(1_200L)
            reconnectToNearbyMatch()
        }
    }

    fun reconnectToNearbyMatch() {
        val state = _uiState.value.matchState ?: return
        if (state.mode != ShelemPlayMode.NEARBY || nearbyState.value.role != NearbyRole.GUEST) return
        val playerId = _uiState.value.localPlayerId.ifBlank { "shelem_guest" }
        nearbyManager.startQuickReconnect(
            guestDisplayName = _uiState.value.localDisplayName,
            playerId = playerId,
            avatarId = _uiState.value.localAvatarId,
            gameId = GameCatalog.SHELEM_ID,
            onlineUid = currentUid(),
        )
    }

    private fun handleNearbyHello(endpointId: String, packet: com.example.core.multiplayer.nearby.NearbyWirePacket) {
        if (nearbyState.value.role != NearbyRole.HOST) return
        val playerId = packet.senderPlayerId?.takeIf { it.isNotBlank() } ?: endpointId
        val name = packet.senderName?.ifBlank { "Player" } ?: "Player"
        val avatar = packet.senderAvatarId ?: 0
        nearbyEndpointToPlayerId.entries.removeAll { it.value == playerId && it.key != endpointId }
        nearbyEndpointToPlayerId[endpointId] = playerId
        nearbyManager.replacePlayerEndpoint(playerId, endpointId)

        val active = _uiState.value.matchState
        if (active != null && active.phase != ShelemPhase.MATCH_OVER) {
            val existing = active.players.firstOrNull { it.id == playerId }
            if (existing != null) {
                val reclaimed = if (existing.isBot || existing.disconnectedAtEpochMs != null) {
                    ShelemDisconnectSupport.reclaimSeatFromBot(active, existing.id)
                } else {
                    active
                }
                if (reclaimed.revision != active.revision) {
                    _uiState.update {
                        it.copy(
                            matchState = reclaimed,
                            botThinking = reclaimed.playerAt(reclaimed.currentSeat)?.isBot == true,
                            bannerEn = "${existing.name} reconnected and reclaimed their seat.",
                            bannerFa = "${existing.name} دوباره متصل شد و به صندلی خود بازگشت.",
                        )
                    }
                    sendNearbyStateToAll(reclaimed)
                    scheduleBotsIfNeeded()
                }
                nearbyManager.sendGameStateJsonToEndpoint(
                    endpointId = endpointId,
                    gameId = GameCatalog.SHELEM_ID,
                    stateJson = ShelemStateCodec.encodeRedactedJson(
                        reclaimed,
                        reclaimed.players.firstOrNull { it.id == playerId }?.seat,
                    ),
                    voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
                )
            } else {
                nearbyManager.sendJoinRejected(
                    endpointId = endpointId,
                    gameId = GameCatalog.SHELEM_ID,
                    message = "This Shelem table is already in progress.",
                )
                nearbyManager.disconnectEndpoint(endpointId)
            }
            return
        }

        val existing = _uiState.value.nearbyRoster
        val candidate = LobbySeat(
            id = playerId,
            name = name,
            colorIndex = existing.size % 5,
            ready = true,
            host = false,
            avatarId = avatar,
            isBot = false,
            onlineUid = packet.senderOnlineUid,
        )
        val roster = (existing.filterNot { it.id == playerId } + candidate)
            .take(5)
        _uiState.update { it.copy(nearbyRoster = roster) }
        nearbyManager.broadcastRoster(
            roster = roster,
            voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
        )
        nearbyManager.sendSeatAssigned(endpointId, GameCatalog.SHELEM_ID, playerId)
        _uiState.value.matchState?.let { match ->
            nearbyManager.sendGameStateJsonToEndpoint(
                endpointId = endpointId,
                gameId = GameCatalog.SHELEM_ID,
                stateJson = ShelemStateCodec.encodeRedactedJson(
                    match,
                    match.players.firstOrNull { it.id == playerId }?.seat,
                ),
                voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
            )
        }
    }

    private fun sendNearbyStateToAll(state: ShelemMatchState) {
        val voice = _uiState.value.nearbyVoiceChatEnabled
        nearbyState.value.connectedEndpoints.keys.forEach { endpointId ->
            val playerId = nearbyEndpointToPlayerId[endpointId]
            val seat = state.players.firstOrNull { it.id == playerId }?.seat
            nearbyManager.sendGameStateJsonToEndpoint(
                endpointId = endpointId,
                gameId = GameCatalog.SHELEM_ID,
                stateJson = ShelemStateCodec.encodeRedactedJson(state, seat),
                voiceChatEnabled = voice,
            )
        }
    }

    private fun bindSeat(action: ShelemAction, seat: Int): ShelemAction? = when (action) {
        is ShelemAction.Bid -> ShelemAction.Bid(seat, action.amount)
        is ShelemAction.Pass -> ShelemAction.Pass(seat)
        is ShelemAction.ProposePartner -> ShelemAction.ProposePartner(seat, action.candidateSeat)
        is ShelemAction.RespondPartner -> ShelemAction.RespondPartner(seat, action.accept)
        is ShelemAction.GoSolo -> ShelemAction.GoSolo(seat)
        is ShelemAction.DiscardWidow -> ShelemAction.DiscardWidow(seat, action.cardIds)
        is ShelemAction.DeclareTrump -> ShelemAction.DeclareTrump(seat, action.suit)
        is ShelemAction.PlayCard -> ShelemAction.PlayCard(seat, action.cardId)
        ShelemAction.NextHand,
        ShelemAction.Redeal,
        -> null
    }

    // ------------------------------------------------------------------
    // Completion / helpers
    // ------------------------------------------------------------------

    private fun emitCompletion(state: ShelemMatchState) {
        if (!completionEmittedSessions.add(state.sessionId)) return
        if (state.winnerTeam == null && state.winnerSeat == null) return
        val localPlayer = state.players.firstOrNull {
            it.id == _uiState.value.localPlayerId || it.id == currentUid()
        }
        val localSeat = localPlayer?.seat
        val individual = state.usesIndividualScores()
        val beyond = if (individual && localSeat != null) {
            state.seatScores.count { it > state.seatScore(localSeat) }
        } else {
            val localTeam = localPlayer?.teamId ?: 0
            if (localTeam == state.winnerTeam) 0 else 1
        }
        val won = if (individual) {
            localSeat != null && state.winnerSeat == localSeat
        } else {
            localPlayer != null && localPlayer.teamId == state.winnerTeam
        }
        val winnerName = state.winnerSeat?.let { state.playerAt(it)?.name }
            ?: state.winnerTeam?.let { team -> state.players.firstOrNull { it.teamId == team }?.name }
            ?: ""
        val finalScore = if (individual && localSeat != null) {
            state.seatScore(localSeat)
        } else {
            state.teamScore(localPlayer?.teamId ?: 0)
        }
        _matchCompletions.tryEmit(
            ShelemMatchCompletion(
                sessionId = state.sessionId,
                mode = state.mode,
                localPlayerId = localPlayer?.id.orEmpty(),
                localPlayerName = localPlayer?.name ?: _uiState.value.localDisplayName,
                winnerName = winnerName,
                localRank = beyond + 1,
                playerCount = state.players.size,
                wonMatch = won,
                finalScore = finalScore,
                madeGrandSlam = state.sessionId in grandSlamSessions,
                forcedDoubleNegative = state.sessionId in doubleNegDefenderSessions,
                onlineRoomCode = state.sessionId.takeIf { state.mode == ShelemPlayMode.ONLINE },
            ),
        )
        _missionEvents.tryEmit(
            MissionEvent.MatchFinished(
                gameId = GameCatalog.SHELEM_ID,
                won = won,
                completedMonopolies = 0,
            ),
        )
        if (state.mode == ShelemPlayMode.PASS_AND_PLAY) {
            matchStore.clearLocalMatch(GameCatalog.SHELEM_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
        }
    }

    private fun trackRoundMilestones(state: ShelemMatchState) {
        val summary = state.lastRoundSummary ?: return
        val localPlayer = state.players.firstOrNull {
            it.id == _uiState.value.localPlayerId || it.id == currentUid()
        } ?: return
        val localSeat = localPlayer.seat
        val onDeclaringSide = localSeat == summary.declarerSeat ||
            (!summary.solo && summary.partnerSeat == localSeat) ||
            (state.rules.playerCount == ShelemPlayerCount.FOUR && localPlayer.teamId == summary.declaringTeam)
        if (onDeclaringSide && summary.slam && summary.contractMade) {
            grandSlamSessions.add(state.sessionId)
        }
        if (onDeclaringSide && summary.contractMade) {
            val contractKey = "${state.sessionId}_r${summary.roundNumber}"
            if (recordedContractMissionKeys.add(contractKey)) {
                _missionEvents.tryEmit(MissionEvent.ShelemContractFulfilled(count = 1))
            }
        }
        if (!onDeclaringSide && summary.doubleNegative) {
            doubleNegDefenderSessions.add(state.sessionId)
        }
    }

    private fun scheduleDisconnectGraceExpiry() {
        disconnectGraceJob?.cancel()
        disconnectGraceJob = viewModelScope.launch {
            delay(ShelemDisconnectSupport.RECONNECT_GRACE_MS + 250L)
            val current = _uiState.value.matchState ?: return@launch
            if (current.mode != ShelemPlayMode.NEARBY || nearbyState.value.role != NearbyRole.HOST) return@launch
            val updated = ShelemDisconnectSupport.processExpiredDisconnects(current)
            if (updated.revision != current.revision) {
                _uiState.update {
                    it.copy(
                        matchState = updated,
                        botThinking = updated.playerAt(updated.currentSeat)?.isBot == true,
                    )
                }
                sendNearbyStateToAll(updated)
                if (updated.phase != ShelemPhase.MATCH_OVER) scheduleBotsIfNeeded()
            }
        }
    }

    private fun isTrickCompletionTransition(
        previous: ShelemMatchState?,
        next: ShelemMatchState,
    ): Boolean {
        if (previous == null) return false
        if (previous.sessionId != next.sessionId || previous.roundNumber != next.roundNumber) return false
        val completed = next.lastTrick ?: return false
        return next.completedTricks.size > previous.completedTricks.size &&
            completed.plays.isNotEmpty()
    }

    private fun startTrickHoldAndSweep(next: ShelemMatchState) {
        val completedTrick = next.lastTrick ?: return
        val localPlayer = next.players.firstOrNull {
            it.id == _uiState.value.localPlayerId || it.id == currentUid()
        }
        val trickWinnerSeat = completedTrick.winnerSeat
        val trickWinner = next.playerAt(trickWinnerSeat)
        val localWonTrick = localPlayer != null && trickWinner != null && (
            trickWinner.id == localPlayer.id ||
                (next.rules.playerCount == ShelemPlayerCount.FOUR && trickWinner.teamId == localPlayer.teamId)
            )
        if (localWonTrick) {
            val trickKey = "${next.sessionId}_r${next.roundNumber}_t${next.completedTricks.size}"
            if (recordedTrickMissionKeys.add(trickKey)) {
                _missionEvents.tryEmit(MissionEvent.ShelemTricksWon(count = 1))
            }
        }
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
            // Keep the final card and trick winner clearly visible on the felt (~1.2s).
            delay(TRICK_HOLD_MS)
            _uiState.update { it.copy(trickSweepActive = true) }
            playSfx(BoardSfx.TRICK_SWEEP)
            // Sweep all cards smoothly into the trick winner's seat (~380ms).
            delay(TRICK_SWEEP_MS)
            _uiState.update {
                it.copy(
                    heldCompletedTrick = null,
                    trickSweepActive = false,
                )
            }
            val latest = _uiState.value.matchState ?: return@launch
            val triggeredDramatic = evaluateDramaticCueAfterTrick(latest)
            if (!triggeredDramatic &&
                (latest.phase == ShelemPhase.HAND_SCORING || latest.phase == ShelemPhase.MATCH_OVER)
            ) {
                playSfx(BoardSfx.MILESTONE_FANFARE)
            }
            if (latest.phase != ShelemPhase.MATCH_OVER) {
                scheduleBotsIfNeeded()
            }
        }
    }

    private fun evaluateDramaticCueAfterTrick(state: ShelemMatchState): Boolean {
        val handKey = "${state.sessionId}:${state.roundNumber}"
        val summary = state.lastRoundSummary?.takeIf { it.roundNumber == state.roundNumber }
        val bid = summary?.bid ?: state.bidding?.highestBid ?: return false
        val defendingEarned = summary?.let { it.teamEarnedPoints.getOrElse(1 - it.declaringTeam) { 0 } }
            ?: state.liveDefendingEarned()
        val doubleThreshold = state.rules.doubleNegativeDefendingThreshold
        val contractThreshold = state.contractBreakDefendingThreshold()
            ?: (state.rules.totalPoints - bid + 5).coerceAtLeast(5)

        val isDoubleTriggered = (summary?.doubleNegative == true) || state.isDoublePenaltyLive()
        if (isDoubleTriggered && doublePenaltyAlertedHands.add(handKey)) {
            contractBrokenAlertedHands.add(handKey)
            val penalty = if (bid >= state.rules.totalPoints) state.rules.totalPoints * 2 else bid * 2
            _uiState.update {
                it.copy(
                    dramaticCue = ShelemDramaticCue(
                        id = "${handKey}:double:${state.completedTricks.size}",
                        kind = ShelemDramaticCueKind.DOUBLE_PENALTY,
                        defendingPoints = defendingEarned,
                        threshold = doubleThreshold,
                        bid = bid,
                        totalPoints = state.rules.totalPoints,
                        penaltyAmount = penalty,
                    ),
                )
            }
            playSfx(BoardSfx.DOUBLE_PENALTY)
            return true
        }

        val isContractBroken = (summary != null && !summary.contractMade) || state.isContractBrokenLive()
        if (isContractBroken && contractBrokenAlertedHands.add(handKey)) {
            val penalty = if (bid >= state.rules.totalPoints) state.rules.totalPoints else bid
            _uiState.update {
                it.copy(
                    dramaticCue = ShelemDramaticCue(
                        id = "${handKey}:broken:${state.completedTricks.size}",
                        kind = ShelemDramaticCueKind.CONTRACT_BROKEN,
                        defendingPoints = defendingEarned,
                        threshold = contractThreshold,
                        bid = bid,
                        totalPoints = state.rules.totalPoints,
                        penaltyAmount = penalty,
                    ),
                )
            }
            playSfx(BoardSfx.CONTRACT_BROKEN)
            return true
        }
        return false
    }

    private fun playActionSfx(
        action: ShelemAction,
        next: ShelemMatchState,
        trickJustCompleted: Boolean = false,
        trumpEstablishedNow: Boolean = false,
    ) {
        val sfx = when {
            !trickJustCompleted &&
                (next.phase == ShelemPhase.HAND_SCORING || next.phase == ShelemPhase.MATCH_OVER) ->
                BoardSfx.MILESTONE_FANFARE
            // The first suit lead now names Hokm, so that play gets the trump cue.
            action is ShelemAction.PlayCard && trumpEstablishedNow -> BoardSfx.TRADE_ACCEPTED
            action is ShelemAction.PlayCard -> BoardSfx.TILE_PLACE
            action is ShelemAction.Bid -> BoardSfx.SLIDER_TICK
            action is ShelemAction.Pass -> BoardSfx.BUTTON_CLICK
            action is ShelemAction.DiscardWidow -> BoardSfx.DRAW_TILES
            action is ShelemAction.DeclareTrump -> BoardSfx.TRADE_ACCEPTED
            action is ShelemAction.RespondPartner -> BoardSfx.TRADE_ACCEPTED
            else -> BoardSfx.BUTTON_CLICK
        }
        playSfx(sfx)
    }

    private fun playSfx(sfx: BoardSfx) {
        soundManager?.play(sfx, volumeScale = 0.8f)
    }

    private fun postError(en: String, fa: String) {
        _uiState.update { it.copy(lastErrorEn = en, lastErrorFa = fa) }
        soundManager?.play(BoardSfx.TRADE_REJECTED, volumeScale = 0.6f)
    }

    private fun currentUid(): String? =
        runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()?.takeIf { it.isNotBlank() }

    private fun rulesFor(
        count: ShelemPlayerCount,
        variant: ShelemDeckVariant,
        target: Int,
        doubleNegative: Boolean = _uiState.value.doubleNegativeEnabled,
        fivePlayerPartner: Boolean = _uiState.value.fivePlayerPartnerEnabled,
        freezeRule: Boolean = _uiState.value.freezeRuleEnabled,
        scoreSpreadWin: Boolean = _uiState.value.scoreSpreadWinEnabled,
        contractOnlyScoring: Boolean = _uiState.value.contractOnlyScoringEnabled,
        startingBid: Int = _uiState.value.startingBid,
        bidStep: Int = _uiState.value.bidStep,
        tableFeltId: String = _uiState.value.tableTheme.storageKey,
    ): ShelemRules = ShelemRules(
        playerCount = count,
        deckVariant = variant,
        targetScore = ShelemRules.safeTargetScore(target),
        doubleNegativeEnabled = doubleNegative,
        fivePlayerPartnerEnabled = fivePlayerPartner,
        freezeRuleEnabled = freezeRule,
        scoreSpreadWinEnabled = scoreSpreadWin,
        contractOnlyScoringEnabled = contractOnlyScoring,
        startingBid = startingBid,
        bidStep = bidStep,
        tableFeltId = tableFeltId,
    )

    private fun difficultyFromString(raw: String?): ShelemDifficulty =
        ShelemDifficulty.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
            ?: ShelemDifficulty.MEDIUM

    private fun initialPassView(state: ShelemMatchState): Pair<Int?, Int?> {
        val humans = state.players.filter { !it.isBot }
        val firstHuman = humans.firstOrNull()?.seat
        val current = state.playerAt(state.currentSeat)
        if (current != null && !current.isBot) {
            val curtain = if (humans.size > 1) current.seat else null
            return current.seat to curtain
        }
        return firstHuman to null
    }

    private fun defaultSeats(
        count: Int,
        localId: String,
        name: String,
        avatar: Int,
    ): List<ShelemSeatDraft> = (0 until count).map { index ->
        if (index == 0) {
            ShelemSeatDraft(
                id = localId,
                name = name,
                avatarId = avatar,
                isBot = false,
            )
        } else {
            ShelemSeatDraft(
                id = "shelem_bot_$index",
                name = ShelemBotNames.forSlot(index, isPersian = isPersianLanguage),
                avatarId = 0,
                isBot = true,
                difficulty = ShelemDifficulty.MEDIUM,
            )
        }
    }

    private fun adjustSeats(
        seats: List<ShelemSeatDraft>,
        count: Int,
        localId: String,
        name: String,
        avatar: Int,
    ): List<ShelemSeatDraft> {
        val defaults = defaultSeats(count, localId, name, avatar)
        return (0 until count).map { index ->
            seats.getOrNull(index) ?: defaults[index]
        }.mapIndexed { index, seat ->
            if (index == 0) {
                seat.copy(id = localId, name = name, avatarId = avatar, isBot = false)
            } else if (seat.isBot && seat.name.isBlank()) {
                seat.copy(name = ShelemBotNames.forSlot(index, isPersian = isPersianLanguage))
            } else {
                seat
            }
        }
    }

    private fun padOnlineSeats(
        seats: List<LobbySeat>,
        uid: String,
        localName: String,
        localAvatar: Int,
    ): List<LobbySeat> {
        val clean = seats.take(5).toMutableList()
        if (clean.none { it.id == uid }) {
            clean.add(
                0,
                LobbySeat(
                    id = uid,
                    name = localName,
                    colorIndex = 0,
                    ready = true,
                    host = true,
                    avatarId = localAvatar,
                ),
            )
        }
        var bot = 1
        while (clean.size < 3) {
            clean.add(
                LobbySeat(
                    id = "shelem_bot_${UUID.randomUUID().toString().take(6)}",
                    name = ShelemBotNames.forSlot(bot++, isPersian = isPersianLanguage),
                    colorIndex = clean.size % 5,
                    ready = true,
                    isBot = true,
                    botDifficulty = ShelemDifficulty.MEDIUM.name,
                ),
            )
        }
        return clean
    }

    fun onAppForegrounded() {
        val state = _uiState.value.matchState
        val room = latestOnlineRoom
        val uid = currentUid()
        if (room != null && room.status == "IN_PROGRESS" && uid != null) {
            ensureOnlineHostRuntime(room, uid)
            if (room.hostUid != uid) {
                reclaimLocalOnlineSeat()
            }
        }
        if (state != null && state.phase != ShelemPhase.MATCH_OVER) {
            if (_uiState.value.heldCompletedTrick != null && trickHoldJob?.isActive != true) {
                _uiState.update { it.copy(heldCompletedTrick = null, trickSweepActive = false) }
            }
            if (botTurnJob?.isActive != true) {
                scheduleBotsIfNeeded()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        botTurnJob?.cancel()
        trickHoldJob?.cancel()
        onlineActionsJob?.cancel()
        onlineHeartbeatJob?.cancel()
        onlineWatchdogJob?.cancel()
        disconnectGraceJob?.cancel()
        nearbyManager.stopAll()
        soundManager = null
    }

    private companion object {
        const val KEY_DECK = "deck_skin"
        const val KEY_TABLE = "table_theme"
        const val KEY_LOOK_VERSION = "look_version"
        const val LOOK_VERSION = 2
        const val TRICK_HOLD_MS = 780L
        const val TRICK_SWEEP_MS = 370L
    }
}
