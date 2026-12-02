package com.example.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LightMode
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.core.storage.room.LocalMatchHistoryEntity
import com.example.core.storage.room.LocalProfileEntity
import com.example.core.theme.AppThemeMode
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.games.chinatown.viewmodel.FriendsUiSnapshot
import com.example.games.chinatown.viewmodel.OnlineUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

/**
 * Primary GuildHall Home Hub with 3 balanced bottom navigation tabs:
 * - Tab 0 (GuildHall): Streamlined hero with uniform utility buttons, unified Profile + Quick Dock, compact Missions summary banner, and prominent category game shelves.
 * - Tab 1 (Missions): Dedicated Firestore-backed Daily Missions screen with circular & linear objective progress indicators, Daily Chest track, and inline Reward Ledger.
 * - Tab 2 (Friends): Cloud Firestore Friends Hub with Guild Codes, live online status, friend requests, and direct room invites.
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
    roomChatUnreadCount: Int = 0,
    hasUpdateAvailable: Boolean = false,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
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
    onCreateRoomAndInviteFriend: (friendUid: String, friendName: String, gameId: String) -> Unit,
    onAcceptRoomInvite: (RoomInviteRecord) -> Unit,
    onDeclineRoomInvite: (String) -> Unit,
    onClearFriendsStatusMessage: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showTrophyHall by remember { mutableStateOf(false) }
    var showRecentMatchesDialog by remember { mutableStateOf(false) }
    var showStreakDialog by remember { mutableStateOf(false) }
    val avatarSpec = remember(avatarId) { PixelAvatarCatalog.specFor(avatarId) }
    val visibleCategories = remember { GameCatalog.nonEmptyCategories() }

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
    val pendingFriendsAlerts = remember(friendsState, currentUid, unfinishedOnlineRooms) {
        val socialAlerts = if (currentUid == null) {
            0
        } else {
            val incomingReqs = (friendsState.friendshipsState as? OnlineUiState.Success)
                ?.data
                ?.count { it.status == "PENDING" && it.recipientUid == currentUid }
                ?: 0
            val incomingInvites = friendsState.roomInvites.count {
                it.status == "PENDING" && it.recipientUid == currentUid
            }
            incomingReqs + incomingInvites
        }
        socialAlerts + unfinishedOnlineRooms.size
    }

    LaunchedEffect(Unit) {
        onRefreshMissions()
    }

    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.tertiaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(thickness = 1.dp, color = BurnishedGold.copy(alpha = 0.55f))
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    windowInsets = NavigationBarDefaults.windowInsets,
                    modifier = Modifier.testTag("guildhall_bottom_nav"),
                ) {
                    // Tab 0: GuildHall Home
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = {
                            haptics.cardTap()
                            selectedTab = 0
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = strings.navTabHub,
                            )
                        },
                        label = {
                            Text(
                                text = strings.navTabHub,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        },
                        colors = navItemColors,
                        modifier = Modifier.testTag("nav_tab_hub"),
                    )

                    // Tab 1: Dedicated Daily Missions Screen
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = {
                            haptics.cardTap()
                            selectedTab = 1
                        },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (actionableMissionsBadge > 0) {
                                        Badge(
                                            containerColor = LacquerRed,
                                            contentColor = IvoryCardSurface,
                                        ) {
                                            Text(strings.digits(actionableMissionsBadge))
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = strings.navTabMissions,
                                )
                            }
                        },
                        label = {
                            Text(
                                text = strings.navTabMissions,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        },
                        colors = navItemColors,
                        modifier = Modifier.testTag("nav_tab_missions"),
                    )

                    // Tab 2: Global Leaderboard
                    val leaderboardLabel = if (strings.isPersian) "برترین‌ها" else "Ranks"
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = {
                            haptics.cardTap()
                            selectedTab = 2
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Leaderboard,
                                contentDescription = leaderboardLabel,
                            )
                        },
                        label = {
                            Text(
                                text = leaderboardLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                            )
                        },
                        colors = navItemColors,
                        modifier = Modifier.testTag("nav_tab_leaderboard"),
                    )

                    // Tab 3: Friends Hub (+ Unfinished Online Matches badge)
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = {
                            haptics.cardTap()
                            selectedTab = 3
                        },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (pendingFriendsAlerts > 0) {
                                        Badge(
                                            containerColor = LacquerRed,
                                            contentColor = IvoryCardSurface,
                                        ) {
                                            Text(strings.digits(pendingFriendsAlerts))
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Groups,
                                    contentDescription = strings.navTabFriends,
                                )
                            }
                        },
                        label = {
                            Text(
                                text = strings.navTabFriends,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                            )
                        },
                        colors = navItemColors,
                        modifier = Modifier.testTag("nav_tab_friends"),
                    )
                }
            }
        },
    ) { innerPadding ->
        when (selectedTab) {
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
                    modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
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
                    modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                )
            }

            3 -> {
                FriendsHubTabContent(
                    displayName = displayName,
                    avatarId = avatarId,
                    friendsState = friendsState,
                    activeOnlineRoom = activeOnlineRoom,
                    unfinishedOnlineRooms = unfinishedOnlineRooms,
                    roomChatUnreadCount = roomChatUnreadCount,
                    onSignedIn = onFriendsSignedIn,
                    onSignOutCleanup = onFriendsSignOutCleanup,
                    onSendFriendRequest = onSendFriendRequest,
                    onAcceptFriendRequest = onAcceptFriendRequest,
                    onRemoveOrDeclineFriendship = onRemoveOrDeclineFriendship,
                    onInviteFriendToActiveRoom = onInviteFriendToActiveRoom,
                    onCreateRoomAndInviteFriend = onCreateRoomAndInviteFriend,
                    onAcceptRoomInvite = onAcceptRoomInvite,
                    onDeclineRoomInvite = onDeclineRoomInvite,
                    onOpenActiveRoom = onOpenActiveRoom,
                    onResumeUnfinishedRoom = onResumeUnfinishedRoom,
                    onOpenPlayerProfile = { uid -> onOpenProfile(uid) },
                    onClearStatusMessage = onClearFriendsStatusMessage,
                    modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                )
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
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
                        // 1. Compact Gilded Hero Header with Top-Bar Profile Avatar, Wallet & Settings
                        GuildHallHeroBanner(
                            avatarId = avatarId,
                            displayName = displayName,
                            dailyMissionsState = dailyMissionsState,
                            hasUpdateAvailable = hasUpdateAvailable,
                            onProfileClick = {
                                haptics.cardTap()
                                onOpenProfile(null)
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

                        // 2. Unified Guild Profile & 3-Button Quick Access Dock (Trophies · Online · History)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.3.dp, BurnishedGold),
                            shape = RoundedCornerShape(18.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("guildhall_profile_card"),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptics.cardTap()
                                            onOpenProfile(null)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    PixelAvatarMedallion(
                                        avatarId = avatarId,
                                        ringColor = MaterialTheme.colorScheme.primary,
                                        size = 50.dp,
                                        isActive = true,
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = displayName.ifBlank { "Guild Player" },
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val cachedCode = localProfile?.cachedFriendCode?.takeIf { it.length == 6 }
                                            if (cachedCode != null) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                                    border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.65f)),
                                                ) {
                                                    Text(
                                                        text = cachedCode,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            letterSpacing = 0.7.sp,
                                                        ),
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = if (strings.isPersian) avatarSpec.titleFa else avatarSpec.titleEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            haptics.cardTap()
                                            showProfileDialog = true
                                        },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        border = BorderStroke(1.dp, BurnishedGold),
                                        modifier = Modifier
                                            .size(42.dp)
                                            .testTag("guildhall_quick_edit_profile_btn"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = strings.profileStudioTitle,
                                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                )

                                // Compact 3-button Quick Access Dock inside Profile Card
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    QuickDockPillButton(
                                        label = strings.quickDockTrophies,
                                        badgeText = "${strings.digits(achievementState.unlockedCount)}/${strings.digits(AchievementCatalog.all.size)}",
                                        icon = Icons.Default.EmojiEvents,
                                        iconTint = MaterialTheme.colorScheme.tertiary,
                                        onClick = {
                                            haptics.cardTap()
                                            showTrophyHall = true
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("guildhall_trophy_hall_btn"),
                                    )
                                    QuickDockPillButton(
                                        label = strings.quickDockOnline,
                                        badgeText = null,
                                        icon = Icons.Default.Public,
                                        iconTint = MaterialTheme.colorScheme.primary,
                                        onClick = {
                                            haptics.cardTap()
                                            onOpenOnlineLounge()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("guildhall_online_lounge_btn"),
                                    )
                                    QuickDockPillButton(
                                        label = strings.quickDockHistory,
                                        badgeText = if (localMatchHistory.isNotEmpty()) strings.digits(localMatchHistory.size) else null,
                                        icon = Icons.Default.History,
                                        iconTint = MaterialTheme.colorScheme.secondary,
                                        onClick = {
                                            haptics.cardTap()
                                            showRecentMatchesDialog = true
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("guildhall_match_history_btn"),
                                    )
                                }
                            }
                        }

                        // 3. Compact 1-Row Daily Missions Summary Banner (opens Tab 1 Missions)
                        DailyMissionsCompactBanner(
                            state = dailyMissionsState,
                            isCloudSynced = missionsCloudSynced,
                            onOpenMissionsTab = {
                                haptics.cardTap()
                                selectedTab = 1
                            },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        // 4. Prominent Scrollable Non-Empty Category Shelves
                        visibleCategories.forEach { category ->
                            val games = GameCatalog.gamesInCategory(category)
                            if (games.isNotEmpty()) {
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

                        Spacer(Modifier.height(16.dp))
                    }
                }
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

@Composable
private fun GuildHallHeroBanner(
    avatarId: Int,
    displayName: String,
    dailyMissionsState: DailyMissionsState,
    hasUpdateAvailable: Boolean,
    onProfileClick: () -> Unit,
    onCoinsClick: () -> Unit,
    onStreakClick: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val settingsLabel = if (strings.isPersian) "تنظیمات" else "Settings"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1D1412),
                        Color(0xFF331815),
                        Color(0xFF471C17),
                    )
                )
            )
            .statusBarsPadding(),
    ) {
        // Decorative brass filigree lines
        Canvas(modifier = Modifier.matchParentSize()) {
            val goldLine = BurnishedGoldBright.copy(alpha = 0.24f)
            drawLine(
                color = goldLine,
                start = Offset(0f, size.height - 2.dp.toPx()),
                end = Offset(size.width, size.height - 2.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
            )
            drawCircle(
                color = BurnishedGoldBright.copy(alpha = 0.08f),
                radius = size.width * 0.38f,
                center = Offset(size.width * 0.88f, size.height * 0.25f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Utility Row: Top-Bar Profile Avatar + Coin Wallet Pill | Unified Settings Button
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
                        color = Color(0xFF2B1C19),
                        border = BorderStroke(1.4.dp, BurnishedGoldBright),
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
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, BurnishedGoldBright.copy(alpha = 0.72f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("guildhall_settings_btn"),
                    ) {
                        Row(
                            modifier = Modifier
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFF2D1E1B), Color(0xFF1A110F))
                                    )
                                )
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = settingsLabel,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(19.dp),
                            )
                            Text(
                                text = settingsLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = if (strings.isPersian) 0.sp else 0.3.sp,
                                ),
                                color = IvoryCardSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Streamlined GuildHall Emblem + Editorial Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .border(1.8.dp, BurnishedGoldBright, RoundedCornerShape(15.dp)),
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
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = strings.guildHallTitle,
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp, lineHeight = 30.sp),
                        color = IvoryCardSurface,
                    )
                    Text(
                        text = strings.guildHallHeroSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryCardSurface.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                DailyStreakHubBadge(
                    state = dailyMissionsState,
                    onClick = onStreakClick,
                )
            }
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

    Card(
        colors = CardDefaults.cardColors(containerColor = MahoganyInk),
        border = BorderStroke(1.6.dp, BurnishedGoldBright),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_resume_unfinished_banner"),
    ) {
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
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(20.dp),
                    )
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
                    color = Color(0xFF2B1C19),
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
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, BurnishedGold, RoundedCornerShape(10.dp)),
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
                                        tint = Color(0xFFFF8A80),
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                                Text(
                                    text = statusSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (remainingEmptySec != null) Color(0xFFFFB4AB) else BurnishedGoldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Button(
                            onClick = { onResumeRoom(room) },
                            colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_resume_room_${room.roomCode}"),
                        ) {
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
 * Uniform gilded obsidian-glass squircle utility button (56dp x 44dp) used for Theme, Locale, and Sound
 * in the GuildHall Hero Bar so all top controls share identical proportions and luxury brass styling.
 */
@Composable
private fun HeroUtilityButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.1.dp,
            color = if (isActive) BurnishedGoldBright.copy(alpha = 0.72f) else BurnishedGold.copy(alpha = 0.45f),
        ),
        modifier = modifier
            .width(56.dp)
            .height(44.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF2D1E1B), Color(0xFF1A110F))
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (isActive) BurnishedGoldBright else BurnishedGoldBright.copy(alpha = 0.78f),
                    modifier = Modifier.size(17.dp),
                )
                val isPersian = LocalAppStrings.current.isPersian
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (isPersian) 0.sp else 0.3.sp,
                    ),
                    color = IvoryCardSurface.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}

@Composable
private fun QuickDockPillButton(
    label: String,
    badgeText: String?,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = modifier.height(48.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!badgeText.isNullOrBlank()) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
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
        // Category Header with Epic Emblem Icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.8.dp, BurnishedGold, RoundedCornerShape(14.dp)),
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
                    style = MaterialTheme.typography.headlineMedium,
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
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        // Game Cards in Category
        games.forEach { game ->
            GuildGameCard(
                game = game,
                categoryAccent = accent,
                onClick = { onOpenGame(game.gameId) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuildGameCard(
    game: GameDescriptor,
    categoryAccent: Color,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, BurnishedGold),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_card_${game.gameId}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle Poster Header Strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
            ) {
                Image(
                    painter = painterResource(game.bannerRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x661D1412),
                                    Color(0xDD1D1412),
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Game Square Icon
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(2.dp, BurnishedGoldBright, RoundedCornerShape(14.dp)),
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
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = categoryAccent.copy(alpha = 0.90f),
                            border = BorderStroke(0.8.dp, BurnishedGoldBright.copy(alpha = 0.8f)),
                        ) {
                            Text(
                                text = game.badge(strings.isPersian),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = IvoryCardSurface,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = game.title(strings.isPersian),
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Card Body: Description, Specs & 3 Universal Mode Chips
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = game.subtitle(strings.isPersian),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                // Player count & duration row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MetaSpecBadge(
                        icon = Icons.Default.Groups,
                        text = String.format(
                            strings.playersRangeFormat,
                            strings.digits(game.minPlayers),
                            strings.digits(game.maxPlayers),
                        ),
                    )
                    MetaSpecBadge(
                        icon = Icons.Default.Schedule,
                        text = String.format(
                            strings.durationMinutesFormat,
                            strings.digits(game.estimatedMinutes),
                        ),
                    )
                }

                // Standardized 3-Mode Pills + Play CTA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        game.supportedModes.forEach { mode ->
                            val (label, icon, tint) = when (mode) {
                                GuildPlayMode.NEARBY_LOCAL -> Triple(strings.modeChipNearby, Icons.Default.BluetoothConnected, MaterialTheme.colorScheme.secondary)
                                GuildPlayMode.PASS_AND_PLAY -> Triple(strings.modeChipPass, Icons.Default.Smartphone, MaterialTheme.colorScheme.tertiary)
                                GuildPlayMode.ONLINE -> Triple(strings.modeChipOnline, Icons.Default.Public, MaterialTheme.colorScheme.primary)
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LacquerRed,
                        border = BorderStroke(1.dp, BurnishedGold),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = strings.openGameButton,
                                style = MaterialTheme.typography.labelLarge,
                                color = IvoryCardSurface,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = BurnishedGoldBright,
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
private fun MetaSpecBadge(
    icon: ImageVector,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
