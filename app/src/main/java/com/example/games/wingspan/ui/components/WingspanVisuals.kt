package com.example.games.wingspan.ui.components

import com.example.core.theme.WingspanArtPalette
import com.example.core.ui.localizedLetterSpacing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.games.wingspan.model.FoodType
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.NestType
import com.example.games.wingspan.ui.theme.WingspanTokens

/** Hand-drawn food glyphs so every token is crisp at any size and fully offline. */
@Composable
fun FoodGlyph(
    type: FoodType,
    modifier: Modifier = Modifier,
    tint: Color = WingspanArtPalette.C_FFFFF6E4,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
        when (type) {
            FoodType.INVERTEBRATE -> {
                val path = Path().apply {
                    moveTo(w * 0.16f, h * 0.58f)
                    cubicTo(w * 0.3f, h * 0.22f, w * 0.42f, h * 0.46f, w * 0.52f, h * 0.62f)
                    cubicTo(w * 0.62f, h * 0.78f, w * 0.74f, h * 0.62f, w * 0.84f, h * 0.36f)
                }
                drawPath(path, color = tint, style = stroke)
                drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.16f, h * 0.58f))
            }
            FoodType.SEED -> {
                drawOval(tint, topLeft = Offset(w * 0.22f, h * 0.42f), size = Size(w * 0.24f, h * 0.36f))
                drawOval(tint, topLeft = Offset(w * 0.48f, h * 0.26f), size = Size(w * 0.24f, h * 0.36f))
                drawOval(tint, topLeft = Offset(w * 0.58f, h * 0.54f), size = Size(w * 0.22f, h * 0.30f))
            }
            FoodType.FISH -> {
                drawOval(tint, topLeft = Offset(w * 0.16f, h * 0.32f), size = Size(w * 0.54f, h * 0.38f))
                val tail = Path().apply {
                    moveTo(w * 0.68f, h * 0.5f)
                    lineTo(w * 0.9f, h * 0.28f)
                    lineTo(w * 0.9f, h * 0.72f)
                    close()
                }
                drawPath(tail, tint)
                drawCircle(WingspanArtPalette.C_FF2C4C55, radius = w * 0.045f, center = Offset(w * 0.3f, h * 0.46f))
            }
            FoodType.FRUIT -> {
                drawCircle(tint, radius = w * 0.22f, center = Offset(w * 0.38f, h * 0.6f))
                drawCircle(tint.copy(alpha = 0.86f), radius = w * 0.18f, center = Offset(w * 0.62f, h * 0.54f))
                val leaf = Path().apply {
                    moveTo(w * 0.5f, h * 0.36f)
                    quadraticTo(w * 0.62f, h * 0.16f, w * 0.8f, h * 0.2f)
                    quadraticTo(w * 0.68f, h * 0.36f, w * 0.5f, h * 0.36f)
                    close()
                }
                drawPath(leaf, tint.copy(alpha = 0.9f))
            }
            FoodType.RODENT -> {
                drawOval(tint, topLeft = Offset(w * 0.2f, h * 0.42f), size = Size(w * 0.52f, h * 0.34f))
                drawCircle(tint, radius = w * 0.13f, center = Offset(w * 0.66f, h * 0.42f))
                drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.56f, h * 0.28f))
                val tail = Path().apply {
                    moveTo(w * 0.22f, h * 0.6f)
                    cubicTo(w * 0.06f, h * 0.62f, w * 0.08f, h * 0.82f, w * 0.2f, h * 0.78f)
                }
                drawPath(tail, tint, style = stroke)
                drawCircle(WingspanArtPalette.C_FF3A2A20, radius = w * 0.03f, center = Offset(w * 0.7f, h * 0.4f))
            }
            FoodType.NECTAR -> {
                val drop = Path().apply {
                    moveTo(w * 0.5f, h * 0.16f)
                    cubicTo(w * 0.72f, h * 0.46f, w * 0.82f, h * 0.58f, w * 0.72f, h * 0.74f)
                    cubicTo(w * 0.64f, h * 0.86f, w * 0.36f, h * 0.86f, w * 0.28f, h * 0.74f)
                    cubicTo(w * 0.18f, h * 0.58f, w * 0.28f, h * 0.46f, w * 0.5f, h * 0.16f)
                    close()
                }
                drawPath(drop, tint)
                drawCircle(WingspanArtPalette.C_FFFFE7A8, radius = w * 0.07f, center = Offset(w * 0.42f, h * 0.62f))
            }
        }
    }
}

/** Circular food token with radial lacquer sheen and optional count badge. */
@Composable
fun WingspanFoodToken(
    type: FoodType,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    count: Int? = null,
    selected: Boolean = false,
    dimmed: Boolean = false,
) {
    val base = WingspanTokens.foodColor(type)
    val light = WingspanTokens.foodLight(type)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.02f)) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(light, base, base.copy(alpha = 0.92f)),
                    center = Offset(center.x - radius * 0.3f, center.y - radius * 0.32f),
                    radius = radius * 1.5f,
                ),
                radius = radius,
                center = center,
                alpha = if (dimmed) 0.45f else 1f,
            )
            drawCircle(
                color = if (selected) WingspanTokens.GoldBright else WingspanArtPalette.C_FFFFF2D2.copy(alpha = 0.72f),
                radius = radius,
                center = center,
                style = Stroke(width = if (selected) radius * 0.16f else radius * 0.08f),
            )
        }
        FoodGlyph(
            type = type,
            modifier = Modifier.fillMaxSize(0.56f),
            tint = WingspanArtPalette.C_FFFFF8EC.copy(alpha = if (dimmed) 0.6f else 1f),
        )
        if (count != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.52f)
                    .clip(CircleShape)
                    .background(WingspanTokens.Ink)
                    .border(1.dp, WingspanTokens.GoldPale, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = count.toString(),
                    color = WingspanTokens.GoldPale,
                    fontSize = (size.value * 0.24f).coerceIn(7f, 13f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = (size.value * 0.28f).sp,
                )
            }
        }
    }
}

@Composable
fun WingspanFoodCost(
    cost: Map<FoodType, Int>,
    modifier: Modifier = Modifier,
    tokenSize: Dp = 20.dp,
    darkBadge: Boolean = true,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FoodType.entries.forEach { type ->
            val qty = cost[type] ?: 0
            if (qty > 0) {
                WingspanFoodToken(type = type, size = tokenSize, count = if (qty > 1) qty else null)
            }
        }
    }
}

/** Speckled blue-green egg miniature. */
@Composable
fun WingspanEggToken(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    count: Int? = null,
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val eggRect = Size(w * 0.64f, h * 0.86f)
            val topLeft = Offset((w - eggRect.width) / 2f, (h - eggRect.height) / 2f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(WingspanArtPalette.C_FFD9F1EF, WingspanArtPalette.C_FF8CC3C6, WingspanArtPalette.C_FF4C858A),
                    center = Offset(w * 0.4f, h * 0.35f),
                    radius = w * 0.75f,
                ),
                topLeft = topLeft,
                size = eggRect,
            )
            // Speckles
            drawCircle(WingspanArtPalette.C_FF5C6B53.copy(alpha = 0.55f), radius = w * 0.025f, center = Offset(w * 0.42f, h * 0.4f))
            drawCircle(WingspanArtPalette.C_FF5C6B53.copy(alpha = 0.45f), radius = w * 0.02f, center = Offset(w * 0.58f, h * 0.56f))
            drawCircle(WingspanArtPalette.C_FF5C6B53.copy(alpha = 0.5f), radius = w * 0.022f, center = Offset(w * 0.44f, h * 0.68f))
            drawOval(
                color = Color.White.copy(alpha = 0.5f),
                topLeft = Offset(w * 0.34f, h * 0.2f),
                size = Size(w * 0.12f, h * 0.2f),
            )
        }
        if (count != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(WingspanTokens.ForestDeep)
                    .border(1.dp, WingspanTokens.GoldPale, CircleShape)
                    .padding(horizontal = 3.dp, vertical = 0.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = count.toString(),
                    color = WingspanTokens.GoldPale,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

/** Small nest symbol drawn with strokes: bowl, cavity, ground, platform, star. */
@Composable
fun WingspanNestGlyph(
    nest: NestType,
    modifier: Modifier = Modifier,
    tint: Color = WingspanTokens.nestColor(nest),
    glyphColor: Color = WingspanArtPalette.C_FFFFF6E4,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(color = tint, radius = w * 0.46f, center = Offset(w / 2f, h / 2f))
        drawCircle(
            color = WingspanArtPalette.C_FFFFF2D2.copy(alpha = 0.55f),
            radius = w * 0.46f,
            center = Offset(w / 2f, h / 2f),
            style = Stroke(width = w * 0.06f),
        )
        val s = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
        when (nest) {
            NestType.BOWL -> {
                val path = Path().apply {
                    moveTo(w * 0.24f, h * 0.42f)
                    quadraticTo(w * 0.5f, h * 0.82f, w * 0.76f, h * 0.42f)
                }
                drawPath(path, glyphColor, style = s)
                drawOval(glyphColor, Offset(w * 0.38f, h * 0.32f), Size(w * 0.1f, h * 0.14f))
                drawOval(glyphColor, Offset(w * 0.52f, h * 0.32f), Size(w * 0.1f, h * 0.14f))
            }
            NestType.CAVITY -> {
                drawCircle(glyphColor, radius = w * 0.17f, center = Offset(w * 0.5f, h * 0.5f))
                drawCircle(tint, radius = w * 0.1f, center = Offset(w * 0.5f, h * 0.52f))
            }
            NestType.GROUND -> {
                drawLine(glyphColor, Offset(w * 0.24f, h * 0.64f), Offset(w * 0.76f, h * 0.64f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                drawLine(glyphColor, Offset(w * 0.32f, h * 0.48f), Offset(w * 0.42f, h * 0.48f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                drawLine(glyphColor, Offset(w * 0.52f, h * 0.44f), Offset(w * 0.66f, h * 0.44f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
            }
            NestType.PLATFORM -> {
                drawLine(glyphColor, Offset(w * 0.22f, h * 0.58f), Offset(w * 0.78f, h * 0.58f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                drawLine(glyphColor, Offset(w * 0.34f, h * 0.42f), Offset(w * 0.34f, h * 0.58f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                drawLine(glyphColor, Offset(w * 0.66f, h * 0.42f), Offset(w * 0.66f, h * 0.58f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
            }
            NestType.STAR -> {
                val path = Path()
                val cx = w * 0.5f
                val cy = h * 0.52f
                val outer = w * 0.25f
                val inner = outer * 0.45f
                for (i in 0 until 10) {
                    val angle = (-90.0 + i * 36.0) * Math.PI / 180.0
                    val r = if (i % 2 == 0) outer else inner
                    val x = cx + (r * kotlin.math.cos(angle)).toFloat()
                    val y = cy + (r * kotlin.math.sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, glyphColor)
            }
        }
    }
}

/** Circular habitat medallion. */
@Composable
fun WingspanHabitatBadge(
    habitat: Habitat,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    label: String? = null,
) {
    val base = WingspanTokens.habitatColor(habitat)
    val light = WingspanTokens.habitatLight(habitat)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(light, base, base.copy(alpha = 0.95f)),
                    center = Offset(r * 0.7f, r * 0.65f),
                    radius = r * 1.5f,
                ),
                radius = r,
            )
            drawCircle(WingspanArtPalette.C_FFFFF2D2.copy(alpha = 0.7f), radius = r, style = Stroke(width = r * 0.09f))
        }
        when (habitat) {
            Habitat.FOREST -> TreeGlyph(modifier = Modifier.fillMaxSize(0.56f))
            Habitat.GRASSLAND -> GrassGlyph(modifier = Modifier.fillMaxSize(0.58f))
            Habitat.WETLAND -> ReedGlyph(modifier = Modifier.fillMaxSize(0.58f))
        }
        if (label != null) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun TreeGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = WingspanArtPalette.C_FFFFF4E0
        val p = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.82f, h * 0.58f)
            lineTo(w * 0.62f, h * 0.58f)
            lineTo(w * 0.86f, h * 0.88f)
            lineTo(w * 0.14f, h * 0.88f)
            lineTo(w * 0.38f, h * 0.58f)
            lineTo(w * 0.18f, h * 0.58f)
            close()
        }
        drawPath(p, c)
        drawRect(c, Offset(w * 0.44f, h * 0.84f), Size(w * 0.12f, h * 0.14f))
    }
}

@Composable
private fun GrassGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = WingspanArtPalette.C_FFFFF4E0
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
        listOf(0.3f, 0.5f, 0.7f).forEachIndexed { i, x ->
            val path = Path().apply {
                moveTo(w * x, h * 0.86f)
                quadraticTo(w * (x + (i - 1) * 0.08f), h * 0.46f, w * (x + (i - 1) * 0.16f), h * 0.18f)
            }
            drawPath(path, c, style = stroke)
        }
    }
}

@Composable
private fun ReedGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = WingspanArtPalette.C_FFFFF4E0
        drawLine(c, Offset(w * 0.34f, h * 0.88f), Offset(w * 0.4f, h * 0.2f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
        drawLine(c, Offset(w * 0.68f, h * 0.88f), Offset(w * 0.62f, h * 0.34f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
        drawOval(c, Offset(w * 0.35f, h * 0.12f), Size(w * 0.13f, h * 0.26f))
        drawOval(c, Offset(w * 0.55f, h * 0.26f), Size(w * 0.12f, h * 0.24f))
        val wave = Path().apply {
            moveTo(w * 0.14f, h * 0.86f)
            quadraticTo(w * 0.3f, h * 0.78f, w * 0.44f, h * 0.86f)
            quadraticTo(w * 0.58f, h * 0.94f, w * 0.74f, h * 0.86f)
            quadraticTo(w * 0.84f, h * 0.8f, w * 0.9f, h * 0.86f)
        }
        drawPath(wave, c, style = Stroke(width = w * 0.07f, cap = StrokeCap.Round))
    }
}

/** Gradient primary action button in the Wingspan dawn-gold / forest style. */
@Composable
fun WingspanPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    dark: Boolean = false,
) {
    val shape = RoundedCornerShape(16.dp)
    val start = if (enabled) {
        if (dark) WingspanTokens.ForestLight else WingspanArtPalette.C_FF8A5A1B
    } else WingspanArtPalette.C_FF8C8578
    val end = if (enabled) {
        if (dark) WingspanTokens.Forest else WingspanArtPalette.C_FF5E3F0C
    } else WingspanArtPalette.C_FF6E685E
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(start, end)))
            .border(
                1.dp,
                Brush.verticalGradient(listOf(WingspanArtPalette.C_FFFFF0C4.copy(alpha = 0.8f), WingspanArtPalette.C_FF4A3410.copy(alpha = 0.55f))),
                shape,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (enabled) WingspanArtPalette.C_FFFFF8E8 else WingspanArtPalette.C_FFEDE6D8,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            letterSpacing = localizedLetterSpacing(0.3.sp),
            textAlign = TextAlign.Center,
        )
    }
}

/** Full-width outlined secondary action matching [WingspanPrimaryButton] with a 48dp touch target. */
@Composable
fun WingspanSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(16.dp)
    val accent = WingspanTokens.accentGold()
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(WingspanTokens.uiSurface.copy(alpha = 0.72f))
            .border(1.2.dp, accent.copy(alpha = if (enabled) 0.75f else 0.35f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (enabled) WingspanTokens.uiTextPrimary else WingspanTokens.uiTextMuted,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            letterSpacing = localizedLetterSpacing(0.3.sp),
            textAlign = TextAlign.Center,
        )
    }
}

/** Selectable pill chip with a guaranteed 48dp touch target. */
@Composable
fun WingspanPillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = WingspanTokens.accentGold(),
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.22f) else Color.Transparent)
            .border(1.dp, if (selected) accent else accent.copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (selected) WingspanTokens.uiTextPrimary else WingspanTokens.uiTextMuted,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}
