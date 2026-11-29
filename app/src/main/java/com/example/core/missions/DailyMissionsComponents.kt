package com.example.core.missions

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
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
import com.example.core.theme.MahoganyInk
import com.example.core.theme.ParchmentSurface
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
                colors = listOf(BurnishedGoldBright, BurnishedGold, Color(0xFF8C620E)),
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
 * Compact Guild Coins wallet pill shown in the GuildHall Hero header.
 */
@Composable
fun GuildCoinWalletPill(
    coins: Int,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val animatedCoins by animateIntAsState(
        targetValue = coins,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "guild_coins_counter",
    )

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MahoganyInk.copy(alpha = 0.88f),
        border = BorderStroke(1.2.dp, BurnishedGoldBright),
        modifier = modifier.testTag("guild_coin_wallet_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            GuildCoinGlyph(size = 18.dp)
            Text(
                text = strings.digits(animatedCoins),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp,
                ),
                color = BurnishedGoldBright,
            )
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
    onClaimMission: (String) -> Unit,
    onClaimDailyChest: () -> Unit,
    onShuffleMissions: () -> Unit,
    onOpenGame: (String) -> Unit,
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
        colors = CardDefaults.cardColors(containerColor = IvoryCardSurface),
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
                                Color(0xFF281814),
                                Color(0xFF421C16),
                                Color(0xFF281814),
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

                    // Purse balance + Daily Streak badges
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
                        if (state.streakDays > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = LacquerRed.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.7f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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
                                        text = String.format(strings.dailyStreakFormat, strings.digits(state.streakDays)),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryCardSurface,
                                    )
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
                                onOpenGame(template.gameId)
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

    val containerBg = when {
        state.canClaimDailyChest -> BurnishedGoldContainer
        state.dailyBonusClaimed -> ImperialJade.copy(alpha = 0.12f)
        else -> ParchmentSurface
    }
    val borderColor = when {
        state.canClaimDailyChest -> BurnishedGold
        state.dailyBonusClaimed -> ImperialJade.copy(alpha = 0.6f)
        else -> HairlineSepia
    }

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
                color = if (state.dailyBonusClaimed) ImperialJade else BurnishedGold.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, if (state.dailyBonusClaimed) ImperialJade else BurnishedGold),
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (state.dailyBonusClaimed) Icons.Default.CheckCircle else Icons.Default.CardGiftcard,
                        contentDescription = strings.dailyChestTitle,
                        tint = if (state.dailyBonusClaimed) IvoryCardSurface else LacquerRed,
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
                    color = MahoganyInk,
                )
                Text(
                    text = String.format(
                        strings.dailyChestProgressFormat,
                        strings.digits(claimedCount),
                        strings.digits(totalMissions),
                        strings.digits(DailyMissionManager.DAILY_CHEST_BONUS_COINS),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // 3-Pip Milestone Track
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    repeat(totalMissions) { idx ->
                        val filled = idx < claimedCount
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (filled) ImperialJade else HairlineSepia.copy(alpha = 0.45f)
                                )
                        )
                    }
                }
            }

            if (state.canClaimDailyChest) {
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
    val game = remember(template.gameId) { GameCatalog.gameById(template.gameId) ?: GameCatalog.defaultGame() }
    val clampedProgress = entry.progress.coerceIn(0, template.target)
    val isComplete = clampedProgress >= template.target
    val isReadyToClaim = isComplete && !entry.claimed

    val fraction by animateFloatAsState(
        targetValue = (clampedProgress.toFloat() / template.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mission_progress_${template.id}",
    )

    val (diffLabel, diffColor) = when (template.difficulty) {
        MissionDifficulty.EASY -> strings.difficultyEasy to ImperialJade
        MissionDifficulty.MEDIUM -> strings.difficultyMedium to BurnishedGold
        MissionDifficulty.EPIC -> strings.difficultyEpic to LacquerRed
    }

    val progressText = if (template.isCurrencyTarget) {
        "${strings.formatShortUsd(clampedProgress)} / ${strings.formatShortUsd(template.target)}"
    } else {
        "${strings.digits(clampedProgress)} / ${strings.digits(template.target)}"
    }

    val cardBorder = when {
        isReadyToClaim -> BorderStroke(1.6.dp, ImperialJade)
        entry.claimed -> BorderStroke(1.dp, HairlineSepia.copy(alpha = 0.65f))
        else -> BorderStroke(1.dp, HairlineSepia)
    }
    val cardBg = when {
        isReadyToClaim -> ImperialJade.copy(alpha = 0.08f)
        entry.claimed -> ParchmentSurface.copy(alpha = 0.6f)
        else -> ParchmentSurface
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = cardBorder,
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
                // Game Icon Badge
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .border(1.4.dp, BurnishedGold, RoundedCornerShape(11.dp)),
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
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = diffColor.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, diffColor.copy(alpha = 0.55f)),
                        ) {
                            Text(
                                text = diffLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (template.difficulty == MissionDifficulty.MEDIUM) MahoganyInk else diffColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = game.title(strings.isPersian),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = template.title(strings.isPersian),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MahoganyInk,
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
                    color = BurnishedGoldContainer,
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
                            color = MahoganyInk,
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(HairlineSepia.copy(alpha = 0.35f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = if (isComplete) {
                                            listOf(ImperialJade, Color(0xFF289672))
                                        } else {
                                            listOf(BurnishedGold, BurnishedGoldBright)
                                        }
                                    )
                                )
                        )
                    }
                    Text(
                        text = progressText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isComplete) ImperialJade else MahoganyInk,
                    )
                }

                AnimatedContent(
                    targetState = when {
                        entry.claimed -> "claimed"
                        isReadyToClaim -> "claim"
                        else -> "play"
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
                                color = ImperialJade.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, ImperialJade.copy(alpha = 0.55f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = strings.missionClaimedLabel,
                                        tint = ImperialJade,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = strings.missionClaimedLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ImperialJade,
                                    )
                                }
                            }
                        }
                        else -> {
                            OutlinedButton(
                                onClick = onPlayGame,
                                border = BorderStroke(1.dp, LacquerRed.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("play_mission_btn_${template.id}"),
                            ) {
                                Text(
                                    text = strings.playToCompleteLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = LacquerRed,
                                )
                                Spacer(Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = LacquerRed,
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
