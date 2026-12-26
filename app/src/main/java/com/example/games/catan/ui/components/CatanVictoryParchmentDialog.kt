package com.example.games.catan.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Sailing
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.CatanPalette
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.catan.engine.CatanMatchAnalytics
import com.example.games.catan.engine.CatanMatchSummaryReport
import com.example.games.catan.engine.CatanMvpAward
import com.example.games.catan.engine.CatanMvpAwardKind
import com.example.games.catan.engine.CatanPlayerMatchStat
import com.example.games.catan.engine.CatanVpBreakdown
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.model.CatanResource
import com.example.games.catan.ui.CatanStrings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Vintage GuildHall Royal Charter parchment victory celebration modal for Catan Classic.
 * Displays animated resource breakdown charts, champion VP composition, MVP honors,
 * and final settler standings in a landscape-optimized two-column heirloom scroll.
 */
@Composable
fun CatanVictoryOverlay(
    state: CatanGameState,
    isPersian: Boolean,
    onPlayAgain: () -> Unit,
    onExitToHub: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val report = remember(state) { CatanMatchAnalytics.buildReport(state) }
    val winner = report.winner
    val winnerStat = report.rankedStats.firstOrNull { it.player.id == winner.id } ?: report.rankedStats.first()
    val winnerVp = state.totalVictoryPoints(winner.id)

    val chartProgress = remember { Animatable(0f) }
    LaunchedEffect(state.matchId, state.revision) {
        chartProgress.snapTo(0f)
        chartProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing),
        )
    }

    val shimmerTransition = rememberInfiniteTransition(label = "catan_victory_celebration")
    val confettiPhase by shimmerTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "catan_confetti_phase",
    )

    GuildEdgeToEdgeDialog(
        onDismissRequest = {},
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        scrimColor = CatanPalette.RailSurfaceDeep.copy(alpha = 0.80f),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CatanPalette.ParlorParchment,
            border = BorderStroke(2.5.dp, CatanPalette.BrassFrameInner),
            shadowElevation = 24.dp,
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .testTag("catan_victory_dialog"),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                CatanPalette.ParlorParchmentLight,
                                CatanPalette.ParlorParchment,
                                CatanPalette.ParlorParchmentDeep,
                            ),
                        ),
                    ),
            ) {
                // Vintage parchment deckle frame, nautical compass watermark & drifting gold confetti
                ParchmentCelebrationCanvas(
                    confettiPhase = confettiPhase,
                    modifier = Modifier.matchParentSize(),
                )

                GildedCornerOrnamentCanvas(
                    color = CatanPalette.ParlorBrassRule.copy(alpha = 0.82f),
                    inset = 10.dp,
                    armLength = 16.dp,
                    modifier = Modifier.matchParentSize(),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // 1. Royal Charter Proclamation Banner + Crimson Wax Seal Crest
                    VictoryProclamationHeader(
                        winnerName = winner.name,
                        winnerAvatarId = winner.avatarId,
                        winnerColorIndex = winner.colorIndex,
                        winnerVp = winnerVp,
                        targetVp = state.rules.targetVictoryPoints,
                        turnNumber = state.turnNumber,
                        isPersian = isPersian,
                    )

                    BrassOrnamentDivider(color = CatanPalette.ParlorBrassRule.copy(alpha = 0.65f))

                    // 2. Adaptive Two-Column Analytics & MVP Charter Body
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isWide = maxWidth >= 520.dp
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1.05f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    ResourceBreakdownChartCard(
                                        report = report,
                                        progress = chartProgress.value,
                                        isPersian = isPersian,
                                    )
                                    ChampionVpCompositionCard(
                                        breakdown = winnerStat.vpBreakdown,
                                        progress = chartProgress.value,
                                        isPersian = isPersian,
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (report.mvpAwards.isNotEmpty()) {
                                        MvpHonorsSection(
                                            awards = report.mvpAwards,
                                            isPersian = isPersian,
                                        )
                                    }
                                    FinalStandingsLedgerCard(
                                        stats = report.rankedStats,
                                        state = state,
                                        isPersian = isPersian,
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ResourceBreakdownChartCard(
                                    report = report,
                                    progress = chartProgress.value,
                                    isPersian = isPersian,
                                )
                                ChampionVpCompositionCard(
                                    breakdown = winnerStat.vpBreakdown,
                                    progress = chartProgress.value,
                                    isPersian = isPersian,
                                )
                                if (report.mvpAwards.isNotEmpty()) {
                                    MvpHonorsSection(
                                        awards = report.mvpAwards,
                                        isPersian = isPersian,
                                    )
                                }
                                FinalStandingsLedgerCard(
                                    stats = report.rankedStats,
                                    state = state,
                                    isPersian = isPersian,
                                )
                            }
                        }
                    }

                    BrassOrnamentDivider(color = CatanPalette.ParlorBrassRule.copy(alpha = 0.50f))

                    // 3. Action Footer (48dp+ touch targets)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onExitToHub()
                            },
                            border = BorderStroke(1.5.dp, CatanPalette.ParlorBrassRule),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("catan_victory_exit_btn"),
                        ) {
                            Text(
                                text = CatanStrings.victoryReturnHall(isPersian),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = CatanPalette.ParlorInk,
                            )
                        }
                        BeveledLacquerCtaButton(
                            onClick = {
                                haptics.milestoneConfirm()
                                onPlayAgain()
                            },
                            accentStart = CatanPalette.WaxSealCrimson,
                            accentEnd = CatanPalette.WaxSealCrimsonDeep,
                            bevelBottomColor = CatanPalette.BrassFrameOuter,
                            cornerRadius = 12.dp,
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("catan_victory_play_again_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = CatanPalette.WaxSealGold,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = CatanStrings.victoryPlayAgain(isPersian),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = CatanPalette.ParlorParchmentLight,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParchmentCelebrationCanvas(
    confettiPhase: Float,
    modifier: Modifier = Modifier,
) {
    val confettiColors = remember {
        listOf(
            CatanPalette.CompassGold,
            CatanPalette.WaxSealCrimson,
            CatanPalette.ResLumber,
            CatanPalette.ResGrain,
            CatanPalette.OceanShallow,
        )
    }
    Canvas(modifier = modifier) {
        // Antique inner double-ruled charter border
        val insetOuter = 8.dp.toPx()
        val insetInner = 12.dp.toPx()
        drawRoundRect(
            color = CatanPalette.ParlorBrassRule.copy(alpha = 0.42f),
            topLeft = Offset(insetOuter, insetOuter),
            size = Size(size.width - insetOuter * 2f, size.height - insetOuter * 2f),
            cornerRadius = CornerRadius(18.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx()),
        )
        drawRoundRect(
            color = CatanPalette.ParlorInk.copy(alpha = 0.16f),
            topLeft = Offset(insetInner, insetInner),
            size = Size(size.width - insetInner * 2f, size.height - insetInner * 2f),
            cornerRadius = CornerRadius(14.dp.toPx()),
            style = Stroke(width = 0.8.dp.toPx()),
        )

        // Subtle cartographic compass watermark centered behind header
        val compassCenter = Offset(size.width * 0.5f, 64.dp.toPx())
        val compassR = 54.dp.toPx()
        drawCircle(
            color = CatanPalette.ParlorBrassRule.copy(alpha = 0.10f),
            radius = compassR,
            center = compassCenter,
            style = Stroke(width = 1.dp.toPx()),
        )
        for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            val end = Offset(
                x = compassCenter.x + (cos(angle) * compassR * 1.18f).toFloat(),
                y = compassCenter.y + (sin(angle) * compassR * 1.18f).toFloat(),
            )
            drawLine(
                color = CatanPalette.ParlorBrassRule.copy(alpha = 0.09f),
                start = compassCenter,
                end = end,
                strokeWidth = 1.dp.toPx(),
            )
        }

        // Drifting celebratory confetti motes in the upper royal charter aura
        val moteCount = 16
        for (i in 0 until moteCount) {
            val seed = (i * 0.6180339f) % 1f
            val xFrac = ((seed * 1.37f + sin((confettiPhase * 2f * PI + i).toDouble()).toFloat() * 0.025f) + 1f) % 1f
            val yFrac = ((confettiPhase + seed) % 1f) * 0.34f
            val px = size.width * (0.06f + xFrac * 0.88f)
            val py = size.height * (0.03f + yFrac)
            val alpha = (1f - (yFrac / 0.34f)).coerceIn(0.08f, 0.55f)
            val color = confettiColors[i % confettiColors.size].copy(alpha = alpha)
            val r = (2.2f + (i % 3) * 0.9f).dp.toPx()
            if (i % 2 == 0) {
                drawCircle(color = color, radius = r, center = Offset(px, py))
            } else {
                val diamond = Path().apply {
                    moveTo(px, py - r * 1.2f)
                    lineTo(px + r, py)
                    lineTo(px, py + r * 1.2f)
                    lineTo(px - r, py)
                    close()
                }
                drawPath(path = diamond, color = color)
            }
        }
    }
}

@Composable
private fun VictoryProclamationHeader(
    winnerName: String,
    winnerAvatarId: Int,
    winnerColorIndex: Int,
    winnerVp: Int,
    targetVp: Int,
    turnNumber: Int,
    isPersian: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Scalloped Crimson Wax Seal + Winner Avatar Crest
        Box(
            modifier = Modifier.size(66.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val outerR = size.minDimension / 2f
                val innerR = outerR * 0.86f
                val lobes = 14
                val sealPath = Path()
                for (i in 0 until lobes * 2) {
                    val angle = i * PI / lobes
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = cx + (cos(angle) * r).toFloat()
                    val y = cy + (sin(angle) * r).toFloat()
                    if (i == 0) sealPath.moveTo(x, y) else sealPath.lineTo(x, y)
                }
                sealPath.close()
                drawPath(
                    path = sealPath,
                    brush = Brush.radialGradient(
                        listOf(
                            CatanPalette.WaxSealCrimson,
                            CatanPalette.WaxSealCrimsonDeep,
                        ),
                        center = Offset(cx - outerR * 0.2f, cy - outerR * 0.2f),
                        radius = outerR * 1.25f,
                    ),
                )
                drawCircle(
                    color = CatanPalette.WaxSealGold.copy(alpha = 0.72f),
                    radius = innerR * 0.88f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4.dp.toPx()),
                )
            }
            PixelAvatarMedallion(
                avatarId = winnerAvatarId,
                ringColor = CatanPalette.playerPieceColor(winnerColorIndex),
                size = 44.dp,
                isActive = true,
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = CatanStrings.victoryGuildHeader(isPersian),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = if (isPersian) 0.sp else 1.4.sp,
                color = CatanPalette.WaxSealCrimson,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = CatanStrings.victoryLordOfCatan(isPersian, winnerName),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = CatanPalette.ParlorInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = CatanStrings.victoryMatchMeta(isPersian, turnNumber, winnerVp, targetVp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = CatanPalette.ParlorSepiaSubtext,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Embossed Victory Points Medallion Pill
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CatanPalette.WaxSealCrimson,
            border = BorderStroke(1.5.dp, CatanPalette.WaxSealGold),
            shadowElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = CatanPalette.WaxSealGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "$winnerVp",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = CatanPalette.ParlorParchmentLight,
                    )
                }
                Text(
                    text = CatanStrings.victoryPointsShort(isPersian),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = CatanPalette.WaxSealGold,
                )
            }
        }
    }
}

@Composable
private fun ResourceBreakdownChartCard(
    report: CatanMatchSummaryReport,
    progress: Float,
    isPersian: Boolean,
) {
    val maxResourceTotal = remember(report) {
        (report.islandHarvestByResource.values.maxOrNull() ?: 0).coerceAtLeast(1)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CatanPalette.ParlorParchmentCard.copy(alpha = 0.85f),
        border = BorderStroke(1.1.dp, CatanPalette.ParlorBrassRule.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("catan_victory_resource_chart"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = CatanStrings.victoryResourceChartTitle(isPersian),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = CatanPalette.ParlorInk,
                )
                Text(
                    text = CatanStrings.victoryHarvestedShort(isPersian, report.totalIslandHarvested),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CatanPalette.ParlorSepiaSubtext,
                )
            }

            // Stacked Island Harvest Proportion Strip
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp)),
            ) {
                drawRoundRect(
                    color = CatanPalette.ParlorParchmentDeep,
                    cornerRadius = CornerRadius(6.dp.toPx()),
                )
                val total = report.totalIslandHarvested.coerceAtLeast(1).toFloat()
                var startX = 0f
                val animatedWidth = size.width * progress
                CatanResource.entries.forEach { res ->
                    val count = report.islandHarvestByResource[res] ?: 0
                    if (count > 0) {
                        val segW = (count / total) * animatedWidth
                        drawRect(
                            color = victoryResourceColor(res),
                            topLeft = Offset(startX, 0f),
                            size = Size(segW, size.height),
                        )
                        startX += segW
                    }
                }
            }

            // Legend for dual-bar comparison
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(CatanPalette.ParlorBrassRule.copy(alpha = 0.42f)),
                    )
                    Text(
                        text = CatanStrings.victoryResourceLegendAll(isPersian),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CatanPalette.ParlorSepiaSubtext,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(CatanPalette.WaxSealCrimson),
                    )
                    Text(
                        text = CatanStrings.victoryResourceLegendWinner(isPersian),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CatanPalette.ParlorSepiaSubtext,
                    )
                }
            }

            // Per-resource comparative bars (Island Total vs Champion Share)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CatanResource.entries.forEach { res ->
                    val islandCount = report.islandHarvestByResource[res] ?: 0
                    val winnerCount = report.winnerHarvestByResource[res] ?: 0
                    val resColor = victoryResourceColor(res)
                    val islandFrac = (islandCount.toFloat() / maxResourceTotal.toFloat()).coerceIn(0f, 1f) * progress
                    val winnerFrac = (winnerCount.toFloat() / maxResourceTotal.toFloat()).coerceIn(0f, 1f) * progress

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(resColor),
                        )
                        Text(
                            text = CatanStrings.resourceName(res, isPersian),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CatanPalette.ParlorInk,
                            modifier = Modifier.width(52.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(12.dp),
                        ) {
                            val radius = CornerRadius(6.dp.toPx())
                            drawRoundRect(
                                color = CatanPalette.ParlorParchmentDeep.copy(alpha = 0.85f),
                                cornerRadius = radius,
                            )
                            if (islandFrac > 0f) {
                                drawRoundRect(
                                    color = resColor.copy(alpha = 0.38f),
                                    size = Size(size.width * islandFrac, size.height),
                                    cornerRadius = radius,
                                )
                            }
                            if (winnerFrac > 0f) {
                                drawRoundRect(
                                    color = resColor,
                                    size = Size(size.width * winnerFrac, size.height),
                                    cornerRadius = radius,
                                )
                                // Subtle gold champion top sheen
                                drawRoundRect(
                                    color = CatanPalette.WaxSealGold.copy(alpha = 0.45f),
                                    topLeft = Offset(0f, 0f),
                                    size = Size(size.width * winnerFrac, size.height * 0.28f),
                                    cornerRadius = radius,
                                )
                            }
                        }
                        Text(
                            text = "$islandCount (★$winnerCount)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatanPalette.ParlorInk,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(54.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChampionVpCompositionCard(
    breakdown: CatanVpBreakdown,
    progress: Float,
    isPersian: Boolean,
) {
    val segments = remember(breakdown, isPersian) {
        buildList {
            if (breakdown.settlementsVp > 0) {
                add(Triple(CatanStrings.settlement(isPersian), breakdown.settlementsVp, CatanPalette.ResLumber))
            }
            if (breakdown.citiesVp > 0) {
                add(Triple(CatanStrings.city(isPersian), breakdown.citiesVp, CatanPalette.WaxSealCrimson))
            }
            if (breakdown.longestRoadVp > 0) {
                add(Triple(CatanStrings.longestRoad(isPersian), breakdown.longestRoadVp, CatanPalette.ResBrick))
            }
            if (breakdown.largestArmyVp > 0) {
                add(Triple(CatanStrings.largestArmy(isPersian), breakdown.largestArmyVp, CatanPalette.OceanMid))
            }
            if (breakdown.harborMasterVp > 0) {
                add(Triple(CatanStrings.harborMasterShort(isPersian), breakdown.harborMasterVp, CatanPalette.HarborMasterTeal))
            }
            if (breakdown.hiddenDevVp > 0) {
                add(Triple(CatanStrings.devCards(isPersian), breakdown.hiddenDevVp, CatanPalette.DevVictoryAccent))
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CatanPalette.ParlorParchmentCard.copy(alpha = 0.85f),
        border = BorderStroke(1.1.dp, CatanPalette.ParlorBrassRule.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("catan_victory_vp_ledger"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = CatanStrings.victoryVpCompositionTitle(isPersian),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = CatanPalette.ParlorInk,
            )

            // Segmented Victory Point bar
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp)),
            ) {
                drawRoundRect(
                    color = CatanPalette.ParlorParchmentDeep,
                    cornerRadius = CornerRadius(6.dp.toPx()),
                )
                val total = breakdown.total.coerceAtLeast(1).toFloat()
                var x = 0f
                val totalW = size.width * progress
                segments.forEach { (_, pts, color) ->
                    val w = (pts / total) * totalW
                    drawRect(color = color, topLeft = Offset(x, 0f), size = Size(w, size.height))
                    x += w
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                segments.forEach { (label, pts, color) ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = color.copy(alpha = 0.14f),
                        border = BorderStroke(0.9.dp, color.copy(alpha = 0.55f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "+$pts",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = color,
                            )
                            Text(
                                text = label,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = CatanPalette.ParlorInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MvpHonorsSection(
    awards: List<CatanMvpAward>,
    isPersian: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CatanPalette.ParlorParchmentCard.copy(alpha = 0.85f),
        border = BorderStroke(1.1.dp, CatanPalette.ParlorBrassRule.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("catan_victory_mvp_section"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = null,
                    tint = CatanPalette.WaxSealCrimson,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = CatanStrings.victoryMvpSectionTitle(isPersian),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = CatanPalette.ParlorInk,
                )
            }

            // 2-column parchment award plaques
            val rows = awards.chunked(2)
            rows.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { award ->
                        MvpAwardPlaque(
                            award = award,
                            isPersian = isPersian,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MvpAwardPlaque(
    award: CatanMvpAward,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent = mvpAwardAccent(award.kind)
    val icon = mvpAwardIcon(award.kind)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = CatanPalette.ParlorParchmentLight.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = CatanStrings.mvpTitle(award.kind, isPersian),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = award.player.name,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CatanPalette.ParlorInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = CatanStrings.mvpMetricLabel(award.kind, award.metricValue, isPersian),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CatanPalette.ParlorSepiaSubtext,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun FinalStandingsLedgerCard(
    stats: List<CatanPlayerMatchStat>,
    state: CatanGameState,
    isPersian: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CatanPalette.ParlorParchmentCard.copy(alpha = 0.85f),
        border = BorderStroke(1.1.dp, CatanPalette.ParlorBrassRule.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("catan_victory_standings"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = CatanStrings.victoryStandingsTitle(isPersian),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = CatanPalette.ParlorInk,
            )

            stats.forEach { stat ->
                val p = stat.player
                val isWinner = stat.rank == 1
                val totalVp = state.totalVictoryPoints(p.id)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isWinner) {
                        CatanPalette.ParlorParchmentLight
                    } else {
                        CatanPalette.ParlorParchment.copy(alpha = 0.72f)
                    },
                    border = BorderStroke(
                        width = if (isWinner) 1.4.dp else 0.8.dp,
                        color = if (isWinner) CatanPalette.WaxSealCrimson else CatanPalette.ParlorBrassRule.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "#${stat.rank}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isWinner) CatanPalette.WaxSealCrimson else CatanPalette.ParlorBrassRule,
                        )
                        PixelAvatarMedallion(
                            avatarId = p.avatarId,
                            ringColor = CatanPalette.playerPieceColor(p.colorIndex),
                            size = 30.dp,
                            isActive = isWinner,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = p.name,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CatanPalette.ParlorInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${stat.settlementsCount}S · ${stat.citiesCount}C · " +
                                    "${CatanStrings.victoryRoadShort(isPersian, stat.longestRoadLength)} · " +
                                    "${CatanStrings.victoryTradesShort(isPersian, p.tradesCompleted)} · " +
                                    CatanStrings.victoryHarvestedShort(isPersian, stat.effectiveTotalHarvested),
                                fontSize = 10.sp,
                                color = CatanPalette.ParlorSepiaSubtext,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isWinner) CatanPalette.WaxSealCrimson else CatanPalette.ParlorBrassRule.copy(alpha = 0.18f),
                        ) {
                            Text(
                                text = "$totalVp ${CatanStrings.victoryPointsShort(isPersian)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = if (isWinner) CatanPalette.ParlorParchmentLight else CatanPalette.ParlorInk,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun victoryResourceColor(res: CatanResource): Color = when (res) {
    CatanResource.LUMBER -> CatanPalette.ResLumber
    CatanResource.BRICK -> CatanPalette.ResBrick
    CatanResource.WOOL -> CatanPalette.ResWool
    CatanResource.GRAIN -> CatanPalette.ResGrain
    CatanResource.ORE -> CatanPalette.ResOre
}

private fun mvpAwardAccent(kind: CatanMvpAwardKind): Color = when (kind) {
    CatanMvpAwardKind.MASTER_HARVESTER -> CatanPalette.ResLumber
    CatanMvpAwardKind.MASTER_TRADER -> CatanPalette.OceanMid
    CatanMvpAwardKind.ROAD_ARCHITECT -> CatanPalette.ResBrick
    CatanMvpAwardKind.ISLAND_WARLORD -> CatanPalette.WaxSealCrimson
    CatanMvpAwardKind.METROPOLIS_BUILDER -> CatanPalette.DevVictoryAccent
}

private fun mvpAwardIcon(kind: CatanMvpAwardKind): ImageVector = when (kind) {
    CatanMvpAwardKind.MASTER_HARVESTER -> Icons.Default.Agriculture
    CatanMvpAwardKind.MASTER_TRADER -> Icons.Default.Sailing
    CatanMvpAwardKind.ROAD_ARCHITECT -> Icons.Default.Route
    CatanMvpAwardKind.ISLAND_WARLORD -> Icons.Default.Shield
    CatanMvpAwardKind.METROPOLIS_BUILDER -> Icons.Default.AccountBalance
}
