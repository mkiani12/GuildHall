package com.example.core.cards

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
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
