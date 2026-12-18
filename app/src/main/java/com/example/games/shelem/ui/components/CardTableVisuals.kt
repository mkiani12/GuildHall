package com.example.games.shelem.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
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
 * Shared snappy-silky motion timing constants across Shelem, Hokm, Hearts, and Haft Khabis.
 */
const val CARD_THROW_DURATION_MS: Int = 245
const val TRICK_SWEEP_DURATION_MS: Int = 320
const val TRICK_SWEEP_STAGGER_MS: Long = 22L
const val TRICK_HOLD_DURATION_MS: Long = 780L
const val TRICK_SWEEP_WAIT_MS: Long = 370L
const val DECK_DRAW_DURATION_MS: Int = 250

/**
 * Natural human wrist-flick throw easing: brisk, immediate release from the hand
 * with velvety exponential deceleration as the card settles onto the felt.
 */
val HumanCardThrowEasing: Easing = CubicBezierEasing(0.12f, 0.94f, 0.20f, 1.0f)

/**
 * Smooth gather-and-accelerate easing as won trick cards pull together into a packet
 * and glide decisively into the winner's edge hand.
 */
val HumanCardSweepEasing: Easing = CubicBezierEasing(0.32f, 0.02f, 0.14f, 1.0f)

/**
 * Evaluated position, scale, wrist-spin angle, 3D pitch lift, and opacity along a card trajectory.
 */
data class CardFlightPose(
    val x: Float,
    val y: Float,
    val scale: Float,
    val rotationDeg: Float,
    val alpha: Float,
    val rotationXDeg: Float = 0f,
)

/**
 * Evaluates a curved quadratic Bézier human-like card toss with:
 * - Natural lateral wrist-arc bend (~14% of throw distance)
 * - Smooth parabolic mid-flight altitude scale lift (`0.84x -> ~1.07x -> settleScale`)
 * - Subtle 3D perspective pitch (`rotationXDeg`) lifting off the hand and slapping flat onto felt
 * - Crisp wrist-spin rotation easing smoothly into [finalAngleDeg]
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
    val bend = (dist * 0.14f).coerceIn(6f, 40f)
    val liftY = -(dist * 0.06f).coerceIn(5f, 20f)

    val ctrlX = (startX + landX) * 0.5f + perpX * bend
    val ctrlY = (startY + landY) * 0.5f + perpY * bend + liftY

    val x = inv * inv * startX + 2f * inv * t * ctrlX + t * t * landX
    val y = inv * inv * startY + 2f * inv * t * ctrlY + t * t * landY

    val arcLift = sin(PI * t.toDouble()).toFloat()
    val settleScale = if (isWinnerHighlight) 1.06f else 1.0f
    val scale = (0.84f + (settleScale - 0.84f) * t) + 0.075f * arcLift

    // Subtle 3D perspective pitch: launches slightly pitched from the hand and flattens onto felt
    val rotationXDeg = (-15f * inv * inv) + (5f * arcLift * inv)

    val wristSpin = spinSign * 18f * inv.toDouble().pow(1.9).toFloat()
    val rot = finalAngleDeg + wristSpin

    val alpha = (0.78f + 0.22f * (t * 6f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
    return CardFlightPose(
        x = x,
        y = y,
        scale = scale,
        rotationDeg = rot,
        alpha = alpha,
        rotationXDeg = rotationXDeg,
    )
}

/**
 * Evaluates a two-stage choreographed trick collection sweep:
 * - Stage 1 (`0.00..0.38`): Cards briskly gather inward toward a tight aligned packet near
 *   center-winner vector with slight pickup lift and rotation alignment.
 * - Stage 2 (`0.38..1.00`): The gathered trick packet accelerates smoothly along a curved
 *   glide directly into the winner's edge hand, shrinking and dissolving seamlessly.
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
    val gatherPointX = centerX * 0.72f + targetX * 0.28f
    val gatherPointY = centerY * 0.72f + targetY * 0.28f

    if (s < 0.38f) {
        val g = (s / 0.38f).coerceIn(0f, 1f)
        // Smooth ease-out gather into a compact stack
        val easeG = 1f - (1f - g) * (1f - g)
        val x = fromX + (gatherPointX - fromX) * easeG
        val y = fromY + (gatherPointY - fromY) * easeG
        val pickupLift = sin(PI * g.toDouble()).toFloat()
        val scale = baseScale * (1f + 0.045f * pickupLift)
        val rot = baseAngleDeg * (1f - easeG * 0.85f)
        val rotX = 8f * pickupLift
        return CardFlightPose(
            x = x,
            y = y,
            scale = scale,
            rotationDeg = rot,
            alpha = 1f,
            rotationXDeg = rotX,
        )
    }

    val u = ((s - 0.38f) / 0.62f).coerceIn(0f, 1f)
    val invU = 1f - u
    // Gentle curved acceleration from gathered packet into the winner's seat
    val ctrlX = (gatherPointX + targetX) * 0.5f + (targetX - centerX) * 0.08f
    val ctrlY = (gatherPointY + targetY) * 0.5f - 10f
    val x = invU * invU * gatherPointX + 2f * invU * u * ctrlX + u * u * targetX
    val y = invU * invU * gatherPointY + 2f * invU * u * ctrlY + u * u * targetY

    val scale = (baseScale * (1f - 0.58f * u)).coerceAtLeast(0.36f)
    val rot = baseAngleDeg * 0.15f * invU
    val rotX = 10f * u
    val alpha = (1f - ((u - 0.58f) / 0.42f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
    return CardFlightPose(
        x = x,
        y = y,
        scale = scale,
        rotationDeg = rot,
        alpha = alpha,
        rotationXDeg = rotX,
    )
}

/**
 * Evaluates a brisk curved card-draw flight off a central stock deck into a player's edge hand.
 */
fun computeDeckDrawPose(
    stockX: Float,
    stockY: Float,
    targetX: Float,
    targetY: Float,
    progress: Float,
    fanIndex: Int = 0,
): CardFlightPose {
    val t = progress.coerceIn(0f, 1f)
    val inv = 1f - t
    val dx = targetX - stockX
    val dy = targetY - stockY
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    val sideSign = if (fanIndex % 2 == 0) 1f else -1f
    val perpX = (-dy / dist) * sideSign
    val perpY = (dx / dist) * sideSign
    val bend = (dist * 0.12f + (fanIndex % 3) * 6f).coerceIn(8f, 36f)

    val ctrlX = (stockX + targetX) * 0.5f + perpX * bend
    val ctrlY = (stockY + targetY) * 0.5f + perpY * bend - 12f

    val x = inv * inv * stockX + 2f * inv * t * ctrlX + t * t * targetX
    val y = inv * inv * stockY + 2f * inv * t * ctrlY + t * t * targetY

    val arcLift = sin(PI * t.toDouble()).toFloat()
    val scale = (0.76f + 0.14f * arcLift - 0.24f * t).coerceAtLeast(0.45f)
    val rot = sideSign * (14f * inv + 4f * (fanIndex % 3 - 1))
    val rotX = 12f * arcLift
    val alpha = (1f - ((t - 0.72f) / 0.28f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
    return CardFlightPose(
        x = x,
        y = y,
        scale = scale,
        rotationDeg = rot,
        alpha = alpha,
        rotationXDeg = rotX,
    )
}

/**
 * Compact edge-hugging 2–10 player table geometry modeled after Shelem's crisp perimeter layout,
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

/**
 * Resolved landing center and resting angle for a single played card on the table.
 */
data class TrickCardSlot(
    val centerX: Float,
    val centerY: Float,
    val angleDeg: Float,
)

/**
 * Guaranteed collision-free layout for all played trick cards inside the clear inner carpet arena.
 */
data class NonOverlappingTrickLayout(
    val cardWPx: Float,
    val cardHPx: Float,
    val slots: List<TrickCardSlot>,
    val usesGridFormation: Boolean,
)

data class CompactEdgeTableGeometry(
    val cx: Float,
    val cy: Float,
    val ringRx: Float,
    val ringRy: Float,
    val seats: List<CompactEdgeSeatPoint>,
    val fittedCardWPx: Float = 0f,
    val fittedCardHPx: Float = 0f,
    val arenaLeft: Float = 0f,
    val arenaTop: Float = 0f,
    val arenaRight: Float = 0f,
    val arenaBottom: Float = 0f,
    val usesGridFormation: Boolean = false,
)

/**
 * Axis-aligned bounding footprint (width, height) of a card rotated by [angleDeg] and scaled by [scale].
 */
fun cardRotatedFootprint(
    cardWPx: Float,
    cardHPx: Float,
    angleDeg: Float,
    scale: Float = 1f,
): Pair<Float, Float> {
    val rad = abs(angleDeg) * PI / 180.0
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    return ((cardWPx * c + cardHPx * s) * scale) to ((cardWPx * s + cardHPx * c) * scale)
}

/**
 * Returns true if any two played-card slots intersect or violate [minGapPx] clearance at [maxScale].
 */
fun trickSlotsHaveOverlap(
    slots: List<TrickCardSlot>,
    cardWPx: Float,
    cardHPx: Float,
    minGapPx: Float,
    maxScale: Float = 1.05f,
): Boolean {
    for (i in slots.indices) {
        val a = slots[i]
        val (aw, ah) = cardRotatedFootprint(cardWPx, cardHPx, a.angleDeg, maxScale)
        for (j in i + 1 until slots.size) {
            val b = slots[j]
            val (bw, bh) = cardRotatedFootprint(cardWPx, cardHPx, b.angleDeg, maxScale)
            val neededX = (aw + bw) * 0.5f + minGapPx
            val neededY = (ah + bh) * 0.5f + minGapPx
            if (abs(a.centerX - b.centerX) < neededX && abs(a.centerY - b.centerY) < neededY) {
                return true
            }
        }
    }
    return false
}

private data class GridFormation(
    val numCols: Int,
    val numRows: Int,
    val coords: List<Pair<Float, Float>>, // indexed by relativeOffset (0 = South/Viewer, CCW)
)

private fun candidateGridFormations(seatCount: Int): List<GridFormation> = when (seatCount) {
    2 -> listOf(
        GridFormation(1, 2, listOf(0f to 1f, 0f to 0f)),
        GridFormation(2, 1, listOf(0f to 0f, 1f to 0f)),
    )
    3 -> listOf(
        GridFormation(2, 2, listOf(0.5f to 1f, 1f to 0f, 0f to 0f)),
        GridFormation(3, 1, listOf(1f to 0f, 2f to 0f, 0f to 0f)),
    )
    4 -> listOf(
        GridFormation(3, 2, listOf(1f to 1f, 2f to 0.5f, 1f to 0f, 0f to 0.5f)),
        GridFormation(2, 2, listOf(0f to 1f, 1f to 1f, 1f to 0f, 0f to 0f)),
        GridFormation(4, 1, listOf(1f to 0f, 2f to 0f, 3f to 0f, 0f to 0f)),
    )
    5 -> listOf(
        GridFormation(3, 2, listOf(1f to 1f, 2f to 1f, 1.5f to 0f, 0.5f to 0f, 0f to 1f)),
        GridFormation(5, 1, listOf(2f to 0f, 3f to 0f, 4f to 0f, 0f to 0f, 1f to 0f)),
    )
    6 -> listOf(
        // 3x2 compass formation: [4, 3, 2] over [5, 0, 1]
        GridFormation(
            numCols = 3,
            numRows = 2,
            coords = listOf(
                1f to 1f, // 0: South
                2f to 1f, // 1: Lower-Right
                2f to 0f, // 2: Upper-Right
                1f to 0f, // 3: Top
                0f to 0f, // 4: Upper-Left
                0f to 1f, // 5: Lower-Left
            ),
        ),
        // 2x4 ultra-narrow portrait fallback: [3], [4,2], [5,1], [0]
        GridFormation(
            numCols = 2,
            numRows = 4,
            coords = listOf(
                0.5f to 3f, // 0: South
                1f to 2f,   // 1: Lower-Right
                1f to 1f,   // 2: Upper-Right
                0.5f to 0f, // 3: Top
                0f to 1f,   // 4: Upper-Left
                0f to 2f,   // 5: Lower-Left
            ),
        ),
    )
    7 -> listOf(
        // 3x3 compass formation: [4, 3] / [5, _, 2] / [6, 0, 1]
        GridFormation(
            numCols = 3,
            numRows = 3,
            coords = listOf(
                1f to 2f,   // 0: South
                2f to 2f,   // 1: Lower-Right
                2f to 1f,   // 2: Mid-Right
                1.5f to 0f, // 3: Top-Right
                0.5f to 0f, // 4: Top-Left
                0f to 1f,   // 5: Mid-Left
                0f to 2f,   // 6: Lower-Left
            ),
        ),
        // 4x2 wide/landscape formation: [5, 4, 3, 2] / [6, 0, 1]
        GridFormation(
            numCols = 4,
            numRows = 2,
            coords = listOf(
                1.5f to 1f, // 0: South
                2.5f to 1f, // 1: Lower-Right
                3f to 0f,   // 2: Upper-Far-Right
                2f to 0f,   // 3: Top-Right
                1f to 0f,   // 4: Top-Left
                0f to 0f,   // 5: Upper-Far-Left
                0.5f to 1f, // 6: Lower-Left
            ),
        ),
    )
    8 -> listOf(
        // 3x3 open-center perimeter: [5, 4, 3] / [6, _, 2] / [7, 0, 1]
        GridFormation(
            numCols = 3,
            numRows = 3,
            coords = listOf(
                1f to 2f, // 0: South
                2f to 2f, // 1: Lower-Right
                2f to 1f, // 2: Mid-Right
                2f to 0f, // 3: Top-Right
                1f to 0f, // 4: Top
                0f to 0f, // 5: Top-Left
                0f to 1f, // 6: Mid-Left
                0f to 2f, // 7: Lower-Left
            ),
        ),
        // 4x2 wide/landscape formation: [6, 5, 4, 3] / [7, 0, 1, 2]
        GridFormation(
            numCols = 4,
            numRows = 2,
            coords = listOf(
                1f to 1f, // 0: South
                2f to 1f, // 1: Lower-Right
                3f to 1f, // 2: Far-Right
                3f to 0f, // 3: Top-Right
                2f to 0f, // 4: Top-Mid-Right
                1f to 0f, // 5: Top-Mid-Left
                0f to 0f, // 6: Top-Left
                0f to 1f, // 7: Lower-Left
            ),
        ),
    )
    9 -> listOf(
        // 3x4 portrait perimeter: [5, 4] / [6, _, 3] / [7, _, 2] / [8, 0, 1]
        GridFormation(
            numCols = 3,
            numRows = 4,
            coords = listOf(
                1f to 3f,   // 0: South
                2f to 3f,   // 1: Lower-Right
                2f to 2f,   // 2: Mid-Right
                2f to 1f,   // 3: Upper-Right
                1.5f to 0f, // 4: Top-Right
                0.5f to 0f, // 5: Top-Left
                0f to 1f,   // 6: Upper-Left
                0f to 2f,   // 7: Mid-Left
                0f to 3f,   // 8: Lower-Left
            ),
        ),
        // 4x3 compact/square perimeter: [6, 5, 4, 3] / [7, _, _, 2] / [8, 0, 1]
        GridFormation(
            numCols = 4,
            numRows = 3,
            coords = listOf(
                1.5f to 2f, // 0: South
                2.5f to 2f, // 1: Lower-Right
                3f to 1f,   // 2: Mid-Right
                3f to 0f,   // 3: Top-Far-Right
                2f to 0f,   // 4: Top-Mid-Right
                1f to 0f,   // 5: Top-Mid-Left
                0f to 0f,   // 6: Top-Far-Left
                0f to 1f,   // 7: Mid-Left
                0.5f to 2f, // 8: Lower-Left
            ),
        ),
        // 5x2 wide/landscape: [6, 5, 4, 3] / [7, 8, 0, 1, 2]
        GridFormation(
            numCols = 5,
            numRows = 2,
            coords = listOf(
                2f to 1f,   // 0: South
                3f to 1f,   // 1: Lower-Right
                4f to 1f,   // 2: Far-Right
                3.5f to 0f, // 3: Top-Far-Right
                2.5f to 0f, // 4: Top-Mid-Right
                1.5f to 0f, // 5: Top-Mid-Left
                0.5f to 0f, // 6: Top-Far-Left
                0f to 1f,   // 7: Far-Left
                1f to 1f,   // 8: Lower-Left
            ),
        ),
    )
    10 -> listOf(
        // 3x4 portrait compass perimeter: [6, 5, 4] / [7, _, 3] / [8, _, 2] / [9, 0, 1]
        GridFormation(
            numCols = 3,
            numRows = 4,
            coords = listOf(
                1f to 3f, // 0: South (You)
                2f to 3f, // 1: Lower-Right
                2f to 2f, // 2: Mid-Right
                2f to 1f, // 3: Upper-Right
                2f to 0f, // 4: Top-Right
                1f to 0f, // 5: Top-Center
                0f to 0f, // 6: Top-Left
                0f to 1f, // 7: Upper-Left
                0f to 2f, // 8: Mid-Left
                0f to 3f, // 9: Lower-Left
            ),
        ),
        // 4x3 compact/square perimeter: [7, 6, 5, 4] / [8, _, _, 3] / [9, 0, 1, 2]
        GridFormation(
            numCols = 4,
            numRows = 3,
            coords = listOf(
                1f to 2f, // 0: South
                2f to 2f, // 1: Lower-Mid-Right
                3f to 2f, // 2: Lower-Far-Right
                3f to 1f, // 3: Mid-Right
                3f to 0f, // 4: Top-Far-Right
                2f to 0f, // 5: Top-Mid-Right
                1f to 0f, // 6: Top-Mid-Left
                0f to 0f, // 7: Top-Far-Left
                0f to 1f, // 8: Mid-Left
                0f to 2f, // 9: Lower-Far-Left
            ),
        ),
        // 5x2 wide/landscape: [7, 6, 5, 4, 3] / [8, 9, 0, 1, 2]
        GridFormation(
            numCols = 5,
            numRows = 2,
            coords = listOf(
                2f to 1f, // 0: South
                3f to 1f, // 1: Lower-Mid-Right
                4f to 1f, // 2: Lower-Far-Right
                4f to 0f, // 3: Top-Far-Right
                3f to 0f, // 4: Top-Mid-Right
                2f to 0f, // 5: Top-Center
                1f to 0f, // 6: Top-Mid-Left
                0f to 0f, // 7: Top-Far-Left
                0f to 1f, // 8: Lower-Far-Left
                1f to 1f, // 9: Lower-Mid-Left
            ),
        ),
    )
    else -> {
        val cols = kotlin.math.ceil(kotlin.math.sqrt(seatCount.toDouble())).toInt().coerceAtLeast(1)
        val rows = ((seatCount + cols - 1) / cols).coerceAtLeast(1)
        listOf(
            GridFormation(
                numCols = cols,
                numRows = rows,
                coords = List(seatCount) { idx ->
                    (idx % cols).toFloat() to (idx / cols).toFloat()
                },
            ),
        )
    }
}

private fun evaluateGridFormation(
    formation: GridFormation,
    arenaLeft: Float,
    arenaTop: Float,
    arenaRight: Float,
    arenaBottom: Float,
    preferredCardW: Float,
    preferredCardH: Float,
    minGapPx: Float,
    maxWinnerScale: Float,
): NonOverlappingTrickLayout {
    val arenaW = (arenaRight - arenaLeft).coerceAtLeast(16f)
    val arenaH = (arenaBottom - arenaTop).coerceAtLeast(16f)
    val aspect = (preferredCardH / preferredCardW.coerceAtLeast(1f)).coerceIn(1.15f, 1.75f)

    // Ensure gap fits cleanly inside even very small arenas while keeping strict separation (> 0)
    val maxGapX = if (formation.numCols > 1) {
        minOf(minGapPx, (arenaW * 0.18f) / (formation.numCols - 1)).coerceAtLeast(1f)
    } else {
        0f
    }
    val maxGapY = if (formation.numRows > 1) {
        minOf(minGapPx, (arenaH * 0.18f) / (formation.numRows - 1)).coerceAtLeast(1f)
    } else {
        0f
    }

    val availW = (arenaW - (formation.numCols - 1) * maxGapX).coerceAtLeast(1f)
    val availH = (arenaH - (formation.numRows - 1) * maxGapY).coerceAtLeast(1f)

    val maxCardWByWidth = availW / (formation.numCols * maxWinnerScale)
    val maxCardHByHeight = availH / (formation.numRows * maxWinnerScale)
    val maxCardWByHeight = maxCardHByHeight / aspect

    val fittedW = minOf(preferredCardW, maxCardWByWidth, maxCardWByHeight).coerceAtLeast(8f)
    val fittedH = fittedW * aspect

    val effW = fittedW * maxWinnerScale
    val effH = fittedH * maxWinnerScale

    val gapX = if (formation.numCols > 1) {
        val slackX = (arenaW - formation.numCols * effW).coerceAtLeast(0f)
        (slackX / (formation.numCols - 1)).coerceIn(maxGapX, (minGapPx * 2.2f).coerceAtLeast(maxGapX))
    } else {
        0f
    }
    val gapY = if (formation.numRows > 1) {
        val slackY = (arenaH - formation.numRows * effH).coerceAtLeast(0f)
        (slackY / (formation.numRows - 1)).coerceIn(maxGapY, (minGapPx * 2.0f).coerceAtLeast(maxGapY))
    } else {
        0f
    }

    val stepX = effW + gapX
    val stepY = effH + gapY
    val gridW = (formation.numCols - 1) * stepX + effW
    val gridH = (formation.numRows - 1) * stepY + effH

    val arenaCx = (arenaLeft + arenaRight) * 0.5f
    val arenaCy = (arenaTop + arenaBottom) * 0.5f
    val originX = arenaCx - gridW * 0.5f + effW * 0.5f
    val originY = arenaCy - gridH * 0.5f + effH * 0.5f

    val slots = formation.coords.map { (col, row) ->
        TrickCardSlot(
            centerX = originX + col * stepX,
            centerY = originY + row * stepY,
            angleDeg = 0f,
        )
    }

    return NonOverlappingTrickLayout(
        cardWPx = fittedW,
        cardHPx = fittedH,
        slots = slots,
        usesGridFormation = true,
    )
}

/**
 * Solves a mathematically guaranteed non-overlapping trick layout inside
 * `[arenaLeft..arenaRight] x [arenaTop..arenaBottom]` for ANY [seatCount] (2..10+) and ANY viewport.
 *
 * - For 2–5 players: prefers a directional seat-aligned radial formation where every card sits
 *   toward its throwing player, automatically verifying pairwise bounding-box clearance (including
 *   rotation and winner-highlight scaling) and adapting radii/card scale if the viewport is tight.
 * - For 6–10 players (e.g., Cancelling Hearts): selects the spatially compass-mapped non-overlapping
 *   perimeter grid formation (`3x2`, `3x3`, `3x4`, `4x3`, `5x2`, etc.) that maximizes card legibility
 *   and deck-skin visibility while guaranteeing crisp carpet gaps on all four sides of every card.
 */
fun computeNonOverlappingTrickLayout(
    arenaLeft: Float,
    arenaTop: Float,
    arenaRight: Float,
    arenaBottom: Float,
    seatAnglesRad: List<Double>,
    preferredCardW: Float,
    preferredCardH: Float,
    minGapPx: Float,
    maxWinnerScale: Float = 1.05f,
): NonOverlappingTrickLayout {
    val seatCount = seatAnglesRad.size.coerceAtLeast(1)
    val safeRight = arenaRight.coerceAtLeast(arenaLeft + 24f)
    val safeBottom = arenaBottom.coerceAtLeast(arenaTop + 24f)
    val arenaW = safeRight - arenaLeft
    val arenaH = safeBottom - arenaTop
    val acx = (arenaLeft + safeRight) * 0.5f
    val acy = (arenaTop + safeBottom) * 0.5f

    // Evaluate all candidate spatial grid formations (used directly for 6..10 players, and as a
    // guaranteed fallback for 2..5 players on extreme aspect ratios).
    val bestGrid = candidateGridFormations(seatCount)
        .map { form ->
            evaluateGridFormation(
                formation = form,
                arenaLeft = arenaLeft,
                arenaTop = arenaTop,
                arenaRight = safeRight,
                arenaBottom = safeBottom,
                preferredCardW = preferredCardW,
                preferredCardH = preferredCardH,
                minGapPx = minGapPx,
                maxWinnerScale = maxWinnerScale,
            )
        }
        .maxWithOrNull(
            compareBy<NonOverlappingTrickLayout> { it.cardWPx * it.cardHPx }
                // Tie-breaker: prefer portrait-aligned compass formations (first candidate)
                .thenBy { if (it.slots.isNotEmpty()) 1 else 0 },
        )

    // For 6–10 players the played cards must read as "in front of each player", so prefer a
    // radial inner ring aligned to the evenly spaced seats (grid stays only as a last-resort
    // fallback for impossibly tight viewports).
    val preferRadialInFront = seatCount >= 6

    // For 2–5 players, attempt a clean directional polar ring with subtle natural tilt.
    val anglesDeg = seatAnglesRad.mapIndexed { offset, rad ->
        if (preferRadialInFront) {
            0f
        } else {
            val cosA = cos(rad).toFloat()
            val maxTilt = if (seatCount >= 5) 2.5f else 3.5f
            when {
                offset == 0 -> -1.5f
                cosA > 0.25f -> (maxTilt * cosA).coerceIn(1.5f, maxTilt)
                cosA < -0.25f -> (maxTilt * cosA).coerceIn(-maxTilt, -1.5f)
                else -> 1.5f
            }
        }
    }

    fun buildRingSlots(w: Float, h: Float, rx: Float, ry: Float, zeroTilt: Boolean): List<TrickCardSlot> {
        return seatAnglesRad.mapIndexed { idx, rad ->
            TrickCardSlot(
                centerX = acx + cos(rad).toFloat() * rx,
                centerY = acy + sin(rad).toFloat() * ry,
                angleDeg = if (zeroTilt) 0f else anglesDeg[idx],
            )
        }
    }

    fun tryRingAtScale(scale: Float, zeroTilt: Boolean): NonOverlappingTrickLayout? {
        val w = preferredCardW * scale
        val h = preferredCardH * scale
        var maxHalfW = 0f
        var maxHalfH = 0f
        seatAnglesRad.indices.forEach { idx ->
            val deg = if (zeroTilt) 0f else anglesDeg[idx]
            val (fw, fh) = cardRotatedFootprint(w, h, deg, maxWinnerScale)
            if (fw * 0.5f > maxHalfW) maxHalfW = fw * 0.5f
            if (fh * 0.5f > maxHalfH) maxHalfH = fh * 0.5f
        }
        val maxRx = arenaW * 0.5f - maxHalfW
        val maxRy = arenaH * 0.5f - maxHalfH
        if (maxRx < 0f || maxRy < 0f) return null

        val maxSlots = buildRingSlots(w, h, maxRx, maxRy, zeroTilt)
        if (trickSlotsHaveOverlap(maxSlots, w, h, minGapPx, maxWinnerScale)) {
            return null
        }

        // Pull inward gently toward an aesthetic balanced ring while strictly preserving zero overlap.
        // Dense 6–10P tables keep the ring close to the seats so each card stays visibly in front
        // of its owner instead of collapsing into a center cluster.
        val desiredRx = if (preferRadialInFront) {
            (maxRx * 0.96f).coerceAtMost(maxRx)
        } else {
            (maxRx * 0.72f).coerceAtMost(w * 1.45f).coerceAtMost(maxRx)
        }
        val desiredRy = if (preferRadialInFront) {
            (maxRy * 0.96f).coerceAtMost(maxRy)
        } else {
            (maxRy * 0.72f).coerceAtMost(h * 1.18f).coerceAtMost(maxRy)
        }
        val desiredSlots = buildRingSlots(w, h, desiredRx, desiredRy, zeroTilt)
        if (!trickSlotsHaveOverlap(desiredSlots, w, h, minGapPx, maxWinnerScale)) {
            return NonOverlappingTrickLayout(w, h, desiredSlots, usesGridFormation = false)
        }

        // Binary-search the tightest clean interpolation alpha in [0, 1] between desired and max radii.
        var lo = 0f
        var hi = 1f
        var bestSlots = maxSlots
        repeat(8) {
            val mid = (lo + hi) * 0.5f
            val rx = desiredRx + (maxRx - desiredRx) * mid
            val ry = desiredRy + (maxRy - desiredRy) * mid
            val candidate = buildRingSlots(w, h, rx, ry, zeroTilt)
            if (!trickSlotsHaveOverlap(candidate, w, h, minGapPx, maxWinnerScale)) {
                bestSlots = candidate
                hi = mid
            } else {
                lo = mid
            }
        }
        return NonOverlappingTrickLayout(w, h, bestSlots, usesGridFormation = false)
    }

    // 1. Try full preferred size with subtle natural tilt, then upright.
    tryRingAtScale(1f, zeroTilt = false)?.let { return it }
    tryRingAtScale(1f, zeroTilt = true)?.let { return it }

    // 2. Binary-search largest non-overlapping radial scale in [0.55f, 1.0f].
    var lo = 0.52f
    var hi = 1.0f
    var bestRing: NonOverlappingTrickLayout? = null
    if (tryRingAtScale(lo, zeroTilt = true) != null) {
        repeat(9) {
            val mid = (lo + hi) * 0.5f
            val res = tryRingAtScale(mid, zeroTilt = true)
            if (res != null) {
                bestRing = res
                lo = mid
            } else {
                hi = mid
            }
        }
    }

    if (bestRing != null && (preferRadialInFront || bestGrid == null || bestRing.cardWPx >= bestGrid.cardWPx * 0.78f)) {
        return bestRing
    }
    return bestGrid ?: NonOverlappingTrickLayout(
        cardWPx = preferredCardW,
        cardHPx = preferredCardH,
        slots = buildRingSlots(preferredCardW, preferredCardH, 0f, 0f, zeroTilt = true),
        usesGridFormation = false,
    )
}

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
    in 6..10 -> {
        // Full-circle equal-angle seating (viewer anchored at South / 90°) so every player gets
        // the same angular breathing room and played cards can sit radially in front of owners.
        val step = 360.0 / seatCount.toDouble()
        90.0 - step * relativeOffset
    }
    else -> when (relativeOffset) {
        0 -> 90.0
        1 -> 0.0
        2 -> -90.0
        else -> 180.0
    }
}

private data class FramedPerimeterLayout(
    val scale: Float,
    val cardW: Float,
    val cardH: Float,
    val topRowY: Float,
    val sideRows: List<Float>,
    val topXs: List<Float>,
    val leftColX: Float,
    val rightColX: Float,
    val centerColX: Float,
)

/**
 * 6–10 player "cards in front of every player" frame:
 * - top-arc seats form one evenly spaced row above their cards;
 * - remaining opponents sit evenly down the left/right gutters beside their cards;
 * - the viewer's card closes the bottom-center row;
 * - all card slots share an evenly-spaced grid with a scale search that guarantees
 *   clearance (including the 1.05x winner highlight footprint) and zero overlap.
 */
private fun solveFramedPerimeterLayout(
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
    topCount: Int,
    sideCount: Int,
): FramedPerimeterLayout? {
    val edgeMargin = 4f
    val sideEdgeOffset = edgeHandPeekPx + edgeMargin
    val topEdgeOffset = edgeHandPeekPx + edgeMargin
    val topSeatCenterY = topEdgeOffset + topSeatHPx * 0.5f
    val topPlaqueBottom = topSeatCenterY + topSeatHPx * 0.5f
    val sideSeatCenterLeftX = (sideSeatWPx * 0.5f + sideEdgeOffset)
        .coerceAtLeast(sideSeatWPx * 0.5f + 2f)
        .coerceAtMost(stageW * 0.30f)
    val leftPlaqueRight = sideSeatCenterLeftX + sideSeatWPx * 0.5f
    val bottomGutter = southPadPx.coerceAtLeast(18f).coerceAtMost(stageH * 0.18f)
    val centerColX = stageW * 0.5f
    val minTopSep = topSeatWPx + clearancePx
    val maxTopSep = centerColX - topSeatWPx * 0.5f - edgeMargin
    if (topCount >= 2 && maxTopSep < minTopSep) return null

    for (i in 0..62) {
        val scale = 1f - i * 0.01f
        if (scale < 0.38f) break
        val cardW = cardWPx * scale
        val cardH = cardHPx * scale
        val maxW = cardW * 1.05f
        val maxH = cardH * 1.05f

        val topRowY = topPlaqueBottom + clearancePx + maxH * 0.5f
        val bottomRowY = stageH - bottomGutter - maxOf(maxH * 0.5f, sideSeatHPx * 0.5f)
        val minFirstSideY = maxOf(
            topPlaqueBottom + clearancePx + sideSeatHPx * 0.5f,
            topRowY + maxH * 0.5f + clearancePx + sideSeatHPx * 0.5f,
            topRowY + maxH + clearancePx,
        )
        if (bottomRowY < minFirstSideY) continue
        val sideRows = if (sideCount <= 1) {
            listOf((minFirstSideY + bottomRowY) * 0.5f)
        } else {
            val step = (bottomRowY - minFirstSideY) / (sideCount - 1)
            val minStep = maxOf(maxH + clearancePx, sideSeatHPx + 2f)
            if (step < minStep) continue
            (0 until sideCount).map { minFirstSideY + it * step }
        }
        if (sideCount <= 1 && sideRows.isEmpty()) continue

        val leftColX = leftPlaqueRight + clearancePx + maxW * 0.5f
        val rightColX = stageW - leftColX
        val colStep = centerColX - leftColX
        if (colStep < maxW + clearancePx) continue
        if (rightColX - leftColX < maxW + clearancePx) continue
        if (leftColX - maxW * 0.5f < 0f || rightColX + maxW * 0.5f > stageW) continue

        val topSep = maxOf(colStep, minTopSep).coerceAtMost(maxTopSep)
        if (topCount >= 2 && topSep < minTopSep) continue
        // Top-row cards sharing the center row must stay clear of each other.
        if (topCount >= 3 && topSep < maxW + clearancePx) continue
        if (topCount == 2 && topSep * 2f < maxW + clearancePx) continue
        val topXs = when (topCount) {
            1 -> listOf(centerColX)
            2 -> listOf(centerColX - topSep, centerColX + topSep)
            else -> listOf(centerColX - topSep, centerColX, centerColX + topSep)
        }
        if (topXs.any { x ->
                x - maxW * 0.5f < 0f ||
                    x + maxW * 0.5f > stageW ||
                    x - topSeatWPx * 0.5f < 0f ||
                    x + topSeatWPx * 0.5f > stageW
            }
        ) continue

        return FramedPerimeterLayout(
            scale = scale,
            cardW = cardW,
            cardH = cardH,
            topRowY = topRowY,
            sideRows = sideRows,
            topXs = topXs,
            leftColX = leftColX,
            rightColX = rightColX,
            centerColX = centerColX,
        )
    }
    return null
}

private fun tryComputeFramedPerimeterGeometry(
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
): CompactEdgeTableGeometry? {
    val edgeMargin = 4f
    val sideEdgeOffset = edgeHandPeekPx + edgeMargin
    val topEdgeOffset = edgeHandPeekPx + edgeMargin
    val anglesRad = (0 until seatCount).map {
        standardSeatAngleDegrees(it, seatCount) * PI / 180.0
    }
    val sinVals = anglesRad.map { sin(it).toFloat() }
    val cosVals = anglesRad.map { cos(it).toFloat() }
    val topOffsets = (1 until seatCount)
        .filter { sinVals[it] < -0.68f }
        .sortedBy { cosVals[it] }
    val rightOffsets = (1 until seatCount)
        .filter { sinVals[it] >= -0.68f && cosVals[it] > 0f }
        .sortedBy { sinVals[it] }
    val leftOffsets = (1 until seatCount)
        .filter { sinVals[it] >= -0.68f && cosVals[it] < 0f }
        .sortedBy { sinVals[it] }
    val topCount = topOffsets.size
    val sideCount = rightOffsets.size
    if (topCount < 1 || sideCount < 1) return null
    if (leftOffsets.size != sideCount) return null
    if (topCount + rightOffsets.size + leftOffsets.size != seatCount - 1) return null

    val layout = solveFramedPerimeterLayout(
        stageW = stageW,
        stageH = stageH,
        seatCount = seatCount,
        topSeatWPx = topSeatWPx,
        topSeatHPx = topSeatHPx,
        sideSeatWPx = sideSeatWPx,
        sideSeatHPx = sideSeatHPx,
        cardWPx = cardWPx,
        cardHPx = cardHPx,
        southPadPx = southPadPx,
        edgeHandPeekPx = edgeHandPeekPx,
        clearancePx = clearancePx,
        topCount = topCount,
        sideCount = sideCount,
    ) ?: return null

    val topSeatCenterY = topEdgeOffset + topSeatHPx * 0.5f
    val sideSeatCenterLeftX = (sideSeatWPx * 0.5f + sideEdgeOffset)
        .coerceAtLeast(sideSeatWPx * 0.5f + 2f)
        .coerceAtMost(stageW * 0.30f)
    val sideSeatCenterRightX = stageW - sideSeatCenterLeftX
    val topRowY = layout.topRowY
    val bottomRowY = layout.sideRows.last()
    val maxW = layout.cardW * 1.05f
    val maxH = layout.cardH * 1.05f

    fun seatPoint(
        offset: Int,
        centerX: Float,
        centerY: Float,
        cardX: Float,
        cardY: Float,
        isSide: Boolean,
        plaqueW: Float,
        plaqueH: Float,
        handX: Float,
        handY: Float,
    ): CompactEdgeSeatPoint {
        val rad = anglesRad[offset]
        return CompactEdgeSeatPoint(
            seatCenterX = centerX,
            seatCenterY = centerY,
            handAnchorX = handX,
            handAnchorY = handY,
            cardLandingX = cardX,
            cardLandingY = cardY,
            cardAngleDeg = 0f,
            angleRad = rad,
            isSideSeat = isSide,
            edgeSide = edgeSideForSeat(rad, isSide),
            plaqueWidthPx = plaqueW,
            plaqueHeightPx = plaqueH,
        )
    }

    val seatPoints = arrayOfNulls<CompactEdgeSeatPoint>(seatCount)
    seatPoints[0] = seatPoint(
        offset = 0,
        centerX = layout.centerColX,
        centerY = stageH - 6f,
        cardX = layout.centerColX,
        cardY = bottomRowY,
        isSide = false,
        plaqueW = topSeatWPx,
        plaqueH = topSeatHPx,
        handX = layout.centerColX,
        handY = stageH - 4f,
    )
    topOffsets.forEachIndexed { idx, offset ->
        val x = layout.topXs[idx]
        seatPoints[offset] = seatPoint(
            offset = offset,
            centerX = x,
            centerY = topSeatCenterY,
            cardX = x,
            cardY = topRowY,
            isSide = false,
            plaqueW = topSeatWPx,
            plaqueH = topSeatHPx,
            handX = x,
            handY = edgeHandPeekPx * 0.55f,
        )
    }
    rightOffsets.forEachIndexed { idx, offset ->
        val y = layout.sideRows[idx]
        seatPoints[offset] = seatPoint(
            offset = offset,
            centerX = sideSeatCenterRightX,
            centerY = y,
            cardX = layout.rightColX,
            cardY = y,
            isSide = true,
            plaqueW = sideSeatWPx,
            plaqueH = sideSeatHPx,
            handX = stageW - edgeHandPeekPx * 0.55f,
            handY = y,
        )
    }
    leftOffsets.forEachIndexed { idx, offset ->
        val y = layout.sideRows[idx]
        seatPoints[offset] = seatPoint(
            offset = offset,
            centerX = sideSeatCenterLeftX,
            centerY = y,
            cardX = layout.leftColX,
            cardY = y,
            isSide = true,
            plaqueW = sideSeatWPx,
            plaqueH = sideSeatHPx,
            handX = edgeHandPeekPx * 0.55f,
            handY = y,
        )
    }
    val seats = seatPoints.map { it ?: return null }
    val minCardLeft = seats.minOf { it.cardLandingX } - maxW * 0.5f
    val maxCardRight = seats.maxOf { it.cardLandingX } + maxW * 0.5f
    val minCardTop = seats.minOf { it.cardLandingY } - maxH * 0.5f
    val maxCardBottom = seats.maxOf { it.cardLandingY } + maxH * 0.5f
    return CompactEdgeTableGeometry(
        cx = layout.centerColX,
        cy = (topRowY + bottomRowY) * 0.5f,
        ringRx = (maxCardRight - minCardLeft) * 0.5f,
        ringRy = (maxCardBottom - minCardTop) * 0.5f,
        seats = seats,
        fittedCardWPx = layout.cardW,
        fittedCardHPx = layout.cardH,
        arenaLeft = minCardLeft,
        arenaTop = minCardTop,
        arenaRight = maxCardRight,
        arenaBottom = maxCardBottom,
        usesGridFormation = false,
    )
}

private fun computeArcEvenAngles(seatCount: Int, rx: Float, ry: Float): List<Double> {
    if (rx <= 0f || ry <= 0f) {
        return List(seatCount) { offset -> (90.0 - 360.0 * offset / seatCount) * PI / 180.0 }
    }
    val steps = 2048
    val thetas = DoubleArray(steps + 1) { idx ->
        (90.0 - 360.0 * idx / steps) * PI / 180.0
    }
    val cumulative = DoubleArray(steps + 1)
    var prevX = rx.toDouble() * cos(thetas[0])
    var prevY = ry.toDouble() * sin(thetas[0])
    for (i in 1..steps) {
        val x = rx.toDouble() * cos(thetas[i])
        val y = ry.toDouble() * sin(thetas[i])
        cumulative[i] = cumulative[i - 1] + hypot(x - prevX, y - prevY)
        prevX = x
        prevY = y
    }
    val total = cumulative[steps]
    if (total <= 0.0) {
        return List(seatCount) { offset -> (90.0 - 360.0 * offset / seatCount) * PI / 180.0 }
    }
    return (0 until seatCount).map { k ->
        val target = total * k / seatCount
        var lo = 0
        var hi = steps
        while (lo + 1 < hi) {
            val mid = (lo + hi) / 2
            if (cumulative[mid] <= target) lo = mid else hi = mid
        }
        val segment = cumulative[hi] - cumulative[lo]
        val alpha = if (segment > 0.0) (target - cumulative[lo]) / segment else 0.0
        thetas[lo] + (thetas[hi] - thetas[lo]) * alpha
    }
}

/**
 * Circular 6–8 player layout: seats are spread around a fitted ellipse by equal perimeter arc
 * length so visual gaps stay even without shrinking the cards, and each card sits radially
 * inward directly in front of its owner. Cards keep full size and are solved for guaranteed
 * plaque/peer clearance and the bottom HUD gutter.
 */
private fun tryComputeCircularPerimeterGeometry(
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
): CompactEdgeTableGeometry? {
    if (seatCount !in 6..8) return null

    val edgeMargin = 4f
    val sideEdgeOffset = edgeHandPeekPx + edgeMargin
    val topEdgeOffset = edgeHandPeekPx + edgeMargin
    val bottomGutter = southPadPx.coerceAtLeast(18f).coerceAtMost(stageH * 0.18f)

    val cx = stageW * 0.5f
    val maxSeatHalfW = maxOf(topSeatWPx, sideSeatWPx) * 0.5f
    val maxSeatHalfH = maxOf(topSeatHPx, sideSeatHPx) * 0.5f
    var seatRx = (stageW * 0.5f - maxSeatHalfW - edgeMargin).coerceAtLeast(1f)
    var seatRy = ((stageH - bottomGutter - topEdgeOffset) * 0.5f - maxSeatHalfH)
        .coerceAtLeast(1f)

    fun classify(angles: List<Double>): Pair<List<Float>, List<Boolean>> {
        val sinVals = angles.map { sin(it).toFloat() }
        val topFlags = (0 until seatCount).map { it != 0 && sinVals[it] < -0.55f }
        return sinVals to topFlags
    }

    for (pass in 0 until 10) {
        val angles = computeArcEvenAngles(seatCount, seatRx, seatRy)
        val (sinVals, topFlags) = classify(angles)
        val sideFlags = (0 until seatCount).map { it != 0 && !topFlags[it] }
        val cosVals = angles.map { cos(it).toFloat() }

        var rxLimit = Float.MAX_VALUE
        for (offset in 1 until seatCount) {
            val side = sideFlags[offset]
            val halfW = (if (side) sideSeatWPx else topSeatWPx) * 0.5f
            val xMargin = if (side) sideEdgeOffset else edgeMargin
            val cosA = cosVals[offset]
            if (cosA > 0.001f) {
                rxLimit = minOf(rxLimit, (stageW - halfW - xMargin - cx) / cosA)
            } else if (cosA < -0.001f) {
                rxLimit = minOf(rxLimit, (cx - halfW - xMargin) / -cosA)
            }
        }
        if (rxLimit <= 1f || rxLimit == Float.MAX_VALUE) return null

        fun verticalInterval(ry: Float): Pair<Float, Float>? {
            var maxLower = Float.NEGATIVE_INFINITY
            var minUpper = Float.POSITIVE_INFINITY
            for (offset in 1 until seatCount) {
                val side = sideFlags[offset]
                val halfH = (if (side) sideSeatHPx else topSeatHPx) * 0.5f
                val minY = (if (topFlags[offset]) topEdgeOffset else edgeMargin) + halfH
                val maxY = if (side) stageH - bottomGutter - halfH else stageH - edgeMargin - halfH
                val sinA = sinVals[offset]
                val lower = minY - ry * sinA
                val upper = maxY - ry * sinA
                if (lower > maxLower) maxLower = lower
                if (upper < minUpper) minUpper = upper
            }
            return if (maxLower <= minUpper) maxLower to minUpper else null
        }

        var lo = 1f
        var hi = maxOf(stageH * 0.5f, 1f)
        if (verticalInterval(lo) == null) return null
        var newRy = lo
        if (verticalInterval(hi) != null) {
            newRy = hi
        } else {
            repeat(24) {
                val mid = (lo + hi) * 0.5f
                if (verticalInterval(mid) != null) {
                    newRy = mid
                    lo = mid
                } else {
                    hi = mid
                }
            }
        }
        val oldRx = seatRx
        val oldRy = seatRy
        seatRx = rxLimit
        seatRy = newRy
        if (pass >= 2 && kotlin.math.abs(seatRx - oldRx) <= 0.05f && kotlin.math.abs(seatRy - oldRy) <= 0.05f) {
            break
        }
    }

    val anglesRad = computeArcEvenAngles(seatCount, seatRx, seatRy)
    val (sinVals, isTopSeat) = classify(anglesRad)
    val cosVals = anglesRad.map { cos(it).toFloat() }
    val isSideSeat = (0 until seatCount).map { it != 0 && !isTopSeat[it] }

    fun verticalIntervalFinal(ry: Float): Pair<Float, Float>? {
        var maxLower = Float.NEGATIVE_INFINITY
        var minUpper = Float.POSITIVE_INFINITY
        for (offset in 1 until seatCount) {
            val side = isSideSeat[offset]
            val halfH = (if (side) sideSeatHPx else topSeatHPx) * 0.5f
            val minY = (if (isTopSeat[offset]) topEdgeOffset else edgeMargin) + halfH
            val maxY = if (side) stageH - bottomGutter - halfH else stageH - edgeMargin - halfH
            val sinA = sinVals[offset]
            val lower = minY - ry * sinA
            val upper = maxY - ry * sinA
            if (lower > maxLower) maxLower = lower
            if (upper < minUpper) minUpper = upper
        }
        return if (maxLower <= minUpper) maxLower to minUpper else null
    }
    val cyInterval = verticalIntervalFinal(seatRy) ?: return null
    val cy = (cyInterval.first + cyInterval.second) * 0.5f

    val seatX = FloatArray(seatCount)
    val seatY = FloatArray(seatCount)
    for (offset in 0 until seatCount) {
        if (offset == 0) {
            seatX[0] = cx
            seatY[0] = stageH - 6f
        } else {
            seatX[offset] = cx + seatRx * cosVals[offset]
            seatY[offset] = cy + seatRy * sinVals[offset]
        }
    }

    fun plaqueHalfWidth(offset: Int): Float =
        (if (isSideSeat[offset]) sideSeatWPx else topSeatWPx) * 0.5f

    fun plaqueHalfHeight(offset: Int): Float =
        (if (isSideSeat[offset]) sideSeatHPx else topSeatHPx) * 0.5f

    val plaquesFit = (1 until seatCount).all { offset ->
        val hw = plaqueHalfWidth(offset)
        val hh = plaqueHalfHeight(offset)
        val left = seatX[offset] - hw
        val right = seatX[offset] + hw
        val top = seatY[offset] - hh
        val bottom = seatY[offset] + hh
        left >= edgeMargin - 0.5f &&
            right <= stageW - edgeMargin + 0.5f &&
            top >= edgeMargin - 0.5f &&
            bottom <= (if (isSideSeat[offset]) stageH - bottomGutter else stageH - edgeMargin) + 0.5f
    }
    if (!plaquesFit) return null

    val plaquesSeparate = (1 until seatCount).all { i ->
        val leftI = seatX[i] - plaqueHalfWidth(i)
        val rightI = seatX[i] + plaqueHalfWidth(i)
        val topI = seatY[i] - plaqueHalfHeight(i)
        val bottomI = seatY[i] + plaqueHalfHeight(i)
        (i + 1 until seatCount).all { j ->
            val leftJ = seatX[j] - plaqueHalfWidth(j)
            val rightJ = seatX[j] + plaqueHalfWidth(j)
            val topJ = seatY[j] - plaqueHalfHeight(j)
            val bottomJ = seatY[j] + plaqueHalfHeight(j)
            !(leftI < rightJ - 0.5f && rightI > leftJ + 0.5f &&
                topI < bottomJ - 0.5f && bottomI > topJ + 0.5f)
        }
    }
    if (!plaquesSeparate) return null

    for (scaleIndex in 0..30) {
        val scale = 1f - scaleIndex * 0.02f
        if (scale < 0.42f) break
        val cardW = cardWPx * scale
        val cardH = cardHPx * scale
        val maxW = cardW * 1.05f
        val maxH = cardH * 1.05f

        val cardX = FloatArray(seatCount)
        val cardY = FloatArray(seatCount)
        val cardFactors = FloatArray(seatCount)
        var valid = true
        for (offset in 0 until seatCount) {
            val rayX = seatRx * cosVals[offset]
            val rayY = seatRy * sinVals[offset]
            var chosenFactor = -1f
            var factorIndex = 0
            while (factorIndex <= 170) {
                // Push each card outward along its owner's ray until it sits as close to that
                // owner's plaque as clearance allows. Independent per-seat factors keep full-size
                // cards close to every avatar even on tall phone viewports.
                val factor = 0.95f - factorIndex * 0.005f
                if (factor < 0.08f) break
                val x = cx + rayX * factor
                val y = cy + rayY * factor
                val left = x - maxW * 0.5f
                val right = x + maxW * 0.5f
                val top = y - maxH * 0.5f
                val bottom = y + maxH * 0.5f
                var fits = left >= 0f && right <= stageW &&
                    top >= 0f && bottom <= stageH - bottomGutter + 0.5f
                if (fits) {
                    for (plaqueOffset in 1 until seatCount) {
                        val hw = plaqueHalfWidth(plaqueOffset)
                        val hh = plaqueHalfHeight(plaqueOffset)
                        val pLeft = seatX[plaqueOffset] - hw
                        val pRight = seatX[plaqueOffset] + hw
                        val pTop = seatY[plaqueOffset] - hh
                        val pBottom = seatY[plaqueOffset] + hh
                        if (left < pRight + clearancePx &&
                            right > pLeft - clearancePx &&
                            top < pBottom + clearancePx &&
                            bottom > pTop - clearancePx
                        ) {
                            fits = false
                            break
                        }
                    }
                }
                if (fits) {
                    chosenFactor = factor
                    cardX[offset] = x
                    cardY[offset] = y
                    break
                }
                factorIndex++
            }
            if (chosenFactor < 0f) {
                valid = false
                break
            }
            cardFactors[offset] = chosenFactor
        }
        if (!valid) continue

        val slots = (0 until seatCount).map { offset ->
            TrickCardSlot(
                centerX = cardX[offset],
                centerY = cardY[offset],
                angleDeg = 0f,
            )
        }
        if (trickSlotsHaveOverlap(
                slots = slots,
                cardWPx = cardW,
                cardHPx = cardH,
                minGapPx = minOf(clearancePx, 2f),
                maxScale = 1.05f,
            )
        ) continue

        val avgFactor = cardFactors.sum() / seatCount
        val seats = (0 until seatCount).map { offset ->
            if (offset == 0) {
                CompactEdgeSeatPoint(
                    seatCenterX = cx,
                    seatCenterY = stageH - 6f,
                    handAnchorX = cx,
                    handAnchorY = stageH - 4f,
                    cardLandingX = cardX[0],
                    cardLandingY = cardY[0],
                    cardAngleDeg = 0f,
                    angleRad = anglesRad[0],
                    isSideSeat = false,
                    edgeSide = edgeSideForSeat(anglesRad[0], false),
                    plaqueWidthPx = topSeatWPx,
                    plaqueHeightPx = topSeatHPx,
                )
            } else {
                val side = isSideSeat[offset]
                val handX = when {
                    side && cosVals[offset] > 0f -> stageW - edgeHandPeekPx * 0.55f
                    side -> edgeHandPeekPx * 0.55f
                    else -> seatX[offset]
                }
                val handY = if (side) seatY[offset] else edgeHandPeekPx * 0.55f
                CompactEdgeSeatPoint(
                    seatCenterX = seatX[offset],
                    seatCenterY = seatY[offset],
                    handAnchorX = handX,
                    handAnchorY = handY,
                    cardLandingX = cardX[offset],
                    cardLandingY = cardY[offset],
                    cardAngleDeg = 0f,
                    angleRad = anglesRad[offset],
                    isSideSeat = side,
                    edgeSide = edgeSideForSeat(anglesRad[offset], side),
                    plaqueWidthPx = if (side) sideSeatWPx else topSeatWPx,
                    plaqueHeightPx = if (side) sideSeatHPx else topSeatHPx,
                )
            }
        }
        val minCardLeft = cardX.minOf { it } - maxW * 0.5f
        val maxCardRight = cardX.maxOf { it } + maxW * 0.5f
        val minCardTop = cardY.minOf { it } - maxH * 0.5f
        val maxCardBottom = cardY.maxOf { it } + maxH * 0.5f
        return CompactEdgeTableGeometry(
            cx = cx,
            cy = cy,
            ringRx = seatRx * avgFactor,
            ringRy = seatRy * avgFactor,
            seats = seats,
            fittedCardWPx = cardW,
            fittedCardHPx = cardH,
            arenaLeft = minCardLeft,
            arenaTop = minCardTop,
            arenaRight = maxCardRight,
            arenaBottom = maxCardBottom,
            usesGridFormation = false,
        )
    }
    return null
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
    if (seatCount in 6..8) {
        tryComputeCircularPerimeterGeometry(
            stageW = stageW,
            stageH = stageH,
            seatCount = seatCount,
            topSeatWPx = topSeatWPx,
            topSeatHPx = topSeatHPx,
            sideSeatWPx = sideSeatWPx,
            sideSeatHPx = sideSeatHPx,
            cardWPx = cardWPx,
            cardHPx = cardHPx,
            southPadPx = southPadPx,
            edgeHandPeekPx = edgeHandPeekPx,
            clearancePx = clearancePx,
        )?.let { return it }
    }
    if (seatCount in 9..10) {
        tryComputeFramedPerimeterGeometry(
            stageW = stageW,
            stageH = stageH,
            seatCount = seatCount,
            topSeatWPx = topSeatWPx,
            topSeatHPx = topSeatHPx,
            sideSeatWPx = sideSeatWPx,
            sideSeatHPx = sideSeatHPx,
            cardWPx = cardWPx,
            cardHPx = cardHPx,
            southPadPx = southPadPx,
            edgeHandPeekPx = edgeHandPeekPx,
            clearancePx = clearancePx,
        )?.let { return it }
    }
    val edgeMargin = 4f
    val sideEdgeOffset = edgeHandPeekPx + edgeMargin
    val topEdgeOffset = edgeHandPeekPx + edgeMargin

    val sideGutter = (sideSeatWPx + sideEdgeOffset).coerceAtMost(stageW * 0.27f)
    val topGutter = (topSeatHPx + topEdgeOffset).coerceAtMost(stageH * 0.28f)
    val bottomGutter = southPadPx.coerceAtLeast(18f).coerceAtMost(stageH * 0.18f)

    val cx = stageW * 0.5f
    val clearInnerW = (stageW - sideGutter * 2f).coerceAtLeast(cardWPx * 1.6f)
    val clearInnerH = (stageH - topGutter - bottomGutter).coerceAtLeast(cardHPx * 1.4f)
    val cy = topGutter + clearInnerH * 0.50f

    val ringRx = (clearInnerW * 0.50f + sideSeatWPx * 0.08f).coerceAtMost(stageW * 0.44f)
    val ringRy = (clearInnerH * 0.48f)
        .coerceAtMost(ringRx * 1.12f)
        .coerceAtMost(stageH * 0.39f)
        .coerceAtLeast(cardHPx * 0.72f)

    val isOvalPerimeter = seatCount >= 6
    val ovalTopY = topEdgeOffset + topSeatHPx * 0.5f
    val ovalBottomY = (stageH - bottomGutter - sideSeatHPx * 0.5f)
        .coerceAtLeast(ovalTopY + cardHPx * 1.4f)
    val ovalCenterY = (ovalTopY + ovalBottomY) * 0.5f
    val ovalRy = ((ovalBottomY - ovalTopY) * 0.5f).coerceAtLeast(cardHPx * 0.80f)
    val ovalRx = (stageW * 0.5f - sideSeatWPx * 0.5f - sideEdgeOffset).coerceAtLeast(cardWPx * 1.05f)

    data class RawSeat(
        val seatCenterX: Float,
        val seatCenterY: Float,
        val handAnchorX: Float,
        val handAnchorY: Float,
        val angleRad: Double,
        val isSideSeat: Boolean,
        val edgeSide: OpponentEdgeSide,
        val plaqueWidthPx: Float,
        val plaqueHeightPx: Float,
    )

    val rawSeats = (0 until seatCount).map { offset ->
        val rad = standardSeatAngleDegrees(offset, seatCount) * PI / 180.0
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val isTopArcSeat = isOvalPerimeter && offset != 0 && sinA < -0.68f
        val isSide = offset != 0 && if (isOvalPerimeter) !isTopArcSeat else abs(cosA) > 0.58f
        val edgeSide = edgeSideForSeat(rad, isSide)
        val pW = if (isSide) sideSeatWPx else topSeatWPx
        val pH = if (isSide) sideSeatHPx else topSeatHPx

        val seatCenterX = when {
            offset == 0 -> cx
            // Keep side seats softly curved yet hugging the side gutters so the inner carpet arena
            // stays wide and unobstructed for 6–10 played cards.
            isOvalPerimeter && isSide && cosA > 0f -> (cx + ovalRx * (0.91f + 0.09f * abs(cosA)))
                .coerceIn(pW * 0.5f + edgeMargin, stageW - pW * 0.5f - edgeMargin)
            isOvalPerimeter && isSide && cosA < 0f -> (cx - ovalRx * (0.91f + 0.09f * abs(cosA)))
                .coerceIn(pW * 0.5f + edgeMargin, stageW - pW * 0.5f - edgeMargin)
            isOvalPerimeter -> (cx + cosA * ovalRx).coerceIn(pW * 0.5f + edgeMargin, stageW - pW * 0.5f - edgeMargin)
            isSide && cosA > 0f -> (stageW - pW * 0.5f - sideEdgeOffset).coerceAtLeast(cx + ringRx * 0.72f)
            isSide && cosA < 0f -> (pW * 0.5f + sideEdgeOffset).coerceAtMost(cx - ringRx * 0.72f)
            else -> (cx + cosA * (ringRx * 0.90f)).coerceIn(pW * 0.5f + edgeMargin, stageW - pW * 0.5f - edgeMargin)
        }
        val seatCenterY = when {
            offset == 0 -> (stageH - 6f).coerceIn(cy + ringRy * 0.74f, stageH)
            isOvalPerimeter -> {
                if (isTopArcSeat) {
                    // Keep the top arc seats in one crisp horizontal row so the played-card ring
                    // below them stays centered and each card clearly sits in front of its owner.
                    topEdgeOffset + pH * 0.5f
                } else {
                    val minSeatY = topEdgeOffset + pH * 0.5f
                    val maxSeatY = (stageH - bottomGutter - pH * 0.5f).coerceAtLeast(minSeatY)
                    (ovalCenterY + sinA * ovalRy).coerceIn(minSeatY, maxSeatY)
                }
            }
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

        RawSeat(
            seatCenterX = seatCenterX,
            seatCenterY = seatCenterY,
            handAnchorX = handAnchorX,
            handAnchorY = handAnchorY,
            angleRad = rad,
            isSideSeat = isSide,
            edgeSide = edgeSide,
            plaqueWidthPx = pW,
            plaqueHeightPx = pH,
        )
    }

    // Derive the strictly plaque-free inner carpet arena directly from actual rendered seat plaques
    // so played cards NEVER overlap any opponent nameplate OR any other played card.
    var arenaLeft = edgeMargin + clearancePx
    var arenaRight = stageW - edgeMargin - clearancePx
    var arenaTop = edgeMargin + clearancePx
    val arenaBottom = (stageH - bottomGutter).coerceAtLeast(arenaTop + 24f)

    rawSeats.forEachIndexed { offset, seat ->
        if (offset == 0) return@forEachIndexed
        val plaqueLeft = (seat.seatCenterX - seat.plaqueWidthPx * 0.5f)
            .coerceIn(2f, (stageW - seat.plaqueWidthPx - 2f).coerceAtLeast(2f))
        val plaqueTop = (seat.seatCenterY - seat.plaqueHeightPx * 0.5f)
            .coerceIn(2f, (stageH - seat.plaqueHeightPx - 2f).coerceAtLeast(2f))
        val plaqueRight = plaqueLeft + seat.plaqueWidthPx
        val plaqueBottom = plaqueTop + seat.plaqueHeightPx

        if (seat.isSideSeat) {
            if (seat.seatCenterX < cx) {
                arenaLeft = maxOf(arenaLeft, plaqueRight + clearancePx)
            } else {
                arenaRight = minOf(arenaRight, plaqueLeft - clearancePx)
            }
        } else {
            arenaTop = maxOf(arenaTop, plaqueBottom + clearancePx)
        }
    }

    // Guard against degenerate tiny viewports
    if (arenaRight - arenaLeft < 40f) {
        val fallbackPad = (stageW * 0.16f).coerceAtLeast(4f)
        arenaLeft = fallbackPad
        arenaRight = (stageW - fallbackPad).coerceAtLeast(arenaLeft + 24f)
    }
    if (arenaBottom - arenaTop < 40f) {
        val fallbackTop = (stageH * 0.18f).coerceAtLeast(4f)
        arenaTop = fallbackTop
    }

    val trickGapPx = clearancePx.coerceAtLeast(4f)
    val trickLayout = computeNonOverlappingTrickLayout(
        arenaLeft = arenaLeft,
        arenaTop = arenaTop,
        arenaRight = arenaRight,
        arenaBottom = arenaBottom,
        seatAnglesRad = rawSeats.map { it.angleRad },
        preferredCardW = cardWPx,
        preferredCardH = cardHPx,
        minGapPx = trickGapPx,
        maxWinnerScale = 1.05f,
    )

    val seats = rawSeats.mapIndexed { idx, raw ->
        val slot = trickLayout.slots[idx]
        CompactEdgeSeatPoint(
            seatCenterX = raw.seatCenterX,
            seatCenterY = raw.seatCenterY,
            handAnchorX = raw.handAnchorX,
            handAnchorY = raw.handAnchorY,
            cardLandingX = slot.centerX,
            cardLandingY = slot.centerY,
            cardAngleDeg = slot.angleDeg,
            angleRad = raw.angleRad,
            isSideSeat = raw.isSideSeat,
            edgeSide = raw.edgeSide,
            plaqueWidthPx = raw.plaqueWidthPx,
            plaqueHeightPx = raw.plaqueHeightPx,
        )
    }

    return CompactEdgeTableGeometry(
        cx = (arenaLeft + arenaRight) * 0.5f,
        cy = (arenaTop + arenaBottom) * 0.5f,
        ringRx = ringRx,
        ringRy = ringRy,
        seats = seats,
        fittedCardWPx = trickLayout.cardWPx,
        fittedCardHPx = trickLayout.cardHPx,
        arenaLeft = arenaLeft,
        arenaTop = arenaTop,
        arenaRight = arenaRight,
        arenaBottom = arenaBottom,
        usesGridFormation = trickLayout.usesGridFormation,
    )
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
            val norm = if (visibleCount <= 1) 0f else (i.toFloat() / (visibleCount - 1).toFloat()) * 2f - 1f // -1..+1
            val archCurve = (1f - norm * norm) // 0 at ends, 1 at middle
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
    deckSkin: ShelemDeckSkin,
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

