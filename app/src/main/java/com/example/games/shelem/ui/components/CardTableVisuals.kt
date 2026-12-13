package com.example.games.shelem.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.getValue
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
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Screen-edge orientation for an opponent's visible face-down fanned hand.
 */
enum class OpponentEdgeSide {
    TOP,
    LEFT,
    RIGHT,
    TOP_LEFT,
    TOP_RIGHT,
}

/**
 * Maps a seat's polar angle and side-gutter placement to the exact screen border
 * where its miniature face-down card fan should hug.
 */
fun edgeSideForSeat(angleRad: Double, isSideSeat: Boolean): OpponentEdgeSide {
    val cosA = cos(angleRad)
    return if (isSideSeat) {
        if (cosA >= 0.0) OpponentEdgeSide.RIGHT else OpponentEdgeSide.LEFT
    } else {
        when {
            cosA > 0.25 -> OpponentEdgeSide.TOP_RIGHT
            cosA < -0.25 -> OpponentEdgeSide.TOP_LEFT
            else -> OpponentEdgeSide.TOP
        }
    }
}

/**
 * Natural human wrist-flick throw easing: snappy release from the hand, velvety deceleration onto felt.
 */
val HumanCardThrowEasing: Easing = CubicBezierEasing(0.16f, 0.90f, 0.22f, 1.0f)

/**
 * Smooth gather-and-glide easing as won trick cards sweep cleanly into the winner's edge hand.
 */
val HumanCardSweepEasing: Easing = CubicBezierEasing(0.28f, 0.0f, 0.18f, 1.0f)

/**
 * Evaluated position, scale, wrist-spin angle, and opacity along a human-like card trajectory.
 */
data class CardFlightPose(
    val x: Float,
    val y: Float,
    val scale: Float,
    val rotationDeg: Float,
    val alpha: Float,
)

/**
 * Evaluates a curved quadratic Bézier human-like card toss with:
 * - Natural lateral arc bend (~15% of throw distance)
 * - Parabolic mid-flight altitude scale lift (`0.82x -> ~1.06x -> 1.00x`)
 * - Subtle wrist-spin rotation easing smoothly into [finalAngleDeg]
 */
fun computeCurvedTossPose(
    startX: Float,
    startY: Float,
    landX: Float,
    landY: Float,
    progress: Float,
    finalAngleDeg: Float,
    spinSign: Float = 1f,
    isWinnerHighlight: Boolean = false,
): CardFlightPose {
    val t = progress.coerceIn(0f, 1f)
    val inv = 1f - t
    val dx = landX - startX
    val dy = landY - startY
    val dist = hypot(dx, dy).coerceAtLeast(1f)

    // Lateral perpendicular curve + gentle upward hand-lift arc
    val perpX = (-dy / dist) * spinSign
    val perpY = (dx / dist) * spinSign
    val bend = (dist * 0.15f).coerceIn(6f, 44f)
    val liftY = -(dist * 0.055f).coerceIn(4f, 18f)

    val ctrlX = (startX + landX) * 0.5f + perpX * bend
    val ctrlY = (startY + landY) * 0.5f + perpY * bend + liftY

    val x = inv * inv * startX + 2f * inv * t * ctrlX + t * t * landX
    val y = inv * inv * startY + 2f * inv * t * ctrlY + t * t * landY

    val arcLift = sin(PI * t.toDouble()).toFloat()
    val settleScale = if (isWinnerHighlight) 1.05f else 1.0f
    val scale = (0.82f + (settleScale - 0.82f) * t) + 0.08f * arcLift

    val wristSpin = spinSign * 22f * inv.toDouble().pow(1.7).toFloat()
    val rot = finalAngleDeg + wristSpin

    val alpha = (0.72f + 0.28f * (t * 4.5f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
    return CardFlightPose(x = x, y = y, scale = scale, rotationDeg = rot, alpha = alpha)
}

/**
 * Evaluates a smooth curved gather-and-glide sweep from a card's resting pose into the winner's seat.
 */
fun computeCurvedSweepPose(
    fromX: Float,
    fromY: Float,
    targetX: Float,
    targetY: Float,
    centerX: Float,
    centerY: Float,
    sweepProgress: Float,
    baseAngleDeg: Float,
    baseScale: Float,
): CardFlightPose {
    val s = sweepProgress.coerceIn(0f, 1f)
    val inv = 1f - s

    // Pull briefly toward table center as cards gather, then glide briskly into the winner's edge hand
    val ctrlX = (fromX + centerX * 0.45f + targetX * 0.55f) * 0.5f
    val ctrlY = (fromY + centerY * 0.45f + targetY * 0.55f) * 0.5f

    val x = inv * inv * fromX + 2f * inv * s * ctrlX + s * s * targetX
    val y = inv * inv * fromY + 2f * inv * s * ctrlY + s * s * targetY

    val scale = (baseScale * (1f - 0.54f * s)).coerceAtLeast(0.35f)
    val rot = baseAngleDeg * (1f - s)
    val alpha = (1f - ((s - 0.56f) / 0.44f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
    return CardFlightPose(x = x, y = y, scale = scale, rotationDeg = rot, alpha = alpha)
}

/**
 * Compact edge-hugging 2–5 player table geometry modeled after Shelem's crisp perimeter layout,
 * reserving breathing room for each opponent's visible fanned edge hand AND compact profile plaque.
 */
data class CompactEdgeSeatPoint(
    val seatCenterX: Float,
    val seatCenterY: Float,
    val handAnchorX: Float,
    val handAnchorY: Float,
    val cardLandingX: Float,
    val cardLandingY: Float,
    val cardAngleDeg: Float,
    val angleRad: Double,
    val isSideSeat: Boolean,
    val edgeSide: OpponentEdgeSide,
    val plaqueWidthPx: Float,
    val plaqueHeightPx: Float,
)

data class CompactEdgeTableGeometry(
    val cx: Float,
    val cy: Float,
    val ringRx: Float,
    val ringRy: Float,
    val seats: List<CompactEdgeSeatPoint>,
)

fun standardSeatAngleDegrees(relativeOffset: Int, seatCount: Int): Double = when (seatCount) {
    2 -> if (relativeOffset == 0) 90.0 else -90.0
    3 -> when (relativeOffset) {
        0 -> 90.0
        1 -> -24.0
        else -> -156.0
    }
    5 -> when (relativeOffset) {
        0 -> 90.0
        1 -> 12.0
        2 -> -54.0
        3 -> -126.0
        else -> 168.0
    }
    in 6..10 -> if (relativeOffset == 0) {
        90.0
    } else {
        // Evenly spaced compact oval perimeter from lower-right (+20°) across top (-90°) to lower-left (-200°)
        val startDeg = 20.0
        val endDeg = -200.0
        val step = (endDeg - startDeg) / (seatCount - 2).coerceAtLeast(1).toDouble()
        startDeg + (relativeOffset - 1) * step
    }
    else -> when (relativeOffset) {
        0 -> 90.0
        1 -> 0.0
        2 -> -90.0
        else -> 180.0
    }
}

fun computeCompactEdgeTableGeometry(
    stageW: Float,
    stageH: Float,
    seatCount: Int,
    topSeatWPx: Float,
    topSeatHPx: Float,
    sideSeatWPx: Float,
    sideSeatHPx: Float,
    cardWPx: Float,
    cardHPx: Float,
    southPadPx: Float,
    edgeHandPeekPx: Float,
    clearancePx: Float,
): CompactEdgeTableGeometry {
    val edgeMargin = 4f
    val sideEdgeOffset = edgeHandPeekPx + edgeMargin
    val topEdgeOffset = edgeHandPeekPx + edgeMargin

    val sideGutter = (sideSeatWPx + sideEdgeOffset).coerceAtMost(stageW * 0.27f)
    val topGutter = (topSeatHPx + topEdgeOffset).coerceAtMost(stageH * 0.28f)
    val bottomGutter = southPadPx.coerceAtLeast(18f).coerceAtMost(stageH * 0.15f)

    val cx = stageW * 0.5f
    val clearInnerW = (stageW - sideGutter * 2f).coerceAtLeast(cardWPx * 2.0f)
    val clearInnerH = (stageH - topGutter - bottomGutter).coerceAtLeast(cardHPx * 1.55f)
    val cy = topGutter + clearInnerH * 0.50f

    val ringRx = (clearInnerW * 0.50f + sideSeatWPx * 0.08f).coerceAtMost(stageW * 0.44f)
    val ringRy = (clearInnerH * 0.48f)
        .coerceAtMost(ringRx * 1.12f)
        .coerceAtMost(stageH * 0.39f)
        .coerceAtLeast(cardHPx * 0.72f)

    val isOvalPerimeter = seatCount >= 6
    val maxCardRx = (clearInnerW * 0.50f - cardWPx * 0.50f - clearancePx).coerceAtLeast(cardWPx * 0.34f)
    val maxCardRy = (clearInnerH * 0.50f - cardHPx * 0.50f - clearancePx * 0.75f).coerceAtLeast(cardHPx * 0.26f)
    val cardRx = (ringRx * (if (isOvalPerimeter) 0.68f else 0.56f)).coerceAtMost(maxCardRx)
    val cardRy = (ringRy * (if (isOvalPerimeter) 0.64f else 0.54f)).coerceAtMost(maxCardRy).coerceAtMost(cardRx * 1.15f)

    val ovalTopY = topEdgeOffset + topSeatHPx * 0.5f
    val ovalBottomY = (stageH - bottomGutter * 0.45f).coerceAtLeast(ovalTopY + cardHPx * 1.4f)
    val ovalCenterY = (ovalTopY + ovalBottomY) * 0.5f
    val ovalRy = ((ovalBottomY - ovalTopY) * 0.5f).coerceAtLeast(cardHPx * 0.80f)
    val ovalRx = (stageW * 0.5f - sideSeatWPx * 0.5f - sideEdgeOffset).coerceAtLeast(cardWPx * 1.05f)

    val seats = (0 until seatCount).map { offset ->
        val rad = standardSeatAngleDegrees(offset, seatCount) * PI / 180.0
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val isSide = offset != 0 && abs(cosA) > (if (isOvalPerimeter) 0.64f else 0.58f)
        val edgeSide = edgeSideForSeat(rad, isSide)
        val pW = if (isSide) sideSeatWPx else topSeatWPx
        val pH = if (isSide) sideSeatHPx else topSeatHPx

        val seatCenterX = when {
            offset == 0 -> cx
            isOvalPerimeter -> (cx + cosA * ovalRx).coerceIn(pW * 0.5f + edgeMargin, stageW - pW * 0.5f - edgeMargin)
            isSide && cosA > 0f -> (stageW - pW * 0.5f - sideEdgeOffset).coerceAtLeast(cx + ringRx * 0.72f)
            isSide && cosA < 0f -> (pW * 0.5f + sideEdgeOffset).coerceAtMost(cx - ringRx * 0.72f)
            else -> (cx + cosA * (ringRx * 0.90f)).coerceIn(pW * 0.5f + edgeMargin, stageW - pW * 0.5f - edgeMargin)
        }
        val seatCenterY = when {
            offset == 0 -> (stageH - 6f).coerceIn(cy + ringRy * 0.74f, stageH)
            isOvalPerimeter -> (ovalCenterY + sinA * ovalRy).coerceIn(
                topEdgeOffset + pH * 0.5f,
                stageH - bottomGutter - pH * 0.30f,
            )
            isSide -> (cy + sinA * (ringRy * 0.86f)).coerceIn(
                topEdgeOffset + pH * 0.5f,
                stageH - bottomGutter - pH * 0.45f,
            )
            else -> (pH * 0.5f + topEdgeOffset).coerceAtMost(cy - ringRy * 0.78f)
        }

        // Exact edge-hand origin for cards thrown from or flying into this seat's fanned edge cards
        val handAnchorX = when {
            offset == 0 -> cx
            edgeSide == OpponentEdgeSide.RIGHT -> stageW - edgeHandPeekPx * 0.55f
            edgeSide == OpponentEdgeSide.LEFT -> edgeHandPeekPx * 0.55f
            else -> seatCenterX
        }
        val handAnchorY = when {
            offset == 0 -> stageH - 4f
            edgeSide == OpponentEdgeSide.RIGHT || edgeSide == OpponentEdgeSide.LEFT -> seatCenterY
            else -> edgeHandPeekPx * 0.55f
        }

        val landingX = cx + cosA * cardRx
        val landingY = cy + sinA * cardRy
        val angleDeg = when {
            offset == 0 -> -2f
            cosA > 0.25f -> (7f * cosA).coerceIn(3f, 8f)
            cosA < -0.25f -> (7f * cosA).coerceIn(-8f, -3f)
            else -> 2f
        }

        CompactEdgeSeatPoint(
            seatCenterX = seatCenterX,
            seatCenterY = seatCenterY,
            handAnchorX = handAnchorX,
            handAnchorY = handAnchorY,
            cardLandingX = landingX,
            cardLandingY = landingY,
            cardAngleDeg = angleDeg,
            angleRad = rad,
            isSideSeat = isSide,
            edgeSide = edgeSide,
            plaqueWidthPx = pW,
            plaqueHeightPx = pH,
        )
    }

    return CompactEdgeTableGeometry(cx = cx, cy = cy, ringRx = ringRx, ringRy = ringRy, seats = seats)
}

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
    deckSkin: ShelemDeckSkin,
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
    val fanSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    Box(
        modifier = modifier
            .size(width = dims.boxW, height = dims.boxH)
            .testTag("opponent_edge_hand_$seatIndex"),
        contentAlignment = Alignment.Center,
    ) {
        for (i in 0 until visibleCount) {
            val norm = if (visibleCount <= 1) 0f else (i.toFloat() / (visibleCount - 1).toFloat()) * 2f - 1f // -1..+1
            val archCurve = (1f - norm * norm) // 0 at ends, 1 at middle
            val linearOffset = norm * (spanPx * 0.5f)
            val baseTuckPx = cardHPx * 0.22f

            val (targetDx, targetDy, targetRotDeg) = when (edgeSide) {
                OpponentEdgeSide.TOP -> Triple(
                    linearOffset,
                    archCurve * archDepthPx - baseTuckPx,
                    -norm * 9.5f,
                )
                OpponentEdgeSide.TOP_LEFT -> Triple(
                    linearOffset,
                    archCurve * archDepthPx - baseTuckPx,
                    -norm * 9f - 3f,
                )
                OpponentEdgeSide.TOP_RIGHT -> Triple(
                    linearOffset,
                    archCurve * archDepthPx - baseTuckPx,
                    -norm * 9f + 3f,
                )
                OpponentEdgeSide.LEFT -> Triple(
                    archCurve * archDepthPx - baseTuckPx,
                    linearOffset,
                    90f + norm * 9.5f,
                )
                OpponentEdgeSide.RIGHT -> Triple(
                    -archCurve * archDepthPx + baseTuckPx,
                    linearOffset,
                    -90f - norm * 9.5f,
                )
            }

            val dx by animateFloatAsState(
                targetValue = targetDx,
                animationSpec = fanSpring,
                label = "edge_fan_dx_${seatIndex}_$i",
            )
            val dy by animateFloatAsState(
                targetValue = targetDy,
                animationSpec = fanSpring,
                label = "edge_fan_dy_${seatIndex}_$i",
            )
            val rotDeg by animateFloatAsState(
                targetValue = targetRotDeg,
                animationSpec = fanSpring,
                label = "edge_fan_rot_${seatIndex}_$i",
            )

            Box(
                modifier = Modifier
                    .offset { IntOffset(dx.roundToInt(), dy.roundToInt()) }
                    .zIndex(i.toFloat())
                    .graphicsLayer {
                        rotationZ = rotDeg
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
    deckSkin: ShelemDeckSkin,
    seatIndex: Int,
    compact: Boolean,
    zOrder: Float = 14f,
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
    val yPx = when (edgeSide) {
        OpponentEdgeSide.LEFT, OpponentEdgeSide.RIGHT ->
            (seatCenterY - boxHPx * 0.5f).coerceIn(2f, (stageH - boxHPx - 2f).coerceAtLeast(2f))
        else -> -tuckPx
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

