package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.profile.PixelAvatarImage
import com.example.games.deadofwinter.ui.DowTokens
import kotlin.math.sin

/**
 * Shared physical-object primitives: worn paper, printed labels, wax seals, dice, tokens.
 */
@Composable
fun DowPaper(
    modifier: Modifier = Modifier,
    rotation: Float = 0f,
    elevation: Dp = 6.dp,
    borderColor: Color = DowTokens.Ink.copy(alpha = 0.65f),
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = rotation }
            .shadow(elevation, RoundedCornerShape(DowTokens.CardRadius), clip = false)
            .clip(RoundedCornerShape(DowTokens.CardRadius))
            .background(
                Brush.verticalGradient(
                    listOf(
                        DowTokens.ParchmentLight,
                        DowTokens.Parchment,
                        DowTokens.ParchmentWarm,
                    ),
                ),
            )
            .border(
                if (selected) DowTokens.StrongLine else DowTokens.Hairline,
                if (selected) DowTokens.Oxblood else borderColor,
                RoundedCornerShape(DowTokens.CardRadius),
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        // Printed grain and edge wear.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            repeat(70) { i ->
                val x = ((i * 97 + 31) % 1000) / 1000f * w
                val y = ((i * 53 + 17) % 1000) / 1000f * h
                drawCircle(DowTokens.Ink.copy(alpha = 0.025f), 0.8f + (i % 3), Offset(x, y))
            }
            repeat(5) { i ->
                val x = ((i * 211 + 80) % 1000) / 1000f * w
                val y = ((i * 137 + 40) % 1000) / 1000f * h
                drawCircle(DowTokens.Rust.copy(alpha = 0.09f), 2f + (i % 3) * 2f, Offset(x, y))
            }
            drawLine(
                DowTokens.PaperShadow.copy(alpha = 0.25f),
                Offset(0f, h - 3f),
                Offset(w, h - 3f),
                2f,
            )
        }
        content()
    }
}

@Composable
fun DowSectionLabel(text: String, modifier: Modifier = Modifier, color: Color = DowTokens.Oxblood) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(4.dp, 14.dp)
                .background(color, RoundedCornerShape(1.dp)),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text.uppercase(),
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.6.sp,
        )
    }
}

@Composable
fun DowWaxSeal(label: String, modifier: Modifier = Modifier, color: Color = DowTokens.Oxblood) {
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(listOf(color.copy(alpha = 0.95f), DowTokens.Blood)),
            )
            .border(1.dp, DowTokens.Ink.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = DowTokens.Bone, fontSize = 8.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
    }
}

@Composable
fun DowDie(
    value: Int,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    spent: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit = {},
) {
    val pipColor = if (spent) DowTokens.Ink.copy(alpha = 0.25f) else DowTokens.Ink
    val face = when {
        spent -> DowTokens.ParchmentDark.copy(alpha = 0.45f)
        value >= 5 -> DowTokens.ParchmentLight
        value >= 3 -> Color(0xFFE4D5B3)
        else -> Color(0xFFC9B993)
    }
    Box(
        modifier = modifier
            .size(36.dp)
            .graphicsLayer { rotationZ = if (spent) 8f else 0f }
            .shadow(if (selected) 7.dp else 3.dp, RoundedCornerShape(5.dp))
            .clip(RoundedCornerShape(5.dp))
            .background(face)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) DowTokens.Gold else DowTokens.Ink.copy(alpha = 0.7f),
                RoundedCornerShape(5.dp),
            )
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(20.dp)) {
            val r = 2.4f
            fun pip(x: Float, y: Float) = drawCircle(pipColor, r, Offset(size.width * x, size.height * y))
            when (value) {
                1 -> pip(0.5f, 0.5f)
                2 -> { pip(0.25f, 0.25f); pip(0.75f, 0.75f) }
                3 -> { pip(0.22f, 0.22f); pip(0.5f, 0.5f); pip(0.78f, 0.78f) }
                4 -> { pip(0.26f, 0.26f); pip(0.74f, 0.26f); pip(0.26f, 0.74f); pip(0.74f, 0.74f) }
                5 -> { pip(0.22f, 0.22f); pip(0.78f, 0.22f); pip(0.5f, 0.5f); pip(0.22f, 0.78f); pip(0.78f, 0.78f) }
                6 -> { pip(0.24f, 0.2f); pip(0.76f, 0.2f); pip(0.24f, 0.5f); pip(0.76f, 0.5f); pip(0.24f, 0.8f); pip(0.76f, 0.8f) }
            }
        }
    }
}

@Composable
fun DowStandee(
    playerColor: Color,
    label: String,
    avatarId: Int,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    wounds: Int = 0,
    frostbite: Boolean = false,
    dead: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .size(38.dp)
            .graphicsLayer { alpha = if (dead) 0.35f else 1f }
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        // Standee silhouette base.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawOval(
                color = Color.Black.copy(alpha = 0.32f),
                topLeft = Offset(w * 0.15f, h * 0.78f),
                size = Size(w * 0.7f, h * 0.16f),
            )
            val path = Path().apply {
                moveTo(w * 0.5f, h * 0.08f)
                cubicTo(w * 0.68f, h * 0.08f, w * 0.72f, h * 0.3f, w * 0.66f, h * 0.42f)
                cubicTo(w * 0.85f, h * 0.52f, w * 0.8f, h * 0.86f, w * 0.76f, h * 0.9f)
                lineTo(w * 0.24f, h * 0.9f)
                cubicTo(w * 0.2f, h * 0.86f, w * 0.15f, h * 0.52f, w * 0.34f, h * 0.42f)
                cubicTo(w * 0.28f, h * 0.3f, w * 0.32f, h * 0.08f, w * 0.5f, h * 0.08f)
                close()
            }
            drawPath(path, DowTokens.Ink)
            drawCircle(playerColor, w * 0.34f, Offset(w * 0.5f, h * 0.28f))
            drawCircle(DowTokens.Bone, w * 0.26f, Offset(w * 0.5f, h * 0.28f))
        }
        PixelAvatarImage(avatarId, Modifier.size(20.dp).clip(CircleShape))
        if (selected) {
            Box(
                Modifier
                    .fillMaxSize()
                    .border(2.dp, DowTokens.Gold, CircleShape),
            )
        }
        if (wounds > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(DowTokens.Oxblood),
                contentAlignment = Alignment.Center,
            ) {
                Text(wounds.toString(), color = DowTokens.Bone, fontSize = 7.sp, fontWeight = FontWeight.Black)
            }
        }
        if (frostbite) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(DowTokens.Frost)
                    .border(1.dp, DowTokens.Bone, CircleShape),
            )
        }
        Text(
            label.take(1).uppercase(),
            color = Color.Transparent,
            fontSize = 1.sp,
        )
    }
}

@Composable
fun DowZombieCluster(count: Int, modifier: Modifier = Modifier, max: Int = 4, bodyColor: Color = DowTokens.Ink) {
    Row(modifier = modifier) {
        repeat(count.coerceAtMost(max)) { index ->
            Canvas(Modifier.size(16.dp)) {
                val w = size.width
                val h = size.height
                drawCircle(bodyColor, w * 0.33f, Offset(w * 0.5f, h * 0.4f))
                drawOval(
                    bodyColor,
                    topLeft = Offset(w * 0.2f, h * 0.55f),
                    size = Size(w * 0.6f, h * 0.4f),
                )
                drawCircle(DowTokens.Frost.copy(alpha = 0.9f), w * 0.055f, Offset(w * 0.42f, h * 0.36f))
                drawCircle(DowTokens.Frost.copy(alpha = 0.9f), w * 0.055f, Offset(w * 0.58f, h * 0.36f))
            }
        }
        if (count > max) {
            Text("+${count - max}", color = DowTokens.Ink, fontSize = 8.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun DowBarricadeCluster(count: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier) {
        repeat(count.coerceAtMost(4)) {
            Canvas(Modifier.size(13.dp, 16.dp)) {
                drawRect(DowTokens.Rust, size = size)
                drawLine(DowTokens.Hazard, Offset(0f, size.height * 0.3f), Offset(size.width, size.height * 0.1f), 2f)
                drawLine(DowTokens.Ink.copy(alpha = 0.5f), Offset(0f, size.height * 0.7f), Offset(size.width, size.height * 0.5f), 1f)
            }
        }
    }
}

@Composable
fun DowCounter(
    icon: String,
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    accent: Color = DowTokens.InkSoft,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(DowTokens.Ink.copy(alpha = 0.06f))
            .border(1.dp, DowTokens.Ink.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(icon, color = accent, fontSize = 7.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp)
        Text(value.toString(), color = DowTokens.Ink, fontSize = 14.sp, fontWeight = FontWeight.Black)
        Text(label, color = DowTokens.Ink.copy(alpha = 0.55f), fontSize = 6.sp, maxLines = 1)
    }
}

fun paperEdgePath(w: Float, h: Float): Path {
    val p = Path()
    val steps = 18
    p.moveTo(0f, 0f)
    for (i in 1..steps) {
        val x = w * i / steps
        val y = (sin(i * 2.3).toFloat() * 1.8f).coerceAtLeast(0f)
        p.lineTo(x, y)
    }
    for (i in 1..steps) {
        val y = h * i / steps
        val x = w - (sin(i * 1.7).toFloat() * 1.6f).coerceAtLeast(0f)
        p.lineTo(x, y)
    }
    for (i in steps downTo 1) {
        val x = w * i / steps
        val y = h - (sin(i * 2.1).toFloat() * 1.8f).coerceAtLeast(0f)
        p.lineTo(x, y)
    }
    for (i in steps downTo 1) {
        val y = h * i / steps
        val x = (sin(i * 1.9).toFloat() * 1.6f).coerceAtLeast(0f)
        p.lineTo(x, y)
    }
    p.close()
    return p
}

@Composable
fun DowGauge(
    value: Int,
    max: Int,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(label.uppercase(), color = DowTokens.Parchment.copy(alpha = 0.6f), fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        Spacer(Modifier.width(4.dp))
        repeat(max) { index ->
            Box(
                Modifier
                    .size(if (index < value) 8.dp else 6.dp)
                    .clip(CircleShape)
                    .background(
                        if (index < value) color else DowTokens.Parchment.copy(alpha = 0.15f),
                    ),
            )
            Spacer(Modifier.width(2.dp))
        }
        Text(value.toString(), color = DowTokens.ParchmentLight, fontSize = 11.sp, fontWeight = FontWeight.Black)
    }
}
