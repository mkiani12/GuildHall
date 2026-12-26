package com.example.core.missions

import com.example.core.theme.HubPalette
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.GuildEdgeToEdgeDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import kotlinx.coroutines.delay

/**
 * Prominent Daily Streak badge displayed on the GuildHall Home Hub.
 * Tracks consecutive calendar days with at least one completed mission and adapts its
 * gilded ember styling across Active Today, Keep Alive (at-risk), and Start Streak states.
 */
@Composable
fun DailyStreakHubBadge(
    state: DailyMissionsState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val todayKey = DailyMissionManager.todayKey()
    val streakDays = state.effectiveStreakDays(todayKey)
    val isActiveToday = state.isStreakActiveToday(todayKey)
    val isAtRisk = state.isStreakAtRiskToday(todayKey)

    // Subtle ember breath animation when streak is active or awaiting today's mission
    val infiniteTransition = rememberInfiniteTransition(label = "hub_streak_flame")
    val flameScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = if (streakDays > 0) 1.09f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "flame_pulse",
    )

    // Spring bounce whenever streak increments
    var lastStreak by remember { mutableIntStateOf(streakDays) }
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(streakDays) {
        if (streakDays > lastStreak) {
            popScale.animateTo(1.14f, animationSpec = tween(120))
            popScale.animateTo(
                1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
        lastStreak = streakDays
    }

    val backgroundBrush = when {
        isActiveToday -> Brush.verticalGradient(
            colors = listOf(HubPalette.Crimson_FF7B2118, HubPalette.Mahogany_FF47130E)
        )
        isAtRisk -> Brush.verticalGradient(
            colors = listOf(HubPalette.Amber_FF4C2E14, HubPalette.Amber_FF2B190B)
        )
        else -> Brush.verticalGradient(
            colors = listOf(HubPalette.Mahogany_FF2D1E1B, HubPalette.Mahogany_FF1A110F)
        )
    }

    val borderColor = when {
        isActiveToday -> BurnishedGoldBright
        isAtRisk -> BurnishedGold.copy(alpha = 0.85f)
        else -> BurnishedGold.copy(alpha = 0.45f)
    }

    val flameTint = when {
        isActiveToday -> HubPalette.Amber_FFFFB830
        isAtRisk -> BurnishedGoldBright
        else -> IvoryCardSurface.copy(alpha = 0.58f)
    }

    val statusText = when {
        isActiveToday -> strings.streakSecuredTodayLabel
        isAtRisk -> strings.streakKeepAliveTodayLabel
        else -> strings.streakStartTodayLabel
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(if (isActiveToday) 1.4.dp else 1.2.dp, borderColor),
        modifier = modifier
            .height(48.dp)
            .scale(popScale.value)
            .testTag("hub_daily_streak_badge"),
    ) {
        Row(
            modifier = Modifier
                .background(backgroundBrush)
                .padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.LocalFireDepartment,
                    contentDescription = strings.dailyStreakTitle,
                    tint = flameTint,
                    modifier = Modifier
                        .size(23.dp)
                        .scale(flameScale),
                )
                if (isActiveToday) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(9.dp)
                            .background(HubPalette.Teal_FF4CD6A8, CircleShape),
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = String.format(strings.streakBadgeShortFormat, strings.digits(streakDays)),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 16.sp,
                    ),
                    color = if (streakDays > 0) BurnishedGoldBright else IvoryCardSurface,
                    maxLines = 1,
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (isActiveToday) HubPalette.Emerald_FF9DF8D6 else IvoryCardSurface.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Rich Daily Streak breakdown dialog opened by tapping the Hub Daily Streak badge.
 * Shows consecutive-day count, active/at-risk status, midnight reset countdown,
 * a visual 7-day flame track, and a direct CTA to open Daily Missions.
 */
@Composable
fun DailyStreakDetailsDialog(
    state: DailyMissionsState,
    onOpenMissions: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val todayKey = DailyMissionManager.todayKey()
    val streakDays = state.effectiveStreakDays(todayKey)
    val isActiveToday = state.isStreakActiveToday(todayKey)
    val isAtRisk = state.isStreakAtRiskToday(todayKey)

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

    // Number of filled medallions on the 7-day cycle bar (1..7 when streak > 0)
    val litDaysInCycle = if (streakDays <= 0) 0 else ((streakDays - 1) % 7) + 1

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.8.dp, BurnishedGold),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .testTag("daily_streak_details_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header row with close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.dailyStreakTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onDismiss()
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.closeLabel,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Central Ember Medallion + Count
                Surface(
                    shape = CircleShape,
                    color = if (isActiveToday) LacquerRed else MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(2.2.dp, BurnishedGoldBright),
                    modifier = Modifier.size(82.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = strings.dailyStreakTitle,
                            tint = if (isActiveToday) HubPalette.Amber_FFFFB830 else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = String.format(strings.dailyStreakFormat, strings.digits(streakDays)),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isActiveToday) {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isActiveToday) MaterialTheme.colorScheme.secondary else BurnishedGold,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (isActiveToday) Icons.Default.CheckCircle else Icons.Default.Schedule,
                                contentDescription = null,
                                tint = if (isActiveToday) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (isActiveToday) strings.streakSecuredTodayLabel else resetText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isActiveToday) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }

                    Text(
                        text = when {
                            isActiveToday -> strings.streakSecuredBody
                            isAtRisk -> String.format(strings.streakAtRiskBodyFormat, strings.digits(streakDays + 1))
                            else -> strings.streakStartBody
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                // 7-Day Flame Track
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = strings.streakWeekTrackLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.9.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            for (dayIdx in 1..7) {
                                val lit = dayIdx <= litDaysInCycle
                                val isNextTarget = !isActiveToday && dayIdx == (litDaysInCycle % 7) + 1
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = when {
                                            lit -> LacquerRed
                                            isNextTarget -> MaterialTheme.colorScheme.tertiaryContainer
                                            else -> MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            width = if (lit || isNextTarget) 1.4.dp else 1.dp,
                                            color = when {
                                                lit -> BurnishedGoldBright
                                                isNextTarget -> BurnishedGold
                                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                            },
                                        ),
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (lit) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = BurnishedGoldBright,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.LocalFireDepartment,
                                                    contentDescription = null,
                                                    tint = if (isNextTarget) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                                    },
                                                    modifier = Modifier.size(15.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = strings.digits(dayIdx),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = if (lit) FontWeight.ExtraBold else FontWeight.Medium,
                                        ),
                                        color = if (lit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Direct CTA to Daily Missions Tab
                Button(
                    onClick = {
                        haptics.cardTap()
                        onOpenMissions()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("streak_dialog_open_missions_btn"),
                ) {
                    Text(
                        text = strings.streakOpenMissionsButton,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}
