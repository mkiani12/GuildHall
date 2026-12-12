package com.example.games.risk.ui.components

import com.example.core.theme.RiskPalette
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskBattleReport
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.riskFactionColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class RiskBattleAnimationEvent(
    val eventId: String,
    val report: RiskBattleReport,
    val attackerName: String,
    val attackerColorIndex: Int,
    val defenderName: String,
    val defenderColorIndex: Int,
    val isManualDice: Boolean = false,
    val preBattleState: RiskGameState? = null,
)

/**
 * Center-of-board 3D-styled Tumbling Dice Overlay triggered upon every Risk attack.
 *
 * Stage 1 (Dice Tumble & Value Display):
 *  - Launches 3D beveled crimson (Attacker) and cobalt (Defender) dice cubes across a tabletop
 *    baize-felt dice tray with real 3D perspective (`rotationX/Y/Z`), extruded cube side facets,
 *    dynamic projected floor shadows, and multi-bounce physics.
 *  - Locks onto the exact rolled dice values with numeric chips, pairwise `>` / `≤` shield duels,
 *    and casualty totals so players read every die value clearly.
 *
 * Stage 2 (Battle Resolution Handoff):
 *  - Invokes [onDiceResolved] once the dice values are displayed (or immediately if tapped),
 *    triggering the on-map cannonball salvo, defender shield flash, and floating casualties on
 *    [RiskWorldMapCanvas], then smoothly dismisses the center tray so the map battle plays clearly.
 */
@Composable
fun RiskBattleAnimationOverlay(
    event: RiskBattleAnimationEvent?,
    strings: RiskStringBundle,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    autoDismissEnabled: Boolean = true,
    onDiceResolved: (RiskBattleAnimationEvent) -> Unit = {},
) {
    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(150)) + scaleIn(
            initialScale = 0.86f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        ),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.90f),
        modifier = modifier,
    ) {
        if (event != null) {
            Tumbling3DDiceCenterStage(
                event = event,
                strings = strings,
                onDismiss = onDismiss,
                onDiceResolved = onDiceResolved,
                autoDismissEnabled = autoDismissEnabled,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Tumbling3DDiceCenterStage(
    event: RiskBattleAnimationEvent,
    strings: RiskStringBundle,
    onDismiss: () -> Unit,
    onDiceResolved: (RiskBattleAnimationEvent) -> Unit,
    autoDismissEnabled: Boolean,
) {
    val report = event.report
    val haptics = rememberBoardHaptics()
    val fromName = RiskWorldAtlas.byId[report.fromTerritoryId]?.name(strings.isPersian) ?: report.fromTerritoryId
    val toName = RiskWorldAtlas.byId[report.toTerritoryId]?.name(strings.isPersian) ?: report.toTerritoryId
    val atkFactionColor = riskFactionColor(event.attackerColorIndex)
    val defFactionColor = riskFactionColor(event.defenderColorIndex)

    val simulatedVolleys = remember(event.eventId) {
        if (report.wasBlitz && report.roundRolls.size > 1) report.roundRolls else emptyList()
    }
    val isMultiVolley = simulatedVolleys.isNotEmpty()
    val initialAtkArmies = remember(event.eventId) {
        simulatedVolleys.firstOrNull()?.let { it.attackerArmiesAfter + it.attackerLosses } ?: 0
    }
    val initialDefArmies = remember(event.eventId) {
        simulatedVolleys.firstOrNull()?.let { it.defenderArmiesAfter + it.defenderLosses } ?: 0
    }

    // 0f -> 1f drives the full 3D throw, multi-axis tumble, and 3-bounce landing physics
    val tumbleProgress = remember(event.eventId) { Animatable(0f) }
    // 0f -> 1f reveals landed numeric values, pairwise comparators, and casualty summary
    val resultReveal = remember(event.eventId) { Animatable(0f) }
    // 0f -> 1f drives the subtle brass countdown bar before firing the on-map battle FX
    val handoffProgress = remember(event.eventId) { Animatable(0f) }
    // Rapid face shuffle ticks during airborne tumble (0 = locked onto true rolled faces)
    var shuffleTick by remember(event.eventId) { mutableIntStateOf(if (event.isManualDice) 0 else 8) }
    var currentVolleyIdx by remember(event.eventId) { mutableIntStateOf(0) }
    var skipToFinalRequested by remember(event.eventId) { mutableStateOf(false) }
    var hasTriggeredBattleFx by remember(event.eventId) { mutableStateOf(false) }

    fun triggerBattleResolutionOnce() {
        if (!hasTriggeredBattleFx) {
            hasTriggeredBattleFx = true
            onDiceResolved(event)
        }
    }

    fun handleTapResolveNow() {
        triggerBattleResolutionOnce()
        onDismiss()
    }

    fun handleCardTap() {
        if (isMultiVolley && currentVolleyIdx < simulatedVolleys.lastIndex && !skipToFinalRequested) {
            skipToFinalRequested = true
        } else {
            handleTapResolveNow()
        }
    }

    LaunchedEffect(event.eventId) {
        if (isMultiVolley) {
            val total = simulatedVolleys.size
            val tumbleDurationMs = when {
                total <= 4 -> 340
                total <= 8 -> 240
                total <= 15 -> 175
                else -> 130
            }
            val beatHoldMs = when {
                total <= 4 -> 220L
                total <= 8 -> 140L
                total <= 15 -> 95L
                else -> 65L
            }
            val shuffleSteps = if (tumbleDurationMs >= 240) 5 else 3

            for (idx in simulatedVolleys.indices) {
                if (skipToFinalRequested) break
                currentVolleyIdx = idx
                tumbleProgress.snapTo(0f)
                resultReveal.snapTo(0f)
                if (idx == 0 || total <= 8 || idx % 2 == 0) {
                    haptics.diceRoll()
                }

                val tumbleJob = launch {
                    tumbleProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = tumbleDurationMs, easing = LinearEasing),
                    )
                }
                val stepDelay = (tumbleDurationMs * 0.84f / shuffleSteps).toLong().coerceAtLeast(32L)
                for (tick in shuffleSteps downTo 1) {
                    if (skipToFinalRequested) break
                    shuffleTick = tick
                    delay(stepDelay)
                }
                if (skipToFinalRequested) {
                    tumbleJob.cancel()
                    break
                }
                shuffleTick = 0
                tumbleJob.join()
                if (idx == simulatedVolleys.lastIndex) {
                    haptics.tilePlace()
                }

                resultReveal.animateTo(1f, tween(110, easing = FastOutSlowInEasing))
                if (idx < simulatedVolleys.lastIndex && !skipToFinalRequested) {
                    delay(beatHoldMs)
                }
            }

            // Lock cleanly onto the final decisive volley
            currentVolleyIdx = simulatedVolleys.lastIndex
            tumbleProgress.snapTo(1f)
            shuffleTick = 0
            resultReveal.snapTo(1f)
            haptics.tilePlace()

            val displayHoldMs = if (report.conquered) 1250 else 1150
            handoffProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = displayHoldMs, easing = LinearEasing),
            )

            triggerBattleResolutionOnce()
            if (autoDismissEnabled) {
                delay(160L)
                onDismiss()
            }
        } else {
            haptics.diceRoll()
            val tumbleDurationMs = if (event.isManualDice) 340 else 680

            val tumbleJob = launch {
                tumbleProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = tumbleDurationMs, easing = LinearEasing),
                )
            }

            if (!event.isManualDice) {
                val steps = 8
                val stepDelay = (tumbleDurationMs * 0.86f / steps).toLong().coerceAtLeast(45L)
                for (tick in steps downTo 1) {
                    shuffleTick = tick
                    delay(stepDelay)
                }
                shuffleTick = 0
            }

            tumbleJob.join()
            shuffleTick = 0
            haptics.tilePlace()

            // Reveal crisp rolled values, pairwise Sword/Shield verdicts, and casualties
            resultReveal.animateTo(1f, tween(200, easing = FastOutSlowInEasing))

            // Hold landed dice values clearly in center of board BEFORE resolving on-map battle animation
            val displayHoldMs = when {
                report.conquered -> 1150
                report.wasBlitz -> 1050
                else -> 900
            }
            handoffProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = displayHoldMs, easing = LinearEasing),
            )

            // Stage 2: Trigger the on-map cannon & shield battle resolution animation
            triggerBattleResolutionOnce()

            if (autoDismissEnabled) {
                // Brief handoff beat so the player sees the transition into map cannon fire
                delay(160L)
                onDismiss()
            }
        }
    }

    val activeRound = if (isMultiVolley) {
        simulatedVolleys.getOrNull(currentVolleyIdx.coerceIn(0, simulatedVolleys.lastIndex))
    } else {
        null
    }
    val isFinalVolley = !isMultiVolley || currentVolleyIdx >= simulatedVolleys.lastIndex
    val isLanded = tumbleProgress.value >= 0.98f && shuffleTick == 0
    val isFinalLanded = isFinalVolley && isLanded

    val displayedAtkDice = activeRound?.attackerDice ?: report.attackerDice
    val displayedDefDice = activeRound?.defenderDice ?: report.defenderDice
    val rawAtkRolled = activeRound?.allAttackerRolledDice() ?: report.allAttackerRolledDice()
    val rawDefRolled = activeRound?.allDefenderRolledDice() ?: report.allDefenderRolledDice()
    val hasExplicitAtkRolled = (activeRound?.attackerRolledDice ?: report.attackerRolledDice).isNotEmpty()
    val hasExplicitDefRolled = (activeRound?.defenderRolledDice ?: report.defenderRolledDice).isNotEmpty()
    val displayedAtkKept = (activeRound?.effectiveAttackerKeptCount() ?: report.effectiveAttackerKeptCount())
        .coerceIn(1, rawAtkRolled.size.coerceAtLeast(1))
    val displayedDefKept = (activeRound?.effectiveDefenderKeptCount() ?: report.effectiveDefenderKeptCount())
        .coerceIn(1, rawDefRolled.size.coerceAtLeast(1))
    val displayedAtkBonus = if ((activeRound?.attackerBonusApplied ?: report.attackerBonusApplied) > 0 ||
        (rawAtkRolled.isNotEmpty() && displayedAtkDice.isNotEmpty() && displayedAtkDice[0] > rawAtkRolled[0].coerceAtMost(6))
    ) 1 else 0
    val displayedDefBonus = if ((activeRound?.defenderBonusApplied ?: report.defenderBonusApplied) > 0 ||
        (rawDefRolled.isNotEmpty() && displayedDefDice.isNotEmpty() && displayedDefDice[0] > rawDefRolled[0].coerceAtMost(6))
    ) 1 else 0
    val displayedAtkRolled = rawAtkRolled.mapIndexed { idx, v ->
        if (idx == 0 && !hasExplicitAtkRolled && v > 6) (v - 1).coerceIn(1, 6) else v.coerceIn(1, 6)
    }
    val displayedDefRolled = rawDefRolled.mapIndexed { idx, v ->
        if (idx == 0 && !hasExplicitDefRolled && v > 6) (v - 1).coerceIn(1, 6) else v.coerceIn(1, 6)
    }
    val displayedAtkLosses = when {
        !isMultiVolley || isFinalVolley -> report.attackerLosses
        activeRound != null -> (initialAtkArmies - activeRound.attackerArmiesAfter).coerceAtLeast(0)
        else -> report.attackerLosses
    }
    val displayedDefLosses = when {
        !isMultiVolley || isFinalVolley -> report.defenderLosses
        activeRound != null -> (initialDefArmies - activeRound.defenderArmiesAfter).coerceAtLeast(0)
        else -> report.defenderLosses
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MahoganyInk.copy(alpha = 0.96f),
        border = BorderStroke(
            width = 2.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    if (report.conquered && isFinalLanded) ImperialJade else LacquerRed,
                    BurnishedGoldBright,
                    if (report.conquered && isFinalLanded) ImperialJade else RiskPalette.Cobalt_FF1D4E89,
                )
            ),
        ),
        shadowElevation = 18.dp,
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .widthIn(min = 264.dp, max = 384.dp)
            .clickable(onClick = ::handleCardTap)
            .testTag("risk_battle_animation_overlay"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                    // 1. Top Bar: Mode Pill + Rolling/Resolving Status + Accessible Dismiss Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val blitzBadgeSuffix = if (activeRound != null) {
                            "${strings.digits(activeRound.round)}/${strings.digits(report.roundsFought)}"
                        } else {
                            strings.digits(report.roundsFought)
                        }
                        val (badgeIcon, badgeLabel, badgeBg, badgeFg) = when {
                            report.wasBlitz -> Quadruple(
                                Icons.Default.Bolt,
                                "${strings.battleBlitzBadge} · $blitzBadgeSuffix",
                                BurnishedGold,
                                MahoganyInk,
                            )
                            event.isManualDice -> Quadruple(
                                Icons.Default.Edit,
                                strings.battleManualBadge,
                                RiskPalette.Sepia_FF3A2A22,
                                BurnishedGoldBright,
                            )
                            else -> Quadruple(
                                Icons.Default.Casino,
                                strings.battleVolleyBadge,
                                LacquerRed,
                                IvoryCardSurface,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = badgeBg,
                            border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.72f)),
                            modifier = Modifier
                                .semantics(mergeDescendants = true) {}
                                .testTag("risk_battle_overlay_mode_badge"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(badgeIcon, contentDescription = null, tint = badgeFg, modifier = Modifier.size(12.dp))
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                    ),
                                    color = badgeFg,
                                    maxLines = 1,
                                )
                            }
                        }

                        val statusLabel = when {
                            isMultiVolley && !isFinalLanded && activeRound != null ->
                                "${strings.quickRollVolleyProgress(activeRound.round, report.roundsFought, report.requestedMaxRounds == null)} · ${strings.quickRollTapSkipHint}"
                            !isLanded -> strings.diceRollingStatus
                            else -> strings.diceResolvingBattleStatus
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = BurnishedGoldBright.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )

                        IconButton(
                            onClick = ::handleTapResolveNow,
                            modifier = Modifier.testTag("risk_battle_overlay_dismiss"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.tapToDismissLabel,
                                tint = BurnishedGold.copy(alpha = 0.90f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    // 2. Territory Matchup Banner (with live army counters ticking down during Quick-Roll simulation!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(atkFactionColor),
                        )
                        Spacer(Modifier.width(5.dp))
                        val fromHeader = if (activeRound != null) {
                            "$fromName (${strings.digits(activeRound.attackerArmiesAfter)})"
                        } else {
                            fromName
                        }
                        val toHeader = if (activeRound != null) {
                            "$toName (${strings.digits(activeRound.defenderArmiesAfter)})"
                        } else {
                            toName
                        }
                        Text(
                            text = fromHeader,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text(
                            text = "  ⚔  ",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = BurnishedGoldBright,
                        )
                        Text(
                            text = toHeader,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(defFactionColor),
                        )
                    }

                    // 3. Center 3D Tabletop Felt Dice Tray
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        RiskPalette.Jade_FF1F382D, // Deep vintage war-room baize center
                                        RiskPalette.Jade_FF13221B,
                                        RiskPalette.Jade_FF0E1612,
                                    )
                                )
                            )
                            .testTag("risk_3d_dice_stage"),
                    ) {
                        val totalRolledDice = displayedAtkRolled.size + displayedDefRolled.size
                        val maxSideDice = maxOf(displayedAtkRolled.size, displayedDefRolled.size)
                        val dieOuterPad = if (totalRolledDice >= 6 || maxSideDice >= 4) 4.dp else 6.dp
                        val dieSpacing = when {
                            totalRolledDice >= 7 -> 2.dp
                            totalRolledDice == 6 -> 3.dp
                            else -> 3.dp
                        }
                        val useCompactChip = totalRolledDice >= 6 || maxSideDice >= 4
                        val atkClusterWeight = displayedAtkRolled.size.coerceAtLeast(2).toFloat()
                        val defClusterWeight = displayedDefRolled.size.coerceAtLeast(2).toFloat()
                        val seamFraction = (atkClusterWeight / (atkClusterWeight + defClusterWeight)).coerceIn(0.35f, 0.65f)

                        // Subtle inlaid brass inner frame & corner rivets on the felt tray
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val inset = 3.dp.toPx()
                            drawRoundRect(
                                color = BurnishedGold.copy(alpha = 0.34f),
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()),
                                style = Stroke(width = 1.dp.toPx()),
                            )
                            // Vertical subtle center felt seam proportional to attacker/defender dice clusters
                            drawLine(
                                color = BurnishedGold.copy(alpha = 0.16f),
                                start = Offset(size.width * seamFraction, inset * 3f),
                                end = Offset(size.width * seamFraction, size.height - inset * 3f),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }

                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 7.dp),
                        ) {
                            val vsWidth = 18.dp
                            val sideBudget = (maxWidth - vsWidth - 8.dp).coerceAtLeast(160.dp)
                            val atkSlotBudget = sideBudget * (atkClusterWeight / (atkClusterWeight + defClusterWeight))
                            val defSlotBudget = sideBudget * (defClusterWeight / (atkClusterWeight + defClusterWeight))
                            val maxBoxFromAtk = (atkSlotBudget - dieSpacing * (displayedAtkRolled.size - 1).coerceAtLeast(0)) / displayedAtkRolled.size.coerceAtLeast(1)
                            val maxBoxFromDef = (defSlotBudget - dieSpacing * (displayedDefRolled.size - 1).coerceAtLeast(0)) / displayedDefRolled.size.coerceAtLeast(1)
                            val targetDieSize = when {
                                totalRolledDice >= 8 -> 28.dp
                                totalRolledDice == 7 -> 31.dp
                                totalRolledDice == 6 || maxSideDice >= 4 -> 34.dp
                                else -> 38.dp
                            }
                            val dieSize = minOf(targetDieSize, maxBoxFromAtk - dieOuterPad, maxBoxFromDef - dieOuterPad).coerceAtLeast(18.dp)

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                            // 3D Tumbling Dice Arena Row: ALL rolled Attacker Dice | VS | ALL rolled Defender Dice
                            val pairCount = minOf(displayedAtkKept, displayedDefKept, displayedAtkDice.size, displayedDefDice.size)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                // Attacker 3D Dice Cluster (up to 4 dice with Revised Bonus Attack Die)
                                Column(
                                    modifier = Modifier.weight(atkClusterWeight),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(dieSpacing, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        displayedAtkRolled.forEachIndexed { idx, rawFace ->
                                            val isDropped = idx >= displayedAtkKept
                                            val effectiveVal = if (!isDropped) {
                                                displayedAtkDice.getOrNull(idx)
                                                    ?: (rawFace + if (idx == 0) displayedAtkBonus else 0)
                                            } else {
                                                rawFace
                                            }
                                            val defPaired = if (!isDropped && idx < pairCount) displayedDefDice.getOrNull(idx) else null
                                            val isWinner = defPaired != null && effectiveVal > defPaired
                                            val isLoser = defPaired != null && effectiveVal <= defPaired
                                            val displayedVal = if (shuffleTick > 0) {
                                                ((rawFace + shuffleTick * 2 + idx * 3) % 6) + 1
                                            } else {
                                                rawFace
                                            }
                                            val diePlusOne = if (!isDropped && idx == 0 && (displayedAtkBonus > 0 || effectiveVal > rawFace)) {
                                                (effectiveVal - rawFace).coerceAtLeast(1)
                                            } else 0

                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Risk3DTumblingDie(
                                                    value = displayedVal,
                                                    isAttacker = true,
                                                    dieIndex = idx,
                                                    tumbleProgress = tumbleProgress.value,
                                                    isLanded = isLanded,
                                                    isWinner = isWinner,
                                                    isLoser = isLoser,
                                                    isManualDrop = event.isManualDice,
                                                    size = dieSize,
                                                    outerPad = dieOuterPad,
                                                    isExtraDie = isDropped,
                                                    isDropped = isDropped,
                                                    plusOneBonus = diePlusOne,
                                                    plusOneRevealAlpha = resultReveal.value,
                                                    plusOneTag = if (diePlusOne > 0) "risk_3d_atk_plus_one" else null,
                                                    modifier = Modifier.testTag("risk_3d_atk_die_$idx"),
                                                )
                                                DiceFaceValueChip(
                                                    label = strings.digits(effectiveVal),
                                                    isWinner = isWinner,
                                                    isLoser = isLoser,
                                                    isDropped = isDropped,
                                                    isAttacker = true,
                                                    compact = useCompactChip,
                                                    revealAlpha = resultReveal.value,
                                                )
                                            }
                                        }
                                    }
                                    if (displayedAtkRolled.size > displayedAtkKept) {
                                        Text(
                                            text = strings.rolledKeepSummary(displayedAtkRolled.size, displayedAtkKept),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = BurnishedGoldBright.copy(alpha = 0.85f * resultReveal.value),
                                            maxLines = 1,
                                            modifier = Modifier.testTag("risk_3d_atk_keep_summary"),
                                        )
                                    }
                                }

                                // Center Sword / Shield Divider
                                Box(
                                    modifier = Modifier.width(vsWidth),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MahoganyInk.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                                        modifier = Modifier.size(19.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = strings.vsCompactLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 7.5.sp,
                                                    fontWeight = FontWeight.Black,
                                                ),
                                                color = BurnishedGoldBright,
                                            )
                                        }
                                    }
                                }

                                // Defender 3D Dice Cluster (up to 4 dice with Capital 3-Die & Bonus Defense Die)
                                Column(
                                    modifier = Modifier.weight(defClusterWeight),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(dieSpacing, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        displayedDefRolled.forEachIndexed { idx, rawFace ->
                                            val isDropped = idx >= displayedDefKept
                                            val effectiveVal = if (!isDropped) {
                                                displayedDefDice.getOrNull(idx)
                                                    ?: (rawFace + if (idx == 0) displayedDefBonus else 0)
                                            } else {
                                                rawFace
                                            }
                                            val atkPaired = if (!isDropped && idx < pairCount) displayedAtkDice.getOrNull(idx) else null
                                            val defWon = atkPaired != null && effectiveVal >= atkPaired
                                            val defLost = atkPaired != null && effectiveVal < atkPaired
                                            val displayedVal = if (shuffleTick > 0) {
                                                ((rawFace + shuffleTick * 3 + idx * 2 + 1) % 6) + 1
                                            } else {
                                                rawFace
                                            }
                                            val diePlusOne = if (!isDropped && idx == 0 && (displayedDefBonus > 0 || effectiveVal > rawFace)) {
                                                (effectiveVal - rawFace).coerceAtLeast(1)
                                            } else 0

                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Risk3DTumblingDie(
                                                    value = displayedVal,
                                                    isAttacker = false,
                                                    dieIndex = idx,
                                                    tumbleProgress = tumbleProgress.value,
                                                    isLanded = isLanded,
                                                    isWinner = defWon,
                                                    isLoser = defLost,
                                                    isManualDrop = event.isManualDice,
                                                    size = dieSize,
                                                    outerPad = dieOuterPad,
                                                    isExtraDie = isDropped,
                                                    isDropped = isDropped,
                                                    plusOneBonus = diePlusOne,
                                                    plusOneRevealAlpha = resultReveal.value,
                                                    plusOneTag = if (diePlusOne > 0) "risk_3d_def_plus_one" else null,
                                                    modifier = Modifier.testTag("risk_3d_def_die_$idx"),
                                                )
                                                DiceFaceValueChip(
                                                    label = strings.digits(effectiveVal),
                                                    isWinner = defWon,
                                                    isLoser = defLost,
                                                    isDropped = isDropped,
                                                    isAttacker = false,
                                                    compact = useCompactChip,
                                                    revealAlpha = resultReveal.value,
                                                )
                                            }
                                        }
                                    }
                                    if (displayedDefRolled.size > displayedDefKept) {
                                        Text(
                                            text = strings.rolledKeepSummary(displayedDefRolled.size, displayedDefKept),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = RiskPalette.Cobalt_FF90CAF9.copy(alpha = 0.88f * resultReveal.value),
                                            maxLines = 1,
                                            modifier = Modifier.testTag("risk_3d_def_keep_summary"),
                                        )
                                    }
                                }
                            }

                            // Active Revised Edition Combat Modifiers (Capital 3-Die, Bonus Dice, Airfield +1)
                            if (report.attackerModifiers.isNotEmpty() || report.defenderModifiers.isNotEmpty()) {
                                fun formatModifierLabel(code: String): String = when (code) {
                                    "BONUS_ATK_DIE" -> if (strings.isPersian) "۱+ تاس حمله" else "+1 Atk Die"
                                    "CMD_AIRFIELD_PLUS_1" -> if (strings.isPersian) "فرودگاه فرماندهی ۱+" else "Cmd Airfield +1"
                                    "CAPITAL_3D" -> if (strings.isPersian) "پایتخت (۳ تاس)" else "Capital 3-Die"
                                    "BONUS_DEF_DIE" -> if (strings.isPersian) "۱+ تاس دفاع" else "+1 Def Die"
                                    "AIRFIELD_PLUS_1" -> if (strings.isPersian) "فرودگاه دفاع ۱+" else "Airfield +1"
                                    else -> code
                                }
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    report.attackerModifiers.forEach { mod ->
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = LacquerRed.copy(alpha = 0.55f),
                                            border = BorderStroke(0.8.dp, BurnishedGoldBright),
                                        ) {
                                            Text(
                                                text = "⚔ ${formatModifierLabel(mod)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                color = IvoryCardSurface,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                    report.defenderModifiers.forEach { mod ->
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = RiskPalette.Cobalt_FF1D4E89.copy(alpha = 0.65f),
                                            border = BorderStroke(0.8.dp, RiskPalette.Cobalt_FF90CAF9),
                                        ) {
                                            Text(
                                                text = "🛡 ${formatModifierLabel(mod)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                color = IvoryCardSurface,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            // Pairwise Highest-vs-Highest Verdict Pills (revealed cleanly once dice settle)
                            if (pairCount > 0) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer { alpha = resultReveal.value },
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    for (pairIdx in 0 until pairCount) {
                                        val atkVal = displayedAtkDice[pairIdx]
                                        val defVal = displayedDefDice[pairIdx]
                                        val atkWon = atkVal > defVal

                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (atkWon) {
                                                ImperialJade.copy(alpha = 0.28f)
                                            } else {
                                                RiskPalette.Cobalt_FF1D4E89.copy(alpha = 0.44f)
                                            },
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (atkWon) ImperialJade else RiskPalette.Cobalt_FF64B5F6,
                                            ),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = "${strings.digits(atkVal)} ${if (atkWon) ">" else "≤"} ${strings.digits(defVal)}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 11.sp,
                                                    ),
                                                    color = if (atkWon) BurnishedGoldBright else IvoryCardSurface,
                                                )
                                                if (!atkWon) {
                                                    Icon(
                                                        imageVector = Icons.Default.Shield,
                                                        contentDescription = null,
                                                        tint = RiskPalette.Cobalt_FF90CAF9,
                                                        modifier = Modifier.size(11.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }

                    // 4. Casualty Outcome Strip (updates live on every simulated volley!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {}
                            .graphicsLayer { alpha = if (isMultiVolley) 1f else 0.25f + 0.75f * resultReveal.value }
                            .testTag("risk_battle_overlay_outcome"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${event.attackerName}: -${strings.digits(displayedAtkLosses)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (displayedAtkLosses > 0) RiskPalette.Crimson_FFFF8A80 else IvoryCardSurface.copy(alpha = 0.80f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${event.defenderName}: -${strings.digits(displayedDefLosses)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (displayedDefLosses > 0) RiskPalette.Emerald_FF7BE8B7 else IvoryCardSurface.copy(alpha = 0.80f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (report.conquered && isFinalVolley) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = ImperialJade,
                            border = BorderStroke(1.dp, BurnishedGoldBright),
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { alpha = 0.25f + 0.75f * resultReveal.value },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Default.Flag, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "${strings.conqueredBanner} $toName",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else if (report.wasBlitz && isFinalVolley && activeRound != null) {
                        val stopReason = when {
                            report.requestedMaxRounds != null &&
                                report.roundsFought >= report.requestedMaxRounds &&
                                activeRound.attackerArmiesAfter > 1 ->
                                strings.quickRollCompletedRollsBanner(report.roundsFought, report.requestedMaxRounds)
                            activeRound.attackerArmiesAfter <= 1 -> strings.quickRollOutOfTroopsBanner
                            else -> strings.quickRollGarrisonFloorBanner
                        }
                        val isOutOfTroops = activeRound.attackerArmiesAfter <= 1
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (isOutOfTroops) LacquerRed.copy(alpha = 0.72f) else RiskPalette.Amber_FF3A2A1C,
                            border = BorderStroke(1.dp, if (isOutOfTroops) RiskPalette.Crimson_FFFF8A80 else BurnishedGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { alpha = 0.25f + 0.75f * resultReveal.value }
                                .testTag("risk_battle_overlay_blitz_stop_banner"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = stopReason,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // 5. Slim Brass Resolution Countdown Bar (tracks volley progression then handoff into on-map cannon animation)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(RiskPalette.Mahogany_FF2B1C16),
                ) {
                    val fillFraction = when {
                        isFinalLanded -> 0.55f + handoffProgress.value * 0.45f
                        isMultiVolley -> {
                            val completed = currentVolleyIdx.toFloat() + tumbleProgress.value
                            (completed / simulatedVolleys.size.toFloat()) * 0.55f
                        }
                        else -> tumbleProgress.value * 0.55f
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillFraction.coerceIn(0f, 1f))
                            .height(3.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(LacquerRed, BurnishedGoldBright, ImperialJade)
                                )
                            ),
                    )
                }
            }
        }
}

@Composable
private fun DiceFaceValueChip(
    label: String,
    isWinner: Boolean,
    isLoser: Boolean,
    isAttacker: Boolean,
    revealAlpha: Float,
    isDropped: Boolean = false,
    compact: Boolean = false,
) {
    val bg = when {
        isDropped -> RiskPalette.Navy_FF1A2024
        isWinner -> if (isAttacker) BurnishedGold else RiskPalette.Cobalt_FF2866AE
        isLoser -> RiskPalette.Mahogany_FF2A1D19
        else -> RiskPalette.Jade_FF1F2B24
    }
    val fg = when {
        isDropped -> IvoryCardSurface.copy(alpha = 0.48f)
        isWinner && isAttacker -> MahoganyInk
        isWinner -> IvoryCardSurface
        isLoser -> IvoryCardSurface.copy(alpha = 0.58f)
        else -> BurnishedGoldBright
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg,
        border = BorderStroke(
            width = if (isWinner && !isDropped) 1.dp else 0.7.dp,
            color = when {
                isDropped -> IvoryCardSurface.copy(alpha = 0.22f)
                isWinner -> BurnishedGoldBright
                else -> BurnishedGold.copy(alpha = 0.35f)
            },
        ),
        modifier = Modifier.graphicsLayer { alpha = if (isDropped) revealAlpha * 0.72f else revealAlpha },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isDropped) FontWeight.SemiBold else FontWeight.Black,
                fontSize = if (compact) 9.5.sp else 10.sp,
                textDecoration = if (isDropped) TextDecoration.LineThrough else TextDecoration.None,
            ),
            color = fg,
            modifier = Modifier.padding(horizontal = if (compact) 5.dp else 7.dp, vertical = 1.dp),
        )
    }
}

/**
 * Custom 3D-styled tabletop Risk die cube rendered with:
 * - Real 3D camera perspective (`rotationX`, `rotationY`, `rotationZ`, `cameraDistance`)
 * - 3-bounce damped parabolic jump arc with height-reactive ground shadow
 * - Extruded 3D side & bottom beveled cube facets that shift dynamically with tilt angle
 * - Enameled crimson (Attacker) or cobalt (Defender) sheen, recessed concave face dish,
 *   carved 3D pips, bonus `+1` airfield crest, and landing impact shock ring
 *
 * Reusable across the app (battle overlay, preparation dice roll-off, previews). Drive the roll by
 * animating `tumbleProgress` from `0f` (airborne, spinning) to `1f` (landed); pass
 * `isLanded = tumbleProgress >= 0.98f && shuffleTick == 0`, `isWinner`/`isLoser` only for the
 * pairwise comparison badges, and leave the defaults for a plain roll. `value` is the final face
 * while `tumbleProgress < 1f`; callers that shuffle faces mid-air can pass a temporary value.
 */
@Composable
fun Risk3DTumblingDie(
    value: Int,
    isAttacker: Boolean,
    dieIndex: Int,
    tumbleProgress: Float,
    isLanded: Boolean,
    isWinner: Boolean,
    isLoser: Boolean,
    isManualDrop: Boolean,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    outerPad: Dp = 6.dp,
    isExtraDie: Boolean = false,
    isDropped: Boolean = false,
    plusOneBonus: Int = 0,
    plusOneRevealAlpha: Float = 1f,
    plusOneTag: String? = null,
) {
    val density = LocalDensity.current.density

    // Stagger each die slightly so the throw looks organic rather than robotic
    val stagger = (dieIndex * 0.07f).coerceAtMost(0.22f)
    val localT = ((tumbleProgress - stagger) / (1f - stagger)).coerceIn(0f, 1f)
    val remaining = (1f - localT)

    // 3 damped tabletop bounces: big initial arc -> medium bounce -> quick micro-settle
    val bounceHeightDp = if (localT >= 0.995f) {
        0f
    } else {
        val maxLift = if (isManualDrop) 16f else 24f
        val env = remaining * remaining
        val wave = abs(sin(localT * PI.toFloat() * (if (isManualDrop) 1.5f else 2.5f)))
        maxLift * env * wave
    }

    // Horizontal toss sweep: Attacker dice enter from left, Defender dice from right (capped for 4v4 trays)
    val throwSign = if (isAttacker) -1f else 1f
    val slideOffsetDp = throwSign * (if (isManualDrop) 10f else 16f) * remaining * remaining

    // Multi-axis 3D rotations decaying cleanly into a crisp resting tabletop angle (0, 0, slight organic yaw)
    val restYaw = if (isAttacker) (dieIndex - 1.5f) * 1.8f else (1.5f - dieIndex) * 1.8f
    val spinCycles = if (isManualDrop) 180f else (360f + dieIndex * 90f)
    val rotX = if (localT >= 0.995f) 0f else (spinCycles * remaining * remaining) * (if (dieIndex % 2 == 0) 1f else -1f)
    val rotY = if (localT >= 0.995f) 0f else ((spinCycles * 0.85f) * remaining * remaining) * throwSign
    val rotZ = if (localT >= 0.995f) restYaw else restYaw + (140f * remaining * remaining * throwSign)

    // Impact ring flashes right as the die hits its final settle (localT in 0.82..1.0)
    val impactPulse = ((localT - 0.82f) / 0.18f).coerceIn(0f, 1f)

    // Dim dropped extra dice after landing; dim losing kept dice subtly so winners pop
    val dieAlpha = when {
        isLanded && isDropped -> 0.48f
        isLanded && isLoser -> 0.74f
        else -> 1f
    }
    val liftScale = 1f + (bounceHeightDp / 95f)

    val desc = if (isAttacker) "Attacker 3D die $value" else "Defender 3D die $value"

    Box(
        modifier = modifier
            .size(size + outerPad)
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        // Layer 1: Dynamic Ground Shadow & Landing Impact Ring on the Felt Tray
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cubePx = size.toPx()
            val centerX = this.size.width * 0.5f + slideOffsetDp.dp.toPx()
            val baseBottomY = this.size.height * 0.5f + cubePx * 0.36f
            val liftPx = bounceHeightDp.dp.toPx()

            // Shadow spreads, shifts slightly away, and softens as the die leaps upward
            val shadowRadiusX = cubePx * (0.46f + (bounceHeightDp / 85f))
            val shadowRadiusY = cubePx * (0.18f + (bounceHeightDp / 140f))
            val shadowAlpha = (0.56f - (bounceHeightDp / 55f)).coerceIn(0.14f, 0.56f) * dieAlpha
            val shadowCenter = Offset(
                x = centerX + liftPx * 0.22f,
                y = baseBottomY + liftPx * 0.18f,
            )

            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = shadowAlpha),
                        Color.Black.copy(alpha = shadowAlpha * 0.45f),
                        Color.Transparent,
                    ),
                    center = shadowCenter,
                    radius = shadowRadiusX.coerceAtLeast(1f),
                ),
                topLeft = Offset(shadowCenter.x - shadowRadiusX, shadowCenter.y - shadowRadiusY),
                size = Size(shadowRadiusX * 2f, shadowRadiusY * 2f),
            )

            // Subtle brass tabletop impact shockwave on final touch-down
            if (impactPulse > 0f && impactPulse < 1f && !isDropped) {
                val ringRadius = cubePx * (0.45f + impactPulse * 0.36f)
                val ringAlpha = (1f - impactPulse) * 0.55f
                drawCircle(
                    color = BurnishedGoldBright.copy(alpha = ringAlpha),
                    radius = ringRadius,
                    center = Offset(centerX, this.size.height * 0.5f + 2.dp.toPx()),
                    style = Stroke(width = 1.4.dp.toPx()),
                )
            }
        }

        // Layer 2: 3D Extruded Perspective Cube
        Canvas(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    cameraDistance = 12f * density
                    translationX = slideOffsetDp * density
                    translationY = -bounceHeightDp * density
                    rotationX = rotX
                    rotationY = rotY
                    rotationZ = rotZ
                    scaleX = liftScale
                    scaleY = liftScale
                    alpha = dieAlpha
                },
        ) {
            draw3DCubeFace(
                value = value,
                isAttacker = isAttacker,
                rotXDeg = rotX,
                rotYDeg = rotY,
                isWinningHalo = isLanded && isWinner && !isDropped,
                isBonusRim = !isLanded && isExtraDie,
            )
        }

        // Layer 3: Airfield +1 crest overlay on highest boosted die once landed
        if (plusOneBonus > 0) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = BurnishedGoldBright,
                border = BorderStroke(0.8.dp, MahoganyInk),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .graphicsLayer { alpha = plusOneRevealAlpha }
                    .let { if (plusOneTag != null) it.testTag(plusOneTag) else it },
            ) {
                Text(
                    text = "+$plusOneBonus",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                    ),
                    color = MahoganyInk,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.dp),
                )
            }
        }
    }
}

private fun DrawScope.draw3DCubeFace(
    value: Int,
    isAttacker: Boolean,
    rotXDeg: Float,
    rotYDeg: Float,
    isWinningHalo: Boolean,
    isBonusRim: Boolean = false,
) {
    val w = size.width
    val h = size.height

    // Resting 3D tabletop bevel depth + tilt-reactive dynamic extrusion
    val tiltXRad = (rotXDeg % 360f) * (PI.toFloat() / 180f)
    val tiltYRad = (rotYDeg % 360f) * (PI.toFloat() / 180f)
    val extrudeX = (w * 0.11f + sin(tiltYRad) * w * 0.08f).coerceIn(-w * 0.18f, w * 0.18f)
    val extrudeY = (h * 0.13f + sin(tiltXRad) * h * 0.07f).coerceIn(h * 0.05f, h * 0.20f)

    // Front face rect shifted slightly up-left so extruded 3D right & bottom faces stay cleanly inside bounds
    val faceW = w - abs(extrudeX) - 2.dp.toPx()
    val faceH = h - extrudeY - 2.dp.toPx()
    val faceLeft = if (extrudeX >= 0f) 1.dp.toPx() else (1.dp.toPx() - extrudeX)
    val faceTop = 1.dp.toPx()
    val faceRight = faceLeft + faceW
    val faceBottom = faceTop + faceH
    val corner = faceW * 0.20f

    // Rich tabletop enamel palettes
    val lightFace = if (isAttacker) RiskPalette.Crimson_FFD63232 else RiskPalette.Cobalt_FF3373BC
    val midFace = if (isAttacker) RiskPalette.Crimson_FFA61A1A else RiskPalette.Cobalt_FF1D4E89
    val darkFace = if (isAttacker) RiskPalette.Mahogany_FF6B0E0E else RiskPalette.Navy_FF103159
    val sideFacetColor = if (isAttacker) RiskPalette.Mahogany_FF5A0A0A else RiskPalette.Navy_FF0D284A
    val bottomFacetColor = if (isAttacker) RiskPalette.Mahogany_FF3E0606 else RiskPalette.Navy_FF081A33

    // 1. Extruded 3D Side Facet (right or left depending on tilt)
    val sidePath = Path().apply {
        if (extrudeX >= 0f) {
            moveTo(faceRight - corner * 0.35f, faceTop + corner * 0.35f)
            lineTo(faceRight + extrudeX, faceTop + extrudeY + corner * 0.35f)
            lineTo(faceRight + extrudeX, faceBottom + extrudeY - corner * 0.45f)
            lineTo(faceRight - corner * 0.35f, faceBottom - corner * 0.25f)
            close()
        } else {
            moveTo(faceLeft + corner * 0.35f, faceTop + corner * 0.35f)
            lineTo(faceLeft + extrudeX, faceTop + extrudeY + corner * 0.35f)
            lineTo(faceLeft + extrudeX, faceBottom + extrudeY - corner * 0.45f)
            lineTo(faceLeft + corner * 0.35f, faceBottom - corner * 0.25f)
            close()
        }
    }
    drawPath(path = sidePath, color = sideFacetColor)

    // 2. Extruded 3D Bottom Facet (gives unmistakable physical block thickness)
    val bottomPath = Path().apply {
        moveTo(faceLeft + corner * 0.45f, faceBottom - corner * 0.15f)
        lineTo(faceRight - corner * 0.35f, faceBottom - corner * 0.15f)
        lineTo(faceRight + extrudeX - corner * 0.30f, faceBottom + extrudeY)
        lineTo(faceLeft + extrudeX + corner * 0.45f, faceBottom + extrudeY)
        close()
    }
    drawPath(path = bottomPath, color = bottomFacetColor)

    // Extruded back-corner rounded cap so corners join smoothly
    drawRoundRect(
        color = bottomFacetColor,
        topLeft = Offset(faceLeft + extrudeX, faceTop + extrudeY),
        size = Size(faceW, faceH),
        cornerRadius = CornerRadius(corner, corner),
    )

    // 3. Victory Gold Outer Aura (only after landing on winning dice)
    if (isWinningHalo) {
        drawRoundRect(
            color = BurnishedGoldBright.copy(alpha = 0.42f),
            topLeft = Offset(faceLeft - 2.dp.toPx(), faceTop - 2.dp.toPx()),
            size = Size(faceW + 4.dp.toPx(), faceH + 4.dp.toPx()),
            cornerRadius = CornerRadius(corner + 2.dp.toPx(), corner + 2.dp.toPx()),
            style = Stroke(width = 2.2.dp.toPx()),
        )
    }

    // 4. Front 3D Beveled Enamel Face with Tilt-Shifting Specular Gradient
    val glossShift = (cos(tiltXRad + tiltYRad) * faceW * 0.14f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(lightFace, midFace, darkFace),
            start = Offset(faceLeft + glossShift, faceTop),
            end = Offset(faceRight, faceBottom),
        ),
        topLeft = Offset(faceLeft, faceTop),
        size = Size(faceW, faceH),
        cornerRadius = CornerRadius(corner, corner),
    )

    // Classic milled circular face concavity (authentic tabletop resin die look)
    val faceCenter = Offset(faceLeft + faceW * 0.5f, faceTop + faceH * 0.5f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.14f),
                Color.Transparent,
                Color.White.copy(alpha = 0.10f),
            ),
            center = faceCenter,
            radius = faceW * 0.44f,
        ),
        radius = faceW * 0.44f,
        center = faceCenter,
    )

    // Diagonal glass/lacquer specular glint across top-left rim
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.42f),
                Color.White.copy(alpha = 0.08f),
                Color.Transparent,
            ),
            start = Offset(faceLeft, faceTop),
            end = Offset(faceLeft + faceW * 0.65f, faceTop + faceH * 0.65f),
        ),
        topLeft = Offset(faceLeft + 1.dp.toPx(), faceTop + 1.dp.toPx()),
        size = Size(faceW - 2.dp.toPx(), faceH - 2.dp.toPx()),
        cornerRadius = CornerRadius(corner * 0.88f, corner * 0.88f),
    )

    // Crisp beveled rim border
    drawRoundRect(
        color = when {
            isWinningHalo -> BurnishedGoldBright
            isBonusRim -> BurnishedGoldBright.copy(alpha = 0.88f)
            else -> IvoryCardSurface.copy(alpha = 0.48f)
        },
        topLeft = Offset(faceLeft, faceTop),
        size = Size(faceW, faceH),
        cornerRadius = CornerRadius(corner, corner),
        style = Stroke(width = if (isWinningHalo || isBonusRim) 1.6.dp.toPx() else 1.dp.toPx()),
    )

    // 5. Recessed 3D Carved Pips (socket shadow + warm ivory dot + inner gleam)
    val pipRadius = faceW * 0.095f
    val c1 = 0.27f
    val c2 = 0.50f
    val c3 = 0.73f
    val coords = when (value.coerceIn(1, 6)) {
        1 -> listOf(c2 to c2)
        2 -> listOf(c1 to c1, c3 to c3)
        3 -> listOf(c1 to c1, c2 to c2, c3 to c3)
        4 -> listOf(c1 to c1, c3 to c1, c1 to c3, c3 to c3)
        5 -> listOf(c1 to c1, c3 to c1, c2 to c2, c1 to c3, c3 to c3)
        else -> listOf(c1 to c1, c3 to c1, c1 to c2, c3 to c2, c1 to c3, c3 to c3)
    }

    val pipFill = if (isAttacker) RiskPalette.Ivory_FFFFF8E7 else RiskPalette.Ivory_FFF3F8FF
    coords.forEach { (nx, ny) ->
        val px = faceLeft + faceW * nx
        val py = faceTop + faceH * ny
        // Carved socket shadow (top-left)
        drawCircle(
            color = Color.Black.copy(alpha = 0.42f),
            radius = pipRadius * 1.08f,
            center = Offset(px - 0.6.dp.toPx(), py - 0.6.dp.toPx()),
        )
        // Main recessed ivory pip
        drawCircle(
            color = pipFill,
            radius = pipRadius,
            center = Offset(px, py),
        )
        // Subtle inner rim highlight (bottom-right)
        drawCircle(
            color = Color.White.copy(alpha = 0.65f),
            radius = pipRadius * 0.36f,
            center = Offset(px + pipRadius * 0.25f, py + pipRadius * 0.25f),
        )
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
