package com.example.games.chinatown.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.core.achievements.AchievementEvaluator
import com.example.core.achievements.LocalAchievementState
import com.example.core.achievements.UnlockedBadgeAward
import com.example.core.audio.BoardSfx
import com.example.core.audio.GuildMusicTrack
import com.example.core.audio.GuildSoundManager
import com.example.core.i18n.AppLanguage
import com.example.core.update.GitHubReleaseInfo
import com.example.core.update.GitHubUpdateManager
import com.example.core.update.UpdateCheckState
import com.example.core.multiplayer.DisconnectGraceCore
import com.example.core.multiplayer.firebase.BlockedUserRecord
import com.example.core.multiplayer.firebase.CallExceptionRecord
import com.example.core.multiplayer.firebase.CallExceptionRule
import com.example.core.multiplayer.firebase.CallPrivacySettingsRecord
import com.example.core.multiplayer.firebase.CallPrivacyWhoCanCall
import com.example.core.multiplayer.firebase.DirectCallRecord
import com.example.core.multiplayer.firebase.DirectCallStatus
import com.example.core.multiplayer.firebase.DirectCallUnavailableException
import com.example.core.multiplayer.firebase.FirestoreBlockRepository
import com.example.core.multiplayer.firebase.FirestoreDirectCallRepository
import com.example.core.multiplayer.firebase.FirestoreFriendsRepository
import com.example.core.multiplayer.firebase.FirestoreLeaderboardRepository
import com.example.core.multiplayer.firebase.FirestoreOnlineRepository
import com.example.core.multiplayer.firebase.FriendshipRecord
import com.example.core.multiplayer.firebase.LeaderboardEntry
import com.example.core.multiplayer.firebase.LeaderboardGameFilter
import com.example.core.multiplayer.firebase.MatchRecord
import com.example.core.multiplayer.firebase.OnlineActionEnvelope
import com.example.core.multiplayer.firebase.OnlineRoomInvitePlanner
import com.example.core.multiplayer.firebase.OnlineRoomOperationGate
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.multiplayer.firebase.PostInviteJoinDestination
import com.example.core.multiplayer.firebase.PlayerProfileRecord
import com.example.core.multiplayer.firebase.RoomChatMessage
import com.example.core.multiplayer.firebase.RoomInviteRecord
import com.example.core.multiplayer.model.OnlineUiState
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyConnectionsManager
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.multiplayer.nearby.NearbySeatReconciler
import com.example.core.preparation.GamePreparationAction
import com.example.core.preparation.GamePreparationCodec
import com.example.core.preparation.GamePreparationEngine
import com.example.core.preparation.GamePreparationState
import com.example.core.preparation.PreparationPhase
import com.example.core.missions.DailyCoinSchedule
import com.example.core.missions.DailyCoinStreakStatus
import com.example.core.missions.DailyMissionCatalog
import com.example.core.missions.DailyMissionManager
import com.example.core.missions.DailyMissionsState
import com.example.core.missions.FirestoreDailyCoinRepository
import com.example.core.missions.FirestoreDailyMissionsRepository
import com.example.core.missions.MissionCelebrationEvent
import com.example.core.missions.MissionCelebrationStage
import com.example.core.missions.MissionEvent
import com.example.core.missions.MissionRewardClaimRecord
import com.example.core.profile.UserPreferencesStore
import com.example.core.registry.GameCatalog
import com.example.core.storage.ActiveMatchPersistenceStore
import com.example.core.storage.ActiveOnlineSessionPointer
import com.example.core.storage.SavedLocalMatchRecord
import com.example.core.storage.SavedLocalMatchSummary
import com.example.core.storage.room.GuildHallDatabase
import com.example.core.storage.room.LocalMatchHistoryEntity
import com.example.core.storage.room.LocalProfileEntity
import com.example.core.storage.room.LocalProfileHistoryRepository
import com.example.core.theme.AppThemeMode
import com.example.core.voice.DirectCallLogic
import com.example.core.voice.WalkieUiState
import com.example.games.chinatown.engine.ChinatownBoardLayout
import com.example.games.chinatown.engine.ChinatownDisconnectSupport
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.engine.ChinatownSmartBotEngine
import com.example.games.chinatown.engine.ChinatownStateCodec
import com.example.games.chinatown.model.ActionTypes
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.ChinatownBotDifficulty
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.LobbySeat
import com.example.games.chinatown.model.PlayerAction
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class TradeDraft(
    val partnerId: String = "",
    val offeredCash: Int = 0,
    val offeredLots: Set<Int> = emptySet(),
    val offeredShops: List<String> = emptyList(),
    val requestedCash: Int = 0,
    val requestedLots: Set<Int> = emptySet(),
    val requestedShops: List<String> = emptyList(),
    val counteringOfferId: String? = null,
)

data class FriendsUiSnapshot(
    val myProfile: PlayerProfileRecord? = null,
    val friendshipsState: OnlineUiState<List<FriendshipRecord>> = OnlineUiState.Idle,
    val friendProfiles: Map<String, PlayerProfileRecord> = emptyMap(),
    val roomInvites: List<RoomInviteRecord> = emptyList(),
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
)

typealias RoomChatUiState = com.example.core.multiplayer.model.RoomChatUiState

data class InspectedProfileState(
    val targetUid: String? = null,
    val profile: PlayerProfileRecord? = null,
    val leaderboardEntry: LeaderboardEntry? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

data class CallPrivacyUiSnapshot(
    val settings: CallPrivacySettingsRecord = CallPrivacySettingsRecord(),
    val exceptions: List<CallExceptionRecord> = emptyList(),
    val isBusy: Boolean = false,
) {
    val alwaysAllowList: List<CallExceptionRecord>
        get() = exceptions.filter { it.ruleEnum() == CallExceptionRule.ALWAYS_ALLOW }

    val neverAllowList: List<CallExceptionRecord>
        get() = exceptions.filter { it.ruleEnum() == CallExceptionRule.NEVER_ALLOW }

    val alwaysAllowUids: Set<String>
        get() = alwaysAllowList.map { it.targetUid }.toSet()

    val callBannedUids: Set<String>
        get() = neverAllowList.map { it.targetUid }.toSet()

    fun exceptionFor(uid: String): CallExceptionRule? =
        exceptions.firstOrNull { it.targetUid == uid }?.ruleEnum()
}

data class DirectCallUiSnapshot(
    val incomingCall: DirectCallRecord? = null,
    val outgoingCall: DirectCallRecord? = null,
    val activeCall: DirectCallRecord? = null,
    val isDialing: Boolean = false,
    val noticeEn: String? = null,
    val noticeFa: String? = null,
) {
    fun notice(isPersian: Boolean): String? =
        if (isPersian) noticeFa ?: noticeEn else noticeEn
}

data class SessionUiState(
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val tutorialCompleted: Boolean? = null,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val musicTrack: GuildMusicTrack = GuildMusicTrack.DEFAULT_TRACK,
    val musicVolume: Float = GuildSoundManager.DEFAULT_MUSIC_VOLUME,
    val walkieVoiceVolume: Float = WalkieUiState.DEFAULT_VOICE_VOLUME,
    val walkieMicBoost: Float = WalkieUiState.DEFAULT_MIC_BOOST,
    val walkieNoiseCancelEnabled: Boolean = WalkieUiState.DEFAULT_NOISE_CANCEL_ENABLED,
    val currentAppVersion: String = BuildConfig.VERSION_NAME,
    val skippedUpdateTag: String? = null,
    val updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    val showUpdateDialog: Boolean = false,
    val localDisplayName: String = "Guild Player",
    val localAvatarId: Int = 0,
    val localFrameId: String = com.example.core.profile.GuildProfileFrame.CLASSIC_BRASS.id,
    val localTitleId: String = com.example.core.profile.GuildProfileTitle.GUILD_INITIATE.id,
    val localProfile: LocalProfileEntity? = null,
    val localMatchHistory: List<LocalMatchHistoryEntity> = emptyList(),
    val hokmMatchRecords: List<com.example.games.hokm.stats.HokmMatchRecord> = emptyList(),
    val hokmCareerStats: com.example.games.hokm.stats.HokmCareerStats = com.example.games.hokm.stats.HokmCareerStats(),
    val localPlayerId: String = "local_${UUID.randomUUID().toString().take(8)}",
    // Google Authentication state (authoritative gate for rewards, leaderboard, and online play)
    val isGoogleSignedIn: Boolean = false,
    val signedInUid: String? = null,
    // Pass-and-play setup
    val chinatownBotDifficulty: ChinatownBotDifficulty = ChinatownBotDifficulty.MEDIUM,
    val passAndPlaySeats: List<LobbySeat> = listOf(
        LobbySeat("p1", "Mei Lin", 0, ready = true, host = true, avatarId = 0),
        LobbySeat("p2", "Raymond", 1, ready = true, avatarId = 7),
        LobbySeat("p3", "David", 2, ready = true, avatarId = 15),
    ),
    // Nearby Local setup
    val nearbyRoster: List<LobbySeat> = emptyList(),
    val nearbyVoiceChatEnabled: Boolean = true,
    val onlineVoiceChatEnabled: Boolean = true,
    val preparationStageEnabled: Boolean = false,
    val activePreparation: GamePreparationState? = null,
    // Active match
    val gameState: GameState? = null,
    val viewingPlayerId: String? = null,
    val privacyCurtainForPlayerId: String? = null,
    val focusedBlockId: Int? = null,
    val selectedKeepLots: Set<Int> = emptySet(),
    val selectedShopToBuild: String? = null,
    val inspectedLotId: Int? = null,
    val tradeDraft: TradeDraft = TradeDraft(),
    // Online state
    val activeOnlineRoomCode: String? = null,
    val activeOnlineRoom: OnlineRoomSummary? = null,
    val onlineRoomsState: OnlineUiState<List<OnlineRoomSummary>> = OnlineUiState.Idle,
    val unfinishedOnlineRooms: List<OnlineRoomSummary> = emptyList(),
    val matchHistoryState: OnlineUiState<List<MatchRecord>> = OnlineUiState.Idle,
    val isOnlineBusy: Boolean = false,
    val archivedMatchSessionIds: Set<String> = emptySet(),
    // Real-Time Room Chat
    val roomChatState: RoomChatUiState = RoomChatUiState(),
    // Friends, Invites, Call Privacy & Blocking state
    val friendsState: FriendsUiSnapshot = FriendsUiSnapshot(),
    val blockedUsers: List<BlockedUserRecord> = emptyList(),
    val blockedUids: Set<String> = emptySet(),
    val inspectedProfile: InspectedProfileState = InspectedProfileState(),
    val callPrivacyState: CallPrivacyUiSnapshot = CallPrivacyUiSnapshot(),
    val directCallState: DirectCallUiSnapshot = DirectCallUiSnapshot(),
    val activeMatchGameIdForPresence: String = "",
    // Global Leaderboard state
    val leaderboardFilter: LeaderboardGameFilter = LeaderboardGameFilter.ALL,
    val leaderboardState: OnlineUiState<List<LeaderboardEntry>> = OnlineUiState.Idle,
    val myLeaderboardEntry: LeaderboardEntry? = null,
    // Local Achievement Tracker
    val achievementState: LocalAchievementState = LocalAchievementState(),
    val pendingEndGameAwards: List<UnlockedBadgeAward> = emptyList(),
    val lastMatchEarnedAwards: List<UnlockedBadgeAward> = emptyList(),
    val evaluatedAchievementSessionIds: Set<String> = emptySet(),
    // Daily Missions, Daily UTC Free Coins & Guild Coins (strictly server-safe when signed in)
    val dailyMissionsState: DailyMissionsState = DailyMissionsState(),
    val isMissionsCloudLoading: Boolean = false,
    val missionsCloudSynced: Boolean = false,
    val missionsCloudError: String? = null,
    val missionRewardHistory: List<MissionRewardClaimRecord> = emptyList(),
    val activeMissionCelebration: MissionCelebrationEvent? = null,
    val dailyCoinStatus: DailyCoinStreakStatus = DailyCoinSchedule.computeStatus(emptyList()),
    val isClaimingDailyCoin: Boolean = false,
    val dailyCoinError: String? = null,
    // Feedback
    val bannerMessage: String? = null,
    // Saved Match Recovery
    val savedLocalMatch: SavedLocalMatchSummary? = null,
    val isReconnectingOnlineMatch: Boolean = false,
)

class GameSessionViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferencesStore(application)
    private val matchStore = ActiveMatchPersistenceStore(application)
    private val localStorageRepo = LocalProfileHistoryRepository(GuildHallDatabase.getInstance(application))
    private val hokmStatsStore = com.example.games.hokm.stats.HokmStatsStore(application)
    val soundManager = GuildSoundManager(application)
    val nearbyManager = NearbyConnectionsManager.shared(application)
    val updateManager = GitHubUpdateManager()
    private var cachedFirestoreRepo: FirestoreOnlineRepository? = null
    private var cachedFriendsRepo: FirestoreFriendsRepository? = null
    private var cachedMissionsRepo: FirestoreDailyMissionsRepository? = null
    private var cachedLeaderboardRepo: FirestoreLeaderboardRepository? = null
    private var cachedBlockRepo: FirestoreBlockRepository? = null
    private var cachedDailyCoinRepo: FirestoreDailyCoinRepository? = null
    private var cachedDirectCallRepo: FirestoreDirectCallRepository? = null

    private fun getFirestoreRepo(): FirestoreOnlineRepository? {
        cachedFirestoreRepo?.let { return it }
        return runCatching { FirestoreOnlineRepository(getApplication()) }
            .getOrNull()
            ?.also { cachedFirestoreRepo = it }
    }

    private fun getFriendsRepo(): FirestoreFriendsRepository? {
        cachedFriendsRepo?.let { return it }
        return runCatching { FirestoreFriendsRepository(getApplication()) }
            .getOrNull()
            ?.also { cachedFriendsRepo = it }
    }

    private fun getMissionsRepo(): FirestoreDailyMissionsRepository? {
        cachedMissionsRepo?.let { return it }
        return runCatching { FirestoreDailyMissionsRepository(getApplication()) }
            .getOrNull()
            ?.also { cachedMissionsRepo = it }
    }

    private fun getLeaderboardRepo(): FirestoreLeaderboardRepository? {
        cachedLeaderboardRepo?.let { return it }
        return runCatching { FirestoreLeaderboardRepository(getApplication()) }
            .getOrNull()
            ?.also { cachedLeaderboardRepo = it }
    }

    private fun getBlockRepo(): FirestoreBlockRepository? {
        cachedBlockRepo?.let { return it }
        return runCatching { FirestoreBlockRepository(getApplication()) }
            .getOrNull()
            ?.also { cachedBlockRepo = it }
    }

    private fun getDailyCoinRepo(): FirestoreDailyCoinRepository? {
        cachedDailyCoinRepo?.let { return it }
        return runCatching { FirestoreDailyCoinRepository(getApplication()) }
            .getOrNull()
            ?.also { cachedDailyCoinRepo = it }
    }

    private fun getDirectCallRepo(): FirestoreDirectCallRepository? {
        cachedDirectCallRepo?.let { return it }
        return runCatching { FirestoreDirectCallRepository(getApplication()) }
            .getOrNull()
            ?.also { cachedDirectCallRepo = it }
    }

    private fun currentOnlineUser() = runCatching { Firebase.auth.currentUser }.getOrNull()

    private val _uiState = MutableStateFlow(SessionUiState())
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()

    val nearbyState: StateFlow<NearbyConnectionUiState> = nearbyManager.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NearbyConnectionUiState())

    private var myRoomsJob: Job? = null
    private var historyJob: Job? = null
    private var hokmHistoryJob: Job? = null
    private var activeRoomJob: Job? = null
    private var roomActionsJob: Job? = null
    private var onlineHeartbeatJob: Job? = null
    private var onlineDisconnectWatchdogJob: Job? = null
    private var roomChatJob: Job? = null
    private val onlinePlayerLastSeenMs = mutableMapOf<String, Long>()
    private var friendshipsJob: Job? = null
    private var friendProfilesJob: Job? = null
    private var roomInvitesJob: Job? = null
    private var presenceHeartbeatJob: Job? = null
    private var missionsCloudJob: Job? = null
    private var missionRewardsJob: Job? = null
    private var dailyCoinsJob: Job? = null
    private var blockedUsersJob: Job? = null
    private var callPrivacyJob: Job? = null
    private var callExceptionsJob: Job? = null
    private var directCallsJob: Job? = null
    private var directCallTimeoutJob: Job? = null
    private var directCallNoticeJob: Job? = null
    private var leaderboardJob: Job? = null
    private var myLeaderboardJob: Job? = null
    private var emptyRoomSweeperJob: Job? = null
    private var botTurnJob: Job? = null
    private val pendingEmptyDestroyJobs = mutableMapOf<String, Job>()
    private var latestObservedOnlineRooms: List<OnlineRoomSummary> = emptyList()
    private val autoDeleteInFlightRoomCodes = mutableSetOf<String>()
    private var remoteMissionsDocExists: Boolean = false
    private var observedFriendUidKey: List<String> = emptyList()
    private val seenChatMessageIds = mutableSetOf<String>()
    private var hasInitializedChatSnapshot = false
    private val handledTerminalDirectCallIds = mutableSetOf<String>()
    private var hasInitializedDirectCallsSnapshot = false
    private val firstSeenDirectRingMs = mutableMapOf<String, Long>()
    private val knownLiveDirectCallIds = mutableSetOf<String>()
    private var pendingOutgoingDirectCall: DirectCallRecord? = null
    private var pendingOutgoingDirectCallAtMs: Long = 0L
    private var pendingActiveDirectCall: DirectCallRecord? = null
    private var pendingActiveDirectCallAtMs: Long = 0L
    private val prunedTerminalDirectCallIds = mutableSetOf<String>()
    private var observedOnlineUid: String? = null
    private val onlineOperationGate = OnlineRoomOperationGate()

    private val nearbyEndpointToPlayerId = mutableMapOf<String, String>()
    private val nearbyRawSeats = mutableListOf<LobbySeat>()
    private val processedOnlineActionIds = mutableSetOf<String>()
    private var prepBotJob: Job? = null
    private val processedOnlinePrepNonces = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            val persistentId = prefs.getOrCreateDevicePlayerId()
            val savedSummary = withContext(Dispatchers.IO) {
                matchStore.loadLocalMatchSummary(GameCatalog.CHINATOWN_ID)
            }
            _uiState.update { current ->
                current.copy(
                    localPlayerId = if (current.gameState == null) persistentId else current.localPlayerId,
                    savedLocalMatch = current.savedLocalMatch ?: savedSummary,
                )
            }
        }
        viewModelScope.launch {
            prefs.displayName.collect { savedName ->
                _uiState.update { it.copy(localDisplayName = savedName) }
                localStorageRepo.ensureSeededProfile(savedName, _uiState.value.localAvatarId)
            }
        }
        viewModelScope.launch {
            prefs.avatarId.collect { savedAvatar ->
                _uiState.update { current ->
                    val updatedSeats = current.passAndPlaySeats.mapIndexed { idx, seat ->
                        if (idx == 0) seat.copy(avatarId = savedAvatar) else seat
                    }
                    current.copy(localAvatarId = savedAvatar, passAndPlaySeats = updatedSeats)
                }
            }
        }
        viewModelScope.launch {
            prefs.profileFrameId.collect { savedFrame ->
                _uiState.update { it.copy(localFrameId = savedFrame) }
            }
        }
        viewModelScope.launch {
            prefs.profileTitleId.collect { savedTitle ->
                _uiState.update { it.copy(localTitleId = savedTitle) }
            }
        }
        viewModelScope.launch {
            prefs.appLanguage.collect { lang ->
                _uiState.update { it.copy(appLanguage = lang) }
            }
        }
        viewModelScope.launch {
            prefs.themeMode.collect { mode ->
                _uiState.update { it.copy(themeMode = mode) }
            }
        }
        viewModelScope.launch {
            localStorageRepo.observeProfile().collect { roomProfile ->
                if (roomProfile != null) {
                    _uiState.update { current ->
                        current.copy(
                            localProfile = roomProfile,
                            localDisplayName = roomProfile.displayName.ifBlank { current.localDisplayName },
                            localAvatarId = roomProfile.avatarId.coerceIn(0, 29),
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            localStorageRepo.observeRecentMatches().collect { matches ->
                _uiState.update { it.copy(localMatchHistory = matches) }
            }
        }
        viewModelScope.launch {
            hokmStatsStore.ensureLoadedFromDisk()
            hokmStatsStore.recordsFlow.collect { records ->
                val aggregated = com.example.games.hokm.stats.HokmStatsAggregator.aggregate(records)
                _uiState.update {
                    it.copy(
                        hokmMatchRecords = records,
                        hokmCareerStats = aggregated,
                    )
                }
            }
        }
        viewModelScope.launch {
            prefs.tutorialCompleted.collect { done ->
                _uiState.update { it.copy(tutorialCompleted = done) }
            }
        }
        viewModelScope.launch {
            prefs.soundEnabled.collect { enabled ->
                soundManager.setMuted(!enabled)
                _uiState.update { it.copy(soundEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            prefs.hapticsEnabled.collect { enabled ->
                _uiState.update { it.copy(hapticsEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            prefs.musicTrack.collect { track ->
                soundManager.setMusicTrack(track)
                _uiState.update { it.copy(musicTrack = track) }
            }
        }
        viewModelScope.launch {
            prefs.musicVolume.collect { volume ->
                soundManager.setMusicVolume(volume)
                _uiState.update { it.copy(musicVolume = volume) }
            }
        }
        viewModelScope.launch {
            prefs.walkieVoiceVolume.collect { volume ->
                _uiState.update { it.copy(walkieVoiceVolume = volume) }
            }
        }
        viewModelScope.launch {
            prefs.walkieMicBoost.collect { boost ->
                _uiState.update { it.copy(walkieMicBoost = boost) }
            }
        }
        viewModelScope.launch {
            prefs.walkieNoiseCancelEnabled.collect { enabled ->
                _uiState.update { it.copy(walkieNoiseCancelEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            prefs.skippedUpdateTag.collect { skipped ->
                _uiState.update { it.copy(skippedUpdateTag = skipped) }
            }
        }
        viewModelScope.launch {
            prefs.achievementState.collect { savedAchievements ->
                _uiState.update { it.copy(achievementState = savedAchievements) }
            }
        }
        viewModelScope.launch {
            // Preview today's UTC mission slate; authoritative wallet & claims only load when signed in via Google.
            val initialPreview = DailyMissionManager.ensureDailyMissions(DailyMissionsState())
            _uiState.update { current ->
                if (!current.isGoogleSignedIn && current.dailyMissionsState.missions.isEmpty()) {
                    current.copy(dailyMissionsState = initialPreview)
                } else {
                    current
                }
            }
        }
        observeNearbyPackets()
        observeNearbyDisconnects()
        observeAndDriveBots()
        observeGameOverForAchievements()
        observeGameplayTransitionsForMissions()
        viewModelScope.launch {
            val signedInUid = withContext(Dispatchers.IO) {
                currentOnlineUser()?.uid?.takeIf { it.isNotBlank() }
            }
            if (signedInUid != null) {
                startOnlineObserversForSignedInUser(signedInUid)
            }
        }
        // Automatically check GitHub latest release in the background on startup (disabled in dev mode)
        if (!BuildConfig.DEBUG) {
            viewModelScope.launch {
                delay(1_200L)
                checkForAppUpdates(manual = false)
            }
        }
    }

    private fun observeGameOverForAchievements() {
        viewModelScope.launch {
            uiState
                .map { state ->
                    val g = state.gameState
                    if (g != null && g.phaseEnum() == GamePhase.GAME_OVER) g.sessionId else null
                }
                .distinctUntilChanged()
                .collect { finishedSessionId ->
                    if (finishedSessionId == null) return@collect
                    val snapshot = _uiState.value
                    val game = snapshot.gameState ?: return@collect
                    if (game.sessionId != finishedSessionId) return@collect
                    if (finishedSessionId in snapshot.evaluatedAchievementSessionIds) return@collect

                    val targetIds = when (game.modeEnum()) {
                        GameMode.PASS_AND_PLAY -> game.players.filter { !it.isBot }.map { it.id }.toSet()
                        GameMode.NEARBY_LOCAL -> setOfNotNull(snapshot.viewingPlayerId ?: snapshot.localPlayerId)
                        GameMode.ONLINE -> setOfNotNull(currentOnlineUser()?.uid ?: snapshot.viewingPlayerId)
                    }

                    val result = AchievementEvaluator.evaluateMatchEnd(
                        gameState = game,
                        targetPlayerIds = targetIds,
                        existingState = snapshot.achievementState,
                    )

                    // Prioritize newly unlocked badges first, followed by any repeat milestones earned
                    val popupQueue = result.newlyUnlocked +
                        result.matchMilestones.filter { !it.isFirstTimeUnlock }

                    _uiState.update {
                        it.copy(
                            achievementState = result.updatedState,
                            pendingEndGameAwards = popupQueue,
                            lastMatchEarnedAwards = popupQueue,
                            evaluatedAchievementSessionIds = it.evaluatedAchievementSessionIds + finishedSessionId,
                        )
                    }
                    prefs.saveAchievementState(result.updatedState)
                    if (popupQueue.isNotEmpty()) {
                        soundManager.play(BoardSfx.MILESTONE_FANFARE)
                    }
                    if (game.modeEnum() == GameMode.ONLINE) {
                        stopChinatownOnlineLifecycleJobs()
                    } else if (game.modeEnum() == GameMode.NEARBY_LOCAL && nearbyState.value.role == NearbyRole.HOST) {
                        nearbyManager.updateHostMatchStatus(inMatch = false)
                    }

                    // Update Daily Missions for MatchFinished (Win, Play Match, Monopolies)
                    val rankedPlayers = ChinatownEngine.rankPlayers(game)
                    val winner = rankedPlayers.firstOrNull()
                    val humanTargets = game.players.filter { it.id in targetIds && !it.isBot }
                    val didWin = winner != null && humanTargets.any { it.id == winner.id }
                    val chains = ChinatownEngine.computeAllBusinessChains(game.boardLots)
                    val completedMonopolies = humanTargets.sumOf { p ->
                        chains.count { it.ownerId == p.id && it.complete }
                    }
                    recordMissionEvent(
                        MissionEvent.MatchFinished(
                            gameId = GameCatalog.CHINATOWN_ID,
                            won = didWin,
                            completedMonopolies = completedMonopolies,
                        )
                    )

                    // Persist match record & updated career totals offline in Room SQLite
                    val trackedPlayer = when (game.modeEnum()) {
                        GameMode.PASS_AND_PLAY -> rankedPlayers.firstOrNull { !it.isBot } ?: winner
                        GameMode.NEARBY_LOCAL -> game.playerById(snapshot.viewingPlayerId ?: snapshot.localPlayerId)
                            ?: rankedPlayers.firstOrNull()
                        GameMode.ONLINE -> game.playerById(currentOnlineUser()?.uid ?: snapshot.viewingPlayerId ?: "")
                            ?: rankedPlayers.firstOrNull()
                    }
                    if (trackedPlayer != null && winner != null) {
                        val playerRank = (rankedPlayers.indexOfFirst { it.id == trackedPlayer.id } + 1).coerceAtLeast(1)
                        val playerMonopolies = chains.count { it.ownerId == trackedPlayer.id && it.complete }
                        localStorageRepo.recordCompletedMatch(
                            matchKey = "local_${finishedSessionId}",
                            gameId = GameCatalog.CHINATOWN_ID,
                            mode = game.modeEnum().name,
                            playerName = trackedPlayer.name,
                            winnerName = winner.name,
                            finalCash = trackedPlayer.cash,
                            rank = playerRank,
                            playerCount = game.players.size,
                            completedBusinesses = playerMonopolies,
                            playedAtEpochMs = System.currentTimeMillis(),
                            syncedFromCloud = false,
                        )
                    }
                }
        }
    }

    /**
     * Tracks live mid-match gameplay transitions (deeds claimed, shops built, trades closed,
     * annual income rounds collected) across Pass-and-Play, Nearby Local, and Online modes.
     */
    private fun observeGameplayTransitionsForMissions() {
        viewModelScope.launch {
            var previous: GameState? = null
            uiState
                .map { it.gameState }
                .distinctUntilChanged { a, b -> a?.sessionId == b?.sessionId && a?.revision == b?.revision }
                .collect { current ->
                    val prev = previous
                    previous = current
                    if (prev == null || current == null) return@collect
                    if (prev.sessionId != current.sessionId || current.revision <= prev.revision) return@collect

                    val snap = _uiState.value
                    val targetIds = when (current.modeEnum()) {
                        GameMode.PASS_AND_PLAY -> current.players.filter { !it.isBot }.map { it.id }.toSet()
                        GameMode.NEARBY_LOCAL -> setOfNotNull(snap.viewingPlayerId ?: snap.localPlayerId)
                        GameMode.ONLINE -> setOfNotNull(currentOnlineUser()?.uid ?: snap.viewingPlayerId)
                    }
                    val targetHumans = current.players.filter { it.id in targetIds && !it.isBot }

                    // 1. Building deeds claimed
                    var lotsClaimedDelta = 0
                    for (p in targetHumans) {
                        val oldP = prev.playerById(p.id) ?: continue
                        if (!oldP.lotSelectionDone && p.lotSelectionDone) {
                            val oldTotal = prev.boardLots.values.count { it.ownerId == p.id } + oldP.pendingKeptLotIds.size
                            val newTotal = current.boardLots.values.count { it.ownerId == p.id } + p.pendingKeptLotIds.size
                            lotsClaimedDelta += (newTotal - oldTotal).coerceAtLeast(1)
                        }
                    }
                    if (lotsClaimedDelta > 0) {
                        recordMissionEvent(MissionEvent.LotsClaimed(count = lotsClaimedDelta))
                    }

                    // 2. Shop tiles constructed on owned plots
                    val prevShops = prev.boardLots.values.count { it.ownerId in targetIds && it.businessType != null }
                    val newShops = current.boardLots.values.count { it.ownerId in targetIds && it.businessType != null }
                    if (newShops > prevShops) {
                        recordMissionEvent(MissionEvent.ShopPlaced(count = newShops - prevShops))
                    }

                    // 3. Trade offers accepted involving target human players
                    val newlyAcceptedOffers = current.tradeOffers.filter { offer ->
                        offer.status == TradeStatus.ACCEPTED.name &&
                            prev.tradeOffers.none { it.offerId == offer.offerId && it.status == TradeStatus.ACCEPTED.name } &&
                            (offer.fromPlayerId in targetIds || offer.toPlayerId in targetIds)
                    }
                    for (offer in newlyAcceptedOffers) {
                        val spent = (if (offer.fromPlayerId in targetIds) offer.offeredCash else 0) +
                            (if (offer.toPlayerId in targetIds) offer.requestedCash else 0)
                        recordMissionEvent(MissionEvent.TradeClosed(cashSpent = spent))
                    }

                    // 4. Annual income ledger collected
                    if (prev.phaseEnum() != GamePhase.INCOME && current.phaseEnum() == GamePhase.INCOME) {
                        recordMissionEvent(MissionEvent.IncomeCollected())
                    }
                }
        }
    }

    private fun recordMissionEvent(event: MissionEvent) {
        // Strictly require a Google-authenticated account so rewards & missions are server-verified.
        val uid = currentOnlineUser()?.uid?.takeIf { it.isNotBlank() } ?: return
        val currentState = _uiState.value.dailyMissionsState
        val update = DailyMissionManager.applyEvent(currentState, event)
        if (update.updatedState != currentState) {
            _uiState.update { it.copy(dailyMissionsState = update.updatedState) }
            viewModelScope.launch {
                prefs.saveDailyMissionsState(update.updatedState)
                syncDailyMissionsToCloud(update.updatedState)
            }
            if (update.newlyCompletedTemplates.isNotEmpty()) {
                val first = update.newlyCompletedTemplates.first()
                soundManager.play(BoardSfx.MILESTONE_FANFARE)
                _uiState.update { state ->
                    state.copy(
                        activeMissionCelebration = MissionCelebrationEvent(
                            stage = MissionCelebrationStage.MISSION_COMPLETED,
                            templateId = first.id,
                            gameId = first.gameId,
                            titleEn = first.titleEn,
                            titleFa = first.titleFa,
                            rewardCoins = first.coinReward,
                            previousCoins = update.updatedState.guildCoins,
                            newCoins = update.updatedState.guildCoins + first.coinReward,
                            isDailyChest = false,
                            streakDays = update.updatedState.effectiveStreakDays(),
                        )
                    )
                }
                postBanner("Daily Mission Ready: ${first.titleEn} (+${first.coinReward} Coins)")
            }
        }
        // Keep uid referenced so lint stays happy
        if (uid.isEmpty()) return
    }

    fun recordExternalMissionEvent(event: MissionEvent) {
        recordMissionEvent(event)
    }

    fun recordRiskMatchCompletion(summary: com.example.games.risk.viewmodel.RiskMatchCompletionSummary) {
        val currentAch = _uiState.value.achievementState
        val evaluated = AchievementEvaluator.evaluateRiskMatchEnd(
            playerName = summary.localPlayerName,
            avatarId = _uiState.value.localAvatarId,
            won = summary.wonMatch,
            territoriesConquered = summary.territoriesConquered,
            battlesWon = summary.battlesWon,
            continentsHeldPeak = summary.continentsHeldPeak,
            cardSetsTraded = summary.cardSetsTraded,
            existingState = currentAch,
        )
        _uiState.update { state ->
            state.copy(
                achievementState = evaluated.updatedState,
                pendingEndGameAwards = evaluated.newlyUnlocked,
                lastMatchEarnedAwards = evaluated.newlyUnlocked,
            )
        }
        viewModelScope.launch {
            prefs.saveAchievementState(evaluated.updatedState)
            localStorageRepo.recordCompletedMatch(
                matchKey = "risk_${summary.sessionId}",
                gameId = GameCatalog.RISK_ID,
                mode = summary.mode,
                playerName = summary.localPlayerName,
                winnerName = summary.winnerName,
                finalCash = summary.territoriesHeld * 1000,
                rank = summary.localRank,
                playerCount = summary.playerCount,
                completedBusinesses = summary.territoriesHeld,
            )
            val user = currentOnlineUser()
            if (user != null) {
                getFirestoreRepo()?.archiveMatchRecord(
                    MatchRecord(
                        gameId = GameCatalog.RISK_ID,
                        mode = summary.mode,
                        playerName = summary.localPlayerName,
                        winnerName = summary.winnerName,
                        finalCash = summary.territoriesHeld * 1000,
                        rank = summary.localRank,
                        playerCount = summary.playerCount,
                        completedBusinesses = summary.territoriesHeld,
                    )
                )
                if (summary.mode == GameMode.ONLINE.name) {
                    val verifiedRoomCode = summary.onlineRoomCode
                        ?: _uiState.value.activeOnlineRoomCode
                        ?: _uiState.value.activeOnlineRoom?.roomCode
                    if (!verifiedRoomCode.isNullOrBlank()) {
                        getLeaderboardRepo()?.recordOnlineMatchResult(
                            roomCode = verifiedRoomCode,
                            gameId = GameCatalog.RISK_ID,
                            won = summary.localRank == 1,
                            playerCount = summary.playerCount,
                            rank = summary.localRank,
                            displayName = _uiState.value.localDisplayName.ifBlank { user.displayName ?: summary.localPlayerName },
                            avatarId = _uiState.value.localAvatarId,
                        )
                    }
                }
            }
        }
    }

    fun recordDowMatchCompletion(summary: com.example.games.deadofwinter.viewmodel.DowMatchCompletionSummary) {
        val currentAch = _uiState.value.achievementState
        val evaluated = AchievementEvaluator.evaluateDowMatchEnd(
            playerName = summary.localPlayerName,
            avatarId = _uiState.value.localAvatarId,
            won = summary.won,
            wasBetrayer = summary.wasBetrayer,
            morale = summary.morale,
            zombiesKilled = summary.zombiesKilled,
            existingState = currentAch,
        )
        _uiState.update { state ->
            state.copy(
                achievementState = evaluated.updatedState,
                pendingEndGameAwards = evaluated.newlyUnlocked,
                lastMatchEarnedAwards = evaluated.newlyUnlocked,
            )
        }
        recordMissionEvent(
            MissionEvent.MatchFinished(
                gameId = GameCatalog.DEAD_OF_WINTER_ID,
                won = summary.won,
                completedMonopolies = 0,
                dealsClosed = summary.searches,
                cashSpent = summary.zombiesKilled * 500,
            )
        )
        viewModelScope.launch {
            prefs.saveAchievementState(evaluated.updatedState)
            val storageMode = when (summary.mode) {
                "ONLINE" -> GameMode.ONLINE.name
                "NEARBY_LOCAL" -> GameMode.NEARBY_LOCAL.name
                else -> GameMode.PASS_AND_PLAY.name
            }
            localStorageRepo.recordCompletedMatch(
                matchKey = "dow_${summary.sessionId}",
                gameId = GameCatalog.DEAD_OF_WINTER_ID,
                mode = storageMode,
                playerName = summary.localPlayerName,
                winnerName = summary.winnerNames.joinToString(", "),
                finalCash = (summary.zombiesKilled * 500 + summary.morale * 1000).coerceAtMost(50_000_000),
                rank = summary.localRank.coerceIn(1, 5),
                playerCount = summary.playerCount.coerceIn(1, 5),
                completedBusinesses = summary.zombiesKilled.coerceIn(0, 42),
            )
            val user = currentOnlineUser()
            if (user != null) {
                getFirestoreRepo()?.archiveMatchRecord(
                    MatchRecord(
                        gameId = GameCatalog.DEAD_OF_WINTER_ID,
                        mode = storageMode,
                        playerName = summary.localPlayerName,
                        winnerName = summary.winnerNames.joinToString(", "),
                        finalCash = (summary.zombiesKilled * 500 + summary.morale * 1000).coerceAtMost(50_000_000),
                        rank = summary.localRank.coerceIn(1, 5),
                        playerCount = summary.playerCount.coerceIn(1, 5),
                        completedBusinesses = summary.zombiesKilled.coerceIn(0, 42),
                    )
                )
                if (storageMode == GameMode.ONLINE.name) {
                    val verifiedRoomCode = summary.onlineRoomCode
                        ?: _uiState.value.activeOnlineRoomCode
                        ?: _uiState.value.activeOnlineRoom?.roomCode
                    if (!verifiedRoomCode.isNullOrBlank()) {
                        getLeaderboardRepo()?.recordOnlineMatchResult(
                            roomCode = verifiedRoomCode,
                            gameId = GameCatalog.DEAD_OF_WINTER_ID,
                            won = summary.won,
                            playerCount = summary.playerCount,
                            rank = summary.localRank,
                            displayName = _uiState.value.localDisplayName.ifBlank { user.displayName ?: summary.localPlayerName },
                            avatarId = _uiState.value.localAvatarId,
                        )
                    }
                }
            }
        }
    }

    fun recordShelemMatchCompletion(completion: com.example.games.shelem.viewmodel.ShelemMatchCompletion) {
        val currentAch = _uiState.value.achievementState
        val evaluated = AchievementEvaluator.evaluateShelemMatchEnd(
            playerName = completion.localPlayerName,
            avatarId = _uiState.value.localAvatarId,
            won = completion.wonMatch,
            playerCount = completion.playerCount,
            madeGrandSlam = completion.madeGrandSlam,
            forcedDoubleNegative = completion.forcedDoubleNegative,
            existingState = currentAch,
        )
        _uiState.update { state ->
            state.copy(
                achievementState = evaluated.updatedState,
                pendingEndGameAwards = evaluated.newlyUnlocked,
                lastMatchEarnedAwards = evaluated.newlyUnlocked,
            )
        }
        viewModelScope.launch {
            prefs.saveAchievementState(evaluated.updatedState)
            val storageMode = when (completion.mode) {
                com.example.games.shelem.model.ShelemPlayMode.ONLINE -> GameMode.ONLINE.name
                com.example.games.shelem.model.ShelemPlayMode.NEARBY -> GameMode.NEARBY_LOCAL.name
                com.example.games.shelem.model.ShelemPlayMode.PASS_AND_PLAY -> GameMode.PASS_AND_PLAY.name
            }
            localStorageRepo.recordCompletedMatch(
                matchKey = "shelem_${completion.sessionId}",
                gameId = GameCatalog.SHELEM_ID,
                mode = storageMode,
                playerName = completion.localPlayerName,
                winnerName = completion.winnerName,
                finalCash = completion.finalScore.coerceAtLeast(0),
                rank = completion.localRank.coerceIn(1, 5),
                playerCount = completion.playerCount.coerceIn(3, 5),
                completedBusinesses = 0,
            )
            val user = currentOnlineUser()
            if (user != null) {
                getFirestoreRepo()?.archiveMatchRecord(
                    MatchRecord(
                        gameId = GameCatalog.SHELEM_ID,
                        mode = storageMode,
                        playerName = completion.localPlayerName,
                        winnerName = completion.winnerName,
                        finalCash = completion.finalScore.coerceAtLeast(0),
                        rank = completion.localRank.coerceIn(1, 5),
                        playerCount = completion.playerCount.coerceIn(3, 5),
                        completedBusinesses = 0,
                    ),
                )
                if (storageMode == GameMode.ONLINE.name) {
                    val verifiedRoomCode = completion.onlineRoomCode
                        ?: _uiState.value.activeOnlineRoomCode
                        ?: _uiState.value.activeOnlineRoom?.roomCode
                    if (!verifiedRoomCode.isNullOrBlank()) {
                        getLeaderboardRepo()?.recordOnlineMatchResult(
                            roomCode = verifiedRoomCode,
                            gameId = GameCatalog.SHELEM_ID,
                            won = completion.wonMatch,
                            playerCount = completion.playerCount,
                            rank = completion.localRank,
                            displayName = _uiState.value.localDisplayName.ifBlank { user.displayName ?: completion.localPlayerName },
                            avatarId = _uiState.value.localAvatarId,
                        )
                    }
                }
            }
        }
    }

    fun recordHokmMatchCompletion(completion: com.example.games.hokm.viewmodel.HokmMatchCompletion) {
        val currentAch = _uiState.value.achievementState
        val evaluated = AchievementEvaluator.evaluateHokmMatchEnd(
            playerName = completion.localPlayerName,
            avatarId = _uiState.value.localAvatarId,
            won = completion.wonMatch,
            wonWithKot = completion.wonWithKot,
            wonWithHakemKoti = completion.wonWithHakemKoti,
            wonWithBaam = completion.wonWithBaam,
            wonNoTrumpHand = completion.wonNoTrumpHand,
            existingState = currentAch,
        )
        _uiState.update { state ->
            state.copy(
                achievementState = evaluated.updatedState,
                pendingEndGameAwards = evaluated.newlyUnlocked,
                lastMatchEarnedAwards = evaluated.newlyUnlocked,
            )
        }
        viewModelScope.launch {
            prefs.saveAchievementState(evaluated.updatedState)
            val storageMode = when (completion.mode) {
                com.example.games.hokm.model.HokmPlayMode.ONLINE -> GameMode.ONLINE.name
                com.example.games.hokm.model.HokmPlayMode.NEARBY -> GameMode.NEARBY_LOCAL.name
                com.example.games.hokm.model.HokmPlayMode.PASS_AND_PLAY -> GameMode.PASS_AND_PLAY.name
            }
            localStorageRepo.recordCompletedMatch(
                matchKey = "hokm_${completion.sessionId}",
                gameId = GameCatalog.HOKM_ID,
                mode = storageMode,
                playerName = completion.localPlayerName,
                winnerName = completion.winnerName,
                finalCash = completion.localTeamScore.coerceAtLeast(0),
                rank = completion.localRank.coerceIn(1, 4),
                playerCount = 4,
                completedBusinesses = 0,
            )
            val detailedRecord = completion.matchRecord ?: com.example.games.hokm.stats.HokmMatchRecord(
                matchId = completion.sessionId,
                mode = completion.mode,
                localPlayerName = completion.localPlayerName,
                winnerName = completion.winnerName,
                wonMatch = completion.wonMatch,
                localTeamScore = completion.localTeamScore.coerceAtLeast(0),
                kotWins = if (completion.wonWithKot) 1 else 0,
                hakemKotiWins = if (completion.wonWithHakemKoti) 1 else 0,
                baamWins = if (completion.wonWithBaam) 1 else 0,
                sarasHandsWon = if (completion.wonNoTrumpHand) 1 else 0,
            )
            hokmStatsStore.recordMatch(detailedRecord)
            val user = currentOnlineUser()
            if (user != null) {
                getFirestoreRepo()?.archiveMatchRecord(
                    MatchRecord(
                        gameId = GameCatalog.HOKM_ID,
                        mode = storageMode,
                        playerName = completion.localPlayerName,
                        winnerName = completion.winnerName,
                        finalCash = completion.localTeamScore.coerceAtLeast(0),
                        rank = completion.localRank.coerceIn(1, 4),
                        playerCount = 4,
                        completedBusinesses = 0,
                    ),
                )
                getFirestoreRepo()?.archiveHokmMatchRecord(detailedRecord)?.onSuccess {
                    hokmStatsStore.markSyncedToCloud(detailedRecord.matchId)
                }
                if (storageMode == GameMode.ONLINE.name) {
                    val verifiedRoomCode = completion.onlineRoomCode
                        ?: _uiState.value.activeOnlineRoomCode
                        ?: _uiState.value.activeOnlineRoom?.roomCode
                    if (!verifiedRoomCode.isNullOrBlank()) {
                        getLeaderboardRepo()?.recordOnlineMatchResult(
                            roomCode = verifiedRoomCode,
                            gameId = GameCatalog.HOKM_ID,
                            won = completion.wonMatch,
                            playerCount = 4,
                            rank = completion.localRank.coerceIn(1, 4),
                            displayName = _uiState.value.localDisplayName.ifBlank { user.displayName ?: completion.localPlayerName },
                            avatarId = _uiState.value.localAvatarId,
                        )
                    }
                }
            }
        }
    }

    fun recordHeartsMatchCompletion(completion: com.example.games.hearts.viewmodel.HeartsMatchCompletion) {
        val currentAch = _uiState.value.achievementState
        val evaluated = AchievementEvaluator.evaluateHeartsMatchEnd(
            playerName = completion.localPlayerName,
            avatarId = _uiState.value.localAvatarId,
            won = completion.wonMatch,
            cleanZeroHand = completion.cleanZeroHand,
            dodgedQueenEntireMatch = completion.dodgedQueenEntireMatch,
            shotTheMoon = completion.shotTheMoon,
            capturedJackOfDiamonds = completion.capturedJackOfDiamonds,
            existingState = currentAch,
        )
        _uiState.update { state ->
            state.copy(
                achievementState = evaluated.updatedState,
                pendingEndGameAwards = evaluated.newlyUnlocked,
                lastMatchEarnedAwards = evaluated.newlyUnlocked,
            )
        }
        viewModelScope.launch {
            prefs.saveAchievementState(evaluated.updatedState)
            val storageMode = when (completion.mode) {
                com.example.games.hearts.model.HeartsPlayMode.ONLINE -> GameMode.ONLINE.name
                com.example.games.hearts.model.HeartsPlayMode.NEARBY -> GameMode.NEARBY_LOCAL.name
                com.example.games.hearts.model.HeartsPlayMode.PASS_AND_PLAY -> GameMode.PASS_AND_PLAY.name
            }
            val heartsPlayerCount = completion.playerCount.coerceIn(2, 10)
            localStorageRepo.recordCompletedMatch(
                matchKey = "hearts_${completion.sessionId}",
                gameId = GameCatalog.HEARTS_ID,
                mode = storageMode,
                playerName = completion.localPlayerName,
                winnerName = completion.winnerName,
                finalCash = completion.localTotalScore.coerceAtLeast(0),
                rank = completion.localRank.coerceIn(1, heartsPlayerCount),
                playerCount = heartsPlayerCount,
                completedBusinesses = 0,
            )
            val user = currentOnlineUser()
            if (user != null) {
                getFirestoreRepo()?.archiveMatchRecord(
                    MatchRecord(
                        gameId = GameCatalog.HEARTS_ID,
                        mode = storageMode,
                        playerName = completion.localPlayerName,
                        winnerName = completion.winnerName,
                        finalCash = completion.localTotalScore.coerceAtLeast(0),
                        rank = completion.localRank.coerceIn(1, heartsPlayerCount),
                        playerCount = heartsPlayerCount,
                        completedBusinesses = 0,
                    ),
                )
                if (storageMode == GameMode.ONLINE.name) {
                    val verifiedRoomCode = completion.onlineRoomCode
                        ?: _uiState.value.activeOnlineRoomCode
                        ?: _uiState.value.activeOnlineRoom?.roomCode
                    if (!verifiedRoomCode.isNullOrBlank()) {
                        getLeaderboardRepo()?.recordOnlineMatchResult(
                            roomCode = verifiedRoomCode,
                            gameId = GameCatalog.HEARTS_ID,
                            won = completion.wonMatch,
                            playerCount = heartsPlayerCount,
                            rank = completion.localRank.coerceIn(1, heartsPlayerCount),
                            displayName = _uiState.value.localDisplayName.ifBlank { user.displayName ?: completion.localPlayerName },
                            avatarId = _uiState.value.localAvatarId,
                        )
                    }
                }
            }
        }
    }

    fun recordHaftKhabisMatchCompletion(completion: com.example.games.haftkhabis.viewmodel.HaftKhabisMatchCompletion) {
        val currentAch = _uiState.value.achievementState
        val evaluated = AchievementEvaluator.evaluateHaftKhabisMatchEnd(
            playerName = completion.localPlayerName,
            avatarId = _uiState.value.localAvatarId,
            won = completion.wonMatch,
            chainedEvilSeven = completion.maxSevenStackPlayed,
            caughtTakKartOpponent = completion.catchesMade > 0,
            neverDrewSevenPenalty = completion.survivedBigSevenAndWon,
            wonWithSpecialCard = completion.wonWithJackOrTwo,
            existingState = currentAch,
        )
        _uiState.update { state ->
            state.copy(
                achievementState = evaluated.updatedState,
                pendingEndGameAwards = evaluated.newlyUnlocked,
                lastMatchEarnedAwards = evaluated.newlyUnlocked,
            )
        }
        viewModelScope.launch {
            prefs.saveAchievementState(evaluated.updatedState)
            val storageMode = when (completion.mode) {
                com.example.games.haftkhabis.model.HaftKhabisPlayMode.ONLINE -> GameMode.ONLINE.name
                com.example.games.haftkhabis.model.HaftKhabisPlayMode.NEARBY -> GameMode.NEARBY_LOCAL.name
                com.example.games.haftkhabis.model.HaftKhabisPlayMode.PASS_AND_PLAY -> GameMode.PASS_AND_PLAY.name
            }
            val haftKhabisPlayerCount = completion.playerCount.coerceIn(2, 5)
            localStorageRepo.recordCompletedMatch(
                matchKey = "haft_khabis_${completion.sessionId}",
                gameId = GameCatalog.HAFT_KHABIS_ID,
                mode = storageMode,
                playerName = completion.localPlayerName,
                winnerName = completion.winnerName,
                finalCash = completion.localTotalPoints.coerceAtLeast(0),
                rank = completion.localRank.coerceIn(1, haftKhabisPlayerCount),
                playerCount = haftKhabisPlayerCount,
                completedBusinesses = 0,
            )
            val user = currentOnlineUser()
            if (user != null) {
                getFirestoreRepo()?.archiveMatchRecord(
                    MatchRecord(
                        gameId = GameCatalog.HAFT_KHABIS_ID,
                        mode = storageMode,
                        playerName = completion.localPlayerName,
                        winnerName = completion.winnerName,
                        finalCash = completion.localTotalPoints.coerceAtLeast(0),
                        rank = completion.localRank.coerceIn(1, haftKhabisPlayerCount),
                        playerCount = haftKhabisPlayerCount,
                        completedBusinesses = 0,
                    ),
                )
                if (storageMode == GameMode.ONLINE.name) {
                    val verifiedRoomCode = completion.onlineRoomCode
                        ?: _uiState.value.activeOnlineRoomCode
                        ?: _uiState.value.activeOnlineRoom?.roomCode
                    if (!verifiedRoomCode.isNullOrBlank()) {
                        getLeaderboardRepo()?.recordOnlineMatchResult(
                            roomCode = verifiedRoomCode,
                            gameId = GameCatalog.HAFT_KHABIS_ID,
                            won = completion.wonMatch,
                            playerCount = haftKhabisPlayerCount,
                            rank = completion.localRank.coerceIn(1, haftKhabisPlayerCount),
                            displayName = _uiState.value.localDisplayName.ifBlank { user.displayName ?: completion.localPlayerName },
                            avatarId = _uiState.value.localAvatarId,
                        )
                    }
                }
            }
        }
    }

    fun recordMonopolyMatchCompletion(completion: com.example.games.monopoly.viewmodel.MonopolyMatchCompletion) {
        val currentAch = _uiState.value.achievementState
        val evaluated = AchievementEvaluator.evaluateMonopolyMatchEnd(
            playerName = completion.localPlayerName,
            avatarId = _uiState.value.localAvatarId,
            won = completion.wonMatch,
            auctionsWon = completion.auctionsWon,
            highestHotelsOwned = completion.highestHotelsOwned,
            ownedRailroads = completion.ownedRailroads,
            everMortgaged = completion.everMortgaged,
            existingState = currentAch,
        )
        _uiState.update { state ->
            state.copy(
                achievementState = evaluated.updatedState,
                pendingEndGameAwards = evaluated.newlyUnlocked,
                lastMatchEarnedAwards = evaluated.newlyUnlocked,
            )
        }
        viewModelScope.launch {
            prefs.saveAchievementState(evaluated.updatedState)
            val storageMode = when (completion.mode) {
                com.example.core.registry.GuildPlayMode.ONLINE -> GameMode.ONLINE.name
                com.example.core.registry.GuildPlayMode.NEARBY_LOCAL -> GameMode.NEARBY_LOCAL.name
                com.example.core.registry.GuildPlayMode.PASS_AND_PLAY -> GameMode.PASS_AND_PLAY.name
            }
            localStorageRepo.recordCompletedMatch(
                matchKey = "monopoly_${completion.matchId}",
                gameId = GameCatalog.MONOPOLY_ID,
                mode = storageMode,
                playerName = completion.localPlayerName,
                winnerName = completion.winnerName,
                finalCash = completion.localNetWorth.coerceAtLeast(0),
                rank = completion.localRank.coerceIn(1, 6),
                playerCount = completion.playerCount.coerceIn(2, 6),
                completedBusinesses = completion.highestHotelsOwned.coerceAtLeast(0),
            )
            val user = currentOnlineUser()
            if (user != null) {
                getFirestoreRepo()?.archiveMatchRecord(
                    MatchRecord(
                        gameId = GameCatalog.MONOPOLY_ID,
                        mode = storageMode,
                        playerName = completion.localPlayerName,
                        winnerName = completion.winnerName,
                        finalCash = completion.localNetWorth.coerceAtLeast(0),
                        rank = completion.localRank.coerceIn(1, 6),
                        playerCount = completion.playerCount.coerceIn(2, 6),
                        completedBusinesses = completion.highestHotelsOwned.coerceAtLeast(0),
                    ),
                )
                if (storageMode == GameMode.ONLINE.name) {
                    val verifiedRoomCode = completion.onlineRoomCode
                        ?: _uiState.value.activeOnlineRoomCode
                        ?: _uiState.value.activeOnlineRoom?.roomCode
                    if (!verifiedRoomCode.isNullOrBlank()) {
                        getLeaderboardRepo()?.recordOnlineMatchResult(
                            roomCode = verifiedRoomCode,
                            gameId = GameCatalog.MONOPOLY_ID,
                            won = completion.wonMatch,
                            playerCount = completion.playerCount.coerceIn(2, 6),
                            rank = completion.localRank.coerceIn(1, 6),
                            displayName = _uiState.value.localDisplayName.ifBlank { user.displayName ?: completion.localPlayerName },
                            avatarId = _uiState.value.localAvatarId,
                        )
                    }
                }
            }
        }
    }

    fun recordWingspanMatchCompletion(completion: com.example.games.wingspan.viewmodel.WingspanMatchCompletion) {
        val currentAch = _uiState.value.achievementState
        val evaluated = AchievementEvaluator.evaluateWingspanMatchEnd(
            playerName = completion.localPlayerName,
            avatarId = completion.localAvatarId,
            won = completion.wonMatch,
            totalVp = completion.localTotalVp,
            playerCount = completion.playerCount,
            allExpansions = completion.allExpansions,
            existingState = currentAch,
        )
        _uiState.update { state ->
            state.copy(
                achievementState = evaluated.updatedState,
                pendingEndGameAwards = evaluated.newlyUnlocked,
                lastMatchEarnedAwards = evaluated.newlyUnlocked,
            )
        }
        viewModelScope.launch {
            prefs.saveAchievementState(evaluated.updatedState)
            val storageMode = when (completion.mode) {
                com.example.core.registry.GuildPlayMode.ONLINE -> GameMode.ONLINE.name
                com.example.core.registry.GuildPlayMode.NEARBY_LOCAL -> GameMode.NEARBY_LOCAL.name
                com.example.core.registry.GuildPlayMode.PASS_AND_PLAY -> GameMode.PASS_AND_PLAY.name
            }
            val wingspanPlayerCount = completion.playerCount.coerceIn(1, 5)
            localStorageRepo.recordCompletedMatch(
                matchKey = "wingspan_${completion.matchId}",
                gameId = GameCatalog.WINGSPAN_ID,
                mode = storageMode,
                playerName = completion.localPlayerName,
                winnerName = completion.winnerName,
                finalCash = completion.localTotalVp.coerceAtLeast(0),
                rank = completion.localRank.coerceIn(1, wingspanPlayerCount),
                playerCount = wingspanPlayerCount,
                completedBusinesses = completion.birdsPlaced.coerceIn(0, 42),
            )
            val user = currentOnlineUser()
            if (user != null) {
                getFirestoreRepo()?.archiveMatchRecord(
                    MatchRecord(
                        gameId = GameCatalog.WINGSPAN_ID,
                        mode = storageMode,
                        playerName = completion.localPlayerName,
                        winnerName = completion.winnerName,
                        finalCash = completion.localTotalVp.coerceAtLeast(0),
                        rank = completion.localRank.coerceIn(1, wingspanPlayerCount),
                        playerCount = wingspanPlayerCount,
                        completedBusinesses = completion.birdsPlaced.coerceIn(0, 42),
                    ),
                )
                if (storageMode == GameMode.ONLINE.name) {
                    val verifiedRoomCode = completion.onlineRoomCode
                        ?: _uiState.value.activeOnlineRoomCode
                        ?: _uiState.value.activeOnlineRoom?.roomCode
                    if (!verifiedRoomCode.isNullOrBlank()) {
                        getLeaderboardRepo()?.recordOnlineMatchResult(
                            roomCode = verifiedRoomCode,
                            gameId = GameCatalog.WINGSPAN_ID,
                            won = completion.wonMatch,
                            playerCount = wingspanPlayerCount,
                            rank = completion.localRank.coerceIn(1, wingspanPlayerCount),
                            displayName = _uiState.value.localDisplayName.ifBlank { user.displayName ?: completion.localPlayerName },
                            avatarId = _uiState.value.localAvatarId,
                        )
                    }
                }
            }
        }
    }

    fun recordPowerGridMatchCompletion(completion: com.example.games.powergrid.viewmodel.PowerGridMatchCompletion) {
        val currentAch = _uiState.value.achievementState
        val evaluated = AchievementEvaluator.evaluatePowerGridMatchEnd(
            playerName = completion.localPlayerName,
            avatarId = completion.localAvatarId,
            won = completion.wonMatch,
            localPowerableCities = completion.localPowerableCities,
            localMoney = completion.localMoney,
            playerCount = completion.playerCount,
            modulesCount = completion.modulesUsed.size,
            existingState = currentAch,
        )
        _uiState.update { state ->
            state.copy(
                achievementState = evaluated.updatedState,
                pendingEndGameAwards = evaluated.newlyUnlocked,
                lastMatchEarnedAwards = evaluated.newlyUnlocked,
            )
        }
        viewModelScope.launch {
            prefs.saveAchievementState(evaluated.updatedState)
            val storageMode = when (completion.mode) {
                com.example.core.registry.GuildPlayMode.ONLINE -> GameMode.ONLINE.name
                com.example.core.registry.GuildPlayMode.NEARBY_LOCAL -> GameMode.NEARBY_LOCAL.name
                com.example.core.registry.GuildPlayMode.PASS_AND_PLAY -> GameMode.PASS_AND_PLAY.name
            }
            val powerGridPlayerCount = completion.playerCount.coerceIn(2, 6)
            val poweredCities = completion.localPowerableCities.coerceIn(0, 42)
            localStorageRepo.recordCompletedMatch(
                matchKey = "powergrid_${completion.matchId}",
                gameId = GameCatalog.POWERGRID_ID,
                mode = storageMode,
                playerName = completion.localPlayerName,
                winnerName = completion.winnerName,
                finalCash = poweredCities,
                rank = completion.localRank.coerceIn(1, powerGridPlayerCount),
                playerCount = powerGridPlayerCount,
                completedBusinesses = completion.localCities.coerceIn(0, 42),
            )
            val user = currentOnlineUser()
            if (user != null) {
                getFirestoreRepo()?.archiveMatchRecord(
                    MatchRecord(
                        gameId = GameCatalog.POWERGRID_ID,
                        mode = storageMode,
                        playerName = completion.localPlayerName,
                        winnerName = completion.winnerName,
                        finalCash = poweredCities,
                        rank = completion.localRank.coerceIn(1, powerGridPlayerCount),
                        playerCount = powerGridPlayerCount,
                        completedBusinesses = completion.localCities.coerceIn(0, 42),
                    ),
                )
                if (storageMode == GameMode.ONLINE.name) {
                    val verifiedRoomCode = completion.onlineRoomCode
                        ?: _uiState.value.activeOnlineRoomCode
                        ?: _uiState.value.activeOnlineRoom?.roomCode
                    if (!verifiedRoomCode.isNullOrBlank()) {
                        getLeaderboardRepo()?.recordOnlineMatchResult(
                            roomCode = verifiedRoomCode,
                            gameId = GameCatalog.POWERGRID_ID,
                            won = completion.wonMatch,
                            playerCount = powerGridPlayerCount,
                            rank = completion.localRank.coerceIn(1, powerGridPlayerCount),
                            displayName = _uiState.value.localDisplayName.ifBlank { user.displayName ?: completion.localPlayerName },
                            avatarId = _uiState.value.localAvatarId,
                        )
                    }
                }
            }
        }
    }

    fun recordCatanMatchCompletion(completion: com.example.games.catan.viewmodel.CatanMatchCompletion) {
        val currentAch = _uiState.value.achievementState
        val evaluated = AchievementEvaluator.evaluateCatanMatchEnd(
            playerName = completion.localPlayerName,
            avatarId = completion.localAvatarId,
            won = completion.wonMatch,
            hadLongestRoad = completion.hadLongestRoad,
            hadLargestArmy = completion.hadLargestArmy,
            citiesBuilt = completion.citiesBuilt,
            tradesCompleted = completion.tradesCompleted,
            existingState = currentAch,
        )
        _uiState.update { state ->
            state.copy(
                achievementState = evaluated.updatedState,
                pendingEndGameAwards = evaluated.newlyUnlocked,
                lastMatchEarnedAwards = evaluated.newlyUnlocked,
            )
        }
        viewModelScope.launch {
            prefs.saveAchievementState(evaluated.updatedState)
            val storageMode = when (completion.mode) {
                com.example.core.registry.GuildPlayMode.ONLINE -> GameMode.ONLINE.name
                com.example.core.registry.GuildPlayMode.NEARBY_LOCAL -> GameMode.NEARBY_LOCAL.name
                com.example.core.registry.GuildPlayMode.PASS_AND_PLAY -> GameMode.PASS_AND_PLAY.name
            }
            val catanPlayerCount = completion.playerCount.coerceIn(3, 6)
            localStorageRepo.recordCompletedMatch(
                matchKey = "catan_${completion.matchId}",
                gameId = GameCatalog.CATAN_ID,
                mode = storageMode,
                playerName = completion.localPlayerName,
                winnerName = completion.winnerName,
                finalCash = completion.localVictoryPoints.coerceAtLeast(0),
                rank = completion.localRank.coerceIn(1, catanPlayerCount),
                playerCount = catanPlayerCount,
                completedBusinesses = completion.citiesBuilt.coerceAtLeast(0),
            )
            val user = currentOnlineUser()
            if (user != null) {
                getFirestoreRepo()?.archiveMatchRecord(
                    MatchRecord(
                        gameId = GameCatalog.CATAN_ID,
                        mode = storageMode,
                        playerName = completion.localPlayerName,
                        winnerName = completion.winnerName,
                        finalCash = completion.localVictoryPoints.coerceAtLeast(0),
                        rank = completion.localRank.coerceIn(1, catanPlayerCount),
                        playerCount = catanPlayerCount,
                        completedBusinesses = completion.citiesBuilt.coerceAtLeast(0),
                    ),
                )
                if (storageMode == GameMode.ONLINE.name) {
                    val verifiedRoomCode = completion.onlineRoomCode
                        ?: _uiState.value.activeOnlineRoomCode
                        ?: _uiState.value.activeOnlineRoom?.roomCode
                    if (!verifiedRoomCode.isNullOrBlank()) {
                        getLeaderboardRepo()?.recordOnlineMatchResult(
                            roomCode = verifiedRoomCode,
                            gameId = GameCatalog.CATAN_ID,
                            won = completion.wonMatch,
                            playerCount = catanPlayerCount,
                            rank = completion.localRank.coerceIn(1, catanPlayerCount),
                            displayName = _uiState.value.localDisplayName.ifBlank { user.displayName ?: completion.localPlayerName },
                            avatarId = _uiState.value.localAvatarId,
                        )
                    }
                }
            }
        }
    }

    fun recordMarsMatchCompletion(summary: com.example.games.mars.viewmodel.MarsMatchCompletionSummary) {
        val currentAch = _uiState.value.achievementState
        val evaluated = AchievementEvaluator.evaluateMarsMatchEnd(
            playerName = summary.localPlayerName,
            avatarId = _uiState.value.localAvatarId,
            won = summary.wonMatch,
            isSolo = summary.isSolo,
            localVp = summary.localVp,
            localTr = summary.localTr,
            existingState = currentAch,
        )
        _uiState.update { state ->
            state.copy(
                achievementState = evaluated.updatedState,
                pendingEndGameAwards = evaluated.newlyUnlocked,
                lastMatchEarnedAwards = evaluated.newlyUnlocked,
            )
        }
        viewModelScope.launch {
            prefs.saveAchievementState(evaluated.updatedState)
            val storageMode = when (summary.mode) {
                "ONLINE" -> GameMode.ONLINE.name
                "NEARBY_LOCAL" -> GameMode.NEARBY_LOCAL.name
                else -> GameMode.PASS_AND_PLAY.name
            }
            localStorageRepo.recordCompletedMatch(
                matchKey = "mars_${summary.sessionId}",
                gameId = GameCatalog.MARS_ID,
                mode = storageMode,
                playerName = summary.localPlayerName,
                winnerName = summary.winnerName,
                finalCash = summary.localVp * 1000,
                rank = summary.localRank,
                playerCount = summary.playerCount.coerceIn(1, 5),
                completedBusinesses = summary.localTr.coerceIn(0, 42),
            )
            val user = currentOnlineUser()
            if (user != null) {
                getFirestoreRepo()?.archiveMatchRecord(
                    MatchRecord(
                        gameId = GameCatalog.MARS_ID,
                        mode = storageMode,
                        playerName = summary.localPlayerName,
                        winnerName = summary.winnerName,
                        finalCash = summary.localVp * 1000,
                        rank = summary.localRank,
                        playerCount = summary.playerCount.coerceIn(1, 5),
                        completedBusinesses = summary.localTr.coerceIn(0, 42),
                    )
                )
                if (storageMode == GameMode.ONLINE.name && !summary.isSolo) {
                    val verifiedRoomCode = summary.onlineRoomCode
                        ?: _uiState.value.activeOnlineRoomCode
                        ?: _uiState.value.activeOnlineRoom?.roomCode
                    if (!verifiedRoomCode.isNullOrBlank()) {
                        getLeaderboardRepo()?.recordOnlineMatchResult(
                            roomCode = verifiedRoomCode,
                            gameId = GameCatalog.MARS_ID,
                            won = summary.wonMatch,
                            playerCount = summary.playerCount,
                            rank = summary.localRank,
                            displayName = _uiState.value.localDisplayName.ifBlank { user.displayName ?: summary.localPlayerName },
                            avatarId = _uiState.value.localAvatarId,
                        )
                    }
                }
            }
        }
    }

    fun dismissMissionCelebration() {
        _uiState.update { it.copy(activeMissionCelebration = null) }
    }

    fun refreshDailyMissionsIfNewDay() {
        val current = _uiState.value.dailyMissionsState
        val ensured = DailyMissionManager.ensureDailyMissions(current)
        if (ensured != current) {
            _uiState.update { it.copy(dailyMissionsState = ensured) }
            if (currentOnlineUser() != null) {
                viewModelScope.launch {
                    prefs.saveDailyMissionsState(ensured)
                    syncDailyMissionsToCloud(ensured)
                }
            }
        }
        // Also refresh UTC daily free coin status in case UTC midnight rolled over
        _uiState.update { cur ->
            val refreshedStatus = DailyCoinSchedule.computeStatus(
                claims = cur.dailyCoinStatus.recentClaims,
            )
            if (refreshedStatus != cur.dailyCoinStatus) cur.copy(dailyCoinStatus = refreshedStatus) else cur
        }
    }

    fun claimDailyMission(templateId: String) {
        val uid = currentOnlineUser()?.uid?.takeIf { it.isNotBlank() }
        if (uid == null) {
            postBanner("Sign in with Google to earn Guild Coins and claim Daily Missions.")
            return
        }
        val repo = getMissionsRepo() ?: return
        val current = _uiState.value.dailyMissionsState
        val slotIndex = current.missions.indexOfFirst { it.templateId == templateId }.coerceIn(0, 2)
        val result = DailyMissionManager.claimMission(current, templateId) ?: return
        val (nextState, rewardCoins) = result
        val template = DailyMissionCatalog.byId(templateId) ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isMissionsCloudLoading = true, missionsCloudError = null) }
            val syncRes = repo.syncDailyMissions(current, knownRemoteExists = remoteMissionsDocExists)
            if (syncRes.isFailure) {
                _uiState.update {
                    it.copy(
                        isMissionsCloudLoading = false,
                        missionsCloudError = syncRes.exceptionOrNull()?.message ?: "Could not sync mission progress before claiming.",
                    )
                }
                return@launch
            }
            remoteMissionsDocExists = true
            repo.claimMissionAtomically(
                nextState = nextState,
                template = template,
                slotIndex = slotIndex,
            ).onSuccess {
                soundManager.play(BoardSfx.TRADE_ACCEPTED)
                prefs.saveDailyMissionsState(nextState)
                _uiState.update { state ->
                    val existing = state.activeMissionCelebration
                    val reuseId = if (existing != null && existing.templateId == templateId && !existing.isDailyChest) {
                        existing.id
                    } else {
                        UUID.randomUUID().toString()
                    }
                    state.copy(
                        dailyMissionsState = nextState,
                        isMissionsCloudLoading = false,
                        missionsCloudSynced = true,
                        missionsCloudError = null,
                        activeMissionCelebration = MissionCelebrationEvent(
                            id = reuseId,
                            stage = MissionCelebrationStage.REWARD_COLLECTING,
                            templateId = template.id,
                            gameId = template.gameId,
                            titleEn = template.titleEn,
                            titleFa = template.titleFa,
                            rewardCoins = rewardCoins,
                            previousCoins = current.guildCoins,
                            newCoins = nextState.guildCoins,
                            isDailyChest = false,
                            streakDays = nextState.effectiveStreakDays(),
                        ),
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isMissionsCloudLoading = false,
                        missionsCloudError = err.message ?: "Server rejected mission claim.",
                    )
                }
            }
        }
    }

    fun claimDailyChestBonus() {
        val uid = currentOnlineUser()?.uid?.takeIf { it.isNotBlank() }
        if (uid == null) {
            postBanner("Sign in with Google to claim the Daily Chest.")
            return
        }
        val repo = getMissionsRepo() ?: return
        val current = _uiState.value.dailyMissionsState
        val result = DailyMissionManager.claimDailyChestBonus(current) ?: return
        val (nextState, bonusCoins) = result

        viewModelScope.launch {
            _uiState.update { it.copy(isMissionsCloudLoading = true, missionsCloudError = null) }
            if (!remoteMissionsDocExists) {
                val initRes = repo.syncDailyMissions(current, knownRemoteExists = false)
                if (initRes.isFailure) {
                    _uiState.update {
                        it.copy(
                            isMissionsCloudLoading = false,
                            missionsCloudError = initRes.exceptionOrNull()?.message ?: "Could not initialize cloud wallet.",
                        )
                    }
                    return@launch
                }
                remoteMissionsDocExists = true
            }
            repo.claimDailyChestAtomically(
                nextState = nextState,
            ).onSuccess {
                soundManager.play(BoardSfx.MILESTONE_FANFARE)
                prefs.saveDailyMissionsState(nextState)
                _uiState.update { state ->
                    state.copy(
                        dailyMissionsState = nextState,
                        isMissionsCloudLoading = false,
                        missionsCloudSynced = true,
                        missionsCloudError = null,
                        activeMissionCelebration = MissionCelebrationEvent(
                            stage = MissionCelebrationStage.REWARD_COLLECTING,
                            templateId = "daily_chest_bonus",
                            gameId = DailyMissionCatalog.ANY_GAME_ID,
                            titleEn = "Daily Chest Bonus",
                            titleFa = "صندوقچه جایزه روزانه",
                            rewardCoins = bonusCoins,
                            previousCoins = current.guildCoins,
                            newCoins = nextState.guildCoins,
                            isDailyChest = true,
                            streakDays = nextState.effectiveStreakDays(),
                        ),
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isMissionsCloudLoading = false,
                        missionsCloudError = err.message ?: "Server rejected Daily Chest claim.",
                    )
                }
            }
        }
    }

    fun claimDailyFreeCoins() {
        val uid = currentOnlineUser()?.uid?.takeIf { it.isNotBlank() }
        if (uid == null) {
            postBanner("Sign in with Google to claim Daily Free Coins.")
            return
        }
        val dailyCoinRepo = getDailyCoinRepo() ?: return
        val missionsRepo = getMissionsRepo() ?: return
        val cur = _uiState.value
        if (cur.isClaimingDailyCoin || cur.dailyCoinStatus.claimedToday) return

        viewModelScope.launch {
            _uiState.update { it.copy(isClaimingDailyCoin = true, dailyCoinError = null) }
            if (!remoteMissionsDocExists) {
                val ensured = DailyMissionManager.ensureDailyMissions(cur.dailyMissionsState)
                val initRes = missionsRepo.syncDailyMissions(ensured, knownRemoteExists = false)
                if (initRes.isFailure) {
                    _uiState.update {
                        it.copy(
                            isClaimingDailyCoin = false,
                            dailyCoinError = initRes.exceptionOrNull()?.message ?: "Could not initialize Guild Wallet.",
                        )
                    }
                    return@launch
                }
                remoteMissionsDocExists = true
            }
            val currentCoins = _uiState.value.dailyMissionsState.guildCoins
            dailyCoinRepo.claimTodayFreeCoins(
                fallbackMissionsState = _uiState.value.dailyMissionsState,
            ).onSuccess { award ->
                soundManager.play(BoardSfx.MILESTONE_FANFARE)
                _uiState.update { state ->
                    val updatedCoins = state.dailyMissionsState.guildCoins + award.coinsAwarded
                    state.copy(
                        isClaimingDailyCoin = false,
                        dailyCoinError = null,
                        dailyMissionsState = state.dailyMissionsState.copy(guildCoins = updatedCoins),
                        activeMissionCelebration = MissionCelebrationEvent(
                            stage = MissionCelebrationStage.REWARD_COLLECTING,
                            templateId = "daily_free_coin_day_${award.streakDay}",
                            gameId = DailyMissionCatalog.ANY_GAME_ID,
                            titleEn = "Daily Free Coins (Day ${award.streakDay})",
                            titleFa = "سکه رایگان روزانه (روز ${award.streakDay})",
                            rewardCoins = award.coinsAwarded,
                            previousCoins = currentCoins,
                            newCoins = updatedCoins,
                            isDailyChest = false,
                            streakDays = award.streakDay,
                        ),
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isClaimingDailyCoin = false,
                        dailyCoinError = err.message ?: "Could not claim daily free coins.",
                    )
                }
            }
        }
    }

    fun rerollDailyMissions() {
        if (currentOnlineUser() == null) {
            postBanner("Sign in with Google to shuffle Daily Missions.")
            return
        }
        val current = _uiState.value.dailyMissionsState
        if (!current.canRerollToday) return
        val nextState = DailyMissionManager.rerollUnclaimedMissions(current)
        soundManager.play(BoardSfx.DRAW_TILES)
        _uiState.update { it.copy(dailyMissionsState = nextState) }
        viewModelScope.launch {
            prefs.saveDailyMissionsState(nextState)
            syncDailyMissionsToCloud(nextState)
        }
    }

    private suspend fun syncDailyMissionsToCloud(state: DailyMissionsState) {
        val repo = getMissionsRepo() ?: return
        if (currentOnlineUser()?.uid.isNullOrBlank()) return
        repo.syncDailyMissions(
            state = state,
            knownRemoteExists = remoteMissionsDocExists,
        ).onSuccess {
            remoteMissionsDocExists = true
            _uiState.update { it.copy(missionsCloudSynced = true, missionsCloudError = null) }
        }.onFailure { err ->
            _uiState.update { it.copy(missionsCloudError = err.message) }
        }
    }

    fun refreshMissionsFromCloud() {
        refreshDailyMissionsIfNewDay()
        val uid = currentOnlineUser()?.uid?.takeIf { it.isNotBlank() } ?: return
        startMissionsObserversForSignedInUser(uid)
        startDailyCoinObserver(uid)
    }

    private fun startMissionsObserversForSignedInUser(uid: String) {
        if (uid.isBlank()) return
        val repo = getMissionsRepo() ?: return
        stopMissionsObservers()
        _uiState.update { it.copy(isMissionsCloudLoading = true, missionsCloudError = null) }

        missionsCloudJob = viewModelScope.launch {
            repo.observeDailyMissions(uid)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    _uiState.update {
                        it.copy(
                            isMissionsCloudLoading = false,
                            missionsCloudSynced = false,
                            missionsCloudError = (fsErr ?: error).message,
                        )
                    }
                }
                .collect { remoteSnapshot ->
                    if (remoteSnapshot == null) {
                        remoteMissionsDocExists = false
                        // Server-safe bootstrap: new authenticated accounts always initialize at 0 guildCoins.
                        val freshState = DailyMissionManager.ensureDailyMissions(DailyMissionsState(guildCoins = 0))
                        _uiState.update {
                            it.copy(
                                dailyMissionsState = freshState,
                                isMissionsCloudLoading = false,
                            )
                        }
                        prefs.saveDailyMissionsState(freshState)
                        syncDailyMissionsToCloud(freshState)
                    } else {
                        remoteMissionsDocExists = true
                        // Remote Firestore is authoritative for guildCoins, claims, and streak;
                        // roll UTC day cleanly if needed.
                        val rolledRemote = DailyMissionManager.ensureDailyMissions(remoteSnapshot.state)
                        _uiState.update {
                            it.copy(
                                dailyMissionsState = rolledRemote,
                                isMissionsCloudLoading = false,
                                missionsCloudSynced = true,
                                missionsCloudError = null,
                            )
                        }
                        prefs.saveDailyMissionsState(rolledRemote)
                        if (rolledRemote.dayKey != remoteSnapshot.state.dayKey) {
                            syncDailyMissionsToCloud(rolledRemote)
                        }
                    }
                }
        }

        missionRewardsJob = viewModelScope.launch {
            repo.observeRecentRewardClaims(uid = uid, limit = 20L)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { rewards ->
                    _uiState.update { it.copy(missionRewardHistory = rewards) }
                }
        }
    }

    private fun startDailyCoinObserver(uid: String) {
        dailyCoinsJob?.cancel()
        val repo = getDailyCoinRepo() ?: return
        dailyCoinsJob = viewModelScope.launch {
            repo.observeRecentClaims(uid)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { claims ->
                    val status = DailyCoinSchedule.computeStatus(claims)
                    _uiState.update { it.copy(dailyCoinStatus = status) }
                }
        }
    }

    private fun stopMissionsObservers() {
        missionsCloudJob?.cancel()
        missionRewardsJob?.cancel()
        dailyCoinsJob?.cancel()
        missionsCloudJob = null
        missionRewardsJob = null
        dailyCoinsJob = null
        remoteMissionsDocExists = false
        val guestPreview = DailyMissionManager.ensureDailyMissions(DailyMissionsState(guildCoins = 0))
        _uiState.update {
            it.copy(
                dailyMissionsState = guestPreview,
                isMissionsCloudLoading = false,
                missionsCloudSynced = false,
                missionsCloudError = null,
                missionRewardHistory = emptyList(),
                dailyCoinStatus = DailyCoinSchedule.computeStatus(emptyList()),
                isClaimingDailyCoin = false,
                dailyCoinError = null,
            )
        }
    }

    fun dismissEndGameAwards() {
        _uiState.update { it.copy(pendingEndGameAwards = emptyList()) }
    }

    fun replayEndGameAwards() {
        _uiState.update { it.copy(pendingEndGameAwards = it.lastMatchEarnedAwards) }
    }

    fun setAppLanguage(language: AppLanguage) {
        _uiState.update { it.copy(appLanguage = language) }
        viewModelScope.launch { prefs.saveLanguage(language) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch { prefs.saveThemeMode(mode) }
    }

    fun cycleThemeMode() {
        val next = _uiState.value.themeMode.next()
        setThemeMode(next)
    }

    fun clearLocalMatchHistory() {
        viewModelScope.launch {
            localStorageRepo.clearMatchHistory()
        }
    }

    fun clearLocalHokmHistory() {
        viewModelScope.launch {
            hokmStatsStore.clearLocalOnlyHistory()
        }
    }

    fun toggleSoundEnabled() {
        setSoundEnabled(!_uiState.value.soundEnabled)
    }

    fun setSoundEnabled(enabled: Boolean) {
        soundManager.setMuted(!enabled)
        _uiState.update { it.copy(soundEnabled = enabled) }
        if (enabled) {
            soundManager.play(BoardSfx.BUTTON_CLICK)
        }
        viewModelScope.launch { prefs.saveSoundEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(hapticsEnabled = enabled) }
        viewModelScope.launch { prefs.saveHapticsEnabled(enabled) }
    }

    fun setMusicTrack(track: GuildMusicTrack) {
        soundManager.setMusicTrack(track)
        _uiState.update { it.copy(musicTrack = track) }
        viewModelScope.launch { prefs.saveMusicTrack(track) }
    }

    fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0.05f, 1f)
        soundManager.setMusicVolume(clamped)
        _uiState.update { it.copy(musicVolume = clamped) }
        viewModelScope.launch { prefs.saveMusicVolume(clamped) }
    }

    fun setWalkieVoiceVolume(volume: Float) {
        val clamped = volume.coerceIn(WalkieUiState.MIN_VOICE_VOLUME, WalkieUiState.MAX_VOICE_VOLUME)
        _uiState.update { it.copy(walkieVoiceVolume = clamped) }
        viewModelScope.launch { prefs.saveWalkieVoiceVolume(clamped) }
    }

    fun setWalkieMicBoost(boost: Float) {
        val clamped = boost.coerceIn(WalkieUiState.MIN_MIC_BOOST, WalkieUiState.MAX_MIC_BOOST)
        _uiState.update { it.copy(walkieMicBoost = clamped) }
        viewModelScope.launch { prefs.saveWalkieMicBoost(clamped) }
    }

    fun setWalkieNoiseCancelEnabled(enabled: Boolean) {
        _uiState.update { it.copy(walkieNoiseCancelEnabled = enabled) }
        viewModelScope.launch { prefs.saveWalkieNoiseCancelEnabled(enabled) }
    }

    fun checkForAppUpdates(manual: Boolean = true) {
        val currentVersion = _uiState.value.currentAppVersion
        if (manual) {
            _uiState.update { it.copy(updateCheckState = UpdateCheckState.Checking) }
        }
        viewModelScope.launch {
            val result = updateManager.checkForUpdates(currentVersion)
            _uiState.update { cur ->
                val shouldPrompt = !BuildConfig.DEBUG &&
                    result is UpdateCheckState.UpdateAvailable &&
                    (manual || cur.skippedUpdateTag != result.release.tagName)
                cur.copy(
                    updateCheckState = result,
                    showUpdateDialog = if (shouldPrompt) true else cur.showUpdateDialog,
                )
            }
        }
    }

    fun openUpdateDialogIfAvailable() {
        if (BuildConfig.DEBUG) return
        val state = _uiState.value.updateCheckState
        if (state is UpdateCheckState.UpdateAvailable) {
            _uiState.update { it.copy(showUpdateDialog = true) }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(showUpdateDialog = false) }
    }

    fun skipUpdateVersion(tagName: String) {
        _uiState.update {
            it.copy(
                skippedUpdateTag = tagName,
                showUpdateDialog = false,
            )
        }
        viewModelScope.launch { prefs.saveSkippedUpdateTag(tagName) }
    }

    fun markTutorialCompleted() {
        _uiState.update { it.copy(tutorialCompleted = true) }
        viewModelScope.launch { prefs.setTutorialCompleted(true) }
        recordMissionEvent(MissionEvent.TutorialCompleted())
    }

    fun focusBlock(blockId: Int?) {
        _uiState.update { it.copy(focusedBlockId = blockId) }
    }

    fun updateDisplayName(name: String) {
        val trimmed = name.take(24)
        _uiState.update { it.copy(localDisplayName = trimmed) }
        viewModelScope.launch {
            prefs.saveDisplayName(trimmed)
            localStorageRepo.saveProfile(trimmed, _uiState.value.localAvatarId)
        }
    }

    fun updateProfile(name: String, avatarId: Int) {
        val trimmed = name.trim().ifBlank { "Guild Player" }.take(24)
        val safeAvatar = avatarId.coerceIn(0, 29)
        _uiState.update { current ->
            val updatedSeats = current.passAndPlaySeats.mapIndexed { idx, seat ->
                if (idx == 0) seat.copy(name = trimmed, avatarId = safeAvatar) else seat
            }
            current.copy(
                localDisplayName = trimmed,
                localAvatarId = safeAvatar,
                passAndPlaySeats = updatedSeats,
            )
        }
        viewModelScope.launch {
            prefs.saveDisplayName(trimmed)
            prefs.saveAvatarId(safeAvatar)
            localStorageRepo.saveProfile(trimmed, safeAvatar)
            syncPresenceIfSignedIn()
            currentOnlineUser()?.uid?.let {
                getLeaderboardRepo()?.syncProfileIdentity(trimmed, safeAvatar)
            }
        }
    }

    fun selectProfileFrame(frameId: String) {
        val frame = com.example.core.profile.GuildProfileFrame.fromId(frameId)
        if (!com.example.core.profile.GuildProfileCosmetics.isFrameUnlocked(frame, _uiState.value.achievementState)) {
            return
        }
        _uiState.update { it.copy(localFrameId = frame.id) }
        viewModelScope.launch {
            prefs.saveProfileFrameId(frame.id)
        }
    }

    fun selectProfileTitle(titleId: String) {
        val title = com.example.core.profile.GuildProfileTitle.fromId(titleId)
        if (!com.example.core.profile.GuildProfileCosmetics.isTitleUnlocked(title, _uiState.value.achievementState)) {
            return
        }
        _uiState.update { it.copy(localTitleId = title.id) }
        viewModelScope.launch {
            prefs.saveProfileTitleId(title.id)
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    private fun postBanner(msg: String) {
        _uiState.update { it.copy(bannerMessage = msg) }
    }

    // ==================== PASS-AND-PLAY ====================

    fun updatePassAndPlaySeatName(seatId: String, name: String) {
        _uiState.update { state ->
            state.copy(
                passAndPlaySeats = state.passAndPlaySeats.map {
                    if (it.id == seatId) it.copy(name = name.take(20)) else it
                }
            )
        }
    }

    fun cyclePassAndPlaySeatColor(seatId: String) {
        _uiState.update { state ->
            state.copy(
                passAndPlaySeats = state.passAndPlaySeats.map {
                    if (it.id == seatId) it.copy(colorIndex = (it.colorIndex + 1) % 5) else it
                }
            )
        }
    }

    fun updatePassAndPlaySeatAvatar(seatId: String, avatarId: Int) {
        val safeAvatar = avatarId.coerceIn(0, 29)
        _uiState.update { state ->
            state.copy(
                passAndPlaySeats = state.passAndPlaySeats.map {
                    if (it.id == seatId) it.copy(avatarId = safeAvatar) else it
                }
            )
        }
    }

    fun togglePassAndPlaySeatBot(seatId: String) {
        _uiState.update { state ->
            val target = state.passAndPlaySeats.firstOrNull { it.id == seatId } ?: return@update state
            // Always keep at least 1 human player at the table
            val humanCount = state.passAndPlaySeats.count { !it.isBot }
            if (!target.isBot && humanCount <= 1) return@update state
            val nextIsBot = !target.isBot
            state.copy(
                passAndPlaySeats = state.passAndPlaySeats.map {
                    if (it.id == seatId) {
                        it.copy(
                            isBot = nextIsBot,
                            botDifficulty = if (nextIsBot) state.chinatownBotDifficulty.name else null,
                        )
                    } else {
                        it
                    }
                }
            )
        }
    }

    fun setChinatownBotDifficulty(difficulty: ChinatownBotDifficulty) {
        _uiState.update { state ->
            state.copy(
                chinatownBotDifficulty = difficulty,
                passAndPlaySeats = state.passAndPlaySeats.map { seat ->
                    if (seat.isBot) seat.copy(botDifficulty = difficulty.name) else seat
                },
            )
        }
    }

    fun cyclePassAndPlaySeatBotDifficulty(seatId: String) {
        _uiState.update { state ->
            state.copy(
                passAndPlaySeats = state.passAndPlaySeats.map { seat ->
                    if (seat.id == seatId && seat.isBot) {
                        val nextDiff = ChinatownBotDifficulty.fromNameSafe(seat.botDifficulty).next()
                        seat.copy(botDifficulty = nextDiff.name)
                    } else {
                        seat
                    }
                }
            )
        }
    }

    fun addPassAndPlaySeat() {
        _uiState.update { state ->
            if (state.passAndPlaySeats.size >= 5) return@update state
            val nextNum = state.passAndPlaySeats.size + 1
            val used = state.passAndPlaySeats.map { it.colorIndex }.toSet()
            val nextColor = (0..4).firstOrNull { it !in used } ?: (nextNum % 5)
            val usedAvatars = state.passAndPlaySeats.map { it.avatarId }.toSet()
            val nextAvatar = (0..29).firstOrNull { it !in usedAvatars } ?: ((nextNum * 6) % 30)
            val defaultNames = listOf("Mei Lin", "Raymond", "David", "Grace", "Victor")
            state.copy(
                passAndPlaySeats = state.passAndPlaySeats + LobbySeat(
                    id = "p$nextNum",
                    name = defaultNames.getOrElse(nextNum - 1) { "Player $nextNum" },
                    colorIndex = nextColor,
                    avatarId = nextAvatar,
                )
            )
        }
    }

    fun removePassAndPlaySeat(seatId: String) {
        _uiState.update { state ->
            if (state.passAndPlaySeats.size <= 3) return@update state
            state.copy(passAndPlaySeats = state.passAndPlaySeats.filterNot { it.id == seatId })
        }
    }

    fun setPreparationStageEnabled(enabled: Boolean) {
        val prev = _uiState.value
        _uiState.update { it.copy(preparationStageEnabled = enabled) }
        if (nearbyManager.state.value.role == NearbyRole.HOST && prev.gameState == null && prev.activePreparation == null) {
            val roster = if (nearbyRawSeats.isNotEmpty()) {
                ChinatownEngine.deduplicateSeatNames(nearbyRawSeats)
            } else {
                prev.nearbyRoster
            }
            nearbyManager.broadcastRoster(
                roster = roster,
                voiceChatEnabled = prev.nearbyVoiceChatEnabled,
                prepEnabled = enabled,
            )
        }
    }

    private fun beginLocalPreparation(seats: List<LobbySeat>, mode: GameMode) {
        prepBotJob?.cancel()
        val initial = GamePreparationEngine.createPreparation(
            gameId = GameCatalog.CHINATOWN_ID,
            mode = mode.name,
            seats = seats,
        )
        _uiState.update {
            it.copy(
                activePreparation = initial,
                bannerMessage = null,
            )
        }
        if (mode == GameMode.NEARBY_LOCAL && nearbyManager.state.value.role == NearbyRole.HOST) {
            nearbyManager.broadcastPreparationState(
                gameId = GameCatalog.CHINATOWN_ID,
                prepStateJson = GamePreparationCodec.encodeState(initial),
                voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
            )
        }
        schedulePrepBotIfNeeded(initial)
    }

    private fun applyAuthoritativePreparation(nextPrep: GamePreparationState) {
        _uiState.update { it.copy(activePreparation = nextPrep, bannerMessage = null) }
        if (nextPrep.mode == GameMode.NEARBY_LOCAL.name && nearbyManager.state.value.role == NearbyRole.HOST) {
            nearbyManager.broadcastPreparationState(
                gameId = GameCatalog.CHINATOWN_ID,
                prepStateJson = GamePreparationCodec.encodeState(nextPrep),
                voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
            )
        }
        schedulePrepBotIfNeeded(nextPrep)
    }

    private fun schedulePrepBotIfNeeded(prep: GamePreparationState) {
        val isHostOrPnp = prep.mode == GameMode.PASS_AND_PLAY.name ||
            (prep.mode == GameMode.NEARBY_LOCAL.name && nearbyManager.state.value.role == NearbyRole.HOST)
        if (!isHostOrPnp) return
        val pendingBotAction = GamePreparationEngine.nextBotAction(prep) ?: return
        prepBotJob?.cancel()
        prepBotJob = viewModelScope.launch {
            delay(360L)
            val latest = _uiState.value.activePreparation ?: return@launch
            if (latest.prepId != prep.prepId || latest.revision != prep.revision) return@launch
            GamePreparationEngine.applyAction(latest, pendingBotAction)
                .onSuccess { updated ->
                    soundManager.play(BoardSfx.BUTTON_CLICK)
                    applyAuthoritativePreparation(updated)
                }
        }
    }

    fun rollPreparationDie(seatId: String) {
        val prep = _uiState.value.activePreparation ?: return
        val action = GamePreparationAction(
            seatId = seatId,
            type = com.example.core.preparation.PreparationActionTypes.ROLL_DIE,
            expectedRound = prep.roundNumber,
        )
        if (prep.mode == GameMode.NEARBY_LOCAL.name && nearbyManager.state.value.role != NearbyRole.HOST) {
            if (seatId != _uiState.value.localPlayerId) return
            nearbyManager.sendPreparationActionToHost(GameCatalog.CHINATOWN_ID, GamePreparationCodec.encodeAction(action))
            soundManager.play(BoardSfx.DICE_ROLL)
            return
        }
        GamePreparationEngine.applyAction(prep, action)
            .onSuccess { updated ->
                soundManager.play(BoardSfx.DICE_ROLL)
                applyAuthoritativePreparation(updated)
            }
            .onFailure { err -> postBanner(err.message ?: "Unable to roll preparation die.") }
    }

    fun rollAllPendingPreparationDice() {
        val prep = _uiState.value.activePreparation ?: return
        if (prep.mode != GameMode.PASS_AND_PLAY.name) return
        GamePreparationEngine.rollAllPendingInRound(prep)
            .onSuccess { updated ->
                soundManager.play(BoardSfx.DICE_ROLL)
                applyAuthoritativePreparation(updated)
            }
            .onFailure { err -> postBanner(err.message ?: "Unable to roll remaining dice.") }
    }

    fun pickPreparationColor(seatId: String, colorIndex: Int) {
        val prep = _uiState.value.activePreparation ?: return
        val action = GamePreparationAction(
            seatId = seatId,
            type = com.example.core.preparation.PreparationActionTypes.PICK_COLOR,
            colorIndex = colorIndex,
        )
        if (prep.mode == GameMode.NEARBY_LOCAL.name && nearbyManager.state.value.role != NearbyRole.HOST) {
            if (seatId != _uiState.value.localPlayerId) return
            nearbyManager.sendPreparationActionToHost(GameCatalog.CHINATOWN_ID, GamePreparationCodec.encodeAction(action))
            soundManager.play(BoardSfx.BUTTON_CLICK)
            return
        }
        GamePreparationEngine.applyAction(prep, action)
            .onSuccess { updated ->
                soundManager.play(BoardSfx.BUTTON_CLICK)
                applyAuthoritativePreparation(updated)
            }
            .onFailure { err -> postBanner(err.message ?: "Unable to pick color.") }
    }

    fun cancelPreparation() {
        prepBotJob?.cancel()
        val prev = _uiState.value.activePreparation
        _uiState.update { it.copy(activePreparation = null) }
        if (prev?.mode == GameMode.NEARBY_LOCAL.name && nearbyManager.state.value.role == NearbyRole.HOST) {
            nearbyManager.broadcastPreparationState(
                gameId = GameCatalog.CHINATOWN_ID,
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
            GameMode.PASS_AND_PLAY.name -> startPassAndPlayMatch(overrideSeats = finalSeats)
            GameMode.NEARBY_LOCAL.name -> {
                if (nearbyManager.state.value.role == NearbyRole.HOST) {
                    startNearbyMatchAsHost(overrideSeats = finalSeats)
                }
            }
        }
    }

    fun startPassAndPlayMatch(overrideSeats: List<LobbySeat>? = null) {
        val seats = (overrideSeats ?: _uiState.value.passAndPlaySeats).mapIndexed { index, seat ->
            seat.copy(name = seat.name.trim().ifBlank { "Player ${index + 1}" })
        }
        if (overrideSeats == null && _uiState.value.preparationStageEnabled && seats.size >= 2) {
            beginLocalPreparation(seats, GameMode.PASS_AND_PLAY)
            return
        }
        val state = ChinatownEngine.createNewGame(
            sessionId = "local_${UUID.randomUUID().toString().take(8)}",
            mode = GameMode.PASS_AND_PLAY,
            seats = seats,
        )
        val humanPlayers = state.players.filter { !it.isBot }
        val firstId = (humanPlayers.firstOrNull() ?: state.players.first()).id
        val showCurtain = humanPlayers.size > 1
        _uiState.update {
            it.copy(
                activePreparation = null,
                gameState = state,
                viewingPlayerId = firstId,
                privacyCurtainForPlayerId = if (showCurtain) firstId else null,
                focusedBlockId = null,
                selectedKeepLots = emptySet(),
                selectedShopToBuild = null,
                inspectedLotId = null,
                tradeDraft = TradeDraft(),
                pendingEndGameAwards = emptyList(),
                lastMatchEarnedAwards = emptyList(),
                bannerMessage = null,
            )
        }
        syncLocalPersistence(state, firstId)
        nudgeChinatownBotIfNeeded()
    }

    fun revealPrivacyCurtain() {
        _uiState.update { it.copy(privacyCurtainForPlayerId = null) }
    }

    fun switchPassAndPlayViewingPlayer(playerId: String, showCurtain: Boolean = true) {
        val current = _uiState.value.gameState ?: return
        if (current.modeEnum() != GameMode.PASS_AND_PLAY) return
        if (current.playerById(playerId) == null) return
        _uiState.update {
            it.copy(
                viewingPlayerId = playerId,
                privacyCurtainForPlayerId = if (showCurtain) playerId else null,
                focusedBlockId = null,
                selectedKeepLots = emptySet(),
                selectedShopToBuild = null,
                tradeDraft = TradeDraft(),
            )
        }
    }

    // ==================== LOCAL NEARBY (WI-FI / BLUETOOTH) ====================

    fun startNearbyHost() {
        viewModelScope.launch {
            val localId = prefs.getOrCreateDevicePlayerId()
            val name = _uiState.value.localDisplayName.ifBlank { "Host" }
            val avatarId = _uiState.value.localAvatarId
            val onlineUid = currentOnlineUser()?.uid
            nearbyEndpointToPlayerId.clear()
            val hostSeat = LobbySeat(
                id = localId,
                name = name,
                colorIndex = 0,
                ready = true,
                host = true,
                avatarId = avatarId,
                onlineUid = onlineUid,
            )
            nearbyRawSeats.clear()
            nearbyRawSeats.add(hostSeat)
            _uiState.update {
                it.copy(
                    localPlayerId = localId,
                    nearbyRoster = listOf(hostSeat),
                    nearbyVoiceChatEnabled = true,
                    gameState = null,
                )
            }
            nearbyManager.startHosting(
                hostDisplayName = name,
                playerId = localId,
                avatarId = avatarId,
                gameId = GameCatalog.CHINATOWN_ID,
                onlineUid = onlineUid,
            )
        }
    }

    fun startNearbyScan() {
        viewModelScope.launch {
            val localId = prefs.getOrCreateDevicePlayerId()
            val name = _uiState.value.localDisplayName.ifBlank { "Player" }
            val avatarId = _uiState.value.localAvatarId
            val onlineUid = currentOnlineUser()?.uid
            nearbyRawSeats.clear()
            _uiState.update {
                it.copy(
                    localPlayerId = localId,
                    nearbyRoster = emptyList(),
                    nearbyVoiceChatEnabled = true,
                    gameState = null,
                )
            }
            nearbyManager.startScanning(
                guestDisplayName = name,
                playerId = localId,
                avatarId = avatarId,
                gameId = GameCatalog.CHINATOWN_ID,
                onlineUid = onlineUid,
            )
        }
    }

    fun reconnectToNearbyMatch() {
        val state = _uiState.value.gameState ?: return
        if (state.modeEnum() != GameMode.NEARBY_LOCAL || nearbyManager.state.value.role == NearbyRole.HOST) return
        viewModelScope.launch {
            val localId = _uiState.value.localPlayerId.ifBlank { prefs.getOrCreateDevicePlayerId() }
            val name = _uiState.value.localDisplayName.ifBlank { "Player" }
            val avatarId = _uiState.value.localAvatarId
            val onlineUid = currentOnlineUser()?.uid
            nearbyManager.startQuickReconnect(
                guestDisplayName = name,
                playerId = localId,
                avatarId = avatarId,
                gameId = GameCatalog.CHINATOWN_ID,
                onlineUid = onlineUid,
            )
        }
    }

    fun setNearbyVoiceChatEnabled(enabled: Boolean) {
        // Host-only policy configurable strictly in the Nearby lobby before the match begins
        if (nearbyManager.state.value.role != NearbyRole.HOST || _uiState.value.gameState != null) return
        _uiState.update { it.copy(nearbyVoiceChatEnabled = enabled) }
        val roster = if (nearbyRawSeats.isNotEmpty()) {
            ChinatownEngine.deduplicateSeatNames(nearbyRawSeats)
        } else {
            _uiState.value.nearbyRoster
        }
        nearbyManager.broadcastRoster(
            roster = roster,
            voiceChatEnabled = enabled,
            prepEnabled = _uiState.value.preparationStageEnabled,
        )
    }

    fun connectToNearbyTable(endpointId: String, tableName: String) {
        nearbyManager.connectToTable(endpointId, tableName)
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

    fun startNearbyMatchAsHost(overrideSeats: List<LobbySeat>? = null) {
        if (nearbyManager.state.value.role != NearbyRole.HOST) return
        val roster = overrideSeats
            ?: (if (nearbyRawSeats.isNotEmpty()) nearbyRawSeats.toList() else _uiState.value.nearbyRoster)
        if (roster.size !in 3..5) {
            postBanner("Need 3 to 5 connected players at the table to start.")
            return
        }
        if (overrideSeats == null && _uiState.value.preparationStageEnabled) {
            beginLocalPreparation(roster, GameMode.NEARBY_LOCAL)
            return
        }
        val state = ChinatownEngine.createNewGame(
            sessionId = "nearby_${UUID.randomUUID().toString().take(8)}",
            mode = GameMode.NEARBY_LOCAL,
            seats = roster,
        )
        _uiState.update {
            it.copy(
                activePreparation = null,
                gameState = state,
                viewingPlayerId = it.localPlayerId,
                privacyCurtainForPlayerId = null,
                selectedKeepLots = emptySet(),
                selectedShopToBuild = null,
                tradeDraft = TradeDraft(),
            )
        }
        nearbyManager.lockMatchSeats(
            allowedHumanPlayerIds = state.players.filterNot { it.isBot }.map { it.id }.toSet(),
            botPlayerIds = state.players.filter { it.isBot }.map { it.id }.toSet(),
        )
        nearbyManager.updateHostMatchStatus(inMatch = true)
        broadcastRedactedNearbyGameState(state, voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled)
        nudgeChinatownBotIfNeeded()
    }

    private fun broadcastRedactedNearbyGameState(state: GameState, voiceChatEnabled: Boolean? = null) {
        val endpoints = nearbyManager.state.value.connectedEndpoints.keys.toList()
        if (endpoints.isEmpty()) return
        endpoints.forEach { epId ->
            val viewerId = nearbyEndpointToPlayerId[epId]
            nearbyManager.sendGameStateToEndpoint(
                endpointId = epId,
                gameState = ChinatownEngine.redactStateForViewer(state, viewerPlayerId = viewerId),
                voiceChatEnabled = voiceChatEnabled,
            )
        }
    }

    private fun observeNearbyPackets() {
        viewModelScope.launch {
            nearbyManager.incomingPackets.collect { (endpointId, packet) ->
                if (packet.gameId != GameCatalog.CHINATOWN_ID) return@collect
                when (packet.type) {
                    "HELLO" -> {
                        if (nearbyManager.state.value.role != NearbyRole.HOST) return@collect
                        val incomingPid = packet.senderPlayerId?.takeIf { it.isNotBlank() } ?: endpointId
                        val pname = packet.senderName?.ifBlank { "Guest" } ?: "Guest"
                        val guestAvatar = packet.senderAvatarId ?: ((nearbyRawSeats.size * 5) % 30)
                        val voiceEnabled = _uiState.value.nearbyVoiceChatEnabled

                        val activeGame = _uiState.value.gameState
                        if (activeGame != null && activeGame.phaseEnum() != GamePhase.GAME_OVER) {
                            val hostSeatId = _uiState.value.localPlayerId
                            val candidates = activeGame.players.map { p ->
                                NearbySeatReconciler.LiveSeatCandidate(
                                    playerId = p.id,
                                    name = p.name,
                                    avatarId = p.avatarId,
                                    isHost = p.id == hostSeatId,
                                    isBot = p.isBot,
                                    isOriginalHumanSeat = true,
                                    isDisconnected = p.isBot,
                                    isEliminated = false,
                                )
                            }
                            when (
                                val match = NearbySeatReconciler.resolveLiveMatchReconnect(
                                    seats = candidates,
                                    incomingPlayerId = incomingPid,
                                    incomingName = pname,
                                    incomingAvatarId = guestAvatar,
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
                                            gameId = GameCatalog.CHINATOWN_ID,
                                            message = "Seat identity verification failed.",
                                        )
                                        nearbyManager.disconnectEndpoint(endpointId)
                                        return@collect
                                    }
                                    nearbyEndpointToPlayerId.entries.removeAll { it.value == canonicalId && it.key != endpointId }
                                    nearbyEndpointToPlayerId[endpointId] = canonicalId

                                    if (match.reassignedId) {
                                        nearbyManager.sendSeatAssigned(endpointId, GameCatalog.CHINATOWN_ID, canonicalId)
                                    }

                                    val restored = ChinatownEngine.restoreHumanPlayer(activeGame, canonicalId)
                                    if (restored.revision != activeGame.revision) {
                                        _uiState.update { it.copy(gameState = restored) }
                                        broadcastRedactedNearbyGameState(restored, voiceChatEnabled = voiceEnabled)
                                    }
                                    nearbyManager.sendGameStateToEndpoint(
                                        endpointId = endpointId,
                                        gameState = ChinatownEngine.redactStateForViewer(restored, viewerPlayerId = canonicalId),
                                        voiceChatEnabled = voiceEnabled,
                                    )
                                }
                                NearbySeatReconciler.LiveReconnectMatch.RejectedAlreadyInProgress -> {
                                    nearbyManager.sendJoinRejected(
                                        endpointId = endpointId,
                                        gameId = GameCatalog.CHINATOWN_ID,
                                        message = "This Chinatown table is already in progress.",
                                    )
                                    nearbyManager.disconnectEndpoint(endpointId)
                                }
                            }
                        } else {
                            nearbyEndpointToPlayerId.entries.removeAll { it.value == incomingPid && it.key != endpointId }
                            nearbyEndpointToPlayerId[endpointId] = incomingPid
                            nearbyManager.replacePlayerEndpoint(incomingPid, endpointId)

                            val updatedSeats = NearbySeatReconciler.upsertLobbySeat(
                                currentSeats = nearbyRawSeats,
                                incomingPlayerId = incomingPid,
                                incomingName = pname,
                                incomingAvatarId = guestAvatar,
                                maxPlayers = 5,
                                incomingOnlineUid = packet.senderOnlineUid,
                            )
                            nearbyRawSeats.clear()
                            nearbyRawSeats.addAll(updatedSeats)
                            val dedupRoster = ChinatownEngine.deduplicateSeatNames(nearbyRawSeats)
                            _uiState.update { it.copy(nearbyRoster = dedupRoster) }
                            nearbyManager.broadcastRoster(
                                roster = dedupRoster,
                                voiceChatEnabled = voiceEnabled,
                                prepEnabled = _uiState.value.preparationStageEnabled,
                            )
                            _uiState.value.activePreparation?.let { currentPrep ->
                                val canceled = if (currentPrep.seats.none { it.seatId == incomingPid }) null else currentPrep
                                if (canceled == null) {
                                    _uiState.update { it.copy(activePreparation = null) }
                                    nearbyManager.broadcastPreparationState(GameCatalog.CHINATOWN_ID, null, voiceEnabled)
                                } else {
                                    nearbyManager.sendPreparationStateToEndpoint(
                                        endpointId = endpointId,
                                        gameId = GameCatalog.CHINATOWN_ID,
                                        prepStateJson = GamePreparationCodec.encodeState(canceled),
                                        voiceChatEnabled = voiceEnabled,
                                    )
                                }
                            }
                        }
                    }
                    "SEAT_ASSIGNED" -> {
                        if (nearbyManager.state.value.role != NearbyRole.GUEST || endpointId != nearbyManager.state.value.hostEndpointId) return@collect
                        val assigned = packet.assignedPlayerId?.takeIf { it.isNotBlank() } ?: return@collect
                        _uiState.update { current ->
                            current.copy(
                                localPlayerId = assigned,
                                viewingPlayerId = assigned,
                            )
                        }
                    }
                    "JOIN_REJECTED" -> {
                        if (nearbyManager.state.value.role != NearbyRole.GUEST || endpointId != nearbyManager.state.value.hostEndpointId) return@collect
                        val notice = packet.noticeMessage ?: "Table is already in progress."
                        postBanner(notice)
                        stopNearbySession()
                    }
                    "ROSTER_SYNC" -> {
                        if (nearbyManager.state.value.role != NearbyRole.GUEST || endpointId != nearbyManager.state.value.hostEndpointId) return@collect
                        _uiState.update { current ->
                            current.copy(
                                nearbyRoster = packet.roster ?: current.nearbyRoster,
                                nearbyVoiceChatEnabled = packet.voiceChatEnabled ?: current.nearbyVoiceChatEnabled,
                                preparationStageEnabled = packet.prepEnabled ?: current.preparationStageEnabled,
                            )
                        }
                    }
                    "PREP_SYNC" -> {
                        if (nearbyManager.state.value.role == NearbyRole.GUEST && endpointId == nearbyManager.state.value.hostEndpointId) {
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
                                    soundManager.play(BoardSfx.BUTTON_CLICK)
                                    applyAuthoritativePreparation(updated)
                                }
                        }
                    }
                    "STATE_SYNC" -> {
                        if (nearbyManager.state.value.role == NearbyRole.HOST) return@collect
                        val hostEp = nearbyManager.state.value.hostEndpointId
                        if (hostEp != null && endpointId != hostEp) return@collect
                        packet.gameState?.let { incomingState ->
                            _uiState.update { current ->
                                if (current.gameState == null || incomingState.revision > current.gameState.revision || incomingState.sessionId != current.gameState.sessionId) {
                                    current.copy(
                                        activePreparation = null,
                                        gameState = incomingState,
                                        nearbyVoiceChatEnabled = packet.voiceChatEnabled ?: current.nearbyVoiceChatEnabled,
                                        viewingPlayerId = current.localPlayerId,
                                        privacyCurtainForPlayerId = null,
                                    )
                                } else current
                            }
                        }
                    }
                    "PLAYER_ACTION" -> {
                        if (nearbyManager.state.value.role == NearbyRole.HOST) {
                            val boundSenderId = nearbyEndpointToPlayerId[endpointId] ?: return@collect
                            val rawAction = packet.action ?: return@collect
                            val action = rawAction.copy(senderId = boundSenderId)
                            val current = _uiState.value.gameState ?: return@collect
                            val seat = current.playerById(boundSenderId)
                            if (seat == null || seat.isBot || seat.hostKicked) {
                                return@collect
                            }
                            ChinatownEngine.applyAction(current, action)
                                .onSuccess { updated ->
                                    _uiState.update { it.copy(gameState = updated) }
                                    broadcastRedactedNearbyGameState(updated, voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled)
                                }
                                .onFailure { err ->
                                    postBanner(err.message ?: "Invalid player move ignored.")
                                }
                        }
                    }
                }
            }
        }
    }

    private fun observeNearbyDisconnects() {
        viewModelScope.launch {
            nearbyManager.disconnectedEndpoints.collect { endpointId ->
                if (nearbyManager.state.value.role != NearbyRole.HOST) return@collect
                val pid = nearbyEndpointToPlayerId.remove(endpointId) ?: return@collect
                // Ignore stale endpoint disconnect if this player already reconnected on a newer endpoint
                if (nearbyEndpointToPlayerId.values.any { it == pid }) return@collect
                val active = _uiState.value.gameState
                if (active != null && active.phaseEnum() != GamePhase.GAME_OVER) {
                    val replaced = ChinatownEngine.replacePlayerWithBot(active, pid)
                    if (replaced.revision != active.revision) {
                        val pName = active.playerById(pid)?.name ?: "Player"
                        _uiState.update { it.copy(gameState = replaced) }
                        broadcastRedactedNearbyGameState(replaced, voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled)
                        postBanner("$pName left — Smart Bot took over!")
                    }
                } else {
                    // Still in lobby: remove disconnected guest from waiting roster
                    val hadPrep = _uiState.value.activePreparation != null
                    nearbyRawSeats.removeAll { it.id == pid && !it.host }
                    val dedupRoster = ChinatownEngine.deduplicateSeatNames(nearbyRawSeats)
                    _uiState.update { it.copy(nearbyRoster = dedupRoster, activePreparation = null) }
                    nearbyManager.broadcastRoster(
                        roster = dedupRoster,
                        voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
                        prepEnabled = _uiState.value.preparationStageEnabled,
                    )
                    if (hadPrep) {
                        nearbyManager.broadcastPreparationState(
                            gameId = GameCatalog.CHINATOWN_ID,
                            prepStateJson = null,
                            voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled,
                        )
                    }
                }
            }
        }
    }

    /**
     * Replaces a player who leaves mid-match with an active-trading Smart Bot.
     * Callable in Pass-and-Play (for any seat when >=2 humans remain) or by Host in Nearby/Online.
     */
    fun replacePlayerWithBot(playerId: String) {
        val current = _uiState.value.gameState ?: return
        if (current.phaseEnum() == GamePhase.GAME_OVER) return
        val target = current.playerById(playerId) ?: return
        if (target.isBot) return

        val isHostKick = current.modeEnum() != GameMode.PASS_AND_PLAY
        val updated = ChinatownEngine.replacePlayerWithBot(
            state = current,
            playerId = playerId,
            hostKicked = isHostKick,
        )
        if (updated.revision == current.revision) return

        when (current.modeEnum()) {
            GameMode.PASS_AND_PLAY -> {
                val humansLeft = updated.players.filter { !it.isBot }
                val nextViewing = if (_uiState.value.viewingPlayerId == playerId) {
                    resolveNextPassAndPlayPlayer(current, updated, null)
                } else {
                    _uiState.value.viewingPlayerId ?: humansLeft.firstOrNull()?.id ?: updated.players.first().id
                }
                _uiState.update {
                    it.copy(
                        gameState = updated,
                        viewingPlayerId = nextViewing,
                        privacyCurtainForPlayerId = if (humansLeft.size > 1 && nextViewing != it.viewingPlayerId) nextViewing else null,
                        bannerMessage = "${target.name} handed off to Smart Bot.",
                    )
                }
                syncLocalPersistence(updated, nextViewing)
            }
            GameMode.NEARBY_LOCAL -> {
                if (nearbyManager.state.value.role == NearbyRole.HOST) {
                    nearbyEndpointToPlayerId.entries.removeAll { it.value == playerId }
                    nearbyManager.revokeSeatAndDisconnect(playerId)
                    _uiState.update {
                        it.copy(
                            gameState = updated,
                            bannerMessage = "${target.name} replaced by Smart Bot.",
                        )
                    }
                    broadcastRedactedNearbyGameState(updated, voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled)
                }
            }
            GameMode.ONLINE -> {
                val repo = getFirestoreRepo() ?: return
                val room = _uiState.value.activeOnlineRoom ?: return
                val uid = currentOnlineUser()?.uid ?: return
                if (room.hostUid == uid && playerId != uid) {
                    onlinePlayerLastSeenMs.remove(playerId)
                    _uiState.update {
                        it.copy(
                            gameState = updated,
                            bannerMessage = "${target.name} replaced by Smart Bot.",
                        )
                    }
                    viewModelScope.launch {
                        repo.publishHostGameState(
                            roomCode = room.roomCode,
                            state = updated,
                            removedMemberUids = listOf(playerId),
                        )
                    }
                }
            }
        }
    }

    /**
     * Authoritative Smart Bot loop: watches gameState revisions and executes natural-paced
     * decisions (lot selection, shop draw, active trading, building) for any seat with isBot = true.
     */
    private fun observeAndDriveBots() {
        viewModelScope.launch {
            _uiState
                .map { state ->
                    val gs = state.gameState
                    Triple(gs?.sessionId, gs?.revision, gs?.phase)
                }
                .distinctUntilChanged()
                .collect {
                    scheduleChinatownBotTurn()
                }
        }
    }

    private fun nudgeChinatownBotIfNeeded() {
        if (botTurnJob?.isActive != true) {
            scheduleChinatownBotTurn()
        }
    }

    private fun scheduleChinatownBotTurn() {
        botTurnJob?.cancel()
        val snapshot = _uiState.value.gameState ?: return
        if (snapshot.phaseEnum() == GamePhase.GAME_OVER) return
        if (snapshot.players.none { it.isBot }) return

        val isAuthoritative = when (snapshot.modeEnum()) {
            GameMode.PASS_AND_PLAY -> true
            GameMode.NEARBY_LOCAL -> nearbyManager.state.value.role == NearbyRole.HOST
            GameMode.ONLINE -> {
                val uid = currentOnlineUser()?.uid
                val room = _uiState.value.activeOnlineRoom
                uid != null && room != null && room.hostUid == uid
            }
        }
        if (!isAuthoritative) return

        botTurnJob = viewModelScope.launch {
            // Small human-readable cadence so players see bots acting naturally
            delay(650L)

            val latest = _uiState.value.gameState ?: return@launch
            if (latest.sessionId != snapshot.sessionId || latest.revision != snapshot.revision) {
                return@launch
            }
            if (latest.phaseEnum() == GamePhase.GAME_OVER) return@launch

            // Pick the first bot that has an actionable move right now
            var chosenAction: PlayerAction? = null
            for (bot in latest.players.filter { it.isBot }) {
                val action = ChinatownSmartBotEngine.nextActionForBot(latest, bot.id)
                if (action != null) {
                    chosenAction = action
                    break
                }
            }
            val actionToApply = chosenAction ?: return@launch

            ChinatownEngine.applyAction(latest, actionToApply).onSuccess { updated ->
                val viewerId = _uiState.value.viewingPlayerId
                if (actionToApply.actionType == ActionTypes.PROPOSE_TRADE &&
                    actionToApply.tradeOffer?.toPlayerId == viewerId
                ) {
                    soundManager.play(BoardSfx.TRADE_PROPOSE)
                } else if (actionToApply.actionType == ActionTypes.RESPOND_TRADE && actionToApply.acceptTrade) {
                    soundManager.play(BoardSfx.TRADE_ACCEPTED)
                }

                when (updated.modeEnum()) {
                    GameMode.PASS_AND_PLAY -> {
                        val nextViewing = resolveNextPassAndPlayPlayer(latest, updated, _uiState.value.viewingPlayerId)
                        val humanCount = updated.players.count { !it.isBot }
                        val needCurtain = humanCount > 1 &&
                            nextViewing != _uiState.value.viewingPlayerId &&
                            updated.phaseEnum() !in setOf(GamePhase.INCOME, GamePhase.GAME_OVER)
                        _uiState.update {
                            it.copy(
                                gameState = updated,
                                viewingPlayerId = nextViewing,
                                privacyCurtainForPlayerId = if (needCurtain) nextViewing else it.privacyCurtainForPlayerId,
                            )
                        }
                        syncLocalPersistence(updated, nextViewing)
                    }
                    GameMode.NEARBY_LOCAL -> {
                        _uiState.update { it.copy(gameState = updated) }
                        broadcastRedactedNearbyGameState(updated, voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled)
                    }
                    GameMode.ONLINE -> {
                        _uiState.update { it.copy(gameState = updated) }
                        val roomCode = _uiState.value.activeOnlineRoom?.roomCode
                        if (roomCode != null) {
                            getFirestoreRepo()?.publishHostGameState(roomCode, updated)
                        }
                    }
                }
            }
        }
    }

    // ==================== LIVE ONLINE (FIREBASE FIRESTORE) ====================

    fun startOnlineObserversForSignedInUser(uid: String, forceRestart: Boolean = false) {
        if (uid.isBlank()) return
        val shouldRestart = OnlineRoomInvitePlanner.shouldRestartOnlineObservers(
            observedUid = observedOnlineUid,
            targetUid = uid,
            isAlreadySignedIn = _uiState.value.isGoogleSignedIn,
            isRoomsJobActive = myRoomsJob?.isActive == true,
            forceRestart = forceRestart,
        )
        if (!shouldRestart) {
            if (_uiState.value.signedInUid != uid || !_uiState.value.isGoogleSignedIn) {
                _uiState.update { it.copy(isGoogleSignedIn = true, signedInUid = uid) }
            }
            if (friendshipsJob?.isActive != true) {
                startFriendsObserversForSignedInUser(uid)
            }
            if (directCallsJob?.isActive != true) {
                startDirectCallObservers(uid)
            }
            return
        }
        val preservedRoomCode = if (observedOnlineUid == uid) {
            _uiState.value.activeOnlineRoom?.roomCode ?: _uiState.value.activeOnlineRoomCode
        } else {
            null
        }
        val preservedRoom = if (observedOnlineUid == uid) _uiState.value.activeOnlineRoom else null
        stopOnlineObservers(clearActiveRoom = preservedRoomCode == null)
        observedOnlineUid = uid
        val repo = getFirestoreRepo()
        if (repo == null) {
            _uiState.update {
                it.copy(
                    isGoogleSignedIn = true,
                    signedInUid = uid,
                    onlineRoomsState = OnlineUiState.Error(
                        "Online multiplayer is unavailable in this build (Firebase config not bundled)."
                    ),
                    matchHistoryState = OnlineUiState.Error(
                        "Match history requires Firebase configuration."
                    ),
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                isGoogleSignedIn = true,
                signedInUid = uid,
                onlineRoomsState = OnlineUiState.Loading,
                matchHistoryState = OnlineUiState.Loading,
            )
        }
        myRoomsJob = viewModelScope.launch {
            repo.observeMyRooms()
                .map<List<OnlineRoomSummary>, OnlineUiState<List<OnlineRoomSummary>>> { OnlineUiState.Success(it) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(OnlineUiState.Error((fsErr ?: error).message ?: "Failed to load online rooms."))
                }
                .collect { state ->
                    if (state is OnlineUiState.Success) {
                        latestObservedOnlineRooms = state.data
                        applyObservedRoomsPartition(state.data)
                    } else {
                        _uiState.update { it.copy(onlineRoomsState = state) }
                    }
                }
        }
        // Periodic 10-second sweeper so rooms exceeding 1:30 empty or 1h inactivity are removed automatically
        emptyRoomSweeperJob?.cancel()
        emptyRoomSweeperJob = viewModelScope.launch {
            while (true) {
                delay(10_000L)
                if (latestObservedOnlineRooms.isNotEmpty()) {
                    applyObservedRoomsPartition(latestObservedOnlineRooms)
                }
            }
        }
        historyJob = viewModelScope.launch {
            repo.observeMatchHistory()
                .map<List<MatchRecord>, OnlineUiState<List<MatchRecord>>> { OnlineUiState.Success(it) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(OnlineUiState.Error((fsErr ?: error).message ?: "Failed to load match history."))
                }
                .collect { state ->
                    _uiState.update { it.copy(matchHistoryState = state) }
                    if (state is OnlineUiState.Success && state.data.isNotEmpty()) {
                        localStorageRepo.cacheCloudMatchHistory(
                            records = state.data,
                            localDisplayName = _uiState.value.localDisplayName,
                        )
                    }
                }
        }
        hokmHistoryJob?.cancel()
        hokmHistoryJob = viewModelScope.launch {
            repo.observeHokmMatchRecords()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { cloudRecords ->
                    if (cloudRecords.isNotEmpty()) {
                        hokmStatsStore.mergeCloudRecords(cloudRecords)
                    }
                }
        }
        startFriendsObserversForSignedInUser(uid)
        startMissionsObserversForSignedInUser(uid)
        startDailyCoinObserver(uid)
        startBlockedUsersObserver(uid)
        startDirectCallObservers(uid)
        startLeaderboardObservers(uid, _uiState.value.leaderboardFilter)
        if (!preservedRoomCode.isNullOrBlank()) {
            openOnlineRoom(preservedRoomCode, preloadedRoom = preservedRoom)
        }
        // Ensure leaderboard identity is synced on sign-in
        viewModelScope.launch {
            val snap = _uiState.value
            val displayName = snap.localDisplayName.ifBlank { currentOnlineUser()?.displayName ?: "Guild Player" }
            getLeaderboardRepo()?.syncProfileIdentity(displayName, snap.localAvatarId)
        }
    }

    private fun applyObservedRoomsPartition(rawRooms: List<OnlineRoomSummary>) {
        val partition = OnlineRoomInvitePlanner.partitionRoomsForDisplayAndCleanup(
            rooms = rawRooms,
            nowEpochMs = System.currentTimeMillis(),
        )
        _uiState.update {
            it.copy(
                onlineRoomsState = OnlineUiState.Success(partition.activeRooms),
                unfinishedOnlineRooms = partition.unfinishedActiveRooms,
            )
        }
        sweepExpiredRooms(partition.roomsToAutoDelete)
    }

    private fun sweepExpiredRooms(rooms: List<OnlineRoomSummary>) {
        val repo = getFirestoreRepo() ?: return
        for (room in rooms) {
            val code = room.roomCode.trim().uppercase()
            if (code.isEmpty() || !autoDeleteInFlightRoomCodes.add(code)) continue
            viewModelScope.launch {
                try {
                    repo.destroyRoomIfExpired(code)
                } finally {
                    autoDeleteInFlightRoomCodes.remove(code)
                }
            }
        }
    }

    private fun scheduleEmptyRoomDestroyCheck(roomCode: String) {
        pendingEmptyDestroyJobs.remove(roomCode)?.cancel()
        pendingEmptyDestroyJobs[roomCode] = viewModelScope.launch {
            // Wait slightly over 1:30 (92s) so Firestore server request.time >= emptySince + 90s is guaranteed
            delay(92_000L)
            getFirestoreRepo()?.destroyRoomIfEmptyFor90Seconds(roomCode)
            pendingEmptyDestroyJobs.remove(roomCode)
        }
    }

    fun stopOnlineObservers(clearActiveRoom: Boolean = true) {
        observedOnlineUid = null
        myRoomsJob?.cancel()
        historyJob?.cancel()
        hokmHistoryJob?.cancel()
        activeRoomJob?.cancel()
        roomActionsJob?.cancel()
        stopChinatownOnlineLifecycleJobs()
        roomChatJob?.cancel()
        emptyRoomSweeperJob?.cancel()
        blockedUsersJob?.cancel()
        stopDirectCallObservers()
        leaderboardJob?.cancel()
        myLeaderboardJob?.cancel()
        pendingEmptyDestroyJobs.values.forEach { it.cancel() }
        pendingEmptyDestroyJobs.clear()
        latestObservedOnlineRooms = emptyList()
        autoDeleteInFlightRoomCodes.clear()
        myRoomsJob = null
        historyJob = null
        hokmHistoryJob = null
        activeRoomJob = null
        roomActionsJob = null
        roomChatJob = null
        emptyRoomSweeperJob = null
        blockedUsersJob = null
        leaderboardJob = null
        myLeaderboardJob = null
        processedOnlineActionIds.clear()
        seenChatMessageIds.clear()
        hasInitializedChatSnapshot = false
        _uiState.update {
            it.copy(
                isGoogleSignedIn = false,
                signedInUid = null,
                activeOnlineRoomCode = if (clearActiveRoom) null else it.activeOnlineRoomCode,
                activeOnlineRoom = if (clearActiveRoom) null else it.activeOnlineRoom,
                onlineRoomsState = OnlineUiState.Idle,
                unfinishedOnlineRooms = emptyList(),
                matchHistoryState = OnlineUiState.Idle,
                roomChatState = if (clearActiveRoom) RoomChatUiState() else it.roomChatState,
                blockedUsers = emptyList(),
                blockedUids = emptySet(),
                callPrivacyState = CallPrivacyUiSnapshot(),
                directCallState = DirectCallUiSnapshot(),
                leaderboardState = OnlineUiState.Idle,
                myLeaderboardEntry = null,
            )
        }
    }

    // ==================== FRIENDS, PRESENCE & DIRECT ROOM INVITES ====================

    fun startFriendsObserversForSignedInUser(uid: String) {
        if (uid.isBlank()) return
        val repo = getFriendsRepo()
        if (repo == null) {
            _uiState.update {
                it.copy(
                    friendsState = it.friendsState.copy(
                        friendshipsState = OnlineUiState.Error(
                            "Friends requires Firebase configuration in this build."
                        )
                    )
                )
            }
            return
        }
        stopFriendsObservers()
        _uiState.update {
            it.copy(
                friendsState = it.friendsState.copy(
                    friendshipsState = OnlineUiState.Loading,
                )
            )
        }

        // Start presence upsert + 45s heartbeat while active
        presenceHeartbeatJob = viewModelScope.launch {
            while (true) {
                if (currentOnlineUser()?.uid != uid) break
                val snap = _uiState.value
                val (statusText, activeGameId) = resolveCurrentPresence(snap)
                repo.upsertPresence(
                    displayName = snap.localDisplayName.ifBlank { currentOnlineUser()?.displayName ?: "Guild Player" },
                    avatarId = snap.localAvatarId,
                    online = true,
                    statusText = statusText,
                    activeGameId = activeGameId,
                ).onSuccess { profile ->
                    _uiState.update { cur ->
                        cur.copy(friendsState = cur.friendsState.copy(myProfile = profile))
                    }
                    if (profile.friendCode.length == 6) {
                        localStorageRepo.cacheFriendCode(profile.friendCode)
                    }
                }
                delay(45_000L)
            }
        }

        // Observe bidirectional friendships & friend requests
        friendshipsJob = viewModelScope.launch {
            repo.observeMyFriendships()
                .map<List<FriendshipRecord>, OnlineUiState<List<FriendshipRecord>>> { OnlineUiState.Success(it) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(OnlineUiState.Error((fsErr ?: error).message ?: "Failed to load friends."))
                }
                .collect { state ->
                    _uiState.update { cur ->
                        cur.copy(friendsState = cur.friendsState.copy(friendshipsState = state))
                    }
                    if (state is OnlineUiState.Success) {
                        val uids = state.data
                            .filter { it.status == "ACCEPTED" }
                            .map { it.otherUid(uid) }
                            .distinct()
                            .sorted()
                        if (uids != observedFriendUidKey) {
                            observedFriendUidKey = uids
                            restartFriendProfileObserver(repo, uids)
                        }
                    }
                }
        }

        // Observe direct game room invitations (filtering out blocked senders)
        roomInvitesJob = viewModelScope.launch {
            repo.observeMyRoomInvites()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { invites ->
                    val nowMs = System.currentTimeMillis()
                    val blocked = _uiState.value.blockedUids
                    val (expiredInvites, liveInvites) = invites
                        .filterNot { it.senderUid in blocked }
                        .partition { it.isExpired(nowMs) }
                    if (expiredInvites.isNotEmpty()) {
                        viewModelScope.launch {
                            for (inv in expiredInvites) {
                                repo.deleteExpiredInvite(inv.id)
                            }
                        }
                    }
                    _uiState.update { cur ->
                        cur.copy(friendsState = cur.friendsState.copy(roomInvites = liveInvites))
                    }
                }
        }
    }

    private fun restartFriendProfileObserver(repo: FirestoreFriendsRepository, friendUids: List<String>) {
        friendProfilesJob?.cancel()
        if (friendUids.isEmpty()) {
            _uiState.update { cur ->
                cur.copy(friendsState = cur.friendsState.copy(friendProfiles = emptyMap()))
            }
            return
        }
        friendProfilesJob = viewModelScope.launch {
            repo.observeFriendProfiles(friendUids)
                .retryWhen { cause, attempt ->
                    val fsErr = generateSequence(cause) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && cause is CancellationException) throw cause
                    if (currentOnlineUser() == null || observedFriendUidKey != friendUids) return@retryWhen false
                    Log.w("GuildHallVoice", "Friend profile listener error (attempt=${attempt + 1}): ${cause::class.simpleName}")
                    delay(minOf(15_000L, 2_000L * (attempt + 1)))
                    currentOnlineUser() != null && observedFriendUidKey == friendUids
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { profileMap ->
                    _uiState.update { cur ->
                        cur.copy(friendsState = cur.friendsState.copy(friendProfiles = profileMap))
                    }
                }
        }
    }

    /**
     * Ensures live presence heartbeat, friend presence observer, and direct-call listener stay healthy
     * whenever the user returns to foreground.
     */
    fun refreshOnlinePresenceOnForeground() {
        nudgeChinatownBotIfNeeded()
        val uid = currentOnlineUser()?.uid ?: return
        if (observedOnlineUid == uid) {
            if (myRoomsJob?.isActive != true) {
                startOnlineObserversForSignedInUser(uid, forceRestart = true)
                syncPresenceIfSignedIn()
                return
            }
            if (friendshipsJob?.isActive != true) {
                startFriendsObserversForSignedInUser(uid)
            }
            if (directCallsJob?.isActive != true) {
                startDirectCallObservers(uid)
            }
            val friendRepo = getFriendsRepo()
            if (friendRepo != null && observedFriendUidKey.isNotEmpty() && friendProfilesJob?.isActive != true) {
                restartFriendProfileObserver(friendRepo, observedFriendUidKey)
            }
            val activeCode = _uiState.value.activeOnlineRoom?.roomCode ?: _uiState.value.activeOnlineRoomCode
            if (!activeCode.isNullOrBlank()) {
                if (activeRoomJob?.isActive != true) {
                    openOnlineRoom(activeCode, preloadedRoom = _uiState.value.activeOnlineRoom)
                } else {
                    if (roomChatJob?.isActive != true) {
                        startRoomChatObserver(activeCode, uid)
                    }
                    val activeRoom = _uiState.value.activeOnlineRoom
                    if (activeRoom != null &&
                        activeRoom.gameId == GameCatalog.CHINATOWN_ID &&
                        activeRoom.hostUid == uid &&
                        activeRoom.status == "IN_PROGRESS" &&
                        roomActionsJob?.isActive != true
                    ) {
                        startHostOnlineActionProcessor(activeCode)
                    }
                }
            }
            if (latestObservedOnlineRooms.isNotEmpty()) {
                applyObservedRoomsPartition(latestObservedOnlineRooms)
            }
            syncPresenceIfSignedIn()
        } else {
            startOnlineObserversForSignedInUser(uid)
        }
    }

    fun stopFriendsObservers() {
        friendshipsJob?.cancel()
        friendProfilesJob?.cancel()
        roomInvitesJob?.cancel()
        presenceHeartbeatJob?.cancel()
        friendshipsJob = null
        friendProfilesJob = null
        roomInvitesJob = null
        presenceHeartbeatJob = null
        observedFriendUidKey = emptyList()
        _uiState.update {
            it.copy(friendsState = FriendsUiSnapshot())
        }
    }

    suspend fun markOfflineAndStopSocialObservers() {
        val activeCall = _uiState.value.directCallState.activeCall
            ?: _uiState.value.directCallState.outgoingCall
        if (activeCall != null) {
            runCatching { getDirectCallRepo()?.updateDirectCallStatus(activeCall.callId, DirectCallStatus.ENDED) }
        }
        val activeCode = _uiState.value.activeOnlineRoom?.roomCode ?: _uiState.value.activeOnlineRoomCode
        if (!activeCode.isNullOrBlank()) {
            runCatching { getFirestoreRepo()?.markPresenceLeft(activeCode) }
        }
        val repo = getFriendsRepo()
        val user = currentOnlineUser()
        if (repo != null && user != null) {
            val snap = _uiState.value
            runCatching {
                repo.upsertPresence(
                    displayName = snap.localDisplayName.ifBlank { user.displayName ?: "Guild Player" },
                    avatarId = snap.localAvatarId,
                    online = false,
                    statusText = "Offline",
                    activeGameId = "",
                )
            }
        }
        stopMissionsObservers()
        stopFriendsObservers()
        stopOnlineObservers()
    }

    private fun resolveCurrentPresence(snap: SessionUiState): Pair<String, String> {
        val explicitMatch = snap.activeMatchGameIdForPresence
        return when {
            explicitMatch == GameCatalog.RISK_ID -> "Playing Risk" to GameCatalog.RISK_ID
            explicitMatch == GameCatalog.MARS_ID -> "Playing Terraforming Mars" to GameCatalog.MARS_ID
            explicitMatch == GameCatalog.POWERGRID_ID -> "Playing Power Grid" to GameCatalog.POWERGRID_ID
            explicitMatch == GameCatalog.CHINATOWN_ID || snap.gameState != null ->
                "Playing Chinatown" to GameCatalog.CHINATOWN_ID
            snap.activeOnlineRoom?.status == "LOBBY" ->
                "In Room ${snap.activeOnlineRoom.roomCode}" to ""
            else -> "In GuildHall" to ""
        }
    }

    /**
     * Updates the user's live presence `activeGameId` when entering or exiting a Chinatown or Risk match,
     * keeping both friend presence badges and server-side In-Match Do Not Disturb accurate in real time.
     */
    fun setActiveMatchPresence(gameId: String) {
        val cleanGameId = if (gameId in GameCatalog.registeredGameIds) gameId else ""
        if (_uiState.value.activeMatchGameIdForPresence == cleanGameId) return
        _uiState.update { it.copy(activeMatchGameIdForPresence = cleanGameId) }
        syncPresenceIfSignedIn()
    }

    private fun syncPresenceIfSignedIn() {
        val user = currentOnlineUser() ?: return
        val repo = getFriendsRepo() ?: return
        val snap = _uiState.value
        val (statusText, activeGameId) = resolveCurrentPresence(snap)
        viewModelScope.launch {
            repo.upsertPresence(
                displayName = snap.localDisplayName.ifBlank { user.displayName ?: "Guild Player" },
                avatarId = snap.localAvatarId,
                online = true,
                statusText = statusText,
                activeGameId = activeGameId,
            )
        }
    }

    fun sendFriendRequestByCode(rawCode: String) {
        val repo = getFriendsRepo() ?: return
        val snap = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(friendsState = it.friendsState.copy(isBusy = true, statusMessage = null)) }
            repo.sendFriendRequestByCode(
                rawFriendCode = rawCode,
                myDisplayName = snap.localDisplayName,
                myAvatarId = snap.localAvatarId,
            ).onSuccess { targetName ->
                soundManager.play(BoardSfx.TRADE_PROPOSE)
                _uiState.update {
                    it.copy(
                        friendsState = it.friendsState.copy(
                            isBusy = false,
                            statusMessage = "Friend request sent to $targetName!",
                        )
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        friendsState = it.friendsState.copy(
                            isBusy = false,
                            statusMessage = err.message ?: "Could not send friend request.",
                        )
                    )
                }
            }
        }
    }

    fun acceptFriendRequest(friendshipId: String) {
        val repo = getFriendsRepo() ?: return
        val snap = _uiState.value
        viewModelScope.launch {
            repo.acceptFriendRequest(
                friendshipId = friendshipId,
                myDisplayName = snap.localDisplayName,
                myAvatarId = snap.localAvatarId,
            ).onSuccess {
                soundManager.play(BoardSfx.MILESTONE_FANFARE)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(friendsState = it.friendsState.copy(statusMessage = err.message ?: "Failed to accept request."))
                }
            }
        }
    }

    fun removeOrDeclineFriendship(friendshipId: String) {
        val repo = getFriendsRepo() ?: return
        viewModelScope.launch {
            repo.deleteFriendship(friendshipId)
                .onFailure { err ->
                    _uiState.update {
                        it.copy(friendsState = it.friendsState.copy(statusMessage = err.message ?: "Failed to update friendship."))
                    }
                }
        }
    }

    fun inviteFriendToActiveRoom(friendUid: String, friendName: String) {
        val friendsRepo = getFriendsRepo() ?: return
        val user = currentOnlineUser() ?: return
        val room = _uiState.value.activeOnlineRoom ?: return
        if (room.status != "LOBBY") return
        val maxPlayers = GameCatalog.gameById(room.gameId)?.maxPlayers ?: 5
        if (friendUid in room.memberUids) {
            val msg = "$friendName is already in Room ${room.roomCode}."
            _uiState.update {
                it.copy(
                    friendsState = it.friendsState.copy(statusMessage = msg),
                    bannerMessage = msg,
                )
            }
            return
        }
        if (room.roster.size >= maxPlayers) {
            val msg = "Room ${room.roomCode} is already full ($maxPlayers/$maxPlayers players)."
            _uiState.update {
                it.copy(
                    friendsState = it.friendsState.copy(statusMessage = msg),
                    bannerMessage = msg,
                )
            }
            return
        }
        if (
            OnlineRoomInvitePlanner.hasPendingOutgoingInvite(
                roomInvites = _uiState.value.friendsState.roomInvites,
                senderUid = user.uid,
                recipientUid = friendUid,
                roomCode = room.roomCode,
            )
        ) {
            val msg = "Invite to Room ${room.roomCode} is already pending for $friendName."
            _uiState.update {
                it.copy(
                    friendsState = it.friendsState.copy(statusMessage = msg),
                    bannerMessage = msg,
                )
            }
            return
        }
        if (!onlineOperationGate.tryBeginInvite(room.roomCode, friendUid)) return
        val snap = _uiState.value
        val senderName = snap.localDisplayName.ifBlank { user.displayName ?: "Guild Player" }
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(friendsState = it.friendsState.copy(isBusy = true)) }
                friendsRepo.sendRoomInvite(
                    recipientUid = friendUid,
                    roomCode = room.roomCode,
                    gameId = room.gameId,
                    senderName = senderName,
                    senderAvatarId = snap.localAvatarId,
                ).onSuccess {
                    soundManager.play(BoardSfx.TRADE_PROPOSE)
                    val msg = "Room ${room.roomCode} invite sent to $friendName!"
                    _uiState.update {
                        it.copy(
                            friendsState = it.friendsState.copy(isBusy = false, statusMessage = msg),
                            bannerMessage = msg,
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            friendsState = it.friendsState.copy(
                                isBusy = false,
                                statusMessage = err.message ?: "Could not send room invite.",
                            )
                        )
                    }
                }
            } finally {
                onlineOperationGate.endInvite(room.roomCode, friendUid)
            }
        }
    }

    /**
     * Creates ONE private online room for [gameId] (which must be a valid registered game type)
     * and dispatches room invites to all valid selected [recipients] only AFTER creation succeeds.
     */
    fun createRoomAndInviteFriends(
        gameId: String,
        recipients: List<Pair<String, String>>,
        preparationStageEnabled: Boolean = false,
        initialExtraBoardState: Map<String, Any> = emptyMap(),
        onRoomReady: (gameId: String, roomCode: String) -> Unit = { _, _ -> },
    ) {
        if (gameId !in GameCatalog.registeredGameIds) {
            val msg = "Please select a game type before creating a room."
            _uiState.update {
                it.copy(
                    friendsState = it.friendsState.copy(statusMessage = msg),
                    bannerMessage = msg,
                )
            }
            return
        }
        val onlineRepo = getFirestoreRepo()
        if (onlineRepo == null) {
            postBanner("Online multiplayer requires Firebase configuration in this build.")
            return
        }
        val friendsRepo = getFriendsRepo()
        if (recipients.isNotEmpty() && friendsRepo == null) {
            postBanner("Online friends service is unavailable in this build.")
            return
        }
        val user = currentOnlineUser()
        if (user == null) {
            postBanner("Sign in with Google first to create an online room.")
            return
        }
        if (!onlineOperationGate.tryBeginRoomCreate()) return
        val snap = _uiState.value
        val playerName = snap.localDisplayName.ifBlank { user.displayName ?: "Host" }
        val validRecipients = OnlineRoomInvitePlanner.sanitizeInviteRecipients(
            gameId = gameId,
            hostUid = user.uid,
            recipients = recipients,
        )
        viewModelScope.launch {
            try {
                _uiState.update {
                    it.copy(
                        isOnlineBusy = true,
                        friendsState = it.friendsState.copy(isBusy = true, statusMessage = null),
                    )
                }
                onlineRepo.createRoom(
                    playerName = playerName,
                    avatarId = snap.localAvatarId,
                    gameId = gameId,
                    preparationStageEnabled = preparationStageEnabled,
                    initialExtraBoardState = initialExtraBoardState,
                ).onSuccess { roomCode ->
                    val initialSummary = onlineRepo.buildInitialHostRoomSummary(
                        roomCode = roomCode,
                        hostUid = user.uid,
                        playerName = playerName,
                        avatarId = snap.localAvatarId,
                        gameId = gameId,
                        preparationStageEnabled = preparationStageEnabled,
                        initialExtraBoardState = initialExtraBoardState,
                    )
                    openOnlineRoom(roomCode, preloadedRoom = initialSummary)
                    var sentCount = 0
                    var failedCount = 0
                    if (validRecipients.isNotEmpty() && friendsRepo != null) {
                        for ((friendUid, _) in validRecipients) {
                            val res = friendsRepo.sendRoomInvite(
                                recipientUid = friendUid,
                                roomCode = roomCode,
                                gameId = gameId,
                                senderName = playerName,
                                senderAvatarId = snap.localAvatarId,
                            )
                            if (res.isSuccess) sentCount++ else failedCount++
                        }
                    }
                    soundManager.play(
                        if (sentCount > 0) BoardSfx.TRADE_PROPOSE else BoardSfx.MILESTONE_FANFARE
                    )
                    val statusMsg = when {
                        validRecipients.isEmpty() -> "Private room $roomCode created!"
                        sentCount == 1 && failedCount == 0 ->
                            "Room $roomCode created & invite sent to ${validRecipients.first().second}!"
                        sentCount > 0 && failedCount == 0 ->
                            "Room $roomCode created & $sentCount invites sent!"
                        sentCount > 0 ->
                            "Room $roomCode created: $sentCount invite(s) sent, $failedCount failed."
                        else ->
                            "Room $roomCode created, but invites could not be sent."
                    }
                    _uiState.update {
                        it.copy(
                            isOnlineBusy = false,
                            friendsState = it.friendsState.copy(
                                isBusy = false,
                                statusMessage = statusMsg,
                            ),
                            bannerMessage = statusMsg,
                        )
                    }
                    onRoomReady(gameId, roomCode)
                }.onFailure { err ->
                    val errMsg = err.message ?: "Could not create room for invite."
                    _uiState.update {
                        it.copy(
                            isOnlineBusy = false,
                            friendsState = it.friendsState.copy(
                                isBusy = false,
                                statusMessage = errMsg,
                            ),
                            bannerMessage = errMsg,
                        )
                    }
                }
            } finally {
                onlineOperationGate.endRoomCreate()
            }
        }
    }

    fun createRoomAndInviteFriend(
        friendUid: String,
        friendName: String,
        gameId: String,
        onRoomReady: (gameId: String, roomCode: String) -> Unit,
    ) {
        createRoomAndInviteFriends(
            gameId = gameId,
            recipients = listOf(friendUid to friendName),
            onRoomReady = onRoomReady,
        )
    }

    fun acceptRoomInviteAndJoin(
        invite: RoomInviteRecord,
        onJoinedRoom: (gameId: String, roomCode: String) -> Unit,
    ) {
        val onlineRepo = getFirestoreRepo() ?: return
        val friendsRepo = getFriendsRepo() ?: return
        val user = currentOnlineUser() ?: return
        if (!onlineOperationGate.tryBeginRoomJoin()) return
        val snap = _uiState.value
        val playerName = snap.localDisplayName.ifBlank { user.displayName ?: "Player" }
        val normalizedTargetCode = invite.roomCode.trim().uppercase()
        val previousRoomCode = snap.activeOnlineRoom?.roomCode ?: snap.activeOnlineRoomCode
        viewModelScope.launch {
            try {
                _uiState.update {
                    it.copy(
                        isOnlineBusy = true,
                        friendsState = it.friendsState.copy(isBusy = true, statusMessage = null),
                    )
                }
                if (!previousRoomCode.isNullOrBlank() && previousRoomCode != normalizedTargetCode) {
                    runCatching { onlineRepo.markPresenceLeft(previousRoomCode) }
                }
                onlineRepo.joinRoomReturningSummary(
                    rawCode = normalizedTargetCode,
                    playerName = playerName,
                    avatarId = snap.localAvatarId,
                ).onSuccess { joinedRoom ->
                    friendsRepo.respondToRoomInvite(invite.id, accept = true)
                    // Clean up duplicate pending invites targeting this same joined room
                    val duplicatePendingIds = _uiState.value.friendsState.roomInvites
                        .filter { other ->
                            other.id != invite.id &&
                                other.status == "PENDING" &&
                                other.recipientUid == user.uid &&
                                other.roomCode.trim().uppercase() == joinedRoom.roomCode
                        }
                        .map { it.id }
                    for (dupId in duplicatePendingIds) {
                        friendsRepo.respondToRoomInvite(dupId, accept = true)
                    }

                    openOnlineRoom(joinedRoom.roomCode, preloadedRoom = joinedRoom)

                    val destination = OnlineRoomInvitePlanner.resolvePostInviteJoinDestination(joinedRoom)
                    if (
                        destination == PostInviteJoinDestination.ENTER_MATCH &&
                        joinedRoom.gameId == GameCatalog.CHINATOWN_ID &&
                        joinedRoom.gameState != null
                    ) {
                        _uiState.update {
                            it.copy(
                                gameState = joinedRoom.gameState,
                                viewingPlayerId = user.uid,
                                privacyCurtainForPlayerId = null,
                            )
                        }
                    }

                    soundManager.play(BoardSfx.TRADE_ACCEPTED)
                    _uiState.update {
                        it.copy(
                            isOnlineBusy = false,
                            friendsState = it.friendsState.copy(isBusy = false, statusMessage = null),
                        )
                    }

                    when (destination) {
                        PostInviteJoinDestination.OPEN_LOBBY -> {
                            onJoinedRoom(joinedRoom.gameId, joinedRoom.roomCode)
                        }
                        PostInviteJoinDestination.ENTER_MATCH -> {
                            // If non-Chinatown state hasn't materialized yet, OnlineLounge shows Entering Match card
                            val hasImmediateMatchState =
                                joinedRoom.gameId == GameCatalog.CHINATOWN_ID && joinedRoom.gameState != null
                            if (!hasImmediateMatchState && joinedRoom.rawBoardState.isEmpty()) {
                                onJoinedRoom(joinedRoom.gameId, joinedRoom.roomCode)
                            }
                        }
                        PostInviteJoinDestination.ROOM_UNAVAILABLE -> Unit
                    }
                }.onFailure { err ->
                    if (OnlineRoomInvitePlanner.shouldAutoDismissFailedInvite(err)) {
                        runCatching { friendsRepo.respondToRoomInvite(invite.id, accept = false) }
                    }
                    val errMsg = err.message ?: "Could not join invited room."
                    _uiState.update {
                        it.copy(
                            isOnlineBusy = false,
                            friendsState = it.friendsState.copy(
                                isBusy = false,
                                statusMessage = errMsg,
                            ),
                            bannerMessage = errMsg,
                        )
                    }
                }
            } finally {
                onlineOperationGate.endRoomJoin()
            }
        }
    }

    fun declineRoomInvite(inviteId: String) {
        val friendsRepo = getFriendsRepo() ?: return
        viewModelScope.launch {
            friendsRepo.respondToRoomInvite(inviteId, accept = false)
        }
    }

    fun clearFriendsStatusMessage() {
        _uiState.update { it.copy(friendsState = it.friendsState.copy(statusMessage = null)) }
    }

    fun sendFriendRequestToPlayer(
        targetUid: String,
        targetDisplayName: String,
        targetAvatarId: Int,
    ) {
        val repo = getFriendsRepo() ?: return
        val user = currentOnlineUser()
        if (user == null) {
            postBanner("Sign in with Google to send friend invites.")
            return
        }
        if (targetUid == user.uid) return
        if (targetUid in _uiState.value.blockedUids) {
            postBanner("Unblock $targetDisplayName before sending a friend request.")
            return
        }
        val snap = _uiState.value
        viewModelScope.launch {
            repo.sendFriendRequestByUid(
                targetUid = targetUid,
                targetDisplayName = targetDisplayName,
                targetAvatarId = targetAvatarId,
                myDisplayName = snap.localDisplayName.ifBlank { user.displayName ?: "Guild Player" },
                myAvatarId = snap.localAvatarId,
            ).onSuccess { name ->
                soundManager.play(BoardSfx.TRADE_PROPOSE)
                postBanner("Friend request sent to $name!")
            }.onFailure { err ->
                postBanner(err.message ?: "Could not send friend request.")
            }
        }
    }

    // ==================== BLOCKING, LEADERBOARD & PLAYER PROFILES ====================

    private fun startBlockedUsersObserver(uid: String) {
        blockedUsersJob?.cancel()
        val repo = getBlockRepo() ?: return
        blockedUsersJob = viewModelScope.launch {
            repo.observeBlockedUsers()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { blockedList ->
                    val blockedSet = blockedList.map { it.blockedUid }.toSet()
                    _uiState.update { cur ->
                        val filteredInvites = cur.friendsState.roomInvites.filterNot { it.senderUid in blockedSet }
                        cur.copy(
                            blockedUsers = blockedList,
                            blockedUids = blockedSet,
                            friendsState = cur.friendsState.copy(roomInvites = filteredInvites),
                        )
                    }
                }
        }
    }

    fun blockPlayer(targetUid: String, displayName: String, avatarId: Int) {
        val repo = getBlockRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        if (targetUid == uid) return
        viewModelScope.launch {
            // Immediately terminate any active or ringing direct call with the user being blocked
            terminateDirectCallWithUser(targetUid)
            repo.blockUser(targetUid, displayName, avatarId)
                .onSuccess {
                    soundManager.play(BoardSfx.BUTTON_CLICK)
                    postBanner("$displayName has been blocked.")
                }
                .onFailure { err ->
                    postBanner(err.message ?: "Could not block player.")
                }
        }
    }

    fun unblockPlayer(targetUid: String) {
        val repo = getBlockRepo() ?: return
        if (currentOnlineUser()?.uid == null) return
        viewModelScope.launch {
            repo.unblockUser(targetUid)
                .onSuccess {
                    postBanner("Player unblocked.")
                }
                .onFailure { err ->
                    postBanner(err.message ?: "Could not unblock player.")
                }
        }
    }

    // ==================== CALL PRIVACY & DIRECT FRIEND VOICE CALLS ====================

    private fun startDirectCallObservers(uid: String) {
        stopDirectCallObservers()
        val repo = getDirectCallRepo() ?: return

        callPrivacyJob = viewModelScope.launch {
            repo.observeMyCallPrivacy()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { settings ->
                    _uiState.update { cur ->
                        cur.copy(callPrivacyState = cur.callPrivacyState.copy(settings = settings))
                    }
                }
        }

        callExceptionsJob = viewModelScope.launch {
            repo.observeMyCallExceptions()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { exceptions ->
                    _uiState.update { cur ->
                        cur.copy(callPrivacyState = cur.callPrivacyState.copy(exceptions = exceptions))
                    }
                }
        }

        directCallsJob = viewModelScope.launch {
            repo.observeMyDirectCalls()
                .retryWhen { cause, attempt ->
                    val fsErr = generateSequence(cause) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && cause is CancellationException) throw cause
                    if (currentOnlineUser()?.uid != uid) return@retryWhen false
                    Log.w(
                        "GuildHallVoice",
                        "Direct call listener retry (attempt=${attempt + 1}, code=${fsErr?.code ?: cause.javaClass.simpleName})",
                    )
                    delay(minOf(15_000L, 2_000L * (attempt + 1)))
                    currentOnlineUser()?.uid == uid
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { calls ->
                    reconcileDirectCallsSnapshot(uid, calls)
                }
        }
    }

    private fun stopDirectCallObservers() {
        callPrivacyJob?.cancel()
        callExceptionsJob?.cancel()
        directCallsJob?.cancel()
        directCallTimeoutJob?.cancel()
        directCallNoticeJob?.cancel()
        callPrivacyJob = null
        callExceptionsJob = null
        directCallsJob = null
        directCallTimeoutJob = null
        directCallNoticeJob = null
        handledTerminalDirectCallIds.clear()
        hasInitializedDirectCallsSnapshot = false
        firstSeenDirectRingMs.clear()
        knownLiveDirectCallIds.clear()
        pendingOutgoingDirectCall = null
        pendingOutgoingDirectCallAtMs = 0L
        pendingActiveDirectCall = null
        pendingActiveDirectCallAtMs = 0L
        prunedTerminalDirectCallIds.clear()
    }

    private fun reconcileDirectCallsSnapshot(myUid: String, calls: List<DirectCallRecord>) {
        val nowMs = System.currentTimeMillis()
        val snap = _uiState.value
        val prevState = snap.directCallState
        val inMatchDnd = snap.callPrivacyState.settings.inMatchDnd
        val currentlyInMatch = snap.activeMatchGameIdForPresence.isNotBlank() || snap.gameState != null

        val result = DirectCallLogic.reconcileSnapshot(
            myUid = myUid,
            calls = calls,
            nowMs = nowMs,
            prevActive = prevState.activeCall,
            prevOutgoing = prevState.outgoingCall,
            blockedUids = snap.blockedUids,
            callBannedUids = snap.callPrivacyState.callBannedUids,
            inMatchDnd = inMatchDnd,
            currentlyInMatch = currentlyInMatch,
            hasInitializedSnapshot = hasInitializedDirectCallsSnapshot,
            firstSeenRingMs = firstSeenDirectRingMs,
            knownLiveCallIds = knownLiveDirectCallIds,
            handledTerminalCallIds = handledTerminalDirectCallIds,
            pendingOutgoingCall = pendingOutgoingDirectCall,
            pendingOutgoingSetAtMs = pendingOutgoingDirectCallAtMs,
            pendingActiveCall = pendingActiveDirectCall,
            pendingActiveSetAtMs = pendingActiveDirectCallAtMs,
            prunedTerminalCallIds = prunedTerminalDirectCallIds,
        )

        hasInitializedDirectCallsSnapshot = true
        firstSeenDirectRingMs.clear()
        firstSeenDirectRingMs.putAll(result.updatedFirstSeenRingMs)
        handledTerminalDirectCallIds.addAll(result.newlyHandledTerminalIds)
        result.activeCall?.let { knownLiveDirectCallIds.add(it.callId) }
        if (result.clearPendingOutgoing) {
            pendingOutgoingDirectCall = null
            pendingOutgoingDirectCallAtMs = 0L
        }
        if (result.clearPendingActive) {
            pendingActiveDirectCall = null
            pendingActiveDirectCallAtMs = 0L
        }

        if (result.activeCall != null || (prevState.outgoingCall != null && result.outgoingCall == null)) {
            directCallTimeoutJob?.cancel()
        }

        result.noticeEn?.let { en ->
            postDirectCallNotice(en = en, fa = result.noticeFa ?: en)
        }

        val repo = getDirectCallRepo()
        if (repo != null) {
            for ((callId, status) in result.statusUpdatesToSend) {
                viewModelScope.launch {
                    repo.updateDirectCallStatus(callId, status)
                }
            }
            for (staleCallId in result.callIdsToEndAsStale) {
                viewModelScope.launch {
                    repo.updateDirectCallStatus(staleCallId, DirectCallStatus.ENDED)
                }
            }
            for (deleteCallId in result.terminalCallIdsToDelete) {
                if (prunedTerminalDirectCallIds.add(deleteCallId)) {
                    viewModelScope.launch {
                        repo.deleteTerminalDirectCall(deleteCallId)
                    }
                }
            }
        }

        _uiState.update { cur ->
            cur.copy(
                directCallState = cur.directCallState.copy(
                    activeCall = result.activeCall,
                    outgoingCall = result.outgoingCall,
                    incomingCall = result.incomingCall,
                )
            )
        }
    }

    fun updateCallPrivacy(whoCanCall: CallPrivacyWhoCanCall, inMatchDnd: Boolean) {
        val repo = getDirectCallRepo() ?: return
        if (currentOnlineUser() == null) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(callPrivacyState = it.callPrivacyState.copy(isBusy = true))
            }
            repo.updateCallPrivacy(whoCanCall, inMatchDnd)
                .onSuccess {
                    soundManager.play(BoardSfx.BUTTON_CLICK)
                    _uiState.update {
                        it.copy(callPrivacyState = it.callPrivacyState.copy(isBusy = false))
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(callPrivacyState = it.callPrivacyState.copy(isBusy = false))
                    }
                    postBanner(err.message ?: "Could not save call privacy settings.")
                }
        }
    }

    fun setCallException(
        targetUid: String,
        targetName: String,
        targetAvatarId: Int,
        rule: CallExceptionRule,
    ) {
        val repo = getDirectCallRepo() ?: return
        if (currentOnlineUser() == null) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(callPrivacyState = it.callPrivacyState.copy(isBusy = true))
            }
            if (rule == CallExceptionRule.NEVER_ALLOW) {
                terminateDirectCallWithUser(targetUid)
            }
            repo.setCallException(targetUid, targetName, targetAvatarId, rule)
                .onSuccess {
                    soundManager.play(BoardSfx.BUTTON_CLICK)
                    _uiState.update {
                        it.copy(callPrivacyState = it.callPrivacyState.copy(isBusy = false))
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(callPrivacyState = it.callPrivacyState.copy(isBusy = false))
                    }
                    postBanner(err.message ?: "Could not update call exception.")
                }
        }
    }

    fun removeCallException(targetUid: String) {
        val repo = getDirectCallRepo() ?: return
        if (currentOnlineUser() == null) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(callPrivacyState = it.callPrivacyState.copy(isBusy = true))
            }
            repo.removeCallException(targetUid)
                .onSuccess {
                    soundManager.play(BoardSfx.BUTTON_CLICK)
                    _uiState.update {
                        it.copy(callPrivacyState = it.callPrivacyState.copy(isBusy = false))
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(callPrivacyState = it.callPrivacyState.copy(isBusy = false))
                    }
                    postBanner(err.message ?: "Could not remove call exception.")
                }
        }
    }

    /**
     * Quick toggle to ban or unban a friend from calling you WITHOUT blocking or unfriending them.
     */
    fun toggleCallBanFriend(targetUid: String, targetName: String, targetAvatarId: Int) {
        val isCurrentlyBanned = targetUid in _uiState.value.callPrivacyState.callBannedUids
        if (isCurrentlyBanned) {
            removeCallException(targetUid)
            postDirectCallNotice(
                en = "$targetName can call you again according to your Call Privacy.",
                fa = "$targetName طبق تنظیمات حریم خصوصی می‌تواند با شما تماس بگیرد.",
            )
        } else {
            setCallException(targetUid, targetName, targetAvatarId, CallExceptionRule.NEVER_ALLOW)
            postDirectCallNotice(
                en = "$targetName is banned from calling you (still friends).",
                fa = "تماس $targetName مسدود شد (همچنان در لیست دوستان است).",
            )
        }
    }

    fun initiateFriendCall(friendUid: String, friendName: String, friendAvatarId: Int) {
        val repo = getDirectCallRepo() ?: return
        val user = currentOnlineUser()
        if (user == null) {
            postBanner("Sign in with Google to call online friends.")
            return
        }
        val snap = _uiState.value
        if (snap.directCallState.isDialing) return
        if (friendUid in snap.blockedUids) {
            postDirectCallNotice(
                en = "Calls unavailable — $friendName isn't accepting calls right now.",
                fa = "تماس ممکن نیست — $friendName در حال حاضر تماسی نمی‌پذیرد.",
            )
            return
        }
        val existingActive = snap.directCallState.activeCall
        if (existingActive != null && existingActive.partnerUid(user.uid) == friendUid) {
            postDirectCallNotice(
                en = "Already in a voice call with $friendName.",
                fa = "در حال حاضر در تماس صوتی با $friendName هستید.",
            )
            return
        }

        val activeToEnd = existingActive?.callId
        val outgoingToCancel = snap.directCallState.outgoingCall?.callId
        if (activeToEnd != null) {
            handledTerminalDirectCallIds.add(activeToEnd)
            knownLiveDirectCallIds.remove(activeToEnd)
            if (pendingActiveDirectCall?.callId == activeToEnd) {
                pendingActiveDirectCall = null
                pendingActiveDirectCallAtMs = 0L
            }
        }
        if (outgoingToCancel != null) {
            directCallTimeoutJob?.cancel()
            handledTerminalDirectCallIds.add(outgoingToCancel)
            knownLiveDirectCallIds.remove(outgoingToCancel)
            if (pendingOutgoingDirectCall?.callId == outgoingToCancel) {
                pendingOutgoingDirectCall = null
                pendingOutgoingDirectCallAtMs = 0L
            }
        }

        val myName = snap.localDisplayName.ifBlank { user.displayName ?: "Guild Player" }
        val myAvatar = snap.localAvatarId
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    directCallState = it.directCallState.copy(
                        isDialing = true,
                        activeCall = if (activeToEnd != null) null else it.directCallState.activeCall,
                        outgoingCall = if (outgoingToCancel != null) null else it.directCallState.outgoingCall,
                    )
                )
            }
            if (activeToEnd != null) {
                runCatching { repo.updateDirectCallStatus(activeToEnd, DirectCallStatus.ENDED) }
            }
            if (outgoingToCancel != null) {
                runCatching { repo.updateDirectCallStatus(outgoingToCancel, DirectCallStatus.ENDED) }
            }
            repo.initiateDirectCall(
                callerName = myName,
                callerAvatarId = myAvatar,
                calleeUid = friendUid,
                calleeName = friendName,
                calleeAvatarId = friendAvatarId,
            ).onSuccess { call ->
                soundManager.play(BoardSfx.WALKIE_KEY_ON, volumeScale = 0.85f)
                knownLiveDirectCallIds.add(call.callId)
                pendingOutgoingDirectCall = call
                pendingOutgoingDirectCallAtMs = System.currentTimeMillis()
                _uiState.update {
                    it.copy(
                        directCallState = it.directCallState.copy(
                            isDialing = false,
                            outgoingCall = call,
                        )
                    )
                }
                startOutgoingDirectCallTimeout(call)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(directCallState = it.directCallState.copy(isDialing = false))
                }
                if (err is DirectCallUnavailableException) {
                    // Privacy-preserving Telegram-style neutral unavailable notice
                    postDirectCallNotice(
                        en = "Calls unavailable — $friendName isn't accepting calls right now.",
                        fa = "تماس ممکن نیست — $friendName در حال حاضر تماسی نمی‌پذیرد.",
                    )
                } else {
                    postDirectCallNotice(
                        en = err.message ?: "Could not start voice call.",
                        fa = "برقراری تماس صوتی ممکن نشد.",
                    )
                }
            }
        }
    }

    private fun startOutgoingDirectCallTimeout(call: DirectCallRecord) {
        directCallTimeoutJob?.cancel()
        directCallTimeoutJob = viewModelScope.launch {
            delay(DIRECT_CALL_RING_TIMEOUT_MS)
            val currentOutgoing = _uiState.value.directCallState.outgoingCall
            if (currentOutgoing?.callId == call.callId) {
                handledTerminalDirectCallIds.add(call.callId)
                getDirectCallRepo()?.updateDirectCallStatus(call.callId, DirectCallStatus.MISSED)
                _uiState.update {
                    it.copy(directCallState = it.directCallState.copy(outgoingCall = null))
                }
                postDirectCallNotice(
                    en = "No answer from ${call.calleeName}.",
                    fa = "${call.calleeName} پاسخ نداد.",
                )
            }
        }
    }

    fun cancelOutgoingDirectCall() {
        val outgoing = _uiState.value.directCallState.outgoingCall ?: return
        directCallTimeoutJob?.cancel()
        handledTerminalDirectCallIds.add(outgoing.callId)
        knownLiveDirectCallIds.remove(outgoing.callId)
        if (pendingOutgoingDirectCall?.callId == outgoing.callId) {
            pendingOutgoingDirectCall = null
            pendingOutgoingDirectCallAtMs = 0L
        }
        _uiState.update {
            it.copy(directCallState = it.directCallState.copy(outgoingCall = null))
        }
        viewModelScope.launch {
            getDirectCallRepo()?.updateDirectCallStatus(outgoing.callId, DirectCallStatus.ENDED)
        }
    }

    fun answerIncomingDirectCall() {
        val incoming = _uiState.value.directCallState.incomingCall ?: return
        val repo = getDirectCallRepo() ?: return
        knownLiveDirectCallIds.add(incoming.callId)
        viewModelScope.launch {
            repo.answerDirectCall(incoming.callId)
                .onSuccess {
                    soundManager.play(BoardSfx.WALKIE_KEY_ON, volumeScale = 0.9f)
                    val activeRecord = incoming.copy(status = DirectCallStatus.ACTIVE)
                    pendingActiveDirectCall = activeRecord
                    pendingActiveDirectCallAtMs = System.currentTimeMillis()
                    _uiState.update {
                        it.copy(
                            directCallState = it.directCallState.copy(
                                incomingCall = null,
                                activeCall = activeRecord,
                            )
                        )
                    }
                }
                .onFailure {
                    knownLiveDirectCallIds.remove(incoming.callId)
                    handledTerminalDirectCallIds.add(incoming.callId)
                    _uiState.update {
                        it.copy(directCallState = it.directCallState.copy(incomingCall = null))
                    }
                    postDirectCallNotice(
                        en = "Could not connect call.",
                        fa = "اتصال به تماس ممکن نشد.",
                    )
                }
        }
    }

    fun declineIncomingDirectCall() {
        val incoming = _uiState.value.directCallState.incomingCall ?: return
        handledTerminalDirectCallIds.add(incoming.callId)
        knownLiveDirectCallIds.remove(incoming.callId)
        _uiState.update {
            it.copy(directCallState = it.directCallState.copy(incomingCall = null))
        }
        viewModelScope.launch {
            getDirectCallRepo()?.updateDirectCallStatus(incoming.callId, DirectCallStatus.DECLINED)
        }
    }

    fun endActiveDirectCall() {
        val active = _uiState.value.directCallState.activeCall ?: return
        handledTerminalDirectCallIds.add(active.callId)
        knownLiveDirectCallIds.remove(active.callId)
        if (pendingActiveDirectCall?.callId == active.callId) {
            pendingActiveDirectCall = null
            pendingActiveDirectCallAtMs = 0L
        }
        soundManager.play(BoardSfx.WALKIE_ROGER_BEEP, volumeScale = 0.8f)
        _uiState.update {
            it.copy(directCallState = it.directCallState.copy(activeCall = null))
        }
        viewModelScope.launch {
            getDirectCallRepo()?.updateDirectCallStatus(active.callId, DirectCallStatus.ENDED)
        }
    }

    private suspend fun terminateDirectCallWithUser(targetUid: String) {
        val myUid = currentOnlineUser()?.uid ?: return
        val dc = _uiState.value.directCallState
        val repo = getDirectCallRepo() ?: return
        listOfNotNull(dc.activeCall, dc.outgoingCall, dc.incomingCall)
            .filter { it.partnerUid(myUid) == targetUid }
            .forEach { call ->
                handledTerminalDirectCallIds.add(call.callId)
                runCatching { repo.updateDirectCallStatus(call.callId, DirectCallStatus.ENDED) }
            }
        _uiState.update { cur ->
            val st = cur.directCallState
            cur.copy(
                directCallState = st.copy(
                    activeCall = st.activeCall?.takeUnless { it.partnerUid(myUid) == targetUid },
                    outgoingCall = st.outgoingCall?.takeUnless { it.partnerUid(myUid) == targetUid },
                    incomingCall = st.incomingCall?.takeUnless { it.partnerUid(myUid) == targetUid },
                )
            )
        }
    }

    private fun postDirectCallNotice(en: String, fa: String) {
        directCallNoticeJob?.cancel()
        _uiState.update {
            it.copy(directCallState = it.directCallState.copy(noticeEn = en, noticeFa = fa))
        }
        directCallNoticeJob = viewModelScope.launch {
            delay(4_200L)
            _uiState.update {
                it.copy(directCallState = it.directCallState.copy(noticeEn = null, noticeFa = null))
            }
        }
    }

    fun clearDirectCallNotice() {
        directCallNoticeJob?.cancel()
        _uiState.update {
            it.copy(directCallState = it.directCallState.copy(noticeEn = null, noticeFa = null))
        }
    }

    companion object {
        private const val DIRECT_CALL_RING_TIMEOUT_MS = 25_000L
    }

    private fun startLeaderboardObservers(uid: String, filter: LeaderboardGameFilter) {
        leaderboardJob?.cancel()
        myLeaderboardJob?.cancel()
        val repo = getLeaderboardRepo() ?: return
        _uiState.update { it.copy(leaderboardFilter = filter, leaderboardState = OnlineUiState.Loading) }
        leaderboardJob = viewModelScope.launch {
            repo.observeTopLeaderboard(filter = filter, limit = 50L)
                .map<List<LeaderboardEntry>, OnlineUiState<List<LeaderboardEntry>>> { OnlineUiState.Success(it) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(OnlineUiState.Error((fsErr ?: error).message ?: "Failed to load leaderboard."))
                }
                .collect { state ->
                    _uiState.update { it.copy(leaderboardState = state) }
                }
        }
        myLeaderboardJob = viewModelScope.launch {
            repo.observePlayerEntry(uid)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { entry ->
                    _uiState.update { it.copy(myLeaderboardEntry = entry) }
                }
        }
    }

    fun setLeaderboardFilter(filter: LeaderboardGameFilter) {
        if (_uiState.value.leaderboardFilter == filter && _uiState.value.leaderboardState is OnlineUiState.Success) return
        val uid = currentOnlineUser()?.uid
        if (uid != null) {
            startLeaderboardObservers(uid, filter)
        } else {
            _uiState.update { it.copy(leaderboardFilter = filter) }
        }
    }

    fun refreshLeaderboard() {
        val uid = currentOnlineUser()?.uid ?: return
        startLeaderboardObservers(uid, _uiState.value.leaderboardFilter)
    }

    fun loadPlayerProfile(targetUid: String) {
        if (targetUid.isBlank()) return
        _uiState.update {
            it.copy(
                inspectedProfile = InspectedProfileState(
                    targetUid = targetUid,
                    isLoading = true,
                )
            )
        }
        viewModelScope.launch {
            val profile = getFriendsRepo()?.getPlayerProfile(targetUid)?.getOrNull()
            val entry = getLeaderboardRepo()?.getPlayerEntry(targetUid)?.getOrNull()
            _uiState.update {
                it.copy(
                    inspectedProfile = InspectedProfileState(
                        targetUid = targetUid,
                        profile = profile,
                        leaderboardEntry = entry,
                        isLoading = false,
                        errorMessage = if (profile == null && entry == null) "Player profile not found." else null,
                    )
                )
            }
        }
    }

    fun clearInspectedProfile() {
        _uiState.update { it.copy(inspectedProfile = InspectedProfileState()) }
    }

    fun setOnlineVoiceChatEnabled(enabled: Boolean) {
        _uiState.update { it.copy(onlineVoiceChatEnabled = enabled) }
    }

    fun resumeUnfinishedOnlineRoom(
        room: OnlineRoomSummary,
        onNavigateToLobby: (gameId: String, roomCode: String) -> Unit,
    ) {
        openOnlineRoom(room.roomCode, preloadedRoom = room)
        if (room.status == "LOBBY") {
            onNavigateToLobby(room.gameId, room.roomCode)
        }
    }

    /**
     * Detaches the local user from the active online room UI and marks their presence as left
     * WITHOUT removing them from `memberUids`, so the match appears in Unfinished Online Matches
     * for one-tap Resume — and auto-destroys after 1:30 if all players remain absent.
     */
    fun detachActiveOnlineRoomToBackground() {
        val roomCode = _uiState.value.activeOnlineRoom?.roomCode ?: _uiState.value.activeOnlineRoomCode
        activeRoomJob?.cancel()
        roomActionsJob?.cancel()
        stopChinatownOnlineLifecycleJobs()
        roomChatJob?.cancel()
        activeRoomJob = null
        roomActionsJob = null
        roomChatJob = null
        seenChatMessageIds.clear()
        hasInitializedChatSnapshot = false
        if (!roomCode.isNullOrBlank()) {
            matchStore.clearActiveOnlineSession(expectedRoomCode = roomCode)
        }
        _uiState.update {
            it.copy(
                activeOnlineRoomCode = null,
                activeOnlineRoom = null,
                roomChatState = RoomChatUiState(),
            )
        }
        if (!roomCode.isNullOrBlank()) {
            viewModelScope.launch {
                val becameEmpty = getFirestoreRepo()?.markPresenceLeft(roomCode)?.getOrDefault(false) == true
                if (becameEmpty) {
                    scheduleEmptyRoomDestroyCheck(roomCode)
                }
            }
        }
    }

    /**
     * Terminates the currently active online room when the local user is the host and explicitly
     * chose "Terminate Game for Everyone" (used by both Chinatown and Risk online matches).
     */
    fun terminateActiveOnlineRoomAsHost() {
        val room = _uiState.value.activeOnlineRoom ?: return
        activeRoomJob?.cancel()
        roomActionsJob?.cancel()
        stopChinatownOnlineLifecycleJobs()
        roomChatJob?.cancel()
        activeRoomJob = null
        roomActionsJob = null
        roomChatJob = null
        seenChatMessageIds.clear()
        hasInitializedChatSnapshot = false
        matchStore.clearActiveOnlineSession(expectedRoomCode = room.roomCode)
        _uiState.update {
            it.copy(
                activeOnlineRoomCode = null,
                activeOnlineRoom = null,
                gameState = null,
                roomChatState = RoomChatUiState(),
            )
        }
        viewModelScope.launch {
            getFirestoreRepo()?.terminateOnlineRoomAsHost(room)
        }
    }

    fun markActiveRoomPresenceForLifecycle(inForeground: Boolean) {
        val roomCode = _uiState.value.activeOnlineRoom?.roomCode ?: _uiState.value.activeOnlineRoomCode ?: return
        viewModelScope.launch {
            if (inForeground) {
                pendingEmptyDestroyJobs.remove(roomCode)?.cancel()
                getFirestoreRepo()?.markPresenceEntered(roomCode)
            } else {
                val becameEmpty = getFirestoreRepo()?.markPresenceLeft(roomCode)?.getOrDefault(false) == true
                if (becameEmpty) {
                    scheduleEmptyRoomDestroyCheck(roomCode)
                }
            }
        }
    }

    fun createOnlineRoom(
        gameId: String = GameCatalog.CHINATOWN_ID,
        preparationStageEnabled: Boolean = false,
        initialExtraBoardState: Map<String, Any> = emptyMap(),
        onCreated: (String) -> Unit = {},
    ) {
        if (gameId !in GameCatalog.registeredGameIds) {
            postBanner("Please choose a game type before creating a room.")
            return
        }
        val repo = getFirestoreRepo()
        if (repo == null) {
            postBanner("Online multiplayer requires Firebase configuration in this build.")
            return
        }
        val currentUser = currentOnlineUser()
        if (currentUser == null) {
            postBanner("Sign in with Google first to create an online room.")
            return
        }
        if (!onlineOperationGate.tryBeginRoomCreate()) return
        val playerName = _uiState.value.localDisplayName.ifBlank { currentUser.displayName ?: "Host" }
        val avatarId = _uiState.value.localAvatarId
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isOnlineBusy = true) }
                repo.createRoom(
                    playerName = playerName,
                    avatarId = avatarId,
                    gameId = gameId,
                    preparationStageEnabled = preparationStageEnabled,
                    initialExtraBoardState = initialExtraBoardState,
                )
                    .onSuccess { code ->
                        val initialSummary = repo.buildInitialHostRoomSummary(
                            roomCode = code,
                            hostUid = currentUser.uid,
                            playerName = playerName,
                            avatarId = avatarId,
                            gameId = gameId,
                            preparationStageEnabled = preparationStageEnabled,
                            initialExtraBoardState = initialExtraBoardState,
                        )
                        _uiState.update { it.copy(isOnlineBusy = false) }
                        openOnlineRoom(code, preloadedRoom = initialSummary)
                        onCreated(code)
                    }
                    .onFailure { err ->
                        _uiState.update { it.copy(isOnlineBusy = false) }
                        postBanner(err.message ?: "Could not create online room.")
                    }
            } finally {
                onlineOperationGate.endRoomCreate()
            }
        }
    }

    fun joinOnlineRoom(roomCode: String, onJoined: (String) -> Unit = {}) {
        val repo = getFirestoreRepo()
        if (repo == null) {
            postBanner("Online multiplayer requires Firebase configuration in this build.")
            return
        }
        val currentUser = currentOnlineUser()
        if (currentUser == null) {
            postBanner("Sign in with Google first to join a room.")
            return
        }
        if (!onlineOperationGate.tryBeginRoomJoin()) return
        val playerName = _uiState.value.localDisplayName.ifBlank { currentUser.displayName ?: "Player" }
        val avatarId = _uiState.value.localAvatarId
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isOnlineBusy = true) }
                repo.joinRoomReturningSummary(roomCode, playerName, avatarId = avatarId)
                    .onSuccess { joinedRoom ->
                        _uiState.update { it.copy(isOnlineBusy = false) }
                        openOnlineRoom(joinedRoom.roomCode, preloadedRoom = joinedRoom)
                        if (
                            joinedRoom.status == "IN_PROGRESS" &&
                            joinedRoom.gameId == GameCatalog.CHINATOWN_ID &&
                            joinedRoom.gameState != null
                        ) {
                            _uiState.update {
                                it.copy(
                                    gameState = joinedRoom.gameState,
                                    viewingPlayerId = currentUser.uid,
                                    privacyCurtainForPlayerId = null,
                                )
                            }
                        }
                        onJoined(joinedRoom.roomCode)
                    }
                    .onFailure { err ->
                        _uiState.update { it.copy(isOnlineBusy = false) }
                        postBanner(err.message ?: "Could not join room.")
                    }
            } finally {
                onlineOperationGate.endRoomJoin()
            }
        }
    }

    fun openOnlineRoom(roomCode: String, preloadedRoom: OnlineRoomSummary? = null) {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        val normalizedCode = roomCode.trim().uppercase()
        pendingEmptyDestroyJobs.remove(normalizedCode)?.cancel()
        val alreadyObservingSameRoom = activeRoomJob?.isActive == true &&
            _uiState.value.activeOnlineRoomCode == normalizedCode
        if (alreadyObservingSameRoom) {
            if (preloadedRoom != null) {
                _uiState.update { current ->
                    val curRoom = current.activeOnlineRoom
                    val nextRoom = if (curRoom == null || preloadedRoom.revision > curRoom.revision) {
                        preloadedRoom
                    } else {
                        curRoom
                    }
                    val clearedStale = if (nextRoom.status == "LOBBY" && current.gameState?.modeEnum() == GameMode.ONLINE) {
                        null
                    } else {
                        current.gameState
                    }
                    current.copy(
                        activeOnlineRoom = nextRoom,
                        isReconnectingOnlineMatch = false,
                        gameState = clearedStale,
                    )
                }
            } else {
                _uiState.update { current ->
                    if (current.activeOnlineRoom != null && current.isReconnectingOnlineMatch) {
                        current.copy(isReconnectingOnlineMatch = false)
                    } else current
                }
            }
            viewModelScope.launch {
                repo.markPresenceEntered(normalizedCode)
            }
            return
        }

        activeRoomJob?.cancel()
        roomActionsJob?.cancel()
        stopChinatownOnlineLifecycleJobs()
        roomChatJob?.cancel()
        processedOnlineActionIds.clear()
        seenChatMessageIds.clear()
        hasInitializedChatSnapshot = false
        _uiState.update { current ->
            val matchedPreload = preloadedRoom ?: current.activeOnlineRoom?.takeIf { it.roomCode == normalizedCode }
            val clearedStale = if (matchedPreload?.status == "LOBBY" && current.gameState?.modeEnum() == GameMode.ONLINE) {
                null
            } else {
                current.gameState
            }
            current.copy(
                activeOnlineRoomCode = normalizedCode,
                activeOnlineRoom = matchedPreload,
                gameState = clearedStale,
                roomChatState = RoomChatUiState(
                    roomCode = normalizedCode,
                    messagesState = OnlineUiState.Loading,
                ),
            )
        }

        // Mark player actively present in room (cancels any 1:30 empty countdown)
        viewModelScope.launch {
            repo.markPresenceEntered(normalizedCode)
        }

        startRoomChatObserver(normalizedCode, uid)

        activeRoomJob = viewModelScope.launch {
            repo.observeRoomForSession(normalizedCode)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    _uiState.update { it.copy(isReconnectingOnlineMatch = false) }
                    postBanner((fsErr ?: error).message ?: "Lost connection to online room.")
                }
                .collect { room ->
                    if (room == null || room.isInactiveExpired()) {
                        if (room != null) {
                            viewModelScope.launch { repo.destroyRoomIfExpired(room.roomCode) }
                        }
                        matchStore.clearActiveOnlineSession(expectedRoomCode = normalizedCode)
                        roomChatJob?.cancel()
                        roomChatJob = null
                        seenChatMessageIds.clear()
                        hasInitializedChatSnapshot = false
                        _uiState.update {
                            it.copy(
                                activeOnlineRoom = null,
                                activeOnlineRoomCode = null,
                                isReconnectingOnlineMatch = false,
                                gameState = if (it.gameState?.modeEnum() == GameMode.ONLINE) null else it.gameState,
                                roomChatState = RoomChatUiState(),
                            )
                        }
                        if (room != null) {
                            postBanner("Room ${room.roomCode} expired after 1 hour of inactivity and was removed.")
                        }
                        return@collect
                    }
                    when (room.status) {
                        "IN_PROGRESS" -> {
                            matchStore.saveActiveOnlineSession(
                                ActiveOnlineSessionPointer(
                                    gameId = room.gameId,
                                    roomCode = room.roomCode,
                                    savedAtEpochMs = System.currentTimeMillis(),
                                ),
                            )
                        }
                        "FINISHED", "TERMINATED" -> {
                            matchStore.clearActiveOnlineSession(expectedRoomCode = room.roomCode)
                        }
                    }
                    val isChinatownRoom = room.gameId == GameCatalog.CHINATOWN_ID
                    _uiState.update { current ->
                        val nextGame = if (isChinatownRoom) room.gameState else null
                        val updatedGameState = when {
                            room.status == "LOBBY" && current.gameState?.modeEnum() == GameMode.ONLINE -> null
                            isChinatownRoom && room.status != "LOBBY" && nextGame != null -> nextGame
                            !isChinatownRoom && current.gameState?.modeEnum() == GameMode.ONLINE -> null
                            else -> current.gameState
                        }
                        current.copy(
                            activeOnlineRoom = room,
                            isReconnectingOnlineMatch = false,
                            gameState = updatedGameState,
                            viewingPlayerId = if (isChinatownRoom && room.status != "LOBBY") uid else current.viewingPlayerId,
                            privacyCurtainForPlayerId = null,
                        )
                    }
                    if (room.hostUid == uid && room.status == "LOBBY") {
                        processHostOnlinePreparationRequests(room)
                    }
                    if (isChinatownRoom && room.status == "IN_PROGRESS" && room.gameState?.phaseEnum() != GamePhase.GAME_OVER) {
                        ensureChinatownOnlineHeartbeatRunning(normalizedCode)
                        if (room.hostUid == uid) {
                            if (roomActionsJob?.isActive != true) {
                                startHostOnlineActionProcessor(normalizedCode)
                            }
                            ensureChinatownOnlineDisconnectWatchdogRunning(normalizedCode)
                        }
                    } else if (!isChinatownRoom || room.status != "IN_PROGRESS") {
                        stopChinatownOnlineLifecycleJobs()
                    }
                    if (isChinatownRoom && room.status == "FINISHED" && room.gameState != null) {
                        maybeArchiveOnlineMatch(room.gameState, uid)
                    }
                }
        }
    }

    private fun startRoomChatObserver(roomCode: String, currentUid: String) {
        val repo = getFirestoreRepo() ?: return
        roomChatJob?.cancel()
        roomChatJob = viewModelScope.launch {
            repo.observeRoomMessages(roomCode)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    _uiState.update { cur ->
                        cur.copy(
                            roomChatState = cur.roomChatState.copy(
                                messagesState = OnlineUiState.Error(
                                    (fsErr ?: error).message ?: "Unable to sync room chat."
                                )
                            )
                        )
                    }
                }
                .collect { rawMessages ->
                    val blocked = _uiState.value.blockedUids
                    val messages = rawMessages.filterNot { it.senderUid in blocked }
                    val isOpen = _uiState.value.roomChatState.isChatOpen
                    var newlyArrivedFromOthers = 0
                    if (!hasInitializedChatSnapshot) {
                        hasInitializedChatSnapshot = true
                        messages.forEach { seenChatMessageIds.add(it.id) }
                    } else {
                        for (msg in messages) {
                            if (seenChatMessageIds.add(msg.id) && msg.senderUid != currentUid) {
                                newlyArrivedFromOthers++
                            }
                        }
                    }
                    if (newlyArrivedFromOthers > 0) {
                        soundManager.play(BoardSfx.BUTTON_CLICK)
                    }
                    _uiState.update { cur ->
                        val nextUnread = if (isOpen) 0 else cur.roomChatState.unreadCount + newlyArrivedFromOthers
                        cur.copy(
                            roomChatState = cur.roomChatState.copy(
                                roomCode = roomCode,
                                messagesState = OnlineUiState.Success(messages),
                                unreadCount = nextUnread,
                            )
                        )
                    }
                }
        }
    }

    fun sendRoomChatMessage(rawText: String) {
        val repo = getFirestoreRepo() ?: return
        val roomCode = _uiState.value.activeOnlineRoom?.roomCode
            ?: _uiState.value.activeOnlineRoomCode
            ?: return
        val currentUser = currentOnlineUser() ?: return
        val cleanText = RoomChatMessage.sanitizeText(rawText)
        if (cleanText.isEmpty()) return

        val senderName = _uiState.value.localDisplayName
            .ifBlank { currentUser.displayName ?: "Guild Player" }
        val senderAvatarId = _uiState.value.localAvatarId

        viewModelScope.launch {
            _uiState.update { cur ->
                cur.copy(roomChatState = cur.roomChatState.copy(isSending = true, errorMessage = null))
            }
            repo.sendRoomMessage(
                roomCode = roomCode,
                senderName = senderName,
                senderAvatarId = senderAvatarId,
                rawText = cleanText,
            ).onSuccess {
                _uiState.update { cur ->
                    cur.copy(roomChatState = cur.roomChatState.copy(isSending = false, errorMessage = null))
                }
            }.onFailure { err ->
                _uiState.update { cur ->
                    cur.copy(
                        roomChatState = cur.roomChatState.copy(
                            isSending = false,
                            errorMessage = err.message ?: "Could not send message.",
                        )
                    )
                }
            }
        }
    }

    fun setRoomChatOpen(open: Boolean) {
        _uiState.update { cur ->
            cur.copy(
                roomChatState = cur.roomChatState.copy(
                    isChatOpen = open,
                    unreadCount = if (open) 0 else cur.roomChatState.unreadCount,
                )
            )
        }
    }

    fun clearRoomChatError() {
        _uiState.update { cur ->
            cur.copy(roomChatState = cur.roomChatState.copy(errorMessage = null))
        }
    }

    private fun startHostOnlineActionProcessor(roomCode: String) {
        val repo = getFirestoreRepo() ?: return
        roomActionsJob?.cancel()
        roomActionsJob = viewModelScope.launch {
            repo.observeRoomActions(roomCode)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    postBanner((fsErr ?: error).message ?: "Error syncing player moves.")
                }
                .collect { envelopes ->
                    processPendingOnlineActions(roomCode, envelopes)
                }
        }
    }

    private fun stopChinatownOnlineLifecycleJobs() {
        onlineHeartbeatJob?.cancel()
        onlineHeartbeatJob = null
        onlineDisconnectWatchdogJob?.cancel()
        onlineDisconnectWatchdogJob = null
        onlinePlayerLastSeenMs.clear()
    }

    private fun ensureChinatownOnlineHeartbeatRunning(roomCode: String) {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        if (onlineHeartbeatJob?.isActive == true) return
        onlineHeartbeatJob = viewModelScope.launch {
            while (true) {
                val snap = _uiState.value
                val room = snap.activeOnlineRoom
                val state = snap.gameState
                if (room == null ||
                    room.roomCode != roomCode ||
                    room.gameId != GameCatalog.CHINATOWN_ID ||
                    room.status != "IN_PROGRESS" ||
                    state?.phaseEnum() == GamePhase.GAME_OVER
                ) {
                    break
                }
                repo.submitPlayerAction(
                    room = room,
                    action = PlayerAction(
                        actionId = UUID.randomUUID().toString(),
                        senderId = uid,
                        actionType = ActionTypes.CHINATOWN_HEARTBEAT,
                    ),
                )
                delay(20_000L)
            }
        }
    }

    private fun ensureChinatownOnlineDisconnectWatchdogRunning(roomCode: String) {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        if (onlineDisconnectWatchdogJob?.isActive == true) return
        onlineDisconnectWatchdogJob = viewModelScope.launch {
            while (true) {
                delay(5_000L)
                val snap = _uiState.value
                val room = snap.activeOnlineRoom
                val current = room?.gameState ?: snap.gameState
                if (room == null ||
                    room.roomCode != roomCode ||
                    room.hostUid != uid ||
                    room.gameId != GameCatalog.CHINATOWN_ID ||
                    room.status != "IN_PROGRESS" ||
                    current == null ||
                    current.phaseEnum() == GamePhase.GAME_OVER
                ) {
                    break
                }
                val nowMs = System.currentTimeMillis()
                var working: GameState = current
                for (player in current.players) {
                    if (player.id == uid || player.isBot || player.disconnectedAtEpochMs != null) continue
                    val lastSeen = onlinePlayerLastSeenMs[player.id]
                    if (lastSeen != null && (nowMs - lastSeen) >= 35_000L) {
                        working = ChinatownDisconnectSupport.markPlayerDisconnected(working, player.id, nowMs)
                    }
                }
                working = ChinatownDisconnectSupport.processExpiredDisconnects(
                    state = working,
                    nowMs = nowMs,
                    gracePeriodMs = DisconnectGraceCore.RECONNECT_GRACE_MS,
                )
                if (working.revision != current.revision) {
                    _uiState.update { it.copy(gameState = working) }
                    repo.publishHostGameState(roomCode, working)
                }
            }
        }
    }

    fun reclaimOnlineChinatownSeat() {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        val room = _uiState.value.activeOnlineRoom ?: return
        val current = _uiState.value.gameState ?: return
        if (current.modeEnum() != GameMode.ONLINE || current.phaseEnum() == GamePhase.GAME_OVER) return
        if (room.hostUid == uid) {
            val restored = if (current.playerById(uid)?.let { it.isBot || it.replacedByBotFromHuman } == true) {
                ChinatownEngine.restoreHumanPlayer(current, uid)
            } else {
                ChinatownDisconnectSupport.markPlayerReconnected(current, uid)
            }
            if (restored.revision != current.revision) {
                _uiState.update { it.copy(gameState = restored) }
                viewModelScope.launch {
                    repo.publishHostGameState(room.roomCode, restored)
                }
            }
        } else {
            viewModelScope.launch {
                repo.submitPlayerAction(
                    room = room,
                    action = PlayerAction(
                        actionId = UUID.randomUUID().toString(),
                        senderId = uid,
                        actionType = ActionTypes.CHINATOWN_RECLAIM_SEAT,
                    ),
                )
            }
        }
    }

    fun onAppForegrounded() {
        val snap = _uiState.value
        val room = snap.activeOnlineRoom ?: return
        val uid = currentOnlineUser()?.uid ?: return
        val state = snap.gameState
        if (room.gameId == GameCatalog.CHINATOWN_ID &&
            room.status == "IN_PROGRESS" &&
            state?.phaseEnum() != GamePhase.GAME_OVER
        ) {
            ensureChinatownOnlineHeartbeatRunning(room.roomCode)
            if (room.hostUid == uid) {
                if (roomActionsJob?.isActive != true) {
                    startHostOnlineActionProcessor(room.roomCode)
                }
                ensureChinatownOnlineDisconnectWatchdogRunning(room.roomCode)
            }
            val mySeat = state?.playerById(uid)
            if (mySeat != null && ((mySeat.isBot && mySeat.replacedByBotFromHuman) || mySeat.disconnectedAtEpochMs != null)) {
                reclaimOnlineChinatownSeat()
            }
        }
    }

    private suspend fun processPendingOnlineActions(
        roomCode: String,
        envelopes: List<OnlineActionEnvelope>,
    ) {
        val repo = getFirestoreRepo() ?: return
        val pending = envelopes.filter { !it.processed && it.actionId !in processedOnlineActionIds }
        if (pending.isEmpty()) return
        var latestState = _uiState.value.activeOnlineRoom?.gameState ?: _uiState.value.gameState ?: return

        val nowMs = System.currentTimeMillis()
        var mutated = false
        for (env in pending) {
            processedOnlineActionIds.add(env.actionId)
            val actorUid = env.senderUid.ifBlank { env.action.senderId }
            val senderSeat = latestState.playerById(actorUid)
            if (senderSeat == null || senderSeat.hostKicked) {
                repo.markActionProcessed(roomCode, env.actionId)
                continue
            }
            onlinePlayerLastSeenMs[actorUid] = nowMs
            when (env.action.actionType) {
                ActionTypes.CHINATOWN_HEARTBEAT -> {
                    val updated = if (senderSeat.isBot && senderSeat.replacedByBotFromHuman) {
                        ChinatownEngine.restoreHumanPlayer(latestState, actorUid)
                    } else {
                        ChinatownDisconnectSupport.markPlayerReconnected(latestState, actorUid)
                    }
                    if (updated.revision != latestState.revision) {
                        latestState = updated
                        mutated = true
                    }
                }
                ActionTypes.CHINATOWN_DISCONNECT -> {
                    onlinePlayerLastSeenMs.remove(actorUid)
                    val updated = ChinatownDisconnectSupport.markPlayerDisconnected(latestState, actorUid, nowMs)
                    if (updated.revision != latestState.revision) {
                        latestState = updated
                        mutated = true
                    }
                }
                ActionTypes.CHINATOWN_RECLAIM_SEAT -> {
                    val updated = if (senderSeat.isBot && senderSeat.replacedByBotFromHuman) {
                        ChinatownEngine.restoreHumanPlayer(latestState, actorUid)
                    } else {
                        ChinatownDisconnectSupport.markPlayerReconnected(latestState, actorUid)
                    }
                    if (updated.revision != latestState.revision) {
                        latestState = updated
                        mutated = true
                    }
                }
                else -> {
                    if (senderSeat.isBot && !senderSeat.replacedByBotFromHuman) {
                        repo.markActionProcessed(roomCode, env.actionId)
                        continue
                    }
                    if (env.action.senderId == actorUid) {
                        val restored = when {
                            senderSeat.isBot && senderSeat.replacedByBotFromHuman ->
                                ChinatownEngine.restoreHumanPlayer(latestState, actorUid)
                            senderSeat.disconnectedAtEpochMs != null ->
                                ChinatownDisconnectSupport.markPlayerReconnected(latestState, actorUid)
                            else -> latestState
                        }
                        if (restored.revision != latestState.revision) {
                            latestState = restored
                            mutated = true
                        }
                    }
                    val authoritativeAction = env.action.copy(senderId = actorUid)
                    ChinatownEngine.applyAction(latestState, authoritativeAction)
                        .onSuccess { updated ->
                            latestState = updated
                            mutated = true
                        }
                }
            }
            repo.markActionProcessed(roomCode, env.actionId)
        }
        if (mutated) {
            repo.publishHostGameState(roomCode, latestState)
                .onFailure { err -> postBanner(err.message ?: "Failed to sync room state.") }
        }
    }

    // ==================== ONLINE PREPARATION STAGE (SHARED ALL 3 GAMES) ====================

    private fun preservedLobbyBoardEntries(room: OnlineRoomSummary): Map<String, Any> =
        room.rawBoardState.mapNotNull { (k, v) ->
            if (v != null && k != "prepEnabled" && k != "prepJson") k to v else null
        }.toMap()

    fun updateOnlineLobbyBoardOptions(
        expectedGameId: String,
        optionsEntries: Map<String, Any>,
        failureMessage: String = "Could not update match options.",
    ) {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        val room = _uiState.value.activeOnlineRoom ?: return
        if (room.hostUid != uid || room.status != "LOBBY" || room.gameId != expectedGameId) return
        viewModelScope.launch {
            _uiState.update { it.copy(isOnlineBusy = true) }
            repo.publishHostLobbyBoardOptions(
                roomCode = room.roomCode,
                roomRevision = room.revision,
                currentBoardState = room.rawBoardState,
                optionsEntries = optionsEntries,
            ).onFailure { err ->
                postBanner(err.message ?: failureMessage)
            }
            _uiState.update { it.copy(isOnlineBusy = false) }
        }
    }

    fun setOnlinePreparationEnabled(enabled: Boolean) {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        val room = _uiState.value.activeOnlineRoom ?: return
        if (room.hostUid != uid || room.status != "LOBBY") return
        val preserved = preservedLobbyBoardEntries(room)
        viewModelScope.launch {
            _uiState.update { it.copy(isOnlineBusy = true) }
            repo.publishHostLobbyPreparation(
                roomCode = room.roomCode,
                roomRevision = room.revision,
                prepEnabled = enabled,
                prepState = null,
                preservedBoardEntries = preserved,
            ).onFailure { err ->
                postBanner(err.message ?: "Could not update preparation setting.")
            }
            _uiState.update { it.copy(isOnlineBusy = false) }
        }
    }

    fun startOnlinePreparationAsHost(room: OnlineRoomSummary) {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        if (room.hostUid != uid || room.status != "LOBBY") return
        val minPlayers = GameCatalog.gameById(room.gameId)?.minPlayers ?: 2
        if (room.roster.size < minPlayers) {
            postBanner("Need at least $minPlayers players to begin preparation.")
            return
        }
        processedOnlinePrepNonces.clear()
        val initial = GamePreparationEngine.autoAdvanceBots(
            GamePreparationEngine.createPreparation(
                gameId = room.gameId,
                mode = GameMode.ONLINE.name,
                seats = room.roster,
            ),
        )
        val preserved = preservedLobbyBoardEntries(room)
        viewModelScope.launch {
            _uiState.update { it.copy(isOnlineBusy = true) }
            repo.publishHostLobbyPreparation(
                roomCode = room.roomCode,
                roomRevision = room.revision,
                prepEnabled = true,
                prepState = initial,
                updatedRoster = room.roster,
                preservedBoardEntries = preserved,
            ).onFailure { err ->
                postBanner(err.message ?: "Failed to start preparation stage.")
            }
            _uiState.update { it.copy(isOnlineBusy = false) }
        }
    }

    fun cancelOnlinePreparationAsHost() {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        val room = _uiState.value.activeOnlineRoom ?: return
        if (room.hostUid != uid || room.status != "LOBBY") return
        val preserved = preservedLobbyBoardEntries(room)
        viewModelScope.launch {
            _uiState.update { it.copy(isOnlineBusy = true) }
            repo.publishHostLobbyPreparation(
                roomCode = room.roomCode,
                roomRevision = room.revision,
                prepEnabled = room.isPreparationEnabled,
                prepState = null,
                updatedRoster = room.roster,
                preservedBoardEntries = preserved,
            )
            _uiState.update { it.copy(isOnlineBusy = false) }
        }
    }

    fun submitOnlinePreparationRoll(seatId: String) {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        val room = _uiState.value.activeOnlineRoom ?: return
        if (room.status != "LOBBY" || seatId != uid) return
        val prep = room.decodedPreparationState() ?: return
        if (!prep.canSeatRoll(uid)) return

        if (room.hostUid == uid) {
            val action = GamePreparationAction(
                seatId = uid,
                type = com.example.core.preparation.PreparationActionTypes.ROLL_DIE,
                expectedRound = prep.roundNumber,
            )
            GamePreparationEngine.applyAction(prep, action)
                .map { GamePreparationEngine.autoAdvanceBots(it) }
                .onSuccess { updated ->
                    soundManager.play(BoardSfx.DICE_ROLL)
                    val preserved = preservedLobbyBoardEntries(room)
                    viewModelScope.launch {
                        repo.publishHostLobbyPreparation(
                            roomCode = room.roomCode,
                            roomRevision = room.revision,
                            prepEnabled = true,
                            prepState = updated,
                            preservedBoardEntries = preserved,
                        )
                    }
                }
                .onFailure { err -> postBanner(err.message ?: "Unable to roll die.") }
        } else {
            viewModelScope.launch {
                soundManager.play(BoardSfx.DICE_ROLL)
                repo.submitGuestPreparationRequest(
                    roomCode = room.roomCode,
                    type = com.example.core.preparation.PreparationActionTypes.ROLL_DIE,
                    round = prep.roundNumber,
                ).onFailure { err -> postBanner(err.message ?: "Unable to submit roll.") }
            }
        }
    }

    fun submitOnlinePreparationColor(seatId: String, colorIndex: Int) {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        val room = _uiState.value.activeOnlineRoom ?: return
        if (room.status != "LOBBY" || seatId != uid) return
        val prep = room.decodedPreparationState() ?: return
        if (!prep.canSeatPickColor(uid)) return

        if (room.hostUid == uid) {
            val action = GamePreparationAction(
                seatId = uid,
                type = com.example.core.preparation.PreparationActionTypes.PICK_COLOR,
                colorIndex = colorIndex,
            )
            GamePreparationEngine.applyAction(prep, action)
                .map { GamePreparationEngine.autoAdvanceBots(it) }
                .onSuccess { updated ->
                    soundManager.play(BoardSfx.BUTTON_CLICK)
                    val preserved = preservedLobbyBoardEntries(room)
                    viewModelScope.launch {
                        repo.publishHostLobbyPreparation(
                            roomCode = room.roomCode,
                            roomRevision = room.revision,
                            prepEnabled = true,
                            prepState = updated,
                            preservedBoardEntries = preserved,
                        )
                    }
                }
                .onFailure { err -> postBanner(err.message ?: "Unable to select color.") }
        } else {
            viewModelScope.launch {
                soundManager.play(BoardSfx.BUTTON_CLICK)
                repo.submitGuestPreparationRequest(
                    roomCode = room.roomCode,
                    type = com.example.core.preparation.PreparationActionTypes.PICK_COLOR,
                    colorIndex = colorIndex,
                ).onFailure { err -> postBanner(err.message ?: "Unable to submit color choice.") }
            }
        }
    }

    private fun processHostOnlinePreparationRequests(room: OnlineRoomSummary) {
        val repo = getFirestoreRepo() ?: return
        val prep = room.decodedPreparationState() ?: return

        val prepSeatIds = prep.seats.map { it.seatId }.toSet()
        val rosterIds = room.roster.map { it.id }.toSet()
        if (prepSeatIds != rosterIds) {
            val preserved = preservedLobbyBoardEntries(room)
            viewModelScope.launch {
                repo.publishHostLobbyPreparation(
                    roomCode = room.roomCode,
                    roomRevision = room.revision,
                    prepEnabled = room.isPreparationEnabled,
                    prepState = null,
                    updatedRoster = room.roster,
                    preservedBoardEntries = preserved,
                )
            }
            return
        }

        val pending = room.prepRequests.values.filter { req ->
            req.nonce !in processedOnlinePrepNonces && req.seatUid != room.hostUid
        }
        if (pending.isEmpty()) return

        var latestPrep = prep
        var mutated = false
        for (req in pending) {
            processedOnlinePrepNonces.add(req.nonce)
            val action = GamePreparationAction(
                actionId = req.nonce,
                seatId = req.seatUid,
                type = req.type,
                colorIndex = req.colorIndex,
                expectedRound = req.round,
            )
            GamePreparationEngine.applyAction(latestPrep, action)
                .onSuccess { next ->
                    latestPrep = GamePreparationEngine.autoAdvanceBots(next)
                    mutated = true
                }
        }
        if (mutated) {
            val preserved = preservedLobbyBoardEntries(room)
            viewModelScope.launch {
                repo.publishHostLobbyPreparation(
                    roomCode = room.roomCode,
                    roomRevision = room.revision,
                    prepEnabled = true,
                    prepState = latestPrep,
                    preservedBoardEntries = preserved,
                )
            }
        }
    }

    fun startOnlineMatchAsHost(overrideSeats: List<LobbySeat>? = null) {
        val repo = getFirestoreRepo() ?: return
        val uid = currentOnlineUser()?.uid ?: return
        val room = _uiState.value.activeOnlineRoom ?: return
        if (room.hostUid != uid || room.status != "LOBBY") return
        val seats = overrideSeats ?: room.roster
        if (seats.size !in 3..5) {
            postBanner("Need 3 to 5 players in the online lobby to deal Year 1.")
            return
        }
        if (!onlineOperationGate.tryBeginMatchStart()) return
        val deduplicatedSeats = ChinatownEngine.deduplicateSeatNames(seats)
        val state = ChinatownEngine.createNewGame(
            sessionId = room.roomCode,
            mode = GameMode.ONLINE,
            seats = deduplicatedSeats,
        )
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isOnlineBusy = true) }
                repo.publishHostGameState(room.roomCode, state, status = "IN_PROGRESS", updatedRoster = deduplicatedSeats)
                    .onSuccess {
                        _uiState.update {
                            it.copy(
                                isOnlineBusy = false,
                                gameState = state,
                                viewingPlayerId = uid,
                                privacyCurtainForPlayerId = null,
                            )
                        }
                        startHostOnlineActionProcessor(room.roomCode)
                        ensureChinatownOnlineHeartbeatRunning(room.roomCode)
                        ensureChinatownOnlineDisconnectWatchdogRunning(room.roomCode)
                        nudgeChinatownBotIfNeeded()
                    }
                    .onFailure { err ->
                        _uiState.update { it.copy(isOnlineBusy = false) }
                        postBanner(err.message ?: "Failed to start online match.")
                    }
            } finally {
                onlineOperationGate.endMatchStart()
            }
        }
    }

    fun leaveActiveOnlineLobby(terminateIfHost: Boolean = true) {
        val room = _uiState.value.activeOnlineRoom
        val prevState = _uiState.value.gameState
        room?.roomCode?.let { matchStore.clearActiveOnlineSession(expectedRoomCode = it) }
        activeRoomJob?.cancel()
        roomActionsJob?.cancel()
        stopChinatownOnlineLifecycleJobs()
        roomChatJob?.cancel()
        activeRoomJob = null
        roomActionsJob = null
        roomChatJob = null
        seenChatMessageIds.clear()
        hasInitializedChatSnapshot = false
        _uiState.update {
            it.copy(
                activeOnlineRoomCode = null,
                activeOnlineRoom = null,
                gameState = if (it.gameState?.modeEnum() == GameMode.ONLINE) null else it.gameState,
                roomChatState = RoomChatUiState(),
            )
        }
        if (room == null) return
        viewModelScope.launch {
            val repo = getFirestoreRepo()
            val uid = currentOnlineUser()?.uid
            val isHost = uid != null && uid == room.hostUid
            if (room.status == "LOBBY") {
                if (isHost && terminateIfHost) {
                    repo?.terminateOnlineRoomAsHost(room)
                } else {
                    val becameEmpty = repo?.markPresenceLeft(room.roomCode)?.getOrDefault(false) == true
                    if (!isHost) {
                        repo?.leaveLobby(room, terminateIfHost = false)
                    } else if (becameEmpty) {
                        scheduleEmptyRoomDestroyCheck(room.roomCode)
                    }
                }
            } else if (isHost && terminateIfHost) {
                repo?.terminateOnlineRoomAsHost(room)
            } else {
                if (room.gameId == GameCatalog.CHINATOWN_ID &&
                    room.status == "IN_PROGRESS" &&
                    prevState?.phaseEnum() != GamePhase.GAME_OVER &&
                    uid != null
                ) {
                    runCatching {
                        repo?.submitPlayerAction(
                            room = room,
                            action = PlayerAction(
                                actionId = UUID.randomUUID().toString(),
                                senderId = uid,
                                actionType = ActionTypes.CHINATOWN_DISCONNECT,
                            ),
                        )
                    }
                }
                val becameEmpty = repo?.markPresenceLeft(room.roomCode)?.getOrDefault(false) == true
                if (becameEmpty) {
                    scheduleEmptyRoomDestroyCheck(room.roomCode)
                }
            }
        }
    }

    private fun maybeArchiveOnlineMatch(state: GameState, uid: String) {
        val repo = getFirestoreRepo() ?: return
        if (state.sessionId in _uiState.value.archivedMatchSessionIds) return
        val me = state.playerById(uid) ?: return
        val sorted = ChinatownEngine.rankPlayers(state)
        val rank = (sorted.indexOfFirst { it.id == uid } + 1).coerceIn(1, 5)
        val winnerName = sorted.firstOrNull()?.name ?: me.name
        val completedCount = ChinatownEngine.computeAllBusinessChains(state.boardLots)
            .count { it.ownerId == uid && it.complete }
        _uiState.update { it.copy(archivedMatchSessionIds = it.archivedMatchSessionIds + state.sessionId) }
        val activeGameId = _uiState.value.activeOnlineRoom?.gameId ?: GameCatalog.CHINATOWN_ID
        viewModelScope.launch {
            repo.archiveMatchRecord(
                MatchRecord(
                    gameId = activeGameId,
                    mode = state.mode,
                    playerName = me.name,
                    winnerName = winnerName,
                    finalCash = me.cash,
                    rank = rank,
                    playerCount = state.players.size,
                    completedBusinesses = completedCount,
                )
            )
            if (state.modeEnum() == GameMode.ONLINE) {
                val verifiedRoomCode = _uiState.value.activeOnlineRoomCode
                    ?: _uiState.value.activeOnlineRoom?.roomCode
                if (!verifiedRoomCode.isNullOrBlank()) {
                    getLeaderboardRepo()?.recordOnlineMatchResult(
                        roomCode = verifiedRoomCode,
                        gameId = activeGameId,
                        won = rank == 1,
                        playerCount = state.players.size,
                        rank = rank,
                        displayName = _uiState.value.localDisplayName.ifBlank { me.name },
                        avatarId = _uiState.value.localAvatarId,
                    )
                }
            }
        }
    }

    // ==================== UNIFIED GAMEPLAY ACTIONS ====================

    fun toggleKeepLotSelection(lotId: Int) {
        val state = _uiState.value.gameState ?: return
        val activeId = _uiState.value.viewingPlayerId ?: return
        val player = state.playerById(activeId) ?: return
        if (lotId !in player.dealtLotIds) return
        val quota = ChinatownEngine.quotaFor(state.players.size, state.year)
        val maxKeep = minOf(quota.keepLots, player.dealtLotIds.size)

        _uiState.update { current ->
            val next = current.selectedKeepLots.toMutableSet()
            if (lotId in next) {
                next.remove(lotId)
            } else if (next.size < maxKeep) {
                next.add(lotId)
            } else {
                return@update current.copy(bannerMessage = "You can keep at most $maxKeep plots this year.")
            }
            current.copy(
                selectedKeepLots = next,
                inspectedLotId = lotId,
            )
        }
    }

    fun confirmKeepLots() {
        val activeId = _uiState.value.viewingPlayerId ?: return
        val kept = _uiState.value.selectedKeepLots.sorted()
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.KEEP_LOTS,
                keptLotIds = kept,
            )
        )
    }

    fun drawShopsForActivePlayer() {
        val activeId = _uiState.value.viewingPlayerId ?: return
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.DRAW_SHOPS,
            )
        )
    }

    fun selectShopToBuild(shopType: String?) {
        _uiState.update {
            it.copy(selectedShopToBuild = if (it.selectedShopToBuild == shopType) null else shopType)
        }
    }

    fun onLotTappedOnBoard(lotId: Int) {
        val ui = _uiState.value
        val state = ui.gameState ?: return
        val activeId = ui.viewingPlayerId ?: return

        when (state.phaseEnum()) {
            GamePhase.DEAL_LOTS -> {
                val player = state.playerById(activeId)
                if (player != null && lotId in player.dealtLotIds && !player.lotSelectionDone) {
                    toggleKeepLotSelection(lotId)
                } else {
                    _uiState.update { it.copy(inspectedLotId = lotId) }
                }
            }
            GamePhase.BUILD -> {
                val chosenShop = ui.selectedShopToBuild
                val lot = state.lot(lotId)
                val player = state.playerById(activeId)
                val isStagedByMe = player != null && !player.doneBuilding &&
                    state.stagedBuilds.any { it.playerId == activeId && it.lotId == lotId }
                if (chosenShop != null && lot.ownerId == activeId && lot.businessType == null) {
                    dispatchAction(
                        PlayerAction(
                            actionId = UUID.randomUUID().toString(),
                            senderId = activeId,
                            actionType = ActionTypes.PLACE_SHOP,
                            targetLotId = lotId,
                            shopType = chosenShop,
                        )
                    )
                } else if (chosenShop == null && isStagedByMe) {
                    soundManager.play(BoardSfx.BUTTON_CLICK)
                    dispatchAction(
                        PlayerAction(
                            actionId = UUID.randomUUID().toString(),
                            senderId = activeId,
                            actionType = ActionTypes.UNDO_BUILD,
                            targetLotId = lotId,
                            undoAll = false,
                        )
                    )
                } else {
                    _uiState.update { it.copy(inspectedLotId = lotId) }
                }
            }
            else -> {
                _uiState.update { it.copy(inspectedLotId = lotId) }
            }
        }
    }

    fun undoLastBuild() {
        val activeId = _uiState.value.viewingPlayerId ?: return
        soundManager.play(BoardSfx.BUTTON_CLICK)
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.UNDO_BUILD,
                undoAll = false,
            )
        )
    }

    fun undoAllBuilds() {
        val activeId = _uiState.value.viewingPlayerId ?: return
        soundManager.play(BoardSfx.BUTTON_CLICK)
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.UNDO_BUILD,
                undoAll = true,
            )
        )
    }

    fun updateTradeDraft(transform: (TradeDraft) -> TradeDraft) {
        _uiState.update { it.copy(tradeDraft = transform(it.tradeDraft)) }
    }

    fun prepareCounterOffer(offer: TradeOffer) {
        val activeId = _uiState.value.viewingPlayerId ?: return
        // Swap sides so the recipient drafts a counter back to the original sender
        val counterDraft = TradeDraft(
            partnerId = if (offer.fromPlayerId == activeId) offer.toPlayerId else offer.fromPlayerId,
            offeredCash = offer.requestedCash,
            offeredLots = offer.requestedLots.toSet(),
            offeredShops = offer.requestedShops,
            requestedCash = offer.offeredCash,
            requestedLots = offer.offeredLots.toSet(),
            requestedShops = offer.offeredShops,
            counteringOfferId = offer.offerId,
        )
        _uiState.update { it.copy(tradeDraft = counterDraft) }
    }

    fun sendTradeOffer() {
        val ui = _uiState.value
        val state = ui.gameState ?: return
        val activeId = ui.viewingPlayerId ?: return
        val draft = ui.tradeDraft
        if (draft.partnerId.isBlank()) {
            postBanner("Select a trading partner first.")
            return
        }
        val offer = TradeOffer(
            offerId = UUID.randomUUID().toString(),
            fromPlayerId = activeId,
            toPlayerId = draft.partnerId,
            offeredCash = draft.offeredCash,
            offeredLots = draft.offeredLots.sorted(),
            offeredShops = draft.offeredShops,
            requestedCash = draft.requestedCash,
            requestedLots = draft.requestedLots.sorted(),
            requestedShops = draft.requestedShops,
            createdYear = state.year,
            counteringOfferId = draft.counteringOfferId,
        )
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.PROPOSE_TRADE,
                tradeOffer = offer,
            )
        )
        _uiState.update { it.copy(tradeDraft = TradeDraft(partnerId = draft.partnerId)) }
    }

    fun respondToTradeOffer(offerId: String, accept: Boolean) {
        val activeId = _uiState.value.viewingPlayerId ?: return
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.RESPOND_TRADE,
                tradeOfferId = offerId,
                acceptTrade = accept,
            )
        )
    }

    fun toggleDoneTrading(done: Boolean) {
        val activeId = _uiState.value.viewingPlayerId ?: return
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.TOGGLE_DONE_TRADING,
                doneFlag = done,
            )
        )
    }

    fun toggleDoneBuilding(done: Boolean) {
        val activeId = _uiState.value.viewingPlayerId ?: return
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.TOGGLE_DONE_BUILDING,
                doneFlag = done,
            )
        )
    }

    fun advanceFromIncome() {
        val activeId = _uiState.value.viewingPlayerId ?: return
        dispatchAction(
            PlayerAction(
                actionId = UUID.randomUUID().toString(),
                senderId = activeId,
                actionType = ActionTypes.ADVANCE_INCOME,
            )
        )
    }

    private fun dispatchAction(action: PlayerAction) {
        val current = _uiState.value.gameState ?: return
        when (current.modeEnum()) {
            GameMode.PASS_AND_PLAY -> {
                ChinatownEngine.applyAction(current, action)
                    .onSuccess { updated ->
                        if (current.phaseEnum() == GamePhase.DEAL_LOTS && updated.phaseEnum() == GamePhase.TRADE) {
                            soundManager.play(BoardSfx.DRAW_TILES)
                        }
                        val nextViewingId = resolveNextPassAndPlayPlayer(current, updated, _uiState.value.viewingPlayerId)
                        val humanCount = updated.players.count { !it.isBot }
                        val needCurtain = humanCount > 1 &&
                            nextViewingId != _uiState.value.viewingPlayerId &&
                            updated.phaseEnum() !in setOf(GamePhase.INCOME, GamePhase.GAME_OVER)
                        _uiState.update {
                            it.copy(
                                gameState = updated,
                                viewingPlayerId = nextViewingId,
                                privacyCurtainForPlayerId = if (needCurtain) nextViewingId else null,
                                selectedKeepLots = emptySet(),
                                selectedShopToBuild = if (action.actionType == ActionTypes.PLACE_SHOP) null else it.selectedShopToBuild,
                                bannerMessage = null,
                            )
                        }
                        syncLocalPersistence(updated, nextViewingId)
                    }
                    .onFailure { err ->
                        postBanner(err.message ?: "Action could not be completed.")
                    }
            }
            GameMode.NEARBY_LOCAL -> {
                if (nearbyManager.state.value.role == NearbyRole.HOST) {
                    ChinatownEngine.applyAction(current, action)
                        .onSuccess { updated ->
                            _uiState.update {
                                it.copy(
                                    gameState = updated,
                                    selectedKeepLots = emptySet(),
                                    selectedShopToBuild = if (action.actionType == ActionTypes.PLACE_SHOP) null else it.selectedShopToBuild,
                                    bannerMessage = null,
                                )
                            }
                            broadcastRedactedNearbyGameState(updated, voiceChatEnabled = _uiState.value.nearbyVoiceChatEnabled)
                        }
                        .onFailure { err ->
                            postBanner(err.message ?: "Invalid move.")
                        }
                } else {
                    nearbyManager.sendActionToHost(action)
                    _uiState.update {
                        it.copy(
                            selectedKeepLots = emptySet(),
                            selectedShopToBuild = if (action.actionType == ActionTypes.PLACE_SHOP) null else it.selectedShopToBuild,
                        )
                    }
                }
            }
            GameMode.ONLINE -> {
                val repo = getFirestoreRepo() ?: return
                val uid = currentOnlineUser()?.uid ?: return
                val room = _uiState.value.activeOnlineRoom ?: return
                if (room.hostUid == uid) {
                    val selfSeat = current.playerById(uid)
                    val readyState = when {
                        selfSeat != null && selfSeat.isBot && selfSeat.replacedByBotFromHuman ->
                            ChinatownEngine.restoreHumanPlayer(current, uid)
                        selfSeat != null && selfSeat.disconnectedAtEpochMs != null ->
                            ChinatownDisconnectSupport.markPlayerReconnected(current, uid)
                        else -> current
                    }
                    ChinatownEngine.applyAction(readyState, action)
                        .onSuccess { updated ->
                            _uiState.update {
                                it.copy(
                                    gameState = updated,
                                    selectedKeepLots = emptySet(),
                                    selectedShopToBuild = if (action.actionType == ActionTypes.PLACE_SHOP) null else it.selectedShopToBuild,
                                    bannerMessage = null,
                                )
                            }
                            viewModelScope.launch {
                                repo.publishHostGameState(room.roomCode, updated)
                                    .onFailure { err -> postBanner(err.message ?: "Failed to sync move.") }
                            }
                        }
                        .onFailure { err ->
                            postBanner(err.message ?: "Invalid move.")
                        }
                } else {
                    viewModelScope.launch {
                        repo.submitPlayerAction(room, action)
                            .onSuccess {
                                _uiState.update {
                                    it.copy(
                                        selectedKeepLots = emptySet(),
                                        selectedShopToBuild = if (action.actionType == ActionTypes.PLACE_SHOP) null else it.selectedShopToBuild,
                                    )
                                }
                            }
                            .onFailure { err ->
                                postBanner(err.message ?: "Could not send move to host.")
                            }
                    }
                }
            }
        }
    }

    private fun resolveNextPassAndPlayPlayer(
        previous: GameState,
        updated: GameState,
        currentViewingId: String?,
    ): String {
        val phase = updated.phaseEnum()
        val humans = updated.players.filter { !it.isBot }
        val fallbackId = (humans.firstOrNull() ?: updated.players.first()).id
        return when (phase) {
            GamePhase.DEAL_LOTS -> humans.firstOrNull { !it.lotSelectionDone }?.id
                ?: fallbackId
            GamePhase.DRAW_SHOPS -> humans.firstOrNull { !it.shopsDrawnThisYear }?.id
                ?: fallbackId
            GamePhase.TRADE -> {
                if (previous.phaseEnum() != GamePhase.TRADE) {
                    fallbackId
                } else {
                    val cur = humans.firstOrNull { it.id == currentViewingId }
                    if (cur != null && !cur.doneTrading) cur.id
                    else humans.firstOrNull { !it.doneTrading }?.id ?: fallbackId
                }
            }
            GamePhase.BUILD -> {
                if (previous.phaseEnum() != GamePhase.BUILD) {
                    fallbackId
                } else {
                    val cur = humans.firstOrNull { it.id == currentViewingId }
                    if (cur != null && !cur.doneBuilding) cur.id
                    else humans.firstOrNull { !it.doneBuilding }?.id ?: fallbackId
                }
            }
            GamePhase.INCOME, GamePhase.GAME_OVER -> {
                val cur = humans.firstOrNull { it.id == currentViewingId }
                cur?.id ?: fallbackId
            }
        }
    }

    fun exitMatchToHub(terminateOnlineIfHost: Boolean = false) {
        val currentState = _uiState.value.gameState
        val currentMode = currentState?.modeEnum()
        if (currentMode == GameMode.PASS_AND_PLAY) {
            if (currentState.phaseEnum() == GamePhase.GAME_OVER) {
                matchStore.clearLocalMatch(GameCatalog.CHINATOWN_ID)
                _uiState.update { it.copy(savedLocalMatch = null) }
            } else {
                persistActiveMatchOnBackground()
            }
        }
        val activeRoom = _uiState.value.activeOnlineRoom
        val activeRoomCode = activeRoom?.roomCode ?: _uiState.value.activeOnlineRoomCode
        matchStore.clearActiveOnlineSession(expectedRoomCode = activeRoomCode)
        botTurnJob?.cancel()
        botTurnJob = null
        if (currentMode == GameMode.NEARBY_LOCAL) {
            stopNearbySession()
        }
        activeRoomJob?.cancel()
        roomActionsJob?.cancel()
        stopChinatownOnlineLifecycleJobs()
        roomChatJob?.cancel()
        activeRoomJob = null
        roomActionsJob = null
        roomChatJob = null
        seenChatMessageIds.clear()
        hasInitializedChatSnapshot = false
        _uiState.update {
            it.copy(
                gameState = null,
                viewingPlayerId = null,
                privacyCurtainForPlayerId = null,
                focusedBlockId = null,
                selectedKeepLots = emptySet(),
                selectedShopToBuild = null,
                inspectedLotId = null,
                tradeDraft = TradeDraft(),
                activeOnlineRoomCode = null,
                activeOnlineRoom = null,
                isReconnectingOnlineMatch = false,
                roomChatState = RoomChatUiState(),
                pendingEndGameAwards = emptyList(),
                lastMatchEarnedAwards = emptyList(),
            )
        }
        if (currentMode == GameMode.ONLINE && !activeRoomCode.isNullOrBlank()) {
            viewModelScope.launch {
                val uid = currentOnlineUser()?.uid
                if (terminateOnlineIfHost && activeRoom != null && uid != null && activeRoom.hostUid == uid) {
                    getFirestoreRepo()?.terminateOnlineRoomAsHost(activeRoom)
                } else {
                    if (activeRoom != null &&
                        activeRoom.gameId == GameCatalog.CHINATOWN_ID &&
                        activeRoom.status == "IN_PROGRESS" &&
                        currentState.phaseEnum() != GamePhase.GAME_OVER &&
                        uid != null
                    ) {
                        runCatching {
                            getFirestoreRepo()?.submitPlayerAction(
                                room = activeRoom,
                                action = PlayerAction(
                                    actionId = UUID.randomUUID().toString(),
                                    senderId = uid,
                                    actionType = ActionTypes.CHINATOWN_DISCONNECT,
                                ),
                            )
                        }
                    }
                    val becameEmpty = getFirestoreRepo()?.markPresenceLeft(activeRoomCode)?.getOrDefault(false) == true
                    if (becameEmpty) {
                        scheduleEmptyRoomDestroyCheck(activeRoomCode)
                    }
                }
            }
        }
    }

    private fun syncLocalPersistence(state: GameState, viewingId: String?) {
        if (state.modeEnum() != GameMode.PASS_AND_PLAY) return
        if (state.phaseEnum() == GamePhase.GAME_OVER) {
            _uiState.update { it.copy(savedLocalMatch = null) }
            viewModelScope.launch(Dispatchers.IO) {
                matchStore.clearLocalMatch(GameCatalog.CHINATOWN_ID)
            }
            return
        }
        val summary = ActiveMatchPersistenceStore.buildChinatownSummary(state, viewingId)
        _uiState.update { it.copy(savedLocalMatch = summary) }
        val encoded = ChinatownStateCodec.encodeState(state)
        viewModelScope.launch(Dispatchers.IO) {
            matchStore.saveLocalMatch(SavedLocalMatchRecord(summary = summary, stateJson = encoded))
        }
    }

    fun persistActiveMatchOnBackground() {
        val snap = _uiState.value
        val activeRoom = snap.activeOnlineRoom
        if (activeRoom != null && activeRoom.status == "IN_PROGRESS") {
            matchStore.saveActiveOnlineSession(
                ActiveOnlineSessionPointer(
                    gameId = activeRoom.gameId,
                    roomCode = activeRoom.roomCode,
                    savedAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
        val state = snap.gameState ?: return
        if (state.modeEnum() != GameMode.PASS_AND_PLAY) return
        if (state.phaseEnum() == GamePhase.GAME_OVER) {
            matchStore.clearLocalMatch(GameCatalog.CHINATOWN_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return
        }
        val summary = ActiveMatchPersistenceStore.buildChinatownSummary(state, snap.viewingPlayerId)
        matchStore.saveLocalMatch(
            SavedLocalMatchRecord(
                summary = summary,
                stateJson = ChinatownStateCodec.encodeState(state),
            ),
        )
        _uiState.update { it.copy(savedLocalMatch = summary) }
    }

    fun resumeSavedLocalMatch(): Boolean {
        val record = matchStore.loadLocalMatch(GameCatalog.CHINATOWN_ID)
        if (record == null) {
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        val decoded = ChinatownStateCodec.decodeState(record.stateJson)
        if (decoded == null ||
            decoded.phaseEnum() == GamePhase.GAME_OVER ||
            decoded.modeEnum() != GameMode.PASS_AND_PLAY
        ) {
            matchStore.clearLocalMatch(GameCatalog.CHINATOWN_ID)
            _uiState.update { it.copy(savedLocalMatch = null) }
            return false
        }
        botTurnJob?.cancel()
        botTurnJob = null
        val humans = decoded.players.filter { !it.isBot }
        val resolvedViewing = record.summary.viewingPlayerId
            ?.takeIf { id -> decoded.playerById(id)?.let { !it.isBot } == true }
            ?: humans.firstOrNull()?.id
            ?: decoded.players.firstOrNull()?.id
        val showCurtain = humans.size > 1 && resolvedViewing != null
        _uiState.update {
            it.copy(
                gameState = decoded,
                viewingPlayerId = resolvedViewing,
                privacyCurtainForPlayerId = if (showCurtain) resolvedViewing else null,
                focusedBlockId = null,
                selectedKeepLots = emptySet(),
                selectedShopToBuild = null,
                inspectedLotId = null,
                tradeDraft = TradeDraft(),
                activeOnlineRoomCode = null,
                activeOnlineRoom = null,
                isReconnectingOnlineMatch = false,
                pendingEndGameAwards = emptyList(),
                lastMatchEarnedAwards = emptyList(),
                bannerMessage = null,
                savedLocalMatch = record.summary,
            )
        }
        nudgeChinatownBotIfNeeded()
        return true
    }

    fun discardSavedLocalMatch() {
        matchStore.clearLocalMatch(GameCatalog.CHINATOWN_ID)
        _uiState.update { it.copy(savedLocalMatch = null) }
    }

    fun restartLocalMatch() {
        discardSavedLocalMatch()
        startPassAndPlayMatch()
    }

    fun tryRestorePersistedOnlineRoomForGame(gameId: String): Boolean {
        val pointer = matchStore.loadActiveOnlineSession() ?: return false
        if (pointer.gameId != gameId) return false
        if (currentOnlineUser()?.uid == null) return false
        _uiState.update { it.copy(isReconnectingOnlineMatch = true) }
        openOnlineRoom(pointer.roomCode)
        return true
    }

    fun clearReconnectingOnlineMatchFlag() {
        _uiState.update { it.copy(isReconnectingOnlineMatch = false) }
    }

    fun clearOnlineRecoveryPointer() {
        matchStore.clearActiveOnlineSession()
        _uiState.update { it.copy(isReconnectingOnlineMatch = false) }
    }

    override fun onCleared() {
        super.onCleared()
        botTurnJob?.cancel()
        prepBotJob?.cancel()
        stopChinatownOnlineLifecycleJobs()
        soundManager.release()
        nearbyManager.stopAll()
        stopFriendsObservers()
        stopOnlineObservers()
    }
}
