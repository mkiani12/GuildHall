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
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import com.example.core.ui.rememberAsyncDrawableBitmap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import kotlin.math.sin

/**
 * One exposure-die roll occurrence. [id] must be unique per occurrence so the cinematic replays
 * and [DowExposureRollOverlay] fires its `onFinished` callback exactly once for each roll.
 */
@Immutable
data class DowExposureRollEvent(
    val id: Long,
    val roll: DowDiceRoll,
    /** What action this die is rolling for, e.g. "Attack · Alexis · Police Station". */
    val contextEn: String = "",
    val contextFa: String = "",
)

// Cinematic timeline (animationsEnabled = true):
//   0 .. 1250 ms  die tumbles across the frosted tabletop, 3D multi-axis spin, damped bounces,
//                 motion trails, lifting/travelling ground shadow and air-frost motes
//   1250 .. 1410 ms landing impact: squash, damped shake, flash burst, dust sparks, expanding
//                 steel/brass shockwave rings
//   1410 .. 1590 ms outcome reveal: die pops its engraved face glyph, accent halo and glint sweep
//   1590 .. 1820 ms outcome hold; 1820 .. 2000 ms the whole overlay fades out
// onFinished() is invoked at the end of the 2000 ms timeline (once per event id).
//
// Reduced motion (animationsEnabled = false): the die is rendered already landed with its final
// outcome face and plaque visible, with no tumble/impact/flash motion, held for
// [EXPOSURE_STATIC_HOLD_MS] (900 ms) before onFinished() is invoked.
private const val EXPOSURE_TOTAL_MS = 2000f
private const val EXPOSURE_TUMBLE_MS = 1250f
private const val EXPOSURE_IMPACT_MS = 160f
private const val EXPOSURE_REVEAL_IN_MS = 180f
private const val EXPOSURE_EXIT_MS = 180f
private const val EXPOSURE_ENTER_MS = 80f
private const val EXPOSURE_STATIC_HOLD_MS = 900L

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
    private val durationSec = 1.25f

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

/**
 * Full-screen frosted tabletop cinematic for the 12-sided exposure die.
 *
 * A blocking dark-winter scrim owns the whole screen (it absorbs taps like a modal stage, not a
 * bottom sheet) and centers a brass-rimmed frosted dice pedestal. A true 3D regular dodecahedron
 * (12 planar pentagons, perspective projection, back-face culling, per-face lighting) tumbles
 * in, bounces with trails and a detached floor shadow, lands with a brass impact ring + table
 * shake, then reveals its outcome face (fangs / snowflake / blood drop / blank) and bilingual label.
 *
 * Timeline is [EXPOSURE_TOTAL_MS] (2 s) from event change to [onFinished], or a static 900 ms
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
    val face = remember(eventId, currentEvent.roll.face) { parseExposureFace(currentEvent.roll) }
    val restPose = remember(eventId, face) { DowDodecahedron3D.restPose(face, eventId) }
    val accent = remember(face) { dowExposureColor(face) }
    val outcomeLabel = remember(face, strings.isPersian, currentEvent.roll.label) {
        if (currentEvent.roll.label == "Bite spread") {
            when (face) {
                DowExposureFace.BLANK -> strings.t(
                    "Blank — Survives, chain stops",
                    "خالی — نجات یافت و زنجیره متوقف شد",
                )
                DowExposureFace.WOUND -> strings.t(
                    "Wound — Killed, chain spreads",
                    "زخم — کشته شد و زنجیره ادامه یافت",
                )
                DowExposureFace.FROSTBITE -> strings.t(
                    "Frostbite — Killed, chain spreads",
                    "سرمازدگی — کشته شد و زنجیره ادامه یافت",
                )
                DowExposureFace.BITTEN -> strings.t(
                    "Bitten — Killed, chain spreads",
                    "گازگرفتگی — کشته شد و زنجیره ادامه یافت",
                )
            }
        } else {
            dowExposureLabel(face, strings)
        }
    }
    val contextLabel = remember(currentEvent.contextEn, currentEvent.contextFa, strings.isPersian) {
        if (strings.isPersian) {
            currentEvent.contextFa.ifBlank { currentEvent.contextEn }
        } else {
            currentEvent.contextEn.ifBlank { currentEvent.contextFa }
        }
    }
    val timeline = remember(eventId) { Animatable(0f) }
    val throwSim = remember(eventId) { ExposureThrowSim(eventId) }
    val blankFaceArt = rememberAsyncDrawableBitmap(R.drawable.img_dow_die_face_blank, reqWidthPx = 256, reqHeightPx = 256)
    val woundFaceArt = rememberAsyncDrawableBitmap(R.drawable.img_dow_die_face_wound, reqWidthPx = 256, reqHeightPx = 256)
    val frostbiteFaceArt = rememberAsyncDrawableBitmap(R.drawable.img_dow_die_face_frostbite, reqWidthPx = 256, reqHeightPx = 256)
    val bittenFaceArt = rememberAsyncDrawableBitmap(R.drawable.img_dow_die_face_bite, reqWidthPx = 256, reqHeightPx = 256)
    val faceArt = remember(blankFaceArt, woundFaceArt, frostbiteFaceArt, bittenFaceArt) {
        DowDieFaceArt(
            blank = blankFaceArt,
            wound = woundFaceArt,
            frostbite = frostbiteFaceArt,
            bitten = bittenFaceArt,
        )
    }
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
    // Post-impact settle wobble, tiny rebound hop and a glint sweep across the landed face.
    val settleT = if (landed) {
        ((rawTime - EXPOSURE_TUMBLE_MS) / 360f).coerceIn(0f, 1f)
    } else {
        1f
    }
    val settleDamp = 1f - settleT
    val settleWobble = if (landed) sin(rawTime / 34f) * 5.2f * settleDamp else 0f
    val settleHop = if (landed) kotlin.math.abs(sin(settleT * PI.toFloat() * 2f)) * 5.5f * settleDamp else 0f
    val glintProgress = if (landed) {
        ((rawTime - (EXPOSURE_TUMBLE_MS + EXPOSURE_IMPACT_MS)) / 460f).coerceIn(0f, 1f)
    } else {
        0f
    }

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
        val dieSize = minOf(maxWidth * 0.42f, maxHeight * 0.49f, 244.dp)
        val pedestalRx = minOf(maxWidth * 0.30f, dieSize * 1.34f)
        val pedestalRy = pedestalRx * 0.23f
        val pedestalCy = maxHeight * 0.62f
        val dieRestCy = pedestalCy - dieSize * 0.45f - 2.dp
        val travelDp = minOf(maxWidth * 0.33f, 275.dp).value
        val maxLiftDp = minOf(maxHeight * 0.21f, 90.dp).value

        val basePose = throwSim.poseAt(tumbleT, travelDp, maxLiftDp)
        val impactRemain = if (impactRunning) 1f - impactT else 0f
        val shakeX = if (impactRunning) sin(impactT * PI.toFloat() * 8f) * impactRemain * 7f else 0f
        val shakeY = if (impactRunning) -abs(sin(impactT * PI.toFloat() * 3f)) * impactRemain * 4f else 0f
        val shakeRotZ = if (impactRunning) sin(impactT * PI.toFloat() * 6f) * impactRemain * 6f else 0f
        val shakeRotX = if (impactRunning) sin(impactT * PI.toFloat() * 4f) * impactRemain * 7f else 0f
        val squash = if (impactRunning) impactRemain * cos(impactT * PI.toFloat() * 2f) else 0f
        val revealPulse = if (landed) 1f + 0.05f * sin(revealLinear * PI.toFloat()) else 1f

        val dieXDp = basePose.xDp + shakeX
        val dieCenterYDp = dieRestCy.value - basePose.liftDp + shakeY - settleHop
        val dieRotX = basePose.rotX + shakeRotX
        val dieRotY = basePose.rotY
        val dieRotZ = basePose.rotZ + shakeRotZ + settleWobble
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
                    hoverCenterY = dieCenterYDp.dp.toPx(),
                    throwSim = throwSim,
                )

                if (tumbleT > 0.07f && tumbleT < 0.992f && overlayAlpha > 0.001f) {
                    val streak = sin(tumbleT * PI.toFloat()).coerceIn(0f, 1f)
                    val ghosts = listOf(
                        0.055f to 0.58f,
                        0.110f to 0.40f,
                        0.165f to 0.26f,
                        0.220f to 0.15f,
                    ).mapNotNull { (back, weight) ->
                        val sampleT = tumbleT - back
                        if (sampleT <= 0.01f) null else {
                            val pose = throwSim.poseAt(sampleT, travelDp, maxLiftDp)
                            DowDieGhostPose(
                                xDp = pose.xDp,
                                liftDp = pose.liftDp,
                                rotXDeg = pose.rotX,
                                rotYDeg = pose.rotY,
                                rotZDeg = pose.rotZ,
                                weight = weight,
                            )
                        }
                    }
                    drawExposureD12Ghosts(
                        ghosts = ghosts,
                        baseX = w * 0.5f,
                        baseY = dieRestCy.toPx(),
                        radiusPx = dieSize.toPx() * DOW_DIE_RADIUS_FRACTION,
                        restPose = restPose,
                        alpha = overlayAlpha * streak,
                    )
                }

                if (impactRunning) {
                    drawImpactFlash(
                        cx = pedestalCxPx,
                        cy = pedestalCyPx,
                        dieRadius = dieRadiusPx,
                        impactT = impactT,
                        accent = accent,
                        alpha = overlayAlpha,
                    )
                    drawImpactRings(
                        cx = pedestalCxPx,
                        cy = pedestalCyPx,
                        dieRadius = dieRadiusPx,
                        impactT = impactT,
                        accent = accent,
                        alpha = overlayAlpha,
                    )
                    drawImpactDust(
                        cx = pedestalCxPx,
                        cy = pedestalCyPx,
                        dieRadius = dieRadiusPx,
                        impactT = impactT,
                        alpha = overlayAlpha,
                    )
                }
            }
        }

        // The true 3D exposure dodecahedron. Position/translation lives on the outer layer; the
        // renderer projects rotated vertices with perspective instead of faking depth with 2D layers.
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
                        scaleX = dieScaleX
                        scaleY = dieScaleY
                    }
                    .testTag("dow_exposure_roll_die"),
            ) {
                drawExposureD12ThreeD(
                    accent = accent,
                    glyphPop = 1f + 0.10f * sin(revealLinear * PI.toFloat()).coerceIn(0f, 1f),
                    glow = revealEase * fadeOut,
                    landed = landed,
                    spinRotXDeg = dieRotX,
                    spinRotYDeg = dieRotY,
                    spinRotZDeg = dieRotZ,
                    restPose = restPose,
                    glintProgress = glintProgress,
                    faceArt = faceArt,
                )
            }
        }

        if (contextLabel.isNotBlank() && overlayAlpha > 0.002f) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .graphicsLayer {
                        alpha = overlayAlpha
                        translationY = (1f - easeOutCubic(enterT)) * -10f * density
                    }
                    .testTag("dow_exposure_roll_context"),
                shape = RoundedCornerShape(999.dp),
                color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.94f),
                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.82f)),
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = strings.t("EXPOSURE ROLL FOR", "تاس مواجهه برای"),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (strings.isPersian) 0.sp else 1.1.sp,
                        color = accent,
                        maxLines = 1,
                    )
                    Text(
                        text = contextLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = DeadOfWinterPalette.SnowdriftPaper,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("dow_exposure_roll_context_text"),
                    )
                }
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
                        letterSpacing = if (strings.isPersian) 0.sp else 1.4.sp,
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
    hoverCenterY: Float,
    throwSim: ExposureThrowSim,
) {
    if (tumbleT <= 0.02f || tumbleT >= 0.995f || alpha <= 0.001f) return
    val streak = sin(tumbleT * PI.toFloat()).coerceIn(0f, 1f)
    // Motion streaks follow the real physics arc (no flat 2D afterimage hexagons).
    val trailSpan = 0.32f
    for (k in 0 until 12) {
        val t1 = tumbleT - (k / 12f) * trailSpan
        val t0 = tumbleT - ((k + 1) / 12f) * trailSpan
        if (t0 <= 0.01f) continue
        val a0 = throwSim.poseAt(t0, travelDp, maxLiftDp)
        val a1 = throwSim.poseAt(t1, travelDp, maxLiftDp)
        val p0 = Offset(baseX + a0.xDp.dp.toPx(), baseY - a0.liftDp.dp.toPx())
        val p1 = Offset(baseX + a1.xDp.dp.toPx(), baseY - a1.liftDp.dp.toPx())
        val tail = 1f - k / 12f
        val fade = (0.48f * tail * tail).coerceAtLeast(0.02f) * streak * alpha
        val width = (dieRadius * 0.30f * (0.45f + 0.55f * tail)).coerceAtLeast(1.5f)
        drawLine(
            color = DeadOfWinterPalette.GlacierIce.copy(alpha = fade * 0.58f),
            start = p0,
            end = p1,
            strokeWidth = width,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = DeadOfWinterPalette.SnowdriftPaper.copy(alpha = fade),
            start = p0,
            end = p1,
            strokeWidth = width * 0.24f,
            cap = StrokeCap.Round,
        )
        // A few gold sparks peel off the back edge of the trail.
        if (k % 3 == 0) {
            val spark = p0 + (p1 - p0) * 0.45f + Offset(
                sin(k * 1.7f + tumbleT * 18f) * dieRadius * 0.24f,
                cos(k * 2.3f + tumbleT * 14f) * dieRadius * 0.20f,
            )
            drawCircle(
                color = DeadOfWinterPalette.ExposureDieGold.copy(alpha = (fade * 1.2f).coerceAtMost(0.55f)),
                radius = (1.6f + tail * 2.2f).dp.toPx(),
                center = spark,
            )
        }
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
                center = Offset(baseX + offX, hoverCenterY + offY),
            )
        }
    }
}

private fun DrawScope.drawImpactFlash(
    cx: Float,
    cy: Float,
    dieRadius: Float,
    impactT: Float,
    accent: Color,
    alpha: Float,
) {
    if (impactT <= 0f || impactT >= 1f) return
    val flash = sin(impactT * PI.toFloat()).coerceIn(0f, 1f)
    if (flash <= 0.01f) return
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.55f * flash * alpha),
                DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.30f * flash * alpha),
                accent.copy(alpha = 0.18f * flash * alpha),
                Color.Transparent,
            ),
            center = Offset(cx, cy),
            radius = dieRadius * (1.05f + 0.55f * impactT),
        ),
        radius = dieRadius * (1.05f + 0.55f * impactT),
        center = Offset(cx, cy),
    )
    // Crisp flash star across the impact point.
    for (i in 0 until 4) {
        val ang = (i * 45f + 10f) * PI.toFloat() / 180f
        val arm = dieRadius * (0.55f + 0.95f * flash)
        drawLine(
            color = Color.White.copy(alpha = 0.38f * flash * alpha),
            start = Offset(cx - cos(ang) * arm, cy - sin(ang) * arm * 0.34f),
            end = Offset(cx + cos(ang) * arm, cy + sin(ang) * arm * 0.34f),
            strokeWidth = (1.2f + 1.4f * flash).dp.toPx(),
            cap = StrokeCap.Round,
        )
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
    // Delayed second shockwave ring for depth.
    val trailingT = ((impactT - 0.16f) / 0.84f).coerceIn(0f, 1f)
    if (trailingT > 0.01f && trailingT < 1f) {
        val trailingExpand = 1f - (1f - trailingT) * (1f - trailingT)
        val trailingFade = 1f - trailingT
        val trailingR = dieRadius * (0.74f + trailingExpand * 1.56f)
        drawOval(
            color = accent.copy(alpha = 0.48f * trailingFade * alpha),
            topLeft = Offset(cx - trailingR, cy - trailingR * 0.30f),
            size = Size(trailingR * 2f, trailingR * 0.60f),
            style = Stroke(width = 1.6.dp.toPx()),
        )
    }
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

private fun DrawScope.drawImpactDust(
    cx: Float,
    cy: Float,
    dieRadius: Float,
    impactT: Float,
    alpha: Float,
) {
    if (impactT <= 0f || impactT >= 1f) return
    val phase = sin(impactT * PI.toFloat()).coerceIn(0f, 1f)
    val fade = (1f - impactT).coerceIn(0f, 1f)
    for (i in 0 until 10) {
        val ang = (i * 36f + 12f) * PI.toFloat() / 180f
        val speed = 0.62f + (i % 4) * 0.13f
        val dist = dieRadius * (0.42f + impactT * speed)
        val lift = phase * (8f + (i % 3) * 5f)
        val px = cx + cos(ang) * dist
        val py = cy + sin(ang) * dist * 0.34f - lift.dp.toPx()
        val radius = (1.3f + (i % 3) * 0.75f).dp.toPx()
        val color = if (i % 2 == 0) {
            DeadOfWinterPalette.SnowdriftPaper
        } else {
            DeadOfWinterPalette.GlacierIce
        }
        drawCircle(
            color = color.copy(alpha = (0.42f * fade) * alpha),
            radius = radius,
            center = Offset(px, py),
        )
    }
}
