package com.example.games.shelem.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/**
 * Velocity-aware cubic-bezier throw easing: ultra-responsive instant release from the hand
 * with silky exponential deceleration as the card settles onto the felt.
 */
val PhysicalCardThrowEasing = CubicBezierEasing(0.14f, 0.90f, 0.22f, 1.0f)

/**
 * Density-independent swipe thresholds (in dp and dp/sec) for throwing or raising a card
 * from [ShelemFannedHand].
 */
object CardSwipePhysics {
    const val COMMIT_DISTANCE_DP: Float = 44f
    const val RAISE_DISTANCE_DP: Float = 14f
    const val MAX_DRAG_UP_DP: Float = 164f
    const val MAX_DRAG_DOWN_DP: Float = 18f
    const val MAX_DRAG_SIDE_DP: Float = 44f
    const val FLING_VELOCITY_DP_PER_SEC: Float = 660f
    const val MIN_FLING_TRAVEL_DP: Float = 16f
    const val SYNTHETIC_BUTTON_VELOCITY_DP_PER_SEC: Float = -1420f
}

/**
 * Outcome of releasing a vertical card drag gesture in [ShelemFannedHand].
 */
enum class CardSwipeReleaseAction {
    NONE,
    RAISE,
    THROW,
}

/**
 * Pure, testable decision function evaluating whether a released drag should throw, raise, or cancel.
 * Combines density-independent upward travel distance with real finger fling velocity.
 */
fun evaluateCardSwipeRelease(
    dragYPx: Float,
    velocityYPxPerSec: Float,
    density: Float,
): CardSwipeReleaseAction {
    val safeDensity = density.coerceAtLeast(0.5f)
    val commitDistPx = CardSwipePhysics.COMMIT_DISTANCE_DP * safeDensity
    val raiseDistPx = CardSwipePhysics.RAISE_DISTANCE_DP * safeDensity
    val flingVelPx = CardSwipePhysics.FLING_VELOCITY_DP_PER_SEC * safeDensity
    val minFlingTravelPx = CardSwipePhysics.MIN_FLING_TRAVEL_DP * safeDensity

    return when {
        dragYPx <= -commitDistPx -> CardSwipeReleaseAction.THROW
        velocityYPxPerSec <= -flingVelPx && dragYPx <= -minFlingTravelPx -> CardSwipeReleaseAction.THROW
        dragYPx <= -raiseDistPx -> CardSwipeReleaseAction.RAISE
        else -> CardSwipeReleaseAction.NONE
    }
}

/**
 * Reusable mutable pose holder to avoid per-frame object allocations inside `graphicsLayer { ... }`.
 */
class MutableCardFlightPose(
    var x: Float = 0f,
    var y: Float = 0f,
    var scale: Float = 1f,
    var rotationDeg: Float = 0f,
    var rotationXDeg: Float = 0f,
    var alpha: Float = 1f,
)

/**
 * Computes a physically weighted, velocity-continuous card-throw pose in-place into [out]
 * with ZERO heap allocations per frame.
 *
 * - When [hasLaunchVelocity] is true (local swipe, double-tap, or Play button), uses a cubic
 *   Hermite / velocity-preserving curve starting from the exact hand/finger release position,
 *   exact hand-to-table scale ratio [startScale], and exact release rotation [startAngleDeg].
 * - When [hasLaunchVelocity] is false (opponent edge-fan toss), uses a crisp natural wrist-arc
 *   parabola with subtle 3D loft and instant readability.
 */
fun evaluatePhysicalCardThrowPose(
    startX: Float,
    startY: Float,
    landX: Float,
    landY: Float,
    progress: Float,
    finalAngleDeg: Float,
    spinSign: Float = 1f,
    isWinnerHighlight: Boolean = false,
    startScale: Float = 0.86f,
    startAngleDeg: Float = Float.NaN,
    velocityXPxPerSec: Float = 0f,
    velocityYPxPerSec: Float = 0f,
    durationSec: Float = CARD_THROW_DURATION_MS / 1000f,
    hasLaunchVelocity: Boolean = false,
    out: MutableCardFlightPose,
) {
    val t = progress.coerceIn(0f, 1f)
    val inv = 1f - t
    val dx = landX - startX
    val dy = landY - startY
    val dist = hypot(dx, dy).coerceAtLeast(1f)

    if (hasLaunchVelocity) {
        // Cubic Bézier whose initial tangent matches the finger/button launch impulse
        // (clamped to keep extreme flings silky and strictly inside the playfield).
        val maxImpulse = (dist * 0.65f).coerceIn(36f, 220f)
        val rawVx = (velocityXPxPerSec * durationSec * 0.30f).coerceIn(-maxImpulse * 0.55f, maxImpulse * 0.55f)
        val rawVy = (velocityYPxPerSec * durationSec * 0.30f).coerceIn(-maxImpulse, maxImpulse * 0.25f)

        val perpX = (-dy / dist) * spinSign
        val perpY = (dx / dist) * spinSign
        val subtleArc = (dist * 0.055f).coerceIn(3f, 22f)

        val c1x = startX + dx * 0.24f + rawVx * 0.62f + perpX * subtleArc
        val c1y = startY + dy * 0.24f + rawVy * 0.62f + perpY * subtleArc
        val c2x = startX + dx * 0.84f + perpX * (subtleArc * 0.35f)
        val c2y = startY + dy * 0.84f + perpY * (subtleArc * 0.35f)

        val inv2 = inv * inv
        val inv3 = inv2 * inv
        val t2 = t * t
        val t3 = t2 * t

        out.x = inv3 * startX + 3f * inv2 * t * c1x + 3f * inv * t2 * c2x + t3 * landX
        out.y = inv3 * startY + 3f * inv2 * t * c1y + 3f * inv * t2 * c2y + t3 * landY
    } else {
        val perpX = (-dy / dist) * spinSign
        val perpY = (dx / dist) * spinSign
        val bend = (dist * 0.13f).coerceIn(6f, 36f)
        val liftY = -(dist * 0.055f).coerceIn(4f, 18f)

        val ctrlX = (startX + landX) * 0.5f + perpX * bend
        val ctrlY = (startY + landY) * 0.5f + perpY * bend + liftY

        out.x = inv * inv * startX + 2f * inv * t * ctrlX + t * t * landX
        out.y = inv * inv * startY + 2f * inv * t * ctrlY + t * t * landY
    }

    val arcLift = sin(PI * t.toDouble()).toFloat()
    val settleScale = if (isWinnerHighlight) 1.05f else 1.0f
    // Subtle physical loft in mid-air + crisp flat settle onto the table felt
    val loftBoost = if (hasLaunchVelocity) 0.045f * arcLift else 0.065f * arcLift
    out.scale = startScale + (settleScale - startScale) * t + loftBoost

    // Gentle 3D pitch: launches subtly angled and lays flat on contact
    out.rotationXDeg = if (hasLaunchVelocity) {
        (-11f * inv * inv) + (4f * arcLift * inv)
    } else {
        (-13f * inv * inv) + (4.5f * arcLift * inv)
    }

    // Smooth angle continuity from exact hand/drag angle into resting table angle
    val baseStartAngle = if (startAngleDeg.isNaN()) {
        finalAngleDeg + spinSign * 16f
    } else {
        startAngleDeg
    }
    val spinDecay = inv.toDouble().pow(1.65).toFloat()
    val gentleWhip = if (hasLaunchVelocity) spinSign * 3.5f * arcLift else 0f
    out.rotationDeg = finalAngleDeg + (baseStartAngle - finalAngleDeg) * spinDecay + gentleWhip

    // Local launches stay 100% opaque from Frame 0 (zero blink/fade-in); opponent edge tosses fade in crisply
    out.alpha = if (hasLaunchVelocity) {
        1f
    } else {
        (0.86f + 0.14f * (t * 8f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
    }
}

/**
 * Computes a responsive throw duration (in ms) scaled by travel distance and upward fling speed
 * so brisk swipes snap rapidly onto the felt while relaxed taps glide with tactile grace.
 */
fun computeDynamicThrowDurationMs(
    distancePx: Float,
    velocityYPxPerSec: Float,
    density: Float,
): Int {
    val safeDensity = density.coerceAtLeast(0.5f)
    val distDp = (distancePx / safeDensity).coerceIn(60f, 460f)
    val baseMs = 195f + ((distDp - 60f) / 400f) * 65f // 195..260ms
    val speedDp = (abs(velocityYPxPerSec) / safeDensity).coerceIn(0f, 3200f)
    val speedBoostMs = ((speedDp - 600f).coerceAtLeast(0f) / 2600f) * 55f
    return (baseMs - speedBoostMs).toInt().coerceIn(170, 260)
}

/**
 * Live geometry snapshot of a card currently resting or dragged inside [ShelemFannedHand].
 * Stored in a plain non-snapshot map so layout/drag updates trigger ZERO recompositions.
 */
class HandCardAnchor(
    var rootCenterX: Float = 0f,
    var rootCenterY: Float = 0f,
    var rotationDeg: Float = 0f,
    var scale: Float = 1f,
    var widthPx: Float = 0f,
    var heightPx: Float = 0f,
    var card: ShelemCard? = null,
    var isTrump: Boolean = false,
    var showPointValues: Boolean = true,
)

/**
 * Pending or active seamless hand-to-table flight for a locally played card.
 * Flies above the hand tray and floating action dock inside [CardThrowFlightOverlay],
 * then hands off on the exact completion frame to the landed table card with zero flicker.
 */
@Stable
class ActiveCardFlight(
    val id: Long,
    val cardId: String,
    val card: ShelemCard,
    val isTrump: Boolean,
    val showPointValues: Boolean,
    val startRootX: Float,
    val startRootY: Float,
    val startRotationDeg: Float,
    val startHandWidthPx: Float,
    val startScale: Float,
    val velocityXPxPerSec: Float,
    val velocityYPxPerSec: Float,
    val createdNanos: Long = System.nanoTime(),
) {
    /** Bound once the target table card mounts in the stage. */
    var targetBound by mutableStateOf(false)
    var landRootX by mutableFloatStateOf(startRootX)
    var landRootY by mutableFloatStateOf(startRootY - 180f)
    var finalAngleDeg by mutableFloatStateOf(0f)
    var targetCardW: Dp by mutableStateOf(64.dp)
    var targetCardH: Dp by mutableStateOf(92.dp)
    var targetCardWPx by mutableFloatStateOf(startHandWidthPx.coerceAtLeast(1f))
    var targetCompact by mutableStateOf(false)
    var targetIsWinner by mutableStateOf(false)

    /**
     * While `true`, [CardThrowFlightOverlay] renders the flying card at top Z-order and the
     * destination table card stays transparent (`alpha = 0f`). Flips to `false` on the exact
     * frame the flight lands so the table card seamlessly takes over at the identical pixel.
     */
    var isOverlayActive by mutableStateOf(true)
}

/**
 * Shared, zero-recomposition coordinator bridging [ShelemFannedHand], Play buttons,
 * table stages, and [CardThrowFlightOverlay] across Shelem, Hokm, Hearts, and Haft Khabis.
 */
@Stable
class CardThrowFlightCoordinator {
    private val anchors = HashMap<String, HandCardAnchor>(24)
    private var nextFlightId = 1L

    /** Active flights currently rendered in [CardThrowFlightOverlay]. */
    val activeFlights = mutableStateListOf<ActiveCardFlight>()

    /** Plain map for O(1) lookup by cardId from table cards without iterating lists. */
    private val flightsByCardId = HashMap<String, ActiveCardFlight>(4)

    /**
     * Records a hand card's current root-window center, rotation, scale, and card metadata.
     * Mutates an existing entry in-place to avoid per-frame allocations and recompositions.
     */
    fun updateHandAnchor(
        cardId: String,
        card: ShelemCard,
        rootCenterX: Float,
        rootCenterY: Float,
        rotationDeg: Float,
        scale: Float,
        widthPx: Float,
        heightPx: Float,
        isTrump: Boolean,
        showPointValues: Boolean,
    ) {
        val anchor = anchors.getOrPut(cardId) { HandCardAnchor() }
        anchor.card = card
        anchor.rootCenterX = rootCenterX
        anchor.rootCenterY = rootCenterY
        anchor.rotationDeg = rotationDeg
        anchor.scale = scale
        anchor.widthPx = widthPx
        anchor.heightPx = heightPx
        anchor.isTrump = isTrump
        anchor.showPointValues = showPointValues
    }

    fun removeHandAnchor(cardId: String) {
        anchors.remove(cardId)
    }

    /**
     * Synchronously starts a seamless hand-to-table flight from the exact visual position
     * of [cardId] in [ShelemFannedHand] (called by swipe-up, double-tap, OR Play button).
     */
    fun launchCardFromHand(
        cardId: String,
        fallbackCard: ShelemCard? = null,
        extraOffsetXPx: Float = 0f,
        extraOffsetYPx: Float = 0f,
        rotationOverrideDeg: Float? = null,
        scaleOverride: Float? = null,
        velocityXPxPerSec: Float = 0f,
        velocityYPxPerSec: Float = 0f,
    ): ActiveCardFlight? {
        val anchor = anchors[cardId] ?: return null
        val card = anchor.card ?: fallbackCard ?: return null
        if (anchor.widthPx <= 1f || anchor.heightPx <= 1f) return null

        // Replace any stale flight for the same card id
        flightsByCardId.remove(cardId)?.let { old ->
            old.isOverlayActive = false
            activeFlights.remove(old)
        }

        val flight = ActiveCardFlight(
            id = nextFlightId++,
            cardId = cardId,
            card = card,
            isTrump = anchor.isTrump,
            showPointValues = anchor.showPointValues,
            startRootX = anchor.rootCenterX + extraOffsetXPx,
            startRootY = anchor.rootCenterY + extraOffsetYPx,
            startRotationDeg = rotationOverrideDeg ?: anchor.rotationDeg,
            startHandWidthPx = anchor.widthPx,
            startScale = scaleOverride ?: anchor.scale,
            velocityXPxPerSec = velocityXPxPerSec,
            velocityYPxPerSec = velocityYPxPerSec,
        )
        flightsByCardId[cardId] = flight
        activeFlights.add(flight)
        return flight
    }

    /**
     * Called by a newly mounted table card (`ThrownTrickCard` / Haft Khabis top discard)
     * to claim an active hand-launched flight and bind its exact landing coordinates in root space.
     * Returns the [ActiveCardFlight] if this card is being flown by the overlay, or `null` for
     * opponent/remote cards that should run their standard table-stage throw animation.
     */
    fun bindTableTarget(
        cardId: String,
        landRootX: Float,
        landRootY: Float,
        finalAngleDeg: Float,
        cardW: Dp,
        cardH: Dp,
        cardWPx: Float,
        compact: Boolean,
        isWinner: Boolean = false,
    ): ActiveCardFlight? {
        val flight = flightsByCardId[cardId] ?: return null
        val ageMs = (System.nanoTime() - flight.createdNanos) / 1_000_000L
        if (ageMs > 750L) {
            finishFlight(flight)
            return null
        }
        flight.landRootX = landRootX
        flight.landRootY = landRootY
        flight.finalAngleDeg = finalAngleDeg
        flight.targetCardW = cardW
        flight.targetCardH = cardH
        flight.targetCardWPx = cardWPx.coerceAtLeast(1f)
        flight.targetCompact = compact
        flight.targetIsWinner = isWinner
        flight.targetBound = true
        return flight
    }

    /**
     * Updates live target coordinates if the table layout shifts slightly mid-flight.
     */
    fun updateBoundTarget(
        flight: ActiveCardFlight,
        landRootX: Float,
        landRootY: Float,
        finalAngleDeg: Float,
        isWinner: Boolean,
    ) {
        if (!flight.isOverlayActive) return
        flight.landRootX = landRootX
        flight.landRootY = landRootY
        flight.finalAngleDeg = finalAngleDeg
        flight.targetIsWinner = isWinner
    }

    fun finishFlight(flight: ActiveCardFlight) {
        flight.isOverlayActive = false
        if (flightsByCardId[flight.cardId] === flight) {
            flightsByCardId.remove(flight.cardId)
        }
        activeFlights.remove(flight)
    }

    fun cancelCardFlight(cardId: String) {
        flightsByCardId.remove(cardId)?.let { flight ->
            flight.isOverlayActive = false
            activeFlights.remove(flight)
        }
    }
}

val LocalCardThrowCoordinator = compositionLocalOf<CardThrowFlightCoordinator?> { null }

@Composable
fun rememberCardThrowFlightCoordinator(): CardThrowFlightCoordinator =
    remember { CardThrowFlightCoordinator() }

/**
 * Full-playfield non-clipping GPU overlay that renders locally thrown cards as they launch
 * directly from the player's finger/hand slot, glide cleanly OVER the floating action dock,
 * and settle pixel-perfectly onto their table landing slot with zero recompositions per frame.
 */
@Composable
fun CardThrowFlightOverlay(
    coordinator: CardThrowFlightCoordinator,
    deckSkin: ShelemDeckSkin,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    val overlayRootOrigin = remember { MutableOffsetHolder() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                overlayRootOrigin.x = pos.x
                overlayRootOrigin.y = pos.y
            },
    ) {
        coordinator.activeFlights.forEach { flight ->
            key(flight.id) {
                OverlayFlyingCard(
                    flight = flight,
                    overlayRootOrigin = overlayRootOrigin,
                    coordinator = coordinator,
                    deckSkin = deckSkin,
                    isPersian = isPersian,
                )
            }
        }
    }
}

/**
 * Non-snapshot mutable coordinate holder used inside `onGloballyPositioned` and `graphicsLayer`
 * to track container root origins with ZERO Compose recompositions.
 */
class MutableOffsetHolder(
    var x: Float = 0f,
    var y: Float = 0f,
) {
    fun toOffset(): Offset = Offset(x, y)
}

@Composable
private fun OverlayFlyingCard(
    flight: ActiveCardFlight,
    overlayRootOrigin: MutableOffsetHolder,
    coordinator: CardThrowFlightCoordinator,
    deckSkin: ShelemDeckSkin,
    isPersian: Boolean,
) {
    val density = LocalDensity.current
    val progress = remember(flight.id) { Animatable(0f) }
    val poseScratch = remember(flight.id) { MutableCardFlightPose() }

    // Wait briefly if target is still binding (e.g. online latency); in local play targetBound is true on Frame 0!
    LaunchedEffect(flight.id, flight.targetBound) {
        if (!flight.targetBound) {
            delay(520L)
            if (!flight.targetBound) {
                coordinator.finishFlight(flight)
            }
            return@LaunchedEffect
        }
        val dist = hypot(flight.landRootX - flight.startRootX, flight.landRootY - flight.startRootY)
        val durationMs = computeDynamicThrowDurationMs(
            distancePx = dist,
            velocityYPxPerSec = flight.velocityYPxPerSec,
            density = density.density,
        )
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = PhysicalCardThrowEasing),
        )
        coordinator.finishFlight(flight)
    }

    val cardW = flight.targetCardW
    val cardH = flight.targetCardH
    val cardWPx = with(density) { cardW.toPx() }
    val cardHPx = with(density) { cardH.toPx() }
    val halfW = cardWPx * 0.5f
    val halfH = cardHPx * 0.5f

    Box(
        modifier = Modifier
            .zIndex(50f)
            .graphicsLayer {
                if (!flight.isOverlayActive) {
                    alpha = 0f
                    return@graphicsLayer
                }
                val ox = overlayRootOrigin.x
                val oy = overlayRootOrigin.y
                val localStartX = flight.startRootX - ox
                val localStartY = flight.startRootY - oy
                val localLandX = flight.landRootX - ox
                val localLandY = flight.landRootY - oy

                // Morph seamlessly from exact hand card size to target table card size
                val sizeRatio = (flight.startHandWidthPx / flight.targetCardWPx.coerceAtLeast(1f))
                    .coerceIn(0.84f, 1.48f)
                val initialScale = sizeRatio * flight.startScale
                val spinSign = if (localStartX >= localLandX) -1f else 1f
                val dist = hypot(localLandX - localStartX, localLandY - localStartY)
                val durationSec = computeDynamicThrowDurationMs(
                    distancePx = dist,
                    velocityYPxPerSec = flight.velocityYPxPerSec,
                    density = this.density,
                ) / 1000f

                evaluatePhysicalCardThrowPose(
                    startX = localStartX,
                    startY = localStartY,
                    landX = localLandX,
                    landY = localLandY,
                    progress = progress.value,
                    finalAngleDeg = flight.finalAngleDeg,
                    spinSign = spinSign,
                    isWinnerHighlight = flight.targetIsWinner,
                    startScale = initialScale,
                    startAngleDeg = flight.startRotationDeg,
                    velocityXPxPerSec = flight.velocityXPxPerSec,
                    velocityYPxPerSec = flight.velocityYPxPerSec,
                    durationSec = durationSec,
                    hasLaunchVelocity = true,
                    out = poseScratch,
                )
                translationX = poseScratch.x - halfW
                translationY = poseScratch.y - halfH
                scaleX = poseScratch.scale
                scaleY = poseScratch.scale
                rotationZ = poseScratch.rotationDeg
                rotationX = poseScratch.rotationXDeg
                cameraDistance = 14f * this.density
                alpha = poseScratch.alpha
            },
    ) {
        ShelemPlayingCard(
            card = flight.card,
            deckSkin = deckSkin,
            isPersian = isPersian,
            width = cardW,
            height = cardH,
            isTrump = flight.isTrump,
            isHighlighted = flight.targetIsWinner,
            compact = flight.targetCompact,
            showPointValues = flight.showPointValues,
            inFlight = true,
        )
    }
}
