package com.example.core.missions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.HubPalette
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.LiveBeaconDot
import com.example.core.ui.PressableTabletopCard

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
