package com.example.games.deadofwinter.ui.components

import com.example.core.theme.DeadOfWinterArtPalette

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.example.R
import com.example.core.ui.AsyncDrawableImage
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Tabletop punchboard artwork for Dead of Winter's on-map hazard tokens.
 *
 * Every token is drawn as a thick, round printed punchboard disc: a soft cast shadow, a beveled
 * glossy rim, a full-bleed painted face, inner rim shading and a lacquer highlight. The three
 * zombie tokens are weathered portrait illustrations (long-haired gaunt walker, short-haired
 * snarling biter, frostbitten bald victim) on muted maroon/plum printed backgrounds. The
 * barricade token depicts three pale weathered demo planks strapped with navy metal bands.
 *
 * All geometry is authored in a normalized 0..1 square and scaled by the canvas's minimum
 * dimension, so tokens stay crisp at map scale (10dp-20dp) and show richer painted detail at 64dp.
 */
enum class DowZombieArtVariant { FROZEN_STALKER, RAVENOUS_BITER, HOLLOW_RUNNER }

/**
 * Deterministically picks a zombie artwork variant for a map slot.
 *
 * Stable for a given (sessionSeed, locationId, slotIndex). The slot index is added linearly so
 * consecutive zombie slots at a location always cycle through all three artworks, while the
 * seed + location hash shifts the starting variant per location and per session.
 */
fun zombieArtVariantFor(sessionSeed: Int, locationId: String, slotIndex: Int): DowZombieArtVariant {
    // FNV-1a over the seed and location id, then a cheap integer avalanche mix.
    var hash = 0x811C9DC5.toInt()
    val key = "$sessionSeed|$locationId"
    for (ch in key) {
        hash = (hash xor ch.code) * 16777619
    }
    hash = hash xor (hash ushr 16)
    hash *= 0x7FEB352D
    hash = hash xor (hash ushr 15)
    // Adding the slot index keeps slots at one location cycling through all artworks.
    val index = Math.floorMod(hash + slotIndex, DowZombieArtVariant.entries.size)
    return DowZombieArtVariant.entries[index]
}

@Composable
fun DowZombieTokenArt(
    variant: DowZombieArtVariant,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    val description = when (variant) {
        DowZombieArtVariant.FROZEN_STALKER -> "Frozen Stalker zombie token"
        DowZombieArtVariant.RAVENOUS_BITER -> "Ravenous Biter zombie token"
        DowZombieArtVariant.HOLLOW_RUNNER -> "Hollow Runner zombie token"
    }
    val res = when (variant) {
        DowZombieArtVariant.FROZEN_STALKER -> R.drawable.img_dow_token_zombie_frozen_stalker
        DowZombieArtVariant.RAVENOUS_BITER -> R.drawable.img_dow_token_zombie_ravenous_biter
        DowZombieArtVariant.HOLLOW_RUNNER -> R.drawable.img_dow_token_zombie_hollow_runner
    }
    AsyncDrawableImage(
        resId = res,
        contentDescription = description,
        contentScale = ContentScale.Crop,
        placeholderColor = Color.Transparent,
        targetWidthDp = size,
        targetHeightDp = size,
        modifier = modifier
            .size(size)
            .clip(CircleShape),
    )
}

@Composable
fun DowBarricadeTokenArt(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    AsyncDrawableImage(
        resId = R.drawable.img_dow_token_barricade,
        contentDescription = "Barricade token",
        contentScale = ContentScale.Crop,
        placeholderColor = Color.Transparent,
        targetWidthDp = size,
        targetHeightDp = size,
        modifier = modifier
            .size(size)
            .clip(CircleShape),
    )
}

// ---------------------------------------------------------------------------------------------
// Normalized drawing surface (0..1 design square mapped onto the canvas, preserving aspect ratio)
// ---------------------------------------------------------------------------------------------

private class TokenCanvas(private val ds: DrawScope) {
    val unit: Float = ds.size.minDimension
    private val originX = ds.size.width * 0.5f
    private val originY = ds.size.height * 0.5f

    fun x(v: Float) = originX + (v - 0.5f) * unit
    fun y(v: Float) = originY + (v - 0.5f) * unit
    fun len(v: Float) = v * unit
    fun pt(px: Float, py: Float) = Offset(x(px), y(py))

    fun circle(px: Float, py: Float, r: Float, color: Color, alpha: Float = 1f) {
        ds.drawCircle(color, radius = len(r), center = pt(px, py), alpha = alpha)
    }

    fun circleBrush(px: Float, py: Float, r: Float, brush: Brush) {
        ds.drawCircle(brush, radius = len(r), center = pt(px, py))
    }

    fun ring(px: Float, py: Float, r: Float, width: Float, color: Color, alpha: Float = 1f) {
        ds.drawCircle(color, radius = len(r), center = pt(px, py), alpha = alpha, style = Stroke(width = len(width)))
    }

    fun oval(px: Float, py: Float, rx: Float, ry: Float, color: Color, alpha: Float = 1f) {
        ds.drawOval(
            color = color,
            topLeft = pt(px - rx, py - ry),
            size = Size(len(rx * 2f), len(ry * 2f)),
            alpha = alpha,
        )
    }

    fun arc(
        px: Float,
        py: Float,
        r: Float,
        start: Float,
        sweep: Float,
        color: Color,
        width: Float,
        alpha: Float = 1f,
        cap: StrokeCap = StrokeCap.Round,
    ) {
        ds.drawArc(
            color = color,
            startAngle = start,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = pt(px - r, py - r),
            size = Size(len(r * 2f), len(r * 2f)),
            alpha = alpha,
            style = Stroke(width = len(width), cap = cap),
        )
    }

    fun line(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        color: Color,
        width: Float,
        alpha: Float = 1f,
        cap: StrokeCap = StrokeCap.Round,
    ) {
        ds.drawLine(color, pt(x1, y1), pt(x2, y2), strokeWidth = len(width), cap = cap, alpha = alpha)
    }

    fun roundRect(
        px: Float,
        py: Float,
        w: Float,
        h: Float,
        rx: Float,
        ry: Float = rx,
        color: Color,
        alpha: Float = 1f,
    ) {
        ds.drawRoundRect(
            color = color,
            topLeft = pt(px, py),
            size = Size(len(w), len(h)),
            cornerRadius = CornerRadius(len(rx), len(ry)),
            alpha = alpha,
        )
    }

    fun polygon(coords: List<Float>, color: Color, alpha: Float = 1f) {
        val p = Path()
        var i = 0
        while (i + 1 < coords.size) {
            if (i == 0) p.moveTo(x(coords[i]), y(coords[i + 1])) else p.lineTo(x(coords[i]), y(coords[i + 1]))
            i += 2
        }
        p.close()
        ds.drawPath(p, color, alpha = alpha)
    }

    fun fill(color: Color, alpha: Float = 1f, build: PathBuilder.() -> Unit) {
        val pb = PathBuilder(this)
        pb.build()
        ds.drawPath(pb.path, color, alpha = alpha)
    }

    fun outline(
        color: Color,
        width: Float,
        alpha: Float = 1f,
        cap: StrokeCap = StrokeCap.Round,
        build: PathBuilder.() -> Unit,
    ) {
        val pb = PathBuilder(this)
        pb.build()
        ds.drawPath(
            pb.path,
            color,
            alpha = alpha,
            style = Stroke(width = len(width), cap = cap, join = StrokeJoin.Round),
        )
    }

    fun clipCircle(px: Float, py: Float, r: Float, block: () -> Unit) {
        val p = Path().apply {
            addOval(Rect(x(px - r), y(py - r), x(px + r), y(py + r)))
        }
        ds.clipPath(p) { block() }
    }

    fun clipFace(block: () -> Unit) = clipCircle(0.5f, 0.5f, 0.43f, block)
}

private class PathBuilder(private val t: TokenCanvas) {
    val path = Path()

    fun moveTo(px: Float, py: Float) {
        path.moveTo(t.x(px), t.y(py))
    }

    fun lineTo(px: Float, py: Float) {
        path.lineTo(t.x(px), t.y(py))
    }

    fun quadTo(cx: Float, cy: Float, px: Float, py: Float) {
        path.quadraticTo(t.x(cx), t.y(cy), t.x(px), t.y(py))
    }

    fun close() {
        path.close()
    }
}

// ---------------------------------------------------------------------------------------------
// Shared punchboard token construction
// ---------------------------------------------------------------------------------------------

/** Thick laminated punchboard disc with cast shadow, beveled edge and rim highlight. */
private fun TokenCanvas.punchboardBase(rimEdge: Color, rimFace: Color, rimHi: Color) {
    // Soft cast shadow from the thick token.
    circle(0.512f, 0.516f, 0.474f, DeadOfWinterArtPalette.C_FF000000, alpha = 0.16f)
    circle(0.505f, 0.509f, 0.476f, DeadOfWinterArtPalette.C_FF000000, alpha = 0.15f)
    // Card-stock thickness and printed rim edge.
    circle(0.5f, 0.5f, 0.474f, DeadOfWinterArtPalette.C_FF171112)
    circle(0.5f, 0.5f, 0.466f, rimEdge)
    circle(0.5f, 0.5f, 0.452f, rimFace)
    // Sculpted bevel: light catches the upper-left lip, thickness shades lower-right.
    arc(0.5f, 0.5f, 0.459f, 198f, 102f, rimHi, 0.020f, alpha = 0.85f)
    arc(0.5f, 0.5f, 0.447f, 206f, 74f, Color.White, 0.008f, alpha = 0.40f)
    arc(0.5f, 0.5f, 0.458f, 22f, 104f, DeadOfWinterArtPalette.C_FF050303, 0.022f, alpha = 0.42f)
    ring(0.5f, 0.5f, 0.470f, 0.007f, DeadOfWinterArtPalette.C_FF0B0808, alpha = 0.75f)
}

/** Inner rim shadow, glossy lacquer sweep and edge wear drawn over the printed face. */
private fun TokenCanvas.punchboardGlaze(rimHi: Color) {
    ring(0.5f, 0.5f, 0.428f, 0.016f, DeadOfWinterArtPalette.C_FF070505, alpha = 0.42f)
    arc(0.5f, 0.5f, 0.398f, 204f, 72f, Color.White, 0.020f, alpha = 0.15f)
    arc(0.5f, 0.5f, 0.372f, 212f, 44f, Color.White, 0.011f, alpha = 0.10f)
    arc(0.5f, 0.5f, 0.405f, 26f, 52f, Color.White, 0.009f, alpha = 0.05f)
    // Scuffed print on the rim edge.
    arc(0.5f, 0.5f, 0.459f, 154f, 12f, rimHi, 0.010f, alpha = 0.45f)
    arc(0.5f, 0.5f, 0.459f, 58f, 9f, rimHi, 0.009f, alpha = 0.30f)
}

/** Deterministic print wear: ink speckle and pale paper scuffs across the printed face. */
private fun TokenCanvas.printWear(seed: Int, dark: Color, light: Color, count: Int = 28) {
    var state = seed * 1664525 + 1013904223
    fun next(): Float {
        state = state * 1664525 + 1013904223
        return ((state ushr 8) and 0xFFFF) / 65535f
    }
    repeat(count) {
        val px = 0.12f + next() * 0.76f
        val py = 0.12f + next() * 0.76f
        val r = 0.0035f + next() * 0.008f
        if (next() > 0.45f) {
            circle(px, py, r, light, alpha = 0.07f + next() * 0.09f)
        } else {
            circle(px, py, r, dark, alpha = 0.09f + next() * 0.11f)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// FROZEN_STALKER — frostbitten bald victim: cold blue-grey skin, clouded eye, torn bite wound
// ---------------------------------------------------------------------------------------------

private fun TokenCanvas.drawFrozenStalker() {
    val skin = DeadOfWinterArtPalette.C_FF9DB6BF
    val skinLight = DeadOfWinterArtPalette.C_FFC8DDE2
    val skinShadow = DeadOfWinterArtPalette.C_FF46606C
    val deep = DeadOfWinterArtPalette.C_FF243742
    val woundRed = DeadOfWinterArtPalette.C_FF7A2929
    val woundDark = DeadOfWinterArtPalette.C_FF3A1114
    val frost = DeadOfWinterArtPalette.C_FFDDEBF0
    val coat = DeadOfWinterArtPalette.C_FF36434F
    val coatDark = DeadOfWinterArtPalette.C_FF1E2730
    val coatLight = DeadOfWinterArtPalette.C_FF536572
    val lip = DeadOfWinterArtPalette.C_FF5B6085

    punchboardBase(
        rimEdge = DeadOfWinterArtPalette.C_FF2E2A3C,
        rimFace = DeadOfWinterArtPalette.C_FF4B475E,
        rimHi = DeadOfWinterArtPalette.C_FFC9C4D6,
    )
    clipFace {
        // Cold slate-plum painted backdrop.
        circleBrush(
            0.45f, 0.40f, 0.74f,
            Brush.radialGradient(
                colors = listOf(DeadOfWinterArtPalette.C_FF4A4668, DeadOfWinterArtPalette.C_FF33304C, DeadOfWinterArtPalette.C_FF1B192C),
                center = pt(0.42f, 0.36f),
                radius = len(0.72f),
            ),
        )
        // Broad dry-brush background strokes.
        line(0.12f, 0.24f, 0.86f, 0.14f, DeadOfWinterArtPalette.C_FF636086, 0.075f, alpha = 0.28f)
        line(0.10f, 0.66f, 0.88f, 0.52f, DeadOfWinterArtPalette.C_FF151326, 0.085f, alpha = 0.30f)
        line(0.22f, 0.88f, 0.80f, 0.70f, DeadOfWinterArtPalette.C_FF464266, 0.060f, alpha = 0.30f)
        line(0.16f, 0.42f, 0.58f, 0.10f, DeadOfWinterArtPalette.C_FF7A7A9E, 0.030f, alpha = 0.18f)
        // Frost specks in the air.
        circle(0.18f, 0.22f, 0.012f, frost, alpha = 0.55f)
        circle(0.82f, 0.30f, 0.014f, frost, alpha = 0.45f)
        circle(0.76f, 0.62f, 0.010f, frost, alpha = 0.40f)
        circle(0.23f, 0.58f, 0.009f, frost, alpha = 0.40f)
        circle(0.87f, 0.72f, 0.012f, frost, alpha = 0.35f)

        // Heavy torn parka shoulders.
        fill(coatDark) {
            moveTo(0.05f, 0.98f)
            lineTo(0.12f, 0.83f)
            quadTo(0.20f, 0.73f, 0.36f, 0.72f)
            lineTo(0.64f, 0.72f)
            quadTo(0.80f, 0.73f, 0.88f, 0.83f)
            lineTo(0.95f, 0.98f)
            close()
        }
        fill(coat) {
            moveTo(0.09f, 0.98f)
            lineTo(0.15f, 0.84f)
            quadTo(0.23f, 0.755f, 0.37f, 0.745f)
            lineTo(0.45f, 0.80f)
            lineTo(0.39f, 0.86f)
            lineTo(0.46f, 0.98f)
            close()
        }
        fill(DeadOfWinterArtPalette.C_FF2B3641) {
            moveTo(0.55f, 0.98f)
            lineTo(0.58f, 0.84f)
            lineTo(0.63f, 0.745f)
            quadTo(0.78f, 0.76f, 0.86f, 0.85f)
            lineTo(0.92f, 0.98f)
            close()
        }
        // Collar folds.
        outline(coatLight, 0.020f, alpha = 0.75f) {
            moveTo(0.24f, 0.77f)
            quadTo(0.32f, 0.80f, 0.38f, 0.86f)
        }
        outline(coatLight, 0.018f, alpha = 0.6f) {
            moveTo(0.74f, 0.775f)
            quadTo(0.68f, 0.81f, 0.64f, 0.87f)
        }
        // Snow and rime crusted on the parka collar.
        fill(frost, alpha = 0.85f) {
            moveTo(0.20f, 0.755f)
            quadTo(0.27f, 0.725f, 0.34f, 0.742f)
            quadTo(0.30f, 0.765f, 0.24f, 0.78f)
            close()
        }
        fill(frost, alpha = 0.7f) {
            moveTo(0.70f, 0.738f)
            quadTo(0.78f, 0.748f, 0.84f, 0.79f)
            quadTo(0.78f, 0.79f, 0.74f, 0.765f)
            close()
        }

        // Neck with a frostbitten bite wound at the collar.
        roundRect(0.405f, 0.635f, 0.19f, 0.18f, 0.052f, color = DeadOfWinterArtPalette.C_FF4F6976)
        oval(0.50f, 0.75f, 0.085f, 0.04f, deep, alpha = 0.7f)
        // Torn skin rim around the bite.
        fill(DeadOfWinterArtPalette.C_FF435E6B) {
            moveTo(0.292f, 0.75f)
            quadTo(0.325f, 0.69f, 0.385f, 0.70f)
            lineTo(0.432f, 0.755f)
            lineTo(0.405f, 0.835f)
            quadTo(0.35f, 0.862f, 0.305f, 0.825f)
            close()
        }
        fill(DeadOfWinterArtPalette.C_FF5A1A1E) {
            moveTo(0.31f, 0.758f)
            quadTo(0.342f, 0.715f, 0.382f, 0.728f)
            lineTo(0.412f, 0.765f)
            lineTo(0.386f, 0.818f)
            quadTo(0.35f, 0.838f, 0.32f, 0.81f)
            close()
        }
        fill(woundRed) {
            moveTo(0.326f, 0.765f)
            quadTo(0.352f, 0.74f, 0.378f, 0.752f)
            lineTo(0.394f, 0.783f)
            lineTo(0.37f, 0.808f)
            quadTo(0.342f, 0.814f, 0.327f, 0.79f)
            close()
        }
        fill(woundDark) {
            moveTo(0.342f, 0.775f)
            lineTo(0.37f, 0.764f)
            lineTo(0.382f, 0.79f)
            lineTo(0.356f, 0.802f)
            close()
        }
        // Jagged tooth punctures around the torn edge.
        polygon(listOf(0.308f, 0.765f, 0.33f, 0.75f, 0.326f, 0.785f), DeadOfWinterArtPalette.C_FF2A0C10)
        polygon(listOf(0.396f, 0.755f, 0.418f, 0.77f, 0.39f, 0.782f), DeadOfWinterArtPalette.C_FF2A0C10)
        polygon(listOf(0.34f, 0.828f, 0.36f, 0.842f, 0.372f, 0.816f), DeadOfWinterArtPalette.C_FF2A0C10)
        line(0.33f, 0.805f, 0.36f, 0.865f, woundRed, 0.016f, alpha = 0.8f)
        circle(0.368f, 0.872f, 0.012f, woundRed, alpha = 0.9f)
        circle(0.326f, 0.79f, 0.007f, skinLight, alpha = 0.8f)
        circle(0.398f, 0.802f, 0.006f, skinLight, alpha = 0.75f)

        // Ears, frostbitten at the tips.
        oval(0.29f, 0.505f, 0.045f, 0.072f, skinShadow)
        oval(0.71f, 0.505f, 0.045f, 0.072f, skinShadow)
        oval(0.292f, 0.50f, 0.024f, 0.040f, DeadOfWinterArtPalette.C_FF6E8B97)
        oval(0.708f, 0.50f, 0.024f, 0.040f, DeadOfWinterArtPalette.C_FF6E8B97)
        oval(0.294f, 0.465f, 0.020f, 0.018f, frost, alpha = 0.7f)
        oval(0.706f, 0.465f, 0.020f, 0.018f, frost, alpha = 0.65f)

        // Bald, frostbitten head.
        fill(skin) {
            moveTo(0.305f, 0.405f)
            quadTo(0.285f, 0.215f, 0.45f, 0.165f)
            quadTo(0.645f, 0.125f, 0.712f, 0.33f)
            quadTo(0.735f, 0.50f, 0.682f, 0.625f)
            quadTo(0.65f, 0.755f, 0.50f, 0.80f)
            quadTo(0.355f, 0.755f, 0.322f, 0.625f)
            quadTo(0.28f, 0.50f, 0.305f, 0.405f)
            close()
        }
        // Shadow plane on the right.
        fill(skinShadow, alpha = 0.55f) {
            moveTo(0.585f, 0.165f)
            quadTo(0.70f, 0.24f, 0.712f, 0.36f)
            quadTo(0.735f, 0.50f, 0.682f, 0.625f)
            quadTo(0.65f, 0.755f, 0.50f, 0.80f)
            quadTo(0.60f, 0.72f, 0.63f, 0.58f)
            quadTo(0.66f, 0.42f, 0.585f, 0.165f)
            close()
        }
        // Scalp highlight, cold and bald.
        oval(0.435f, 0.285f, 0.115f, 0.075f, skinLight, alpha = 0.6f)
        oval(0.40f, 0.255f, 0.055f, 0.032f, frost, alpha = 0.45f)
        // Frostbite patches and mottled skin.
        fill(frost, alpha = 0.38f) {
            moveTo(0.32f, 0.30f)
            quadTo(0.38f, 0.21f, 0.48f, 0.20f)
            quadTo(0.46f, 0.25f, 0.40f, 0.30f)
            quadTo(0.37f, 0.35f, 0.33f, 0.345f)
            close()
        }
        fill(DeadOfWinterArtPalette.C_FF5A7886, alpha = 0.55f) {
            moveTo(0.60f, 0.55f)
            quadTo(0.67f, 0.54f, 0.665f, 0.61f)
            quadTo(0.635f, 0.66f, 0.60f, 0.63f)
            quadTo(0.575f, 0.59f, 0.60f, 0.55f)
            close()
        }
        // Fever-vein cracks on the temple.
        outline(DeadOfWinterArtPalette.C_FF4B6674, 0.011f, alpha = 0.8f) {
            moveTo(0.36f, 0.335f)
            lineTo(0.40f, 0.365f)
            lineTo(0.39f, 0.395f)
        }
        line(0.40f, 0.365f, 0.43f, 0.355f, DeadOfWinterArtPalette.C_FF4B6674, 0.009f, alpha = 0.7f)
        // Sparse frozen stubble on the sides of the scalp.
        line(0.655f, 0.27f, 0.675f, 0.30f, DeadOfWinterArtPalette.C_FF6E8A96, 0.009f, alpha = 0.65f)
        line(0.668f, 0.31f, 0.686f, 0.345f, DeadOfWinterArtPalette.C_FF6E8A96, 0.009f, alpha = 0.6f)
        line(0.33f, 0.35f, 0.315f, 0.385f, DeadOfWinterArtPalette.C_FF6E8A96, 0.009f, alpha = 0.55f)

        // Deep sunken eye sockets; one eye clouded, one dim.
        fill(deep) {
            moveTo(0.33f, 0.47f)
            quadTo(0.365f, 0.398f, 0.452f, 0.408f)
            quadTo(0.505f, 0.425f, 0.505f, 0.475f)
            quadTo(0.48f, 0.535f, 0.40f, 0.535f)
            quadTo(0.345f, 0.525f, 0.33f, 0.47f)
            close()
        }
        fill(deep) {
            moveTo(0.53f, 0.465f)
            quadTo(0.57f, 0.398f, 0.65f, 0.405f)
            quadTo(0.702f, 0.43f, 0.692f, 0.482f)
            quadTo(0.665f, 0.538f, 0.598f, 0.53f)
            quadTo(0.545f, 0.515f, 0.53f, 0.465f)
            close()
        }
        // Left: dim murky eye with a small pupil, half-lidded.
        oval(0.412f, 0.468f, 0.040f, 0.029f, DeadOfWinterArtPalette.C_FFB3C2C0)
        circle(0.42f, 0.473f, 0.015f, DeadOfWinterArtPalette.C_FF27313A)
        circle(0.413f, 0.463f, 0.005f, DeadOfWinterArtPalette.C_FFE6EEEE, alpha = 0.85f)
        arc(0.412f, 0.46f, 0.044f, 195f, 120f, DeadOfWinterArtPalette.C_FF2B3D47, 0.014f, alpha = 0.85f)
        // Right: smaller milky frozen-over eye, clouded and rimmed with ice.
        oval(0.607f, 0.466f, 0.039f, 0.031f, DeadOfWinterArtPalette.C_FFD2E4E8)
        oval(0.598f, 0.458f, 0.016f, 0.011f, Color.White, alpha = 0.6f)
        arc(0.607f, 0.466f, 0.038f, 190f, 130f, DeadOfWinterArtPalette.C_FF6E8B98, 0.012f, alpha = 0.9f)
        arc(0.607f, 0.466f, 0.038f, 20f, 90f, DeadOfWinterArtPalette.C_FF46606C, 0.010f, alpha = 0.8f)
        circle(0.628f, 0.478f, 0.008f, DeadOfWinterArtPalette.C_FF9DB6BF, alpha = 0.7f)
        outline(DeadOfWinterArtPalette.C_FF3F5864, 0.012f, alpha = 0.85f) {
            moveTo(0.565f, 0.448f)
            quadTo(0.61f, 0.425f, 0.658f, 0.448f)
        }
        // Frosted brows and wrinkles.
        outline(DeadOfWinterArtPalette.C_FF6E8B98, 0.016f, alpha = 0.9f) {
            moveTo(0.33f, 0.392f)
            quadTo(0.40f, 0.355f, 0.485f, 0.392f)
        }
        outline(DeadOfWinterArtPalette.C_FFAFC7D0, 0.012f, alpha = 0.85f) {
            moveTo(0.335f, 0.385f)
            quadTo(0.40f, 0.35f, 0.478f, 0.382f)
        }
        outline(DeadOfWinterArtPalette.C_FF6E8B98, 0.016f, alpha = 0.9f) {
            moveTo(0.52f, 0.39f)
            quadTo(0.60f, 0.35f, 0.682f, 0.39f)
        }
        outline(DeadOfWinterArtPalette.C_FFAFC7D0, 0.012f, alpha = 0.85f) {
            moveTo(0.53f, 0.382f)
            quadTo(0.60f, 0.347f, 0.676f, 0.382f)
        }
        // Under-eye hollows.
        outline(skinShadow, 0.016f, alpha = 0.8f) {
            moveTo(0.355f, 0.535f)
            quadTo(0.415f, 0.575f, 0.48f, 0.545f)
        }
        outline(skinShadow, 0.015f, alpha = 0.8f) {
            moveTo(0.565f, 0.54f)
            quadTo(0.62f, 0.578f, 0.672f, 0.54f)
        }
        outline(skinShadow, 0.012f, alpha = 0.6f) {
            moveTo(0.40f, 0.33f)
            quadTo(0.50f, 0.345f, 0.60f, 0.325f)
        }

        // Pinched, frosty nose.
        fill(skinShadow, alpha = 0.85f) {
            moveTo(0.487f, 0.495f)
            lineTo(0.515f, 0.495f)
            lineTo(0.555f, 0.595f)
            quadTo(0.52f, 0.618f, 0.49f, 0.612f)
            quadTo(0.47f, 0.575f, 0.487f, 0.495f)
            close()
        }
        line(0.498f, 0.50f, 0.505f, 0.585f, skinLight, 0.014f, alpha = 0.8f)
        oval(0.478f, 0.608f, 0.021f, 0.013f, DeadOfWinterArtPalette.C_FF1B2A34)
        oval(0.524f, 0.608f, 0.021f, 0.013f, DeadOfWinterArtPalette.C_FF1B2A34)
        oval(0.50f, 0.602f, 0.020f, 0.013f, frost, alpha = 0.65f)

        // Frozen agape mouth with chipped teeth and rime along the lips.
        fill(lip) {
            moveTo(0.375f, 0.665f)
            quadTo(0.50f, 0.628f, 0.625f, 0.665f)
            quadTo(0.652f, 0.735f, 0.575f, 0.775f)
            quadTo(0.50f, 0.795f, 0.425f, 0.775f)
            quadTo(0.348f, 0.735f, 0.375f, 0.665f)
            close()
        }
        fill(DeadOfWinterArtPalette.C_FF121222) {
            moveTo(0.395f, 0.685f)
            quadTo(0.50f, 0.655f, 0.605f, 0.685f)
            quadTo(0.625f, 0.735f, 0.565f, 0.758f)
            quadTo(0.50f, 0.775f, 0.435f, 0.758f)
            quadTo(0.375f, 0.735f, 0.395f, 0.685f)
            close()
        }
        // Chipped, uneven teeth.
        polygon(listOf(0.428f, 0.676f, 0.46f, 0.674f, 0.462f, 0.712f, 0.436f, 0.708f), DeadOfWinterArtPalette.C_FFCDD9D8)
        polygon(listOf(0.474f, 0.670f, 0.512f, 0.670f, 0.510f, 0.716f, 0.478f, 0.714f), DeadOfWinterArtPalette.C_FFDCE6E5)
        polygon(listOf(0.524f, 0.674f, 0.556f, 0.678f, 0.55f, 0.708f, 0.522f, 0.712f), DeadOfWinterArtPalette.C_FFC6D2D1)
        polygon(listOf(0.44f, 0.75f, 0.466f, 0.735f, 0.472f, 0.764f, 0.45f, 0.766f), DeadOfWinterArtPalette.C_FFB9C6C6)
        polygon(listOf(0.54f, 0.748f, 0.566f, 0.742f, 0.56f, 0.764f, 0.538f, 0.76f), DeadOfWinterArtPalette.C_FFBECBCB)
        // Frozen breath crust on the lower lip.
        outline(frost, 0.014f, alpha = 0.8f) {
            moveTo(0.41f, 0.756f)
            quadTo(0.50f, 0.79f, 0.59f, 0.752f)
        }
        circle(0.402f, 0.728f, 0.010f, frost, alpha = 0.85f)
        circle(0.604f, 0.724f, 0.009f, frost, alpha = 0.75f)
        line(0.61f, 0.71f, 0.63f, 0.76f, DeadOfWinterArtPalette.C_FFB5D0D9, 0.013f, alpha = 0.75f)
        line(0.485f, 0.765f, 0.49f, 0.785f, DeadOfWinterArtPalette.C_FF3F4C68, 0.010f, alpha = 0.8f)
        // Cheek hollows and grime.
        oval(0.375f, 0.59f, 0.032f, 0.055f, skinShadow, alpha = 0.55f)
        oval(0.63f, 0.585f, 0.032f, 0.050f, skinShadow, alpha = 0.45f)
        oval(0.44f, 0.39f, 0.035f, 0.018f, DeadOfWinterArtPalette.C_FF3F5864, alpha = 0.35f)
        // Frost cracks spreading from the temple and brow.
        outline(DeadOfWinterArtPalette.C_FF4E6A76, 0.010f, alpha = 0.75f) {
            moveTo(0.655f, 0.31f)
            lineTo(0.625f, 0.345f)
            lineTo(0.64f, 0.375f)
        }
        line(0.625f, 0.345f, 0.60f, 0.335f, DeadOfWinterArtPalette.C_FF4E6A76, 0.008f, alpha = 0.65f)
        // Rime crystals on scalp and brow.
        circle(0.36f, 0.255f, 0.012f, Color.White, alpha = 0.7f)
        circle(0.53f, 0.215f, 0.010f, frost, alpha = 0.8f)
        line(0.345f, 0.275f, 0.375f, 0.275f, frost, 0.009f, alpha = 0.7f)
        line(0.36f, 0.26f, 0.36f, 0.29f, frost, 0.009f, alpha = 0.7f)
        // Wisps of frozen grey hair above the ears.
        line(0.31f, 0.365f, 0.285f, 0.405f, DeadOfWinterArtPalette.C_FF8FAAB5, 0.012f, alpha = 0.8f)
        line(0.325f, 0.35f, 0.305f, 0.39f, DeadOfWinterArtPalette.C_FF8FAAB5, 0.010f, alpha = 0.7f)
        line(0.685f, 0.36f, 0.712f, 0.40f, DeadOfWinterArtPalette.C_FF8FAAB5, 0.011f, alpha = 0.7f)
        // Mottled cold bruising along the left jaw.
        oval(0.35f, 0.56f, 0.035f, 0.045f, DeadOfWinterArtPalette.C_FF6C8394, alpha = 0.35f)

        printWear(seed = 31, dark = DeadOfWinterArtPalette.C_FF0E0D18, light = frost, count = 26)
    }
    punchboardGlaze(DeadOfWinterArtPalette.C_FFC9C4D6)
}

// ---------------------------------------------------------------------------------------------
// RAVENOUS_BITER — short-haired man: warm sallow skin, wide staring eyes, open snarling mouth
// ---------------------------------------------------------------------------------------------

private fun TokenCanvas.drawRavenousBiter() {
    val skin = DeadOfWinterArtPalette.C_FFAC8470
    val skinLight = DeadOfWinterArtPalette.C_FFD3AD92
    val skinShadow = DeadOfWinterArtPalette.C_FF6A4538
    val deep = DeadOfWinterArtPalette.C_FF2C1915
    val sclera = DeadOfWinterArtPalette.C_FFD8C9A0
    val hair = DeadOfWinterArtPalette.C_FF291F1A
    val hairLight = DeadOfWinterArtPalette.C_FF4C382B
    val tooth = DeadOfWinterArtPalette.C_FFC8BA92
    val lip = DeadOfWinterArtPalette.C_FF5C3230

    punchboardBase(
        rimEdge = DeadOfWinterArtPalette.C_FF332021,
        rimFace = DeadOfWinterArtPalette.C_FF4E2D2D,
        rimHi = DeadOfWinterArtPalette.C_FFD2B7A6,
    )
    clipFace {
        // Rust-maroon painted backdrop.
        circleBrush(
            0.45f, 0.40f, 0.74f,
            Brush.radialGradient(
                colors = listOf(DeadOfWinterArtPalette.C_FF63332F, DeadOfWinterArtPalette.C_FF462222, DeadOfWinterArtPalette.C_FF261214),
                center = pt(0.43f, 0.35f),
                radius = len(0.72f),
            ),
        )
        // Broad dry-brush strokes.
        line(0.10f, 0.20f, 0.86f, 0.12f, DeadOfWinterArtPalette.C_FF7C4136, 0.080f, alpha = 0.30f)
        line(0.10f, 0.68f, 0.90f, 0.54f, DeadOfWinterArtPalette.C_FF1C0E10, 0.090f, alpha = 0.30f)
        line(0.20f, 0.88f, 0.82f, 0.72f, DeadOfWinterArtPalette.C_FF5C2C2A, 0.060f, alpha = 0.30f)
        line(0.16f, 0.44f, 0.50f, 0.10f, DeadOfWinterArtPalette.C_FF935346, 0.034f, alpha = 0.18f)

        // Broad dark jacket shoulders.
        fill(DeadOfWinterArtPalette.C_FF272326) {
            moveTo(0.04f, 0.98f)
            lineTo(0.11f, 0.83f)
            quadTo(0.20f, 0.715f, 0.38f, 0.695f)
            lineTo(0.62f, 0.695f)
            quadTo(0.80f, 0.715f, 0.89f, 0.83f)
            lineTo(0.96f, 0.98f)
            close()
        }
        fill(DeadOfWinterArtPalette.C_FF3A3332) {
            moveTo(0.12f, 0.98f)
            lineTo(0.18f, 0.83f)
            quadTo(0.25f, 0.75f, 0.36f, 0.73f)
            lineTo(0.44f, 0.79f)
            lineTo(0.32f, 0.88f)
            lineTo(0.28f, 0.98f)
            close()
        }
        fill(DeadOfWinterArtPalette.C_FF302B2C) {
            moveTo(0.56f, 0.79f)
            lineTo(0.65f, 0.73f)
            quadTo(0.77f, 0.755f, 0.85f, 0.85f)
            lineTo(0.90f, 0.98f)
            lineTo(0.70f, 0.98f)
            close()
        }
        // Rust-red shirt collar peeking out.
        fill(DeadOfWinterArtPalette.C_FF6A3A2C) {
            moveTo(0.42f, 0.74f)
            lineTo(0.50f, 0.83f)
            lineTo(0.58f, 0.74f)
            lineTo(0.54f, 0.88f)
            lineTo(0.46f, 0.88f)
            close()
        }
        // Jacket collar folds.
        outline(DeadOfWinterArtPalette.C_FF514847, 0.020f, alpha = 0.85f) {
            moveTo(0.23f, 0.79f)
            quadTo(0.31f, 0.80f, 0.37f, 0.76f)
        }
        outline(DeadOfWinterArtPalette.C_FF514847, 0.018f, alpha = 0.75f) {
            moveTo(0.75f, 0.795f)
            quadTo(0.68f, 0.80f, 0.63f, 0.77f)
        }
        line(0.15f, 0.89f, 0.26f, 0.89f, DeadOfWinterArtPalette.C_FF776B66, 0.010f, alpha = 0.55f)
        line(0.74f, 0.88f, 0.85f, 0.89f, DeadOfWinterArtPalette.C_FF776B66, 0.010f, alpha = 0.5f)

        // Thick neck.
        roundRect(0.405f, 0.64f, 0.19f, 0.17f, 0.05f, color = DeadOfWinterArtPalette.C_FF6E4A3B)
        oval(0.50f, 0.75f, 0.085f, 0.038f, deep, alpha = 0.55f)
        oval(0.475f, 0.70f, 0.045f, 0.022f, skinShadow, alpha = 0.6f)

        // Ears.
        oval(0.285f, 0.505f, 0.050f, 0.078f, skinShadow)
        oval(0.715f, 0.505f, 0.050f, 0.078f, skinShadow)
        oval(0.288f, 0.505f, 0.030f, 0.050f, skin)
        oval(0.712f, 0.505f, 0.030f, 0.050f, skin)
        oval(0.288f, 0.512f, 0.015f, 0.028f, DeadOfWinterArtPalette.C_FF4E3028, alpha = 0.8f)
        oval(0.712f, 0.512f, 0.015f, 0.028f, DeadOfWinterArtPalette.C_FF4E3028, alpha = 0.8f)

        // Square-jawed head.
        fill(skin) {
            moveTo(0.30f, 0.40f)
            quadTo(0.29f, 0.22f, 0.50f, 0.18f)
            quadTo(0.71f, 0.22f, 0.70f, 0.40f)
            quadTo(0.735f, 0.53f, 0.695f, 0.65f)
            quadTo(0.675f, 0.79f, 0.50f, 0.825f)
            quadTo(0.325f, 0.79f, 0.305f, 0.65f)
            quadTo(0.265f, 0.53f, 0.30f, 0.40f)
            close()
        }
        // Shadow plane on the right jaw.
        fill(skinShadow, alpha = 0.5f) {
            moveTo(0.60f, 0.20f)
            quadTo(0.71f, 0.26f, 0.70f, 0.40f)
            quadTo(0.735f, 0.53f, 0.695f, 0.65f)
            quadTo(0.675f, 0.79f, 0.50f, 0.825f)
            quadTo(0.63f, 0.74f, 0.64f, 0.61f)
            quadTo(0.66f, 0.45f, 0.60f, 0.20f)
            close()
        }
        // Forehead and cheek highlights.
        oval(0.435f, 0.315f, 0.105f, 0.058f, skinLight, alpha = 0.6f)
        oval(0.355f, 0.56f, 0.055f, 0.045f, DeadOfWinterArtPalette.C_FFC7604A, alpha = 0.35f)
        oval(0.645f, 0.56f, 0.055f, 0.045f, DeadOfWinterArtPalette.C_FFC7604A, alpha = 0.30f)
        // Corpse mottling and bruising.
        oval(0.36f, 0.615f, 0.050f, 0.040f, DeadOfWinterArtPalette.C_FF7A4C3E, alpha = 0.45f)
        oval(0.63f, 0.40f, 0.055f, 0.028f, DeadOfWinterArtPalette.C_FF8A5A4A, alpha = 0.35f)
        oval(0.46f, 0.565f, 0.040f, 0.022f, DeadOfWinterArtPalette.C_FF9E5A48, alpha = 0.35f)
        circle(0.66f, 0.59f, 0.018f, DeadOfWinterArtPalette.C_FF5B3A2E, alpha = 0.45f)
        oval(0.44f, 0.34f, 0.070f, 0.030f, DeadOfWinterArtPalette.C_FF8A5A4A, alpha = 0.28f)
        // Stubble shadow across jaw and chin.
        fill(DeadOfWinterArtPalette.C_FF4A3A34, alpha = 0.30f) {
            moveTo(0.31f, 0.64f)
            quadTo(0.38f, 0.70f, 0.50f, 0.715f)
            quadTo(0.62f, 0.70f, 0.69f, 0.64f)
            quadTo(0.675f, 0.79f, 0.50f, 0.825f)
            quadTo(0.325f, 0.79f, 0.31f, 0.64f)
            close()
        }
        val stubble = listOf(
            0.36f to 0.72f, 0.40f to 0.75f, 0.45f to 0.77f, 0.50f to 0.78f,
            0.55f to 0.77f, 0.60f to 0.75f, 0.64f to 0.72f, 0.39f to 0.70f,
            0.47f to 0.73f, 0.53f to 0.74f, 0.59f to 0.71f, 0.67f to 0.68f,
        )
        for ((sx, sy) in stubble) circle(sx, sy, 0.007f, DeadOfWinterArtPalette.C_FF2E211C, alpha = 0.55f)

        // Short cropped dark hair with an uneven, tufted choppy hairline.
        fill(hair) {
            moveTo(0.293f, 0.405f)
            lineTo(0.305f, 0.33f)
            lineTo(0.282f, 0.30f)
            quadTo(0.285f, 0.20f, 0.385f, 0.165f)
            lineTo(0.39f, 0.11f)
            lineTo(0.445f, 0.145f)
            lineTo(0.485f, 0.085f)
            lineTo(0.535f, 0.14f)
            lineTo(0.61f, 0.10f)
            lineTo(0.615f, 0.17f)
            lineTo(0.70f, 0.175f)
            lineTo(0.725f, 0.26f)
            lineTo(0.708f, 0.405f)
            quadTo(0.69f, 0.315f, 0.635f, 0.29f)
            quadTo(0.58f, 0.335f, 0.51f, 0.30f)
            quadTo(0.44f, 0.335f, 0.365f, 0.295f)
            quadTo(0.315f, 0.32f, 0.293f, 0.405f)
            close()
        }
        // Subtle mottled hair texture.
        line(0.355f, 0.26f, 0.34f, 0.19f, hairLight, 0.020f, alpha = 0.55f)
        line(0.42f, 0.22f, 0.405f, 0.15f, hairLight, 0.018f, alpha = 0.5f)
        line(0.49f, 0.19f, 0.485f, 0.125f, hairLight, 0.018f, alpha = 0.55f)
        line(0.56f, 0.20f, 0.585f, 0.135f, hairLight, 0.018f, alpha = 0.5f)
        line(0.63f, 0.24f, 0.675f, 0.18f, hairLight, 0.020f, alpha = 0.5f)
        line(0.33f, 0.30f, 0.315f, 0.36f, hair, 0.020f, alpha = 0.9f)
        line(0.455f, 0.17f, 0.44f, 0.26f, hair, 0.016f, alpha = 0.6f)
        line(0.60f, 0.18f, 0.63f, 0.27f, hair, 0.016f, alpha = 0.6f)
        line(0.67f, 0.30f, 0.69f, 0.36f, hair, 0.016f, alpha = 0.75f)
        circle(0.40f, 0.21f, 0.022f, hairLight, alpha = 0.35f)
        circle(0.54f, 0.185f, 0.020f, hairLight, alpha = 0.30f)
        // Sideburns.
        line(0.295f, 0.40f, 0.302f, 0.51f, hair, 0.026f)
        line(0.705f, 0.40f, 0.698f, 0.51f, hair, 0.026f)

        // Heavy raised brows.
        fill(DeadOfWinterArtPalette.C_FF2A1C16) {
            moveTo(0.31f, 0.405f)
            quadTo(0.38f, 0.335f, 0.485f, 0.375f)
            lineTo(0.48f, 0.405f)
            quadTo(0.39f, 0.375f, 0.32f, 0.435f)
            close()
        }
        fill(DeadOfWinterArtPalette.C_FF2A1C16) {
            moveTo(0.69f, 0.405f)
            quadTo(0.62f, 0.335f, 0.515f, 0.375f)
            lineTo(0.52f, 0.405f)
            quadTo(0.61f, 0.375f, 0.68f, 0.435f)
            close()
        }
        // Forehead creases.
        outline(skinShadow, 0.013f, alpha = 0.75f) {
            moveTo(0.40f, 0.30f)
            quadTo(0.50f, 0.315f, 0.60f, 0.30f)
        }
        outline(skinShadow, 0.012f, alpha = 0.6f) {
            moveTo(0.42f, 0.335f)
            quadTo(0.50f, 0.348f, 0.58f, 0.335f)
        }

        // Wide staring eyes.
        fill(DeadOfWinterArtPalette.C_FF5A3128, alpha = 0.8f) {
            moveTo(0.315f, 0.465f)
            quadTo(0.39f, 0.375f, 0.49f, 0.415f)
            quadTo(0.52f, 0.475f, 0.48f, 0.535f)
            quadTo(0.39f, 0.565f, 0.33f, 0.52f)
            close()
        }
        fill(DeadOfWinterArtPalette.C_FF5A3128, alpha = 0.8f) {
            moveTo(0.685f, 0.462f)
            quadTo(0.61f, 0.375f, 0.515f, 0.412f)
            quadTo(0.485f, 0.472f, 0.52f, 0.532f)
            quadTo(0.615f, 0.562f, 0.675f, 0.515f)
            close()
        }
        // Yellowed sclera: left eye squinted, right eye wide and bulging.
        fill(DeadOfWinterArtPalette.C_FFCEC096) {
            moveTo(0.335f, 0.472f)
            quadTo(0.39f, 0.418f, 0.468f, 0.438f)
            quadTo(0.498f, 0.47f, 0.468f, 0.508f)
            quadTo(0.398f, 0.532f, 0.348f, 0.508f)
            close()
        }
        fill(sclera) {
            moveTo(0.665f, 0.465f)
            quadTo(0.605f, 0.402f, 0.53f, 0.43f)
            quadTo(0.502f, 0.466f, 0.532f, 0.51f)
            quadTo(0.605f, 0.535f, 0.655f, 0.508f)
            close()
        }
        // Bloodshot threads.
        line(0.352f, 0.455f, 0.392f, 0.472f, DeadOfWinterArtPalette.C_FFA8453A, 0.010f, alpha = 0.75f)
        line(0.38f, 0.438f, 0.37f, 0.465f, DeadOfWinterArtPalette.C_FFA8453A, 0.009f, alpha = 0.65f)
        line(0.648f, 0.452f, 0.612f, 0.47f, DeadOfWinterArtPalette.C_FFA8453A, 0.010f, alpha = 0.75f)
        line(0.622f, 0.435f, 0.632f, 0.462f, DeadOfWinterArtPalette.C_FFA8453A, 0.009f, alpha = 0.65f)
        // Small dark irises and pinpoint pupils; left iris tucked under the lid.
        circle(0.42f, 0.478f, 0.028f, DeadOfWinterArtPalette.C_FF5E4226)
        circle(0.582f, 0.47f, 0.027f, DeadOfWinterArtPalette.C_FF5E4226)
        circle(0.422f, 0.48f, 0.015f, DeadOfWinterArtPalette.C_FF120B08)
        circle(0.58f, 0.472f, 0.014f, DeadOfWinterArtPalette.C_FF120B08)
        circle(0.409f, 0.467f, 0.006f, DeadOfWinterArtPalette.C_FFEDE3C6, alpha = 0.8f)
        circle(0.568f, 0.457f, 0.006f, DeadOfWinterArtPalette.C_FFEDE3C6, alpha = 0.8f)
        // Heavy upper lids and sagging lower bags.
        outline(DeadOfWinterArtPalette.C_FF2E1D16, 0.024f) {
            moveTo(0.328f, 0.468f)
            quadTo(0.39f, 0.408f, 0.474f, 0.434f)
            quadTo(0.496f, 0.45f, 0.50f, 0.47f)
        }
        outline(DeadOfWinterArtPalette.C_FF2E1D16, 0.020f) {
            moveTo(0.668f, 0.46f)
            quadTo(0.605f, 0.398f, 0.522f, 0.43f)
            quadTo(0.5f, 0.446f, 0.498f, 0.466f)
        }
        // Heavy under-lid fold on the squinted eye.
        outline(DeadOfWinterArtPalette.C_FF3B231A, 0.012f, alpha = 0.8f) {
            moveTo(0.342f, 0.505f)
            quadTo(0.40f, 0.534f, 0.468f, 0.505f)
        }
        outline(skinShadow, 0.015f, alpha = 0.85f) {
            moveTo(0.34f, 0.522f)
            quadTo(0.40f, 0.562f, 0.468f, 0.532f)
        }
        outline(skinShadow, 0.014f, alpha = 0.85f) {
            moveTo(0.535f, 0.53f)
            quadTo(0.605f, 0.562f, 0.662f, 0.52f)
        }

        // Broad flat nose.
        fill(skinShadow, alpha = 0.85f) {
            moveTo(0.485f, 0.50f)
            lineTo(0.515f, 0.50f)
            lineTo(0.552f, 0.585f)
            quadTo(0.52f, 0.612f, 0.488f, 0.605f)
            quadTo(0.455f, 0.58f, 0.485f, 0.50f)
            close()
        }
        line(0.496f, 0.505f, 0.49f, 0.575f, skinLight, 0.015f, alpha = 0.75f)
        oval(0.472f, 0.598f, 0.024f, 0.014f, DeadOfWinterArtPalette.C_FF22120E)
        oval(0.526f, 0.598f, 0.024f, 0.014f, DeadOfWinterArtPalette.C_FF22120E)
        oval(0.50f, 0.575f, 0.030f, 0.020f, DeadOfWinterArtPalette.C_FFC25E48, alpha = 0.45f)

        // Nasolabial snarl creases.
        outline(skinShadow, 0.017f, alpha = 0.9f) {
            moveTo(0.415f, 0.585f)
            quadTo(0.372f, 0.64f, 0.352f, 0.705f)
        }
        outline(skinShadow, 0.017f, alpha = 0.9f) {
            moveTo(0.585f, 0.585f)
            quadTo(0.628f, 0.64f, 0.648f, 0.705f)
        }

        // Wide open snarling mouth.
        fill(lip) {
            moveTo(0.335f, 0.655f)
            quadTo(0.50f, 0.605f, 0.665f, 0.655f)
            quadTo(0.695f, 0.735f, 0.60f, 0.785f)
            quadTo(0.50f, 0.81f, 0.40f, 0.785f)
            quadTo(0.305f, 0.735f, 0.335f, 0.655f)
            close()
        }
        fill(DeadOfWinterArtPalette.C_FF1D0B0B) {
            moveTo(0.365f, 0.675f)
            quadTo(0.50f, 0.638f, 0.635f, 0.675f)
            quadTo(0.655f, 0.735f, 0.59f, 0.762f)
            quadTo(0.50f, 0.785f, 0.41f, 0.762f)
            quadTo(0.345f, 0.735f, 0.365f, 0.675f)
            close()
        }
        // Dark gums.
        fill(DeadOfWinterArtPalette.C_FF6B2B26) {
            moveTo(0.375f, 0.68f)
            quadTo(0.50f, 0.645f, 0.625f, 0.68f)
            quadTo(0.60f, 0.70f, 0.50f, 0.685f)
            quadTo(0.40f, 0.70f, 0.375f, 0.68f)
            close()
        }
        // Upper blunt teeth, uneven and gapped.
        polygon(listOf(0.392f, 0.678f, 0.43f, 0.672f, 0.432f, 0.725f, 0.398f, 0.722f), tooth)
        polygon(listOf(0.44f, 0.668f, 0.478f, 0.666f, 0.478f, 0.732f, 0.442f, 0.73f), DeadOfWinterArtPalette.C_FFD3C59D)
        polygon(listOf(0.49f, 0.664f, 0.522f, 0.666f, 0.52f, 0.722f, 0.49f, 0.73f), tooth)
        polygon(listOf(0.545f, 0.67f, 0.585f, 0.678f, 0.58f, 0.724f, 0.547f, 0.716f), DeadOfWinterArtPalette.C_FFBDAF88)
        // Lower teeth, crooked and shorter.
        polygon(listOf(0.416f, 0.765f, 0.45f, 0.745f, 0.454f, 0.778f, 0.422f, 0.785f), DeadOfWinterArtPalette.C_FFBBAE87)
        polygon(listOf(0.475f, 0.748f, 0.512f, 0.746f, 0.512f, 0.782f, 0.478f, 0.786f), tooth)
        polygon(listOf(0.55f, 0.752f, 0.588f, 0.758f, 0.58f, 0.782f, 0.544f, 0.778f), DeadOfWinterArtPalette.C_FFB5A781)
        // Tongue in the shadow.
        oval(0.505f, 0.745f, 0.070f, 0.028f, DeadOfWinterArtPalette.C_FF7D3C3A, alpha = 0.85f)
        // Spit/blood strand at the corner.
        line(0.632f, 0.69f, 0.662f, 0.76f, DeadOfWinterArtPalette.C_FF7E2424, 0.014f, alpha = 0.85f)
        circle(0.664f, 0.772f, 0.012f, DeadOfWinterArtPalette.C_FF7E2424, alpha = 0.9f)
        // Lower-lip highlight and chin crease.
        outline(DeadOfWinterArtPalette.C_FF865D52, 0.012f, alpha = 0.7f) {
            moveTo(0.42f, 0.782f)
            quadTo(0.50f, 0.802f, 0.58f, 0.78f)
        }
        outline(skinShadow, 0.012f, alpha = 0.6f) {
            moveTo(0.44f, 0.812f)
            quadTo(0.50f, 0.826f, 0.56f, 0.812f)
        }
        // Blood running down the chin and collar.
        line(0.47f, 0.80f, 0.475f, 0.86f, DeadOfWinterArtPalette.C_FF6E2020, 0.014f, alpha = 0.8f)
        line(0.55f, 0.79f, 0.545f, 0.845f, DeadOfWinterArtPalette.C_FF6E2020, 0.011f, alpha = 0.75f)
        circle(0.476f, 0.872f, 0.010f, DeadOfWinterArtPalette.C_FF6E2020, alpha = 0.85f)
        // Dirt smudge and a scab on the cheek.
        oval(0.63f, 0.60f, 0.030f, 0.022f, DeadOfWinterArtPalette.C_FF5B3A2E, alpha = 0.45f)
        line(0.35f, 0.545f, 0.38f, 0.56f, DeadOfWinterArtPalette.C_FF7A2A26, 0.010f, alpha = 0.75f)
        line(0.36f, 0.56f, 0.385f, 0.55f, DeadOfWinterArtPalette.C_FF7A2A26, 0.010f, alpha = 0.75f)

        printWear(seed = 57, dark = DeadOfWinterArtPalette.C_FF170C0C, light = DeadOfWinterArtPalette.C_FFE5CBB8, count = 26)
    }
    punchboardGlaze(DeadOfWinterArtPalette.C_FFD2B7A6)
}

// ---------------------------------------------------------------------------------------------
// HOLLOW_RUNNER — gaunt long-haired walker: stringy brown/blond hair, hollow eyes, slack mouth
// ---------------------------------------------------------------------------------------------

private fun TokenCanvas.drawHollowRunner() {
    val skin = DeadOfWinterArtPalette.C_FFA5A186
    val skinLight = DeadOfWinterArtPalette.C_FFCAC3A2
    val skinShadow = DeadOfWinterArtPalette.C_FF4D4B3E
    val deep = DeadOfWinterArtPalette.C_FF201E18
    val hairBase = DeadOfWinterArtPalette.C_FF33261B
    val hairMid = DeadOfWinterArtPalette.C_FF4E3824
    val hairHi = DeadOfWinterArtPalette.C_FF7E6238
    val coat = DeadOfWinterArtPalette.C_FF3C382C
    val coatDark = DeadOfWinterArtPalette.C_FF23211A
    val tooth = DeadOfWinterArtPalette.C_FFCFC4A2
    val lip = DeadOfWinterArtPalette.C_FF5E4247

    punchboardBase(
        rimEdge = DeadOfWinterArtPalette.C_FF2E2029,
        rimFace = DeadOfWinterArtPalette.C_FF493543,
        rimHi = DeadOfWinterArtPalette.C_FFCDB5BE,
    )
    clipFace {
        // Muted plum-maroon painted backdrop.
        circleBrush(
            0.45f, 0.40f, 0.74f,
            Brush.radialGradient(
                colors = listOf(DeadOfWinterArtPalette.C_FF56303E, DeadOfWinterArtPalette.C_FF3B212C, DeadOfWinterArtPalette.C_FF21121A),
                center = pt(0.43f, 0.36f),
                radius = len(0.72f),
            ),
        )
        // Broad dry-brush strokes.
        line(0.10f, 0.22f, 0.86f, 0.12f, DeadOfWinterArtPalette.C_FF6E3E4E, 0.075f, alpha = 0.28f)
        line(0.10f, 0.66f, 0.88f, 0.52f, DeadOfWinterArtPalette.C_FF180C13, 0.090f, alpha = 0.32f)
        line(0.20f, 0.88f, 0.82f, 0.72f, DeadOfWinterArtPalette.C_FF4C2A38, 0.060f, alpha = 0.28f)
        line(0.16f, 0.44f, 0.54f, 0.10f, DeadOfWinterArtPalette.C_FF815064, 0.030f, alpha = 0.18f)

        // Long stringy hair mass falling over the shoulders.
        fill(hairBase) {
            moveTo(0.255f, 0.34f)
            quadTo(0.245f, 0.17f, 0.43f, 0.115f)
            quadTo(0.62f, 0.085f, 0.72f, 0.21f)
            quadTo(0.795f, 0.37f, 0.79f, 0.57f)
            quadTo(0.835f, 0.77f, 0.80f, 0.97f)
            lineTo(0.705f, 0.92f)
            lineTo(0.725f, 1.01f)
            lineTo(0.605f, 0.92f)
            lineTo(0.57f, 1.01f)
            lineTo(0.47f, 0.90f)
            lineTo(0.42f, 1.01f)
            lineTo(0.33f, 0.91f)
            lineTo(0.245f, 1.01f)
            lineTo(0.21f, 0.86f)
            quadTo(0.195f, 0.58f, 0.255f, 0.34f)
            close()
        }
        // Clumps and streaks in the hanging hair.
        fill(hairMid, alpha = 0.85f) {
            moveTo(0.255f, 0.42f)
            quadTo(0.22f, 0.62f, 0.23f, 0.86f)
            lineTo(0.30f, 0.82f)
            quadTo(0.275f, 0.60f, 0.30f, 0.42f)
            close()
        }
        fill(hairMid, alpha = 0.8f) {
            moveTo(0.72f, 0.42f)
            quadTo(0.775f, 0.62f, 0.77f, 0.88f)
            lineTo(0.70f, 0.84f)
            quadTo(0.73f, 0.62f, 0.69f, 0.44f)
            close()
        }
        line(0.27f, 0.36f, 0.24f, 0.78f, hairHi, 0.020f, alpha = 0.55f)
        line(0.31f, 0.32f, 0.28f, 0.86f, DeadOfWinterArtPalette.C_FF735530, 0.016f, alpha = 0.55f)
        line(0.72f, 0.34f, 0.76f, 0.82f, hairHi, 0.018f, alpha = 0.5f)
        line(0.68f, 0.32f, 0.71f, 0.88f, DeadOfWinterArtPalette.C_FF735530, 0.015f, alpha = 0.5f)

        // Worn coat shoulders.
        fill(coatDark) {
            moveTo(0.08f, 0.98f)
            lineTo(0.16f, 0.84f)
            quadTo(0.25f, 0.75f, 0.38f, 0.735f)
            lineTo(0.62f, 0.735f)
            quadTo(0.75f, 0.75f, 0.84f, 0.84f)
            lineTo(0.92f, 0.98f)
            close()
        }
        fill(coat) {
            moveTo(0.15f, 0.98f)
            lineTo(0.21f, 0.85f)
            quadTo(0.29f, 0.79f, 0.38f, 0.775f)
            lineTo(0.42f, 0.86f)
            lineTo(0.36f, 0.98f)
            close()
        }
        fill(DeadOfWinterArtPalette.C_FF302C22) {
            moveTo(0.60f, 0.98f)
            lineTo(0.62f, 0.79f)
            lineTo(0.72f, 0.80f)
            quadTo(0.79f, 0.85f, 0.84f, 0.98f)
            close()
        }
        // Worn lapels and collar.
        outline(DeadOfWinterArtPalette.C_FF5E5644, 0.020f, alpha = 0.75f) {
            moveTo(0.29f, 0.80f)
            lineTo(0.36f, 0.86f)
            lineTo(0.32f, 0.95f)
        }
        outline(DeadOfWinterArtPalette.C_FF5E5644, 0.018f, alpha = 0.65f) {
            moveTo(0.71f, 0.81f)
            lineTo(0.65f, 0.87f)
        }
        // Dirt smears on the coat.
        oval(0.26f, 0.88f, 0.055f, 0.035f, DeadOfWinterArtPalette.C_FF1A1813, alpha = 0.5f)
        oval(0.74f, 0.90f, 0.060f, 0.040f, DeadOfWinterArtPalette.C_FF1A1813, alpha = 0.5f)

        // Thin neck with straining tendons.
        roundRect(0.43f, 0.63f, 0.15f, 0.17f, 0.045f, color = DeadOfWinterArtPalette.C_FF686652)
        oval(0.50f, 0.74f, 0.07f, 0.035f, deep, alpha = 0.6f)
        line(0.47f, 0.65f, 0.46f, 0.72f, DeadOfWinterArtPalette.C_FF4D4B3E, 0.013f, alpha = 0.7f)
        line(0.53f, 0.65f, 0.54f, 0.72f, DeadOfWinterArtPalette.C_FF4D4B3E, 0.013f, alpha = 0.7f)

        // Gaunt, long face.
        fill(skin) {
            moveTo(0.315f, 0.39f)
            quadTo(0.305f, 0.20f, 0.50f, 0.175f)
            quadTo(0.695f, 0.20f, 0.685f, 0.39f)
            quadTo(0.71f, 0.51f, 0.652f, 0.61f)
            quadTo(0.618f, 0.74f, 0.50f, 0.79f)
            quadTo(0.382f, 0.74f, 0.348f, 0.61f)
            quadTo(0.29f, 0.51f, 0.315f, 0.39f)
            close()
        }
        // Right shadow plane.
        fill(skinShadow, alpha = 0.52f) {
            moveTo(0.59f, 0.19f)
            quadTo(0.695f, 0.24f, 0.685f, 0.39f)
            quadTo(0.71f, 0.51f, 0.652f, 0.61f)
            quadTo(0.618f, 0.74f, 0.50f, 0.79f)
            quadTo(0.61f, 0.70f, 0.625f, 0.58f)
            quadTo(0.65f, 0.42f, 0.59f, 0.19f)
            close()
        }
        // Forehead highlight and gaunt cheek hollows.
        oval(0.44f, 0.30f, 0.09f, 0.05f, skinLight, alpha = 0.55f)
        oval(0.37f, 0.575f, 0.045f, 0.075f, skinShadow, alpha = 0.65f)
        oval(0.635f, 0.57f, 0.045f, 0.075f, skinShadow, alpha = 0.55f)
        outline(skinShadow, 0.016f, alpha = 0.75f) {
            moveTo(0.34f, 0.50f)
            quadTo(0.37f, 0.54f, 0.41f, 0.535f)
        }
        outline(skinShadow, 0.016f, alpha = 0.7f) {
            moveTo(0.66f, 0.50f)
            quadTo(0.63f, 0.54f, 0.59f, 0.535f)
        }
        // Prominent cheekbones.
        line(0.35f, 0.49f, 0.405f, 0.505f, skinLight, 0.018f, alpha = 0.8f)
        line(0.65f, 0.49f, 0.595f, 0.505f, skinLight, 0.016f, alpha = 0.65f)
        // Temple hollows.
        oval(0.33f, 0.40f, 0.028f, 0.05f, skinShadow, alpha = 0.55f)
        oval(0.67f, 0.40f, 0.028f, 0.05f, skinShadow, alpha = 0.45f)

        // Thin, sparse brows.
        outline(DeadOfWinterArtPalette.C_FF3E3226, 0.015f, alpha = 0.85f) {
            moveTo(0.335f, 0.415f)
            quadTo(0.40f, 0.385f, 0.478f, 0.41f)
        }
        outline(DeadOfWinterArtPalette.C_FF3E3226, 0.015f, alpha = 0.85f) {
            moveTo(0.665f, 0.415f)
            quadTo(0.60f, 0.385f, 0.522f, 0.41f)
        }
        // Forehead furrows.
        outline(skinShadow, 0.012f, alpha = 0.65f) {
            moveTo(0.41f, 0.325f)
            quadTo(0.50f, 0.338f, 0.59f, 0.325f)
        }

        // Hollow dark eye sockets with dim, tired eyes.
        fill(deep) {
            moveTo(0.33f, 0.468f)
            quadTo(0.368f, 0.398f, 0.455f, 0.41f)
            quadTo(0.505f, 0.43f, 0.502f, 0.478f)
            quadTo(0.475f, 0.532f, 0.398f, 0.532f)
            quadTo(0.342f, 0.522f, 0.33f, 0.468f)
            close()
        }
        fill(deep) {
            moveTo(0.53f, 0.462f)
            quadTo(0.57f, 0.398f, 0.648f, 0.408f)
            quadTo(0.70f, 0.43f, 0.69f, 0.48f)
            quadTo(0.662f, 0.532f, 0.598f, 0.526f)
            quadTo(0.545f, 0.512f, 0.53f, 0.462f)
            close()
        }
        // Dim bleary eyeballs.
        oval(0.408f, 0.468f, 0.036f, 0.027f, DeadOfWinterArtPalette.C_FFB5AE8E)
        oval(0.606f, 0.465f, 0.033f, 0.025f, DeadOfWinterArtPalette.C_FFA8A282)
        circle(0.417f, 0.474f, 0.015f, DeadOfWinterArtPalette.C_FF2A261C)
        circle(0.598f, 0.472f, 0.014f, DeadOfWinterArtPalette.C_FF2A261C)
        circle(0.408f, 0.461f, 0.006f, DeadOfWinterArtPalette.C_FFE4DFC4, alpha = 0.8f)
        circle(0.591f, 0.459f, 0.005f, DeadOfWinterArtPalette.C_FFE4DFC4, alpha = 0.7f)
        // Dark sagging under-eyes.
        outline(skinShadow, 0.016f, alpha = 0.85f) {
            moveTo(0.35f, 0.535f)
            quadTo(0.41f, 0.575f, 0.48f, 0.542f)
        }
        outline(skinShadow, 0.015f, alpha = 0.8f) {
            moveTo(0.56f, 0.538f)
            quadTo(0.62f, 0.57f, 0.672f, 0.533f)
        }

        // Long narrow nose.
        fill(skinShadow, alpha = 0.85f) {
            moveTo(0.487f, 0.475f)
            lineTo(0.513f, 0.475f)
            lineTo(0.545f, 0.60f)
            quadTo(0.515f, 0.625f, 0.492f, 0.618f)
            quadTo(0.475f, 0.57f, 0.487f, 0.475f)
            close()
        }
        line(0.497f, 0.49f, 0.50f, 0.595f, skinLight, 0.013f, alpha = 0.8f)
        oval(0.479f, 0.615f, 0.020f, 0.013f, DeadOfWinterArtPalette.C_FF1C1A13)
        oval(0.521f, 0.615f, 0.020f, 0.013f, DeadOfWinterArtPalette.C_FF1C1A13)

        // Slack open mouth with uneven teeth and drool.
        fill(lip) {
            moveTo(0.385f, 0.675f)
            quadTo(0.50f, 0.64f, 0.615f, 0.675f)
            quadTo(0.635f, 0.735f, 0.565f, 0.768f)
            quadTo(0.50f, 0.785f, 0.435f, 0.768f)
            quadTo(0.365f, 0.735f, 0.385f, 0.675f)
            close()
        }
        fill(DeadOfWinterArtPalette.C_FF190E0E) {
            moveTo(0.402f, 0.692f)
            quadTo(0.50f, 0.665f, 0.598f, 0.692f)
            quadTo(0.618f, 0.736f, 0.56f, 0.754f)
            quadTo(0.50f, 0.77f, 0.44f, 0.754f)
            quadTo(0.382f, 0.736f, 0.402f, 0.692f)
            close()
        }
        // Upper uneven teeth, one missing gap.
        polygon(listOf(0.425f, 0.688f, 0.458f, 0.684f, 0.458f, 0.72f, 0.43f, 0.718f), tooth)
        polygon(listOf(0.468f, 0.682f, 0.498f, 0.68f, 0.498f, 0.726f, 0.47f, 0.724f), DeadOfWinterArtPalette.C_FFDED4B2)
        polygon(listOf(0.538f, 0.682f, 0.57f, 0.686f, 0.566f, 0.72f, 0.536f, 0.722f), DeadOfWinterArtPalette.C_FFC7BC9A)
        // Lower small tooth.
        polygon(listOf(0.47f, 0.749f, 0.502f, 0.738f, 0.504f, 0.764f, 0.474f, 0.766f), DeadOfWinterArtPalette.C_FFBFB594)
        // Drooping lower lip highlight.
        outline(DeadOfWinterArtPalette.C_FF7E5D55, 0.012f, alpha = 0.7f) {
            moveTo(0.43f, 0.766f)
            quadTo(0.50f, 0.786f, 0.57f, 0.764f)
        }
        // Dark drool sliding off the lip.
        line(0.585f, 0.72f, 0.598f, 0.80f, DeadOfWinterArtPalette.C_FF2B1F22, 0.015f, alpha = 0.8f)
        circle(0.60f, 0.815f, 0.012f, DeadOfWinterArtPalette.C_FF2B1F22, alpha = 0.85f)
        // Gaunt mouth creases.
        outline(skinShadow, 0.015f, alpha = 0.85f) {
            moveTo(0.40f, 0.61f)
            quadTo(0.36f, 0.65f, 0.35f, 0.70f)
        }
        outline(skinShadow, 0.015f, alpha = 0.8f) {
            moveTo(0.60f, 0.61f)
            quadTo(0.64f, 0.65f, 0.65f, 0.70f)
        }

        // Stringy hair hanging in front of the temples and shoulders.
        fill(hairMid) {
            moveTo(0.30f, 0.24f)
            quadTo(0.245f, 0.45f, 0.255f, 0.72f)
            lineTo(0.275f, 0.90f)
            lineTo(0.315f, 0.86f)
            quadTo(0.29f, 0.62f, 0.33f, 0.40f)
            quadTo(0.345f, 0.30f, 0.34f, 0.22f)
            close()
        }
        fill(hairBase) {
            moveTo(0.335f, 0.22f)
            quadTo(0.30f, 0.40f, 0.315f, 0.60f)
            lineTo(0.30f, 0.78f)
            lineTo(0.34f, 0.82f)
            quadTo(0.345f, 0.55f, 0.375f, 0.32f)
            close()
        }
        fill(hairMid) {
            moveTo(0.70f, 0.24f)
            quadTo(0.755f, 0.42f, 0.742f, 0.66f)
            lineTo(0.756f, 0.82f)
            lineTo(0.722f, 0.80f)
            lineTo(0.706f, 0.70f)
            lineTo(0.685f, 0.78f)
            quadTo(0.71f, 0.58f, 0.67f, 0.40f)
            quadTo(0.655f, 0.30f, 0.66f, 0.22f)
            close()
        }
        fill(hairBase) {
            moveTo(0.665f, 0.22f)
            quadTo(0.70f, 0.40f, 0.685f, 0.58f)
            lineTo(0.70f, 0.72f)
            lineTo(0.668f, 0.78f)
            quadTo(0.655f, 0.55f, 0.625f, 0.32f)
            close()
        }
        // Wisps crossing the forehead.
        outline(hairBase, 0.020f) {
            moveTo(0.42f, 0.20f)
            quadTo(0.36f, 0.30f, 0.365f, 0.44f)
        }
        outline(hairMid, 0.012f) {
            moveTo(0.435f, 0.20f)
            quadTo(0.50f, 0.25f, 0.565f, 0.24f)
            quadTo(0.62f, 0.235f, 0.65f, 0.30f)
        }
        outline(hairBase, 0.014f) {
            moveTo(0.48f, 0.185f)
            quadTo(0.56f, 0.205f, 0.60f, 0.27f)
        }
        // Loose stringy locks falling across the brow and cheeks.
        outline(hairBase, 0.016f) {
            moveTo(0.40f, 0.21f)
            quadTo(0.36f, 0.36f, 0.39f, 0.52f)
            quadTo(0.40f, 0.60f, 0.37f, 0.68f)
        }
        outline(hairMid, 0.010f) {
            moveTo(0.60f, 0.22f)
            quadTo(0.65f, 0.34f, 0.635f, 0.48f)
            quadTo(0.63f, 0.56f, 0.66f, 0.62f)
        }
        outline(hairBase, 0.012f) {
            moveTo(0.52f, 0.175f)
            quadTo(0.55f, 0.26f, 0.535f, 0.33f)
        }
        // Stringy highlights.
        line(0.285f, 0.34f, 0.27f, 0.72f, hairHi, 0.014f, alpha = 0.75f)
        line(0.315f, 0.44f, 0.31f, 0.80f, DeadOfWinterArtPalette.C_FF735530, 0.012f, alpha = 0.7f)
        line(0.355f, 0.30f, 0.335f, 0.54f, hairHi, 0.012f, alpha = 0.65f)
        line(0.72f, 0.34f, 0.735f, 0.72f, hairHi, 0.013f, alpha = 0.7f)
        line(0.69f, 0.44f, 0.70f, 0.80f, DeadOfWinterArtPalette.C_FF735530, 0.012f, alpha = 0.65f)
        line(0.655f, 0.30f, 0.672f, 0.54f, hairHi, 0.011f, alpha = 0.6f)
        line(0.42f, 0.225f, 0.385f, 0.34f, DeadOfWinterArtPalette.C_FF735530, 0.011f, alpha = 0.7f)

        // Grime on cheek and brow, and dried blood at the mouth corner.
        oval(0.60f, 0.33f, 0.040f, 0.020f, DeadOfWinterArtPalette.C_FF3B3A2E, alpha = 0.35f)
        oval(0.385f, 0.635f, 0.028f, 0.035f, DeadOfWinterArtPalette.C_FF3B3A2E, alpha = 0.35f)
        oval(0.405f, 0.705f, 0.020f, 0.030f, DeadOfWinterArtPalette.C_FF5A2226, alpha = 0.65f)
        line(0.392f, 0.70f, 0.372f, 0.755f, DeadOfWinterArtPalette.C_FF5A2226, 0.012f, alpha = 0.65f)
        // Extra forehead furrows for the gaunt brow.
        outline(skinShadow, 0.011f, alpha = 0.55f) {
            moveTo(0.43f, 0.285f)
            quadTo(0.50f, 0.296f, 0.57f, 0.285f)
        }
        // Hollow at the temple and under the cheekbone.
        oval(0.345f, 0.45f, 0.022f, 0.045f, skinShadow, alpha = 0.55f)
        oval(0.655f, 0.45f, 0.022f, 0.045f, skinShadow, alpha = 0.45f)

        printWear(seed = 73, dark = DeadOfWinterArtPalette.C_FF150B11, light = DeadOfWinterArtPalette.C_FFE2D4C0, count = 26)
    }
    punchboardGlaze(DeadOfWinterArtPalette.C_FFCDB5BE)
}

// ---------------------------------------------------------------------------------------------
// BARRICADE — weathered pale demo planks strapped with navy metal bands and iron nails
// ---------------------------------------------------------------------------------------------

private fun TokenCanvas.drawBarricade() {
    val plank = DeadOfWinterArtPalette.C_FFC8C2AF
    val plankLight = DeadOfWinterArtPalette.C_FFD8D2BF
    val plankShade = DeadOfWinterArtPalette.C_FF958E7C
    val bareWood = DeadOfWinterArtPalette.C_FF8A7258
    val bareWoodDark = DeadOfWinterArtPalette.C_FF665240
    val grain = DeadOfWinterArtPalette.C_FF8E8672
    val crack = DeadOfWinterArtPalette.C_FF3E362B
    val gap = DeadOfWinterArtPalette.C_FF121922
    val strap = DeadOfWinterArtPalette.C_FF182432
    val strapMid = DeadOfWinterArtPalette.C_FF223448
    val strapHi = DeadOfWinterArtPalette.C_FF57728A
    val strapDark = DeadOfWinterArtPalette.C_FF0C131B
    val nail = DeadOfWinterArtPalette.C_FF171D24
    val nailHi = DeadOfWinterArtPalette.C_FF8495A2

    punchboardBase(
        rimEdge = DeadOfWinterArtPalette.C_FF24241F,
        rimFace = DeadOfWinterArtPalette.C_FF3F3B32,
        rimHi = DeadOfWinterArtPalette.C_FFBDB3A0,
    )
    clipFace {
        // Deep slate backdrop showing through the plank gaps.
        circleBrush(
            0.5f, 0.5f, 0.66f,
            Brush.radialGradient(
                colors = listOf(DeadOfWinterArtPalette.C_FF2A3644, DeadOfWinterArtPalette.C_FF1D2632, DeadOfWinterArtPalette.C_FF11161E),
                center = pt(0.45f, 0.40f),
                radius = len(0.66f),
            ),
        )

        // Three horizontal weathered planks filling the token face.
        fun drawPlank(top: Float, bottom: Float, base: Color, light: Color, shade: Color, seedOffset: Int) {
            val left = 0.04f
            val right = 0.96f
            // Dark contact shadow under the plank.
            fill(DeadOfWinterArtPalette.C_FF090C11, alpha = 0.75f) {
                moveTo(left, bottom + 0.024f)
                lineTo(left, bottom + 0.004f)
                lineTo(right, bottom + 0.004f)
                lineTo(right, bottom + 0.024f)
                close()
            }
            // Plank body with slightly ragged edges.
            fill(base) {
                moveTo(left, top + 0.012f)
                lineTo(0.20f, top)
                lineTo(0.46f, top + 0.012f)
                lineTo(0.70f, top)
                lineTo(right, top + 0.010f)
                lineTo(right, bottom - 0.010f)
                lineTo(0.74f, bottom)
                lineTo(0.50f, bottom - 0.010f)
                lineTo(0.26f, bottom)
                lineTo(left, bottom - 0.008f)
                close()
            }
            // Upper lit edge strip.
            fill(light, alpha = 0.85f) {
                moveTo(left, top + 0.012f)
                lineTo(0.20f, top)
                lineTo(0.46f, top + 0.012f)
                lineTo(0.70f, top)
                lineTo(right, top + 0.010f)
                lineTo(right, top + 0.05f)
                lineTo(0.70f, top + 0.045f)
                lineTo(0.46f, top + 0.055f)
                lineTo(0.20f, top + 0.045f)
                lineTo(left, top + 0.055f)
                close()
            }
            // Lower shaded strip.
            fill(shade, alpha = 0.65f) {
                moveTo(left, bottom - 0.065f)
                lineTo(0.26f, bottom - 0.058f)
                lineTo(0.50f, bottom - 0.066f)
                lineTo(0.74f, bottom - 0.058f)
                lineTo(right, bottom - 0.064f)
                lineTo(right, bottom - 0.010f)
                lineTo(0.74f, bottom)
                lineTo(0.50f, bottom - 0.010f)
                lineTo(0.26f, bottom)
                lineTo(left, bottom - 0.008f)
                close()
            }
            // Expressive horizontal wood grain.
            outline(grain, 0.011f, alpha = 0.72f) {
                moveTo(0.10f, top + 0.085f)
                quadTo(0.34f, top + 0.068f, 0.56f, top + 0.088f)
                quadTo(0.76f, top + 0.104f, 0.92f, top + 0.082f)
            }
            outline(grain, 0.010f, alpha = 0.6f) {
                moveTo(0.08f, top + 0.145f)
                quadTo(0.32f, top + 0.132f, 0.52f, top + 0.152f)
                quadTo(0.74f, top + 0.168f, 0.93f, top + 0.148f)
            }
            outline(DeadOfWinterArtPalette.C_FF6F6756, 0.009f, alpha = 0.5f) {
                moveTo(0.14f, top + 0.185f)
                quadTo(0.40f, top + 0.172f, 0.66f, top + 0.19f)
            }
            // Grain knots.
            oval(0.27f, top + 0.12f, 0.045f, 0.017f, DeadOfWinterArtPalette.C_FFA59C86, alpha = 0.85f)
            oval(0.27f, top + 0.12f, 0.021f, 0.008f, DeadOfWinterArtPalette.C_FF6E6654, alpha = 0.75f)
            oval(0.72f, top + 0.095f, 0.036f, 0.013f, DeadOfWinterArtPalette.C_FFA59C86, alpha = 0.8f)
            // Chipped paint showing bare timber.
            val chips = listOf(
                listOf(0.15f, top + 0.10f, 0.21f, top + 0.075f, 0.24f, top + 0.11f, 0.20f, top + 0.14f, 0.155f, top + 0.135f),
                listOf(0.60f, top + 0.155f, 0.66f, top + 0.13f, 0.70f, top + 0.16f, 0.66f, top + 0.19f, 0.61f, top + 0.185f),
                listOf(0.40f, top + 0.06f, 0.44f, top + 0.045f, 0.46f, top + 0.07f, 0.42f, top + 0.085f),
                listOf(0.78f, top + 0.16f, 0.83f, top + 0.145f, 0.86f, top + 0.17f, 0.82f, top + 0.195f),
                listOf(0.09f, top + 0.165f, 0.125f, top + 0.15f, 0.14f, top + 0.175f, 0.10f, top + 0.19f),
            )
            chips.forEachIndexed { idx, pts ->
                when ((idx + seedOffset) % 3) {
                    0 -> polygon(pts, bareWoodDark, alpha = 0.85f)
                    1 -> polygon(pts, DeadOfWinterArtPalette.C_FF9A8A70, alpha = 0.9f)
                    else -> polygon(pts, bareWood, alpha = 0.92f)
                }
            }
            // Paint edge highlights beside chips.
            polygon(
                listOf(0.152f, top + 0.10f, 0.21f, top + 0.073f, 0.21f, top + 0.083f, 0.16f, top + 0.11f),
                DeadOfWinterArtPalette.C_FFE7E1CF, alpha = 0.8f,
            )
            polygon(
                listOf(0.44f, top + 0.045f, 0.46f, top + 0.07f, 0.448f, top + 0.074f, 0.43f, top + 0.052f),
                DeadOfWinterArtPalette.C_FFE7E1CF, alpha = 0.75f,
            )
            // Cracks and scratches.
            line(0.55f, top + 0.02f, 0.52f, top + 0.095f, crack, 0.010f, alpha = 0.75f)
            line(0.52f, top + 0.095f, 0.545f, top + 0.135f, crack, 0.008f, alpha = 0.65f)
            line(0.33f, top + 0.195f, 0.47f, top + 0.165f, DeadOfWinterArtPalette.C_FF6A6151, 0.010f, alpha = 0.55f)
            line(0.64f, top + 0.045f, 0.80f, top + 0.07f, DeadOfWinterArtPalette.C_FFEAE4D2, 0.009f, alpha = 0.55f)
            line(0.18f, top + 0.195f, 0.30f, top + 0.18f, DeadOfWinterArtPalette.C_FFEAE4D2, 0.008f, alpha = 0.5f)
            line(0.84f, top + 0.10f, 0.88f, top + 0.15f, DeadOfWinterArtPalette.C_FF6A6151, 0.010f, alpha = 0.5f)
            // Chipped-out notches along the plank edges.
            polygon(
                listOf(0.18f, top + 0.004f, 0.22f, top + 0.002f, 0.208f, top + 0.040f, 0.186f, top + 0.030f),
                bareWood, alpha = 0.9f,
            )
            polygon(
                listOf(0.655f, bottom - 0.002f, 0.705f, bottom - 0.004f, 0.688f, bottom - 0.042f, 0.668f, bottom - 0.030f),
                bareWoodDark, alpha = 0.88f,
            )
            // Splintered gouge.
            line(0.70f, top + 0.15f, 0.77f, top + 0.115f, bareWoodDark, 0.014f, alpha = 0.7f)
            line(0.77f, top + 0.115f, 0.80f, top + 0.13f, bareWood, 0.009f, alpha = 0.75f)
            // Grime near the edges.
            oval(0.12f, top + 0.13f, 0.05f, 0.025f, DeadOfWinterArtPalette.C_FF5A5242, alpha = 0.30f)
            oval(0.88f, top + 0.18f, 0.06f, 0.030f, DeadOfWinterArtPalette.C_FF5A5242, alpha = 0.28f)
            oval(0.50f, top + 0.08f, 0.09f, 0.022f, DeadOfWinterArtPalette.C_FF6A6250, alpha = 0.22f)
        }

        drawPlank(0.155f, 0.365f, DeadOfWinterArtPalette.C_FFC3BCA8, plankLight, plankShade, 0)
        drawPlank(0.395f, 0.605f, DeadOfWinterArtPalette.C_FFBDB6A1, DeadOfWinterArtPalette.C_FFD2CCB8, plankShade, 1)
        drawPlank(0.635f, 0.845f, DeadOfWinterArtPalette.C_FFC6BFAB, DeadOfWinterArtPalette.C_FFDBD5C2, plankShade, 2)

        // Dark seam lines emphasizing plank separation.
        line(0.06f, 0.380f, 0.94f, 0.380f, gap, 0.016f, alpha = 0.85f)
        line(0.06f, 0.620f, 0.94f, 0.620f, gap, 0.016f, alpha = 0.85f)

        // Horizontal navy-slate metal straps bolted across the planks.
        fun drawStrap(top: Float, height: Float) {
            val bottom = top + height
            // Drop shadow under the strap.
            fill(DeadOfWinterArtPalette.C_FF070B11, alpha = 0.75f) {
                moveTo(0.02f, top + 0.018f)
                lineTo(0.98f, top + 0.018f)
                lineTo(0.98f, bottom + 0.022f)
                lineTo(0.02f, bottom + 0.022f)
                close()
            }
            // Strap body and mid band.
            fill(strap) {
                moveTo(0.02f, top)
                lineTo(0.98f, top)
                lineTo(0.98f, bottom)
                lineTo(0.02f, bottom)
                close()
            }
            fill(strapMid, alpha = 0.9f) {
                moveTo(0.02f, top + 0.014f)
                lineTo(0.98f, top + 0.014f)
                lineTo(0.98f, bottom - 0.016f)
                lineTo(0.02f, bottom - 0.016f)
                close()
            }
            line(0.04f, top + 0.008f, 0.96f, top + 0.008f, strapHi, 0.012f, alpha = 0.9f)
            line(0.04f, bottom - 0.008f, 0.96f, bottom - 0.008f, strapDark, 0.014f, alpha = 0.95f)
            // Worn scratches on the metal.
            line(0.22f, top + 0.02f, 0.36f, top + 0.02f, strapHi, 0.006f, alpha = 0.45f)
            line(0.56f, bottom - 0.03f, 0.72f, bottom - 0.03f, strapHi, 0.006f, alpha = 0.4f)
            line(0.44f, top + 0.038f, 0.52f, top + 0.038f, strapDark, 0.007f, alpha = 0.6f)
            // Rivets.
            val rivets = listOf(0.185f, 0.345f, 0.50f, 0.655f, 0.815f)
            for (rx in rivets) {
                val ry = top + height * 0.52f
                circle(rx, ry + 0.006f, 0.030f, DeadOfWinterArtPalette.C_FF0A1017, alpha = 0.85f)
                circle(rx, ry, 0.024f, DeadOfWinterArtPalette.C_FF2C3C4D)
                circle(rx, ry, 0.016f, DeadOfWinterArtPalette.C_FF6C8396)
                circle(rx - 0.006f, ry - 0.006f, 0.007f, DeadOfWinterArtPalette.C_FFC6D5E0, alpha = 0.9f)
                circle(rx + 0.008f, ry + 0.010f, 0.004f, DeadOfWinterArtPalette.C_FF2A2118, alpha = 0.7f)
            }
            // Rust bleed at a couple of rivets.
            oval(0.345f, bottom + 0.004f, 0.025f, 0.010f, DeadOfWinterArtPalette.C_FF7A4A2A, alpha = 0.55f)
            oval(0.655f, bottom + 0.004f, 0.022f, 0.009f, DeadOfWinterArtPalette.C_FF7A4A2A, alpha = 0.45f)
        }

        drawStrap(0.244f, 0.092f)
        drawStrap(0.678f, 0.086f)

        // Iron nails driven into the plank ends.
        fun drawNail(px: Float, py: Float, r: Float = 0.030f) {
            circle(px + 0.004f, py + 0.006f, r * 1.15f, DeadOfWinterArtPalette.C_FF211B14, alpha = 0.55f)
            circle(px, py, r, DeadOfWinterArtPalette.C_FF3B342B)
            circle(px, py, r * 0.72f, nail)
            arc(px, py, r * 0.68f, 205f, 100f, nailHi, r * 0.22f, alpha = 0.9f)
            circle(px - r * 0.28f, py - r * 0.30f, r * 0.22f, DeadOfWinterArtPalette.C_FFC9D3DB, alpha = 0.65f)
            ring(px, py, r * 1.15f, r * 0.22f, DeadOfWinterArtPalette.C_FF7A4B2C, alpha = 0.35f)
        }
        drawNail(0.215f, 0.200f)
        drawNail(0.790f, 0.202f)
        drawNail(0.185f, 0.475f, 0.026f)
        drawNail(0.815f, 0.520f, 0.026f)
        drawNail(0.245f, 0.535f, 0.024f)
        drawNail(0.760f, 0.480f, 0.024f)
        drawNail(0.275f, 0.800f)
        drawNail(0.740f, 0.798f)

        // Grime, wear and scratches across the whole face.
        line(0.16f, 0.42f, 0.30f, 0.46f, DeadOfWinterArtPalette.C_FFEDE7D6, 0.010f, alpha = 0.45f)
        line(0.70f, 0.59f, 0.88f, 0.64f, DeadOfWinterArtPalette.C_FFEDE7D6, 0.010f, alpha = 0.40f)
        line(0.20f, 0.66f, 0.12f, 0.74f, DeadOfWinterArtPalette.C_FF59513F, 0.012f, alpha = 0.45f)
        line(0.82f, 0.40f, 0.90f, 0.48f, DeadOfWinterArtPalette.C_FF59513F, 0.012f, alpha = 0.45f)
        // Chipped print / scuffs along the outer face edge.
        arc(0.5f, 0.5f, 0.405f, 148f, 16f, DeadOfWinterArtPalette.C_FFE3D9C2, 0.016f, alpha = 0.55f)
        arc(0.5f, 0.5f, 0.405f, 34f, 13f, DeadOfWinterArtPalette.C_FFE3D9C2, 0.014f, alpha = 0.45f)
        arc(0.5f, 0.5f, 0.418f, 232f, 20f, DeadOfWinterArtPalette.C_FF0B1118, 0.018f, alpha = 0.55f)
        arc(0.5f, 0.5f, 0.414f, 14f, 24f, DeadOfWinterArtPalette.C_FF0B1118, 0.016f, alpha = 0.45f)
        circle(0.655f, 0.375f, 0.025f, DeadOfWinterArtPalette.C_FF2A2B28, alpha = 0.45f)
        circle(0.305f, 0.628f, 0.022f, DeadOfWinterArtPalette.C_FF2A2B28, alpha = 0.42f)
        // Grime pooled at the lower edge of the printed face.
        fill(DeadOfWinterArtPalette.C_FF1A1A16, alpha = 0.32f) {
            moveTo(0.26f, 0.88f)
            quadTo(0.42f, 0.83f, 0.56f, 0.855f)
            quadTo(0.72f, 0.88f, 0.88f, 0.80f)
            lineTo(0.92f, 0.92f)
            lineTo(0.30f, 0.98f)
            close()
        }

        printWear(seed = 97, dark = DeadOfWinterArtPalette.C_FF1B1A16, light = DeadOfWinterArtPalette.C_FFF2ECDD, count = 34)
    }
    punchboardGlaze(DeadOfWinterArtPalette.C_FFBDB3A0)
}
