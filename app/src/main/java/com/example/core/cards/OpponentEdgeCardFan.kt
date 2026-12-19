package com.example.core.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.theme.ShelemPalette
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Shared sizing & arch metrics for opponent edge card fans so [OpponentEdgeCardFan]
 * and [PlacedOpponentEdgeFan] stay tightly synchronized behind profile plaques.
 */
data class EdgeFanDimensions(
    val cardW: Dp,
    val cardH: Dp,
    val maxSpanDp: Dp,
    val minStepDp: Dp,
    val maxStepDp: Dp,
    val archDepthDp: Dp,
    val edgeTuckDp: Dp,
    val boxW: Dp,
    val boxH: Dp,
)

fun computeEdgeFanDimensions(
    edgeSide: OpponentEdgeSide,
    compact: Boolean,
): EdgeFanDimensions {
    val cardW: Dp = if (compact) 16.dp else 19.dp
    val cardH: Dp = if (compact) 23.dp else 27.dp
    val isVerticalEdge = edgeSide == OpponentEdgeSide.LEFT || edgeSide == OpponentEdgeSide.RIGHT
    val maxSpanDp = when {
        isVerticalEdge -> if (compact) 74.dp else 90.dp
        edgeSide == OpponentEdgeSide.TOP_LEFT || edgeSide == OpponentEdgeSide.TOP_RIGHT -> if (compact) 70.dp else 84.dp
        else -> if (compact) 82.dp else 98.dp
    }
    val boxW = if (isVerticalEdge) cardH + 8.dp else maxSpanDp + 10.dp
    val boxH = if (isVerticalEdge) maxSpanDp + 10.dp else cardH + 8.dp
    return EdgeFanDimensions(
        cardW = cardW,
        cardH = cardH,
        maxSpanDp = maxSpanDp,
        minStepDp = if (compact) 3.2.dp else 4.dp,
        maxStepDp = if (compact) 7.5.dp else 9.dp,
        archDepthDp = if (compact) 3.5.dp else 5.dp,
        edgeTuckDp = if (compact) 7.dp else 8.dp,
        boxW = boxW,
        boxH = boxH,
    )
}

/**
 * Renders an opponent's remaining cards visually as a tight, arched fan of ornate Persian filigree
 * miniature card backs tucked cleanly behind their compact profile badge.
 *
 * Shows up to 14 individual card backs (exact 1:1 count for standard 7–13 card hands) plus a crisp
 * miniature `+N` overflow badge if a player holds more than 14 cards (e.g., stacked Haft Khabis 7s).
 */
@Composable
fun OpponentEdgeCardFan(
    cardCount: Int,
    edgeSide: OpponentEdgeSide,
    deckSkin: GuildDeckSkin,
    seatIndex: Int,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    if (cardCount <= 0) return

    val maxVisible = 14
    val visibleCount = cardCount.coerceAtMost(maxVisible)
    val overflowCount = (cardCount - maxVisible).coerceAtLeast(0)

    val dims = computeEdgeFanDimensions(edgeSide = edgeSide, compact = compact)
    val density = LocalDensity.current

    val stepDp = if (visibleCount <= 1) {
        0.dp
    } else {
        val raw = (dims.maxSpanDp - dims.cardW) / (visibleCount - 1)
        raw.coerceIn(dims.minStepDp, dims.maxStepDp)
    }

    val spanPx = with(density) { (stepDp * (visibleCount - 1)).toPx() }
    val cardHPx = with(density) { dims.cardH.toPx() }
    val archDepthPx = with(density) { dims.archDepthDp.toPx() }
    val fanSpring = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )
    }

    Box(
        modifier = modifier
            .size(width = dims.boxW, height = dims.boxH)
            .testTag("opponent_edge_hand_$seatIndex"),
        contentAlignment = Alignment.Center,
    ) {
        for (i in 0 until visibleCount) {
            val norm = if (visibleCount <= 1) 0f else (i.toFloat() / (visibleCount - 1).toFloat()) * 2f - 1f
            val archCurve = (1f - norm * norm)
            val linearOffset = norm * (spanPx * 0.5f)
            val baseTuckPx = cardHPx * 0.22f

            val targetDx: Float
            val targetDy: Float
            val targetRotDeg: Float
            when (edgeSide) {
                OpponentEdgeSide.TOP -> {
                    targetDx = linearOffset
                    targetDy = archCurve * archDepthPx - baseTuckPx
                    targetRotDeg = -norm * 9.5f
                }
                OpponentEdgeSide.TOP_LEFT -> {
                    targetDx = linearOffset
                    targetDy = archCurve * archDepthPx - baseTuckPx
                    targetRotDeg = -norm * 9f - 3f
                }
                OpponentEdgeSide.TOP_RIGHT -> {
                    targetDx = linearOffset
                    targetDy = archCurve * archDepthPx - baseTuckPx
                    targetRotDeg = -norm * 9f + 3f
                }
                OpponentEdgeSide.LEFT -> {
                    targetDx = archCurve * archDepthPx - baseTuckPx
                    targetDy = linearOffset
                    targetRotDeg = 90f + norm * 9.5f
                }
                OpponentEdgeSide.RIGHT -> {
                    targetDx = -archCurve * archDepthPx + baseTuckPx
                    targetDy = linearOffset
                    targetRotDeg = -90f - norm * 9.5f
                }
            }

            // Zero-recomposition GPU-layer fan pose: 1 Animatable per card, read ONLY inside graphicsLayer.
            val poseRef = remember(seatIndex, i) { floatArrayOf(targetDx, targetDy, targetRotDeg, targetDx, targetDy, targetRotDeg) }
            val fanAnim = remember(seatIndex, i) { Animatable(1f) }
            LaunchedEffect(targetDx, targetDy, targetRotDeg) {
                val t = fanAnim.value
                val curX = poseRef[0] + (poseRef[3] - poseRef[0]) * t
                val curY = poseRef[1] + (poseRef[4] - poseRef[1]) * t
                val curR = poseRef[2] + (poseRef[5] - poseRef[2]) * t
                if (abs(curX - targetDx) > 0.5f || abs(curY - targetDy) > 0.5f || abs(curR - targetRotDeg) > 0.1f) {
                    poseRef[0] = curX
                    poseRef[1] = curY
                    poseRef[2] = curR
                    poseRef[3] = targetDx
                    poseRef[4] = targetDy
                    poseRef[5] = targetRotDeg
                    fanAnim.snapTo(0f)
                    fanAnim.animateTo(1f, animationSpec = fanSpring)
                }
            }

            Box(
                modifier = Modifier
                    .zIndex(i.toFloat())
                    .graphicsLayer {
                        val t = fanAnim.value
                        translationX = poseRef[0] + (poseRef[3] - poseRef[0]) * t
                        translationY = poseRef[1] + (poseRef[4] - poseRef[1]) * t
                        rotationZ = poseRef[2] + (poseRef[5] - poseRef[2]) * t
                    },
            ) {
                ShelemCardBack(
                    deckSkin = deckSkin,
                    width = dims.cardW,
                    height = dims.cardH,
                )
            }
        }

        if (overflowCount > 0) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ShelemPalette.HudPillDark,
                border = BorderStroke(1.dp, ShelemPalette.LegalGlowGold),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .zIndex(20f),
            ) {
                Text(
                    text = "+$overflowCount",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                    ),
                    color = ShelemPalette.LegalGlowGold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
        }
    }
}

/**
 * Computes the screen-edge center coordinate [Offset] where an [OpponentEdgeCardFan] should be
 * placed so it hugs the exact screen border right behind/beside its opponent's seat plaque.
 */
fun computeEdgeFanCenter(
    edgeSide: OpponentEdgeSide,
    seatCenterX: Float,
    seatCenterY: Float,
    stageW: Float,
    stageH: Float,
    fanPeekPx: Float,
): Offset = when (edgeSide) {
    OpponentEdgeSide.LEFT -> Offset(
        x = fanPeekPx * 0.36f,
        y = seatCenterY.coerceIn(fanPeekPx * 2.0f, (stageH - fanPeekPx * 2.0f).coerceAtLeast(fanPeekPx * 2.0f)),
    )
    OpponentEdgeSide.RIGHT -> Offset(
        x = stageW - fanPeekPx * 0.36f,
        y = seatCenterY.coerceIn(fanPeekPx * 2.0f, (stageH - fanPeekPx * 2.0f).coerceAtLeast(fanPeekPx * 2.0f)),
    )
    OpponentEdgeSide.TOP, OpponentEdgeSide.TOP_LEFT, OpponentEdgeSide.TOP_RIGHT -> Offset(
        x = seatCenterX.coerceIn(fanPeekPx * 2.2f, (stageW - fanPeekPx * 2.2f).coerceAtLeast(fanPeekPx * 2.2f)),
        y = fanPeekPx * 0.36f,
    )
}

/**
 * Self-positioned wrapper around [OpponentEdgeCardFan] that hugs the exact top, left, or right
 * border of a card-table stage tucked cleanly behind the opponent's compact seat plaque.
 */
@Composable
fun PlacedOpponentEdgeFan(
    cardCount: Int,
    edgeSide: OpponentEdgeSide,
    seatCenterX: Float,
    seatCenterY: Float,
    stageW: Float,
    stageH: Float,
    deckSkin: GuildDeckSkin,
    seatIndex: Int,
    compact: Boolean,
    zOrder: Float = 14f,
    seatPlaqueHeightPx: Float? = null,
) {
    if (cardCount <= 0) return
    val density = LocalDensity.current
    val dims = computeEdgeFanDimensions(edgeSide = edgeSide, compact = compact)
    val boxWPx = with(density) { dims.boxW.toPx() }
    val boxHPx = with(density) { dims.boxH.toPx() }
    val tuckPx = with(density) { dims.edgeTuckDp.toPx() }

    val xPx = when (edgeSide) {
        OpponentEdgeSide.LEFT -> -tuckPx
        OpponentEdgeSide.RIGHT -> stageW - boxWPx + tuckPx
        else -> (seatCenterX - boxWPx * 0.5f).coerceIn(2f, (stageW - boxWPx - 2f).coerceAtLeast(2f))
    }
    val topY = if (seatPlaqueHeightPx != null) {
        val plaqueTop = seatCenterY - seatPlaqueHeightPx * 0.5f
        val anchored = plaqueTop - boxHPx + tuckPx
        val maxTopY = (stageH - boxHPx - 2f).coerceAtLeast(2f)
        maxOf(-tuckPx, anchored).coerceAtMost(maxTopY)
    } else {
        -tuckPx
    }
    val yPx = when (edgeSide) {
        OpponentEdgeSide.LEFT, OpponentEdgeSide.RIGHT ->
            (seatCenterY - boxHPx * 0.5f).coerceIn(2f, (stageH - boxHPx - 2f).coerceAtLeast(2f))
        else -> topY
    }

    OpponentEdgeCardFan(
        cardCount = cardCount,
        edgeSide = edgeSide,
        deckSkin = deckSkin,
        seatIndex = seatIndex,
        compact = compact,
        modifier = Modifier
            .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
            .zIndex(zOrder),
    )
}
