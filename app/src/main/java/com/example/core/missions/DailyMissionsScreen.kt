package com.example.core.missions

import com.example.core.theme.HubPalette
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.firebase.GoogleAuthHelper
import com.example.core.registry.GameCatalog
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

/**
 * Full-screen Daily Missions tab in GuildHall's bottom navigation.
 * Fetches & syncs missions from Cloud Firestore when signed in (with seamless local offline support),
 * highlights each objective with both an animated circular progress ring and a linear progress bar,
 * tracks the +100 Coin Daily Chest milestone, and displays the inline Cloud Reward Ledger.
 */
@Composable
fun DailyMissionsTabScreen(
    state: DailyMissionsState,
    isCloudSynced: Boolean,
    isCloudLoading: Boolean,
    cloudError: String?,
    rewardHistory: List<MissionRewardClaimRecord>,
    dailyCoinStatus: DailyCoinStreakStatus = DailyCoinStreakStatus(),
    isClaimingDailyCoin: Boolean = false,
    dailyCoinError: String? = null,
    onClaimDailyFreeCoins: () -> Unit = {},
    onSignedIn: (String) -> Unit,
    onRefreshFromCloud: () -> Unit,
    onClaimMission: (String) -> Unit,
    onClaimDailyChest: () -> Unit,
    onShuffleMissions: () -> Unit,
    onOpenGame: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull()) }
    var isAuthLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    // Keep auth snapshot synced reactively across sign-in, sign-out, or token revocation
    DisposableEffect(Unit) {
        val auth = runCatching { Firebase.auth }.getOrNull()
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        runCatching { auth?.addAuthStateListener(listener) }
        onDispose {
            runCatching { auth?.removeAuthStateListener(listener) }
        }
    }

    LaunchedEffect(isCloudSynced) {
        currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
    }

    // Live countdown to local midnight reset
    var resetTime by remember { mutableStateOf(DailyMissionManager.timeUntilReset()) }
    LaunchedEffect(Unit) {
        while (true) {
            resetTime = DailyMissionManager.timeUntilReset()
            delay(60_000L)
        }
    }

    val resetText = String.format(
        strings.resetsInFormat,
        strings.digits(resetTime.first),
        strings.digits(resetTime.second),
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("daily_missions_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Gilded Mahogany & Brass Screen Header
            DailyMissionsHeroHeader(
                guildCoins = state.guildCoins,
                streakDays = state.effectiveStreakDays(),
                resetText = resetText,
                isCloudSynced = isCloudSynced,
                isCloudLoading = isCloudLoading,
                isSignedIn = currentUser != null,
                onRefreshFromCloud = {
                    haptics.cardTap()
                    onRefreshFromCloud()
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val triggerGoogleSignIn: () -> Unit = {
                    haptics.cardTap()
                    isAuthLoading = true
                    authError = null
                    GoogleAuthHelper.onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = {
                            val user = runCatching { Firebase.auth.currentUser }.getOrNull()
                            currentUser = user
                            isAuthLoading = false
                            if (user != null) {
                                onSignedIn(user.uid)
                            }
                        },
                        onAuthError = { msg ->
                            authError = msg
                            isAuthLoading = false
                        },
                        onAuthCancelled = {
                            isAuthLoading = false
                        },
                    )
                }

                // 2. Auth-Gated Cloud Sync Sign-In Banner (when signed out)
                AnimatedVisibility(visible = currentUser == null) {
                    MissionsCloudSignInCard(
                        isLoading = isAuthLoading,
                        authError = authError,
                        onSignInClick = triggerGoogleSignIn,
                    )
                }

                // 2b. 7-Day Escalating UTC Daily Free Coin Vault Card
                DailyFreeCoinCard(
                    status = dailyCoinStatus,
                    isSignedIn = currentUser != null,
                    isClaiming = isClaimingDailyCoin,
                    errorMessage = dailyCoinError,
                    onClaimClick = onClaimDailyFreeCoins,
                    onSignInClick = triggerGoogleSignIn,
                )

                // Friendly Cloud Sync error banner if Firestore returned an error
                if (!cloudError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = cloudError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        )
                    }
                }

                // 3. Daily Chest Bonus Milestone Card
                DailyChestMilestoneCard(
                    state = state,
                    isSignedIn = currentUser != null,
                    onClaimChest = {
                        haptics.milestoneConfirm()
                        onClaimDailyChest()
                    },
                )

                // 4. Today's Objectives Section Header + 1/day Shuffle Control
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = strings.missionsTodaySectionTitle,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (strings.isPersian) 0.sp else 1.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        val animatedClaimedBadge by animateIntAsState(
                            targetValue = state.claimedCount,
                            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                            label = "missions_header_claimed_count",
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(0.9.dp, BurnishedGold.copy(alpha = 0.65f)),
                        ) {
                            Text(
                                text = String.format(
                                    strings.missionsCompletedCountFormat,
                                    strings.digits(animatedClaimedBadge),
                                    strings.digits(DailyMissionManager.DAILY_MISSION_COUNT),
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    // 1/day Shuffle Button (Google Sign-In required)
                    val shuffleEnabled = state.canRerollToday && currentUser != null
                    Surface(
                        onClick = {
                            if (shuffleEnabled) {
                                haptics.cardTap()
                                onShuffleMissions()
                            }
                        },
                        enabled = shuffleEnabled,
                        shape = RoundedCornerShape(10.dp),
                        color = if (shuffleEnabled) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (shuffleEnabled) BurnishedGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier.testTag("daily_missions_shuffle_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = strings.shuffleMissionsButton,
                                tint = if (state.canRerollToday) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                },
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (state.canRerollToday) strings.shuffleMissionsButton else strings.shuffleUsedLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (state.canRerollToday) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                },
                            )
                        }
                    }
                }

                // 5. Objective Cards with Smoothly Animated Circular Ring + Linear Progress Indicators
                state.missions.forEachIndexed { index, entry ->
                    AnimatedContent(
                        targetState = entry.templateId,
                        transitionSpec = {
                            (fadeIn(tween(280, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 5 }) togetherWith
                                (fadeOut(tween(180)) +
                                    slideOutVertically(tween(180)) { -it / 6 })
                        },
                        label = "mission_slot_$index",
                    ) { animatedTemplateId ->
                        val liveEntry = state.missions.firstOrNull { it.templateId == animatedTemplateId } ?: entry
                        val template = DailyMissionCatalog.byId(animatedTemplateId)
                        if (template != null) {
                            MissionObjectiveCard(
                                template = template,
                                entry = liveEntry,
                                isSignedIn = currentUser != null,
                                onClaim = {
                                    haptics.tradeAccepted()
                                    onClaimMission(template.id)
                                },
                                onPlayGame = {
                                    haptics.cardTap()
                                    val targetGameId = if (template.gameId == DailyMissionCatalog.ANY_GAME_ID) {
                                        GameCatalog.defaultGame().gameId
                                    } else {
                                        template.gameId
                                    }
                                    onOpenGame(targetGameId)
                                },
                            )
                        }
                    }
                }

                // 6. Inline Cloud Reward Ledger
                CloudRewardLedgerSection(
                    isCloudSynced = isCloudSynced,
                    rewards = rewardHistory,
                )

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DailyMissionsHeroHeader(
    guildCoins: Int,
    streakDays: Int,
    resetText: String,
    isCloudSynced: Boolean,
    isCloudLoading: Boolean,
    isSignedIn: Boolean,
    onRefreshFromCloud: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            HubPalette.Mahogany_FF1D1412,
                            HubPalette.Mahogany_FF331815,
                            HubPalette.Mahogany_FF471C17,
                        )
                    )
                )
                .statusBarsPadding(),
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawLine(
                    color = BurnishedGoldBright.copy(alpha = 0.25f),
                    start = Offset(0f, size.height - 2.dp.toPx()),
                    end = Offset(size.width, size.height - 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                )
                drawCircle(
                    color = BurnishedGoldBright.copy(alpha = 0.08f),
                    radius = size.width * 0.36f,
                    center = Offset(size.width * 0.88f, size.height * 0.22f),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = LacquerRed,
                            border = BorderStroke(1.5.dp, BurnishedGoldBright),
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = strings.dailyMissionsTitle,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(23.dp),
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.dailyMissionsTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                color = IvoryCardSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = BurnishedGoldBright.copy(alpha = 0.85f),
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = resetText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IvoryCardSurface.copy(alpha = 0.84f),
                                )
                            }
                        }
                    }

                    GuildCoinWalletPill(coins = guildCoins)
                }

                // Bottom Status Row: Cloud Sync Pill + Streak Pill + Manual Sync Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isCloudSynced) {
                                ImperialJade.copy(alpha = 0.36f)
                            } else {
                                Color.White.copy(alpha = 0.10f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isCloudSynced) HubPalette.Teal_FF4CD6A8 else Color.White.copy(alpha = 0.25f),
                            ),
                            modifier = Modifier.testTag("missions_cloud_sync_badge"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = if (isCloudSynced) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = if (isCloudSynced) HubPalette.Emerald_FF7AF0C5 else IvoryCardSurface.copy(alpha = 0.78f),
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = when {
                                        isCloudLoading -> strings.missionsRefreshingLabel
                                        isCloudSynced -> strings.missionsCloudSyncedLabel
                                        else -> strings.missionsLocalOnlyLabel
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = if (isCloudSynced) HubPalette.Emerald_FFBFFAE4 else IvoryCardSurface.copy(alpha = 0.82f),
                                )
                            }
                        }

                        if (streakDays > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = LacquerRed.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.75f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = String.format(strings.dailyStreakFormat, strings.digits(streakDays)),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = IvoryCardSurface,
                                    )
                                }
                            }
                        }
                    }

                    if (isSignedIn) {
                        Surface(
                            onClick = onRefreshFromCloud,
                            enabled = !isCloudLoading,
                            shape = RoundedCornerShape(10.dp),
                            color = HubPalette.Mahogany_FF2B1C19,
                            border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.65f)),
                            modifier = Modifier.testTag("missions_sync_now_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = strings.missionsRefreshButton,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = strings.missionsRefreshButton,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryCardSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isCloudLoading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = BurnishedGoldBright,
                trackColor = MahoganyInk,
            )
        }
    }
}

@Composable
private fun MissionsCloudSignInCard(
    isLoading: Boolean,
    authError: String?,
    onSignInClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.3.dp, BurnishedGold),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("missions_cloud_signin_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, BurnishedGold),
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = strings.missionsSyncBannerTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = strings.missionsSyncBannerBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!authError.isNullOrBlank()) {
                Text(
                    text = authError,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = onSignInClick,
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("missions_google_signin_btn"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = IvoryCardSurface,
                    )
                } else {
                    Text(
                        text = strings.signInWithGoogle,
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryCardSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyChestMilestoneCard(
    state: DailyMissionsState,
    isSignedIn: Boolean,
    onClaimChest: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val totalMissions = DailyMissionManager.DAILY_MISSION_COUNT
    val claimedCount = state.claimedCount.coerceAtMost(totalMissions)

    val animatedClaimedCount by animateIntAsState(
        targetValue = claimedCount,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "chest_claimed_count",
    )

    val containerBg by animateColorAsState(
        targetValue = when {
            state.canClaimDailyChest -> MaterialTheme.colorScheme.tertiaryContainer
            state.dailyBonusClaimed -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "chest_container_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            state.canClaimDailyChest -> BurnishedGold
            state.dailyBonusClaimed -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.outline
        },
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "chest_border_color",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (state.canClaimDailyChest) 1.6.dp else 1.2.dp,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "chest_border_width",
    )
    val iconCircleBg by animateColorAsState(
        targetValue = if (state.dailyBonusClaimed) ImperialJade else BurnishedGold.copy(alpha = 0.22f),
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "chest_icon_bg",
    )
    val iconCircleBorder by animateColorAsState(
        targetValue = if (state.dailyBonusClaimed) ImperialJade else BurnishedGold,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "chest_icon_border",
    )
    val iconTint by animateColorAsState(
        targetValue = if (state.dailyBonusClaimed) IvoryCardSurface else MaterialTheme.colorScheme.primary,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "chest_icon_tint",
    )

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerBg),
        border = BorderStroke(borderWidth, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_chest_bonus_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = iconCircleBg,
                border = BorderStroke(1.2.dp, iconCircleBorder),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = state.dailyBonusClaimed,
                        transitionSpec = {
                            (fadeIn(tween(240)) + scaleIn(
                                initialScale = 0.6f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            )) togetherWith (fadeOut(tween(160)) + scaleOut(targetScale = 0.7f))
                        },
                        label = "chest_icon_morph",
                    ) { claimed ->
                        Icon(
                            imageVector = if (claimed) Icons.Default.CheckCircle else Icons.Default.CardGiftcard,
                            contentDescription = strings.dailyChestTitle,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (state.dailyBonusClaimed) strings.dailyChestClaimedLabel else strings.dailyChestTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = String.format(
                        strings.dailyChestProgressFormat,
                        strings.digits(animatedClaimedCount),
                        strings.digits(totalMissions),
                        strings.digits(DailyMissionManager.DAILY_CHEST_BONUS_COINS),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AnimatedMilestonePipTrack(
                    totalSegments = totalMissions,
                    filledSegments = claimedCount,
                    readySegments = state.readyToClaimCount,
                    filledColor = MaterialTheme.colorScheme.secondary,
                    readyColor = BurnishedGoldBright,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                    height = 7.dp,
                    spacing = 6.dp,
                )
            }

            AnimatedVisibility(
                visible = state.canClaimDailyChest && isSignedIn,
                enter = fadeIn(tween(240)) + scaleIn(
                    initialScale = 0.85f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ) + expandHorizontally(),
                exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.85f) + shrinkHorizontally(),
            ) {
                Button(
                    onClick = onClaimChest,
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("claim_daily_chest_btn"),
                ) {
                    GuildCoinGlyph(size = 16.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = String.format(
                            strings.claimCoinsFormat,
                            strings.digits(DailyMissionManager.DAILY_CHEST_BONUS_COINS),
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                    )
                }
            }
        }
    }
}

/**
 * Rich objective card combining an animated Circular Progress Ring, an animated Linear Progress Bar,
 * game emblem badge, difficulty tier, coin reward badge, and Play / Claim / Claimed CTA.
 */
@Composable
private fun MissionObjectiveCard(
    template: DailyMissionTemplate,
    entry: DailyMissionProgress,
    isSignedIn: Boolean,
    onClaim: () -> Unit,
    onPlayGame: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val isCrossGame = template.gameId == DailyMissionCatalog.ANY_GAME_ID
    val game = remember(template.gameId) {
        if (isCrossGame) null else GameCatalog.gameById(template.gameId) ?: GameCatalog.defaultGame()
    }
    val gameBadgeLabel = if (isCrossGame) {
        strings.allGuildHallGamesLabel
    } else {
        game?.title(strings.isPersian) ?: strings.allGuildHallGamesLabel
    }

    val clampedProgress = entry.progress.coerceIn(0, template.target)
    val isComplete = clampedProgress >= template.target
    val isReadyToClaim = isComplete && !entry.claimed
    val rawFraction = (clampedProgress.toFloat() / template.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val percentInt = (rawFraction * 100f).toInt().coerceIn(0, 100)

    val animatedProgressValue by animateIntAsState(
        targetValue = clampedProgress,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "mission_progress_value_${template.id}",
    )
    val animatedPercentInt by animateIntAsState(
        targetValue = percentInt,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "mission_percent_value_${template.id}",
    )

    val (diffLabel, diffColor) = when (template.difficulty) {
        MissionDifficulty.EASY -> strings.difficultyEasy to MaterialTheme.colorScheme.secondary
        MissionDifficulty.MEDIUM -> strings.difficultyMedium to MaterialTheme.colorScheme.tertiary
        MissionDifficulty.EPIC -> strings.difficultyEpic to MaterialTheme.colorScheme.primary
    }

    val progressText = if (template.isCurrencyTarget) {
        "${strings.formatShortUsd(animatedProgressValue)} / ${strings.formatShortUsd(template.target)}"
    } else {
        "${strings.digits(animatedProgressValue)} / ${strings.digits(template.target)}"
    }

    val cardBorderWidth by animateDpAsState(
        targetValue = when {
            isReadyToClaim -> 1.8.dp
            entry.claimed -> 1.dp
            else -> 1.2.dp
        },
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "mission_card_border_w_${template.id}",
    )
    val cardBorderColor by animateColorAsState(
        targetValue = when {
            isReadyToClaim -> MaterialTheme.colorScheme.secondary
            entry.claimed -> MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.outline
        },
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "mission_card_border_c_${template.id}",
    )
    val cardBg by animateColorAsState(
        targetValue = when {
            isReadyToClaim -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.11f)
            entry.claimed -> MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "mission_card_bg_${template.id}",
    )
    val cardElevation by animateDpAsState(
        targetValue = if (isReadyToClaim) 4.dp else 2.dp,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "mission_card_elev_${template.id}",
    )
    val progressTextColor by animateColorAsState(
        targetValue = if (isComplete) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "mission_progress_text_c_${template.id}",
    )

    val ringActiveColor = when {
        isComplete || entry.claimed -> MaterialTheme.colorScheme.secondary
        else -> BurnishedGold
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(cardBorderWidth, cardBorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = cardElevation),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_mission_card_${template.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Row: Smoothly Animated Circular Radial Progress Ring + Title/Description + Reward Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AnimatedMissionCircularRing(
                    targetFraction = rawFraction,
                    isCompleted = isComplete || entry.claimed,
                    activeColor = ringActiveColor,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    size = 54.dp,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // Tiny Game Emblem Thumbnail
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (isCrossGame) MahoganyInk else Color.Transparent)
                                .border(0.8.dp, BurnishedGold, RoundedCornerShape(5.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (game != null) {
                                com.example.core.ui.AsyncDrawableImage(
                                    resId = game.iconRes,
                                    contentDescription = gameBadgeLabel,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                    targetWidthDp = 18.dp,
                                    targetHeightDp = 18.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.SportsEsports,
                                    contentDescription = gameBadgeLabel,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = diffColor.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, diffColor.copy(alpha = 0.55f)),
                        ) {
                            Text(
                                text = diffLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = diffColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }

                        Text(
                            text = gameBadgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = template.title(strings.isPersian),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = template.description(strings.isPersian),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Coin Reward Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, BurnishedGold),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        GuildCoinGlyph(size = 15.dp)
                        Text(
                            text = "+${strings.digits(template.coinReward)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }

            // Bottom Row: Linear Progress Bar + Numeric Counter + 48dp Action Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = progressText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = progressTextColor,
                        )
                        Text(
                            text = "${strings.digits(animatedPercentInt)}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Smoothly animated linear progress bar with gradient morph & shimmer sweep
                    AnimatedMissionProgressBar(
                        targetFraction = rawFraction,
                        isCompleted = isComplete,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        height = 9.dp,
                    )
                }

                AnimatedContent(
                    targetState = when {
                        entry.claimed -> 2
                        isReadyToClaim -> 1
                        else -> 0
                    },
                    transitionSpec = {
                        (fadeIn(tween(220)) + scaleIn(
                            initialScale = 0.88f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        )) togetherWith (fadeOut(tween(160)) + scaleOut(targetScale = 0.88f))
                    },
                    label = "mission_cta_${template.id}",
                ) { stateCode ->
                    when (stateCode) {
                        2 -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = strings.missionClaimedLabel,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Text(
                                        text = strings.missionClaimedLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                        }

                        1 -> {
                            Button(
                                onClick = onClaim,
                                enabled = isSignedIn,
                                colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("claim_mission_btn_${template.id}"),
                            ) {
                                GuildCoinGlyph(size = 15.dp)
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isSignedIn) {
                                        String.format(strings.claimCoinsFormat, strings.digits(template.coinReward))
                                    } else {
                                        if (strings.isPersian) "ورود لازم است" else "Sign In"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = IvoryCardSurface,
                                )
                            }
                        }

                        else -> {
                            OutlinedButton(
                                onClick = onPlayGame,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.1.dp, BurnishedGold),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("play_mission_btn_${template.id}"),
                            ) {
                                Text(
                                    text = strings.playToCompleteLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudRewardLedgerSection(
    isCloudSynced: Boolean,
    rewards: List<MissionRewardClaimRecord>,
) {
    val strings = LocalAppStrings.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("missions_inline_reward_ledger"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp),
                    )
                    Column {
                        Text(
                            text = strings.rewardHistoryTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.rewardHistorySubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            if (rewards.isEmpty()) {
                Text(
                    text = if (isCloudSynced) strings.rewardHistoryEmpty else strings.rewardSignInHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            } else {
                rewards.take(12).forEach { record ->
                    val gameLabel = if (record.gameId == DailyMissionCatalog.ANY_GAME_ID) {
                        strings.allGuildHallGamesLabel
                    } else {
                        GameCatalog.gameById(record.gameId)?.title(strings.isPersian)
                            ?: strings.allGuildHallGamesLabel
                    }
                    val isChest = record.rewardType == MissionRewardClaimRecord.REWARD_TYPE_CHEST
                    val isDailyFree = record.rewardType == MissionRewardClaimRecord.REWARD_TYPE_DAILY_FREE
                    val localizedTitle = when {
                        isChest -> strings.dailyChestTitle
                        isDailyFree -> if (strings.isPersian) "سکه رایگان روزانه" else "Daily Free Coins (UTC)"
                        else -> DailyMissionCatalog.byId(record.templateId)?.title(strings.isPersian)
                            ?: record.missionTitle.ifBlank { strings.dailyMissionsTitle }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isChest) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isChest) Icons.Default.CardGiftcard else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isChest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = localizedTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$gameLabel · ${record.dayKey}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(0.9.dp, BurnishedGold),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                GuildCoinGlyph(size = 13.dp)
                                Text(
                                    text = "+${strings.digits(record.coinsAwarded)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
