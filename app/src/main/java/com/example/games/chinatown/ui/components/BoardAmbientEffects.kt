package com.example.games.chinatown.ui.components

import com.example.core.theme.ChinatownPalette
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.LacquerRed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val TAU = (2.0 * PI).toFloat()

@Immutable
data class BoardAmbientState(
    /** Seamless 0..1 cycle over 14s for slow breeze, rising steam, ripples, and traffic */
    val slowProgress: Float,
    /** Seamless 0..1 cycle over 4.2s for organic candle-flame lantern flicker */
    val flickerProgress: Float,
)

@Composable
fun rememberBoardAmbientState(): BoardAmbientState {
    val transition = rememberInfiniteTransition(label = "chinatownBoardAmbient")
    val slowProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ambientSlowProgress",
    )
    val flickerProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ambientFlickerProgress",
    )
    return BoardAmbientState(
        slowProgress = slowProgress,
        flickerProgress = flickerProgress,
    )
}

/**
 * Computes a warm organic candle-flicker multiplier (roughly 0.72..1.05) using
 * integer harmonic waves so looping at 0 -> 1 is completely seamless.
 */
fun lanternFlickerFactor(flickerProgress: Float, seed: Float): Float {
    val wave1 = sin(TAU * 2f * flickerProgress + seed)
    val wave2 = cos(TAU * 5f * flickerProgress + seed * 1.9f)
    val wave3 = sin(TAU * 7f * flickerProgress + seed * 0.65f)
    return (0.86f + 0.08f * wave1 + 0.06f * wave2 + 0.04f * wave3).coerceIn(0.68f, 1.06f)
}

/**
 * Draws a weathered NYC cast-iron street manhole/grate emitting faint, translucent
 * rising puffs of steam that drift gently in the evening breeze and dissolve naturally.
 */
fun DrawScope.drawAmbientSteamVent(
    ventCenter: Offset,
    baseRadius: Float,
    slowProgress: Float,
    seedOffset: Float,
) {
    // Subtle dark cast-iron street grate flush on the asphalt
    drawCircle(
        color = ChinatownPalette.Alpha99Charcoal_99232427,
        radius = baseRadius * 0.42f,
        center = ventCenter,
    )
    drawCircle(
        color = ChinatownPalette.Alpha66Sepia_668C857B,
        radius = baseRadius * 0.42f,
        center = ventCenter,
        style = Stroke(width = (baseRadius * 0.065f).coerceAtLeast(0.8f)),
    )
    // Tiny grate slits
    val slitHalf = baseRadius * 0.24f
    for (i in -1..1) {
        val yOff = i * baseRadius * 0.12f
        drawLine(
            color = ChinatownPalette.Alpha88Charcoal_88151517,
            start = Offset(ventCenter.x - slitHalf, ventCenter.y + yOff),
            end = Offset(ventCenter.x + slitHalf, ventCenter.y + yOff),
            strokeWidth = (baseRadius * 0.055f).coerceAtLeast(0.7f),
        )
    }

    // 4 staggered rising translucent steam puffs (2 full cycles per 14s loop = 7s per puff)
    val puffCount = 4
    val cycleBase = (slowProgress * 2f + seedOffset) % 1f
    for (i in 0 until puffCount) {
        val life = (cycleBase + i.toFloat() / puffCount) % 1f
        // Smooth bell envelope: 0 at birth, peaks at ~0.35, dissolves gently to 0
        val fadeEnvelope = sin(life * PI.toFloat())
        val alpha = (fadeEnvelope * fadeEnvelope * 0.23f).coerceIn(0f, 0.25f)
        if (alpha <= 0.005f) continue

        val riseDist = baseRadius * (0.25f + life * 2.75f)
        val driftX = sin(life * TAU + seedOffset * 5f + i) * baseRadius * (0.28f + life * 0.42f) +
            life * baseRadius * 0.45f
        val puffCenter = Offset(
            x = ventCenter.x + driftX,
            y = ventCenter.y - riseDist,
        )
        val puffRadius = baseRadius * (0.48f + life * 1.15f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ChinatownPalette.Ivory_FFFFF8EC.copy(alpha = alpha),
                    ChinatownPalette.Ivory_FFE7DFD0.copy(alpha = alpha * 0.50f),
                    Color.Transparent,
                ),
                center = puffCenter,
                radius = puffRadius,
            ),
            radius = puffRadius,
            center = puffCenter,
        )
    }
}

/**
 * Festive draped Chinatown paper-lantern garland with gentle catenary sag,
 * soft breeze sway, and independent flickering candle halos on each red-and-gold lantern.
 */
fun DrawScope.drawFlickeringLanternGarland(
    start: Offset,
    end: Offset,
    lanternRadius: Float,
    slowProgress: Float,
    flickerProgress: Float,
    seed: Float,
) {
    val sway = sin(TAU * slowProgress + seed) * lanternRadius * 0.38f
    val sag = lanternRadius * 1.15f
    val midX = (start.x + end.x) * 0.5f + sway * 0.6f
    val midY = (start.y + end.y) * 0.5f + sag

    // Gently sagging dark silk wire
    val wirePath = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(midX, midY, end.x, end.y)
    }
    drawPath(
        path = wirePath,
        color = ChinatownPalette.AlphaB3Mahogany_B3261612,
        style = Stroke(width = 1.25f),
    )

    val count = 5
    for (i in 1..count) {
        val t = i / (count + 1f)
        val inv = 1f - t
        // Exact quadratic Bezier point along the sagging wire
        val bx = inv * inv * start.x + 2f * inv * t * midX + t * t * end.x
        val by = inv * inv * start.y + 2f * inv * t * midY + t * t * end.y
        val lanternSwayX = sin(TAU * 2f * slowProgress + seed + i * 0.9f) * lanternRadius * 0.18f
        val center = Offset(bx + lanternSwayX, by + lanternRadius * 0.25f)

        val flicker = lanternFlickerFactor(flickerProgress, seed * 3.1f + i * 1.73f)
        val glowRadius = lanternRadius * (2.15f + 0.45f * flicker)

        // Warm atmospheric candle glow cast onto the street below
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ChinatownPalette.Amber_FFFFCA6B.copy(alpha = 0.52f * flicker),
                    ChinatownPalette.Amber_FFFF7A3D.copy(alpha = 0.22f * flicker),
                    Color.Transparent,
                ),
                center = center,
                radius = glowRadius,
            ),
            radius = glowRadius,
            center = center,
        )

        // Tiny gold lantern cap & tassel
        val capW = lanternRadius * 0.7f
        val capH = (lanternRadius * 0.26f).coerceAtLeast(1.1f)
        drawRect(
            color = BurnishedGoldBright,
            topLeft = Offset(center.x - capW * 0.5f, center.y - lanternRadius - capH * 0.4f),
            size = Size(capW, capH),
        )

        // Translucent red paper lantern body
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ChinatownPalette.Crimson_FFE0342A,
                    LacquerRed,
                ),
                center = Offset(center.x, center.y - lanternRadius * 0.15f),
                radius = lanternRadius * 1.15f,
            ),
            radius = lanternRadius,
            center = center,
        )

        // Flickering warm golden candle core
        drawCircle(
            color = BurnishedGoldBright.copy(alpha = (0.72f + 0.28f * flicker).coerceAtMost(1f)),
            radius = lanternRadius * (0.34f + 0.08f * flicker),
            center = center,
        )
    }
}

/**
 * Gentle concentric water ripples inside Chatham Square's turquoise fountain.
 */
fun DrawScope.drawFountainRipples(
    center: Offset,
    basinRadius: Float,
    slowProgress: Float,
) {
    val rippleCount = 2
    val cycle = (slowProgress * 3f) % 1f
    for (i in 0 until rippleCount) {
        val life = (cycle + i.toFloat() / rippleCount) % 1f
        val alpha = (sin(life * PI.toFloat()) * 0.42f).coerceIn(0f, 0.42f)
        val radius = basinRadius * (0.24f + life * 0.72f)
        drawCircle(
            color = ChinatownPalette.Teal_FFD9FFF9.copy(alpha = alpha),
            radius = radius,
            center = center,
            style = Stroke(width = (basinRadius * 0.075f).coerceAtLeast(0.9f)),
        )
    }
    // Subtle shimmering center spray glint
    val glintAlpha = 0.45f + 0.35f * sin(TAU * 4f * slowProgress)
    drawCircle(
        color = ChinatownPalette.Ivory_FFEFFFFD.copy(alpha = glintAlpha),
        radius = basinRadius * 0.18f,
        center = center,
    )
}

/**
 * Miniature 1960s NYC Checkered Yellow Cab gliding smoothly along an avenue lane
 * with soft warm tungsten headlight beams and subtle edge fade-in/out.
 */
fun DrawScope.drawCruisingMiniTaxi(
    laneStart: Offset,
    laneEnd: Offset,
    length: Float,
    width: Float,
    vertical: Boolean,
    slowProgress: Float,
    phaseOffset: Float,
    flickerProgress: Float,
) {
    val t = (slowProgress + phaseOffset) % 1f
    val center = Offset(
        x = laneStart.x + (laneEnd.x - laneStart.x) * t,
        y = laneStart.y + (laneEnd.y - laneStart.y) * t,
    )
    // Smooth fade in/out only at the very ends of the street segment
    val edgeAlpha = when {
        t < 0.08f -> (t / 0.08f).coerceIn(0f, 1f)
        t > 0.92f -> ((1f - t) / 0.08f).coerceIn(0f, 1f)
        else -> 1f
    }
    if (edgeAlpha <= 0.02f) return

    val w = if (vertical) width else length
    val h = if (vertical) length else width
    val tl = Offset(center.x - w / 2f, center.y - h / 2f)
    val cr = CornerRadius(minOf(w, h) * 0.32f, minOf(w, h) * 0.32f)

    // Direction of travel for warm headlight cone
    val dx = laneEnd.x - laneStart.x
    val dy = laneEnd.y - laneStart.y
    val beamLen = length * 0.85f
    val beamSpread = width * 0.72f
    val headShimmer = 0.88f + 0.12f * sin(TAU * 3f * flickerProgress + phaseOffset * 9f)
    val headCenter = if (vertical) {
        Offset(center.x, if (dy >= 0f) tl.y + h + beamLen * 0.45f else tl.y - beamLen * 0.45f)
    } else {
        Offset(if (dx >= 0f) tl.x + w + beamLen * 0.45f else tl.x - beamLen * 0.45f, center.y)
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                ChinatownPalette.Gold_FFFFE59A.copy(alpha = 0.28f * edgeAlpha * headShimmer),
                Color.Transparent,
            ),
            center = headCenter,
            radius = maxOf(beamLen, beamSpread) * 0.75f,
        ),
        radius = maxOf(beamLen, beamSpread) * 0.75f,
        center = headCenter,
    )

    // Shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.30f * edgeAlpha),
        topLeft = Offset(tl.x + 1.2f, tl.y + 1.6f),
        size = Size(w, h),
        cornerRadius = cr,
    )
    // Yellow cab body
    drawRoundRect(
        color = ChinatownPalette.Gold_FFF2BC38.copy(alpha = edgeAlpha),
        topLeft = tl,
        size = Size(w, h),
        cornerRadius = cr,
    )
    // Windshield & cabin roof
    val cabW = if (vertical) w * 0.72f else w * 0.46f
    val cabH = if (vertical) h * 0.46f else h * 0.72f
    drawRoundRect(
        color = ChinatownPalette.Navy_FF39424A.copy(alpha = edgeAlpha),
        topLeft = Offset(center.x - cabW / 2f, center.y - cabH / 2f),
        size = Size(cabW, cabH),
        cornerRadius = CornerRadius(2f, 2f),
    )
    drawRoundRect(
        color = ChinatownPalette.Amber_FFDC9E1F.copy(alpha = edgeAlpha),
        topLeft = Offset(center.x - cabW * 0.32f, center.y - cabH * 0.32f),
        size = Size(cabW * 0.64f, cabH * 0.64f),
        cornerRadius = CornerRadius(1.5f, 1.5f),
    )
}
