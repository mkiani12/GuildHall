package com.example.hub

import com.example.core.theme.HubPalette
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.example.core.ui.GuildStaggeredReveal
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.achievements.AchievementCatalog
import com.example.core.achievements.AchievementTrophyCaseDialog
import com.example.core.achievements.LocalAchievementState
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.missions.DailyCoinStreakStatus
import com.example.core.missions.DailyMissionsCompactBanner
import com.example.core.missions.DailyMissionsState
import com.example.core.missions.DailyMissionsTabScreen
import com.example.core.missions.DailyStreakDetailsDialog
import com.example.core.missions.DailyStreakHubBadge
import com.example.core.missions.GuildCoinWalletPill
import com.example.core.missions.MissionRewardClaimRecord
import com.example.core.multiplayer.firebase.LeaderboardEntry
import com.example.core.multiplayer.firebase.LeaderboardGameFilter
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.multiplayer.firebase.RoomInviteRecord
import com.example.core.profile.PixelAvatarCatalog
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.profile.ProfileAvatarPickerDialog
import com.example.core.registry.GameCatalog
import com.example.core.registry.GameCategory
import com.example.core.registry.GameDescriptor
import com.example.core.registry.GuildPlayMode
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
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.HomeResumeLocalMatchesBanner
import com.example.core.ui.LiveBeaconDot
import com.example.core.ui.PressableTabletopCard
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.core.ui.TranslucentObsidianChip
import com.example.core.multiplayer.model.OnlineUiState
import com.example.games.chinatown.viewmodel.FriendsUiSnapshot
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTroopLimitMode
import com.example.games.risk.model.RiskVictoryMode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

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
    var showProfileDialog by remember { mutableStateOf(false) }
    var showTrophyHall by remember { mutableStateOf(false) }
    var showRecentMatchesDialog by remember { mutableStateOf(false) }
    var showStreakDialog by remember { mutableStateOf(false) }
    val avatarSpec = remember(avatarId) { PixelAvatarCatalog.specFor(avatarId) }
    val visibleCategories = remember { GameCatalog.nonEmptyCategories() }

    val filteredCategories = remember(visibleCategories, selectedCategoryId) {
        if (selectedCategoryId == null) {
            visibleCategories
        } else {
            visibleCategories.filter { it.id == selectedCategoryId }.ifEmpty { visibleCategories }
        }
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

    val currentUid = signedInUid
        ?: friendsState.myProfile?.uid
        ?: runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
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
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("guildhall_home_screen"),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 640.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                // 1. Full-Bleed Illustrated Tavern Hero + Integrated Commander Identity Strip
                                GuildHallHeroBanner(
                                    avatarId = avatarId,
                                    displayName = displayName,
                                    avatarTitle = if (strings.isPersian) avatarSpec.titleFa else avatarSpec.titleEn,
                                    friendCode = localProfile?.cachedFriendCode?.takeIf { it.length == 6 },
                                    dailyMissionsState = dailyMissionsState,
                                    hasUpdateAvailable = hasUpdateAvailable,
                                    onProfileClick = {
                                        haptics.cardTap()
                                        onOpenProfile(null)
                                    },
                                    onQuickEditProfile = {
                                        haptics.cardTap()
                                        showProfileDialog = true
                                    },
                                    onCoinsClick = {
                                        haptics.cardTap()
                                        selectedTab = 1
                                    },
                                    onStreakClick = {
                                        haptics.cardTap()
                                        showStreakDialog = true
                                    },
                                    onOpenSettings = {
                                        haptics.cardTap()
                                        onOpenSettings()
                                    },
                                )

                                // 1b. Pinned Home Resume Banner for Unfinished Online Matches (with live 1:30 countdown)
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

                                // 1b-local. Pinned Home Resume Banner for Unfinished Saved Local Matches
                                if (savedLocalMatches.isNotEmpty()) {
                                    HomeResumeLocalMatchesBanner(
                                        matches = savedLocalMatches,
                                        onResumeMatch = onResumeLocalMatch,
                                        onRestartMatch = onRestartLocalMatch,
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }

                                // 1c. Live Incoming Room Invites Banner on Home Hub for instant 1-tap join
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

                                // 2. Tactile 4-Tile Quick Action Medallion Rail
                                QuickActionMedallionRail(
                                    unlockedTrophies = achievementState.unlockedCount,
                                    totalTrophies = AchievementCatalog.all.size,
                                    matchCount = localMatchHistory.size,
                                    hasLiveRoom = activeOnlineRoom != null,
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
                                    onOpenProfile = {
                                        haptics.cardTap()
                                        onOpenProfile(null)
                                    },
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )

                                // 3. Obsidian & Gold Live Quest Ticker Banner (opens Tab 1 Missions)
                                DailyMissionsCompactBanner(
                                    state = dailyMissionsState,
                                    isCloudSynced = missionsCloudSynced,
                                    onOpenMissionsTab = {
                                        haptics.cardTap()
                                        selectedTab = 1
                                    },
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )

                                // 4. Interactive Genre Filter Pills
                                CategoryFilterPillRow(
                                    categories = visibleCategories,
                                    selectedCategoryId = selectedCategoryId,
                                    onSelectCategory = { catId ->
                                        haptics.cardTap()
                                        selectedCategoryId = catId
                                    },
                                )

                                // 5. Full-Bleed Collector's Box Game Showcase Shelves
                                AnimatedContent(
                                    targetState = selectedCategoryId to filteredCategories,
                                    transitionSpec = {
                                        (fadeIn(tween(220)) togetherWith fadeOut(tween(150)))
                                            .using(SizeTransform(clip = false))
                                    },
                                    contentKey = { it.first ?: "all_categories" },
                                    label = "guild_category_filter_shelf",
                                ) { (_, categoriesToShow) ->
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        categoriesToShow.forEachIndexed { idx, category ->
                                            val games = GameCatalog.gamesInCategory(category)
                                            if (games.isNotEmpty()) {
                                                GuildStaggeredReveal(index = idx, stepDelayMs = 45) {
                                                    CategoryShelfSection(
                                                        category = category,
                                                        games = games,
                                                        onOpenGame = { gameId ->
                                                            haptics.cardTap()
                                                            onOpenGame(gameId)
                                                        },
                                                        modifier = Modifier.padding(horizontal = 16.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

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

@Composable
private fun GuildHallHeroBanner(
    avatarId: Int,
    displayName: String,
    avatarTitle: String,
    friendCode: String?,
    dailyMissionsState: DailyMissionsState,
    hasUpdateAvailable: Boolean,
    onProfileClick: () -> Unit,
    onQuickEditProfile: () -> Unit,
    onCoinsClick: () -> Unit,
    onStreakClick: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val settingsLabel = if (strings.isPersian) "تنظیمات" else "Settings"
    val heroShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = heroShape,
                ambientColor = MahoganyInk.copy(alpha = 0.55f),
                spotColor = MahoganyInk.copy(alpha = 0.72f),
            )
            .clip(heroShape)
            .border(
                width = 1.4.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        BurnishedGold.copy(alpha = 0.45f),
                        BurnishedGoldBright.copy(alpha = 0.92f),
                    )
                ),
                shape = heroShape,
            ),
    ) {
        // Bespoke illustrated dark mahogany & brass tabletop artwork
        Image(
            painter = painterResource(R.drawable.img_guildhall_tavern_hero_1796255051093),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        // Rich layered candlelit scrim for crisp foreground legibility
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            HubPalette.AlphaC8Mahogany_C8150C0B,
                            HubPalette.Alpha9AMahogany_9A21110F,
                            HubPalette.AlphaE8Mahogany_E8160C0B,
                        )
                    )
                )
        )
        // Left-side warm vignette so title & avatar pop against the right-side tavern lanterns
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            HubPalette.AlphaA6Mahogany_A6140B0A,
                            HubPalette.Alpha33Mahogany_33140B0A,
                            Color.Transparent,
                        )
                    )
                )
        )

        GildedCornerOrnamentCanvas(
            modifier = Modifier
                .matchParentSize()
                .statusBarsPadding(),
            color = BurnishedGoldBright.copy(alpha = 0.58f),
            inset = 10.dp,
            armLength = 14.dp,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top Utility Bar: Avatar Medallion + Guild Coin Wallet | Streak + Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onProfileClick,
                        shape = CircleShape,
                        color = HubPalette.Mahogany_FF281916,
                        border = BorderStroke(1.6.dp, BurnishedGoldBright),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("guildhall_topbar_profile_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            PixelAvatarMedallion(
                                avatarId = avatarId,
                                ringColor = BurnishedGoldBright,
                                size = 40.dp,
                                isActive = true,
                            )
                        }
                    }

                    GuildCoinWalletPill(
                        coins = dailyMissionsState.guildCoins,
                        onClick = onCoinsClick,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DailyStreakHubBadge(
                        state = dailyMissionsState,
                        onClick = onStreakClick,
                    )

                    BadgedBox(
                        badge = {
                            if (hasUpdateAvailable) {
                                Badge(
                                    containerColor = LacquerRed,
                                    contentColor = IvoryCardSurface,
                                    modifier = Modifier.testTag("guildhall_settings_update_badge"),
                                )
                            }
                        },
                    ) {
                        Surface(
                            onClick = onOpenSettings,
                            shape = CircleShape,
                            color = MahoganyInk.copy(alpha = 0.78f),
                            border = BorderStroke(1.2.dp, BurnishedGoldBright.copy(alpha = 0.78f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("guildhall_settings_btn"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = settingsLabel,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Editorial GuildHall Crest + Display Masthead
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .shadow(8.dp, RoundedCornerShape(17.dp))
                        .clip(RoundedCornerShape(17.dp))
                        .border(2.dp, BurnishedGoldBright, RoundedCornerShape(17.dp)),
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_guildhall_icon_1795945317116),
                        contentDescription = strings.guildHallTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = if (strings.isPersian) "تالار بازی‌های رومیزی" else "GRAND TABLETOP HALL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = if (strings.isPersian) 0.sp else 1.5.sp,
                        ),
                        color = BurnishedGoldBright,
                        maxLines = 1,
                    )
                    Text(
                        text = strings.guildHallTitle,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 30.sp,
                            lineHeight = 34.sp,
                        ),
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = strings.guildHallHeroSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryCardSurface.copy(alpha = 0.84f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Embedded Commander Identity Glass Strip (replaces the old bulky white Profile Card!)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MahoganyInk.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guildhall_profile_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onProfileClick)
                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiveBeaconDot(color = ImperialJadeLight, size = 7.dp)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = displayName.ifBlank { strings.guildPlayerFallback },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = IvoryCardSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (friendCode != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = BurnishedGold.copy(alpha = 0.24f),
                                    border = BorderStroke(0.8.dp, BurnishedGoldBright.copy(alpha = 0.75f)),
                                ) {
                                    Text(
                                        text = "#$friendCode",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.6.sp,
                                        ),
                                        color = BurnishedGoldBright,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = avatarTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryCardSurface.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Surface(
                        onClick = onQuickEditProfile,
                        shape = CircleShape,
                        color = BurnishedGold.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.78f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("guildhall_quick_edit_profile_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = strings.profileStudioTitle,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4-Tile Sculpted Quick Action Medallion Rail with spring press physics & distinct jewel tones.
 */
@Composable
private fun QuickActionMedallionRail(
    unlockedTrophies: Int,
    totalTrophies: Int,
    matchCount: Int,
    hasLiveRoom: Boolean,
    onOpenOnlineLounge: () -> Unit,
    onOpenTrophyHall: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val profileLabel = if (strings.isPersian) "پروفایل" else "Profile"

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QuickMedallionTile(
            icon = Icons.Default.Public,
            label = strings.quickDockOnline,
            badgeText = if (hasLiveRoom) (if (strings.isPersian) "زنده" else "LIVE") else null,
            accentColor = LacquerRed,
            onClick = onOpenOnlineLounge,
            modifier = Modifier
                .weight(1f)
                .testTag("guildhall_online_lounge_btn"),
        )
        QuickMedallionTile(
            icon = Icons.Default.EmojiEvents,
            label = strings.quickDockTrophies,
            badgeText = "${strings.digits(unlockedTrophies)}/${strings.digits(totalTrophies)}",
            accentColor = BurnishedGold,
            onClick = onOpenTrophyHall,
            modifier = Modifier
                .weight(1f)
                .testTag("guildhall_trophy_hall_btn"),
        )
        QuickMedallionTile(
            icon = Icons.Default.History,
            label = strings.quickDockHistory,
            badgeText = if (matchCount > 0) strings.digits(matchCount) else null,
            accentColor = ImperialJade,
            onClick = onOpenHistory,
            modifier = Modifier
                .weight(1f)
                .testTag("guildhall_match_history_btn"),
        )
        QuickMedallionTile(
            icon = Icons.Default.Person,
            label = profileLabel,
            badgeText = null,
            accentColor = HubPalette.Plum_FF7B3E8C,
            onClick = onOpenProfile,
            modifier = Modifier
                .weight(1f)
                .testTag("guildhall_profile_quick_btn"),
        )
    }
}

@Composable
private fun QuickMedallionTile(
    icon: ImageVector,
    label: String,
    badgeText: String?,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val surfaceBg = if (isDark) HubPalette.Mahogany_FF261A17 else IvoryCardSurface

    PressableTabletopCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        containerColor = surfaceBg,
        borderBrush = Brush.verticalGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.72f),
                BurnishedGold.copy(alpha = 0.42f),
            )
        ),
        borderWidth = 1.2.dp,
        elevation = 4.dp,
        modifier = modifier.height(88.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Centered icon medallion + label (identical baseline across all 4 tiles!)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.28f),
                                    accentColor.copy(alpha = 0.12f),
                                )
                            )
                        )
                        .border(1.dp, accentColor.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (isDark) BurnishedGoldBright else accentColor,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Corner badge pill anchored at top-end so it never alters tile height or label baseline
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor,
                    border = BorderStroke(0.8.dp, BurnishedGoldBright.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 5.dp, end = 5.dp),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            lineHeight = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Interactive genre filter bar allowing instant switching between All games or a specific shelf.
 */
@Composable
private fun CategoryFilterPillRow(
    categories: List<GameCategory>,
    selectedCategoryId: String?,
    onSelectCategory: (String?) -> Unit,
) {
    val strings = LocalAppStrings.current
    val allLabel = if (strings.isPersian) "همه بازی‌ها" else "All Games"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterGenreChip(
            label = allLabel,
            iconRes = null,
            selected = selectedCategoryId == null,
            onClick = { onSelectCategory(null) },
            modifier = Modifier.testTag("category_filter_all"),
        )
        categories.forEach { category ->
            FilterGenreChip(
                label = category.title(strings.isPersian),
                iconRes = category.iconRes,
                selected = selectedCategoryId == category.id,
                onClick = { onSelectCategory(category.id) },
                modifier = Modifier.testTag("category_filter_${category.id}"),
            )
        }
    }
}

@Composable
private fun FilterGenreChip(
    label: String,
    iconRes: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val chipShape = RoundedCornerShape(999.dp)
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(LacquerRed, LacquerRedDark))
    } else {
        val neutral = if (isDark) HubPalette.Mahogany_FF281B18 else IvoryCardSurface
        Brush.horizontalGradient(listOf(neutral, neutral))
    }

    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .shadow(if (selected) 5.dp else 1.dp, chipShape)
            .clip(chipShape)
            .background(bgBrush)
            .border(
                width = if (selected) 1.3.dp else 1.dp,
                color = if (selected) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.45f),
                shape = chipShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (iconRes != null) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .border(0.8.dp, BurnishedGoldBright, CircleShape),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                ),
                color = if (selected) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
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
                        Image(
                            painter = painterResource(gameDesc.iconRes),
                            contentDescription = gameDesc.title(strings.isPersian),
                            contentScale = ContentScale.Crop,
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
                        Image(
                            painter = painterResource(gameDesc.iconRes),
                            contentDescription = gameDesc.title(strings.isPersian),
                            contentScale = ContentScale.Crop,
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

@Composable
private fun CategoryShelfSection(
    category: GameCategory,
    games: List<GameDescriptor>,
    onOpenGame: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val accent = Color(category.accentHex)
    val countLabel = if (games.size == 1) {
        String.format(strings.gameCountSingularFormat, strings.digits(games.size))
    } else {
        String.format(strings.gameCountPluralFormat, strings.digits(games.size))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("category_section_${category.id}"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Editorial Tabletop Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .shadow(4.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.6.dp, BurnishedGoldBright, RoundedCornerShape(12.dp)),
            ) {
                Image(
                    painter = painterResource(category.iconRes),
                    contentDescription = category.title(strings.isPersian),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.title(strings.isPersian),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = category.subtitle(strings.isPersian),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
            ) {
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        // Full-Bleed Collector's Box Game Posters
        games.forEach { game ->
            CollectorGameShowcaseCard(
                game = game,
                categoryAccent = accent,
                onClick = { onOpenGame(game.gameId) },
            )
        }

        BrassOrnamentDivider(modifier = Modifier.padding(top = 4.dp))
    }
}

/**
 * Full-bleed 236dp Collector's Box Poster Card with gilded corner filigree, floating translucent
 * glass spec badges, tabletop square emblem, and gleaming 2.5D beveled Lacquer PLAY CTA.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectorGameShowcaseCard(
    game: GameDescriptor,
    categoryAccent: Color,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current

    PressableTabletopCard(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        containerColor = MahoganyInk,
        borderBrush = Brush.linearGradient(
            colors = listOf(
                BurnishedGoldBright,
                categoryAccent.copy(alpha = 0.85f),
                BurnishedGold,
                BurnishedGoldBright,
            )
        ),
        borderWidth = 1.8.dp,
        elevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 268.dp)
            .testTag("game_card_${game.gameId}"),
    ) {
        // Full-bleed box artwork
        Image(
            painter = painterResource(game.bannerRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )

        // Dramatic velvet cinema scrim leaving top artwork glowing while anchoring bottom text
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to HubPalette.Alpha8EMahogany_8E140B0A,
                        0.30f to HubPalette.Alpha36Mahogany_36140B0A,
                        0.58f to HubPalette.AlphaCCMahogany_CC160C0B,
                        1.0f to HubPalette.AlphaFAMahogany_FA140A09,
                    )
                )
        )

        // Engraved antique brass L-bracket corner filigree
        GildedCornerOrnamentCanvas(
            modifier = Modifier.matchParentSize(),
            color = BurnishedGoldBright.copy(alpha = 0.72f),
            inset = 10.dp,
            armLength = 15.dp,
            strokeWidth = 1.6.dp,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top Floating Glass Row: Era/Genre Badge + Spec Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = categoryAccent.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.85f)),
                ) {
                    Text(
                        text = game.badge(strings.isPersian),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = if (strings.isPersian) 0.sp else 0.7.sp,
                        ),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TranslucentObsidianChip {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "${strings.digits(game.minPlayers)}–${strings.digits(game.maxPlayers)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                        )
                    }
                    TranslucentObsidianChip {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "${strings.digits(game.estimatedMinutes)}m",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Game Emblem + Editorial Title + Subtitle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .shadow(8.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .border(2.dp, BurnishedGoldBright, RoundedCornerShape(16.dp)),
                ) {
                    Image(
                        painter = painterResource(game.iconRes),
                        contentDescription = game.title(strings.isPersian),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = game.title(strings.isPersian),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 23.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = game.subtitle(strings.isPersian),
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryCardSurface.copy(alpha = 0.86f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Dedicated breathing row for Play Mode chips (never colliding with the PLAY button)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                game.supportedModes.forEach { mode ->
                    val (label, icon, tint) = when (mode) {
                        GuildPlayMode.ONLINE -> Triple(strings.modeChipOnline, Icons.Default.Public, BurnishedGoldBright)
                        GuildPlayMode.NEARBY_LOCAL -> Triple(strings.modeChipNearby, Icons.Default.BluetoothConnected, HubPalette.Teal_FF6CE5BE)
                        GuildPlayMode.PASS_AND_PLAY -> Triple(strings.modeChipPass, Icons.Default.Smartphone, HubPalette.Amber_FFFFCF70)
                    }
                    TranslucentObsidianChip(
                        borderColor = tint.copy(alpha = 0.58f),
                        backgroundColor = HubPalette.AlphaC4Mahogany_C4180E0C,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = tint,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = IvoryCardSurface.copy(alpha = 0.94f),
                            maxLines = 1,
                        )
                    }
                }
            }

            // Full-width gleaming 2.5D Lacquer PLAY CTA cleanly separated from the chips
            BeveledLacquerCtaButton(
                onClick = onClick,
                contentPaddingHorizontal = 20.dp,
                contentPaddingVertical = 11.dp,
                cornerRadius = 14.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = strings.openGameButton,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = if (strings.isPersian) 0.sp else 0.7.sp,
                    ),
                    color = IvoryCardSurface,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = BurnishedGoldBright,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
