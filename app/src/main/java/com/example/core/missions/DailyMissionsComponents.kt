package com.example.core.missions

import com.example.core.theme.HubPalette
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.core.ui.GuildEdgeToEdgeDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.registry.GameCatalog
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.BurnishedGoldContainer
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LacquerRedDark
import com.example.core.theme.MahoganyInk
import com.example.core.theme.ParchmentSurface
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.LiveBeaconDot
import com.example.core.ui.PressableTabletopCard
import kotlinx.coroutines.delay

/**
 * Custom-drawn forged-brass Guild Coin emblem matching the GuildHall vintage aesthetic.
 */
@Composable
fun GuildCoinGlyph(
    size: Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        // Outer coin body with warm metallic gradient
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(BurnishedGoldBright, BurnishedGold, HubPalette.Amber_FF8C620E),
                center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                radius = radius * 1.3f,
            ),
            radius = radius,
            center = center,
        )
        // Engraved inner rim
        drawCircle(
            color = MahoganyInk.copy(alpha = 0.45f),
            radius = radius * 0.74f,
            center = center,
            style = Stroke(width = radius * 0.12f),
        )
        // Traditional square guild mint punch in the center
        val squareHalf = radius * 0.28f
        drawRect(
            color = MahoganyInk.copy(alpha = 0.78f),
            topLeft = Offset(center.x - squareHalf, center.y - squareHalf),
            size = androidx.compose.ui.geometry.Size(squareHalf * 2f, squareHalf * 2f),
        )
        drawRect(
            color = BurnishedGoldBright.copy(alpha = 0.7f),
            topLeft = Offset(center.x - squareHalf, center.y - squareHalf),
            size = androidx.compose.ui.geometry.Size(squareHalf * 2f, squareHalf * 2f),
            style = Stroke(width = radius * 0.08f),
        )
    }
}

/**
 * Compact gilded Guild Coins wallet pill shown in the GuildHall Hero header,
 * aligned to the same 44.dp height & squircle silhouette as the top utility buttons.
 */
@Composable
fun GuildCoinWalletPill(
    coins: Int,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val animatedCoins by animateIntAsState(
        targetValue = coins,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "guild_coins_counter",
    )
    var lastSeenCoins by remember { mutableStateOf(coins) }
    val pulseScale = remember { Animatable(1f) }
    LaunchedEffect(coins) {
        if (coins > lastSeenCoins) {
            pulseScale.animateTo(1.13f, animationSpec = tween(110))
            pulseScale.animateTo(
                1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
        lastSeenCoins = coins
    }

    val containerShape = RoundedCornerShape(14.dp)
    val content: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(HubPalette.Mahogany_FF2D1E1B, HubPalette.Mahogany_FF1A110F)
                    )
                )
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                GuildCoinGlyph(size = 20.dp)
                Text(
                    text = strings.digits(animatedCoins),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = if (strings.isPersian) 0.sp else 0.4.sp,
                    ),
                    color = BurnishedGoldBright,
                )
            }
        }
    }

    val pillModifier = modifier
        .height(48.dp)
        .scale(pulseScale.value)
        .testTag("guild_coin_wallet_pill")

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = containerShape,
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, BurnishedGoldBright.copy(alpha = 0.78f)),
            modifier = pillModifier,
            content = content,
        )
    } else {
        Surface(
            shape = containerShape,
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, BurnishedGoldBright.copy(alpha = 0.78f)),
            modifier = pillModifier,
            content = content,
        )
    }
}

/**
 * Lightweight 1-row Daily Missions summary card for the decluttered Home Hub.
 * Shows live objective completion progress & ready-to-claim highlight, opening the dedicated Missions screen on tap.
 */
@Composable
fun DailyMissionsCompactBanner(
    state: DailyMissionsState,
    isCloudSynced: Boolean,
    onOpenMissionsTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val total = DailyMissionManager.DAILY_MISSION_COUNT
    val claimed = state.claimedCount.coerceAtMost(total)
    val readyCount = state.readyToClaimCount + if (state.canClaimDailyChest) 1 else 0
    val hasActionable = readyCount > 0

    val animatedClaimed by animateIntAsState(
        targetValue = claimed,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "compact_banner_claimed",
    )
    val containerBg by animateColorAsState(
        targetValue = if (hasActionable) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "compact_banner_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (hasActionable) BurnishedGold else MaterialTheme.colorScheme.outline,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "compact_banner_border",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (hasActionable) 1.5.dp else 1.dp,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "compact_banner_border_w",
    )
    val emblemBg by animateColorAsState(
        targetValue = if (hasActionable) LacquerRed else HubPalette.Mahogany_FF34221E,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "compact_banner_emblem_bg",
    )

    PressableTabletopCard(
        onClick = onOpenMissionsTab,
        shape = RoundedCornerShape(18.dp),
        containerColor = MahoganyInk,
        borderBrush = Brush.linearGradient(
            colors = if (hasActionable) {
                listOf(BurnishedGoldBright, LacquerRed, BurnishedGoldBright)
            } else {
                listOf(BurnishedGoldBright.copy(alpha = 0.72f), BurnishedGold.copy(alpha = 0.42f))
            }
        ),
        borderWidth = if (hasActionable) 1.7.dp else 1.2.dp,
        elevation = if (hasActionable) 8.dp else 5.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_daily_missions_compact_banner"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = if (hasActionable) {
                            listOf(HubPalette.Mahogany_FF471815, HubPalette.Mahogany_FF281512, HubPalette.Mahogany_FF1C110F)
                        } else {
                            listOf(HubPalette.Mahogany_FF2A1A17, HubPalette.Mahogany_FF1B110F)
                        }
                    )
                ),
        ) {
            GildedCornerOrnamentCanvas(
                modifier = Modifier.matchParentSize(),
                color = BurnishedGoldBright.copy(alpha = if (hasActionable) 0.62f else 0.34f),
                inset = 7.dp,
                armLength = 9.dp,
                strokeWidth = 1.2.dp,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = emblemBg,
                    border = BorderStroke(1.3.dp, BurnishedGoldBright),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = strings.dailyMissionsTitle,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (hasActionable) {
                            LiveBeaconDot(color = BurnishedGoldBright, size = 7.dp)
                        }
                        Text(
                            text = strings.dailyMissionsTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isCloudSynced) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = strings.missionsCloudSyncedLabel,
                                tint = HubPalette.Teal_FF6CE5BE,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        AnimatedVisibility(
                            visible = hasActionable,
                            enter = fadeIn(tween(220)) + scaleIn(
                                initialScale = 0.82f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            ),
                            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.82f),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = LacquerRed,
                                border = BorderStroke(0.9.dp, BurnishedGoldBright),
                            ) {
                                Text(
                                    text = String.format(strings.missionsReadyBadgeFormat, strings.digits(readyCount)),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = IvoryCardSurface,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    // Smoothly animated 3-pip glowing brass progress bar + count
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AnimatedMilestonePipTrack(
                            totalSegments = total,
                            filledSegments = claimed,
                            readySegments = state.readyToClaimCount,
                            filledColor = HubPalette.Emerald_FF4CD6A5,
                            readyColor = BurnishedGoldBright,
                            trackColor = IvoryCardSurface.copy(alpha = 0.22f),
                            height = 6.dp,
                            spacing = 5.dp,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = String.format(
                                strings.missionsCompletedCountFormat,
                                strings.digits(animatedClaimed),
                                strings.digits(total),
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BurnishedGoldBright,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = BurnishedGold.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.72f)),
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = strings.dailyMissionsTitle,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dedicated Daily Missions Dashboard section on the GuildHall Home Hub.
 * Displays today's 3 randomized challenges, live midnight reset countdown,
 * 1/day shuffle control, coin reward claiming, and the +100 Coin Daily Chest rail.
 */
@Composable
fun DailyMissionsDashboardSection(
    state: DailyMissionsState,
    isCloudSynced: Boolean = false,
    rewardHistoryCount: Int = 0,
    onClaimMission: (String) -> Unit,
    onClaimDailyChest: () -> Unit,
    onShuffleMissions: () -> Unit,
    onOpenGame: (String) -> Unit,
    onOpenRewardHistory: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()

    // Live countdown to local midnight reset (updates once per minute)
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

    val animatedWallet by animateIntAsState(
        targetValue = state.guildCoins,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dashboard_wallet",
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, BurnishedGold),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_missions_dashboard"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Mahogany & Brass Dashboard Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                HubPalette.Mahogany_FF281814,
                                HubPalette.Mahogany_FF421C16,
                                HubPalette.Mahogany_FF281814,
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = LacquerRed,
                                border = BorderStroke(1.2.dp, BurnishedGoldBright),
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = strings.dailyMissionsTitle,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = strings.dailyMissionsTitle,
                                    style = MaterialTheme.typography.titleLarge,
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
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = resetText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IvoryCardSurface.copy(alpha = 0.82f),
                                    )
                                }
                            }
                        }

                        // 1/day Shuffle Button (re-rolls unclaimed missions)
                        Surface(
                            onClick = {
                                if (state.canRerollToday) {
                                    haptics.cardTap()
                                    onShuffleMissions()
                                }
                            },
                            enabled = state.canRerollToday,
                            shape = RoundedCornerShape(10.dp),
                            color = if (state.canRerollToday) {
                                BurnishedGold.copy(alpha = 0.22f)
                            } else {
                                Color.White.copy(alpha = 0.08f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (state.canRerollToday) BurnishedGoldBright else Color.White.copy(alpha = 0.2f),
                            ),
                            modifier = Modifier.testTag("daily_missions_shuffle_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = strings.shuffleMissionsButton,
                                    tint = if (state.canRerollToday) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.45f),
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (state.canRerollToday) strings.shuffleMissionsButton else strings.shuffleUsedLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (state.canRerollToday) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.5f),
                                )
                            }
                        }
                    }

                    // Purse balance + Cloud Sync pill + Rewards Ledger + Daily Streak badges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            GuildCoinGlyph(size = 17.dp)
                            Text(
                                text = "${strings.guildCoinsLabel}: ${strings.digits(animatedWallet)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = BurnishedGoldBright,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // Cloud Sync status badge
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isCloudSynced) {
                                    ImperialJade.copy(alpha = 0.35f)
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
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isCloudSynced) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                        contentDescription = null,
                                        tint = if (isCloudSynced) HubPalette.Emerald_FF7AF0C5 else IvoryCardSurface.copy(alpha = 0.72f),
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = if (isCloudSynced) strings.missionsCloudSyncedLabel else strings.missionsLocalOnlyLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = if (isCloudSynced) HubPalette.Emerald_FFBFFAE4 else IvoryCardSurface.copy(alpha = 0.78f),
                                    )
                                }
                            }

                            // Cloud Rewards Ledger trigger
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    onOpenRewardHistory()
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = BurnishedGold.copy(alpha = 0.20f),
                                border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.7f)),
                                modifier = Modifier.testTag("missions_reward_history_btn"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = strings.rewardHistoryButton,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = if (rewardHistoryCount > 0) {
                                            "${strings.rewardHistoryButton} (${strings.digits(rewardHistoryCount)})"
                                        } else {
                                            strings.rewardHistoryButton
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = BurnishedGoldBright,
                                    )
                                }
                            }

                            if (state.streakDays > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = LacquerRed.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.7f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = BurnishedGoldBright,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = String.format(strings.dailyStreakFormat, strings.digits(state.streakDays)),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = IvoryCardSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Daily Chest Bonus Rail + 3 Mission Cards
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DailyChestBonusBanner(
                    state = state,
                    onClaimChest = {
                        haptics.milestoneConfirm()
                        onClaimDailyChest()
                    },
                )

                state.missions.forEach { entry ->
                    val template = DailyMissionCatalog.byId(entry.templateId)
                    if (template != null) {
                        DailyMissionCardRow(
                            template = template,
                            entry = entry,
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
        }
    }
}

@Composable
private fun DailyChestBonusBanner(
    state: DailyMissionsState,
    onClaimChest: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val totalMissions = DailyMissionManager.DAILY_MISSION_COUNT
    val claimedCount = state.claimedCount.coerceAtMost(totalMissions)

    val animatedClaimedCount by animateIntAsState(
        targetValue = claimedCount,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "dashboard_chest_claimed",
    )
    val containerBg by animateColorAsState(
        targetValue = when {
            state.canClaimDailyChest -> MaterialTheme.colorScheme.tertiaryContainer
            state.dailyBonusClaimed -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "dashboard_chest_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            state.canClaimDailyChest -> BurnishedGold
            state.dailyBonusClaimed -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.outline
        },
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "dashboard_chest_border",
    )
    val iconCircleBg by animateColorAsState(
        targetValue = if (state.dailyBonusClaimed) ImperialJade else BurnishedGold.copy(alpha = 0.22f),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "dashboard_chest_icon_bg",
    )
    val iconCircleBorder by animateColorAsState(
        targetValue = if (state.dailyBonusClaimed) ImperialJade else BurnishedGold,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "dashboard_chest_icon_border",
    )
    val iconTint by animateColorAsState(
        targetValue = if (state.dailyBonusClaimed) IvoryCardSurface else MaterialTheme.colorScheme.primary,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "dashboard_chest_icon_tint",
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerBg,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_chest_bonus_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = iconCircleBg,
                border = BorderStroke(1.dp, iconCircleBorder),
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (state.dailyBonusClaimed) Icons.Default.CheckCircle else Icons.Default.CardGiftcard,
                        contentDescription = strings.dailyChestTitle,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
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
                // Smoothly Animated 3-Pip Milestone Track
                AnimatedMilestonePipTrack(
                    totalSegments = totalMissions,
                    filledSegments = claimedCount,
                    readySegments = state.readyToClaimCount,
                    filledColor = MaterialTheme.colorScheme.secondary,
                    readyColor = BurnishedGoldBright,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    height = 6.dp,
                    spacing = 6.dp,
                )
            }

            AnimatedVisibility(
                visible = state.canClaimDailyChest,
                enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.85f) + expandHorizontally(),
                exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.85f) + shrinkHorizontally(),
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

@Composable
private fun DailyMissionCardRow(
    template: DailyMissionTemplate,
    entry: DailyMissionProgress,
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

    val animatedProgressValue by animateIntAsState(
        targetValue = clampedProgress,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "mission_row_progress_${template.id}",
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
        targetValue = if (isReadyToClaim) 1.6.dp else 1.dp,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "mission_row_border_w_${template.id}",
    )
    val cardBorderColor by animateColorAsState(
        targetValue = when {
            isReadyToClaim -> MaterialTheme.colorScheme.secondary
            entry.claimed -> MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.outline
        },
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "mission_row_border_c_${template.id}",
    )
    val cardBg by animateColorAsState(
        targetValue = when {
            isReadyToClaim -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
            entry.claimed -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "mission_row_bg_${template.id}",
    )
    val progressTextColor by animateColorAsState(
        targetValue = if (isComplete) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "mission_row_progress_text_c_${template.id}",
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(cardBorderWidth, cardBorderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_mission_card_${template.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Game Icon Badge (or GuildHall Bundle Crest for cross-game missions)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isCrossGame) MahoganyInk else Color.Transparent)
                        .border(1.4.dp, BurnishedGold, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (game != null) {
                        com.example.core.ui.AsyncDrawableImage(
                            resId = game.iconRes,
                            contentDescription = gameBadgeLabel,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            targetWidthDp = 44.dp,
                            targetHeightDp = 44.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = gameBadgeLabel,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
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
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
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
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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

            // Progress Bar + Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AnimatedMissionProgressBar(
                        targetFraction = rawFraction,
                        isCompleted = isComplete,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        height = 9.dp,
                    )
                    Text(
                        text = progressText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = progressTextColor,
                    )
                }

                AnimatedContent(
                    targetState = when {
                        entry.claimed -> "claimed"
                        isReadyToClaim -> "claim"
                        else -> "play"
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
                    label = "mission_action_state_${template.id}",
                ) { actionState ->
                    when (actionState) {
                        "claim" -> {
                            Button(
                                onClick = onClaim,
                                colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("claim_mission_btn_${template.id}"),
                            ) {
                                GuildCoinGlyph(size = 15.dp)
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = String.format(strings.claimCoinsFormat, strings.digits(template.coinReward)),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryCardSurface,
                                )
                            }
                        }
                        "claimed" -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = strings.missionClaimedLabel,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = strings.missionClaimedLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                        }
                        else -> {
                            OutlinedButton(
                                onClick = onPlayGame,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("play_mission_btn_${template.id}"),
                            ) {
                                Text(
                                    text = strings.playToCompleteLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dialog displaying the player's Firestore-synced immutable Daily Mission Reward Claim ledger
 * across all games in the GuildHall bundle.
 */
@Composable
fun MissionRewardHistoryDialog(
    isCloudSynced: Boolean,
    guildCoins: Int,
    rewards: List<MissionRewardClaimRecord>,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, BurnishedGold),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 620.dp)
                .testTag("mission_reward_history_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(color = MahoganyInk, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            GuildCoinGlyph(size = 28.dp)
                            Column {
                                Text(
                                    text = strings.rewardHistoryTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = IvoryCardSurface,
                                )
                                Text(
                                    text = "${strings.guildCoinsLabel}: ${strings.digits(guildCoins)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BurnishedGoldBright,
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_reward_history_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.closeLabel,
                                tint = IvoryCardSurface,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = strings.rewardHistorySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (!isCloudSynced) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, BurnishedGold),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = strings.rewardSignInHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }

                    if (rewards.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = strings.rewardHistoryEmpty,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    } else {
                        rewards.forEach { rec ->
                            val gameDesc = if (rec.gameId == DailyMissionCatalog.ANY_GAME_ID) {
                                null
                            } else {
                                GameCatalog.gameById(rec.gameId)
                            }
                            val isChest = rec.rewardType == MissionRewardClaimRecord.REWARD_TYPE_CHEST
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isChest) BurnishedGold else MaterialTheme.colorScheme.outline,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isChest) BurnishedGold.copy(alpha = 0.24f) else ImperialJade.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, if (isChest) BurnishedGold else ImperialJade),
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isChest) Icons.Default.CardGiftcard else Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = if (isChest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = rec.missionTitle.ifBlank { strings.dailyMissionsTitle },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${gameDesc?.title(strings.isPersian) ?: strings.allGuildHallGamesLabel} · ${rec.dayKey}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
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
                                            GuildCoinGlyph(size = 14.dp)
                                            Text(
                                                text = "+${strings.digits(rec.coinsAwarded)}",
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

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(44.dp),
                    ) {
                        Text(strings.closeLabel, color = IvoryCardSurface)
                    }
                }
            }
        }
    }
}
