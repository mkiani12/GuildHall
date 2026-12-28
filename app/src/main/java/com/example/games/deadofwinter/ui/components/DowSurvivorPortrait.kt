package com.example.games.deadofwinter.ui.components

import com.example.core.theme.DeadOfWinterArtPalette

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.profile.PixelAvatarCatalog
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import kotlin.math.cos
import kotlin.math.sin

/**
 * Deterministic, built-in illustrated survivor portraits for Dead of Winter.
 *
 * Every survivor card id maps to a unique, rich illustrated portrait driven by
 * [DowSurvivorArtCatalog]: face and skin tone, hair silhouette and color, facial hair, headwear,
 * eyewear, expression, layered winter coat/scarf, a role-flavored prop pin, and a themed winter
 * backdrop with snow. Trait objects are remembered by the composable, and drawing is pure Canvas
 * geometry with no `Random` calls, so portraits stay crisp from compact standee discs up to
 * dossier medallions.
 */
object DowSurvivorPortrait {
    val palette: List<Int> = PixelAvatarCatalog.all.indices.toList()

    fun avatarIdFor(cardId: String): Int {
        if (cardId.isBlank()) return 0
        var hash = 0
        cardId.forEach { ch -> hash = hash * 31 + ch.code }
        return Math.floorMod(hash, palette.size)
    }

    fun initialsFor(name: String): String =
        name.split(" ")
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifBlank { "S" }

    /** Stable, unique visual identity signature for [cardId] used by uniqueness tests. */
    fun artKeyFor(cardId: String): String = DowSurvivorArtCatalog.artKeyFor(cardId)
}

/** Standalone circular illustration (no initials plate), useful for tests and compact chips. */
@Composable
fun DowSurvivorPortraitArt(
    cardId: String,
    displayName: String,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    selected: Boolean = false,
) {
    DowSurvivorIllustratedPortrait(
        cardId = cardId,
        displayName = displayName,
        standeeColor = BurnishedGoldBright,
        size = size,
        selected = selected,
        modifier = modifier,
    )
}

@Composable
private fun DowSurvivorIllustratedPortrait(
    cardId: String,
    displayName: String,
    standeeColor: Color,
    size: Dp,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val traits = remember(cardId) { DowSurvivorArtCatalog.traitsFor(cardId) }
    val generatedRes = remember(cardId) { DowGeneratedArt.survivorRes(cardId) }
    val portraitModifier = modifier
        .size(size)
        .clip(CircleShape)
        .border(if (selected) 2.4.dp else 1.6.dp, standeeColor, CircleShape)
        .semantics { contentDescription = displayName }

    if (generatedRes != null) {
        com.example.core.ui.AsyncDrawableImage(
            resId = generatedRes,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholderColor = standeeColor.copy(alpha = 0.24f),
            targetWidthDp = size,
            targetHeightDp = size,
            modifier = portraitModifier,
        )
        return
    }

    Canvas(modifier = portraitModifier) {
        drawDowSurvivorPortrait(traits)
    }
}

private fun DrawScope.drawDowSurvivorPortrait(t: DowSurvivorArtTraits) {
    val w = this.size.width
    val h = this.size.height
    if (w <= 0f || h <= 0f) return
    val cx = w * 0.5f

    drawBackdrop(t, w, h)
    drawBackdropCue(t, w, h)

    // Low horizon haze so the bust sits inside a winter scene.
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, DeadOfWinterPalette.PortraitSnowMist.copy(alpha = 0.62f)),
            startY = h * 0.56f,
            endY = h,
        ),
    )

    val headCy = h * 0.415f
    val headRx = w * 0.17f
    val headRy = h * 0.205f

    drawCoat(t, w, h)
    drawHeadwearPre(t, cx, headCy, headRx, headRy, w, h)
    drawHairBack(t, cx, headCy, headRx, headRy, w, h)
    drawNeckAndScarf(t, cx, headCy, headRx, headRy, w, h)
    drawHead(t, cx, headCy, headRx, headRy, w, h)
    drawHairFront(t, cx, headCy, headRx, headRy, w, h)
    drawFacialHair(t, cx, headCy, headRx, headRy)
    drawFeatures(t, cx, headCy, headRx, headRy, w)
    drawEyewear(t, cx, headCy, headRx, headRy)
    drawHeadwearPost(t, cx, headCy, headRx, headRy, w, h)
    drawPropBadge(t, w, h)

    // Subtle rim light along the lower-left edge and falling snow over the portrait.
    drawArc(
        color = Color.White.copy(alpha = 0.20f),
        startAngle = 110f,
        sweepAngle = 95f,
        useCenter = false,
        topLeft = Offset(w * 0.035f, h * 0.035f),
        size = Size(w * 0.93f, h * 0.93f),
        style = Stroke(width = w * 0.022f, cap = StrokeCap.Round),
    )
    t.snowflakes.forEach { flake ->
        drawCircle(
            color = Color.White.copy(alpha = flake.alpha),
            radius = flake.radius * w,
            center = Offset(flake.x * w, flake.y * h),
        )
    }
    // Gentle vignette to seat the portrait inside the tabletop frame.
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.24f)),
            center = Offset(w * 0.5f, h * 0.46f),
            radius = w * 0.66f,
        ),
    )
}

// ---------------------------------------------------------------------------------------------
// Backdrops
// ---------------------------------------------------------------------------------------------

private fun DrawScope.drawBackdrop(t: DowSurvivorArtTraits, w: Float, h: Float) {
    drawRect(
        brush = Brush.verticalGradient(listOf(t.skyTop, t.skyBottom)),
    )
    // Soft horizon glow near the lower third.
    drawCircle(
        color = t.backdropAccent.copy(alpha = 0.10f),
        radius = w * 0.55f,
        center = Offset(w * 0.5f, h * 0.78f),
    )
    // Luminous winter halo behind the head to separate hair silhouettes from the sky.
    drawCircle(
        color = t.backdropAccent.copy(alpha = 0.16f),
        radius = w * 0.31f,
        center = Offset(w * 0.5f, h * 0.37f),
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.06f),
        radius = w * 0.22f,
        center = Offset(w * 0.5f, h * 0.37f),
    )
}

private fun DrawScope.drawBackdropCue(t: DowSurvivorArtTraits, w: Float, h: Float) {
    val accent = t.backdropAccent
    when (t.backdrop) {
        DowBackdropCue.SNOW_SUN -> {
            drawCircle(accent.copy(alpha = 0.22f), w * 0.36f, Offset(w * 0.73f, h * 0.22f))
            drawCircle(accent.copy(alpha = 0.88f), w * 0.12f, Offset(w * 0.73f, h * 0.22f))
            drawCircle(accent.copy(alpha = 0.30f), w * 0.20f, Offset(w * 0.73f, h * 0.22f))
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.30f), Color.Transparent),
                    startY = h * 0.52f, endY = h * 0.72f,
                ),
            )
        }
        DowBackdropCue.MOON_NIGHT -> {
            drawCircle(accent.copy(alpha = 0.16f), w * 0.26f, Offset(w * 0.72f, h * 0.22f))
            drawCircle(accent.copy(alpha = 0.92f), w * 0.13f, Offset(w * 0.72f, h * 0.22f))
            drawCircle(t.skyTop, w * 0.11f, Offset(w * 0.78f, h * 0.175f))
            listOf(
                0.18f to 0.14f, 0.30f to 0.24f, 0.12f to 0.31f, 0.42f to 0.10f,
                0.86f to 0.36f, 0.90f to 0.12f, 0.24f to 0.40f,
            ).forEachIndexed { index, (fx, fy) ->
                drawCircle(
                    accent.copy(alpha = 0.55f + (index % 3) * 0.12f),
                    w * (0.012f + (index % 2) * 0.008f),
                    Offset(w * fx, h * fy),
                )
            }
        }
        DowBackdropCue.PINE_RIDGE -> {
            drawPine(w * 0.13f, h * 0.72f, w * 0.24f, h * 0.34f, accent.copy(alpha = 0.42f))
            drawPine(w * 0.86f, h * 0.70f, w * 0.28f, h * 0.40f, accent.copy(alpha = 0.50f))
            drawPine(w * 0.70f, h * 0.74f, w * 0.20f, h * 0.26f, accent.copy(alpha = 0.72f))
            drawPine(w * 0.26f, h * 0.76f, w * 0.22f, h * 0.24f, DeadOfWinterArtPalette.C_FF1F3A32.copy(alpha = 0.65f))
        }
        DowBackdropCue.CITY_SKYLINE -> {
            val baseY = h * 0.76f
            val buildings = listOf(
                Triple(0.02f, 0.15f, 0.24f),
                Triple(0.14f, 0.12f, 0.15f),
                Triple(0.24f, 0.14f, 0.30f),
                Triple(0.66f, 0.16f, 0.26f),
                Triple(0.80f, 0.14f, 0.20f),
                Triple(0.91f, 0.11f, 0.32f),
            )
            buildings.forEach { (bx, bw, bh) ->
                drawRect(
                    color = DeadOfWinterArtPalette.C_FF232B3A.copy(alpha = 0.62f),
                    topLeft = Offset(w * bx, baseY - h * bh),
                    size = Size(w * bw, h * bh),
                )
                // Lit windows.
                val cols = if (bw > 0.13f) 2 else 1
                repeat(3) { row ->
                    repeat(cols) { col ->
                        if ((row + col + (bx * 100).toInt()) % 2 == 0) {
                            drawRect(
                                color = accent.copy(alpha = 0.66f),
                                topLeft = Offset(
                                    w * (bx + 0.025f + col * 0.055f),
                                    baseY - h * (bh - 0.05f - row * 0.055f),
                                ),
                                size = Size(w * 0.022f, h * 0.028f),
                            )
                        }
                    }
                }
            }
        }
        DowBackdropCue.AURORA -> {
            for (i in 0..2) {
                val path = Path().apply {
                    moveTo(-w * 0.08f, h * (0.22f + i * 0.12f))
                    cubicTo(
                        w * 0.22f, h * (0.10f + i * 0.12f),
                        w * 0.44f, h * (0.34f + i * 0.10f),
                        w * 0.66f, h * (0.18f + i * 0.11f),
                    )
                    cubicTo(
                        w * 0.80f, h * (0.10f + i * 0.10f),
                        w * 0.92f, h * (0.22f + i * 0.10f),
                        w * 1.08f, h * (0.16f + i * 0.12f),
                    )
                }
                drawPath(
                    path = path,
                    color = accent.copy(alpha = 0.20f - i * 0.045f),
                    style = Stroke(width = w * (0.10f - i * 0.018f), cap = StrokeCap.Round),
                )
            }
        }
        DowBackdropCue.LAMP_GLOW -> {
            val lx = w * 0.80f
            drawCircle(accent.copy(alpha = 0.20f), w * 0.24f, Offset(lx, h * 0.24f))
            drawCircle(accent.copy(alpha = 0.55f), w * 0.075f, Offset(lx, h * 0.24f))
            drawLine(
                color = DeadOfWinterArtPalette.C_FF1A222D.copy(alpha = 0.85f),
                start = Offset(lx, h * 0.26f),
                end = Offset(lx, h * 0.78f),
                strokeWidth = w * 0.028f,
                cap = StrokeCap.Round,
            )
            drawRoundRect(
                color = DeadOfWinterArtPalette.C_FF1A222D.copy(alpha = 0.85f),
                topLeft = Offset(lx - w * 0.055f, h * 0.215f),
                size = Size(w * 0.11f, h * 0.06f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
            )
        }
        DowBackdropCue.ROOFTOPS -> {
            val accentRoof = DeadOfWinterArtPalette.C_FF25303E.copy(alpha = 0.58f)
            val snowCap = DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.55f)
            fun roof(left: Float, right: Float, peakX: Float, baseY: Float, rise: Float) {
                val path = Path().apply {
                    moveTo(w * left, h * (baseY + 0.22f))
                    lineTo(w * left, h * baseY)
                    lineTo(w * peakX, h * (baseY - rise))
                    lineTo(w * right, h * baseY)
                    lineTo(w * right, h * (baseY + 0.22f))
                    close()
                }
                drawPath(path, accentRoof)
                val cap = Path().apply {
                    moveTo(w * (left + 0.015f), h * (baseY - 0.015f))
                    lineTo(w * (peakX + 0.01f), h * (baseY - rise))
                    lineTo(w * (right - 0.015f), h * (baseY - 0.015f))
                }
                drawPath(cap, snowCap, style = Stroke(width = w * 0.022f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            roof(-0.02f, 0.30f, 0.13f, 0.62f, 0.16f)
            roof(0.70f, 1.02f, 0.87f, 0.60f, 0.18f)
            roof(0.22f, 0.58f, 0.41f, 0.67f, 0.11f)
        }
        DowBackdropCue.BLIZZARD -> {
            for (i in 0..5) {
                val y = h * (0.12f + i * 0.11f)
                drawLine(
                    color = accent.copy(alpha = 0.20f + (i % 2) * 0.08f),
                    start = Offset(w * (0.02f + (i % 3) * 0.15f), y),
                    end = Offset(w * (0.42f + (i % 3) * 0.15f), y - h * 0.09f),
                    strokeWidth = w * 0.018f,
                    cap = StrokeCap.Round,
                )
            }
        }
        DowBackdropCue.STAGE_LIGHTS -> {
            val coneLeft = Path().apply {
                moveTo(w * 0.10f, -h * 0.05f)
                lineTo(w * 0.28f, -h * 0.05f)
                lineTo(w * 0.62f, h * 0.72f)
                lineTo(w * 0.30f, h * 0.72f)
                close()
            }
            val coneRight = Path().apply {
                moveTo(w * 0.74f, -h * 0.05f)
                lineTo(w * 0.92f, -h * 0.05f)
                lineTo(w * 0.70f, h * 0.72f)
                lineTo(w * 0.38f, h * 0.72f)
                close()
            }
            drawPath(coneLeft, accent.copy(alpha = 0.16f))
            drawPath(coneRight, accent.copy(alpha = 0.12f))
            drawCircle(accent.copy(alpha = 0.5f), w * 0.045f, Offset(w * 0.19f, h * 0.06f))
            drawCircle(accent.copy(alpha = 0.42f), w * 0.045f, Offset(w * 0.83f, h * 0.06f))
        }
        DowBackdropCue.LAB_GLOW -> {
            val bubbles = listOf(
                Triple(0.14f, 0.18f, 0.11f),
                Triple(0.84f, 0.24f, 0.14f),
                Triple(0.10f, 0.48f, 0.075f),
                Triple(0.88f, 0.52f, 0.09f),
                Triple(0.26f, 0.08f, 0.055f),
                Triple(0.72f, 0.09f, 0.05f),
            )
            bubbles.forEachIndexed { i, (bx, by, br) ->
                drawCircle(accent.copy(alpha = 0.11f + (i % 3) * 0.045f), w * br, Offset(w * bx, h * by))
                drawCircle(
                    color = accent.copy(alpha = 0.38f),
                    radius = w * br,
                    center = Offset(w * bx, h * by),
                    style = Stroke(width = w * 0.010f),
                )
            }
        }
    }
}

private fun DrawScope.drawPine(x: Float, baseY: Float, width: Float, height: Float, color: Color) {
    val path = Path().apply {
        moveTo(x, baseY - height)
        lineTo(x + width * 0.50f, baseY - height * 0.44f)
        lineTo(x + width * 0.28f, baseY - height * 0.44f)
        lineTo(x + width * 0.64f, baseY)
        lineTo(x - width * 0.64f, baseY)
        lineTo(x - width * 0.28f, baseY - height * 0.44f)
        lineTo(x - width * 0.50f, baseY - height * 0.44f)
        close()
    }
    drawPath(path, color)
}

// ---------------------------------------------------------------------------------------------
// Coat, neck and scarf
// ---------------------------------------------------------------------------------------------

private fun DrawScope.drawCoat(t: DowSurvivorArtTraits, w: Float, h: Float) {
    val cx = w * 0.5f
    val shoulderTop = h * 0.665f

    val body = Path().apply {
        moveTo(w * 0.00f, h * 1.04f)
        cubicTo(w * 0.04f, h * 0.80f, w * 0.18f, h * 0.70f, w * 0.33f, shoulderTop)
        lineTo(w * 0.67f, shoulderTop)
        cubicTo(w * 0.82f, h * 0.70f, w * 0.96f, h * 0.80f, w * 1.00f, h * 1.04f)
        close()
    }

    if (t.coatStyle == DowCoatStyle.VEST) {
        val shirt = t.coat.mix(DeadOfWinterArtPalette.C_FFE8E2D6, 0.72f)
        drawPath(body, shirt)
        drawPath(
            body,
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.16f), Color.Transparent, Color.Black.copy(alpha = 0.16f)),
                startY = shoulderTop,
                endY = h,
            ),
        )
        // Vest panels over a pale winter shirt.
        val vest = Path().apply {
            moveTo(cx - w * 0.085f, shoulderTop)
            lineTo(cx + w * 0.085f, shoulderTop)
            cubicTo(w * 0.76f, h * 0.70f, w * 0.82f, h * 0.80f, w * 0.84f, h * 1.04f)
            lineTo(w * 0.16f, h * 1.04f)
            cubicTo(w * 0.18f, h * 0.80f, w * 0.24f, h * 0.70f, cx - w * 0.085f, shoulderTop)
            close()
        }
        drawPath(vest, t.coat)
        drawPath(
            vest,
            Brush.verticalGradient(
                listOf(t.coatLight.copy(alpha = 0.24f), Color.Transparent, t.coatShade.copy(alpha = 0.42f)),
                startY = shoulderTop,
                endY = h,
            ),
        )
        // Shirt collar wings.
        val collar = Path().apply {
            moveTo(cx - w * 0.095f, shoulderTop + h * 0.01f)
            lineTo(cx - w * 0.012f, h * 0.715f)
            lineTo(cx - w * 0.06f, h * 0.78f)
            lineTo(cx - w * 0.155f, h * 0.72f)
            close()
        }
        drawPath(collar, shirt.mix(Color.White, 0.35f))
        drawPath(collar, t.coatShade.copy(alpha = 0.35f), style = Stroke(w * 0.010f))
        val collarR = Path().apply {
            moveTo(cx + w * 0.095f, shoulderTop + h * 0.01f)
            lineTo(cx + w * 0.012f, h * 0.715f)
            lineTo(cx + w * 0.06f, h * 0.78f)
            lineTo(cx + w * 0.155f, h * 0.72f)
            close()
        }
        drawPath(collarR, shirt.mix(Color.White, 0.35f))
        drawPath(collarR, t.coatShade.copy(alpha = 0.35f), style = Stroke(w * 0.010f))
    } else {
        drawPath(body, t.coat)
        drawPath(
            body,
            Brush.verticalGradient(
                listOf(t.coatLight.copy(alpha = 0.30f), Color.Transparent, t.coatShade.copy(alpha = 0.55f)),
                startY = shoulderTop,
                endY = h,
            ),
        )
    }

    when (t.coatStyle) {
        DowCoatStyle.PARKA -> {
            // Chunky fur collar.
            drawOval(
                color = t.coatLight.copy(alpha = 0.92f),
                topLeft = Offset(cx - w * 0.215f, h * 0.635f),
                size = Size(w * 0.43f, h * 0.12f),
            )
            drawOval(
                color = t.coat.copy(alpha = 0.55f),
                topLeft = Offset(cx - w * 0.135f, h * 0.655f),
                size = Size(w * 0.27f, h * 0.07f),
            )
            // Center storm flap / zip seam.
            drawLine(
                color = t.coatShade.copy(alpha = 0.85f),
                start = Offset(cx, h * 0.72f),
                end = Offset(cx, h * 1.02f),
                strokeWidth = w * 0.022f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = t.coatLight.copy(alpha = 0.55f),
                start = Offset(cx - w * 0.008f, h * 0.72f),
                end = Offset(cx - w * 0.008f, h * 1.0f),
                strokeWidth = w * 0.010f,
                cap = StrokeCap.Round,
            )
        }
        DowCoatStyle.TRENCH -> {
            val lapelL = Path().apply {
                moveTo(cx - w * 0.035f, shoulderTop + h * 0.005f)
                lineTo(cx - w * 0.175f, shoulderTop + h * 0.04f)
                lineTo(cx - w * 0.070f, h * 0.86f)
                close()
            }
            val lapelR = Path().apply {
                moveTo(cx + w * 0.035f, shoulderTop + h * 0.005f)
                lineTo(cx + w * 0.175f, shoulderTop + h * 0.04f)
                lineTo(cx + w * 0.070f, h * 0.86f)
                close()
            }
            drawPath(lapelL, t.coatLight.copy(alpha = 0.72f))
            drawPath(lapelR, t.coatLight.copy(alpha = 0.72f))
            drawPath(lapelL, t.coatShade.copy(alpha = 0.5f), style = Stroke(w * 0.010f))
            drawPath(lapelR, t.coatShade.copy(alpha = 0.5f), style = Stroke(w * 0.010f))
            // Belt.
            drawRoundRect(
                color = t.coatShade.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.14f, h * 0.905f),
                size = Size(w * 0.72f, h * 0.045f),
                cornerRadius = CornerRadius(w * 0.012f, w * 0.012f),
            )
            drawRoundRect(
                color = t.backdropAccent.copy(alpha = 0.85f),
                topLeft = Offset(cx - w * 0.035f, h * 0.895f),
                size = Size(w * 0.07f, h * 0.065f),
                cornerRadius = CornerRadius(w * 0.012f, w * 0.012f),
            )
        }
        DowCoatStyle.UNIFORM -> {
            // Epaulettes and a buttoned placket.
            drawRoundRect(
                color = t.coatShade.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.20f, h * 0.678f),
                size = Size(w * 0.16f, h * 0.038f),
                cornerRadius = CornerRadius(w * 0.015f, w * 0.015f),
            )
            drawRoundRect(
                color = t.coatShade.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.64f, h * 0.678f),
                size = Size(w * 0.16f, h * 0.038f),
                cornerRadius = CornerRadius(w * 0.015f, w * 0.015f),
            )
            drawLine(
                color = t.coatShade.copy(alpha = 0.7f),
                start = Offset(cx, h * 0.70f),
                end = Offset(cx, h * 1.02f),
                strokeWidth = w * 0.022f,
            )
            listOf(0.77f, 0.85f, 0.93f).forEach { fy ->
                drawCircle(
                    color = DeadOfWinterArtPalette.C_FFE3B24C.copy(alpha = 0.92f),
                    radius = w * 0.018f,
                    center = Offset(cx, h * fy),
                )
            }
            // Small chest ribbon / badge tab.
            drawRoundRect(
                color = t.scarf.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.31f, h * 0.755f),
                size = Size(w * 0.045f, h * 0.09f),
                cornerRadius = CornerRadius(w * 0.008f, w * 0.008f),
            )
        }
        DowCoatStyle.HOODIE -> {
            // Hood bunched behind the head.
            drawOval(
                color = t.coat,
                topLeft = Offset(cx - w * 0.265f, h * 0.19f),
                size = Size(w * 0.53f, h * 0.60f),
            )
            drawOval(
                color = t.coatShade.copy(alpha = 0.55f),
                topLeft = Offset(cx - w * 0.22f, h * 0.25f),
                size = Size(w * 0.44f, h * 0.42f),
            )
            // Drawstrings.
            val stringColor = t.coatLight.copy(alpha = 0.9f)
            drawLine(
                color = stringColor,
                start = Offset(cx - w * 0.075f, h * 0.70f),
                end = Offset(cx - w * 0.095f, h * 0.84f),
                strokeWidth = w * 0.016f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = stringColor,
                start = Offset(cx + w * 0.075f, h * 0.70f),
                end = Offset(cx + w * 0.095f, h * 0.84f),
                strokeWidth = w * 0.016f,
                cap = StrokeCap.Round,
            )
            drawCircle(stringColor, w * 0.020f, Offset(cx - w * 0.096f, h * 0.85f))
            drawCircle(stringColor, w * 0.020f, Offset(cx + w * 0.096f, h * 0.85f))
        }
        DowCoatStyle.COAT -> {
            // Tailored collar notch and center seam.
            val collar = Path().apply {
                moveTo(cx - w * 0.05f, shoulderTop)
                lineTo(cx - w * 0.17f, shoulderTop + h * 0.035f)
                lineTo(cx - w * 0.05f, h * 0.77f)
                close()
            }
            val collarR = Path().apply {
                moveTo(cx + w * 0.05f, shoulderTop)
                lineTo(cx + w * 0.17f, shoulderTop + h * 0.035f)
                lineTo(cx + w * 0.05f, h * 0.77f)
                close()
            }
            drawPath(collar, t.coatLight.copy(alpha = 0.6f))
            drawPath(collarR, t.coatLight.copy(alpha = 0.6f))
            drawLine(
                color = t.coatShade.copy(alpha = 0.7f),
                start = Offset(cx, h * 0.76f),
                end = Offset(cx, h * 1.02f),
                strokeWidth = w * 0.016f,
            )
        }
        DowCoatStyle.VEST -> Unit
    }

    // Coat trim pattern.
    when (t.coatPattern) {
        DowCoatPattern.SOLID -> Unit
        DowCoatPattern.ZIP -> {
            drawLine(
                color = t.coatLight.copy(alpha = 0.65f),
                start = Offset(cx, h * 0.70f),
                end = Offset(cx, h * 1.02f),
                strokeWidth = w * 0.016f,
            )
            drawCircle(t.backdropAccent.copy(alpha = 0.9f), w * 0.018f, Offset(cx, h * 0.76f))
        }
        DowCoatPattern.STRIPE -> {
            listOf(0.79f, 0.84f).forEach { fy ->
                drawRect(
                    color = t.coatLight.copy(alpha = 0.42f),
                    topLeft = Offset(w * 0.10f, h * fy),
                    size = Size(w * 0.80f, h * 0.032f),
                )
            }
        }
        DowCoatPattern.BUTTONS -> {
            listOf(0.76f, 0.84f, 0.92f).forEach { fy ->
                drawCircle(
                    color = t.coatLight.copy(alpha = 0.85f),
                    radius = w * 0.020f,
                    center = Offset(cx, h * fy),
                )
            }
        }
        DowCoatPattern.PATCH -> {
            drawRoundRect(
                color = t.scarf.copy(alpha = 0.9f),
                topLeft = Offset(cx - w * 0.27f, h * 0.78f),
                size = Size(w * 0.11f, h * 0.085f),
                cornerRadius = CornerRadius(w * 0.012f, w * 0.012f),
            )
            drawRoundRect(
                color = t.coatShade.copy(alpha = 0.5f),
                topLeft = Offset(cx - w * 0.262f, h * 0.788f),
                size = Size(w * 0.094f, h * 0.069f),
                cornerRadius = CornerRadius(w * 0.008f, w * 0.008f),
                style = Stroke(w * 0.007f),
            )
        }
        DowCoatPattern.FUR_TRIM -> {
            drawOval(
                color = DeadOfWinterArtPalette.C_FFE6DCC8.copy(alpha = 0.85f),
                topLeft = Offset(cx - w * 0.20f, h * 0.642f),
                size = Size(w * 0.40f, h * 0.10f),
            )
            drawOval(
                color = t.coat.copy(alpha = 0.45f),
                topLeft = Offset(cx - w * 0.125f, h * 0.658f),
                size = Size(w * 0.25f, h * 0.06f),
            )
        }
    }
}

private fun DrawScope.drawNeckAndScarf(
    t: DowSurvivorArtTraits,
    cx: Float,
    headCy: Float,
    headRx: Float,
    headRy: Float,
    w: Float,
    h: Float,
) {
    // Neck column.
    drawRoundRect(
        color = t.skinShade,
        topLeft = Offset(cx - w * 0.058f, h * 0.54f),
        size = Size(w * 0.116f, h * 0.16f),
        cornerRadius = CornerRadius(w * 0.035f, w * 0.035f),
    )
    drawRoundRect(
        color = t.skin.copy(alpha = 0.65f),
        topLeft = Offset(cx - w * 0.042f, h * 0.55f),
        size = Size(w * 0.084f, h * 0.10f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
    )

    val bandTop = h * 0.585f
    val bandLeft = cx - w * 0.175f
    val bandWidth = w * 0.35f

    when (t.scarfStyle) {
        DowScarfStyle.WRAPPED -> {
            drawRoundRect(
                color = t.scarf,
                topLeft = Offset(bandLeft, bandTop),
                size = Size(bandWidth, h * 0.105f),
                cornerRadius = CornerRadius(w * 0.065f, w * 0.045f),
            )
            drawRoundRect(
                color = t.scarfShade.copy(alpha = 0.62f),
                topLeft = Offset(bandLeft + w * 0.012f, bandTop + h * 0.062f),
                size = Size(bandWidth - w * 0.024f, h * 0.030f),
                cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
            )
            drawRoundRect(
                color = t.scarf.copy(alpha = 0.75f),
                topLeft = Offset(cx - w * 0.03f, bandTop + h * 0.025f),
                size = Size(w * 0.06f, h * 0.075f),
                cornerRadius = CornerRadius(w * 0.025f, w * 0.025f),
            )
        }
        DowScarfStyle.LONG_TAIL -> {
            drawRoundRect(
                color = t.scarf,
                topLeft = Offset(bandLeft, bandTop),
                size = Size(bandWidth, h * 0.08f),
                cornerRadius = CornerRadius(w * 0.055f, w * 0.04f),
            )
            val tail = Path().apply {
                moveTo(cx - w * 0.145f, bandTop + h * 0.045f)
                lineTo(cx - w * 0.03f, bandTop + h * 0.06f)
                lineTo(cx - w * 0.055f, h * 0.86f)
                lineTo(cx - w * 0.175f, h * 0.845f)
                close()
            }
            drawPath(tail, t.scarf)
            drawPath(
                tail,
                Brush.verticalGradient(
                    listOf(Color.Transparent, t.scarfShade.copy(alpha = 0.65f)),
                    startY = bandTop, endY = h * 0.86f,
                ),
            )
            drawLine(
                color = t.scarfShade.copy(alpha = 0.55f),
                start = Offset(cx - w * 0.13f, bandTop + h * 0.06f),
                end = Offset(cx - w * 0.145f, h * 0.835f),
                strokeWidth = w * 0.014f,
            )
            // Fringe notches at the tail tip.
            repeat(3) { i ->
                drawLine(
                    color = t.scarfShade.copy(alpha = 0.7f),
                    start = Offset(cx - w * (0.165f - i * 0.036f), h * 0.845f),
                    end = Offset(cx - w * (0.17f - i * 0.036f), h * 0.875f),
                    strokeWidth = w * 0.012f,
                    cap = StrokeCap.Round,
                )
            }
        }
        DowScarfStyle.KNOTTED -> {
            drawRoundRect(
                color = t.scarf,
                topLeft = Offset(bandLeft, bandTop + h * 0.012f),
                size = Size(bandWidth, h * 0.068f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.035f),
            )
            drawCircle(
                color = t.scarf,
                radius = w * 0.055f,
                center = Offset(cx + w * 0.10f, h * 0.655f),
            )
            drawCircle(
                color = t.scarfShade.copy(alpha = 0.5f),
                radius = w * 0.022f,
                center = Offset(cx + w * 0.10f, h * 0.655f),
            )
            val tailA = Path().apply {
                moveTo(cx + w * 0.075f, h * 0.678f)
                lineTo(cx + w * 0.135f, h * 0.675f)
                lineTo(cx + w * 0.155f, h * 0.83f)
                lineTo(cx + w * 0.085f, h * 0.80f)
                close()
            }
            val tailB = Path().apply {
                moveTo(cx + w * 0.10f, h * 0.675f)
                lineTo(cx + w * 0.155f, h * 0.66f)
                lineTo(cx + w * 0.205f, h * 0.79f)
                lineTo(cx + w * 0.14f, h * 0.79f)
                close()
            }
            drawPath(tailA, t.scarfShade)
            drawPath(tailB, t.scarf)
        }
        DowScarfStyle.COLLAR -> {
            drawRoundRect(
                color = t.scarf,
                topLeft = Offset(bandLeft + w * 0.02f, bandTop + h * 0.012f),
                size = Size(bandWidth - w * 0.04f, h * 0.06f),
                cornerRadius = CornerRadius(w * 0.035f, w * 0.03f),
            )
            drawRoundRect(
                color = t.scarfShade.copy(alpha = 0.65f),
                topLeft = Offset(bandLeft + w * 0.035f, bandTop + h * 0.055f),
                size = Size(bandWidth - w * 0.07f, h * 0.022f),
                cornerRadius = CornerRadius(w * 0.012f, w * 0.012f),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Head, hair, facial hair, features
// ---------------------------------------------------------------------------------------------

private fun DrawScope.drawHeadwearPre(
    t: DowSurvivorArtTraits,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    w: Float,
    h: Float,
) {
    when (t.headwear) {
        DowHeadwear.HOOD -> {
            drawOval(
                color = t.coat,
                topLeft = Offset(cx - rx * 1.56f, cy - ry * 1.48f),
                size = Size(rx * 3.12f, ry * 3.10f),
            )
            drawOval(
                color = t.coatShade.copy(alpha = 0.45f),
                topLeft = Offset(cx - rx * 1.36f, cy - ry * 1.22f),
                size = Size(rx * 2.72f, ry * 2.58f),
            )
            drawOval(
                color = t.coat,
                topLeft = Offset(cx - rx * 1.22f, cy - ry * 1.14f),
                size = Size(rx * 2.44f, ry * 2.40f),
            )
        }
        DowHeadwear.DOG_EARS -> {
            // Floppy dog ears hanging beside the head.
            val earColor = t.headwearColor
            val innerColor = t.headwearTrim
            drawOval(
                color = earColor,
                topLeft = Offset(cx - rx * 1.72f, cy - ry * 0.62f),
                size = Size(rx * 0.80f, ry * 1.28f),
            )
            drawOval(
                color = earColor,
                topLeft = Offset(cx + rx * 0.92f, cy - ry * 0.62f),
                size = Size(rx * 0.80f, ry * 1.28f),
            )
            drawOval(
                color = innerColor.copy(alpha = 0.8f),
                topLeft = Offset(cx - rx * 1.60f, cy - ry * 0.42f),
                size = Size(rx * 0.50f, ry * 0.86f),
            )
            drawOval(
                color = innerColor.copy(alpha = 0.8f),
                topLeft = Offset(cx + rx * 1.10f, cy - ry * 0.42f),
                size = Size(rx * 0.50f, ry * 0.86f),
            )
        }
        else -> Unit
    }
}

private fun DrawScope.drawHairBack(
    t: DowSurvivorArtTraits,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    w: Float,
    h: Float,
) {
    if (t.headwear == DowHeadwear.DOG_EARS) return
    when (t.hairStyle) {
        DowHairStyle.LONG_FLOW -> {
            drawRoundRect(
                color = t.hair,
                topLeft = Offset(cx - rx * 1.26f, cy - ry * 0.78f),
                size = Size(rx * 2.52f, ry * 2.42f),
                cornerRadius = CornerRadius(rx * 0.64f, rx * 0.58f),
            )
            drawRoundRect(
                color = t.hairLight.copy(alpha = 0.25f),
                topLeft = Offset(cx - rx * 1.14f, cy - ry * 0.55f),
                size = Size(rx * 0.22f, ry * 1.72f),
                cornerRadius = CornerRadius(rx * 0.11f, rx * 0.11f),
            )
        }
        DowHairStyle.BOB -> {
            drawRoundRect(
                color = t.hair,
                topLeft = Offset(cx - rx * 1.22f, cy - ry * 0.92f),
                size = Size(rx * 2.44f, ry * 2.06f),
                cornerRadius = CornerRadius(rx * 0.64f, rx * 0.58f),
            )
        }
        DowHairStyle.AFRO -> {
            drawCircle(t.hair, rx * 1.42f, Offset(cx, cy - ry * 0.28f))
            listOf(
                Triple(-0.98f, -0.80f, 0.36f),
                Triple(0.98f, -0.80f, 0.36f),
                Triple(-0.70f, -1.25f, 0.38f),
                Triple(0.70f, -1.25f, 0.38f),
                Triple(0.0f, -1.42f, 0.40f),
                Triple(-1.28f, -0.30f, 0.34f),
                Triple(1.28f, -0.30f, 0.34f),
            ).forEach { (fx, fy, fr) ->
                drawCircle(t.hair, rx * fr, Offset(cx + rx * fx, cy + ry * fy))
            }
        }
        DowHairStyle.CURLY -> {
            listOf(
                Triple(-1.02f, -0.42f, 0.34f),
                Triple(1.02f, -0.42f, 0.34f),
                Triple(-0.78f, -0.92f, 0.34f),
                Triple(0.78f, -0.92f, 0.34f),
            ).forEach { (fx, fy, fr) ->
                drawCircle(t.hair, rx * fr, Offset(cx + rx * fx, cy + ry * fy))
            }
        }
        DowHairStyle.PONYTAIL -> {
            drawOval(
                color = t.hair,
                topLeft = Offset(cx + rx * 0.86f, cy - ry * 0.60f),
                size = Size(rx * 0.72f, ry * 1.42f),
            )
            drawCircle(t.hairLight.copy(alpha = 0.35f), rx * 0.16f, Offset(cx + rx * 1.02f, cy - ry * 0.36f))
        }
        else -> Unit
    }
}

private fun DrawScope.drawHead(
    t: DowSurvivorArtTraits,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    w: Float,
    h: Float,
) {
    // Ears.
    if (t.headwear != DowHeadwear.DOG_EARS) {
        drawOval(
            color = t.skinShade,
            topLeft = Offset(cx - rx * 1.08f, cy - ry * 0.04f),
            size = Size(rx * 0.26f, ry * 0.30f),
        )
        drawOval(
            color = t.skinShade,
            topLeft = Offset(cx + rx * 0.82f, cy - ry * 0.04f),
            size = Size(rx * 0.26f, ry * 0.30f),
        )
        drawOval(
            color = t.skin.copy(alpha = 0.6f),
            topLeft = Offset(cx - rx * 1.03f, cy + ry * 0.02f),
            size = Size(rx * 0.12f, ry * 0.16f),
        )
        drawOval(
            color = t.skin.copy(alpha = 0.6f),
            topLeft = Offset(cx + rx * 0.91f, cy + ry * 0.02f),
            size = Size(rx * 0.12f, ry * 0.16f),
        )
    }

    val face = buildFacePath(t.faceShape, cx, cy, rx, ry)
    drawPath(face, t.skin)
    // Soft warm shading on the right cheek/jaw.
    drawCircle(
        color = t.skinShade.copy(alpha = 0.18f),
        radius = rx * 0.58f,
        center = Offset(cx + rx * 0.48f, cy + ry * 0.34f),
    )
    // Subtle forehead highlight.
    drawOval(
        color = t.skinLight.copy(alpha = 0.32f),
        topLeft = Offset(cx - rx * 0.45f, cy - ry * 0.80f),
        size = Size(rx * 0.90f, ry * 0.32f),
    )
    // Soft jawline definition.
    drawArc(
        color = t.skinShade.copy(alpha = 0.45f),
        startAngle = 35f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(cx - rx * 0.94f, cy - ry * 0.50f),
        size = Size(rx * 1.88f, ry * 1.56f),
        style = Stroke(width = rx * 0.06f, cap = StrokeCap.Round),
    )
}

private fun buildFacePath(
    shape: DowFaceShape,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
): Path = when (shape) {
    DowFaceShape.OVAL -> Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(cx - rx, cy - ry, cx + rx, cy + ry))
    }
    DowFaceShape.ROUND -> Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                cx - rx * 1.05f, cy - ry * 0.98f,
                cx + rx * 1.05f, cy + ry * 0.98f,
            ),
        )
    }
    DowFaceShape.LONG -> Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                cx - rx * 0.88f, cy - ry * 1.08f,
                cx + rx * 0.88f, cy + ry * 1.04f,
            ),
        )
    }
    DowFaceShape.SQUARE -> Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = cx - rx * 0.98f,
                top = cy - ry * 1.02f,
                right = cx + rx * 0.98f,
                bottom = cy + ry * 1.00f,
                cornerRadius = CornerRadius(rx * 0.58f, rx * 0.58f),
            ),
        )
    }
    DowFaceShape.HEART -> Path().apply {
        moveTo(cx, cy - ry)
        cubicTo(cx + rx * 0.65f, cy - ry * 1.16f, cx + rx * 1.14f, cy - ry * 0.76f, cx + rx * 1.02f, cy - ry * 0.12f)
        cubicTo(cx + rx * 0.96f, cy + ry * 0.44f, cx + rx * 0.52f, cy + ry * 0.92f, cx, cy + ry * 1.12f)
        cubicTo(cx - rx * 0.52f, cy + ry * 0.92f, cx - rx * 0.96f, cy + ry * 0.44f, cx - rx * 1.02f, cy - ry * 0.12f)
        cubicTo(cx - rx * 1.14f, cy - ry * 0.76f, cx - rx * 0.65f, cy - ry * 1.16f, cx, cy - ry)
        close()
    }
}

private fun hairCapPath(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    topRise: Float,
    leftDrop: Float,
    rightDrop: Float,
    fringeDip: Float,
): Path = Path().apply {
    moveTo(cx - rx * 1.06f, cy - ry * 0.10f)
    cubicTo(
        cx - rx * 1.16f, cy - ry * topRise,
        cx + rx * 1.16f, cy - ry * topRise,
        cx + rx * 1.06f, cy - ry * 0.10f,
    )
    cubicTo(
        cx + rx * 1.05f, cy - ry * (0.10f + rightDrop),
        cx + rx * 0.94f, cy - ry * (0.18f + rightDrop * 0.9f),
        cx + rx * 0.80f, cy - ry * 0.34f,
    )
    cubicTo(
        cx + rx * 0.42f, cy - ry * (0.58f - fringeDip),
        cx - rx * 0.42f, cy - ry * (0.58f - fringeDip),
        cx - rx * 0.80f, cy - ry * 0.34f,
    )
    cubicTo(
        cx - rx * 0.94f, cy - ry * (0.18f + leftDrop * 0.9f),
        cx - rx * 1.05f, cy - ry * (0.10f + leftDrop),
        cx - rx * 1.06f, cy - ry * 0.10f,
    )
    close()
}

private fun DrawScope.drawHairFront(
    t: DowSurvivorArtTraits,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    w: Float,
    h: Float,
) {
    if (t.headwear == DowHeadwear.DOG_EARS) return
    val hair = t.hair
    val shine = t.hairLight.copy(alpha = 0.36f)

    fun highlightCap(topRise: Float = 1.5f) {
        drawArc(
            color = shine,
            startAngle = 208f,
            sweepAngle = 56f,
            useCenter = false,
            topLeft = Offset(cx - rx * 1.04f, cy - ry * 1.04f),
            size = Size(rx * 2.08f, ry * 2.02f),
            style = Stroke(width = rx * 0.085f, cap = StrokeCap.Round),
        )
    }

    when (t.hairStyle) {
        DowHairStyle.CROP -> {
            drawPath(hairCapPath(cx, cy, rx, ry, 1.38f, 0.28f, 0.28f, 0.02f), hair)
            highlightCap()
        }
        DowHairStyle.SIDE_PART -> {
            drawPath(hairCapPath(cx, cy, rx, ry, 1.48f, 0.95f, 0.20f, 0.12f), hair)
            drawPath(
                Path().apply {
                    moveTo(cx + rx * 0.34f, cy - ry * 0.92f)
                    quadraticBezierTo(cx + rx * 0.18f, cy - ry * 0.62f, cx + rx * 0.10f, cy - ry * 0.36f)
                },
                shine,
                style = Stroke(rx * 0.07f, cap = StrokeCap.Round),
            )
            highlightCap()
        }
        DowHairStyle.PIXIE -> {
            drawPath(hairCapPath(cx, cy, rx, ry, 1.40f, 0.50f, 0.50f, 0.06f), hair)
            drawPath(
                Path().apply {
                    moveTo(cx - rx * 1.02f, cy - ry * 0.36f)
                    lineTo(cx - rx * 1.20f, cy - ry * 0.10f)
                    lineTo(cx - rx * 0.86f, cy - ry * 0.22f)
                    close()
                },
                hair,
            )
            drawPath(
                Path().apply {
                    moveTo(cx + rx * 1.02f, cy - ry * 0.36f)
                    lineTo(cx + rx * 1.20f, cy - ry * 0.10f)
                    lineTo(cx + rx * 0.86f, cy - ry * 0.22f)
                    close()
                },
                hair,
            )
            highlightCap()
        }
        DowHairStyle.SWEPT_BACK -> {
            drawPath(hairCapPath(cx, cy, rx, ry, 1.58f, 0.16f, 0.16f, -0.12f), hair)
            drawArc(
                color = shine,
                startAngle = 228f,
                sweepAngle = 48f,
                useCenter = false,
                topLeft = Offset(cx - rx * 0.86f, cy - ry * 1.12f),
                size = Size(rx * 1.72f, ry * 1.46f),
                style = Stroke(width = rx * 0.075f, cap = StrokeCap.Round),
            )
            drawArc(
                color = shine,
                startAngle = 234f,
                sweepAngle = 40f,
                useCenter = false,
                topLeft = Offset(cx - rx * 0.60f, cy - ry * 1.16f),
                size = Size(rx * 1.20f, ry * 1.12f),
                style = Stroke(width = rx * 0.065f, cap = StrokeCap.Round),
            )
        }
        DowHairStyle.SHAGGY -> {
            drawPath(hairCapPath(cx, cy, rx, ry, 1.50f, 0.56f, 0.56f, 0.10f), hair)
            // Jagged fringe tufts.
            val fringe = Path().apply {
                moveTo(cx - rx * 0.78f, cy - ry * 0.36f)
                lineTo(cx - rx * 0.62f, cy - ry * 0.10f)
                lineTo(cx - rx * 0.42f, cy - ry * 0.34f)
                lineTo(cx - rx * 0.18f, cy - ry * 0.08f)
                lineTo(cx + rx * 0.06f, cy - ry * 0.34f)
                lineTo(cx + rx * 0.32f, cy - ry * 0.12f)
                lineTo(cx + rx * 0.52f, cy - ry * 0.36f)
                lineTo(cx + rx * 0.78f, cy - ry * 0.16f)
                lineTo(cx + rx * 0.80f, cy - ry * 0.34f)
                close()
            }
            drawPath(fringe, hair)
            highlightCap()
        }
        DowHairStyle.CURLY -> {
            drawPath(hairCapPath(cx, cy, rx, ry, 1.26f, 0.36f, 0.36f, 0.04f), hair)
            listOf(
                Triple(-0.96f, -0.48f, 0.34f), Triple(-0.78f, -0.96f, 0.36f),
                Triple(-0.38f, -1.26f, 0.36f), Triple(0.0f, -1.34f, 0.38f),
                Triple(0.38f, -1.26f, 0.36f), Triple(0.78f, -0.96f, 0.36f),
                Triple(0.96f, -0.48f, 0.34f), Triple(-1.04f, -0.06f, 0.28f),
                Triple(1.04f, -0.06f, 0.28f),
            ).forEach { (fx, fy, fr) ->
                drawCircle(hair, rx * fr, Offset(cx + rx * fx, cy + ry * fy))
            }
            listOf(
                Triple(-0.70f, -0.90f, 0.13f), Triple(-0.10f, -1.18f, 0.14f),
                Triple(0.56f, -1.04f, 0.12f),
            ).forEach { (fx, fy, fr) ->
                drawCircle(t.hairLight.copy(alpha = 0.4f), rx * fr, Offset(cx + rx * fx, cy + ry * fy))
            }
        }
        DowHairStyle.MOHAWK -> {
            drawRoundRect(
                color = t.skinShade.copy(alpha = 0.22f),
                topLeft = Offset(cx - rx * 0.92f, cy - ry * 0.34f),
                size = Size(rx * 1.84f, ry * 0.46f),
                cornerRadius = CornerRadius(rx * 0.2f, rx * 0.2f),
            )
            val strip = Path().apply {
                moveTo(cx - rx * 0.24f, cy - ry * 0.34f)
                cubicTo(cx - rx * 0.26f, cy - ry * 1.48f, cx - rx * 0.16f, cy - ry * 1.56f, cx, cy - ry * 1.58f)
                cubicTo(cx + rx * 0.20f, cy - ry * 1.56f, cx + rx * 0.28f, cy - ry * 1.40f, cx + rx * 0.24f, cy - ry * 0.34f)
                close()
            }
            drawPath(strip, hair)
            drawLine(
                color = shine,
                start = Offset(cx - rx * 0.06f, cy - ry * 1.34f),
                end = Offset(cx - rx * 0.04f, cy - ry * 0.50f),
                strokeWidth = rx * 0.075f,
                cap = StrokeCap.Round,
            )
        }
        DowHairStyle.BALD_FRINGE -> {
            drawRoundRect(
                color = hair,
                topLeft = Offset(cx - rx * 1.10f, cy - ry * 0.44f),
                size = Size(rx * 0.34f, ry * 0.72f),
                cornerRadius = CornerRadius(rx * 0.16f, rx * 0.16f),
            )
            drawRoundRect(
                color = hair,
                topLeft = Offset(cx + rx * 0.76f, cy - ry * 0.44f),
                size = Size(rx * 0.34f, ry * 0.72f),
                cornerRadius = CornerRadius(rx * 0.16f, rx * 0.16f),
            )
            drawArc(
                color = shine,
                startAngle = 210f,
                sweepAngle = 40f,
                useCenter = false,
                topLeft = Offset(cx - rx * 0.88f, cy - ry * 1.0f),
                size = Size(rx * 1.76f, ry * 1.32f),
                style = Stroke(width = rx * 0.055f, cap = StrokeCap.Round),
            )
        }
        DowHairStyle.BUN -> {
            drawPath(hairCapPath(cx, cy, rx, ry, 1.42f, 0.24f, 0.24f, 0.04f), hair)
            drawCircle(hair, rx * 0.38f, Offset(cx, cy - ry * 1.27f))
            drawArc(
                color = shine,
                startAngle = 210f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(cx - rx * 0.32f, cy - ry * 1.58f),
                size = Size(rx * 0.64f, ry * 0.62f),
                style = Stroke(width = rx * 0.07f, cap = StrokeCap.Round),
            )
            highlightCap()
        }
        DowHairStyle.PONYTAIL -> {
            drawPath(hairCapPath(cx, cy, rx, ry, 1.44f, 0.22f, 0.22f, 0.03f), hair)
            drawCircle(t.scarf, rx * 0.13f, Offset(cx + rx * 0.98f, cy - ry * 0.38f))
            highlightCap()
        }
        DowHairStyle.BOB -> {
            drawPath(hairCapPath(cx, cy, rx, ry, 1.46f, 0.78f, 0.78f, 0.08f), hair)
            highlightCap()
        }
        DowHairStyle.LONG_FLOW -> {
            drawPath(hairCapPath(cx, cy, rx, ry, 1.46f, 0.70f, 0.70f, 0.10f), hair)
            highlightCap()
        }
        DowHairStyle.AFRO -> {
            drawPath(hairCapPath(cx, cy, rx, ry, 1.10f, 0.10f, 0.10f, -0.05f), hair)
            listOf(
                Triple(-0.58f, -0.84f, 0.30f), Triple(-0.20f, -0.98f, 0.32f),
                Triple(0.20f, -0.98f, 0.32f), Triple(0.58f, -0.84f, 0.30f),
            ).forEach { (fx, fy, fr) ->
                drawCircle(hair, rx * fr, Offset(cx + rx * fx, cy + ry * fy))
            }
        }
        DowHairStyle.BRAIDS -> {
            drawPath(hairCapPath(cx, cy, rx, ry, 1.44f, 0.28f, 0.28f, 0.04f), hair)
            drawLine(
                color = shine,
                start = Offset(cx, cy - ry * 1.24f),
                end = Offset(cx, cy - ry * 0.62f),
                strokeWidth = rx * 0.06f,
                cap = StrokeCap.Round,
            )
            for (side in listOf(-1f, 1f)) {
                val bx = cx + side * rx * 1.06f
                for (i in 0..4) {
                    val by = cy + ry * (-0.28f + i * 0.42f)
                    val offset = if (i % 2 == 0) 0f else side * rx * 0.06f
                    drawCircle(hair, rx * 0.23f, Offset(bx + offset, by))
                }
                // Bead / tie at the bottom of each braid.
                drawCircle(t.scarf, rx * 0.13f, Offset(bx, cy + ry * 1.64f))
            }
        }
    }
}

private fun DrawScope.drawFacialHair(
    t: DowSurvivorArtTraits,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
) {
    when (t.facialHair) {
        DowFacialHair.NONE -> Unit
        DowFacialHair.STUBBLE -> {
            drawOval(
                color = t.hair.copy(alpha = 0.20f),
                topLeft = Offset(cx - rx * 0.92f, cy + ry * 0.12f),
                size = Size(rx * 1.84f, ry * 1.02f),
            )
            drawOval(
                color = t.hair.copy(alpha = 0.16f),
                topLeft = Offset(cx - rx * 0.36f, cy + ry * 0.26f),
                size = Size(rx * 0.72f, ry * 0.20f),
            )
        }
        DowFacialHair.MUSTACHE -> {
            val path = Path().apply {
                moveTo(cx, cy + ry * 0.28f)
                cubicTo(cx - rx * 0.12f, cy + ry * 0.16f, cx - rx * 0.42f, cy + ry * 0.20f, cx - rx * 0.46f, cy + ry * 0.36f)
                cubicTo(cx - rx * 0.30f, cy + ry * 0.38f, cx - rx * 0.12f, cy + ry * 0.34f, cx, cy + ry * 0.38f)
                cubicTo(cx + rx * 0.12f, cy + ry * 0.34f, cx + rx * 0.30f, cy + ry * 0.38f, cx + rx * 0.46f, cy + ry * 0.36f)
                cubicTo(cx + rx * 0.42f, cy + ry * 0.20f, cx + rx * 0.12f, cy + ry * 0.16f, cx, cy + ry * 0.28f)
                close()
            }
            drawPath(path, t.hair)
            drawPath(path, t.hairLight.copy(alpha = 0.22f), style = Stroke(rx * 0.03f))
        }
        DowFacialHair.GOATEE -> {
            drawOval(
                color = t.hair,
                topLeft = Offset(cx - rx * 0.24f, cy + ry * 0.64f),
                size = Size(rx * 0.48f, ry * 0.44f),
            )
            drawLine(
                color = t.hair,
                start = Offset(cx - rx * 0.30f, cy + ry * 0.34f),
                end = Offset(cx, cy + ry * 0.30f),
                strokeWidth = ry * 0.07f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = t.hair,
                start = Offset(cx + rx * 0.30f, cy + ry * 0.34f),
                end = Offset(cx, cy + ry * 0.30f),
                strokeWidth = ry * 0.07f,
                cap = StrokeCap.Round,
            )
        }
        DowFacialHair.FULL_BEARD -> {
            val path = Path().apply {
                moveTo(cx - rx * 0.96f, cy + ry * 0.02f)
                cubicTo(cx - rx * 1.02f, cy + ry * 0.78f, cx - rx * 0.58f, cy + ry * 1.15f, cx, cy + ry * 1.15f)
                cubicTo(cx + rx * 0.58f, cy + ry * 1.15f, cx + rx * 1.02f, cy + ry * 0.78f, cx + rx * 0.96f, cy + ry * 0.02f)
                cubicTo(cx + rx * 0.82f, cy + ry * 0.18f, cx + rx * 0.62f, cy + ry * 0.30f, cx + rx * 0.34f, cy + ry * 0.34f)
                cubicTo(cx + rx * 0.14f, cy + ry * 0.36f, cx - rx * 0.14f, cy + ry * 0.36f, cx - rx * 0.34f, cy + ry * 0.34f)
                cubicTo(cx - rx * 0.62f, cy + ry * 0.30f, cx - rx * 0.82f, cy + ry * 0.18f, cx - rx * 0.96f, cy + ry * 0.02f)
                close()
            }
            drawPath(path, t.hair)
            drawPath(
                Path().apply {
                    moveTo(cx - rx * 0.50f, cy + ry * 0.62f)
                    quadraticBezierTo(cx - rx * 0.20f, cy + ry * 0.92f, cx, cy + ry * 0.90f)
                },
                t.hairLight.copy(alpha = 0.26f),
                style = Stroke(rx * 0.07f, cap = StrokeCap.Round),
            )
        }
        DowFacialHair.LONG_BEARD -> {
            val path = Path().apply {
                moveTo(cx - rx * 0.96f, cy + ry * 0.02f)
                cubicTo(cx - rx * 1.06f, cy + ry * 0.76f, cx - rx * 0.78f, cy + ry * 1.22f, cx - rx * 0.16f, cy + ry * 1.36f)
                lineTo(cx, cy + ry * 1.70f)
                lineTo(cx + rx * 0.16f, cy + ry * 1.36f)
                cubicTo(cx + rx * 0.78f, cy + ry * 1.22f, cx + rx * 1.06f, cy + ry * 0.76f, cx + rx * 0.96f, cy + ry * 0.02f)
                cubicTo(cx + rx * 0.82f, cy + ry * 0.18f, cx + rx * 0.62f, cy + ry * 0.30f, cx + rx * 0.34f, cy + ry * 0.34f)
                cubicTo(cx + rx * 0.14f, cy + ry * 0.36f, cx - rx * 0.14f, cy + ry * 0.36f, cx - rx * 0.34f, cy + ry * 0.34f)
                cubicTo(cx - rx * 0.62f, cy + ry * 0.30f, cx - rx * 0.82f, cy + ry * 0.18f, cx - rx * 0.96f, cy + ry * 0.02f)
                close()
            }
            drawPath(path, t.hair)
            drawPath(
                Path().apply {
                    moveTo(cx - rx * 0.38f, cy + ry * 0.72f)
                    quadraticBezierTo(cx - rx * 0.12f, cy + ry * 1.05f, cx, cy + ry * 1.44f)
                },
                t.hairLight.copy(alpha = 0.30f),
                style = Stroke(rx * 0.07f, cap = StrokeCap.Round),
            )
            drawPath(
                Path().apply {
                    moveTo(cx + rx * 0.34f, cy + ry * 0.72f)
                    quadraticBezierTo(cx + rx * 0.14f, cy + ry * 1.0f, cx + rx * 0.06f, cy + ry * 1.32f)
                },
                t.hairLight.copy(alpha = 0.20f),
                style = Stroke(rx * 0.06f, cap = StrokeCap.Round),
            )
        }
        DowFacialHair.MUTTONCHOPS -> {
            drawOval(
                color = t.hair,
                topLeft = Offset(cx - rx * 0.98f, cy - ry * 0.04f),
                size = Size(rx * 0.34f, ry * 0.86f),
            )
            drawOval(
                color = t.hair,
                topLeft = Offset(cx + rx * 0.64f, cy - ry * 0.04f),
                size = Size(rx * 0.34f, ry * 0.86f),
            )
        }
    }
}

private fun DrawScope.drawFeatures(
    t: DowSurvivorArtTraits,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    w: Float,
) {
    val eyeY = cy + ry * 0.02f
    val eyeLX = cx - rx * 0.36f
    val eyeRX = cx + rx * 0.36f
    val dark = DeadOfWinterPalette.PortraitEyeInk
    val mouthInk = DeadOfWinterPalette.PortraitMouthInk.copy(alpha = 0.88f)

    if (t.headwear == DowHeadwear.DOG_EARS) {
        // Canine muzzle and nose for Sparky.
        drawOval(
            color = t.skinLight,
            topLeft = Offset(cx - rx * 0.42f, cy + ry * 0.14f),
            size = Size(rx * 0.84f, ry * 0.58f),
        )
        drawOval(
            color = dark,
            topLeft = Offset(cx - rx * 0.16f, cy + ry * 0.18f),
            size = Size(rx * 0.32f, ry * 0.22f),
        )
        drawPath(
            Path().apply {
                moveTo(cx - rx * 0.24f, cy + ry * 0.52f)
                quadraticBezierTo(cx - rx * 0.10f, cy + ry * 0.64f, cx, cy + ry * 0.52f)
                quadraticBezierTo(cx + rx * 0.10f, cy + ry * 0.64f, cx + rx * 0.24f, cy + ry * 0.52f)
            },
            mouthInk,
            style = Stroke(ry * 0.075f, cap = StrokeCap.Round),
        )
        drawOval(dark, Offset(eyeLX - rx * 0.13f, eyeY - ry * 0.07f), Size(rx * 0.26f, ry * 0.16f))
        drawOval(dark, Offset(eyeRX - rx * 0.13f, eyeY - ry * 0.07f), Size(rx * 0.26f, ry * 0.16f))
        drawCircle(Color.White.copy(alpha = 0.8f), rx * 0.05f, Offset(eyeLX - rx * 0.03f, eyeY - ry * 0.02f))
        drawCircle(Color.White.copy(alpha = 0.8f), rx * 0.05f, Offset(eyeRX - rx * 0.03f, eyeY - ry * 0.02f))
        return
    }

    val hasBeard = t.facialHair == DowFacialHair.FULL_BEARD || t.facialHair == DowFacialHair.LONG_BEARD
    val lipColor = if (hasBeard) t.skinLight.copy(alpha = 0.88f) else mouthInk

    // Eyes (slightly narrower for STOIC/FIERCE).
    val eyeScale = when (t.expression) {
        DowExpression.STOIC, DowExpression.FIERCE -> 0.78f
        DowExpression.WARM -> 1.05f
        else -> 1f
    }
    val eyeW = rx * 0.23f
    val eyeH = ry * 0.12f * eyeScale
    drawOval(dark, Offset(eyeLX - eyeW / 2f, eyeY - eyeH / 2f), Size(eyeW, eyeH))
    drawOval(dark, Offset(eyeRX - eyeW / 2f, eyeY - eyeH / 2f), Size(eyeW, eyeH))
    if (w >= 44f) {
        drawCircle(Color.White.copy(alpha = 0.78f), rx * 0.035f, Offset(eyeLX - rx * 0.03f, eyeY - ry * 0.02f))
        drawCircle(Color.White.copy(alpha = 0.78f), rx * 0.035f, Offset(eyeRX - rx * 0.03f, eyeY - ry * 0.02f))
    }

    // Brows.
    val browY = eyeY - ry * 0.23f
    val browW = ry * 0.075f
    val browColor = t.brow
    when (t.expression) {
        DowExpression.NEUTRAL -> {
            drawLine(browColor, Offset(eyeLX - rx * 0.17f, browY), Offset(eyeLX + rx * 0.13f, browY - ry * 0.015f), browW, StrokeCap.Round)
            drawLine(browColor, Offset(eyeRX - rx * 0.13f, browY - ry * 0.015f), Offset(eyeRX + rx * 0.17f, browY), browW, StrokeCap.Round)
        }
        DowExpression.DETERMINED -> {
            drawLine(browColor, Offset(eyeLX - rx * 0.18f, browY - ry * 0.04f), Offset(eyeLX + rx * 0.14f, browY + ry * 0.05f), browW, StrokeCap.Round)
            drawLine(browColor, Offset(eyeRX - rx * 0.14f, browY + ry * 0.05f), Offset(eyeRX + rx * 0.18f, browY - ry * 0.04f), browW, StrokeCap.Round)
        }
        DowExpression.WRY -> {
            drawLine(browColor, Offset(eyeLX - rx * 0.17f, browY), Offset(eyeLX + rx * 0.13f, browY + ry * 0.01f), browW, StrokeCap.Round)
            drawLine(browColor, Offset(eyeRX - rx * 0.13f, browY - ry * 0.02f), Offset(eyeRX + rx * 0.17f, browY - ry * 0.11f), browW, StrokeCap.Round)
        }
        DowExpression.STOIC -> {
            drawLine(browColor, Offset(eyeLX - rx * 0.17f, browY + ry * 0.01f), Offset(eyeLX + rx * 0.13f, browY + ry * 0.02f), browW, StrokeCap.Round)
            drawLine(browColor, Offset(eyeRX - rx * 0.13f, browY + ry * 0.02f), Offset(eyeRX + rx * 0.17f, browY + ry * 0.01f), browW, StrokeCap.Round)
        }
        DowExpression.WORRIED -> {
            drawLine(browColor, Offset(eyeLX - rx * 0.17f, browY + ry * 0.04f), Offset(eyeLX + rx * 0.14f, browY - ry * 0.05f), browW, StrokeCap.Round)
            drawLine(browColor, Offset(eyeRX - rx * 0.14f, browY - ry * 0.05f), Offset(eyeRX + rx * 0.17f, browY + ry * 0.04f), browW, StrokeCap.Round)
        }
        DowExpression.FIERCE -> {
            drawLine(browColor, Offset(eyeLX - rx * 0.20f, browY - ry * 0.09f), Offset(eyeLX + rx * 0.15f, browY + ry * 0.09f), browW * 1.15f, StrokeCap.Round)
            drawLine(browColor, Offset(eyeRX - rx * 0.15f, browY + ry * 0.09f), Offset(eyeRX + rx * 0.20f, browY - ry * 0.09f), browW * 1.15f, StrokeCap.Round)
        }
        DowExpression.WARM -> {
            drawLine(browColor, Offset(eyeLX - rx * 0.17f, browY + ry * 0.01f), Offset(eyeLX + rx * 0.13f, browY - ry * 0.04f), browW, StrokeCap.Round)
            drawLine(browColor, Offset(eyeRX - rx * 0.13f, browY - ry * 0.04f), Offset(eyeRX + rx * 0.17f, browY + ry * 0.01f), browW, StrokeCap.Round)
        }
    }

    // Nose.
    drawPath(
        Path().apply {
            moveTo(cx + rx * 0.01f, cy + ry * 0.10f)
            quadraticBezierTo(cx - rx * 0.10f, cy + ry * 0.22f, cx - rx * 0.07f, cy + ry * 0.32f)
            quadraticBezierTo(cx - rx * 0.02f, cy + ry * 0.36f, cx + rx * 0.04f, cy + ry * 0.32f)
        },
        t.skinShade.copy(alpha = 0.78f),
        style = Stroke(ry * 0.065f, cap = StrokeCap.Round),
    )
    if (w >= 44f) {
        drawCircle(t.skinShade.copy(alpha = 0.5f), rx * 0.025f, Offset(cx - rx * 0.07f, cy + ry * 0.33f))
        drawCircle(t.skinShade.copy(alpha = 0.5f), rx * 0.025f, Offset(cx + rx * 0.03f, cy + ry * 0.33f))
    }

    // Mouth.
    val my = cy + ry * 0.48f
    when (t.expression) {
        DowExpression.WARM -> {
            drawPath(
                Path().apply {
                    moveTo(cx - rx * 0.21f, my - ry * 0.02f)
                    quadraticBezierTo(cx, my + ry * 0.13f, cx + rx * 0.21f, my - ry * 0.02f)
                },
                lipColor,
                style = Stroke(ry * 0.075f, cap = StrokeCap.Round),
            )
        }
        DowExpression.WORRIED -> {
            drawPath(
                Path().apply {
                    moveTo(cx - rx * 0.17f, my + ry * 0.04f)
                    quadraticBezierTo(cx, my - ry * 0.08f, cx + rx * 0.17f, my + ry * 0.04f)
                },
                lipColor,
                style = Stroke(ry * 0.07f, cap = StrokeCap.Round),
            )
        }
        DowExpression.WRY -> {
            drawPath(
                Path().apply {
                    moveTo(cx - rx * 0.15f, my)
                    quadraticBezierTo(cx + rx * 0.05f, my + ry * 0.10f, cx + rx * 0.22f, my - ry * 0.04f)
                },
                lipColor,
                style = Stroke(ry * 0.075f, cap = StrokeCap.Round),
            )
        }
        DowExpression.FIERCE -> {
            drawOval(lipColor, Offset(cx - rx * 0.17f, my - ry * 0.06f), Size(rx * 0.34f, ry * 0.18f))
            if (!hasBeard) {
                drawLine(
                    DeadOfWinterArtPalette.C_FFF2EDE2.copy(alpha = 0.8f),
                    Offset(cx - rx * 0.10f, my - ry * 0.03f),
                    Offset(cx + rx * 0.10f, my - ry * 0.03f),
                    ry * 0.045f,
                    StrokeCap.Round,
                )
            }
        }
        DowExpression.NEUTRAL, DowExpression.DETERMINED, DowExpression.STOIC -> {
            drawLine(
                lipColor,
                Offset(cx - rx * 0.16f, my),
                Offset(cx + rx * 0.16f, my),
                ry * 0.07f,
                StrokeCap.Round,
            )
        }
    }
}

private fun DrawScope.drawEyewear(
    t: DowSurvivorArtTraits,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
) {
    if (t.eyewear == DowEyewear.NONE) return
    val eyeY = cy + ry * 0.02f
    val eyeLX = cx - rx * 0.36f
    val eyeRX = cx + rx * 0.36f
    val frame = DeadOfWinterArtPalette.C_FF242830
    val gold = DeadOfWinterArtPalette.C_FFE3B24C

    when (t.eyewear) {
        DowEyewear.NONE -> Unit
        DowEyewear.GLASSES -> {
            val r = rx * 0.235f
            drawCircle(Color.White.copy(alpha = 0.16f), r, Offset(eyeLX, eyeY))
            drawCircle(Color.White.copy(alpha = 0.16f), r, Offset(eyeRX, eyeY))
            drawCircle(frame, r, Offset(eyeLX, eyeY), style = Stroke(rx * 0.055f))
            drawCircle(frame, r, Offset(eyeRX, eyeY), style = Stroke(rx * 0.055f))
            drawLine(frame, Offset(eyeLX + r, eyeY), Offset(eyeRX - r, eyeY), rx * 0.05f)
            drawLine(frame, Offset(eyeLX - r, eyeY - ry * 0.02f), Offset(cx - rx * 1.02f, eyeY - ry * 0.05f), rx * 0.045f)
            drawLine(frame, Offset(eyeRX + r, eyeY - ry * 0.02f), Offset(cx + rx * 1.02f, eyeY - ry * 0.05f), rx * 0.045f)
            // Glint on lenses.
            drawLine(Color.White.copy(alpha = 0.55f), Offset(eyeLX - r * 0.4f, eyeY - r * 0.45f), Offset(eyeLX + r * 0.1f, eyeY - r * 0.65f), rx * 0.032f, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.55f), Offset(eyeRX - r * 0.4f, eyeY - r * 0.45f), Offset(eyeRX + r * 0.1f, eyeY - r * 0.65f), rx * 0.032f, StrokeCap.Round)
        }
        DowEyewear.SUNGLASSES -> {
            val lensColor = DeadOfWinterArtPalette.C_FF1B2029
            listOf(eyeLX, eyeRX).forEach { ex ->
                drawRoundRect(
                    color = lensColor,
                    topLeft = Offset(ex - rx * 0.22f, eyeY - ry * 0.15f),
                    size = Size(rx * 0.44f, ry * 0.29f),
                    cornerRadius = CornerRadius(rx * 0.11f, rx * 0.11f),
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(ex - rx * 0.14f, eyeY - ry * 0.10f),
                    size = Size(rx * 0.14f, ry * 0.05f),
                    cornerRadius = CornerRadius(rx * 0.03f, rx * 0.03f),
                )
            }
            drawLine(frame, Offset(eyeLX + rx * 0.22f, eyeY - ry * 0.02f), Offset(eyeRX - rx * 0.22f, eyeY - ry * 0.02f), rx * 0.06f)
            drawLine(frame, Offset(eyeLX - rx * 0.22f, eyeY - ry * 0.03f), Offset(cx - rx * 1.02f, eyeY - ry * 0.07f), rx * 0.05f)
            drawLine(frame, Offset(eyeRX + rx * 0.22f, eyeY - ry * 0.03f), Offset(cx + rx * 1.02f, eyeY - ry * 0.07f), rx * 0.05f)
        }
        DowEyewear.GOGGLES -> {
            drawLine(DeadOfWinterArtPalette.C_FF4A3B32, Offset(cx - rx * 1.04f, eyeY - ry * 0.02f), Offset(cx + rx * 1.04f, eyeY - ry * 0.02f), ry * 0.13f, StrokeCap.Round)
            val r = rx * 0.30f
            listOf(eyeLX, eyeRX).forEach { ex ->
                drawCircle(DeadOfWinterArtPalette.C_FF8CC8E8.copy(alpha = 0.62f), r, Offset(ex, eyeY))
                drawCircle(gold, r, Offset(ex, eyeY), style = Stroke(rx * 0.075f))
                drawLine(Color.White.copy(alpha = 0.6f), Offset(ex - r * 0.35f, eyeY - r * 0.4f), Offset(ex + r * 0.05f, eyeY - r * 0.55f), rx * 0.045f, StrokeCap.Round)
            }
            drawLine(gold, Offset(eyeLX + r, eyeY - ry * 0.02f), Offset(eyeRX - r, eyeY - ry * 0.02f), rx * 0.07f)
        }
        DowEyewear.MONOCLE -> {
            val ex = eyeRX
            val r = rx * 0.27f
            drawCircle(Color.White.copy(alpha = 0.14f), r, Offset(ex, eyeY))
            drawCircle(gold, r, Offset(ex, eyeY), style = Stroke(rx * 0.06f))
            drawLine(Color.White.copy(alpha = 0.55f), Offset(ex - r * 0.35f, eyeY - r * 0.4f), Offset(ex + r * 0.05f, eyeY - r * 0.55f), rx * 0.035f, StrokeCap.Round)
            // Chain.
            drawPath(
                Path().apply {
                    moveTo(ex + r * 0.86f, eyeY + r * 0.52f)
                    quadraticBezierTo(ex + r * 1.25f, eyeY + ry * 0.68f, cx + rx * 0.72f, cy + ry * 0.92f)
                },
                gold,
                style = Stroke(rx * 0.04f, cap = StrokeCap.Round),
            )
            drawCircle(gold, rx * 0.04f, Offset(cx + rx * 0.72f, cy + ry * 0.92f))
        }
        DowEyewear.EYE_PATCH -> {
            drawLine(frame, Offset(cx - rx * 1.02f, eyeY - ry * 0.10f), Offset(cx + rx * 1.02f, eyeY - ry * 0.12f), ry * 0.085f, StrokeCap.Round)
            drawOval(
                color = DeadOfWinterArtPalette.C_FF1F1A17,
                topLeft = Offset(eyeLX - rx * 0.28f, eyeY - ry * 0.20f),
                size = Size(rx * 0.56f, ry * 0.40f),
            )
            drawOval(
                color = Color.White.copy(alpha = 0.14f),
                topLeft = Offset(eyeLX - rx * 0.18f, eyeY - ry * 0.14f),
                size = Size(rx * 0.22f, ry * 0.08f),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Headwear post (hats over hair)
// ---------------------------------------------------------------------------------------------

private fun domePath(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    halfWidth: Float,
    bottomOffset: Float,
    peakOffset: Float,
): Path {
    val ctlOffset = (peakOffset - 0.25f * bottomOffset) / 0.75f
    val bottomY = cy - ry * bottomOffset
    val ctlY = cy - ry * ctlOffset
    return Path().apply {
        moveTo(cx - rx * halfWidth, bottomY)
        cubicTo(cx - rx * halfWidth * 1.08f, ctlY, cx + rx * halfWidth * 1.08f, ctlY, cx + rx * halfWidth, bottomY)
        close()
    }
}

private fun DrawScope.drawHeadwearPost(
    t: DowSurvivorArtTraits,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    w: Float,
    h: Float,
) {
    val main = t.headwearColor
    val trim = t.headwearTrim
    when (t.headwear) {
        DowHeadwear.NONE, DowHeadwear.HOOD, DowHeadwear.DOG_EARS -> Unit
        DowHeadwear.BEANIE -> {
            drawPath(domePath(cx, cy, rx, ry, 1.08f, 0.34f, 1.42f), main)
            drawPath(domePath(cx, cy, rx, ry, 1.08f, 0.34f, 1.42f), t.coatShade.copy(alpha = 0.18f))
            drawRoundRect(
                color = trim,
                topLeft = Offset(cx - rx * 1.12f, cy - ry * 0.60f),
                size = Size(rx * 2.24f, ry * 0.30f),
                cornerRadius = CornerRadius(rx * 0.13f, rx * 0.13f),
            )
            listOf(-0.62f, 0f, 0.62f).forEach { fx ->
                drawLine(
                    color = main.copy(alpha = 0.5f),
                    start = Offset(cx + rx * fx, cy - ry * 0.56f),
                    end = Offset(cx + rx * fx, cy - ry * 0.34f),
                    strokeWidth = rx * 0.045f,
                )
            }
            drawCircle(trim, rx * 0.27f, Offset(cx, cy - ry * 1.60f))
            drawCircle(Color.White.copy(alpha = 0.35f), rx * 0.10f, Offset(cx - rx * 0.07f, cy - ry * 1.66f))
        }
        DowHeadwear.CAP -> {
            drawPath(domePath(cx, cy, rx, ry, 1.06f, 0.30f, 1.24f), main)
            // Visor.
            drawRoundRect(
                color = trim,
                topLeft = Offset(cx - rx * 0.12f, cy - ry * 0.38f),
                size = Size(rx * 1.52f, ry * 0.22f),
                cornerRadius = CornerRadius(rx * 0.11f, rx * 0.11f),
            )
            drawCircle(trim, rx * 0.08f, Offset(cx, cy - ry * 1.26f))
            drawArc(
                color = Color.White.copy(alpha = 0.28f),
                startAngle = 215f,
                sweepAngle = 50f,
                useCenter = false,
                topLeft = Offset(cx - rx * 0.86f, cy - ry * 1.0f),
                size = Size(rx * 1.72f, ry * 1.56f),
                style = Stroke(rx * 0.07f, cap = StrokeCap.Round),
            )
        }
        DowHeadwear.HARD_HAT -> {
            drawPath(domePath(cx, cy, rx, ry, 1.16f, 0.28f, 1.38f), main)
            drawRoundRect(
                color = trim,
                topLeft = Offset(cx - rx * 1.36f, cy - ry * 0.40f),
                size = Size(rx * 2.72f, ry * 0.16f),
                cornerRadius = CornerRadius(rx * 0.08f, rx * 0.08f),
            )
            drawLine(trim, Offset(cx, cy - ry * 0.42f), Offset(cx, cy - ry * 1.32f), rx * 0.08f, StrokeCap.Round)
            drawArc(
                color = Color.White.copy(alpha = 0.32f),
                startAngle = 218f,
                sweepAngle = 46f,
                useCenter = false,
                topLeft = Offset(cx - rx * 0.94f, cy - ry * 1.06f),
                size = Size(rx * 1.88f, ry * 1.72f),
                style = Stroke(rx * 0.08f, cap = StrokeCap.Round),
            )
        }
        DowHeadwear.HELMET -> {
            drawPath(domePath(cx, cy, rx, ry, 1.16f, 0.32f, 1.34f), main)
            drawRoundRect(
                color = trim,
                topLeft = Offset(cx - rx * 1.18f, cy - ry * 0.46f),
                size = Size(rx * 2.36f, ry * 0.15f),
                cornerRadius = CornerRadius(rx * 0.075f, rx * 0.075f),
            )
            drawArc(
                color = trim.copy(alpha = 0.85f),
                startAngle = 196f,
                sweepAngle = 148f,
                useCenter = false,
                topLeft = Offset(cx - rx * 0.88f, cy - ry * 1.20f),
                size = Size(rx * 1.76f, ry * 1.70f),
                style = Stroke(rx * 0.075f, cap = StrokeCap.Round),
            )
            // Chin strap.
            drawPath(
                Path().apply {
                    moveTo(cx - rx * 0.94f, cy - ry * 0.02f)
                    quadraticBezierTo(cx, cy + ry * 1.05f, cx + rx * 0.94f, cy - ry * 0.02f)
                },
                DeadOfWinterArtPalette.C_FF3B2E25.copy(alpha = 0.8f),
                style = Stroke(rx * 0.055f, cap = StrokeCap.Round),
            )
            drawCircle(trim, rx * 0.14f, Offset(cx, cy - ry * 0.98f))
        }
        DowHeadwear.POLICE_CAP -> {
            drawRoundRect(
                color = main,
                topLeft = Offset(cx - rx * 1.04f, cy - ry * 1.54f),
                size = Size(rx * 2.08f, ry * 0.92f),
                cornerRadius = CornerRadius(rx * 0.26f, rx * 0.22f),
            )
            drawRoundRect(
                color = trim,
                topLeft = Offset(cx - rx * 1.08f, cy - ry * 0.72f),
                size = Size(rx * 2.16f, ry * 0.25f),
                cornerRadius = CornerRadius(rx * 0.08f, rx * 0.08f),
            )
            drawRoundRect(
                color = DeadOfWinterArtPalette.C_FF141A24,
                topLeft = Offset(cx - rx * 0.62f, cy - ry * 0.48f),
                size = Size(rx * 1.64f, ry * 0.17f),
                cornerRadius = CornerRadius(rx * 0.08f, rx * 0.08f),
            )
            // Gold cap badge.
            drawStar(DeadOfWinterArtPalette.C_FFE3B24C, Offset(cx, cy - ry * 1.20f), rx * 0.18f, rx * 0.08f)
            drawLine(Color.White.copy(alpha = 0.25f), Offset(cx - rx * 0.72f, cy - ry * 1.38f), Offset(cx + rx * 0.52f, cy - ry * 1.38f), rx * 0.07f, StrokeCap.Round)
        }
        DowHeadwear.USHANKA -> {
            // Ear flaps first.
            drawRoundRect(
                color = trim,
                topLeft = Offset(cx - rx * 1.20f, cy - ry * 0.42f),
                size = Size(rx * 0.38f, ry * 1.00f),
                cornerRadius = CornerRadius(rx * 0.16f, rx * 0.16f),
            )
            drawRoundRect(
                color = trim,
                topLeft = Offset(cx + rx * 0.82f, cy - ry * 0.42f),
                size = Size(rx * 0.38f, ry * 1.00f),
                cornerRadius = CornerRadius(rx * 0.16f, rx * 0.16f),
            )
            drawPath(domePath(cx, cy, rx, ry, 1.10f, 0.32f, 1.28f), main)
            drawRoundRect(
                color = trim,
                topLeft = Offset(cx - rx * 1.18f, cy - ry * 0.62f),
                size = Size(rx * 2.36f, ry * 0.34f),
                cornerRadius = CornerRadius(rx * 0.16f, rx * 0.16f),
            )
            drawCircle(DeadOfWinterArtPalette.C_FFE3B24C, rx * 0.14f, Offset(cx, cy - ry * 1.05f))
        }
        DowHeadwear.WIDE_BRIM -> {
            drawOval(
                color = trim.copy(alpha = 0.75f),
                topLeft = Offset(cx - rx * 1.76f, cy - ry * 0.42f),
                size = Size(rx * 3.52f, ry * 0.34f),
            )
            drawPath(domePath(cx, cy, rx, ry, 0.86f, 0.32f, 1.28f), main)
            drawRoundRect(
                color = trim,
                topLeft = Offset(cx - rx * 0.87f, cy - ry * 0.52f),
                size = Size(rx * 1.74f, ry * 0.17f),
                cornerRadius = CornerRadius(rx * 0.05f, rx * 0.05f),
            )
            drawOval(
                color = main,
                topLeft = Offset(cx - rx * 1.74f, cy - ry * 0.42f),
                size = Size(rx * 3.48f, ry * 0.24f),
            )
            drawArc(
                color = main,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - rx * 0.88f, cy - ry * 0.72f),
                size = Size(rx * 1.76f, ry * 0.68f),
            )
            drawRoundRect(
                color = trim,
                topLeft = Offset(cx - rx * 0.87f, cy - ry * 0.53f),
                size = Size(rx * 1.74f, ry * 0.14f),
                cornerRadius = CornerRadius(rx * 0.05f, rx * 0.05f),
            )
        }
        DowHeadwear.SANTA_HAT -> {
            val hat = Path().apply {
                moveTo(cx - rx * 1.02f, cy - ry * 0.42f)
                cubicTo(cx - rx * 0.94f, cy - ry * 1.28f, cx + rx * 0.34f, cy - ry * 1.74f, cx + rx * 1.20f, cy - ry * 1.48f)
                cubicTo(cx + rx * 0.88f, cy - ry * 1.02f, cx + rx * 0.92f, cy - ry * 0.62f, cx + rx * 1.06f, cy - ry * 0.42f)
                close()
            }
            drawPath(hat, main)
            drawRoundRect(
                color = trim,
                topLeft = Offset(cx - rx * 1.16f, cy - ry * 0.58f),
                size = Size(rx * 2.30f, ry * 0.30f),
                cornerRadius = CornerRadius(rx * 0.15f, rx * 0.15f),
            )
            drawCircle(trim, rx * 0.27f, Offset(cx + rx * 1.22f, cy - ry * 1.50f))
            drawCircle(Color.White.copy(alpha = 0.35f), rx * 0.09f, Offset(cx + rx * 1.16f, cy - ry * 1.56f))
        }
        DowHeadwear.NURSE_CAP -> {
            drawRoundRect(
                color = main,
                topLeft = Offset(cx - rx * 0.76f, cy - ry * 1.62f),
                size = Size(rx * 1.52f, ry * 0.62f),
                cornerRadius = CornerRadius(rx * 0.18f, rx * 0.18f),
            )
            drawRoundRect(
                color = trim.copy(alpha = 0.55f),
                topLeft = Offset(cx - rx * 0.76f, cy - ry * 1.08f),
                size = Size(rx * 1.52f, ry * 0.12f),
                cornerRadius = CornerRadius(rx * 0.04f, rx * 0.04f),
            )
            // Red cross.
            val crossY = cy - ry * 1.33f
            drawLine(trim, Offset(cx, crossY - ry * 0.18f), Offset(cx, crossY + ry * 0.18f), rx * 0.12f, StrokeCap.Round)
            drawLine(trim, Offset(cx - rx * 0.18f, crossY), Offset(cx + rx * 0.18f, crossY), rx * 0.12f, StrokeCap.Round)
        }
        DowHeadwear.BANDANA -> {
            drawPath(domePath(cx, cy, rx, ry, 1.10f, 0.42f, 1.16f), main)
            drawRoundRect(
                color = trim.copy(alpha = 0.55f),
                topLeft = Offset(cx - rx * 1.04f, cy - ry * 0.56f),
                size = Size(rx * 2.08f, ry * 0.12f),
                cornerRadius = CornerRadius(rx * 0.04f, rx * 0.04f),
            )
            // Knot and tails at the right temple.
            drawCircle(main, rx * 0.20f, Offset(cx + rx * 1.12f, cy - ry * 0.28f))
            val tailA = Path().apply {
                moveTo(cx + rx * 1.18f, cy - ry * 0.30f)
                lineTo(cx + rx * 1.52f, cy - ry * 0.52f)
                lineTo(cx + rx * 1.44f, cy - ry * 0.20f)
                close()
            }
            val tailB = Path().apply {
                moveTo(cx + rx * 1.16f, cy - ry * 0.18f)
                lineTo(cx + rx * 1.50f, cy - ry * 0.06f)
                lineTo(cx + rx * 1.26f, cy + ry * 0.14f)
                close()
            }
            drawPath(tailA, main)
            drawPath(tailB, main)
        }
        DowHeadwear.BERET -> {
            drawOval(
                color = main,
                topLeft = Offset(cx - rx * 1.04f, cy - ry * 1.55f),
                size = Size(rx * 2.10f, ry * 0.90f),
            )
            drawRoundRect(
                color = trim.copy(alpha = 0.7f),
                topLeft = Offset(cx - rx * 0.94f, cy - ry * 0.88f),
                size = Size(rx * 1.88f, ry * 0.18f),
                cornerRadius = CornerRadius(rx * 0.09f, rx * 0.09f),
            )
            drawLine(trim, Offset(cx + rx * 0.34f, cy - ry * 1.48f), Offset(cx + rx * 0.42f, cy - ry * 1.72f), rx * 0.07f, StrokeCap.Round)
            drawArc(
                color = Color.White.copy(alpha = 0.26f),
                startAngle = 205f,
                sweepAngle = 60f,
                useCenter = false,
                topLeft = Offset(cx - rx * 0.86f, cy - ry * 1.42f),
                size = Size(rx * 1.72f, ry * 0.66f),
                style = Stroke(rx * 0.07f, cap = StrokeCap.Round),
            )
        }
        DowHeadwear.HEADBAND -> {
            drawRoundRect(
                color = main,
                topLeft = Offset(cx - rx * 1.10f, cy - ry * 0.62f),
                size = Size(rx * 2.20f, ry * 0.28f),
                cornerRadius = CornerRadius(rx * 0.10f, rx * 0.10f),
            )
            drawRoundRect(
                color = trim.copy(alpha = 0.55f),
                topLeft = Offset(cx - rx * 1.08f, cy - ry * 0.51f),
                size = Size(rx * 2.16f, ry * 0.07f),
                cornerRadius = CornerRadius(rx * 0.035f, rx * 0.035f),
            )
            // Tied tails streaming to the right.
            val tailA = Path().apply {
                moveTo(cx + rx * 1.02f, cy - ry * 0.54f)
                lineTo(cx + rx * 1.56f, cy - ry * 0.38f)
                lineTo(cx + rx * 1.42f, cy - ry * 0.16f)
                lineTo(cx + rx * 1.02f, cy - ry * 0.34f)
                close()
            }
            val tailB = Path().apply {
                moveTo(cx + rx * 1.00f, cy - ry * 0.34f)
                lineTo(cx + rx * 1.48f, cy - ry * 0.02f)
                lineTo(cx + rx * 1.26f, cy + ry * 0.16f)
                lineTo(cx + rx * 0.96f, cy - ry * 0.20f)
                close()
            }
            drawPath(tailA, main)
            drawPath(tailB, trim.copy(alpha = 0.85f))
        }
        DowHeadwear.PARTY_HAT -> {
            val tipY = cy - ry * 1.78f
            val baseY = cy - ry * 0.48f
            val cone = Path().apply {
                moveTo(cx - rx * 0.86f, baseY)
                lineTo(cx, tipY)
                lineTo(cx + rx * 0.86f, baseY)
                close()
            }
            drawPath(cone, main)
            // Diagonal stripes clipped to the cone silhouette by approximating bands.
            for (i in 0..2) {
                val t0 = 0.24f + i * 0.24f
                val t1 = t0 + 0.10f
                fun edge(t: Float): Pair<Float, Float> {
                    val y = baseY + (tipY - baseY) * t
                    val half = rx * 0.86f * (1f - t)
                    return y to half
                }
                val (y0, h0) = edge(t0)
                val (y1, h1) = edge(t1)
                drawPath(
                    Path().apply {
                        moveTo(cx - h0, y0)
                        lineTo(cx + h0, y0)
                        lineTo(cx + h1, y1)
                        lineTo(cx - h1, y1)
                        close()
                    },
                    trim.copy(alpha = 0.9f),
                )
            }
            drawCircle(trim, rx * 0.25f, Offset(cx, tipY - ry * 0.04f))
            drawCircle(Color.White.copy(alpha = 0.35f), rx * 0.09f, Offset(cx - rx * 0.06f, tipY - ry * 0.09f))
        }
        DowHeadwear.CHEF_HAT -> {
            drawRoundRect(
                color = trim,
                topLeft = Offset(cx - rx * 0.90f, cy - ry * 1.16f),
                size = Size(rx * 1.80f, ry * 0.56f),
                cornerRadius = CornerRadius(rx * 0.12f, rx * 0.12f),
            )
            drawOval(
                color = main,
                topLeft = Offset(cx - rx * 1.02f, cy - ry * 1.98f),
                size = Size(rx * 2.04f, ry * 1.04f),
            )
            drawCircle(main, rx * 0.40f, Offset(cx - rx * 0.68f, cy - ry * 1.48f))
            drawCircle(main, rx * 0.40f, Offset(cx + rx * 0.68f, cy - ry * 1.48f))
            drawCircle(main, rx * 0.44f, Offset(cx, cy - ry * 1.62f))
            drawLine(t.coatShade.copy(alpha = 0.25f), Offset(cx - rx * 0.72f, cy - ry * 0.84f), Offset(cx + rx * 0.72f, cy - ry * 0.84f), rx * 0.06f)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Role prop badge
// ---------------------------------------------------------------------------------------------

private fun DrawScope.drawPropBadge(t: DowSurvivorArtTraits, w: Float, h: Float) {
    val br = w * 0.135f
    val px = w * 0.74f
    val py = h * 0.70f
    val center = Offset(px, py)
    drawCircle(DeadOfWinterArtPalette.C_FF0C1118.copy(alpha = 0.36f), br * 1.24f, Offset(px + br * 0.08f, py + br * 0.10f))
    drawCircle(t.backdropAccent.copy(alpha = 0.92f), br * 1.14f, center)
    drawCircle(DeadOfWinterPalette.SnowdriftPaper, br, center)
    drawCircle(t.backdropAccent.copy(alpha = 0.45f), br, center, style = Stroke(w * 0.010f))
    drawPropGlyph(t.prop, center, br * 0.72f)
}

private fun DrawScope.drawPropGlyph(prop: DowRoleProp, c: Offset, r: Float) {
    val ink = DeadOfWinterArtPalette.C_FF2B303A
    val accent = DeadOfWinterArtPalette.C_FFB5483F
    val ivory = DeadOfWinterArtPalette.C_FFF2EDE2
    val sw = r * 0.21f

    fun p(x: Float, y: Float) = Offset(c.x + x * r, c.y + y * r)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = ink, width: Float = sw) {
        drawLine(color, p(x1, y1), p(x2, y2), width, cap = StrokeCap.Round)
    }
    fun dot(x: Float, y: Float, radius: Float = 0.16f, color: Color = ink) {
        drawCircle(color, radius * r, p(x, y))
    }
    fun quad(fill: Color, vararg points: Pair<Float, Float>) {
        val path = Path().apply {
            points.forEachIndexed { i, (x, y) ->
                if (i == 0) moveTo(c.x + x * r, c.y + y * r) else lineTo(c.x + x * r, c.y + y * r)
            }
            close()
        }
        drawPath(path, fill)
    }
    fun oval(fill: Color, x: Float, y: Float, halfW: Float, halfH: Float) {
        drawOval(fill, topLeft = p(x - halfW, y - halfH), size = Size(halfW * 2f * r, halfH * 2f * r))
    }

    when (prop) {
        DowRoleProp.BOOK -> {
            quad(ink, -0.82f to -0.55f, -0.06f to -0.42f, -0.06f to 0.56f, -0.82f to 0.44f)
            quad(ink, 0.82f to -0.55f, 0.06f to -0.42f, 0.06f to 0.56f, 0.82f to 0.44f)
            line(-0.62f, -0.30f, -0.24f, -0.24f, ivory, sw * 0.6f)
            line(-0.62f, 0.08f, -0.24f, 0.14f, ivory, sw * 0.6f)
            line(0.24f, -0.24f, 0.62f, -0.30f, ivory, sw * 0.6f)
            line(0.24f, 0.14f, 0.62f, 0.08f, ivory, sw * 0.6f)
        }
        DowRoleProp.PISTOL -> {
            line(-0.80f, -0.18f, 0.62f, -0.18f, ink, sw * 1.45f)
            line(0.18f, -0.12f, 0.38f, 0.62f, ink, sw * 1.55f)
            line(-0.30f, -0.16f, -0.38f, 0.12f, ink, sw * 0.95f)
            line(-0.08f, 0.10f, 0.14f, 0.10f, ink, sw * 0.8f)
        }
        DowRoleProp.WHEAT -> {
            line(0f, 0.78f, 0f, -0.68f, DeadOfWinterArtPalette.C_FFB07A2A, sw * 0.75f)
            listOf(-0.42f to -0.66f, -0.20f to -0.58f, -0.28f to -0.34f, -0.10f to -0.28f, -0.34f to 0.02f).forEach { (fx, fy) ->
                oval(DeadOfWinterArtPalette.C_FFC99A55, fx, fy, 0.17f, 0.26f)
            }
            listOf(0.42f to -0.50f, 0.20f to -0.42f, 0.28f to -0.18f, 0.10f to -0.12f, 0.34f to -0.72f).forEach { (fx, fy) ->
                oval(DeadOfWinterArtPalette.C_FFC99A55, fx, fy, 0.17f, 0.26f)
            }
        }
        DowRoleProp.FLASHLIGHT -> {
            line(-0.72f, 0f, 0.10f, 0f, ink, sw * 1.7f)
            line(0.16f, -0.20f, 0.80f, -0.52f, DeadOfWinterArtPalette.C_FFE3B24C, sw * 0.85f)
            line(0.16f, 0f, 0.90f, 0f, DeadOfWinterArtPalette.C_FFE3B24C, sw * 0.85f)
            line(0.16f, 0.20f, 0.80f, 0.52f, DeadOfWinterArtPalette.C_FFE3B24C, sw * 0.85f)
        }
        DowRoleProp.GAVEL -> {
            line(-0.52f, 0.66f, 0.24f, -0.24f, ink, sw * 1.05f)
            line(0.02f, -0.50f, 0.60f, 0.06f, ink, sw * 2.3f)
            line(-0.80f, 0.70f, -0.34f, 0.70f, ink, sw * 1.15f)
        }
        DowRoleProp.CLIPBOARD -> {
            drawRoundRect(ink, p(-0.58f, -0.68f), Size(1.16f * r, 1.42f * r), CornerRadius(0.12f * r, 0.12f * r))
            drawRoundRect(accent, p(-0.26f, -0.78f), Size(0.52f * r, 0.24f * r), CornerRadius(0.08f * r, 0.08f * r))
            line(-0.34f, -0.24f, 0.34f, -0.24f, ivory, sw * 0.62f)
            line(-0.34f, 0.08f, 0.34f, 0.08f, ivory, sw * 0.62f)
            line(-0.34f, 0.40f, 0.14f, 0.40f, ivory, sw * 0.62f)
        }
        DowRoleProp.HAMMER -> {
            line(-0.56f, 0.70f, 0.18f, -0.32f, ink, sw * 1.25f)
            line(-0.06f, -0.62f, 0.64f, -0.02f, ink, sw * 2.3f)
            line(-0.06f, -0.62f, 0.64f, -0.02f, Color.White.copy(alpha = 0.2f), sw * 0.6f)
        }
        DowRoleProp.STAR -> {
            drawStar(ink, c, r * 0.92f, r * 0.42f)
            drawStar(DeadOfWinterArtPalette.C_FFE3B24C, c, r * 0.58f, r * 0.26f)
        }
        DowRoleProp.BRIEFCASE -> {
            drawRoundRect(ink, p(-0.76f, -0.36f), Size(1.52f * r, 1.04f * r), CornerRadius(0.14f * r, 0.14f * r))
            line(-0.30f, -0.36f, -0.30f, -0.62f, ink, sw * 0.85f)
            line(-0.30f, -0.62f, 0.30f, -0.62f, ink, sw * 0.85f)
            line(0.30f, -0.62f, 0.30f, -0.36f, ink, sw * 0.85f)
            line(-0.76f, 0.06f, 0.76f, 0.06f, Color.White.copy(alpha = 0.35f), sw * 0.55f)
            dot(0f, 0.10f, 0.13f, DeadOfWinterArtPalette.C_FFE3B24C)
        }
        DowRoleProp.HEART -> {
            dot(-0.23f, -0.16f, 0.30f, accent)
            dot(0.23f, -0.16f, 0.30f, accent)
            quad(accent, -0.49f to -0.02f, 0.49f to -0.02f, 0f to 0.68f)
        }
        DowRoleProp.PILL -> {
            line(-0.56f, 0.50f, 0.56f, -0.50f, ink, r * 0.62f)
            line(-0.56f, 0.50f, 0.0f, 0f, accent, r * 0.42f)
            line(-0.12f, -0.12f, 0.12f, 0.12f, ivory, sw * 0.55f)
            line(-0.56f, 0.50f, 0.56f, -0.50f, accent, sw * 0.42f)
            line(-0.28f, 0.26f, 0.28f, -0.26f, ivory, sw * 0.55f)
        }
        DowRoleProp.MOP -> {
            line(0.04f, -0.82f, 0.22f, 0.34f, ink, sw * 0.95f)
            line(0.22f, 0.32f, -0.36f, 0.76f, ink, sw * 0.85f)
            line(0.22f, 0.32f, 0.16f, 0.82f, ink, sw * 0.85f)
            line(0.22f, 0.32f, 0.66f, 0.72f, ink, sw * 0.85f)
            line(0.22f, 0.32f, -0.06f, 0.84f, DeadOfWinterArtPalette.C_FFD1A23B, sw * 0.7f)
        }
        DowRoleProp.MEGAPHONE -> {
            quad(ink, -0.66f to -0.24f, 0.52f to -0.70f, 0.52f to 0.70f, -0.66f to 0.24f)
            line(-0.28f, 0.22f, -0.40f, 0.72f, ink, sw * 1.1f)
            line(0.72f, -0.46f, 0.88f, -0.30f, accent, sw * 0.85f)
            line(0.76f, -0.12f, 0.92f, -0.08f, accent, sw * 0.85f)
            line(0.72f, 0.24f, 0.88f, 0.30f, accent, sw * 0.85f)
        }
        DowRoleProp.WHISTLE -> {
            dot(-0.28f, 0.10f, 0.40f, ink)
            line(0.04f, -0.06f, 0.74f, -0.42f, ink, r * 0.34f)
            dot(-0.28f, 0.10f, 0.13f, ivory)
            line(0.18f, -0.74f, 0.30f, -0.42f, ink, sw * 0.75f)
        }
        DowRoleProp.BADGE -> {
            quad(ink, -0.58f to -0.66f, 0.58f to -0.66f, 0.58f to 0.12f, 0f to 0.80f, -0.58f to 0.12f)
            drawStar(DeadOfWinterArtPalette.C_FFE3B24C, p(0f, -0.06f), r * 0.34f, r * 0.16f)
        }
        DowRoleProp.KNIFE -> {
            quad(ink, -0.72f to 0.46f, 0.56f to -0.72f, 0.40f to -0.22f, -0.46f to 0.76f)
            line(-0.46f, 0.76f, -0.76f, 0.56f, accent, sw * 1.3f)
            line(-0.30f, 0.52f, 0.16f, -0.22f, ivory, sw * 0.55f)
        }
        DowRoleProp.FLOWER -> {
            val petal = DeadOfWinterArtPalette.C_FFC95B7A
            line(0f, 0.15f, 0.05f, 0.82f, DeadOfWinterArtPalette.C_FF4E7E48, sw * 0.7f)
            oval(DeadOfWinterArtPalette.C_FF4E7E48, 0.28f, 0.52f, 0.22f, 0.10f)
            listOf(
                -0.30f to -0.12f, 0.30f to -0.12f, -0.20f to -0.40f,
                0.20f to -0.40f, 0.0f to -0.50f, 0.0f to 0.10f,
            ).forEach { (fx, fy) -> dot(fx, fy, 0.22f, petal) }
            dot(0f, -0.18f, 0.17f, DeadOfWinterArtPalette.C_FFE3B24C)
        }
        DowRoleProp.CALCULATOR -> {
            drawRoundRect(ink, p(-0.52f, -0.72f), Size(1.04f * r, 1.44f * r), CornerRadius(0.12f * r, 0.12f * r))
            drawRoundRect(accent.copy(alpha = 0.7f), p(-0.36f, -0.56f), Size(0.72f * r, 0.28f * r), CornerRadius(0.05f * r, 0.05f * r))
            listOf(-0.30f, 0.0f, 0.30f).forEach { fx ->
                listOf(0.04f, 0.34f).forEach { fy ->
                    dot(fx, fy, 0.09f, ivory)
                }
            }
        }
        DowRoleProp.APPLE -> {
            dot(0.02f, 0.16f, 0.52f, accent)
            line(-0.02f, -0.32f, 0.08f, -0.72f, DeadOfWinterArtPalette.C_FF5A3420, sw * 0.65f)
            oval(DeadOfWinterArtPalette.C_FF4E7E48, 0.30f, -0.52f, 0.22f, 0.11f)
            oval(Color.White.copy(alpha = 0.35f), -0.20f, -0.02f, 0.10f, 0.18f)
        }
        DowRoleProp.FLASK -> {
            quad(ink, -0.22f to -0.74f, 0.22f to -0.74f, 0.22f to -0.22f, 0.72f to 0.64f, -0.72f to 0.64f, -0.22f to -0.22f)
            line(-0.20f, -0.46f, 0.20f, -0.46f, ivory, sw * 0.65f)
            quad(accent, -0.42f to 0.20f, 0.42f to 0.20f, 0.56f to 0.52f, -0.56f to 0.52f)
            dot(-0.16f, 0.02f, 0.09f, accent)
            dot(0.14f, -0.12f, 0.07f, accent)
        }
        DowRoleProp.MUSIC_NOTE -> {
            dot(-0.36f, 0.52f, 0.23f, accent)
            dot(0.42f, 0.34f, 0.23f, accent)
            line(-0.18f, 0.48f, -0.18f, -0.62f, ink, sw * 0.72f)
            line(0.60f, 0.30f, 0.60f, -0.72f, ink, sw * 0.72f)
            line(-0.18f, -0.62f, 0.60f, -0.72f, ink, sw * 1.15f)
        }
        DowRoleProp.MASK -> {
            oval(ink, -0.42f, -0.06f, 0.44f, 0.34f)
            oval(ink, 0.42f, -0.06f, 0.44f, 0.34f)
            drawRect(ink, p(-0.16f, -0.24f), Size(0.32f * r, 0.32f * r))
            dot(-0.42f, -0.06f, 0.14f, ivory)
            dot(0.42f, -0.06f, 0.14f, ivory)
        }
        DowRoleProp.CROSS -> {
            line(0f, -0.82f, 0f, 0.82f, ink, sw * 1.55f)
            line(-0.50f, -0.22f, 0.50f, -0.22f, ink, sw * 1.55f)
        }
        DowRoleProp.STOPWATCH -> {
            drawCircle(ink, r * 0.54f, p(0f, 0.10f), style = Stroke(sw * 1.15f))
            line(0f, -0.44f, 0f, -0.68f, ink, sw * 1.0f)
            line(-0.18f, -0.56f, 0.18f, -0.56f, ink, sw * 0.85f)
            line(0.38f, -0.34f, 0.52f, -0.48f, ink, sw * 0.85f)
            line(0f, 0.10f, 0.24f, -0.22f, accent, sw * 0.85f)
            dot(0f, 0.10f, 0.10f, ink)
        }
        DowRoleProp.PAINTBRUSH -> {
            line(-0.68f, 0.68f, 0.18f, -0.20f, ink, sw * 1.05f)
            line(0.18f, -0.20f, 0.38f, -0.40f, accent, sw * 1.55f)
            quad(ink, 0.38f to -0.40f, 0.82f to -0.78f, 0.64f to -0.14f)
            dot(-0.48f, -0.34f, 0.16f, DeadOfWinterArtPalette.C_FF3F7E8C)
            dot(-0.72f, -0.06f, 0.11f, DeadOfWinterArtPalette.C_FFD1A23B)
        }
        DowRoleProp.BELL -> {
            val gold = DeadOfWinterArtPalette.C_FFD1A23B
            val path = Path().apply {
                moveTo(c.x - 0.62f * r, c.y + 0.42f * r)
                cubicTo(c.x - 0.54f * r, c.y + 0.08f * r, c.x - 0.40f * r, c.y - 0.44f * r, c.x - 0.30f * r, c.y - 0.60f * r)
                lineTo(c.x, c.y - 0.76f * r)
                lineTo(c.x + 0.30f * r, c.y - 0.60f * r)
                cubicTo(c.x + 0.40f * r, c.y - 0.44f * r, c.x + 0.54f * r, c.y + 0.08f * r, c.x + 0.62f * r, c.y + 0.42f * r)
                close()
            }
            drawPath(path, gold)
            line(-0.62f, 0.42f, 0.62f, 0.42f, ink, sw * 0.8f)
            dot(0f, 0.58f, 0.16f, ink)
            drawCircle(ink, r * 0.12f, p(0f, -0.78f), style = Stroke(sw * 0.7f))
        }
        DowRoleProp.AXE -> {
            line(-0.56f, 0.76f, 0.36f, -0.66f, ink, sw * 1.1f)
            quad(ink, 0.16f to -0.68f, 0.78f to -0.38f, 0.56f to 0.10f, 0.02f to -0.26f)
            line(0.22f, -0.62f, 0.68f, -0.38f, Color.White.copy(alpha = 0.35f), sw * 0.55f)
        }
        DowRoleProp.STETHOSCOPE -> {
            val tube = Path().apply {
                moveTo(c.x - 0.46f * r, c.y - 0.66f * r)
                cubicTo(c.x - 0.78f * r, c.y + 0.06f * r, c.x - 0.38f * r, c.y + 0.56f * r, c.x, c.y + 0.56f * r)
                cubicTo(c.x + 0.38f * r, c.y + 0.56f * r, c.x + 0.78f * r, c.y + 0.06f * r, c.x + 0.46f * r, c.y - 0.66f * r)
            }
            drawPath(tube, ink, style = Stroke(sw * 1.05f, cap = StrokeCap.Round))
            dot(-0.46f, -0.66f, 0.14f, ink)
            dot(0.46f, -0.66f, 0.14f, ink)
            drawCircle(ink, r * 0.26f, p(0f, 0.72f), style = Stroke(sw * 0.95f))
            dot(0f, 0.72f, 0.10f, accent)
        }
        DowRoleProp.PARTY -> {
            val balloon = DeadOfWinterArtPalette.C_FFC95B7A
            oval(balloon, 0f, -0.20f, 0.46f, 0.56f)
            quad(balloon, -0.10f to 0.34f, 0.10f to 0.34f, 0f to 0.48f)
            val string = Path().apply {
                moveTo(c.x, c.y + 0.46f * r)
                quadraticBezierTo(c.x + 0.18f * r, c.y + 0.66f * r, c.x + 0.02f * r, c.y + 0.88f * r)
            }
            drawPath(string, ink, style = Stroke(sw * 0.55f, cap = StrokeCap.Round))
            oval(Color.White.copy(alpha = 0.38f), -0.16f, -0.40f, 0.10f, 0.18f)
        }
        DowRoleProp.COMPASS -> {
            drawCircle(ink, r * 0.64f, p(0f, 0f), style = Stroke(sw * 1.05f))
            quad(accent, 0f to -0.54f, 0.20f to 0f, -0.20f to 0f)
            quad(ink, 0f to 0.54f, 0.20f to 0f, -0.20f to 0f)
            dot(0f, 0f, 0.09f, ivory)
        }
        DowRoleProp.ROPE -> {
            drawOval(ink, p(-0.66f, -0.40f), Size(1.32f * r, 0.82f * r), style = Stroke(sw * 0.9f))
            val tail = Path().apply {
                moveTo(c.x - 0.56f * r, c.y + 0.12f * r)
                quadraticBezierTo(c.x - 0.50f * r, c.y + 0.66f * r, c.x - 0.04f * r, c.y + 0.70f * r)
                lineTo(c.x + 0.44f * r, c.y + 0.62f * r)
            }
            drawPath(tail, ink, style = Stroke(sw * 0.85f, cap = StrokeCap.Round))
            line(-0.30f, -0.14f, -0.10f, -0.28f, accent, sw * 0.55f)
            line(0.06f, 0.02f, 0.28f, -0.12f, accent, sw * 0.55f)
            line(0.28f, 0.16f, 0.46f, 0.02f, accent, sw * 0.55f)
        }
        DowRoleProp.CUP -> {
            drawRoundRect(ink, p(-0.50f, -0.34f), Size(0.88f * r, 1.02f * r), CornerRadius(0.14f * r, 0.14f * r))
            drawArc(ink, startAngle = -70f, sweepAngle = 140f, useCenter = false, topLeft = p(0.24f, -0.10f), size = Size(0.56f * r, 0.62f * r), style = Stroke(sw * 0.85f, cap = StrokeCap.Round))
            line(-0.26f, -0.56f, -0.28f, -0.74f, Color.White.copy(alpha = 0.5f), sw * 0.6f)
            line(0.02f, -0.56f, 0.04f, -0.78f, Color.White.copy(alpha = 0.5f), sw * 0.6f)
            line(-0.34f, 0.10f, 0.22f, 0.10f, Color.White.copy(alpha = 0.35f), sw * 0.55f)
        }
        DowRoleProp.ENVELOPE -> {
            drawRoundRect(ink, p(-0.80f, -0.50f), Size(1.60f * r, 1.00f * r), CornerRadius(0.08f * r, 0.08f * r))
            line(-0.80f, -0.50f, 0f, 0.04f, ivory, sw * 0.65f)
            line(0f, 0.04f, 0.80f, -0.50f, ivory, sw * 0.65f)
            line(-0.76f, 0.44f, -0.22f, -0.02f, ivory.copy(alpha = 0.55f), sw * 0.5f)
            line(0.76f, 0.44f, 0.22f, -0.02f, ivory.copy(alpha = 0.55f), sw * 0.5f)
        }
        DowRoleProp.MAGNIFIER -> {
            drawCircle(ink, r * 0.42f, p(-0.18f, -0.20f), style = Stroke(sw * 1.2f))
            drawCircle(DeadOfWinterArtPalette.C_FF8CC8E8.copy(alpha = 0.45f), r * 0.32f, p(-0.18f, -0.20f))
            line(0.14f, 0.16f, 0.68f, 0.68f, ink, sw * 1.55f)
            line(-0.34f, -0.34f, -0.18f, -0.46f, ivory, sw * 0.6f)
        }
        DowRoleProp.SYRINGE -> {
            line(-0.46f, 0.46f, 0.42f, -0.42f, ink, sw * 1.55f)
            line(0.42f, -0.42f, 0.74f, -0.74f, ink, sw * 0.75f)
            line(0.24f, -0.54f, 0.46f, -0.32f, ink, sw * 0.95f)
            line(-0.46f, 0.46f, -0.78f, 0.78f, ink, sw * 0.55f)
            line(-0.18f, 0.06f, 0.06f, -0.18f, accent, sw * 0.6f)
            line(-0.34f, 0.22f, -0.10f, -0.02f, accent, sw * 0.6f)
        }
        DowRoleProp.RIFLE -> {
            line(-0.82f, 0.46f, 0.80f, -0.54f, ink, sw * 1.05f)
            line(-0.82f, 0.46f, -0.52f, 0.76f, ink, sw * 1.9f)
            line(-0.12f, 0.06f, -0.24f, 0.36f, ink, sw * 1.1f)
            line(0.18f, -0.12f, 0.42f, -0.30f, accent, sw * 0.75f)
            line(-0.42f, 0.20f, 0.30f, -0.24f, Color.White.copy(alpha = 0.28f), sw * 0.45f)
        }
        DowRoleProp.DYNAMITE -> {
            line(-0.22f, 0.62f, 0.16f, -0.48f, accent, r * 0.52f)
            line(-0.36f, 0.30f, 0.00f, 0.46f, ink, sw * 0.75f)
            line(-0.16f, -0.20f, 0.20f, -0.04f, ink, sw * 0.75f)
            val fuse = Path().apply {
                moveTo(c.x + 0.18f * r, c.y - 0.52f * r)
                quadraticBezierTo(c.x + 0.40f * r, c.y - 0.82f * r, c.x + 0.58f * r, c.y - 0.68f * r)
            }
            drawPath(fuse, ink, style = Stroke(sw * 0.55f, cap = StrokeCap.Round))
            drawStar(DeadOfWinterArtPalette.C_FFE3B24C, p(0.60f, -0.70f), r * 0.20f, r * 0.08f)
        }
        DowRoleProp.LADLE -> {
            line(-0.72f, 0.70f, 0.22f, -0.30f, ink, sw * 1.05f)
            drawCircle(ink, r * 0.40f, p(0.42f, -0.16f))
            drawCircle(ivory.copy(alpha = 0.85f), r * 0.24f, p(0.42f, -0.16f))
            drawCircle(DeadOfWinterArtPalette.C_FFD1A23B, r * 0.16f, p(0.44f, -0.14f))
        }
        DowRoleProp.SHIELD -> {
            quad(ink, -0.60f to -0.66f, 0.60f to -0.66f, 0.60f to 0.10f, 0f to 0.80f, -0.60f to 0.10f)
            quad(DeadOfWinterArtPalette.C_FFE3B24C, -0.34f to -0.40f, 0.34f to -0.40f, 0.34f to 0.02f, 0f to 0.42f, -0.34f to 0.02f)
            line(0f, -0.40f, 0f, 0.42f, ink, sw * 0.55f)
        }
        DowRoleProp.WRENCH -> {
            line(-0.56f, 0.60f, 0.30f, -0.30f, ink, sw * 1.9f)
            drawCircle(ink, r * 0.30f, p(0.40f, -0.40f), style = Stroke(sw * 1.35f))
            dot(-0.62f, 0.66f, 0.21f, ink)
            line(0.42f, -0.58f, 0.60f, -0.60f, ivory, sw * 0.9f)
        }
        DowRoleProp.PEN -> {
            line(-0.66f, 0.66f, 0.34f, -0.34f, ink, sw * 1.25f)
            quad(accent, 0.34f to -0.34f, 0.82f to -0.82f, 0.56f to -0.22f)
            line(-0.66f, 0.66f, -0.40f, 0.40f, ink, sw * 0.8f)
            line(-0.46f, 0.46f, 0.10f, -0.10f, Color.White.copy(alpha = 0.35f), sw * 0.45f)
        }
        DowRoleProp.GUITAR -> {
            val body = DeadOfWinterArtPalette.C_FFB47C2C
            drawCircle(body, r * 0.42f, p(-0.18f, 0.36f))
            drawCircle(body, r * 0.34f, p(0.02f, -0.04f))
            line(0.14f, -0.14f, 0.68f, -0.66f, ink, sw * 1.15f)
            line(0.60f, -0.78f, 0.80f, -0.56f, ink, sw * 1.4f)
            dot(-0.14f, 0.30f, 0.15f, ink)
            dot(-0.14f, 0.30f, 0.07f, ivory)
            line(-0.30f, 0.20f, 0.28f, -0.32f, ivory.copy(alpha = 0.6f), sw * 0.35f)
        }
        DowRoleProp.WING -> {
            quad(ink, -0.82f to 0.40f, 0.20f to -0.58f, 0.82f to -0.68f, 0.40f to -0.10f, 0.62f to 0.14f, 0.10f to -0.02f, 0.26f to 0.40f, -0.20f to 0.12f, -0.42f to 0.46f)
            line(-0.48f, 0.12f, 0.22f, -0.34f, ivory.copy(alpha = 0.55f), sw * 0.5f)
            line(-0.20f, 0.20f, 0.38f, -0.22f, ivory.copy(alpha = 0.45f), sw * 0.45f)
            drawStar(DeadOfWinterArtPalette.C_FFE3B24C, p(0.48f, -0.32f), r * 0.22f, r * 0.09f)
        }
        DowRoleProp.BONE -> {
            line(-0.48f, -0.28f, 0.48f, 0.28f, ink, r * 0.40f)
            dot(-0.54f, -0.44f, 0.22f, ink)
            dot(-0.44f, -0.26f, 0.22f, ink)
            dot(0.54f, 0.44f, 0.22f, ink)
            dot(0.44f, 0.26f, 0.22f, ink)
            line(-0.24f, -0.16f, 0.18f, 0.10f, Color.White.copy(alpha = 0.3f), sw * 0.5f)
        }
        DowRoleProp.CRYSTAL_BALL -> {
            val glass = DeadOfWinterArtPalette.C_FF7CC9D9
            drawCircle(glass, r * 0.52f, p(0f, -0.08f))
            drawCircle(Color.White.copy(alpha = 0.4f), r * 0.16f, p(-0.20f, -0.30f))
            quad(ink, -0.26f to 0.38f, 0.26f to 0.38f, 0.46f to 0.72f, -0.46f to 0.72f)
            line(-0.34f, 0.40f, 0.34f, 0.40f, ink, sw * 0.85f)
            drawStar(DeadOfWinterArtPalette.C_FFE3B24C, p(0.40f, -0.58f), r * 0.20f, r * 0.08f)
            drawStar(DeadOfWinterArtPalette.C_FFE3B24C, p(-0.52f, -0.48f), r * 0.13f, r * 0.05f)
        }
        DowRoleProp.MIC -> {
            drawCircle(ink, r * 0.32f, p(0f, -0.36f))
            line(0f, -0.06f, 0f, 0.74f, ink, sw * 1.45f)
            line(-0.26f, 0.26f, 0.26f, 0.26f, accent, sw * 0.8f)
            line(-0.16f, -0.48f, 0.16f, -0.48f, ivory.copy(alpha = 0.5f), sw * 0.45f)
            line(-0.18f, -0.32f, 0.18f, -0.32f, ivory.copy(alpha = 0.5f), sw * 0.45f)
        }
    }
}

private fun DrawScope.drawStar(color: Color, center: Offset, outer: Float, inner: Float, points: Int = 5) {
    val path = Path()
    val step = Math.PI.toFloat() / points
    var angle = -Math.PI.toFloat() / 2f
    for (i in 0 until points * 2) {
        val radius = if (i % 2 == 0) outer else inner
        val x = center.x + cos(angle.toDouble()).toFloat() * radius
        val y = center.y + sin(angle.toDouble()).toFloat() * radius
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        angle += step
    }
    path.close()
    drawPath(path, color)
}

// ---------------------------------------------------------------------------------------------
// Public portrait components
// ---------------------------------------------------------------------------------------------

/**
 * Portrait medallion used on the board, the Colony roster, and the footer Survivors tab.
 * Combines the illustrated winter portrait with the heraldic initials plate and optional
 * influence badge.
 */
@Composable
fun DowSurvivorPortraitMedallion(
    cardId: String,
    displayName: String,
    playerColorIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    selected: Boolean = false,
    influence: Int? = null,
) {
    val standeeColor = DeadOfWinterPalette.standeeColor(playerColorIndex)

    Box(
        modifier = modifier
            .size(size)
            .testTag("dow_survivor_portrait_$cardId"),
        contentAlignment = Alignment.Center,
    ) {
        DowSurvivorIllustratedPortrait(
            cardId = cardId,
            displayName = displayName,
            standeeColor = standeeColor,
            size = size,
            selected = selected,
        )

        if (influence != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
                    .size((size * 0.38f).coerceAtLeast(15.dp)),
                shape = CircleShape,
                color = DeadOfWinterPalette.SurvivorHeaderSlate,
                border = BorderStroke(1.dp, BurnishedGoldBright),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = influence.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (size.value * 0.21f).coerceIn(7f, 11f).sp,
                            fontWeight = FontWeight.Black,
                        ),
                        color = DeadOfWinterPalette.SnowdriftPaper,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Circular portrait used by compact standee chips where a Dp-sized avatar is needed at runtime.
 */
@Composable
fun DowSurvivorPortraitDisc(
    cardId: String,
    displayName: String,
    playerColorIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    selected: Boolean = false,
) {
    val standeeColor = DeadOfWinterPalette.standeeColor(playerColorIndex)
    Box(
        modifier = modifier
            .size(size)
            .testTag("dow_survivor_portrait_disc_$cardId"),
        contentAlignment = Alignment.Center,
    ) {
        DowSurvivorIllustratedPortrait(
            cardId = cardId,
            displayName = displayName,
            standeeColor = standeeColor,
            size = size,
            selected = selected,
        )
    }
}
