package com.example.hub

import com.example.core.theme.HubPalette
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.achievements.AchievementCatalog
import com.example.core.achievements.AchievementTrophyCaseDialog
import com.example.core.achievements.LocalAchievementState
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.missions.DailyCoinStreakStatus
import com.example.core.missions.DailyMissionsState
import com.example.core.missions.DailyMissionsTabScreen
import com.example.core.missions.DailyStreakDetailsDialog
import com.example.core.missions.MissionRewardClaimRecord
import com.example.core.multiplayer.firebase.LeaderboardEntry
import com.example.core.multiplayer.firebase.LeaderboardGameFilter
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.multiplayer.firebase.RoomInviteRecord
import com.example.core.multiplayer.model.OnlineUiState
import com.example.core.profile.ProfileAvatarPickerDialog
import com.example.core.registry.GameCatalog
import com.example.core.storage.SavedLocalMatchSummary
import com.example.core.storage.room.LocalMatchHistoryEntity
import com.example.core.storage.room.LocalProfileEntity
import com.example.core.theme.AppThemeMode
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.ImperialJadeLight
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LacquerRedDark
import com.example.core.theme.MahoganyInk
import com.example.core.ui.AsyncDrawableImage
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.HomeResumeLocalMatchesBanner
import com.example.core.ui.LiveBeaconDot
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.games.chinatown.viewmodel.FriendsUiSnapshot
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTroopLimitMode
import com.example.games.risk.model.RiskVictoryMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Primary GuildHall Home Hub redesigned with an atmospheric illustrated tabletop hero,
 * sculpted floating obsidian-and-brass navigation dock, 4-tile tactile quick-action rail,
 * interactive category filters, and full-bleed Collector's Box game showcase posters.
 */
@Composable
fun GuildHallHomeScreen(
    displayName: String,
    avatarId: Int,
    appLanguage: AppLanguage,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    soundEnabled: Boolean,
    isGoogleSignedIn: Boolean = false,
    signedInUid: String? = null,
    localProfile: LocalProfileEntity? = null,
    localMatchHistory: List<LocalMatchHistoryEntity> = emptyList(),
    achievementState: LocalAchievementState,
    dailyMissionsState: DailyMissionsState,
    missionsCloudSynced: Boolean = false,
    isMissionsCloudLoading: Boolean = false,
    missionsCloudError: String? = null,
    missionRewardHistory: List<MissionRewardClaimRecord> = emptyList(),
    dailyCoinStatus: DailyCoinStreakStatus = DailyCoinStreakStatus(),
    isClaimingDailyCoin: Boolean = false,
    dailyCoinError: String? = null,
    leaderboardFilter: LeaderboardGameFilter = LeaderboardGameFilter.ALL,
    leaderboardState: OnlineUiState<List<LeaderboardEntry>> = OnlineUiState.Idle,
    myLeaderboardEntry: LeaderboardEntry? = null,
    friendsState: FriendsUiSnapshot,
    activeOnlineRoom: OnlineRoomSummary?,
    unfinishedOnlineRooms: List<OnlineRoomSummary> = emptyList(),
    savedLocalMatches: List<SavedLocalMatchSummary> = emptyList(),
    roomChatUnreadCount: Int = 0,
    hasUpdateAvailable: Boolean = false,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onClearLocalMatchHistory: () -> Unit = {},
    onSaveProfile: (name: String, avatarId: Int) -> Unit,
    onOpenProfile: (targetUid: String?) -> Unit = {},
    onClaimMission: (String) -> Unit,
    onClaimDailyChest: () -> Unit,
    onClaimDailyFreeCoins: () -> Unit = {},
    onShuffleMissions: () -> Unit,
    onRefreshMissions: () -> Unit,
    onRefreshMissionsFromCloud: () -> Unit = {},
    onSelectLeaderboardFilter: (LeaderboardGameFilter) -> Unit = {},
    onRefreshLeaderboard: () -> Unit = {},
    onResumeUnfinishedRoom: (OnlineRoomSummary) -> Unit = {},
    onResumeLocalMatch: (String) -> Unit = {},
    onRestartLocalMatch: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenGame: (String) -> Unit,
    onOpenOnlineLounge: () -> Unit,
    onOpenActiveRoom: (gameId: String) -> Unit = {},
    onFriendsSignedIn: (String) -> Unit,
    onFriendsSignOutCleanup: suspend () -> Unit,
    onSendFriendRequest: (String) -> Unit,
    onAcceptFriendRequest: (String) -> Unit,
    onRemoveOrDeclineFriendship: (String) -> Unit,
    onInviteFriendToActiveRoom: (friendUid: String, friendName: String) -> Unit,
    onCreateRoomAndInviteFriend: (friendUid: String, friendName: String, gameId: String) -> Unit = { _, _, _ -> },
    onCreateRoomWithRequest: (RoomCreationRequest) -> Unit = { req ->
        req.inviteeUidsAndNames.firstOrNull()?.let { (uid, name) ->
            onCreateRoomAndInviteFriend(uid, name, req.gameId)
        }
    },
    isOnlineBusy: Boolean = false,
    riskVictoryMode: RiskVictoryMode = RiskVictoryMode.WORLD_DOMINATION,
    riskSetupStyle: RiskSetupStyle = RiskSetupStyle.AUTO_DEAL,
    riskRevisedStaticSetup: Boolean = false,
    riskTroopLimitMode: RiskTroopLimitMode = RiskTroopLimitMode.UNLIMITED,
    riskBotDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
    marsCorporateEra: Boolean = true,
    marsDraftEnabled: Boolean = true,
    marsPreludeEnabled: Boolean = false,
    marsBonusExpansionsEnabled: Boolean = false,
    onAcceptRoomInvite: (RoomInviteRecord) -> Unit,
    onDeclineRoomInvite: (String) -> Unit,
    callBannedUids: Set<String> = emptySet(),
    isDialingDirectCall: Boolean = false,
    onCallFriend: (friendUid: String, friendName: String, friendAvatarId: Int) -> Unit = { _, _, _ -> },
    onToggleCallBanFriend: (friendUid: String, friendName: String, friendAvatarId: Int) -> Unit = { _, _, _ -> },
    onOpenCallPrivacy: () -> Unit = {},
    onClearFriendsStatusMessage: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var playerFilterName by rememberSaveable { mutableStateOf(GuildPlayerCountFilter.ANY.name) }
    var durationFilterName by rememberSaveable { mutableStateOf(GuildDurationFilter.ANY.name) }
    var viewModeName by rememberSaveable { mutableStateOf(GuildGameViewMode.GRID.name) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    var randomPickGameId by rememberSaveable { mutableStateOf<String?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showTrophyHall by remember { mutableStateOf(false) }
    var showRecentMatchesDialog by remember { mutableStateOf(false) }
    var showStreakDialog by remember { mutableStateOf(false) }

    val playerFilter = remember(playerFilterName) {
        GuildPlayerCountFilter.entries.firstOrNull { it.name == playerFilterName } ?: GuildPlayerCountFilter.ANY
    }
    val durationFilter = remember(durationFilterName) {
        GuildDurationFilter.entries.firstOrNull { it.name == durationFilterName } ?: GuildDurationFilter.ANY
    }
    val viewMode = remember(viewModeName) {
        GuildGameViewMode.entries.firstOrNull { it.name == viewModeName } ?: GuildGameViewMode.GRID
    }

    val visibleCategories = remember { GameCatalog.nonEmptyCategories() }
    val allGames = GameCatalog.allGames

    val filteredGames = remember(allGames, searchQuery, selectedCategoryId, playerFilter, durationFilter) {
        filterGuildGames(
            games = allGames,
            query = searchQuery,
            categoryId = selectedCategoryId,
            playerFilter = playerFilter,
            durationFilter = durationFilter,
        )
    }

    val gamesMatchingSearchAndAdvanced = remember(allGames, searchQuery, playerFilter, durationFilter) {
        filterGuildGames(
            games = allGames,
            query = searchQuery,
            categoryId = null,
            playerFilter = playerFilter,
            durationFilter = durationFilter,
        )
    }

    val categoryCounts = remember(gamesMatchingSearchAndAdvanced, visibleCategories) {
        visibleCategories.associate { cat ->
            cat.id to gamesMatchingSearchAndAdvanced.count { it.category == cat }
        }
    }

    val activeAdvancedFilterCount = remember(playerFilter, durationFilter) {
        (if (playerFilter != GuildPlayerCountFilter.ANY) 1 else 0) +
            (if (durationFilter != GuildDurationFilter.ANY) 1 else 0)
    }

    val context = LocalContext.current
    var recentOpenedTimestamps by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    LaunchedEffect(context) {
        recentOpenedTimestamps = withContext(Dispatchers.IO) {
            GuildRecentGamesPrefs.loadOpenedTimestamps(context)
        }
    }
    val openAndTrackGame: (String) -> Unit = { gameId ->
        recentOpenedTimestamps = GuildRecentGamesPrefs.recordGameOpened(context, gameId)
        onOpenGame(gameId)
    }

    val hasActiveSearchOrFilters = searchQuery.isNotBlank() || activeAdvancedFilterCount > 0
    val randomPickGame = remember(randomPickGameId) {
        randomPickGameId?.let { GameCatalog.gameById(it) }
    }
    val recentlyPlayedGames = remember(
        savedLocalMatches,
        unfinishedOnlineRooms,
        localMatchHistory,
        recentOpenedTimestamps,
    ) {
        buildRecentlyPlayedGames(
            savedLocalMatches = savedLocalMatches,
            unfinishedOnlineRooms = unfinishedOnlineRooms,
            matchHistory = localMatchHistory,
            openedTimestamps = recentOpenedTimestamps,
            maxItems = 5,
        )
    }

    val actionableMissionsBadge = remember(dailyMissionsState, dailyCoinStatus, isGoogleSignedIn) {
        val missionClaims = if (isGoogleSignedIn) {
            dailyMissionsState.readyToClaimCount + if (dailyMissionsState.canClaimDailyChest) 1 else 0
        } else {
            0
        }
        val dailyCoinReady = if (isGoogleSignedIn && dailyCoinStatus.canClaimToday) 1 else 0
        missionClaims + dailyCoinReady
    }

    val currentUid = signedInUid ?: friendsState.myProfile?.uid
    val pendingIncomingInvites = remember(friendsState.roomInvites, currentUid) {
        if (currentUid == null) {
            emptyList()
        } else {
            friendsState.roomInvites.filter {
                it.status == "PENDING" && it.recipientUid == currentUid
            }
        }
    }
    val pendingFriendsAlerts = remember(friendsState, currentUid, unfinishedOnlineRooms, pendingIncomingInvites) {
        val socialAlerts = if (currentUid == null) {
            0
        } else {
            val incomingReqs = (friendsState.friendshipsState as? OnlineUiState.Success)
                ?.data
                ?.count { it.status == "PENDING" && it.recipientUid == currentUid }
                ?: 0
            incomingReqs + pendingIncomingInvites.size
        }
        socialAlerts + unfinishedOnlineRooms.size
    }

    LaunchedEffect(Unit) {
        onRefreshMissions()
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        TabletopAtmosphereBackground {
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val movingRight = targetState > initialState
                        val enter = slideInHorizontally(
                            animationSpec = tween(240, easing = FastOutSlowInEasing),
                        ) { width -> if (movingRight) width / 12 else -width / 12 } +
                            fadeIn(tween(220))
                        val exit = slideOutHorizontally(
                            animationSpec = tween(190, easing = FastOutSlowInEasing),
                        ) { width -> if (movingRight) -width / 14 else width / 14 } +
                            fadeOut(tween(160))
                        (enter togetherWith exit).using(SizeTransform(clip = false))
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "guild_hub_tab_transition",
                ) { activeTab ->
                when (activeTab) {
                    1 -> {
                        DailyMissionsTabScreen(
                            state = dailyMissionsState,
                            isCloudSynced = missionsCloudSynced,
                            isCloudLoading = isMissionsCloudLoading,
                            cloudError = missionsCloudError,
                            rewardHistory = missionRewardHistory,
                            dailyCoinStatus = dailyCoinStatus,
                            isClaimingDailyCoin = isClaimingDailyCoin,
                            dailyCoinError = dailyCoinError,
                            onClaimDailyFreeCoins = onClaimDailyFreeCoins,
                            onSignedIn = onFriendsSignedIn,
                            onRefreshFromCloud = onRefreshMissionsFromCloud,
                            onClaimMission = onClaimMission,
                            onClaimDailyChest = onClaimDailyChest,
                            onShuffleMissions = onShuffleMissions,
                            onOpenGame = { gameId ->
                                haptics.cardTap()
                                onOpenGame(gameId)
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .padding(bottom = 86.dp),
                        )
                    }

                    2 -> {
                        GlobalLeaderboardTabContent(
                            isSignedIn = isGoogleSignedIn || currentUid != null,
                            currentUid = currentUid,
                            selectedFilter = leaderboardFilter,
                            leaderboardState = leaderboardState,
                            myLeaderboardEntry = myLeaderboardEntry,
                            onSelectFilter = onSelectLeaderboardFilter,
                            onRefresh = onRefreshLeaderboard,
                            onSignedIn = onFriendsSignedIn,
                            onOpenPlayerProfile = { uid -> onOpenProfile(uid) },
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .padding(bottom = 86.dp),
                        )
                    }

                    3 -> {
                        FriendsHubTabContent(
                            displayName = displayName,
                            avatarId = avatarId,
                            friendsState = friendsState,
                            activeOnlineRoom = activeOnlineRoom,
                            isOnlineBusy = isOnlineBusy,
                            riskVictoryMode = riskVictoryMode,
                            riskSetupStyle = riskSetupStyle,
                            riskRevisedStaticSetup = riskRevisedStaticSetup,
                            riskTroopLimitMode = riskTroopLimitMode,
                            riskBotDifficulty = riskBotDifficulty,
                            marsCorporateEra = marsCorporateEra,
                            marsDraftEnabled = marsDraftEnabled,
                            marsPreludeEnabled = marsPreludeEnabled,
                            marsBonusExpansionsEnabled = marsBonusExpansionsEnabled,
                            unfinishedOnlineRooms = unfinishedOnlineRooms,
                            roomChatUnreadCount = roomChatUnreadCount,
                            onSignedIn = onFriendsSignedIn,
                            onSignOutCleanup = onFriendsSignOutCleanup,
                            onSendFriendRequest = onSendFriendRequest,
                            onAcceptFriendRequest = onAcceptFriendRequest,
                            onRemoveOrDeclineFriendship = onRemoveOrDeclineFriendship,
                            onInviteFriendToActiveRoom = onInviteFriendToActiveRoom,
                            onCreateRoomAndInviteFriend = onCreateRoomAndInviteFriend,
                            onCreateRoomWithRequest = onCreateRoomWithRequest,
                            onAcceptRoomInvite = onAcceptRoomInvite,
                            onDeclineRoomInvite = onDeclineRoomInvite,
                            onOpenActiveRoom = onOpenActiveRoom,
                            onResumeUnfinishedRoom = onResumeUnfinishedRoom,
                            onOpenPlayerProfile = { uid -> onOpenProfile(uid) },
                            callBannedUids = callBannedUids,
                            isDialingDirectCall = isDialingDirectCall,
                            onCallFriend = onCallFriend,
                            onToggleCallBanFriend = onToggleCallBanFriend,
                            onOpenCallPrivacy = onOpenCallPrivacy,
                            onClearStatusMessage = onClearFriendsStatusMessage,
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .padding(bottom = 86.dp),
                        )
                    }

                    else -> {
                        val pickRandomGame: () -> Unit = {
                            val pool = filteredGames.ifEmpty { allGames }
                            val candidates = if (pool.size > 1 && randomPickGameId != null) {
                                pool.filter { it.gameId != randomPickGameId }
                            } else {
                                pool
                            }
                            randomPickGameId = candidates.randomOrNull()?.gameId
                        }
                        val resetAllFilters: () -> Unit = {
                            searchQuery = ""
                            selectedCategoryId = null
                            playerFilterName = GuildPlayerCountFilter.ANY.name
                            durationFilterName = GuildDurationFilter.ANY.name
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("guildhall_home_screen"),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 680.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                // 1. Ultra-Slim Candlelit Top Bar + On-Demand Expandable Search + 1-Tap Language Toggle
                                GuildHallStreamlinedHeader(
                                    avatarId = avatarId,
                                    displayName = displayName,
                                    friendCode = localProfile?.cachedFriendCode?.takeIf { it.length == 6 },
                                    appLanguage = appLanguage,
                                    onSelectLanguage = { lang ->
                                        haptics.cardTap()
                                        onSelectLanguage(lang)
                                    },
                                    hasUpdateAvailable = hasUpdateAvailable,
                                    searchExpanded = searchExpanded,
                                    onToggleSearchExpanded = {
                                        haptics.cardTap()
                                        if (searchExpanded && searchQuery.isNotEmpty()) {
                                            searchQuery = ""
                                            searchExpanded = false
                                        } else {
                                            searchExpanded = !searchExpanded
                                        }
                                    },
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { searchQuery = it },
                                    activeAdvancedFilterCount = activeAdvancedFilterCount,
                                    filtersExpanded = filtersExpanded,
                                    onToggleFilters = {
                                        haptics.cardTap()
                                        filtersExpanded = !filtersExpanded
                                    },
                                    onSurpriseMe = {
                                        haptics.cardTap()
                                        pickRandomGame()
                                    },
                                    totalGameCount = allGames.size,
                                    onProfileClick = {
                                        haptics.cardTap()
                                        onOpenProfile(null)
                                    },
                                    onQuickEditProfile = {
                                        haptics.cardTap()
                                        showProfileDialog = true
                                    },
                                    onOpenSettings = {
                                        haptics.cardTap()
                                        onOpenSettings()
                                    },
                                )

                                // 2. Unified Spacious Status & Quick Strip (Coins, Daily Streak, Online, Trophies, History, Missions)
                                GuildQuickShortcutStrip(
                                    dailyMissionsState = dailyMissionsState,
                                    unlockedTrophies = achievementState.unlockedCount,
                                    totalTrophies = AchievementCatalog.all.size,
                                    matchCount = localMatchHistory.size,
                                    hasLiveRoom = activeOnlineRoom != null,
                                    actionableMissionsBadge = actionableMissionsBadge,
                                    onCoinsClick = {
                                        haptics.cardTap()
                                        selectedTab = 1
                                    },
                                    onStreakClick = {
                                        haptics.cardTap()
                                        showStreakDialog = true
                                    },
                                    onOpenOnlineLounge = {
                                        haptics.cardTap()
                                        onOpenOnlineLounge()
                                    },
                                    onOpenTrophyHall = {
                                        haptics.cardTap()
                                        showTrophyHall = true
                                    },
                                    onOpenHistory = {
                                        haptics.cardTap()
                                        showRecentMatchesDialog = true
                                    },
                                    onOpenMissionsTab = {
                                        haptics.cardTap()
                                        selectedTab = 1
                                    },
                                )

                                // 3. Urgent Pinned Action Banners (only rendered when active matches/invites exist)
                                if (unfinishedOnlineRooms.isNotEmpty()) {
                                    HomeResumeUnfinishedMatchesBanner(
                                        rooms = unfinishedOnlineRooms,
                                        onResumeRoom = { room ->
                                            haptics.cardTap()
                                            onResumeUnfinishedRoom(room)
                                        },
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }

                                if (savedLocalMatches.isNotEmpty()) {
                                    HomeResumeLocalMatchesBanner(
                                        matches = savedLocalMatches,
                                        onResumeMatch = onResumeLocalMatch,
                                        onRestartMatch = onRestartLocalMatch,
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }

                                if (pendingIncomingInvites.isNotEmpty()) {
                                    HomeIncomingRoomInvitesBanner(
                                        invites = pendingIncomingInvites,
                                        isBusy = friendsState.isBusy || isOnlineBusy,
                                        onAcceptInvite = { invite ->
                                            haptics.tradeAccepted()
                                            onAcceptRoomInvite(invite)
                                        },
                                        onDeclineInvite = { inviteId ->
                                            haptics.cardTap()
                                            onDeclineRoomInvite(inviteId)
                                        },
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }

                                // 4. Optional Dismissible "Tonight's Pick" Random Game Spotlight
                                AnimatedVisibility(
                                    visible = randomPickGame != null,
                                    enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(180)),
                                    exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut(tween(140)),
                                ) {
                                    randomPickGame?.let { pick ->
                                        GuildRandomPickSpotlightCard(
                                            game = pick,
                                            onPlayGame = {
                                                haptics.cardTap()
                                                openAndTrackGame(pick.gameId)
                                            },
                                            onReroll = {
                                                haptics.cardTap()
                                                pickRandomGame()
                                            },
                                            onDismiss = {
                                                haptics.cardTap()
                                                randomPickGameId = null
                                            },
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                        )
                                    }
                                }

                                // 5. UX-Benchmarked "Recently Played" Jump-Back-In Rail (auto-hides during search/filters)
                                AnimatedVisibility(
                                    visible = recentlyPlayedGames.isNotEmpty() && !hasActiveSearchOrFilters,
                                    enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(180)),
                                    exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut(tween(140)),
                                ) {
                                    GuildRecentlyPlayedRail(
                                        recentGames = recentlyPlayedGames,
                                        onOpenGame = { gameId ->
                                            haptics.cardTap()
                                            openAndTrackGame(gameId)
                                        },
                                    )
                                }

                                // 6. Genre Pills + Filter Toggle + Collector's Grid / Editorial List Switcher
                                GuildDiscoveryControlRow(
                                    categories = visibleCategories,
                                    selectedCategoryId = selectedCategoryId,
                                    totalCount = gamesMatchingSearchAndAdvanced.size,
                                    categoryCounts = categoryCounts,
                                    viewMode = viewMode,
                                    filtersExpanded = filtersExpanded,
                                    activeAdvancedFilterCount = activeAdvancedFilterCount,
                                    onSelectCategory = { catId ->
                                        haptics.cardTap()
                                        selectedCategoryId = catId
                                    },
                                    onToggleFilters = {
                                        haptics.cardTap()
                                        filtersExpanded = !filtersExpanded
                                    },
                                    onChangeViewMode = { mode ->
                                        haptics.cardTap()
                                        viewModeName = mode.name
                                    },
                                )

                                // 7. Expandable Smart Filters (Player Count & Session Length)
                                GuildAdvancedFilterPanel(
                                    expanded = filtersExpanded,
                                    playerFilter = playerFilter,
                                    durationFilter = durationFilter,
                                    onSelectPlayerFilter = { preset ->
                                        haptics.cardTap()
                                        playerFilterName = preset.name
                                    },
                                    onSelectDurationFilter = { preset ->
                                        haptics.cardTap()
                                        durationFilterName = preset.name
                                    },
                                    onResetAll = {
                                        haptics.cardTap()
                                        resetAllFilters()
                                    },
                                    hasAnyFilter = hasActiveSearchOrFilters || selectedCategoryId != null,
                                )

                                // 8. Art-Forward Game Library (Adaptive 2/3-Column Collector's Grid or Editorial List)
                                GuildGameLibraryContent(
                                    filteredGames = filteredGames,
                                    allCategories = visibleCategories,
                                    selectedCategoryId = selectedCategoryId,
                                    hasActiveSearchOrFilters = hasActiveSearchOrFilters,
                                    totalCatalogSize = allGames.size,
                                    viewMode = viewMode,
                                    onOpenGame = { gameId ->
                                        haptics.cardTap()
                                        openAndTrackGame(gameId)
                                    },
                                    onResetFilters = {
                                        haptics.cardTap()
                                        resetAllFilters()
                                    },
                                )

                                // Generous clearance for the floating obsidian bottom dock + system nav bar
                                Spacer(
                                    Modifier
                                        .navigationBarsPadding()
                                        .height(106.dp)
                                )
                            }
                        }
                    }
                }
                }

                // Floating Sculpted Obsidian-and-Brass Bottom Navigation Dock
                FloatingGuildBottomDock(
                    selectedTab = selectedTab,
                    actionableMissionsBadge = actionableMissionsBadge,
                    pendingFriendsAlerts = pendingFriendsAlerts,
                    onSelectTab = { index ->
                        haptics.cardTap()
                        selectedTab = index
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }

    if (showProfileDialog) {
        ProfileAvatarPickerDialog(
            currentName = displayName,
            currentAvatarId = avatarId,
            themeMode = themeMode,
            onSelectThemeMode = onSelectThemeMode,
            onSave = { newName, newAvatar ->
                onSaveProfile(newName, newAvatar)
                showProfileDialog = false
            },
            onDismiss = { showProfileDialog = false },
        )
    }

    if (showTrophyHall) {
        AchievementTrophyCaseDialog(
            state = achievementState,
            onDismiss = { showTrophyHall = false },
        )
    }

    if (showRecentMatchesDialog) {
        RecentMatchesDialog(
            localProfile = localProfile,
            matches = localMatchHistory,
            onClearHistory = onClearLocalMatchHistory,
            onDismiss = { showRecentMatchesDialog = false },
        )
    }

    if (showStreakDialog) {
        DailyStreakDetailsDialog(
            state = dailyMissionsState,
            onOpenMissions = {
                showStreakDialog = false
                selectedTab = 1
            },
            onDismiss = { showStreakDialog = false },
        )
    }
}

/**
 * Floating sculpted obsidian-and-brass navigation pill replacing the stock flat bottom bar.
 */
@Composable
private fun FloatingGuildBottomDock(
    selectedTab: Int,
    actionableMissionsBadge: Int,
    pendingFriendsAlerts: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val leaderboardLabel = if (strings.isPersian) "برترین‌ها" else "Ranks"
    val dockShape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .shadow(
                elevation = 14.dp,
                shape = dockShape,
                ambientColor = MahoganyInk.copy(alpha = 0.6f),
                spotColor = MahoganyInk.copy(alpha = 0.8f),
            )
            .clip(dockShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        HubPalette.Mahogany_FF281815,
                        HubPalette.Mahogany_FF170E0D,
                    )
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        BurnishedGoldBright.copy(alpha = 0.88f),
                        BurnishedGold.copy(alpha = 0.45f),
                        BurnishedGoldBright.copy(alpha = 0.80f),
                    )
                ),
                shape = dockShape,
            )
            .testTag("guildhall_bottom_nav"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FloatingDockItem(
                icon = Icons.Default.Home,
                label = strings.navTabHub,
                selected = selectedTab == 0,
                badgeCount = 0,
                onClick = { onSelectTab(0) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_hub"),
            )
            FloatingDockItem(
                icon = Icons.Default.AutoAwesome,
                label = strings.navTabMissions,
                selected = selectedTab == 1,
                badgeCount = actionableMissionsBadge,
                onClick = { onSelectTab(1) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_missions"),
            )
            FloatingDockItem(
                icon = Icons.Default.Leaderboard,
                label = leaderboardLabel,
                selected = selectedTab == 2,
                badgeCount = 0,
                onClick = { onSelectTab(2) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_leaderboard"),
            )
            FloatingDockItem(
                icon = Icons.Default.Groups,
                label = strings.navTabFriends,
                selected = selectedTab == 3,
                badgeCount = pendingFriendsAlerts,
                onClick = { onSelectTab(3) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_friends"),
            )
        }
    }
}

@Composable
private fun FloatingDockItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 0.98f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dockItemScale",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.66f),
        label = "dockItemTint",
    )
    val pillShape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 52.dp)
            .clip(pillShape)
            .background(
                brush = if (selected) {
                    Brush.verticalGradient(
                        colors = listOf(
                            LacquerRed.copy(alpha = 0.88f),
                            LacquerRedDark.copy(alpha = 0.94f),
                        )
                    )
                } else {
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .then(
                if (selected) {
                    Modifier.border(
                        width = 1.dp,
                        color = BurnishedGoldBright.copy(alpha = 0.78f),
                        shape = pillShape,
                    )
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = BurnishedGoldBright.copy(alpha = 0.25f)),
                onClick = onClick,
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BadgedBox(
                badge = {
                    if (badgeCount > 0) {
                        Badge(
                            containerColor = if (selected) BurnishedGoldBright else LacquerRed,
                            contentColor = if (selected) MahoganyInk else IvoryCardSurface,
                        ) {
                            Text(
                                text = strings.digits(badgeCount),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                            )
                        }
                    }
                },
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) IvoryCardSurface else contentColor,
                    modifier = Modifier.size(21.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    letterSpacing = if (strings.isPersian) 0.sp else 0.2.sp,
                ),
                color = if (selected) BurnishedGoldBright else contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}



/**
 * Pinned Home banner allowing signed-in players to jump straight back into any unfinished
 * online match with a live 1:30 auto-destroy countdown whenever the room is currently empty.
 */
@Composable
fun HomeResumeUnfinishedMatchesBanner(
    rooms: List<OnlineRoomSummary>,
    onResumeRoom: (OnlineRoomSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(rooms) {
        while (rooms.any { it.emptySince != null && it.activeMemberUids.isEmpty() }) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(HubPalette.Mahogany_FF2C1714, MahoganyInk)
                )
            )
            .border(1.5.dp, BurnishedGoldBright, shape)
            .testTag("home_resume_unfinished_banner"),
    ) {
        GildedCornerOrnamentCanvas(
            modifier = Modifier.matchParentSize(),
            color = BurnishedGoldBright.copy(alpha = 0.45f),
            inset = 8.dp,
            armLength = 10.dp,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LiveBeaconDot(color = BurnishedGoldBright, size = 8.dp)
                    Text(
                        text = if (strings.isPersian) "ادامه بازی‌های آنلاین باز" else "Resume Open Online Matches",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = LacquerRed,
                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.8f)),
                ) {
                    Text(
                        text = strings.digits(rooms.size),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            rooms.take(3).forEach { room ->
                val gameDesc = GameCatalog.gameById(room.gameId) ?: GameCatalog.defaultGame()
                val remainingEmptySec = room.remainingEmptySeconds(nowMs)
                val remainingIdleSec = room.remainingInactivitySeconds(nowMs)
                val statusSubtitle = when {
                    remainingEmptySec != null -> {
                        val m = remainingEmptySec / 60
                        val s = remainingEmptySec % 60
                        val timerText = String.format("%d:%02d", m, s)
                        if (strings.isPersian) {
                            "اتاق خالی است · حذف خودکار تا ${strings.digits(timerText)}"
                        } else {
                            "Room empty · Closes in $timerText"
                        }
                    }
                    remainingIdleSec != null && remainingIdleSec <= 15 * 60L -> {
                        val mins = ((remainingIdleSec + 59L) / 60L).coerceAtLeast(1L)
                        if (strings.isPersian) {
                            "غیرفعال · حذف خودکار تا ${strings.digits(mins)} دقیقه"
                        } else {
                            "Idle · Auto-deletes in ${mins}m"
                        }
                    }
                    room.status == "IN_PROGRESS" -> {
                        if (strings.isPersian) {
                            "در حال بازی · ${strings.digits(room.activeMemberUids.size)}/${strings.digits(room.roster.size)} حاضر"
                        } else {
                            "Match in progress · ${room.activeMemberUids.size}/${room.roster.size} active"
                        }
                    }
                    else -> {
                        if (strings.isPersian) {
                            "لابی باز · ${strings.digits(room.roster.size)} بازیکن"
                        } else {
                            "Open Lobby · ${room.roster.size} players"
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HubPalette.Mahogany_FF2B1C19,
                    border = BorderStroke(
                        1.dp,
                        if (remainingEmptySec != null) LacquerRed else BurnishedGold.copy(alpha = 0.65f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AsyncDrawableImage(
                            resId = gameDesc.iconRes,
                            contentDescription = gameDesc.title(strings.isPersian),
                            contentScale = ContentScale.Crop,
                            targetWidthDp = 42.dp,
                            targetHeightDp = 42.dp,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.2.dp, BurnishedGoldBright, RoundedCornerShape(10.dp)),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "${gameDesc.title(strings.isPersian)} · ${room.roomCode}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = IvoryCardSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (remainingEmptySec != null) {
                                    Icon(
                                        imageVector = Icons.Default.Timer,
                                        contentDescription = null,
                                        tint = HubPalette.Crimson_FFFF8A80,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                                Text(
                                    text = statusSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (remainingEmptySec != null) HubPalette.Crimson_FFFFB4AB else BurnishedGoldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Button(
                            onClick = { onResumeRoom(room) },
                            colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_resume_room_${room.roomCode}"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = IvoryCardSurface,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (strings.isPersian) "ادامه" else "Resume",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = IvoryCardSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact Home Hub banner surfacing pending room invites so friends can join directly in 1 tap.
 */
@Composable
fun HomeIncomingRoomInvitesBanner(
    invites: List<RoomInviteRecord>,
    isBusy: Boolean,
    onAcceptInvite: (RoomInviteRecord) -> Unit,
    onDeclineInvite: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(HubPalette.Mahogany_FF2D1916, MahoganyInk)
                )
            )
            .border(1.5.dp, BurnishedGoldBright, shape)
            .testTag("home_incoming_invites_banner"),
    ) {
        GildedCornerOrnamentCanvas(
            modifier = Modifier.matchParentSize(),
            color = BurnishedGoldBright.copy(alpha = 0.45f),
            inset = 8.dp,
            armLength = 10.dp,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LiveBeaconDot(color = ImperialJadeLight, size = 8.dp)
                    Text(
                        text = strings.incomingInvitesHeader,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = LacquerRed,
                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.8f)),
                ) {
                    Text(
                        text = strings.digits(invites.size),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            invites.take(3).forEach { invite ->
                val gameDesc = GameCatalog.gameById(invite.gameId) ?: GameCatalog.defaultGame()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HubPalette.Mahogany_FF2B1C19,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_invite_row_${invite.id}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AsyncDrawableImage(
                            resId = gameDesc.iconRes,
                            contentDescription = gameDesc.title(strings.isPersian),
                            contentScale = ContentScale.Crop,
                            targetWidthDp = 42.dp,
                            targetHeightDp = 42.dp,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.2.dp, BurnishedGoldBright, RoundedCornerShape(10.dp)),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = invite.senderName,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = IvoryCardSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = String.format(
                                    strings.invitedYouToRoomFormat,
                                    gameDesc.title(strings.isPersian),
                                    invite.roomCode,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = BurnishedGoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = { onAcceptInvite(invite) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_accept_invite_${invite.id}"),
                        ) {
                            Text(
                                text = strings.joinRoomButton,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = IvoryCardSurface,
                            )
                        }
                        OutlinedButton(
                            onClick = { onDeclineInvite(invite.id) },
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, LacquerRed.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_decline_invite_${invite.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.declineButton,
                                tint = HubPalette.Crimson_FFFF8A80,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}


