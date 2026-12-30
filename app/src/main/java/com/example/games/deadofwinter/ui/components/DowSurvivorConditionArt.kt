package com.example.games.deadofwinter.ui.components

import com.example.core.theme.DeadOfWinterArtPalette

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import com.example.R
import com.example.core.ui.AsyncDrawableImage
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.theme.DeadOfWinterPalette
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Illustrated round punchboard condition tokens for Dead of Winter survivors.
 *
 * Both marks follow the physical status tokens: an ivory cardboard disc with a warm beveled rim,
 * a soft drop shadow and a translucent gloss crescent.
 *  - Bleed: saturated crimson blood drop printed on the disc with a pale skull face carved into
 *    the drop, glossy highlight, ink cracks and fine blood splatter.
 *  - Frostbite: dark indigo/navy six-arm snowflake crystal with inner ice veins, a faceted jewel
 *    core, pale frost aura and glinting ice shards.
 *
 * All geometry is authored in a normalized 0..1 design square centered and scaled by the canvas's
 * min dimension. Paths, brushes and strokes are built once per composition and cached; draw
 * passes only issue draw calls. The canvas outside the round token stays transparent.
 */

@Composable
fun DowBleedArt(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    AsyncDrawableImage(
        resId = R.drawable.img_dow_token_bleed,
        contentDescription = "Bleeding wound token",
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
fun DowFrostbiteArt(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    AsyncDrawableImage(
        resId = R.drawable.img_dow_token_frostbite,
        contentDescription = "Frostbite token",
        contentScale = ContentScale.Crop,
        placeholderColor = Color.Transparent,
        targetWidthDp = size,
        targetHeightDp = size,
        modifier = modifier
            .size(size)
            .clip(CircleShape),
    )
}

private fun DrawScope.drawNormalized(geometry: ConditionTokenGeometry) {
    val side = this.size.minDimension
    if (side <= 0f) return
    val dx = (this.size.width - side) * 0.5f
    val dy = (this.size.height - side) * 0.5f
    withTransform({
        translate(dx, dy)
        scale(side, side, pivot = Offset.Zero)
    }) {
        geometry.draw(this)
    }
}

private interface ConditionTokenGeometry {
    fun draw(scope: DrawScope)
}

// =============================================================================================
// Shared punchboard disc: soft shadow, beveled metallic rim, ivory field and gloss overlay
// =============================================================================================

private class PunchboardDisc {

    private val fieldBrush = Brush.radialGradient(
        colorStops = arrayOf(
            0.00f to DeadOfWinterArtPalette.C_FFFFFEF8,
            0.30f to DeadOfWinterArtPalette.C_FFF9F2E3,
            0.68f to DeadOfWinterArtPalette.C_FFEDE2CB,
            1.00f to DeadOfWinterArtPalette.C_FFD2C4A5,
        ),
        center = Offset(0.35f, 0.29f),
        radius = 0.80f,
    )

    private val rimBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to DeadOfWinterArtPalette.C_FFF0E2C0,
            0.30f to DeadOfWinterArtPalette.C_FFCBB891,
            0.58f to DeadOfWinterArtPalette.C_FF9A8763,
            0.80f to DeadOfWinterArtPalette.C_FFBEAA82,
            1.00f to DeadOfWinterArtPalette.C_FF776548,
        ),
        start = Offset(0.14f, 0.09f),
        end = Offset(0.86f, 0.93f),
    )

    private val rimLightStroke = Stroke(width = 0.020f, cap = StrokeCap.Round)
    private val rimShadeStroke = Stroke(width = 0.022f, cap = StrokeCap.Round)
    private val fieldSheenStroke = Stroke(width = 0.014f, cap = StrokeCap.Round)

    fun drawBase(scope: DrawScope) {
        // Soft cast shadow keeps the round token seated on both dark and parchment stock.
        scope.drawCircle(DeadOfWinterArtPalette.C_2B1A1209, radius = 0.456f, center = Offset(0.5f, 0.522f))
        scope.drawCircle(DeadOfWinterArtPalette.C_4D1A1209, radius = 0.442f, center = Offset(0.5f, 0.516f))

        // Dark pressed edge, then the warm beveled metallic rim.
        scope.drawCircle(DeadOfWinterArtPalette.C_FF3B3225, radius = 0.440f, center = Offset(0.5f, 0.5f))
        scope.drawCircle(brush = rimBrush, radius = 0.429f, center = Offset(0.5f, 0.5f))

        // Rim bevel: bright upper-left arc, shaded lower-right arc.
        scope.drawArc(
            color = DeadOfWinterArtPalette.C_FFFFF8E4,
            startAngle = 200f,
            sweepAngle = 54f,
            useCenter = false,
            topLeft = Offset(0.0785f, 0.0785f),
            size = Size(0.843f, 0.843f),
            alpha = 0.88f,
            style = rimLightStroke,
        )
        scope.drawArc(
            color = DeadOfWinterArtPalette.C_FF463A27,
            startAngle = 20f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = Offset(0.0785f, 0.0785f),
            size = Size(0.843f, 0.843f),
            alpha = 0.48f,
            style = rimShadeStroke,
        )

        // Inner groove and ivory printed field.
        scope.drawCircle(DeadOfWinterArtPalette.C_FF6C5B40, radius = 0.408f, center = Offset(0.5f, 0.5f))
        scope.drawCircle(brush = fieldBrush, radius = 0.395f, center = Offset(0.5f, 0.5f))

        // Rim casts a gentle shade onto the field's lower-right.
        scope.drawArc(
            color = DeadOfWinterArtPalette.C_FF8C7A5C,
            startAngle = 8f,
            sweepAngle = 84f,
            useCenter = false,
            topLeft = Offset(0.102f, 0.102f),
            size = Size(0.796f, 0.796f),
            alpha = 0.38f,
            style = fieldSheenStroke,
        )
    }

    fun drawGloss(scope: DrawScope) {
        // Translucent sheen across the upper-left of the ivory face.
        scope.drawArc(
            color = Color.White,
            startAngle = 204f,
            sweepAngle = 42f,
            useCenter = false,
            topLeft = Offset(0.124f, 0.124f),
            size = Size(0.752f, 0.752f),
            alpha = 0.34f,
            style = fieldSheenStroke,
        )
        scope.drawArc(
            color = Color.White,
            startAngle = 212f,
            sweepAngle = 26f,
            useCenter = false,
            topLeft = Offset(0.150f, 0.150f),
            size = Size(0.700f, 0.700f),
            alpha = 0.20f,
            style = fieldSheenStroke,
        )
    }
}

// =============================================================================================
// BLEED — ivory punchboard token printed with a crimson skull-in-drop and blood splatter
// =============================================================================================

private class BleedTokenGeometry : ConditionTokenGeometry {

    private val disc = PunchboardDisc()

    private val dropBrush = Brush.radialGradient(
        colorStops = arrayOf(
            0.00f to DeadOfWinterArtPalette.C_FFF9664E,
            0.30f to DeadOfWinterArtPalette.C_FFE43D31,
            0.58f to DeadOfWinterPalette.BiohazardCrimson,
            0.82f to DeadOfWinterArtPalette.C_FF9A1C1C,
            1.00f to DeadOfWinterArtPalette.C_FF641015,
        ),
        center = Offset(0.435f, 0.565f),
        radius = 0.39f,
    )

    private val glossBrush = Brush.linearGradient(
        colors = listOf(DeadOfWinterArtPalette.C_FFFFF4EF, DeadOfWinterArtPalette.C_D9FFCFC2),
        start = Offset(0.39f, 0.36f),
        end = Offset(0.44f, 0.56f),
    )

    private val boneBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to DeadOfWinterArtPalette.C_FFFFFEF7,
            0.48f to DeadOfWinterArtPalette.C_FFF7EFDB,
            1.00f to DeadOfWinterArtPalette.C_FFE3D4B4,
        ),
        start = Offset(0.42f, 0.44f),
        end = Offset(0.60f, 0.76f),
    )

    private val splatterBrush = Brush.linearGradient(
        colors = listOf(DeadOfWinterArtPalette.C_FFE54235, DeadOfWinterArtPalette.C_FFB52523),
        start = Offset(0.66f, 0.64f),
        end = Offset(0.75f, 0.77f),
    )

    // Main blood drop: tip near the top, full belly resting above the lower rim.
    private val dropPath = Path().apply {
        moveTo(0.488f, 0.222f)
        cubicTo(0.535f, 0.300f, 0.695f, 0.455f, 0.695f, 0.610f)
        cubicTo(0.695f, 0.716f, 0.610f, 0.790f, 0.500f, 0.790f)
        cubicTo(0.390f, 0.790f, 0.305f, 0.716f, 0.305f, 0.610f)
        cubicTo(0.305f, 0.455f, 0.440f, 0.308f, 0.488f, 0.222f)
        close()
    }

    private val dropShadowPath = Path().apply {
        moveTo(0.610f, 0.452f)
        cubicTo(0.676f, 0.512f, 0.706f, 0.566f, 0.700f, 0.624f)
        cubicTo(0.692f, 0.720f, 0.614f, 0.778f, 0.512f, 0.784f)
        cubicTo(0.596f, 0.752f, 0.646f, 0.692f, 0.652f, 0.612f)
        cubicTo(0.656f, 0.548f, 0.632f, 0.492f, 0.610f, 0.452f)
        close()
    }

    private val dropGlossPath = Path().apply {
        moveTo(0.388f, 0.553f)
        cubicTo(0.374f, 0.492f, 0.404f, 0.426f, 0.460f, 0.360f)
        cubicTo(0.438f, 0.418f, 0.418f, 0.470f, 0.418f, 0.516f)
        cubicTo(0.416f, 0.548f, 0.400f, 0.568f, 0.388f, 0.553f)
        close()
    }

    // Skull face cut into the drop: cranium, cheek pinch, squared jaw.
    private val skullPath = Path().apply {
        moveTo(0.500f, 0.442f)
        cubicTo(0.558f, 0.442f, 0.598f, 0.482f, 0.598f, 0.538f)
        cubicTo(0.598f, 0.575f, 0.580f, 0.602f, 0.562f, 0.620f)
        cubicTo(0.553f, 0.642f, 0.552f, 0.675f, 0.548f, 0.704f)
        cubicTo(0.545f, 0.728f, 0.526f, 0.740f, 0.500f, 0.740f)
        cubicTo(0.474f, 0.740f, 0.455f, 0.728f, 0.452f, 0.704f)
        cubicTo(0.448f, 0.675f, 0.447f, 0.642f, 0.438f, 0.620f)
        cubicTo(0.420f, 0.602f, 0.402f, 0.575f, 0.402f, 0.538f)
        cubicTo(0.402f, 0.482f, 0.442f, 0.442f, 0.500f, 0.442f)
        close()
    }

    // Warm shadow down the right cheek and jaw of the skull.
    private val skullShadePath = Path().apply {
        moveTo(0.560f, 0.462f)
        cubicTo(0.589f, 0.490f, 0.598f, 0.530f, 0.588f, 0.562f)
        cubicTo(0.578f, 0.594f, 0.560f, 0.611f, 0.554f, 0.634f)
        cubicTo(0.550f, 0.664f, 0.550f, 0.700f, 0.542f, 0.722f)
        cubicTo(0.558f, 0.700f, 0.566f, 0.664f, 0.570f, 0.632f)
        cubicTo(0.578f, 0.606f, 0.598f, 0.578f, 0.598f, 0.540f)
        cubicTo(0.598f, 0.506f, 0.584f, 0.478f, 0.560f, 0.462f)
        close()
    }

    // Hairline cracks spreading from the sockets and crown.
    private val skullCracksPath = Path().apply {
        moveTo(0.574f, 0.512f)
        lineTo(0.594f, 0.494f)
        lineTo(0.604f, 0.500f)
        moveTo(0.570f, 0.568f)
        lineTo(0.590f, 0.588f)
        lineTo(0.584f, 0.610f)
        moveTo(0.498f, 0.462f)
        lineTo(0.514f, 0.478f)
        lineTo(0.508f, 0.492f)
        moveTo(0.430f, 0.580f)
        lineTo(0.416f, 0.594f)
    }

    private val nosePath = Path().apply {
        moveTo(0.500f, 0.566f)
        cubicTo(0.510f, 0.580f, 0.516f, 0.592f, 0.514f, 0.602f)
        lineTo(0.500f, 0.593f)
        lineTo(0.486f, 0.602f)
        cubicTo(0.484f, 0.592f, 0.490f, 0.580f, 0.500f, 0.566f)
        close()
    }

    private val mouthPath = Path().apply {
        moveTo(0.452f, 0.652f)
        cubicTo(0.474f, 0.662f, 0.526f, 0.662f, 0.548f, 0.652f)
        lineTo(0.548f, 0.678f)
        cubicTo(0.526f, 0.690f, 0.474f, 0.690f, 0.452f, 0.678f)
        close()
    }

    // Four teeth: [left, top, right, bottom].
    private val teeth = floatArrayOf(
        0.459f, 0.655f, 0.476f, 0.683f,
        0.481f, 0.656f, 0.498f, 0.686f,
        0.502f, 0.656f, 0.519f, 0.686f,
        0.524f, 0.655f, 0.541f, 0.683f,
    )

    // Printed satellite drop and splatter: [x, y, radius, alpha, tone] (tone 0 crimson, 1 hot).
    private val splatterDots = floatArrayOf(
        0.716f, 0.502f, 0.021f, 0.95f, 0f,
        0.737f, 0.452f, 0.012f, 0.85f, 1f,
        0.686f, 0.396f, 0.014f, 0.85f, 0f,
        0.318f, 0.746f, 0.017f, 0.90f, 0f,
        0.286f, 0.700f, 0.010f, 0.80f, 1f,
        0.722f, 0.598f, 0.011f, 0.85f, 1f,
        0.310f, 0.438f, 0.012f, 0.80f, 0f,
        0.744f, 0.774f, 0.009f, 0.80f, 0f,
    )

    private val satelliteDropPath = Path().apply {
        moveTo(0.706f, 0.640f)
        cubicTo(0.724f, 0.674f, 0.742f, 0.704f, 0.742f, 0.726f)
        cubicTo(0.742f, 0.752f, 0.725f, 0.770f, 0.705f, 0.770f)
        cubicTo(0.685f, 0.770f, 0.668f, 0.752f, 0.668f, 0.726f)
        cubicTo(0.668f, 0.704f, 0.688f, 0.674f, 0.706f, 0.640f)
        close()
    }

    private val dropOutlineStroke = Stroke(width = 0.026f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val satelliteOutlineStroke = Stroke(width = 0.012f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val crackStroke = Stroke(width = 0.0075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val toothCorner = CornerRadius(0.0035f, 0.0035f)

    override fun draw(scope: DrawScope) {
        disc.drawBase(scope)

        // Fine printed blood splatter behind the drop.
        var i = 0
        while (i < splatterDots.size) {
            val tone = splatterDots[i + 4]
            scope.drawCircle(
                color = if (tone >= 0.5f) DeadOfWinterArtPalette.C_FFE04A3A else DeadOfWinterPalette.BiohazardCrimson,
                radius = splatterDots[i + 2],
                center = Offset(splatterDots[i], splatterDots[i + 1]),
                alpha = splatterDots[i + 3],
            )
            i += 5
        }

        // Satellite droplet printed to the lower-right of the drop.
        scope.drawPath(satelliteDropPath, DeadOfWinterArtPalette.C_FF5C0F13, style = satelliteOutlineStroke)
        scope.drawPath(satelliteDropPath, splatterBrush)
        scope.drawOval(
            color = DeadOfWinterArtPalette.C_FFFFE4DB,
            topLeft = Offset(0.679f, 0.706f),
            size = Size(0.020f, 0.030f),
            alpha = 0.72f,
        )

        // Main crimson drop.
        scope.drawPath(dropPath, DeadOfWinterArtPalette.C_FF4A0A0D, style = dropOutlineStroke)
        scope.drawPath(dropPath, dropBrush)
        scope.drawPath(dropShadowPath, DeadOfWinterArtPalette.C_FF580D11, alpha = 0.45f)
        scope.drawPath(dropGlossPath, glossBrush)
        scope.drawCircle(DeadOfWinterArtPalette.C_FFFFE9E2, radius = 0.022f, center = Offset(0.396f, 0.592f), alpha = 0.55f)
        // Thin hot rim light inside the lower-left curve.
        scope.drawArc(
            color = DeadOfWinterArtPalette.C_FFFF8C6D,
            startAngle = 112f,
            sweepAngle = 42f,
            useCenter = false,
            topLeft = Offset(0.317f, 0.318f),
            size = Size(0.366f, 0.460f),
            alpha = 0.32f,
            style = glossStroke,
        )

        // Negative-space skull face in warm ivory.
        scope.drawPath(skullPath, boneBrush)
        scope.drawPath(skullShadePath, DeadOfWinterArtPalette.C_FFC7B18A, alpha = 0.48f)
        scope.drawPath(skullCracksPath, DeadOfWinterArtPalette.C_FF8E1B1D, alpha = 0.82f, style = crackStroke)

        // Eye sockets with tiny crimson embers, nose cavity and grinning teeth.
        scope.drawOval(DeadOfWinterArtPalette.C_FF30070A, topLeft = Offset(0.430f, 0.503f), size = Size(0.058f, 0.076f))
        scope.drawOval(DeadOfWinterArtPalette.C_FF30070A, topLeft = Offset(0.512f, 0.503f), size = Size(0.058f, 0.076f))
        scope.drawCircle(DeadOfWinterArtPalette.C_FFD83A2E, radius = 0.010f, center = Offset(0.459f, 0.549f), alpha = 0.95f)
        scope.drawCircle(DeadOfWinterArtPalette.C_FFD83A2E, radius = 0.010f, center = Offset(0.541f, 0.549f), alpha = 0.95f)
        scope.drawPath(nosePath, DeadOfWinterArtPalette.C_FF30070A)
        scope.drawPath(mouthPath, DeadOfWinterArtPalette.C_FF30070A)
        var t = 0
        while (t < teeth.size) {
            scope.drawRoundRect(
                color = DeadOfWinterArtPalette.C_FFFBF3E1,
                topLeft = Offset(teeth[t], teeth[t + 1]),
                size = Size(teeth[t + 2] - teeth[t], teeth[t + 3] - teeth[t + 1]),
                cornerRadius = toothCorner,
            )
            t += 4
        }

        // A little fresh blood bead welling at the skull's lower-left jaw.
        scope.drawCircle(DeadOfWinterArtPalette.C_FF3E080B, radius = 0.020f, center = Offset(0.424f, 0.700f))
        scope.drawCircle(DeadOfWinterPalette.BiohazardCrimson, radius = 0.013f, center = Offset(0.424f, 0.700f))
        scope.drawCircle(DeadOfWinterArtPalette.C_FFFFD9CE, radius = 0.005f, center = Offset(0.420f, 0.696f), alpha = 0.9f)

        disc.drawGloss(scope)
    }

    private val glossStroke = Stroke(width = 0.012f, cap = StrokeCap.Round, join = StrokeJoin.Round)
}

// =============================================================================================
// FROSTBITE — ivory punchboard token printed with a navy snowflake crystal and ice veins
// =============================================================================================

private class FrostbiteTokenGeometry : ConditionTokenGeometry {

    private val disc = PunchboardDisc()

    private val frostAuraBrush = Brush.radialGradient(
        colorStops = arrayOf(
            0.00f to DeadOfWinterArtPalette.C_99C4EDFA,
            0.52f to DeadOfWinterArtPalette.C_66D4F2FB,
            0.82f to DeadOfWinterArtPalette.C_22DEF6FC,
            1.00f to DeadOfWinterArtPalette.C_00DEF6FC,
        ),
        center = Offset(0.5f, 0.5f),
        radius = 0.372f,
    )

    private val flakeBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to DeadOfWinterArtPalette.C_FF364CA0,
            0.34f to DeadOfWinterArtPalette.C_FF23397F,
            0.70f to DeadOfWinterArtPalette.C_FF17275A,
            1.00f to DeadOfWinterArtPalette.C_FF0C1638,
        ),
        start = Offset(0.16f, 0.10f),
        end = Offset(0.88f, 0.92f),
    )

    private val veinBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to DeadOfWinterArtPalette.C_FFE9FDFF,
            0.42f to DeadOfWinterArtPalette.C_FF9BEBFD,
            0.78f to DeadOfWinterArtPalette.C_FF57CBEA,
            1.00f to DeadOfWinterArtPalette.C_FF2B9EC8,
        ),
        start = Offset(0.28f, 0.20f),
        end = Offset(0.76f, 0.84f),
    )

    private val flakePath = Path()
    private val shadowFacetsPath = Path()
    private val lightFacetsPath = Path()
    private val edgeGlintsPath = Path()
    private val veinPath = Path()
    private val veinLinesPath = Path()

    private val gemOutlinePath = buildHexPath(0.5f, 0.5f, 0.104f, -90f)
    private val gemFacetPaths: Array<Path>
    private val gemFacetColors = arrayOf(
        DeadOfWinterArtPalette.C_FFA9EFFD, // upper-right
        DeadOfWinterArtPalette.C_FF6BD8F1, // right
        DeadOfWinterArtPalette.C_FF3197C2, // lower-right
        DeadOfWinterArtPalette.C_FF22618F, // lower-left
        DeadOfWinterArtPalette.C_FF51BDDD, // left
        DeadOfWinterArtPalette.C_FFDDFBFF, // upper-left (brightest)
    )
    private val gemCoreStar = buildStarPath(0.5f, 0.5f, 0.046f, 0.011f, 0f)

    private val sparklePaths: Array<Path>
    private val sparkleCores: Array<Path>
    private val specks: FloatArray

    init {
        val mainBaseX = 0.500f
        val mainBaseY = 0.445f
        val mainTipX = 0.500f
        val mainTipY = 0.165f
        val mainBaseHalf = 0.027f
        val mainBellyHalf = 0.046f
        val mainBellyT = 0.520f

        val branchBaseY = 0.305f
        val branchLen = 0.115f
        val branchAngle = Math.toRadians(54.0)
        val branchDx = (sin(branchAngle) * branchLen).toFloat()
        val branchDy = (-cos(branchAngle) * branchLen).toFloat()
        val branchBaseHalf = 0.017f
        val branchBellyHalf = 0.026f
        val branchBellyT = 0.400f

        // Inset ice vein running along the heart of each main arm.
        val veinBaseY = 0.408f
        val veinTipY = 0.205f
        val veinBaseHalf = 0.006f
        val veinBellyHalf = 0.015f
        val veinBellyT = 0.380f

        // Bevel glint along the left facet from near the tip to the shoulder.
        val shoulderY = mainBaseY + (mainTipY - mainBaseY) * mainBellyT
        val glintStartX = mainBaseX - (mainBellyHalf - 0.005f) * 0.32f
        val glintStartY = mainTipY + (shoulderY - mainTipY) * 0.32f
        val glintEndX = mainBaseX - mainBellyHalf + 0.013f
        val glintEndY = shoulderY + 0.004f

        for (armIndex in 0 until 6) {
            val angle = Math.toRadians((armIndex * 60f).toDouble())
            val c = cos(angle).toFloat()
            val s = sin(angle).toFloat()

            fun rot(x: Float, y: Float): FloatArray = floatArrayOf(
                0.5f + (x - 0.5f) * c - (y - 0.5f) * s,
                0.5f + (x - 0.5f) * s + (y - 0.5f) * c,
            )

            fun blade(base: FloatArray, tip: FloatArray, baseHalf: Float, bellyHalf: Float, bellyT: Float): Path =
                buildBladePath(base[0], base[1], tip[0], tip[1], baseHalf, bellyHalf, bellyT)

            fun bladeHalf(base: FloatArray, tip: FloatArray, baseHalf: Float, bellyHalf: Float, bellyT: Float, rightSide: Boolean): Path =
                buildBladeHalfPath(base[0], base[1], tip[0], tip[1], baseHalf, bellyHalf, bellyT, rightSide)

            val mainBase = rot(mainBaseX, mainBaseY)
            val mainTip = rot(mainTipX, mainTipY)
            flakePath.addPath(blade(mainBase, mainTip, mainBaseHalf, mainBellyHalf, mainBellyT))
            shadowFacetsPath.addPath(bladeHalf(mainBase, mainTip, mainBaseHalf, mainBellyHalf, mainBellyT, rightSide = true))
            lightFacetsPath.addPath(bladeHalf(mainBase, mainTip, mainBaseHalf, mainBellyHalf, mainBellyT, rightSide = false))

            val veinBase = rot(mainBaseX, veinBaseY)
            val veinTip = rot(mainTipX, veinTipY)
            veinPath.addPath(blade(veinBase, veinTip, veinBaseHalf, veinBellyHalf, veinBellyT))

            val edgeStart = rot(glintStartX, glintStartY)
            val edgeEnd = rot(glintEndX, glintEndY)
            edgeGlintsPath.moveTo(edgeStart[0], edgeStart[1])
            edgeGlintsPath.lineTo(edgeEnd[0], edgeEnd[1])

            val rightBase = rot(0.500f, branchBaseY)
            val rightTip = rot(0.500f + branchDx, branchBaseY + branchDy)
            val leftBase = rot(0.500f, branchBaseY)
            val leftTip = rot(0.500f - branchDx, branchBaseY + branchDy)
            flakePath.addPath(blade(rightBase, rightTip, branchBaseHalf, branchBellyHalf, branchBellyT))
            flakePath.addPath(blade(leftBase, leftTip, branchBaseHalf, branchBellyHalf, branchBellyT))
            shadowFacetsPath.addPath(bladeHalf(rightBase, rightTip, branchBaseHalf, branchBellyHalf, branchBellyT, rightSide = true))
            shadowFacetsPath.addPath(bladeHalf(leftBase, leftTip, branchBaseHalf, branchBellyHalf, branchBellyT, rightSide = true))
            lightFacetsPath.addPath(bladeHalf(rightBase, rightTip, branchBaseHalf, branchBellyHalf, branchBellyT, rightSide = false))
            lightFacetsPath.addPath(bladeHalf(leftBase, leftTip, branchBaseHalf, branchBellyHalf, branchBellyT, rightSide = false))

            // Inner ice vein tracing each branch from base toward its tip.
            for (side in -1..1 step 2) {
                val bx0 = 0.500f
                val by0 = branchBaseY - 0.006f
                val bx1 = 0.500f + side * branchDx * 0.86f
                val by1 = branchBaseY + branchDy * 0.86f
                val p0 = rot(
                    0.500f + (bx0 - 0.500f) * 0.18f,
                    branchBaseY + (by0 - branchBaseY) * 0.18f - 0.006f,
                )
                val p1 = rot(bx1, by1)
                veinLinesPath.moveTo(p0[0], p0[1])
                veinLinesPath.lineTo(p1[0], p1[1])
            }
        }

        // Faceted jewel core on a navy bezel.
        val gemRadius = 0.078f
        gemFacetPaths = Array(6) { i ->
            val a0 = Math.toRadians((-90f + i * 60f).toDouble())
            val a1 = Math.toRadians((-90f + (i + 1) * 60f).toDouble())
            Path().apply {
                moveTo(0.5f, 0.5f)
                lineTo(0.5f + cos(a0).toFloat() * gemRadius, 0.5f + sin(a0).toFloat() * gemRadius)
                lineTo(0.5f + cos(a1).toFloat() * gemRadius, 0.5f + sin(a1).toFloat() * gemRadius)
                close()
            }
        }

        // Six icy snow-glints resting in the gaps between the arms.
        val gapAngles = floatArrayOf(0f, 60f, 120f, 180f, 240f, 300f)
        val gapSizes = floatArrayOf(0.036f, 0.027f, 0.025f, 0.029f, 0.025f, 0.027f)
        sparklePaths = Array(6) { i ->
            val a = Math.toRadians(gapAngles[i].toDouble())
            val cx = 0.5f + cos(a).toFloat() * 0.318f
            val cy = 0.5f + sin(a).toFloat() * 0.318f
            buildStarPath(cx, cy, gapSizes[i], gapSizes[i] * 0.24f, 10f * i)
        }
        sparkleCores = Array(6) { i ->
            val a = Math.toRadians(gapAngles[i].toDouble())
            val cx = 0.5f + cos(a).toFloat() * 0.318f
            val cy = 0.5f + sin(a).toFloat() * 0.318f
            buildStarPath(cx, cy, gapSizes[i] * 0.52f, gapSizes[i] * 0.13f, 10f * i)
        }

        // Fine ice dust: [x, y, radius, alpha].
        specks = floatArrayOf(
            0.800f, 0.428f, 0.008f, 0.85f,
            0.798f, 0.574f, 0.007f, 0.78f,
            0.704f, 0.792f, 0.008f, 0.82f,
            0.606f, 0.802f, 0.006f, 0.70f,
            0.296f, 0.792f, 0.008f, 0.82f,
            0.200f, 0.572f, 0.007f, 0.78f,
            0.202f, 0.428f, 0.007f, 0.75f,
            0.300f, 0.208f, 0.007f, 0.78f,
            0.394f, 0.198f, 0.006f, 0.70f,
            0.704f, 0.208f, 0.008f, 0.82f,
        )
    }

    private val outlineStroke = Stroke(width = 0.026f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val gemBezelStroke = Stroke(width = 0.024f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val edgeStroke = Stroke(width = 0.010f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val veinLineStroke = Stroke(width = 0.012f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val gemFacetStroke = Stroke(width = 0.007f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val sparkleStroke = Stroke(width = 0.008f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    override fun draw(scope: DrawScope) {
        disc.drawBase(scope)

        // Cold printed aura on the ivory field behind the crystal.
        scope.drawCircle(brush = frostAuraBrush, radius = 0.372f, center = Offset(0.5f, 0.5f))

        // Ice dust motes.
        var d = 0
        while (d < specks.size) {
            scope.drawCircle(
                color = DeadOfWinterArtPalette.C_FF2C86A8,
                radius = specks[d + 2],
                center = Offset(specks[d], specks[d + 1]),
                alpha = specks[d + 3],
            )
            d += 4
        }

        // Navy snowflake silhouette: ink edge, indigo gradient, bevel facets.
        scope.drawPath(flakePath, DeadOfWinterArtPalette.C_FF0A1330, style = outlineStroke)
        scope.drawPath(flakePath, DeadOfWinterArtPalette.C_FF0A1330)
        scope.drawPath(flakePath, flakeBrush)
        scope.drawPath(lightFacetsPath, DeadOfWinterArtPalette.C_FF8CA8E8, alpha = 0.22f)
        scope.drawPath(shadowFacetsPath, DeadOfWinterArtPalette.C_FF050B20, alpha = 0.40f)
        scope.drawPath(edgeGlintsPath, DeadOfWinterArtPalette.C_FFA6EEFF, alpha = 0.82f, style = edgeStroke)

        // Glowing ice veins down each arm and branch.
        scope.drawPath(veinPath, veinBrush)
        scope.drawPath(veinLinesPath, DeadOfWinterArtPalette.C_FFA9EEFF, alpha = 0.85f, style = veinLineStroke)

        // Central jewel on a navy bezel.
        scope.drawPath(gemOutlinePath, DeadOfWinterArtPalette.C_FF0A1330)
        scope.drawPath(gemOutlinePath, DeadOfWinterArtPalette.C_FF0A1330, style = gemBezelStroke)
        var f = 0
        while (f < gemFacetPaths.size) {
            scope.drawPath(gemFacetPaths[f], gemFacetColors[f])
            scope.drawPath(gemFacetPaths[f], Color.White, alpha = 0.22f, style = gemFacetStroke)
            f++
        }
        scope.drawCircle(DeadOfWinterArtPalette.C_FFE9FCFF, radius = 0.032f, center = Offset(0.486f, 0.478f), alpha = 0.24f)
        scope.drawPath(gemCoreStar, Color.White, alpha = 0.95f)

        // Cyan snow-glints in the gaps between arms, each with a pale center.
        var s = 0
        while (s < sparklePaths.size) {
            scope.drawPath(sparklePaths[s], DeadOfWinterArtPalette.C_FF0F4870, alpha = 0.55f, style = sparkleStroke)
            scope.drawPath(sparklePaths[s], DeadOfWinterArtPalette.C_FF2FAAD2)
            scope.drawPath(sparkleCores[s], DeadOfWinterArtPalette.C_FFCFF6FF, alpha = 0.92f)
            s++
        }

        disc.drawGloss(scope)
    }
}

// =============================================================================================
// Geometry helpers
// =============================================================================================

private fun buildBladePath(
    baseX: Float,
    baseY: Float,
    tipX: Float,
    tipY: Float,
    baseHalf: Float,
    bellyHalf: Float,
    bellyT: Float,
): Path {
    val dx = tipX - baseX
    val dy = tipY - baseY
    val len = sqrt(dx * dx + dy * dy)
    val ux = dx / len
    val uy = dy / len
    val nx = -uy
    val ny = ux
    val sx = baseX + dx * bellyT
    val sy = baseY + dy * bellyT
    return Path().apply {
        moveTo(baseX - nx * baseHalf, baseY - ny * baseHalf)
        lineTo(sx - nx * bellyHalf, sy - ny * bellyHalf)
        lineTo(tipX, tipY)
        lineTo(sx + nx * bellyHalf, sy + ny * bellyHalf)
        lineTo(baseX + nx * baseHalf, baseY + ny * baseHalf)
        close()
    }
}

private fun buildBladeHalfPath(
    baseX: Float,
    baseY: Float,
    tipX: Float,
    tipY: Float,
    baseHalf: Float,
    bellyHalf: Float,
    bellyT: Float,
    rightSide: Boolean,
): Path {
    val dx = tipX - baseX
    val dy = tipY - baseY
    val len = sqrt(dx * dx + dy * dy)
    val ux = dx / len
    val uy = dy / len
    val nx = -uy
    val ny = ux
    val sx = baseX + dx * bellyT
    val sy = baseY + dy * bellyT
    val sign = if (rightSide) 1f else -1f
    return Path().apply {
        moveTo(baseX, baseY)
        lineTo(baseX + nx * baseHalf * sign, baseY + ny * baseHalf * sign)
        lineTo(sx + nx * bellyHalf * sign, sy + ny * bellyHalf * sign)
        lineTo(tipX, tipY)
        close()
    }
}

private fun buildHexPath(cx: Float, cy: Float, radius: Float, startDegrees: Float): Path {
    val path = Path()
    for (i in 0 until 6) {
        val a = Math.toRadians((startDegrees + i * 60f).toDouble())
        val x = cx + cos(a).toFloat() * radius
        val y = cy + sin(a).toFloat() * radius
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun buildStarPath(cx: Float, cy: Float, outer: Float, inner: Float, rotationDegrees: Float): Path {
    val path = Path()
    for (i in 0 until 8) {
        val angle = Math.toRadians((rotationDegrees + i * 45f - 90f).toDouble())
        val r = if (i % 2 == 0) outer else inner
        val x = cx + cos(angle).toFloat() * r
        val y = cy + sin(angle).toFloat() * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
