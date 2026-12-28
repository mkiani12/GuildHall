package com.example.hub

import com.example.core.theme.HubPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneDisabled
import androidx.compose.material.icons.filled.PhoneEnabled
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.missions.GuildCoinWalletPill
import com.example.core.multiplayer.firebase.BlockedUserRecord
import com.example.core.multiplayer.firebase.FirestoreFriendsRepository
import com.example.core.multiplayer.firebase.GoogleAuthHelper
import com.example.core.multiplayer.firebase.LeaderboardEntry
import com.example.core.multiplayer.firebase.MatchRecord
import com.example.core.achievements.LocalAchievementState
import com.example.core.profile.GuildCosmeticsStudioCard
import com.example.core.profile.GuildTitlePill
import com.example.core.profile.PixelAvatarCatalog
import com.example.core.profile.PixelAvatarImage
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.registry.GameCatalog
import com.example.core.storage.room.LocalMatchHistoryEntity
import com.example.R
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.HokmPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.multiplayer.model.OnlineUiState
import com.example.games.chinatown.viewmodel.SessionUiState
import com.example.games.hokm.stats.HokmCareerStats
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Dedicated Profile Screen supporting:
 * - Authenticated Own Profile: pixel-art avatar studio (30 assets), display name editing, Guild Friend Code,
 *   Overall / Risk / Chinatown win rates, Guild Coins & Daily UTC Free Coin shortcut, Match History, and Blocked Users list.
 * - Rival Profile (`targetUid != null && targetUid != signedInUid`): public stats, Add Friend CTA, and Block / Unblock toggle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerProfileScreen(
    uiState: SessionUiState,
    targetUid: String? = null,
    onSignedIn: (String) -> Unit,
    onSaveProfile: (name: String, avatarId: Int) -> Unit,
    onClaimDailyFreeCoins: () -> Unit,
    onLoadRivalProfile: (String) -> Unit,
    onSendFriendRequest: (targetUid: String, targetName: String, targetAvatarId: Int) -> Unit,
    onBlockPlayer: (targetUid: String, displayName: String, avatarId: Int) -> Unit,
    onUnblockPlayer: (targetUid: String) -> Unit,
    onCallFriend: (targetUid: String, displayName: String, avatarId: Int) -> Unit = { _, _, _ -> },
    onToggleCallBanFriend: (targetUid: String, displayName: String, avatarId: Int) -> Unit = { _, _, _ -> },
    onOpenCallPrivacy: () -> Unit = {},
    onOpenHokmStats: () -> Unit = {},
    onSelectFrame: (String) -> Unit = {},
    onSelectTitle: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val myUid = uiState.signedInUid ?: runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
    val isOwnProfile = targetUid.isNullOrBlank() || targetUid == myUid

    var isAuthLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var showAvatarSheet by remember { mutableStateOf(false) }
    var copiedCode by remember { mutableStateOf(false) }
    var showBlockConfirmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(targetUid, isOwnProfile) {
        if (!isOwnProfile && !targetUid.isNullOrBlank()) {
            onLoadRivalProfile(targetUid)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isOwnProfile) {
                            if (strings.isPersian) "پروفایل بازیکن" else "Player Profile"
                        } else {
                            if (strings.isPersian) "پروفایل رقیب" else "Rival Profile"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onBack()
                        },
                        modifier = Modifier.testTag("profile_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backLabel,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("player_profile_screen"),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (isOwnProfile) {
                if (myUid == null) {
                    // Guest Sign-In Gate
                    OwnProfileGuestGate(
                        displayName = uiState.localDisplayName,
                        avatarId = uiState.localAvatarId,
                        frameId = uiState.localFrameId,
                        titleId = uiState.localTitleId,
                        achievements = uiState.achievementState,
                        hokmStats = uiState.hokmCareerStats,
                        isLoading = isAuthLoading,
                        authError = authError,
                        onPickAvatar = { showAvatarSheet = true },
                        onSelectFrame = onSelectFrame,
                        onSelectTitle = onSelectTitle,
                        onOpenHokmStats = onOpenHokmStats,
                        onSignInClick = {
                            haptics.cardTap()
                            isAuthLoading = true
                            authError = null
                            GoogleAuthHelper.onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isAuthLoading = false
                                    val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                                    if (uid != null) onSignedIn(uid)
                                },
                                onAuthError = { msg ->
                                    isAuthLoading = false
                                    authError = msg
                                },
                                onAuthCancelled = { isAuthLoading = false },
                            )
                        },
                    )
                } else {
                    val cloudHistory = (uiState.matchHistoryState as? OnlineUiState.Success)?.data.orEmpty()
                    val entry = uiState.myLeaderboardEntry
                    val friendCode = uiState.friendsState.myProfile?.friendCode
                        ?.takeIf { it.length == 6 }
                        ?: FirestoreFriendsRepository.deriveFriendCode(myUid)

                    OwnAuthenticatedProfileContent(
                        displayName = uiState.localDisplayName,
                        avatarId = uiState.localAvatarId,
                        frameId = uiState.localFrameId,
                        titleId = uiState.localTitleId,
                        achievements = uiState.achievementState,
                        friendCode = friendCode,
                        copiedCode = copiedCode,
                        guildCoins = uiState.dailyMissionsState.guildCoins,
                        canClaimDailyFreeCoins = uiState.dailyCoinStatus.canClaimToday,
                        nextDailyCoinReward = uiState.dailyCoinStatus.nextClaimReward,
                        isClaimingDailyCoin = uiState.isClaimingDailyCoin,
                        leaderboardEntry = entry,
                        hokmStats = uiState.hokmCareerStats,
                        cloudMatches = cloudHistory,
                        localMatches = uiState.localMatchHistory,
                        blockedUsers = uiState.blockedUsers,
                        onCopyCode = {
                            haptics.cardTap()
                            clipboardManager.setText(AnnotatedString(friendCode))
                            copiedCode = true
                        },
                        onEditAvatarAndName = {
                            haptics.cardTap()
                            showAvatarSheet = true
                        },
                        onSelectFrame = onSelectFrame,
                        onSelectTitle = onSelectTitle,
                        onClaimDailyFreeCoins = onClaimDailyFreeCoins,
                        onOpenCallPrivacy = onOpenCallPrivacy,
                        onOpenHokmStats = onOpenHokmStats,
                        onUnblockPlayer = onUnblockPlayer,
                    )
                }
            } else {
                // Rival Profile View
                val rivalUid = targetUid
                val inspected = uiState.inspectedProfile
                val liveFriendProfile = uiState.friendsState.friendProfiles[rivalUid]
                val resolvedProfile = liveFriendProfile ?: inspected.profile
                val isBlocked = rivalUid in uiState.blockedUids
                val isCallBanned = rivalUid in uiState.callPrivacyState.callBannedUids
                val friendships = (uiState.friendsState.friendshipsState as? OnlineUiState.Success)?.data.orEmpty()
                val existingFriendship = friendships.firstOrNull {
                    it.requesterUid == rivalUid || it.recipientUid == rivalUid
                }
                val friendStatus = existingFriendship?.status

                RivalProfileContent(
                    rivalUid = rivalUid,
                    isLoading = inspected.isLoading && resolvedProfile == null,
                    errorMessage = if (resolvedProfile != null) null else inspected.errorMessage,
                    displayName = resolvedProfile?.displayName
                        ?: inspected.leaderboardEntry?.displayName
                        ?: LocalAppStrings.current.guildPlayerFallback,
                    avatarId = resolvedProfile?.avatarId
                        ?: inspected.leaderboardEntry?.avatarId
                        ?: 0,
                    isOnline = resolvedProfile?.isEffectivelyOnline() == true,
                    statusText = resolvedProfile?.statusText,
                    entry = inspected.leaderboardEntry,
                    isSignedIn = myUid != null,
                    friendStatus = friendStatus,
                    isBlocked = isBlocked,
                    isCallBanned = isCallBanned,
                    onAddFriend = { name, avatar ->
                        haptics.cardTap()
                        onSendFriendRequest(rivalUid, name, avatar)
                    },
                    onCallFriend = { name, avatar ->
                        haptics.cardTap()
                        onCallFriend(rivalUid, name, avatar)
                    },
                    onToggleCallBan = { name, avatar ->
                        haptics.cardTap()
                        onToggleCallBanFriend(rivalUid, name, avatar)
                    },
                    onRequestBlock = {
                        haptics.cardTap()
                        showBlockConfirmDialog = true
                    },
                    onUnblock = {
                        haptics.cardTap()
                        onUnblockPlayer(rivalUid)
                    },
                )

                if (showBlockConfirmDialog) {
                    val rivalName = inspected.profile?.displayName
                        ?: inspected.leaderboardEntry?.displayName
                        ?: "Player"
                    val rivalAvatar = inspected.profile?.avatarId
                        ?: inspected.leaderboardEntry?.avatarId
                        ?: 0
                    AlertDialog(
                        onDismissRequest = { showBlockConfirmDialog = false },
                        containerColor = MaterialTheme.colorScheme.surface,
                        title = {
                            Text(
                                text = if (strings.isPersian) "مسدود کردن $rivalName؟" else "Block $rivalName?",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        },
                        text = {
                            Text(
                                text = if (strings.isPersian) {
                                    "این بازیکن نمی‌تواند درخواست دوستی یا دعوت بازی برای شما بفرستد و پیام‌های چت و صدای او در اتاق‌ها برای شما پنهان می‌شود."
                                } else {
                                    "This player will be removed from your friends, cannot send you friend or room invites, and their chat and voice audio will be hidden."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showBlockConfirmDialog = false
                                    onBlockPlayer(rivalUid, rivalName, rivalAvatar)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                                modifier = Modifier.testTag("confirm_block_player_btn"),
                            ) {
                                Text(if (strings.isPersian) "مسدود کردن" else "Block")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showBlockConfirmDialog = false }) {
                                Text(strings.cancelLabel)
                            }
                        },
                    )
                }
            }
        }
    }

    if (showAvatarSheet) {
        ProfileAvatarStudioBottomSheet(
            currentName = uiState.localDisplayName,
            currentAvatarId = uiState.localAvatarId,
            onSave = { newName, newAvatar ->
                onSaveProfile(newName, newAvatar)
                showAvatarSheet = false
            },
            onDismiss = { showAvatarSheet = false },
        )
    }
}

@Composable
private fun OwnProfileGuestGate(
    displayName: String,
    avatarId: Int,
    frameId: String,
    titleId: String,
    achievements: LocalAchievementState,
    hokmStats: HokmCareerStats,
    isLoading: Boolean,
    authError: String?,
    onPickAvatar: () -> Unit,
    onSelectFrame: (String) -> Unit,
    onSelectTitle: (String) -> Unit,
    onOpenHokmStats: () -> Unit,
    onSignInClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PixelAvatarMedallion(
            avatarId = avatarId,
            ringColor = BurnishedGold,
            size = 86.dp,
            isActive = true,
            frameId = frameId,
        )
        Text(
            text = displayName.ifBlank { LocalAppStrings.current.guildPlayerFallback },
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        )
        GuildTitlePill(
            titleId = titleId,
            isPersian = strings.isPersian,
        )
        OutlinedButton(
            onClick = onPickAvatar,
            border = BorderStroke(1.2.dp, BurnishedGold),
            modifier = Modifier
                .height(48.dp)
                .testTag("profile_guest_pick_avatar_btn"),
        ) {
            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (strings.isPersian) "انتخاب آواتار پیکسلی" else "Customize Pixel Avatar")
        }

        GuildCosmeticsStudioCard(
            avatarId = avatarId,
            selectedFrameId = frameId,
            selectedTitleId = titleId,
            achievements = achievements,
            isPersian = strings.isPersian,
            onSelectFrame = onSelectFrame,
            onSelectTitle = onSelectTitle,
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, BurnishedGold),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = LacquerRed,
                    modifier = Modifier.size(44.dp),
                )
                Text(
                    text = if (strings.isPersian) "ورود با گوگل برای پروفایل آنلاین" else "Connect Google Profile",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (strings.isPersian) {
                        "برای ثبت آمار آنلاین، تاریخچه بازی‌ها، رتبه‌بندی جهانی، مأموریت‌های روزانه و سکه‌های گیلد با حساب گوگل وارد شوید."
                    } else {
                        "Sign in with Google to track online win rates, cloud match history, global rankings, daily UTC coins, and verified rewards."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (!authError.isNullOrBlank()) {
                    Text(
                        text = authError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
                Button(
                    onClick = onSignInClick,
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("profile_google_signin_btn"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = IvoryCardSurface,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Text(strings.signInWithGoogle, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }

        HokmProfileStatsTeaserCard(
            hokmStats = hokmStats,
            onClick = onOpenHokmStats,
            modifier = Modifier.testTag("profile_guest_hokm_stats_card"),
        )
    }
}

@Composable
private fun OwnAuthenticatedProfileContent(
    displayName: String,
    avatarId: Int,
    frameId: String,
    titleId: String,
    achievements: LocalAchievementState,
    friendCode: String,
    copiedCode: Boolean,
    guildCoins: Int,
    canClaimDailyFreeCoins: Boolean,
    nextDailyCoinReward: Int,
    isClaimingDailyCoin: Boolean,
    leaderboardEntry: LeaderboardEntry?,
    hokmStats: HokmCareerStats,
    cloudMatches: List<MatchRecord>,
    localMatches: List<LocalMatchHistoryEntity>,
    blockedUsers: List<BlockedUserRecord>,
    onCopyCode: () -> Unit,
    onEditAvatarAndName: () -> Unit,
    onSelectFrame: (String) -> Unit,
    onSelectTitle: (String) -> Unit,
    onClaimDailyFreeCoins: () -> Unit,
    onOpenCallPrivacy: () -> Unit,
    onOpenHokmStats: () -> Unit,
    onUnblockPlayer: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val avatarSpec = remember(avatarId) { PixelAvatarCatalog.specFor(avatarId) }

    // Compute overall and per-game win rates dynamically from GameCatalog + authoritative leaderboard + cloud & local match history
    val totalMatches = maxOf(
        leaderboardEntry?.onlineMatches ?: 0,
        cloudMatches.size,
        localMatches.size,
    )
    val totalWins = maxOf(
        leaderboardEntry?.onlineWins ?: 0,
        cloudMatches.count { it.rank == 1 },
        localMatches.count { it.rank == 1 },
    )
    val overallWinRate = if (totalMatches > 0) (totalWins * 100) / totalMatches else 0

    data class GameWinStat(
        val gameId: String,
        val title: String,
        val wins: Int,
        val matches: Int,
        val winRate: Int,
        val accent: Color,
    )

    val perGameStats = remember(leaderboardEntry, cloudMatches, localMatches, hokmStats, strings.isPersian) {
        GameCatalog.allGames.mapIndexed { idx, descriptor ->
            val lbMatches = when (descriptor.gameId) {
                GameCatalog.RISK_ID -> leaderboardEntry?.riskMatches ?: 0
                GameCatalog.CHINATOWN_ID -> leaderboardEntry?.chinatownMatches ?: 0
                GameCatalog.MARS_ID -> leaderboardEntry?.marsMatches ?: 0
                GameCatalog.HOKM_ID -> hokmStats.matchesPlayed
                else -> 0
            }
            val lbWins = when (descriptor.gameId) {
                GameCatalog.RISK_ID -> leaderboardEntry?.riskWins ?: 0
                GameCatalog.CHINATOWN_ID -> leaderboardEntry?.chinatownWins ?: 0
                GameCatalog.MARS_ID -> leaderboardEntry?.marsWins ?: 0
                GameCatalog.HOKM_ID -> hokmStats.matchesWon
                else -> 0
            }
            val matches = maxOf(
                lbMatches,
                cloudMatches.count { it.gameId == descriptor.gameId },
                localMatches.count { it.gameId == descriptor.gameId },
            )
            val wins = maxOf(
                lbWins,
                cloudMatches.count { it.gameId == descriptor.gameId && it.rank == 1 },
                localMatches.count { it.gameId == descriptor.gameId && it.rank == 1 },
            )
            val rate = if (matches > 0) (wins * 100) / matches else 0
            val accent = when (idx % 3) {
                0 -> LacquerRed
                1 -> ImperialJade
                else -> BurnishedGold
            }
            GameWinStat(
                gameId = descriptor.gameId,
                title = descriptor.title(strings.isPersian),
                wins = wins,
                matches = matches,
                winRate = rate,
                accent = accent,
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Gilded Identity Hero Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            border = BorderStroke(1.6.dp, BurnishedGoldBright),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(HubPalette.Mahogany_FF1E1412, HubPalette.Mahogany_FF391915)
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clickable(onClick = onEditAvatarAndName)
                            .testTag("profile_avatar_edit_trigger"),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = avatarId,
                            ringColor = BurnishedGoldBright,
                            size = 72.dp,
                            isActive = true,
                            frameId = frameId,
                        )
                        Surface(
                            shape = CircleShape,
                            color = LacquerRed,
                            border = BorderStroke(1.5.dp, BurnishedGoldBright),
                            modifier = Modifier
                                .size(26.dp)
                                .align(Alignment.BottomEnd),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = if (strings.isPersian) "تغییر آواتار" else "Change Avatar",
                                    tint = IvoryCardSurface,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = displayName.ifBlank { LocalAppStrings.current.guildPlayerFallback },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = IvoryCardSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = LocalAppStrings.current.googleVerifiedLabel,
                                tint = HubPalette.Emerald_FF7AF0C5,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        GuildTitlePill(
                            titleId = titleId,
                            isPersian = strings.isPersian,
                        )
                        Text(
                            text = if (strings.isPersian) avatarSpec.titleFa else avatarSpec.titleEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = BurnishedGoldBright,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                onClick = onCopyCode,
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("profile_copy_friend_code"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = if (copiedCode) strings.codeCopiedNotice else friendCode,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = if (copiedCode && strings.isPersian) 0.sp else 1.sp,
                                        ),
                                        color = IvoryCardSurface,
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = strings.copyCodeButton,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                            GuildCoinWalletPill(coins = guildCoins)
                        }
                    }
                }

                // Edit Avatar & Name button
                OutlinedButton(
                    onClick = onEditAvatarAndName,
                    border = BorderStroke(1.2.dp, BurnishedGoldBright),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_select_pixel_avatar_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = if (strings.isPersian) "انتخاب آواتار پیکسلی و نام" else "Choose Pixel-Art Avatar & Name",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                    )
                }

                // Call Privacy Quick Shortcut
                OutlinedButton(
                    onClick = onOpenCallPrivacy,
                    border = BorderStroke(1.2.dp, ImperialJade),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_call_privacy_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = HubPalette.Emerald_FF7AF0C5,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = if (strings.isPersian) "تنظیمات حریم خصوصی تماس‌ها" else "Call Privacy Settings",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                    )
                }
            }
        }

        // Trophy Frames & Titles Customization Studio
        GuildCosmeticsStudioCard(
            avatarId = avatarId,
            selectedFrameId = frameId,
            selectedTitleId = titleId,
            achievements = achievements,
            isPersian = strings.isPersian,
            onSelectFrame = onSelectFrame,
            onSelectTitle = onSelectTitle,
        )

        // 2. Quick Daily Free Coin Claim Banner if available today
        if (canClaimDailyFreeCoins) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                border = BorderStroke(1.4.dp, BurnishedGold),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.CardGiftcard,
                        contentDescription = null,
                        tint = LacquerRed,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (strings.isPersian) "سکه رایگان امروز آماده است!" else "Daily UTC Free Coins Ready!",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Text(
                            text = if (strings.isPersian) {
                                "+${strings.digits(nextDailyCoinReward)} سکه گیلد دریافت کنید"
                            } else {
                                "Claim +$nextDailyCoinReward Guild Coins"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                        )
                    }
                    Button(
                        onClick = onClaimDailyFreeCoins,
                        enabled = !isClaimingDailyCoin,
                        colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("profile_claim_daily_coin_btn"),
                    ) {
                        Text(if (strings.isPersian) "دریافت" else "Claim")
                    }
                }
            }
        }

        // 3. Win Rates & Competitive Stats Grid
        Text(
            text = if (strings.isPersian) "آمار و درصد پیروزی" else "Win Rates & Online Standing",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ProfileStatTile(
                title = if (strings.isPersian) "کل پیروزی" else "Overall Win Rate",
                value = "${strings.digits(overallWinRate)}%",
                subtitle = "${strings.digits(totalWins)}W / ${strings.digits(totalMatches)}G",
                accent = ImperialJade,
                modifier = Modifier.weight(1f),
            )
            ProfileStatTile(
                title = if (strings.isPersian) "امتیاز جهانی" else "Online Points",
                value = strings.digits(leaderboardEntry?.ratingPoints ?: 0),
                subtitle = "${strings.digits(leaderboardEntry?.onlineWins ?: 0)} ${if (strings.isPersian) "برد آنلاین" else "Online Wins"}",
                accent = BurnishedGold,
                modifier = Modifier.weight(1f),
            )
        }
        perGameStats.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { stat ->
                    val isHokm = stat.gameId == GameCatalog.HOKM_ID
                    ProfileStatTile(
                        title = stat.title,
                        value = "${strings.digits(stat.winRate)}%",
                        subtitle = "${strings.digits(stat.wins)}W / ${strings.digits(stat.matches)}G",
                        accent = stat.accent,
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (isHokm) {
                                    Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(onClick = onOpenHokmStats)
                                        .testTag("profile_hokm_stat_tile")
                                } else {
                                    Modifier
                                },
                            ),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // 3b. Dedicated Persian Hokm Stats & Match History Entry Card
        HokmProfileStatsTeaserCard(
            hokmStats = hokmStats,
            onClick = onOpenHokmStats,
            modifier = Modifier.testTag("profile_open_hokm_stats_card"),
        )

        // 4. Match History
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = if (strings.isPersian) "تاریخچه مسابقات" else "Match History",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
        }

        if (cloudMatches.isEmpty() && localMatches.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = strings.noHistoryYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(18.dp),
                    textAlign = TextAlign.Center,
                )
            }
        } else if (cloudMatches.isNotEmpty()) {
            cloudMatches.take(20).forEach { rec ->
                CloudMatchHistoryRow(rec = rec)
            }
        } else {
            localMatches.take(20).forEach { rec ->
                LocalMatchHistoryRow(record = rec)
            }
        }

        // 5. Blocked Players Management (if any)
        if (blockedUsers.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = LacquerRed,
                    modifier = Modifier.size(19.dp),
                )
                Text(
                    text = if (strings.isPersian) {
                        "بازیکنان مسدود شده (${strings.digits(blockedUsers.size)})"
                    } else {
                        "Blocked Players (${blockedUsers.size})"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = LacquerRed,
                )
            }
            blockedUsers.forEach { blocked ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("blocked_user_row_${blocked.blockedUid}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = blocked.blockedAvatarId,
                            ringColor = MaterialTheme.colorScheme.outline,
                            size = 38.dp,
                        )
                        Text(
                            text = blocked.blockedName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        OutlinedButton(
                            onClick = { onUnblockPlayer(blocked.blockedUid) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("unblock_user_btn_${blocked.blockedUid}"),
                        ) {
                            Text(if (strings.isPersian) "رفع مسدودی" else "Unblock")
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun RivalProfileContent(
    rivalUid: String,
    isLoading: Boolean,
    errorMessage: String?,
    displayName: String,
    avatarId: Int,
    isOnline: Boolean,
    statusText: String?,
    entry: LeaderboardEntry?,
    isSignedIn: Boolean,
    friendStatus: String?,
    isBlocked: Boolean,
    isCallBanned: Boolean,
    onAddFriend: (String, Int) -> Unit,
    onCallFriend: (String, Int) -> Unit,
    onToggleCallBan: (String, Int) -> Unit,
    onRequestBlock: () -> Unit,
    onUnblock: () -> Unit,
) {
    val strings = LocalAppStrings.current
    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = LacquerRed)
        }
        return
    }
    if (!errorMessage.isNullOrBlank() && entry == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    val avatarSpec = remember(avatarId) { PixelAvatarCatalog.specFor(avatarId) }
    val overallWinRate = entry?.winRatePercent() ?: 0
    var showBanCallsConfirm by remember(rivalUid) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            border = BorderStroke(1.6.dp, if (isBlocked) LacquerRed else BurnishedGold),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(HubPalette.Mahogany_FF1E1412, HubPalette.Mahogany_FF391915)
                        )
                    )
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box {
                    PixelAvatarMedallion(
                        avatarId = avatarId,
                        ringColor = if (isOnline) ImperialJade else BurnishedGold,
                        size = 80.dp,
                        isActive = isOnline,
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(if (isOnline) ImperialJade else Color.Gray)
                            .border(2.dp, HubPalette.Mahogany_FF1E1412, CircleShape),
                    )
                }
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = IvoryCardSurface,
                )
                Text(
                    text = buildString {
                        append(if (strings.isPersian) avatarSpec.titleFa else avatarSpec.titleEn)
                        if (isOnline && !statusText.isNullOrBlank()) {
                            append(" · ")
                            append(statusText)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = BurnishedGoldBright,
                )
                if (isBlocked) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LacquerRed,
                    ) {
                        Text(
                            text = if (strings.isPersian) "مسدود شده" else "Blocked",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }

        // Social Action Bar: Add Friend + Block / Unblock
        if (isSignedIn) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!isBlocked) {
                    when (friendStatus) {
                        "ACCEPTED" -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ImperialJade.copy(alpha = 0.16f),
                                border = BorderStroke(1.2.dp, ImperialJade),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ImperialJade, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (strings.isPersian) "دوست شما" else "Friends",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = ImperialJade,
                                    )
                                }
                            }
                        }
                        "PENDING" -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, BurnishedGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = strings.pendingBadgeLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        else -> {
                            Button(
                                onClick = { onAddFriend(displayName, avatarId) },
                                colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("rival_profile_add_friend_btn_$rivalUid"),
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.addFriendButton, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (isBlocked) {
                    Button(
                        onClick = onUnblock,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("rival_profile_unblock_btn_$rivalUid"),
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.isPersian) "رفع مسدودی" else "Unblock Player")
                    }
                } else {
                    OutlinedButton(
                        onClick = onRequestBlock,
                        border = BorderStroke(1.3.dp, LacquerRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("rival_profile_block_btn_$rivalUid"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = null,
                            tint = LacquerRed,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (strings.isPersian) "مسدود کردن" else "Block Player",
                            color = LacquerRed,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            if (!isBlocked && friendStatus == "ACCEPTED") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onCallFriend(displayName, avatarId) },
                        enabled = isOnline,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImperialJade,
                            contentColor = IvoryCardSurface,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("rival_profile_call_btn_$rivalUid"),
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (strings.isPersian) "تماس صوتی" else "Voice Call",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (isCallBanned) {
                                onToggleCallBan(displayName, avatarId)
                            } else {
                                showBanCallsConfirm = true
                            }
                        },
                        border = BorderStroke(
                            1.3.dp,
                            if (isCallBanned) ImperialJade else BurnishedGold,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("rival_profile_call_ban_btn_$rivalUid"),
                    ) {
                        Icon(
                            imageVector = if (isCallBanned) Icons.Default.PhoneEnabled else Icons.Default.PhoneDisabled,
                            contentDescription = null,
                            tint = if (isCallBanned) ImperialJade else LacquerRed,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isCallBanned) {
                                if (strings.isPersian) "اجازه تماس" else "Allow Calls"
                            } else {
                                if (strings.isPersian) "مسدود تماس" else "Ban Calls"
                            },
                            color = if (isCallBanned) ImperialJade else LacquerRed,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Rival Stats
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ProfileStatTile(
                title = if (strings.isPersian) "امتیاز آنلاین" else "Online Points",
                value = strings.digits(entry?.ratingPoints ?: 0),
                subtitle = "${strings.digits(entry?.onlineWins ?: 0)} ${if (strings.isPersian) "برد" else "Wins"}",
                accent = BurnishedGold,
                modifier = Modifier.weight(1f),
            )
            ProfileStatTile(
                title = if (strings.isPersian) "درصد پیروزی" else "Win Rate",
                value = "${strings.digits(overallWinRate)}%",
                subtitle = "${strings.digits(entry?.onlineMatches ?: 0)} ${if (strings.isPersian) "بازی" else "Matches"}",
                accent = ImperialJade,
                modifier = Modifier.weight(1f),
            )
        }
        val rivalGameTiles = remember(entry, strings.isPersian) {
            GameCatalog.allGames.mapIndexed { idx, descriptor ->
                val wins = when (descriptor.gameId) {
                    GameCatalog.RISK_ID -> entry?.riskWins ?: 0
                    GameCatalog.CHINATOWN_ID -> entry?.chinatownWins ?: 0
                    GameCatalog.MARS_ID -> entry?.marsWins ?: 0
                    else -> 0
                }
                val matches = when (descriptor.gameId) {
                    GameCatalog.RISK_ID -> entry?.riskMatches ?: 0
                    GameCatalog.CHINATOWN_ID -> entry?.chinatownMatches ?: 0
                    GameCatalog.MARS_ID -> entry?.marsMatches ?: 0
                    else -> 0
                }
                val rate = if (matches > 0) (wins * 100) / matches else 0
                val accent = when (idx % 3) {
                    0 -> LacquerRed
                    1 -> ImperialJade
                    else -> BurnishedGold
                }
                Triple(descriptor.title(strings.isPersian), "${strings.digits(rate)}%", "${strings.digits(wins)}W / ${strings.digits(matches)}G") to accent
            }
        }
        rivalGameTiles.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { (labels, accent) ->
                    ProfileStatTile(
                        title = labels.first,
                        value = labels.second,
                        subtitle = labels.third,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (showBanCallsConfirm) {
        AlertDialog(
            onDismissRequest = { showBanCallsConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("rival_confirm_call_ban_dialog"),
            icon = {
                Icon(
                    imageVector = Icons.Default.PhoneDisabled,
                    contentDescription = null,
                    tint = LacquerRed,
                )
            },
            title = {
                Text(
                    text = if (strings.isPersian) "مسدود کردن تماس‌های $displayName؟" else "Ban Calls from $displayName?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Text(
                    text = if (strings.isPersian) {
                        "$displayName همچنان دوست شما باقی می‌ماند اما تماس‌های صوتی او به‌طور خودکار رد می‌شوند."
                    } else {
                        "$displayName will stay on your friends list, but they will not be able to call you until you allow calls again."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBanCallsConfirm = false
                        onToggleCallBan(displayName, avatarId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed, contentColor = IvoryCardSurface),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("rival_confirm_call_ban_btn"),
                ) {
                    Text(
                        text = if (strings.isPersian) "مسدود کردن تماس" else "Ban Calls",
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBanCallsConfirm = false }) {
                    Text(strings.cancelLabel)
                }
            },
        )
    }
}

@Composable
private fun ProfileStatTile(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                ),
                color = accent,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HokmProfileStatsTeaserCard(
    hokmStats: HokmCareerStats,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val isFa = strings.isPersian
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.5.dp, BurnishedGoldBright),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            HokmPalette.SapphireCarpetBase,
                            HokmPalette.SeatCardActive,
                            HokmPalette.SapphireCarpetBase,
                        ),
                    ),
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                com.example.core.ui.AsyncDrawableImage(
                    resId = R.drawable.img_hokm_icon_royal,
                    contentDescription = if (isFa) "آمار حُکم" else "Persian Hokm Stats",
                    contentScale = ContentScale.Crop,
                    placeholderColor = HokmPalette.SapphireCarpetBase,
                    targetWidthDp = 46.dp,
                    targetHeightDp = 46.dp,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.3.dp, BurnishedGoldBright, RoundedCornerShape(12.dp)),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isFa) "آمار و تاریخچه حُکم" else "Persian Hokm Stats & History",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isFa) {
                            "${hokmStats.rankTitleFa} · ${strings.digits(hokmStats.matchesPlayed)} مسابقه ثبت‌شده"
                        } else {
                            "${hokmStats.rankTitleEn} · ${hokmStats.matchesPlayed} Matches Recorded"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = HokmPalette.HakemCrownGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = if (isFa) "مشاهده آمار حکم" else "Open Hokm Stats",
                    tint = BurnishedGoldBright,
                    modifier = Modifier.size(24.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HokmTeaserStatPill(
                    label = if (isFa) "برد" else "Win %",
                    value = "${strings.digits(hokmStats.matchWinRatePercent)}%",
                    accent = HokmPalette.PartnerTeal,
                    modifier = Modifier.weight(1f),
                )
                HokmTeaserStatPill(
                    label = if (isFa) "کُت" else "Kot",
                    value = strings.digits(hokmStats.kotCount),
                    accent = HokmPalette.KotAmberAccent,
                    modifier = Modifier.weight(1f),
                )
                HokmTeaserStatPill(
                    label = if (isFa) "حاکم کُتی" else "H. Koti",
                    value = strings.digits(hokmStats.hakemKotiCount),
                    accent = HokmPalette.HakemKotiCrimsonAccent,
                    modifier = Modifier.weight(1f),
                )
                HokmTeaserStatPill(
                    label = if (isFa) "بام" else "Baam",
                    value = strings.digits(hokmStats.baamCount),
                    accent = HokmPalette.BaamRoyalAccent,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HokmTeaserStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = HokmPalette.HudPillDark,
        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.5f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = IvoryCardSurface.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Black,
                    fontFeatureSettings = "tnum",
                ),
                color = accent,
            )
        }
    }
}

@Composable
private fun CloudMatchHistoryRow(rec: MatchRecord) {
    val strings = LocalAppStrings.current
    val game = remember(rec.gameId) { GameCatalog.gameById(rec.gameId) ?: GameCatalog.defaultGame() }
    val isWinner = rec.rank == 1
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isWinner) BurnishedGold else MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            com.example.core.ui.AsyncDrawableImage(
                resId = game.iconRes,
                contentDescription = game.title(strings.isPersian),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, BurnishedGold, RoundedCornerShape(10.dp)),
                targetWidthDp = 42.dp,
                targetHeightDp = 42.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${game.title(strings.isPersian)} · #${strings.digits(rec.rank)}/${strings.digits(rec.playerCount)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${strings.winnerLabel}: ${rec.winnerName} · ${rec.mode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isWinner) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ImperialJade.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, ImperialJade),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = ImperialJade,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (strings.isPersian) "برد" else "WIN",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ImperialJade,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileAvatarStudioBottomSheet(
    currentName: String,
    currentAvatarId: Int,
    onSave: (name: String, avatarId: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    var nameInput by remember(currentName) { mutableStateOf(currentName) }
    var selectedAvatar by remember(currentAvatarId) { mutableIntStateOf(currentAvatarId.coerceIn(0, 29)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("profile_avatar_picker_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (strings.isPersian) "استودیو آواتار پیکسلی" else "Pixel-Art Avatar Studio",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            )
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it.take(24) },
                label = { Text(if (strings.isPersian) "نام نمایشی" else "Display Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_name_edit_input"),
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp),
                contentPadding = PaddingValues(4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(PixelAvatarCatalog.all, key = { it.id }) { spec ->
                    val isSelected = spec.id == selectedAvatar
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) BurnishedGoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable {
                                haptics.cardTap()
                                selectedAvatar = spec.id
                            }
                            .testTag("profile_avatar_option_${spec.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        PixelAvatarImage(
                            avatarId = spec.id,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(ImperialJade),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = IvoryCardSurface,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                    }
                }
            }
            Button(
                onClick = {
                    haptics.milestoneConfirm()
                    onSave(nameInput, selectedAvatar)
                },
                colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_save_avatar_btn"),
            ) {
                Text(
                    text = if (strings.isPersian) "ذخیره پروفایل" else "Save Profile",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
