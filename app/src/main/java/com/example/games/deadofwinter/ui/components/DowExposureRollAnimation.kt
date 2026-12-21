package com.example.games.deadofwinter.ui.components

import com.example.core.theme.DeadOfWinterArtPalette

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.games.deadofwinter.debug.DowDebug
import com.example.games.deadofwinter.debug.DowDebugCategory
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.model.DowDiceRoll
import com.example.games.deadofwinter.model.DowExposureFace
import com.example.games.deadofwinter.ui.DowStrings
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * One exposure-die roll occurrence. [id] must be unique per occurrence so the cinematic replays
 * and [DowExposureRollOverlay] fires its `onFinished` callback exactly once for each roll.
 */
@Immutable
data class DowExposureRollEvent(
    val id: Long,
    val roll: DowDiceRoll,
)

// Cinematic timeline (animationsEnabled = true):
//   0 .. 1800 ms  die tumbles across the frosted tabletop, 3D multi-axis spin, three damped bounces,
//                 motion trails, lifting/travelling ground shadow and air-frost motes
//   1800 .. 2100 ms landing impact: squash, damped shake, expanding steel/brass rings + accent burst
//   2100 .. 3000 ms outcome reveal: die pops its engraved face glyph + accent halo, result plaque
//                 reveals (~220 ms), holds, and the whole overlay fades out in the final 180 ms
// onFinished() is invoked at the end of the 3000 ms timeline (once per event id).
//
// Reduced motion (animationsEnabled = false): the die is rendered already landed with its final
// outcome face and plaque visible, with no tumble/impact/flash motion, held for
// [EXPOSURE_STATIC_HOLD_MS] (900 ms) before onFinished() is invoked.
private const val EXPOSURE_TOTAL_MS = 1000f
private const val EXPOSURE_TUMBLE_MS = 650f
private const val EXPOSURE_IMPACT_MS = 120f
private const val EXPOSURE_REVEAL_IN_MS = 110f
private const val EXPOSURE_EXIT_MS = 80f
private const val EXPOSURE_ENTER_MS = 60f
private const val EXPOSURE_STATIC_HOLD_MS = 600L

private fun parseExposureFace(roll: DowDiceRoll): DowExposureFace {
    roll.face?.let { raw ->
        DowExposureFace.entries
            .firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
            ?.let { return it }
    }
    return DowExposureFace.BLANK
}

private fun easeOutCubic(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    val inv = 1f - t
    return 1f - inv * inv * inv
}

private fun easeOutBack(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val p = t - 1f
    return 1f + c3 * p * p * p + c1 * p * p
}

private data class ExposureTumblePose(
    val xDp: Float,
    val liftDp: Float,
    val rotX: Float,
    val rotY: Float,
    val rotZ: Float,
    val scale: Float,
)

private data class ExposureThrowSample(
    val xNorm: Float,
    val liftNorm: Float,
    val rotX: Float,
    val rotY: Float,
    val rotZ: Float,
)

/**
 * Deterministic rigid-body style throw for the d12 exposure die.
 *
 * A numerical integration (fixed 1/240s substeps) drives:
 *  - initial horizontal throw from the left edge with air drag and rolling friction,
 *  - gravity and four shrinking tabletop bounces with restitution 0.42,
 *  - 3-axis angular velocity that decays with air/ground friction and settles square to the felt.
 *
 * The result is sampled into normalized 0..1.8s keyframes and scaled into dp by the overlay,
 * so the die's trajectory is real physics rather than a hand-authored sine bounce.
 */
private class ExposureThrowSim(seed: Long) {
    private val samples: List<ExposureThrowSample>
    private val durationSec = 1.8f

    init {
        val rnd = kotlin.random.Random(seed * 6364136223846793005L + 1442695040888963407L)
        val vx0 = 1.58f + (rnd.nextFloat() - 0.5f) * 0.08f
        val vy0 = 2.18f + (rnd.nextFloat() - 0.5f) * 0.16f
        val gravity = 9.0f
        val h0 = 0.28f
        val airDrag = 1.2f
        val groundDrag = 4.5f
        val restitution = 0.42f
        val wx0 = (-430f + (rnd.nextFloat() - 0.5f) * 80f) * 1f
        val wy0 = (560f + (rnd.nextFloat() - 0.5f) * 80f) * 1f
        val wz0 = -300f + (rnd.nextFloat() - 0.5f) * 70f

        val dt = 1f / 240f
        val steps = (durationSec / dt).toInt() + 1
        val out = ArrayList<ExposureThrowSample>(steps + 1)
        var x = -1f
        var vx = vx0
        var h = h0
        var vh = vy0
        var rotX = 0f
        var rotY = 0f
        var rotZ = 0f
        var wx = wx0
        var wy = wy0
        var wz = wz0
        for (step in 0 until steps) {
            val t = step * dt
            val onFloor = h <= 0.0005f && vh <= 0f
            vh -= gravity * dt
            h += vh * dt
            if (h <= 0f) {
                h = 0f
                if (vh < -0.45f) {
                    vh = -vh * restitution
                } else {
                    vh = 0f
                }
            }
            val drag = if (h <= 0f) groundDrag else airDrag
            vx *= kotlin.math.exp((-drag * dt).toDouble()).toFloat()
            x += vx * dt
            vx *= kotlin.math.exp((-airDrag * 0.35f * dt).toDouble()).toFloat()

            // Angular velocity bleeds off with contact friction and air resistance.
            val angularDamp = if (h <= 0f) 2.6f else 0.35f
            wx *= kotlin.math.exp((-angularDamp * dt).toDouble()).toFloat()
            wy *= kotlin.math.exp((-angularDamp * 0.9f * dt).toDouble()).toFloat()
            wz *= kotlin.math.exp((-angularDamp * 1.1f * dt).toDouble()).toFloat()
            rotX += wx * dt
            rotY += wy * dt
            rotZ += wz * dt
            if (onFloor && abs(vh) < 0.01f) {
                // Final contact damping settles the die cleanly onto its face.
                vx *= kotlin.math.exp((-2.2f * dt).toDouble()).toFloat()
            }
            out += ExposureThrowSample(
                xNorm = x,
                liftNorm = h.coerceAtLeast(0f),
                rotX = rotX,
                rotY = rotY,
                rotZ = rotZ,
            )
        }
        val endX = out.last().xNorm
        val lastRotX = out.last().rotX
        val lastRotY = out.last().rotY
        val lastRotZ = out.last().rotZ
        // Normalize the run-out so the die comes to rest centered on the pedestal, and damp the
        // final residual spin to square in the last ~20% of the flight.
        samples = out.mapIndexed { index, sample ->
            val t = (index * dt / durationSec).coerceIn(0f, 1f)
            val centering = smoothstepLocal(((t - 0.80f) / 0.20f).coerceIn(0f, 1f))
            val settle = smoothstepLocal(((t - 0.74f) / 0.26f).coerceIn(0f, 1f))
            ExposureThrowSample(
                xNorm = sample.xNorm - endX * centering,
                liftNorm = sample.liftNorm,
                rotX = (sample.rotX - lastRotX * settle),
                rotY = (sample.rotY - lastRotY * settle),
                rotZ = (sample.rotZ - lastRotZ * settle),
            )
        }
    }

    fun poseAt(tumbleT: Float, travelDp: Float, maxLiftDp: Float): ExposureTumblePose {
        val t = tumbleT.coerceIn(0f, 1f)
        val pos = t * (samples.size - 1)
        val i0 = pos.toInt().coerceIn(0, samples.size - 1)
        val i1 = (i0 + 1).coerceAtMost(samples.size - 1)
        val f = (pos - i0).coerceIn(0f, 1f)
        val a = samples[i0]
        val b = samples[i1]
        val xNorm = a.xNorm + (b.xNorm - a.xNorm) * f
        val liftNorm = a.liftNorm + (b.liftNorm - a.liftNorm) * f
        val travelEase = (xNorm + 1f).coerceIn(0f, 1f)
        return ExposureTumblePose(
            xDp = xNorm * travelDp,
            liftDp = liftNorm * maxLiftDp,
            rotX = a.rotX + (b.rotX - a.rotX) * f,
            rotY = a.rotY + (b.rotY - a.rotY) * f,
            rotZ = a.rotZ + (b.rotZ - a.rotZ) * f,
            scale = 0.74f + 0.26f * (1f - (1f - travelEase) * (1f - travelEase) * (1f - travelEase)),
        )
    }
}

private fun smoothstepLocal(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private class ExposureDiePaths {
    val silhouette = Path()
    val petal = Path()
    val center = Path()
    val inner = Path()
    val glyph = Path()
    val trail = Path()
}

private class FrostMote(
    val x: Float,
    val y: Float,
    val radiusDp: Float,
    val fallSpeed: Float,
    val swayPhase: Float,
    val alpha: Float,
    val icy: Boolean,
)

private val EXPOSURE_FROST_MOTES: List<FrostMote> = List(44) { index ->
    val rnd = kotlin.random.Random(7919 + index * 137)
    FrostMote(
        x = rnd.nextFloat(),
        y = rnd.nextFloat(),
        radiusDp = 0.6f + rnd.nextFloat() * 2.4f,
        fallSpeed = 0.025f + rnd.nextFloat() * 0.075f,
        swayPhase = rnd.nextFloat() * 6.283f,
        alpha = 0.14f + rnd.nextFloat() * 0.5f,
        icy = index % 4 == 0,
    )
}

private val SNOWFLAKE_BRANCHES = floatArrayOf(0.52f, 0.80f)

/**
 * Full-screen frosted tabletop cinematic for the 12-sided exposure die.
 *
 * A blocking dark-winter scrim owns the whole screen (it absorbs taps like a modal stage, not a
 * bottom sheet) and centers a brass-rimmed frosted dice pedestal. The dodecahedron-styled die
 * tumbles in with real 3D perspective (`rotationX/Y/Z` + `cameraDistance`), bounces three times
 * with motion trails and a detached floor shadow, lands with a brass impact ring + table shake,
 * then reveals its outcome face (fangs / snowflake / blood drop / jade clear) and bilingual label.
 *
 * Timeline is [EXPOSURE_TOTAL_MS] (1 s) from event change to [onFinished], or a static 900 ms
 * hold when [animationsEnabled] is false. [onFinished] fires once per [DowExposureRollEvent.id].
 */
@Composable
fun DowExposureRollOverlay(
    event: DowExposureRollEvent?,
    strings: DowStrings,
    animationsEnabled: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentEvent = event ?: return
    val eventId = currentEvent.id
    val exposureSequence = remember(eventId) {
        listOf(
            DowExposureFace.BLANK, DowExposureFace.BLANK, DowExposureFace.BLANK,
            DowExposureFace.WOUND, DowExposureFace.WOUND, DowExposureFace.WOUND,
            DowExposureFace.FROSTBITE, DowExposureFace.FROSTBITE,
            DowExposureFace.BITTEN,
            DowExposureFace.BLANK, DowExposureFace.BLANK, DowExposureFace.BLANK,
        )
    }
    val face = remember(eventId, currentEvent.roll.face) { parseExposureFace(currentEvent.roll) }
    val accent = remember(face) { dowExposureColor(face) }
    val outcomeLabel = remember(face, strings.isPersian) { dowExposureLabel(face, strings) }
    val timeline = remember(eventId) { Animatable(0f) }
    val diePaths = remember(eventId) { ExposureDiePaths() }
    val throwSim = remember(eventId) { ExposureThrowSim(eventId) }
    val biteFaceBitmap = ImageBitmap.imageResource(R.drawable.img_dow_die_face_bite)
    val haptics = rememberBoardHaptics()
    val density = LocalDensity.current.density
    val latestOnFinished by rememberUpdatedState(onFinished)
    val latestAnimationsEnabled by rememberUpdatedState(animationsEnabled)
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(eventId) {
        DowDebug.log(
            DowDebugCategory.EXPOSURE,
            "Exposure roll shown #$eventId face=${face.name}",
            "roll=${currentEvent.roll.label} values=${currentEvent.roll.values} kind=${currentEvent.roll.dieKind}/${currentEvent.roll.sides} animated=$latestAnimationsEnabled",
        )
        if (!latestAnimationsEnabled) {
            timeline.snapTo(1f)
            delay(EXPOSURE_STATIC_HOLD_MS)
            latestOnFinished()
            return@LaunchedEffect
        }
        timeline.snapTo(0f)
        haptics.diceRoll()
        timeline.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = EXPOSURE_TOTAL_MS.toInt(), easing = LinearEasing),
        )
        latestOnFinished()
    }

    LaunchedEffect(eventId, animationsEnabled) {
        if (animationsEnabled) {
            delay(EXPOSURE_TUMBLE_MS.toLong())
            haptics.tilePlace()
        }
    }

    val animated = animationsEnabled
    val rawTime = if (animated) timeline.value * EXPOSURE_TOTAL_MS else EXPOSURE_TOTAL_MS - 1f
    val enterT = if (animated) (rawTime / EXPOSURE_ENTER_MS).coerceIn(0f, 1f) else 1f
    val exitT = if (animated) {
        ((rawTime - (EXPOSURE_TOTAL_MS - EXPOSURE_EXIT_MS)) / EXPOSURE_EXIT_MS).coerceIn(0f, 1f)
    } else {
        0f
    }
    val fadeOut = 1f - exitT
    val overlayAlpha = easeOutCubic(enterT) * fadeOut

    val tumbleT = (rawTime / EXPOSURE_TUMBLE_MS).coerceIn(0f, 1f)
    val landed = rawTime >= EXPOSURE_TUMBLE_MS
    val impactT = if (landed) {
        ((rawTime - EXPOSURE_TUMBLE_MS) / EXPOSURE_IMPACT_MS).coerceIn(0f, 1f)
    } else {
        0f
    }
    val impactRunning = landed && impactT < 1f
    val revealLinear = ((rawTime - (EXPOSURE_TUMBLE_MS + EXPOSURE_IMPACT_MS)) / EXPOSURE_REVEAL_IN_MS)
        .coerceIn(0f, 1f)
    val revealEase = easeOutCubic(revealLinear)
    val revealPop = easeOutBack(revealLinear)
    val bannerVisible = revealLinear > 0f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("dow_exposure_roll_overlay")
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {},
            )
            .semantics { contentDescription = outcomeLabel },
    ) {
        val dieSize = minOf(maxWidth * 0.40f, maxHeight * 0.48f, 236.dp)
        val pedestalRx = minOf(maxWidth * 0.30f, dieSize * 1.34f)
        val pedestalRy = pedestalRx * 0.23f
        val pedestalCy = maxHeight * 0.61f
        val dieRestCy = pedestalCy - dieSize * 0.46f - 2.dp
        val travelDp = minOf(maxWidth * 0.36f, 300.dp).value
        val maxLiftDp = minOf(maxHeight * 0.26f, 110.dp).value

        val basePose = throwSim.poseAt(tumbleT, travelDp, maxLiftDp)
        val impactRemain = if (impactRunning) 1f - impactT else 0f
        val shakeX = if (impactRunning) sin(impactT * PI.toFloat() * 8f) * impactRemain * 7f else 0f
        val shakeY = if (impactRunning) -abs(sin(impactT * PI.toFloat() * 3f)) * impactRemain * 4f else 0f
        val shakeRotZ = if (impactRunning) sin(impactT * PI.toFloat() * 6f) * impactRemain * 6f else 0f
        val shakeRotX = if (impactRunning) sin(impactT * PI.toFloat() * 4f) * impactRemain * 7f else 0f
        val squash = if (impactRunning) impactRemain * cos(impactT * PI.toFloat() * 2f) else 0f
        val revealPulse = if (landed) 1f + 0.05f * sin(revealLinear * PI.toFloat()) else 1f

        val dieXDp = basePose.xDp + shakeX
        val dieCenterYDp = dieRestCy.value - basePose.liftDp + shakeY
        val dieRotX = basePose.rotX + shakeRotX
        val dieRotY = basePose.rotY
        val dieRotZ = basePose.rotZ + shakeRotZ
        val dieScaleX = basePose.scale * (1f + 0.07f * squash) * revealPulse
        val dieScaleY = basePose.scale * (1f - 0.10f * squash) * revealPulse

        if (overlayAlpha > 0.002f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                drawFrostedScrim(overlayAlpha)
                drawFrostMotes(
                    tNorm = if (animated) rawTime / EXPOSURE_TOTAL_MS else 0.25f,
                    alpha = overlayAlpha,
                )

                val pedestalCxPx = w * 0.5f
                val pedestalCyPx = pedestalCy.toPx()
                val pedestalRxPx = pedestalRx.toPx()
                val pedestalRyPx = pedestalRy.toPx()
                drawExposurePedestal(
                    cx = pedestalCxPx,
                    cy = pedestalCyPx,
                    rx = pedestalRxPx,
                    ry = pedestalRyPx,
                    accent = accent,
                    alpha = overlayAlpha,
                    glow = revealEase * fadeOut,
                )

                val dieRadiusPx = dieSize.toPx() * 0.46f
                val dieXpx = w * 0.5f + dieXDp.dp.toPx()
                val groundY = pedestalCyPx + pedestalRyPx * 0.08f
                drawDieShadow(
                    dieX = dieXpx,
                    groundY = groundY,
                    dieRadius = dieRadiusPx,
                    liftDp = basePose.liftDp,
                    maxLiftDp = maxLiftDp,
                    alpha = overlayAlpha,
                    glow = revealEase * fadeOut,
                    accent = accent,
                    haloCenterY = dieCenterYDp.dp.toPx(),
                )

                drawTumbleTrails(
                    tumbleT = tumbleT,
                    travelDp = travelDp,
                    maxLiftDp = maxLiftDp,
                    baseX = w * 0.5f,
                    baseY = dieRestCy.toPx(),
                    dieRadius = dieRadiusPx,
                    alpha = overlayAlpha,
                    trailPath = diePaths.trail,
                    hoverCenterY = dieCenterYDp.dp.toPx(),
                    throwSim = throwSim,
                )

                if (impactRunning) {
                    drawImpactRings(
                        cx = pedestalCxPx,
                        cy = pedestalCyPx,
                        dieRadius = dieRadiusPx,
                        impactT = impactT,
                        accent = accent,
                        alpha = overlayAlpha,
                    )
                }
            }
        }

        // The 3D exposure die. Position/translation lives on the outer layer so the inner 3D
        // rotation/scale never transforms the translation offset (which would swing the die
        // across the screen while tumbling).
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(dieSize)
                .graphicsLayer {
                    translationX = dieXDp.dp.toPx()
                    translationY = (dieCenterYDp - maxHeight.value * 0.5f).dp.toPx()
                    alpha = fadeOut
                },
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationX = dieRotX
                        rotationY = dieRotY
                        rotationZ = dieRotZ
                        cameraDistance = 14f * density
                        scaleX = dieScaleX
                        scaleY = dieScaleY
                    }
                    .testTag("dow_exposure_roll_die"),
            ) {
                val rollingFace = if (!landed) {
                    exposureSequence[((rawTime / 50f).toInt() + eventId.toInt().let { kotlin.math.abs(it) }) % exposureSequence.size]
                } else {
                    null
                }
                drawExposureD12(
                    face = face,
                    accent = accent,
                    glyphAlpha = revealEase,
                    glyphPop = 0.55f + 0.45f * revealPop,
                    glow = revealEase * fadeOut,
                    landed = landed,
                    paths = diePaths,
                    biteFace = biteFaceBitmap,
                    rollingFace = rollingFace,
                )
            }
        }

        if (bannerVisible) {
            val bannerTop = pedestalCy + pedestalRy * 0.55f
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = bannerTop)
                    .graphicsLayer {
                        alpha = revealEase * fadeOut
                        scaleX = 0.84f + 0.16f * revealPop
                        scaleY = 0.84f + 0.16f * revealPop
                        translationY = (1f - revealEase) * 12f * density
                    }
                    .testTag("dow_exposure_roll_outcome"),
                shape = RoundedCornerShape(14.dp),
                color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.94f),
                border = BorderStroke(1.6.dp, accent.copy(alpha = 0.88f)),
                shadowElevation = 10.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = strings.t("EXPOSURE ROLL · d12", "تاس مواجهه · d12"),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = DeadOfWinterArtPalette.C_FFFF8F99,
                        maxLines = 1,
                    )
                    Text(
                        text = outcomeLabel,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black,
                        color = lerp(accent, DeadOfWinterPalette.SnowdriftPaper, 0.45f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 1.dp),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawFrostedScrim(alpha: Float) {
    drawRect(color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.92f * alpha))
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                DeadOfWinterPalette.FrostTableSlate.copy(alpha = 0.62f * alpha),
                DeadOfWinterPalette.GlacierIceDeep.copy(alpha = 0.18f * alpha),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.5f, size.height * 0.56f),
            radius = size.maxDimension * 0.64f,
        ),
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                Color.Black.copy(alpha = 0.60f * alpha),
            ),
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            radius = size.maxDimension * 0.80f,
        ),
    )
}

private fun DrawScope.drawFrostMotes(tNorm: Float, alpha: Float) {
    if (alpha <= 0.001f) return
    for (mote in EXPOSURE_FROST_MOTES) {
        val y = ((mote.y + tNorm * mote.fallSpeed) % 1f) * size.height
        val drift = sin((tNorm * 2.2f + mote.swayPhase) * (2f * PI.toFloat())) * 0.018f
        val x = (((mote.x + drift) % 1f) + 1f) % 1f * size.width
        val color = if (mote.icy) {
            DeadOfWinterPalette.GlacierIce
        } else {
            DeadOfWinterPalette.SnowdriftPaper
        }
        drawCircle(
            color = color.copy(alpha = mote.alpha * alpha),
            radius = mote.radiusDp.dp.toPx(),
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawExposurePedestal(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    accent: Color,
    alpha: Float,
    glow: Float,
) {
    // Soft cast shadow under the tray.
    drawOval(
        color = Color.Black.copy(alpha = 0.38f * alpha),
        topLeft = Offset(cx - rx * 1.03f, cy + ry * 0.48f),
        size = Size(rx * 2.06f, ry * 1.10f),
    )
    // Pedestal thickness / side wall.
    drawOval(
        color = DeadOfWinterArtPalette.C_FF0A1119.copy(alpha = 0.95f * alpha),
        topLeft = Offset(cx - rx, cy - ry + 8.dp.toPx()),
        size = Size(rx * 2f, ry * 2f),
    )
    drawOval(
        color = DeadOfWinterArtPalette.C_FF152230.copy(alpha = alpha),
        topLeft = Offset(cx - rx * 0.985f, cy - ry * 0.985f + 3.dp.toPx()),
        size = Size(rx * 1.97f, ry * 1.97f),
    )
    // Frosted slate tabletop surface.
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                DeadOfWinterArtPalette.C_FF31465A.copy(alpha = alpha),
                DeadOfWinterPalette.FrostTableSlate.copy(alpha = alpha),
                DeadOfWinterArtPalette.C_FF0E1822.copy(alpha = alpha),
            ),
            center = Offset(cx - rx * 0.18f, cy - ry * 0.22f),
            radius = rx * 1.12f,
        ),
        topLeft = Offset(cx - rx * 1.01f, cy - ry * 1.01f),
        size = Size(rx * 2.02f, ry * 2.02f),
    )
    // Icy sheen across the tabletop.
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                DeadOfWinterPalette.GlacierIce.copy(alpha = 0.20f * alpha),
                DeadOfWinterPalette.GlacierIceDeep.copy(alpha = 0.09f * alpha),
                Color.Transparent,
            ),
            center = Offset(cx - rx * 0.12f, cy - ry * 0.16f),
            radius = rx * 0.74f,
        ),
        topLeft = Offset(cx - rx * 0.86f, cy - ry * 0.86f),
        size = Size(rx * 1.72f, ry * 1.72f),
    )
    // Beveled brass bezel rim.
    drawOval(
        color = DeadOfWinterArtPalette.C_FF38250E.copy(alpha = 0.90f * alpha),
        topLeft = Offset(cx - rx, cy - ry),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(width = 5.5.dp.toPx()),
    )
    drawOval(
        color = DeadOfWinterPalette.ExposureDieGold.copy(alpha = alpha),
        topLeft = Offset(cx - rx, cy - ry),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(width = 2.4.dp.toPx()),
    )
    drawArc(
        color = DeadOfWinterArtPalette.C_FFFFF2C8.copy(alpha = 0.62f * alpha),
        startAngle = 190f,
        sweepAngle = 115f,
        useCenter = false,
        topLeft = Offset(cx - rx, cy - ry),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(width = 1.2.dp.toPx()),
    )
    // 12 brass inlay ticks around the rim (d12 motif).
    val tick = DeadOfWinterPalette.ExposureDieGold.copy(alpha = 0.58f * alpha)
    for (i in 0 until 12) {
        val a = i / 12f * 2f * PI.toFloat()
        val ca = cos(a)
        val sa = sin(a)
        drawLine(
            color = tick,
            start = Offset(cx + ca * rx * 0.885f, cy + sa * ry * 0.885f),
            end = Offset(cx + ca * rx * 0.955f, cy + sa * ry * 0.955f),
            strokeWidth = if (i % 3 == 0) 1.8.dp.toPx() else 1.1.dp.toPx(),
        )
    }
    // Rim frost: a thin snow crescent along the front inner edge plus two small windblown
    // drifts hugging the sides of the bezel (kept near the rim so they don't muddy the playing
    // surface under the die).
    drawArc(
        color = DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.20f * alpha),
        startAngle = 28f,
        sweepAngle = 124f,
        useCenter = false,
        topLeft = Offset(cx - rx * 0.905f, cy - ry * 0.905f),
        size = Size(rx * 1.81f, ry * 1.81f),
        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
    )
    drawOval(
        color = DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.14f * alpha),
        topLeft = Offset(cx - rx * 0.86f, cy + ry * 0.30f),
        size = Size(rx * 0.30f, ry * 0.22f),
    )
    drawOval(
        color = DeadOfWinterPalette.GlacierIce.copy(alpha = 0.18f * alpha),
        topLeft = Offset(cx + rx * 0.54f, cy + ry * 0.40f),
        size = Size(rx * 0.34f, ry * 0.20f),
    )
    if (glow > 0.001f) {
        drawOval(
            color = accent.copy(alpha = 0.22f * glow * alpha),
            topLeft = Offset(cx - rx * 1.02f, cy - ry * 1.02f),
            size = Size(rx * 2.04f, ry * 2.04f),
            style = Stroke(width = 3.dp.toPx()),
        )
    }
}

private fun DrawScope.drawDieShadow(
    dieX: Float,
    groundY: Float,
    dieRadius: Float,
    liftDp: Float,
    maxLiftDp: Float,
    alpha: Float,
    glow: Float,
    accent: Color,
    haloCenterY: Float,
) {
    val liftRatio = (liftDp / maxLiftDp.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val shadowRx = dieRadius * (0.96f - liftRatio * 0.30f).coerceAtLeast(0.44f)
    val shadowRy = shadowRx * 0.28f
    val shadowCx = dieX + liftDp.dp.toPx() * 0.22f
    val shadowAlpha = (0.60f - liftRatio * 0.32f).coerceIn(0.16f, 0.60f) * alpha
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Black.copy(alpha = shadowAlpha),
                Color.Black.copy(alpha = shadowAlpha * 0.55f),
                Color.Transparent,
            ),
            center = Offset(shadowCx, groundY),
            radius = shadowRx,
        ),
        topLeft = Offset(shadowCx - shadowRx, groundY - shadowRy),
        size = Size(shadowRx * 2f, shadowRy * 2f),
    )
    if (glow > 0.001f) {
        val haloR = dieRadius * (1.42f + 0.42f * glow)
        val center = Offset(dieX, haloCenterY)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.42f * glow * alpha),
                    accent.copy(alpha = 0.15f * glow * alpha),
                    Color.Transparent,
                ),
                center = center,
                radius = haloR,
            ),
            radius = haloR,
            center = center,
        )
    }
}

private fun DrawScope.drawTumbleTrails(
    tumbleT: Float,
    travelDp: Float,
    maxLiftDp: Float,
    baseX: Float,
    baseY: Float,
    dieRadius: Float,
    alpha: Float,
    trailPath: Path,
    hoverCenterY: Float,
    throwSim: ExposureThrowSim,
) {
    if (tumbleT <= 0.02f || tumbleT >= 0.995f || alpha <= 0.001f) return
    val streak = sin(tumbleT * PI.toFloat()).coerceIn(0f, 1f)
    for (k in 0 until 6) {
        val sampleT = tumbleT - (k + 1) * 0.022f
        if (sampleT <= 0.01f) continue
        val pose = throwSim.poseAt(sampleT, travelDp, maxLiftDp)
        val cx = baseX + pose.xDp.dp.toPx()
        val cy = baseY - pose.liftDp.dp.toPx()
        val r = dieRadius * pose.scale * (0.84f - k * 0.045f)
        val a = (0.26f - k * 0.034f).coerceAtLeast(0.035f) * streak * alpha
        trailPath.rewind()
        for (i in 0 until 6) {
            val ang = (i * 60f + pose.rotZ * 0.35f) * PI.toFloat() / 180f - PI.toFloat() / 2f
            val x = cx + cos(ang) * r
            val y = cy + sin(ang) * r
            if (i == 0) trailPath.moveTo(x, y) else trailPath.lineTo(x, y)
        }
        trailPath.close()
        drawPath(path = trailPath, color = DeadOfWinterPalette.GlacierIce.copy(alpha = a * 0.42f))
        drawPath(
            path = trailPath,
            color = DeadOfWinterPalette.GlacierIce.copy(alpha = a * 1.15f),
            style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round),
        )
        drawPath(
            path = trailPath,
            color = DeadOfWinterPalette.ExposureDieGold.copy(alpha = a * 0.70f),
            style = Stroke(width = 0.7.dp.toPx(), join = StrokeJoin.Round),
        )
    }
    // Soft frost wake motes drifting around the airborne die.
    val wakeAlpha = (1f - tumbleT) * 0.35f * alpha
    if (wakeAlpha > 0.01f) {
        for (i in 0 until 5) {
            val phase = i * 1.256f
            val offX = sin(phase + tumbleT * 9f) * dieRadius * 0.62f
            val offY = cos(phase * 1.7f + tumbleT * 7f) * dieRadius * 0.42f
            drawCircle(
                color = DeadOfWinterPalette.GlacierIce.copy(alpha = wakeAlpha * (0.35f + 0.13f * i)),
                radius = (1.2f + i * 0.35f).dp.toPx(),
                center = Offset(baseX + (hoverCenterY * 0f) + offX, hoverCenterY + offY),
            )
        }
    }
}

private fun DrawScope.drawImpactRings(
    cx: Float,
    cy: Float,
    dieRadius: Float,
    impactT: Float,
    accent: Color,
    alpha: Float,
) {
    if (impactT <= 0f || impactT >= 1f) return
    val expand = 1f - (1f - impactT) * (1f - impactT)
    val fade = 1f - impactT
    val ringR = dieRadius * (0.82f + expand * 1.42f)
    val ringRY = ringR * 0.30f
    drawOval(
        color = DeadOfWinterArtPalette.C_FFFFD1D5.copy(alpha = 0.85f * fade * alpha),
        topLeft = Offset(cx - ringR, cy - ringRY),
        size = Size(ringR * 2f, ringRY * 2f),
        style = Stroke(width = (1f + 3.4f * fade).dp.toPx()),
    )
    val innerRingR = ringR * 0.72f
    drawOval(
        color = DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.55f * fade * alpha),
        topLeft = Offset(cx - innerRingR, cy - innerRingR * 0.30f),
        size = Size(innerRingR * 2f, innerRingR * 0.60f),
        style = Stroke(width = 1.3.dp.toPx()),
    )
    drawOval(
        color = accent.copy(alpha = 0.52f * fade * fade * alpha),
        topLeft = Offset(cx - ringR * 0.52f, cy - ringR * 0.52f * 0.30f),
        size = Size(ringR * 1.04f, ringR * 0.312f),
        style = Stroke(width = 2.0.dp.toPx()),
    )
    // Radial tabletop burst rays.
    for (i in 0 until 12) {
        val ang = (i * 30f + 15f) * PI.toFloat() / 180f
        val inner = dieRadius * (0.98f + expand * 0.22f)
        val outer = inner + dieRadius * (0.20f + expand * 0.30f) * (if (i % 2 == 0) 1f else 0.58f)
        drawLine(
            color = accent.copy(alpha = 0.62f * fade * alpha),
            start = Offset(cx + cos(ang) * inner, cy + sin(ang) * inner * 0.36f),
            end = Offset(cx + cos(ang) * outer, cy + sin(ang) * outer * 0.36f),
            strokeWidth = 2.0.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawExposureD12(
    face: DowExposureFace,
    accent: Color,
    glyphAlpha: Float,
    glyphPop: Float,
    glow: Float,
    landed: Boolean,
    paths: ExposureDiePaths,
    biteFace: ImageBitmap? = null,
    rollingFace: DowExposureFace? = null,
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val radius = size.minDimension * 0.45f
    val innerR = radius * 0.47f
    // Crimson d12 body with white outcome icons.
    val chromeDark = DeadOfWinterArtPalette.C_FF350910
    val gold = DeadOfWinterArtPalette.C_FFA81E2B
    val goldLight = DeadOfWinterArtPalette.C_FFFF7A84
    val goldDeep = DeadOfWinterArtPalette.C_FF4A0A12

    val cvx = FloatArray(5)
    val cvy = FloatArray(5)
    val ovx = FloatArray(5)
    val ovy = FloatArray(5)
    val opx = FloatArray(5)
    val opy = FloatArray(5)
    for (i in 0 until 5) {
        val a = -90f + i * 72f
        val rad = a * PI.toFloat() / 180f
        cvx[i] = cx + cos(rad) * innerR
        cvy[i] = cy + sin(rad) * innerR
        ovx[i] = cx + cos(rad) * radius * 0.88f
        ovy[i] = cy + sin(rad) * radius * 0.88f
        val apexRad = (a + 36f) * PI.toFloat() / 180f
        opx[i] = cx + cos(apexRad) * radius
        opy[i] = cy + sin(apexRad) * radius
    }

    // 1. Extruded dark bronze underside silhouette (gives physical thickness at any tilt).
    val silhouette = paths.silhouette
    silhouette.rewind()
    val thickness = radius * 0.045f
    silhouette.moveTo(ovx[0], ovy[0] + thickness)
    for (i in 0 until 5) {
        silhouette.lineTo(opx[i], opy[i] + thickness)
        val n = (i + 1) % 5
        silhouette.lineTo(ovx[n], ovy[n] + thickness)
    }
    silhouette.close()
    drawPath(silhouette, color = chromeDark)
    drawPath(
        path = silhouette,
        color = goldDeep,
        style = Stroke(width = radius * 0.018f, join = StrokeJoin.Round),
    )

    // 2. Five outer beveled petals with directional light shading.
    val lightX = -0.62f
    val lightY = -0.78f
    val petalDark = DeadOfWinterArtPalette.C_FF65101A
    val petalLight = DeadOfWinterArtPalette.C_FFDD4350
    for (i in 0 until 5) {
        val n = (i + 1) % 5
        val petal = paths.petal
        petal.rewind()
        petal.moveTo(cvx[i], cvy[i])
        petal.lineTo(cvx[n], cvy[n])
        petal.lineTo(ovx[n], ovy[n])
        petal.lineTo(opx[i], opy[i])
        petal.lineTo(ovx[i], ovy[i])
        petal.close()
        val midRad = (-90f + i * 72f + 36f) * PI.toFloat() / 180f
        val dot = cos(midRad) * lightX + sin(midRad) * lightY
        val brightness = ((dot + 1f) * 0.5f).coerceIn(0f, 1f)
        drawPath(path = petal, color = lerp(petalDark, petalLight, 0.18f + brightness * 0.72f))
        if (brightness > 0.55f) {
            drawPath(path = petal, color = Color.White.copy(alpha = 0.10f * brightness))
        }
        drawPath(
            path = petal,
            color = goldDeep.copy(alpha = 0.85f),
            style = Stroke(width = radius * 0.028f, join = StrokeJoin.Round),
        )
        val hiPath = paths.inner
        hiPath.rewind()
        hiPath.moveTo(ovx[i], ovy[i])
        hiPath.lineTo(opx[i], opy[i])
        hiPath.lineTo(ovx[n], ovy[n])
        drawPath(
            path = hiPath,
            color = goldLight.copy(alpha = 0.30f + brightness * 0.55f),
            style = Stroke(width = radius * 0.014f, join = StrokeJoin.Round, cap = StrokeCap.Round),
        )
    }

    // 3. Accent aura behind the face once landed.
    if (landed && glow > 0.001f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.42f * glow),
                    accent.copy(alpha = 0.16f * glow),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = radius * 1.05f,
            ),
            radius = radius * 1.05f,
            center = Offset(cx, cy),
        )
    }

    // 4. Central crimson pentagon face with white-emboss bevel.
    val centerPath = paths.center
    centerPath.rewind()
    centerPath.moveTo(cvx[0], cvy[0])
    for (i in 1 until 5) centerPath.lineTo(cvx[i], cvy[i])
    centerPath.close()

    val shadowOffset = radius * 0.025f
    val centerShadow = paths.inner
    centerShadow.rewind()
    centerShadow.moveTo(cvx[0], cvy[0] + shadowOffset)
    for (i in 1 until 5) centerShadow.lineTo(cvx[i], cvy[i] + shadowOffset)
    centerShadow.close()
    drawPath(centerShadow, color = DeadOfWinterArtPalette.C_FF24050A.copy(alpha = 0.62f))

    drawPath(
        path = centerPath,
        brush = Brush.radialGradient(
            colors = listOf(
                DeadOfWinterArtPalette.C_FFB32431,
                DeadOfWinterArtPalette.C_FF7E1220,
                DeadOfWinterArtPalette.C_FF4B0812,
            ),
            center = Offset(cx - innerR * 0.24f, cy - innerR * 0.30f),
            radius = innerR * 1.30f,
        ),
    )
    drawPath(
        path = centerPath,
        color = chromeDark,
        style = Stroke(width = radius * 0.082f, join = StrokeJoin.Round),
    )
    drawPath(
        path = centerPath,
        color = gold,
        style = Stroke(width = radius * 0.056f, join = StrokeJoin.Round),
    )
    drawPath(
        path = centerPath,
        color = goldLight.copy(alpha = 0.75f),
        style = Stroke(width = radius * 0.018f, join = StrokeJoin.Round),
    )
    val innerRing = paths.inner
    innerRing.rewind()
    val innerRingR = innerR * 0.78f
    for (i in 0 until 5) {
        val a = (-90f + i * 72f) * PI.toFloat() / 180f
        val x = cx + cos(a) * innerRingR
        val y = cy + sin(a) * innerRingR
        if (i == 0) innerRing.moveTo(x, y) else innerRing.lineTo(x, y)
    }
    innerRing.close()
    drawPath(
        path = innerRing,
        color = DeadOfWinterPalette.WeatheredInk.copy(alpha = 0.30f),
        style = Stroke(width = radius * 0.012f, join = StrokeJoin.Round),
    )
    for (i in 0 until 5) {
        drawCircle(color = goldLight, radius = radius * 0.028f, center = Offset(cvx[i], cvy[i]))
        drawCircle(
            color = chromeDark.copy(alpha = 0.7f),
            radius = radius * 0.028f,
            center = Offset(cvx[i], cvy[i]),
            style = Stroke(width = radius * 0.010f),
        )
    }

    // 5. Engraved outcome glyph (neutral 12-ray motif while airborne).
    val glyphR = innerR * 0.64f
    if (glyphAlpha > 0.001f) {
        scale(scale = glyphPop.coerceAtLeast(0.1f), pivot = Offset(cx, cy)) {
            drawExposureGlyph(face, DeadOfWinterArtPalette.C_FFFFF8F4, cx, cy, glyphR, glyphAlpha, paths, biteFace)
        }
    } else if (rollingFace != null) {
        // Show the actual exposure-die face distribution while tumbling
        // (6 blank, 3 bleed, 2 frostbite, 1 bitten — bite is the rare face).
        drawExposureGlyph(rollingFace, DeadOfWinterArtPalette.C_FFFFF8F4, cx, cy, glyphR, 0.86f, paths, biteFace)
    } else {
        drawNeutralDieMotif(cx, cy, glyphR)
    }
}

private fun DrawScope.drawNeutralDieMotif(cx: Float, cy: Float, g: Float) {
    val ink = DeadOfWinterArtPalette.C_FFFFF4EE
    for (i in 0 until 12) {
        val a = (i * 30f + 15f) * PI.toFloat() / 180f
        val inner = if (i % 3 == 0) g * 0.20f else g * 0.34f
        val outer = if (i % 2 == 0) g * 0.86f else g * 0.66f
        drawLine(
            color = ink.copy(alpha = 0.42f),
            start = Offset(cx + cos(a) * inner, cy + sin(a) * inner),
            end = Offset(cx + cos(a) * outer, cy + sin(a) * outer),
            strokeWidth = (g * 0.05f).coerceAtLeast(1f),
            cap = StrokeCap.Round,
        )
    }
    drawCircle(
        color = ink.copy(alpha = 0.34f),
        radius = g * 0.52f,
        center = Offset(cx, cy),
        style = Stroke(width = (g * 0.05f).coerceAtLeast(1f)),
    )
    drawCircle(
        color = DeadOfWinterArtPalette.C_FFFFB3B8.copy(alpha = 0.55f),
        radius = g * 0.28f,
        center = Offset(cx, cy),
        style = Stroke(width = (g * 0.055f).coerceAtLeast(1f)),
    )
    drawCircle(color = ink.copy(alpha = 0.40f), radius = g * 0.08f, center = Offset(cx, cy))
}

private fun DrawScope.drawExposureGlyph(
    face: DowExposureFace,
    accent: Color,
    cx: Float,
    cy: Float,
    g: Float,
    alpha: Float,
    paths: ExposureDiePaths,
    biteFace: ImageBitmap? = null,
) {
    when (face) {
        DowExposureFace.FROSTBITE -> drawSnowflakeGlyph(cx, cy, g, accent, alpha)
        DowExposureFace.WOUND -> drawBloodDropGlyph(cx, cy, g, accent, alpha, paths)
        DowExposureFace.BITTEN -> {
            if (biteFace != null) {
                drawBiteFaceArtwork(biteFace, cx, cy, g, alpha)
            } else {
                drawBiteGlyph(cx, cy, g, accent, alpha, paths)
            }
        }
        DowExposureFace.BLANK -> drawClearGlyph(cx, cy, g, accent, alpha, paths)
    }
}

/**
 * Prints the generated bite face emblem onto the d12's central face, clipped to a circular
 * die-stamp so the painted tooth-mark artwork reads as an engraved/printed face.
 */
private fun DrawScope.drawBiteFaceArtwork(
    bitmap: ImageBitmap,
    cx: Float,
    cy: Float,
    g: Float,
    alpha: Float,
) {
    val side = g * 2.45f
    val left = cx - side * 0.5f
    val top = cy - side * 0.5f
    val clip = Path().apply {
        addOval(Rect(left, top, left + side, top + side))
    }
    clipPath(clip) {
        drawImage(
            image = bitmap,
            dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
            dstSize = IntSize(side.roundToInt(), side.roundToInt()),
            alpha = alpha.coerceIn(0f, 1f),
        )
    }
}

private fun DrawScope.drawSnowflakeGlyph(
    cx: Float,
    cy: Float,
    g: Float,
    accent: Color,
    alpha: Float,
) {
    val ink = DeadOfWinterPalette.WeatheredInk.copy(alpha = 0.88f * alpha)
    val cyan = accent.copy(alpha = alpha)
    val stroke = g * 0.135f
    // Dark engraved outline pass.
    for (i in 0 until 6) {
        val a = i * 60f * (PI.toFloat() / 180f)
        drawLine(
            color = ink,
            start = Offset(cx, cy),
            end = Offset(cx + cos(a) * g, cy + sin(a) * g),
            strokeWidth = stroke * 1.9f,
            cap = StrokeCap.Round,
        )
    }
    for (i in 0 until 6) {
        val a = i * 60f * (PI.toFloat() / 180f)
        for (branch in 0 until 2) {
            val t = SNOWFLAKE_BRANCHES[branch]
            val bx = cx + cos(a) * g * t
            val by = cy + sin(a) * g * t
            val branchLen = g * if (branch == 0) 0.30f else 0.17f
            for (side in 0 until 2) {
                val sign = if (side == 0) -1f else 1f
                val ba = a + sign * 54f * (PI.toFloat() / 180f)
                drawLine(
                    color = ink,
                    start = Offset(bx, by),
                    end = Offset(bx + cos(ba) * branchLen, by + sin(ba) * branchLen),
                    strokeWidth = stroke * 1.85f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
    // Cyan ice inlay pass.
    for (i in 0 until 6) {
        val a = i * 60f * (PI.toFloat() / 180f)
        drawLine(
            color = cyan,
            start = Offset(cx, cy),
            end = Offset(cx + cos(a) * g, cy + sin(a) * g),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
    for (i in 0 until 6) {
        val a = i * 60f * (PI.toFloat() / 180f)
        for (branch in 0 until 2) {
            val t = SNOWFLAKE_BRANCHES[branch]
            val bx = cx + cos(a) * g * t
            val by = cy + sin(a) * g * t
            val branchLen = g * if (branch == 0) 0.30f else 0.17f
            for (side in 0 until 2) {
                val sign = if (side == 0) -1f else 1f
                val ba = a + sign * 54f * (PI.toFloat() / 180f)
                drawLine(
                    color = cyan,
                    start = Offset(bx, by),
                    end = Offset(bx + cos(ba) * branchLen, by + sin(ba) * branchLen),
                    strokeWidth = stroke * 0.95f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
    drawCircle(color = ink, radius = g * 0.23f, center = Offset(cx, cy))
    drawCircle(
        color = DeadOfWinterPalette.SnowdriftPaper.copy(alpha = alpha),
        radius = g * 0.15f,
        center = Offset(cx, cy),
    )
    drawCircle(color = cyan, radius = g * 0.07f, center = Offset(cx, cy))
}

private fun DrawScope.drawBloodDropGlyph(
    cx: Float,
    cy: Float,
    g: Float,
    accent: Color,
    alpha: Float,
    paths: ExposureDiePaths,
) {
    val ink = DeadOfWinterPalette.WeatheredInk.copy(alpha = 0.9f * alpha)
    val red = accent.copy(alpha = alpha)
    val path = paths.glyph
    path.rewind()
    path.moveTo(cx, cy - g * 0.98f)
    path.cubicTo(cx + g * 0.12f, cy - g * 0.48f, cx + g * 0.68f, cy - g * 0.10f, cx + g * 0.64f, cy + g * 0.34f)
    path.cubicTo(cx + g * 0.60f, cy + g * 0.76f, cx + g * 0.28f, cy + g * 0.86f, cx, cy + g * 0.86f)
    path.cubicTo(cx - g * 0.28f, cy + g * 0.86f, cx - g * 0.60f, cy + g * 0.76f, cx - g * 0.64f, cy + g * 0.34f)
    path.cubicTo(cx - g * 0.68f, cy - g * 0.10f, cx - g * 0.12f, cy - g * 0.48f, cx, cy - g * 0.98f)
    path.close()
    drawPath(path, color = red)
    drawPath(path, color = ink, style = Stroke(width = g * 0.13f, join = StrokeJoin.Round))
    drawOval(
        color = Color.White.copy(alpha = 0.58f * alpha),
        topLeft = Offset(cx - g * 0.34f, cy + g * 0.02f),
        size = Size(g * 0.20f, g * 0.38f),
    )
    // Satellite droplets
    drawCircle(red, radius = g * 0.17f, center = Offset(cx + g * 0.86f, cy - g * 0.32f))
    drawCircle(
        ink,
        radius = g * 0.17f,
        center = Offset(cx + g * 0.86f, cy - g * 0.32f),
        style = Stroke(width = g * 0.08f),
    )
    drawCircle(red, radius = g * 0.11f, center = Offset(cx - g * 0.88f, cy - g * 0.12f))
    drawCircle(
        ink,
        radius = g * 0.11f,
        center = Offset(cx - g * 0.88f, cy - g * 0.12f),
        style = Stroke(width = g * 0.07f),
    )
}

private fun DrawScope.drawBiteGlyph(
    cx: Float,
    cy: Float,
    g: Float,
    accent: Color,
    alpha: Float,
    paths: ExposureDiePaths,
) {
    val ink = DeadOfWinterPalette.WeatheredInk.copy(alpha = 0.92f * alpha)
    val red = accent.copy(alpha = alpha)
    // Upper gum arc.
    val gum = paths.glyph
    gum.rewind()
    gum.moveTo(cx - g * 0.86f, cy - g * 0.20f)
    gum.quadraticTo(cx, cy - g * 0.74f, cx + g * 0.86f, cy - g * 0.20f)
    drawPath(
        path = gum,
        color = ink,
        style = Stroke(width = g * 0.15f, cap = StrokeCap.Round),
    )
    // Two curved fangs.
    for (side in 0 until 2) {
        val s = if (side == 0) -1f else 1f
        val fang = paths.inner
        fang.rewind()
        fang.moveTo(cx + s * g * 0.70f, cy - g * 0.30f)
        fang.lineTo(cx + s * g * 0.22f, cy - g * 0.45f)
        fang.cubicTo(
            cx + s * g * 0.26f, cy - g * 0.05f,
            cx + s * g * 0.34f, cy + g * 0.28f,
            cx + s * g * 0.47f, cy + g * 0.60f,
        )
        fang.cubicTo(
            cx + s * g * 0.56f, cy + g * 0.22f,
            cx + s * g * 0.64f, cy - g * 0.02f,
            cx + s * g * 0.70f, cy - g * 0.30f,
        )
        fang.close()
        drawPath(path = fang, color = red)
        drawPath(
            path = fang,
            color = ink,
            style = Stroke(width = g * 0.12f, join = StrokeJoin.Round),
        )
        drawLine(
            color = Color.White.copy(alpha = 0.42f * alpha),
            start = Offset(cx + s * g * 0.52f, cy - g * 0.24f),
            end = Offset(cx + s * g * 0.44f, cy + g * 0.18f),
            strokeWidth = g * 0.07f,
            cap = StrokeCap.Round,
        )
    }
    // Blood droplets below the bite.
    drawCircle(red, radius = g * 0.15f, center = Offset(cx, cy + g * 0.80f))
    drawCircle(ink, radius = g * 0.15f, center = Offset(cx, cy + g * 0.80f), style = Stroke(width = g * 0.07f))
    drawCircle(red, radius = g * 0.09f, center = Offset(cx + g * 0.24f, cy + g * 1.06f))
    drawCircle(red, radius = g * 0.07f, center = Offset(cx - g * 0.22f, cy + g * 1.04f))
}

private fun DrawScope.drawClearGlyph(
    cx: Float,
    cy: Float,
    g: Float,
    accent: Color,
    alpha: Float,
    paths: ExposureDiePaths,
) {
    val ink = DeadOfWinterPalette.WeatheredInk.copy(alpha = 0.85f * alpha)
    val jade = accent.copy(alpha = alpha)
    drawCircle(
        color = ink,
        radius = g * 0.94f,
        center = Offset(cx, cy),
        style = Stroke(width = g * 0.25f),
    )
    drawCircle(
        color = jade,
        radius = g * 0.94f,
        center = Offset(cx, cy),
        style = Stroke(width = g * 0.14f),
    )
    val check = paths.glyph
    check.rewind()
    check.moveTo(cx - g * 0.44f, cy + g * 0.04f)
    check.lineTo(cx - g * 0.10f, cy + g * 0.38f)
    check.lineTo(cx + g * 0.52f, cy - g * 0.34f)
    drawPath(
        path = check,
        color = ink,
        style = Stroke(width = g * 0.34f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = check,
        color = jade,
        style = Stroke(width = g * 0.20f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawCircle(jade, radius = g * 0.09f, center = Offset(cx + g * 0.80f, cy - g * 0.72f))
    drawCircle(jade, radius = g * 0.07f, center = Offset(cx - g * 0.84f, cy - g * 0.50f))
}
