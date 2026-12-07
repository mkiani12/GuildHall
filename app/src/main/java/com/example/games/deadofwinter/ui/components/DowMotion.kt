package com.example.games.deadofwinter.ui

/*
 * This file lives under ui/components/ per the foundation task, but intentionally declares the
 * `com.example.games.deadofwinter.ui` package so the published contract remains
 * `ui.DowMotion` / `ui.rememberDowMotion` (design bible §7.1). Moving the file to ui/ later needs
 * no source change.
 */

import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * INK & FROST — the shared motion language for Dead of Winter.
 *
 * Durations are the tokens from the redesign bible. Spatial entrances use emphasized-decelerate;
 * exits use accelerate; spring specs are reserved for objects that land on the table (cards,
 * tokens, dice). At most two motions should run at once; every choreography is skippable by tap.
 *
 * Reduced motion: provide [LocalReducedMotion] (or the system animator scale) and the modifiers
 * below drop transforms and run an 80 ms crossfade instead. Outcomes always keep a static label.
 */
object DowMotion {
    // Durations (milliseconds) --------------------------------------------
    const val Tap = 90
    const val Lift = 120
    const val Settle = 160
    const val Flip = 200
    const val Deal = 220
    const val Draw = 280
    const val StampIn = 140
    const val StampHold = 60
    const val StampOut = 120
    const val Tear = 260
    const val SealCrack = 320
    const val Phase = 420
    const val CurtainClose = 260
    const val CurtainOpen = 300
    const val DiceTumble = 380
    const val DiceBounce = 120
    const val DiceBounceSmall = 80
    const val DiceHold = 450
    const val Damage = 240
    const val Handoff = 480
    const val Camera = 260
    const val Fit = 320
    const val Victory = 900
    const val ToastIn = 180
    const val ToastHold = 2400
    const val ToastOut = 180
    const val Stagger = 70
    const val Shake = 240
    const val ReducedCrossfade = 80

    // Easings --------------------------------------------------------------
    val Emphasized: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val Accelerate: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    val FastOut: Easing = CubicBezierEasing(0f, 0f, 0.2f, 1f)
    val FastIn: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    // Springs --------------------------------------------------------------
    val LiftSpring = spring<Float>(dampingRatio = 0.78f, stiffness = 320f)
    val SettleSpring = spring<Float>(dampingRatio = 0.82f, stiffness = 420f)
    val DiceBounceSpring = spring<Float>(dampingRatio = 0.55f, stiffness = 520f)

    /** Set by the host (match setup / lobby) and by [rememberDowMotion]. */
    val LocalReducedMotion = staticCompositionLocalOf { false }

    // Standard animation specs, ready to hand to animate*AsState.
    fun <T> tapSpec(): androidx.compose.animation.core.AnimationSpec<T> =
        tween(Tap, easing = EmphasizedDecelerate)

    fun <T> settleSpec(): androidx.compose.animation.core.AnimationSpec<T> =
        tween(Settle, easing = EmphasizedDecelerate)

    fun <T> exitSpec(): androidx.compose.animation.core.AnimationSpec<T> =
        tween(StampOut, easing = Accelerate)

    fun staggerDelay(index: Int, stepMs: Int = Stagger): Int =
        (index.coerceAtLeast(0) * stepMs.coerceAtLeast(0))
}

/**
 * Effective motion settings for one composition: explicit reduced-motion plus the Android
 * animator-duration scale. A zero system scale is treated as reduced motion.
 */
@Immutable
class DowMotionState internal constructor(
    val reduced: Boolean,
    val systemScale: Float,
) {
    val crossfadeMs: Int = DowMotion.ReducedCrossfade

    fun duration(baseMs: Int): Int =
        if (reduced) DowMotion.ReducedCrossfade
        else (baseMs.coerceAtLeast(0) * systemScale).roundToInt().coerceAtLeast(0)
}

@Composable
fun rememberDowMotion(): DowMotionState {
    val localReduced = DowMotion.LocalReducedMotion.current
    val context = LocalContext.current
    val systemScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
    }.coerceAtLeast(0f)
    val reduced = localReduced || systemScale <= 0.01f
    return remember(reduced, systemScale) { DowMotionState(reduced, systemScale) }
}

@Composable
fun DowMotionProvider(reducedMotion: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(DowMotion.LocalReducedMotion provides reducedMotion, content = content)
}

// ---------------------------------------------------------------------------
// Modifiers
// ---------------------------------------------------------------------------

/**
 * Press feedback for tiles, dice, cards and buttons: 0.97 scale for [DowMotion.Tap].
 *
 * Pass the same [interactionSource] the clickable uses for the most reliable signal; with no
 * source the modifier observes raw pointer down/up without consuming the gesture.
 */
fun Modifier.dowPress(
    interactionSource: InteractionSource? = null,
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
): Modifier = composed {
    val reduced = DowMotion.LocalReducedMotion.current
    val internalSource = remember { MutableInteractionSource() }
    val source = interactionSource ?: internalSource
    val pressedBySource by source.collectIsPressedAsState()
    var pressedDirect by remember { mutableStateOf(false) }
    val pressed = enabled && (pressedBySource || pressedDirect)
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) pressedScale else 1f,
        animationSpec = tween(DowMotion.Tap, easing = DowMotion.EmphasizedDecelerate),
        label = "dowPressScale",
    )
    this
        .pointerInput(interactionSource == null, enabled) {
            if (interactionSource == null && enabled) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressedDirect = true
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        pressedDirect = false
                    }
                }
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

/**
 * Lift for a selected card/token/standee: 4dp rise with a spring and a deeper contact shadow.
 */
fun Modifier.dowLift(
    lifted: Boolean,
    lift: Dp = 4.dp,
    shadowElevation: Dp = 10.dp,
    enabled: Boolean = true,
): Modifier = composed {
    val reduced = DowMotion.LocalReducedMotion.current
    val progress by animateFloatAsState(
        targetValue = if (lifted && enabled && !reduced) 1f else 0f,
        animationSpec = DowMotion.LiftSpring,
        label = "dowLift",
    )
    val density = LocalDensity.current
    val liftPx = with(density) { lift.toPx() }
    val shadowPx = with(density) { shadowElevation.toPx() }
    graphicsLayer {
        translationY = -liftPx * progress
        this.shadowElevation = shadowPx * progress
    }
}

/**
 * Shake for an invalid choice or a rejected die. Changing [trigger] to a non-null value plays one
 * 240 ms shake; the initial composition is not shaken.
 */
fun Modifier.dowShake(
    trigger: Any?,
    magnitude: Dp = 3.dp,
    enabled: Boolean = true,
): Modifier = composed {
    val reduced = DowMotion.LocalReducedMotion.current
    val progress = remember { Animatable(0f) }
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(trigger) {
        if (!armed) {
            armed = true
            return@LaunchedEffect
        }
        if (trigger != null && enabled && !reduced) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(DowMotion.Shake, easing = LinearEasing),
            )
            progress.snapTo(0f)
        }
    }
    val magnitudePx = with(LocalDensity.current) { magnitude.toPx() }
    graphicsLayer {
        translationX =
            sin(progress.value * Math.PI.toFloat() * 6f) * (1f - progress.value) * magnitudePx
    }
}

/**
 * Flip a face-up/face-down object around Y. For content that must swap at the midpoint use
 * [DowFlipCard].
 */
fun Modifier.dowFlip(
    revealed: Boolean,
    durationMs: Int = DowMotion.Flip,
    enabled: Boolean = true,
): Modifier = composed {
    val reduced = DowMotion.LocalReducedMotion.current
    val rotation by animateFloatAsState(
        targetValue = if (revealed) 180f else 0f,
        animationSpec = tween(
            if (reduced) DowMotion.ReducedCrossfade else durationMs.coerceAtLeast(0),
            easing = DowMotion.Emphasized,
        ),
        label = "dowFlip",
    )
    graphicsLayer {
        rotationY = if (enabled && !reduced) rotation else 0f
        cameraDistance = 12f * density
    }
}

/**
 * Paper unfold for dialogs, sheets, stamps and tokens: fade plus a 0.96 scaleY settle.
 */
fun Modifier.dowReveal(
    visible: Boolean,
    delayMs: Int = 0,
    enabled: Boolean = true,
): Modifier = composed {
    val reduced = DowMotion.LocalReducedMotion.current
    var target by remember { mutableStateOf(false) }
    LaunchedEffect(visible, enabled) {
        if (!enabled) {
            target = visible
        } else if (visible) {
            if (delayMs > 0) delay(delayMs.toLong())
            target = true
        } else {
            target = false
        }
    }
    val progress by animateFloatAsState(
        targetValue = if (target) 1f else 0f,
        animationSpec = tween(
            if (reduced) DowMotion.ReducedCrossfade else DowMotion.Settle,
            easing = DowMotion.EmphasizedDecelerate,
        ),
        label = "dowReveal",
    )
    graphicsLayer {
        alpha = progress
        scaleY = if (reduced) 1f else 0.96f + 0.04f * progress
        transformOrigin = TransformOrigin(0.5f, 0f)
    }
}

/**
 * First-composition stagger for rails, hand fans, roster rows and victory rows. Each item fades
 * and rises 6dp after `index × 70ms`; reduced motion reveals everything immediately.
 */
fun Modifier.dowStagger(
    index: Int,
    stepMs: Int = DowMotion.Stagger,
    distance: Dp = 6.dp,
    enabled: Boolean = true,
): Modifier = composed {
    val reduced = DowMotion.LocalReducedMotion.current
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (reduced || !enabled) {
            started = true
        } else {
            val wait = DowMotion.staggerDelay(index, stepMs)
            if (wait > 0) delay(wait.toLong())
            started = true
        }
    }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(
            if (reduced) DowMotion.ReducedCrossfade else DowMotion.Draw,
            easing = DowMotion.EmphasizedDecelerate,
        ),
        label = "dowStagger",
    )
    val distancePx = with(LocalDensity.current) { distance.toPx() }
    graphicsLayer {
        alpha = progress
        translationY = if (reduced) 0f else (1f - progress) * distancePx
    }
}

/**
 * Danger pulse used by two-filled condition tracks and threatened doors. Reduced motion leaves
 * the object static; the caller must also render a static label.
 */
fun Modifier.dowPulse(
    active: Boolean,
    enabled: Boolean = true,
    maxScale: Float = 1.045f,
    minAlpha: Float = 0.55f,
    durationMs: Int = 900,
): Modifier = composed {
    val reduced = DowMotion.LocalReducedMotion.current
    val phase = if (active && enabled && !reduced) {
        val transition = rememberInfiniteTransition(label = "dowPulse")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMs.coerceAtLeast(1), easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "dowPulsePhase",
        )
        animated
    } else {
        0f
    }
    graphicsLayer {
        if (active && enabled && !reduced) {
            val angle = (phase * 2f * PI.toFloat()).toDouble()
            val wave = (0.5 - 0.5 * kotlin.math.cos(angle)).toFloat()
            val scale = 1f + (maxScale - 1f) * wave
            scaleX = scale
            scaleY = scale
            alpha = 1f - (1f - minAlpha) * wave
        }
    }
}

/** Delay helper for choreography that is not expressed as a modifier. */
suspend fun dowStaggerDelay(index: Int, stepMs: Int = DowMotion.Stagger) {
    val wait = DowMotion.staggerDelay(index, stepMs)
    if (wait > 0) delay(wait.toLong())
}

/**
 * A card flip that swaps content at the 90° midpoint so faces are never mirrored.
 */
@Composable
fun DowFlipCard(
    revealed: Boolean,
    modifier: Modifier = Modifier,
    durationMs: Int = DowMotion.Flip,
    front: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
    back: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val motion = rememberDowMotion()
    if (motion.reduced) {
        Crossfade(
            targetState = revealed,
            animationSpec = tween(DowMotion.ReducedCrossfade),
            label = "dowFlipCrossfade",
        ) { showBack ->
            androidx.compose.foundation.layout.Box(modifier) {
                if (showBack) back() else front()
            }
        }
        return
    }
    val rotation by animateFloatAsState(
        targetValue = if (revealed) 180f else 0f,
        animationSpec = tween(
            motion.duration(durationMs),
            easing = DowMotion.Emphasized,
        ),
        label = "dowFlipCard",
    )
    androidx.compose.foundation.layout.Box(
        modifier.graphicsLayer {
            rotationY = rotation
            cameraDistance = 12f * density
        },
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier.graphicsLayer { rotationY = if (rotation > 90f) 180f else 0f },
        ) {
            if (rotation > 90f) back() else front()
        }
    }
}

/*
 * Keep the motion vocabulary in this one file. Builders should use the tokens, [rememberDowMotion]
 * and the `dow*` modifiers above; do not add a second motion system elsewhere.
 */
