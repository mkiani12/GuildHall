package com.example.games.deadofwinter.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.profile.PixelAvatarImage
import com.example.games.deadofwinter.model.DowAbilityKind
import com.example.games.deadofwinter.model.DowCrisisDef
import com.example.games.deadofwinter.model.DowCrossroadsDef
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowSurvivorDef
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.model.DowSymbol
import com.example.games.deadofwinter.model.DowTriggerType
import com.example.games.deadofwinter.ui.DowMaterials
import com.example.games.deadofwinter.ui.DowPaperStock
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.ui.DowType
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.sin

// ===========================================================================
// Paper
// ===========================================================================

/**
 * Shared physical paper. Existing call sites keep `rotation`, `elevation`, `borderColor`,
 * `selected` and `onClick`; new work can choose a [DowPaperStock] and a deterministic
 * [handlingSeed] for the single handling mark.
 *
 * The grain is a cached 128px bitmap shader, not per-frame dot drawing. Every sheet also gets a
 * contact shadow, a top-left Bone highlight, a bottom-right [DowTokens.PaperShadow] rule and
 * one handling mark (date stamp, paper clip, punch hole, coffee ring or tape).
 */
@Composable
fun DowPaper(
    modifier: Modifier = Modifier,
    stock: DowPaperStock = DowPaperStock.INDEX,
    rotation: Float = 0f,
    elevation: Dp = 6.dp,
    borderColor: Color = DowTokens.Ink.copy(alpha = 0.65f),
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    handlingSeed: Int = 0,
    content: @Composable BoxScope.() -> Unit,
) {
    val grain = rememberPaperGrain(stock)
    val shape = RoundedCornerShape(DowTokens.CardRadius)
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = rotation }
            .shadow(elevation, shape, clip = false)
            .clip(shape)
            .background(stockGradient(stock))
            .border(
                if (selected) DowTokens.StrongLine else DowTokens.Hairline,
                if (selected) DowTokens.Oxblood else borderColor,
                shape,
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            ),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawPaperTexture(stock, grain, handlingSeed)
        }
        content()
    }
}

@Composable
private fun rememberPaperGrain(stock: DowPaperStock): androidx.compose.ui.graphics.ImageBitmap =
    remember(stock) { GrainCache.computeIfAbsent(stock) { buildGrainBitmap(it) } }

private val GrainCache =
    java.util.concurrent.ConcurrentHashMap<DowPaperStock, androidx.compose.ui.graphics.ImageBitmap>()

private fun stockGradient(stock: DowPaperStock): Brush = Brush.verticalGradient(
    listOf(
        DowMaterials.lightColor(stock),
        DowMaterials.baseColor(stock),
        DowMaterials.shadowColor(stock),
    ),
)

private fun buildGrainBitmap(stock: DowPaperStock): androidx.compose.ui.graphics.ImageBitmap {
    val tile = DowMaterials.GrainTilePx
    val bitmap = Bitmap.createBitmap(tile, tile, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val bits = DeterministicBits(0x1954 + stock.ordinal * 7919)
    repeat(300) {
        val x = bits.nextFloat() * tile
        val y = bits.nextFloat() * tile
        val radius = 0.6f + bits.nextFloat() * 1.5f
        paint.color = android.graphics.Color.argb(
            (14 + bits.nextFloat() * 26).toInt(),
            27,
            25,
            23,
        )
        canvas.drawCircle(x, y, radius, paint)
    }
    repeat(22) {
        val x = bits.nextFloat() * tile
        val y = bits.nextFloat() * tile
        val radius = 1.5f + bits.nextFloat() * 3.2f
        paint.color = android.graphics.Color.argb(
            (18 + bits.nextFloat() * 22).toInt(),
            138,
            75,
            42,
        )
        canvas.drawCircle(x, y, radius, paint)
    }
    if (stock == DowPaperStock.FORM) {
        paint.color = android.graphics.Color.argb(9, 74, 66, 58)
        var y = 6f
        while (y < tile) {
            canvas.drawRect(0f, y, tile.toFloat(), y + 0.7f, paint)
            y += 18f
        }
    }
    return bitmap.asImageBitmap()
}

private fun DrawScope.drawPaperTexture(
    stock: DowPaperStock,
    grain: androidx.compose.ui.graphics.ImageBitmap,
    handlingSeed: Int,
) {
    val shaderBrush = ShaderBrush(androidx.compose.ui.graphics.ImageShader(
        grain,
        TileMode.Repeated,
        TileMode.Repeated,
    ))
    drawRect(brush = shaderBrush)

    if (stock == DowPaperStock.FORM) {
        var y = 10f
        while (y < size.height) {
            drawLine(
                DowTokens.InkMuted.copy(alpha = DowMaterials.MimeoLineAlpha),
                Offset(0f, y),
                Offset(size.width, y),
                0.7f,
            )
            y += 18f
        }
        // Punch holes on the filing edge.
        drawCircle(DowTokens.PaperShadow.copy(alpha = 0.4f), 2.4f, Offset(7f, size.height * 0.22f))
        drawCircle(DowTokens.PaperShadow.copy(alpha = 0.4f), 2.4f, Offset(7f, size.height * 0.72f))
    }
    if (stock == DowPaperStock.MANILA) {
        repeat(12) { index ->
            val y = size.height * index / 12f
            drawLine(
                DowTokens.PaperShadow.copy(alpha = 0.08f),
                Offset(0f, y),
                Offset(size.width, y + 2f),
                0.6f,
            )
        }
    }

    drawPaperEdges()
    drawHandlingMark(handlingSeed)
}

private fun DrawScope.drawPaperEdges() {
    val w = size.width
    val h = size.height
    drawLine(DowTokens.Bone.copy(alpha = 0.45f), Offset(1f, 1f), Offset(w - 1f, 1f), 1f)
    drawLine(DowTokens.Bone.copy(alpha = 0.35f), Offset(1f, 1f), Offset(1f, h - 1f), 1f)
    drawLine(DowTokens.PaperShadow.copy(alpha = 0.5f), Offset(w - 1f, 2f), Offset(w - 1f, h - 1f), 1f)
    drawLine(DowTokens.PaperShadow.copy(alpha = 0.4f), Offset(2f, h - 1f), Offset(w - 1f, h - 1f), 1f)
}

private fun DrawScope.drawHandlingMark(seed: Int) {
    if (size.minDimension < 56f) return
    val mark = seed.mod(DowMaterials.HandlingMarkCount)
    val w = size.width
    val h = size.height
    when (mark) {
        0 -> {
            // Date stamp, bottom start.
            val left = 9f
            val top = h - 22f
            drawRoundRect(
                DowTokens.Oxblood.copy(alpha = 0.22f),
                topLeft = Offset(left, top),
                size = Size(42f, 14f),
                cornerRadius = CornerRadius(2f, 2f),
                style = Stroke(1f),
            )
            drawLine(DowTokens.Oxblood.copy(alpha = 0.2f), Offset(left + 4f, top + 7f), Offset(left + 38f, top + 7f), 1f)
        }
        1 -> {
            // Paper clip, top end.
            val x = w - 18f
            drawRoundRect(
                DowTokens.InkSoft.copy(alpha = 0.25f),
                topLeft = Offset(x, 3f),
                size = Size(7f, 23f),
                cornerRadius = CornerRadius(3.5f, 3.5f),
                style = Stroke(1.2f),
            )
        }
        2 -> {
            drawCircle(DowTokens.Ink.copy(alpha = 0.12f), 3.4f, Offset(12f, 12f))
            drawCircle(DowTokens.Bone.copy(alpha = 0.2f), 3.4f, Offset(12f, 12f), style = Stroke(1f))
        }
        3 -> {
            // Coffee ring.
            drawCircle(
                DowTokens.Rust.copy(alpha = 0.16f),
                15f,
                Offset(w - 22f, h - 18f),
                style = Stroke(2.4f),
            )
        }
        else -> {
            // Tape strip, top-left, slightly rotated.
            rotate(-12f, pivot = Offset(w * 0.16f, 8f)) {
                drawRect(
                    DowTokens.Bone.copy(alpha = 0.14f),
                    topLeft = Offset(w * 0.05f, 2f),
                    size = Size(w * 0.22f, 10f),
                )
                drawLine(
                    DowTokens.PaperShadow.copy(alpha = 0.16f),
                    Offset(w * 0.05f, 12f),
                    Offset(w * 0.27f, 12f),
                    1f,
                )
            }
        }
    }
}

/** Deckled paper edge used by envelopes, map sheets and torn tabs. */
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

// ===========================================================================
// Labels, seals, chips, tracks
// ===========================================================================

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
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.4.sp,
        )
    }
}

/**
 * Wax seal with a stamped imprint. [seed] varies the irregular rim deterministically; existing
 * call sites keep the three-argument form.
 */
@Composable
fun DowWaxSeal(
    label: String,
    modifier: Modifier = Modifier,
    color: Color = DowTokens.Oxblood,
    seed: Int = 0,
) {
    Box(
        modifier = modifier.size(34.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val radius = size.minDimension * 0.47f
            val points = 18
            val path = Path()
            for (i in 0 until points) {
                val angle = (i.toFloat() / points) * 2f * PI.toFloat()
                val wobble = 0.86f + 0.12f * sin(i * 2.7f + seed * 1.31f)
                val x = cx + cos(angle) * radius * wobble
                val y = cy + sin(angle) * radius * wobble
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(
                path,
                Brush.radialGradient(
                    listOf(color.copy(alpha = 0.97f), DowTokens.Blood),
                    center = Offset(w * 0.36f, h * 0.32f),
                    radius = radius * 1.5f,
                ),
            )
            drawPath(path, DowTokens.Ink.copy(alpha = 0.55f), style = Stroke(w * 0.035f))
            drawCircle(DowTokens.Bone.copy(alpha = 0.16f), radius * 0.58f, Offset(w * 0.4f, h * 0.35f))
        }
        Text(
            label,
            color = DowTokens.Bone,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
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
        Text(icon, color = accent, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
        Text(value.toString(), color = DowTokens.Ink, fontSize = 15.sp, fontWeight = FontWeight.Black)
        Text(label, color = DowTokens.InkMuted, fontSize = 9.sp, maxLines = 1)
    }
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
        Text(
            label.uppercase(),
            color = DowTokens.Parchment.copy(alpha = 0.7f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
        )
        Spacer(Modifier.width(4.dp))
        repeat(max) { index ->
            Box(
                Modifier
                    .size(if (index < value) 8.dp else 6.dp)
                    .clip(CircleShape)
                    .background(if (index < value) color else DowTokens.Parchment.copy(alpha = 0.15f)),
            )
            Spacer(Modifier.width(2.dp))
        }
        Text(value.toString(), color = DowTokens.ParchmentLight, fontSize = 12.sp, fontWeight = FontWeight.Black)
    }
}

/**
 * Brass rail track (morale, rounds, waste bundle). One home per value; the peg is the reading.
 */
@Composable
fun DowTrack(
    value: Int,
    max: Int,
    modifier: Modifier = Modifier,
    label: String? = null,
    pegColor: Color = DowTokens.Crimson,
    valueText: String = value.toString(),
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (label != null) {
            Text(
                label.uppercase(),
                color = DowTokens.Parchment.copy(alpha = 0.7f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
            )
            Spacer(Modifier.width(5.dp))
        }
        Canvas(Modifier.weight(1f).height(20.dp)) {
            val count = max.coerceIn(1, 20)
            val slot = size.width / count
            val cy = size.height / 2f
            repeat(count) { index ->
                val cx = slot * (index + 0.5f)
                drawCircle(DowTokens.Brass.copy(alpha = 0.55f), slot * 0.22f, Offset(cx, cy), style = Stroke(1.2f))
                drawCircle(DowTokens.Ink.copy(alpha = 0.25f), slot * 0.10f, Offset(cx, cy))
            }
            val pegIndex = value.coerceIn(0, count).let { if (it >= count) count - 1 else it }
            val px = slot * (pegIndex + 0.5f)
            drawCircle(DowTokens.Blood.copy(alpha = 0.45f), slot * 0.34f, Offset(px + 1.5f, cy + 2f))
            drawCircle(pegColor, slot * 0.30f, Offset(px, cy))
            drawCircle(DowTokens.Bone.copy(alpha = 0.45f), slot * 0.10f, Offset(px - slot * 0.08f, cy - slot * 0.08f))
        }
        Spacer(Modifier.width(4.dp))
        Text(valueText, color = DowTokens.ParchmentLight, fontSize = 12.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
fun DowChip(
    glyph: DowGlyph,
    count: Int,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    color: Color = DowTokens.Ink,
    contentDescription: String? = null,
) {
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = "$contentDescription $count" }
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .then(if (onClick != null) Modifier.minimumInteractiveComponentSize() else Modifier)
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (selected) DowTokens.Bone else DowTokens.ParchmentLight.copy(alpha = 0.9f),
            )
            .border(
                if (selected) DowTokens.StrongLine else DowTokens.Hairline,
                if (selected) DowTokens.Oxblood else DowTokens.Ink.copy(alpha = 0.35f),
                RoundedCornerShape(999.dp),
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .then(semanticsModifier)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DowGlyphIcon(glyph, Modifier.size(14.dp), color = if (count == 0) color.copy(alpha = 0.45f) else color)
        Text(
            count.toString(),
            color = if (count == 0) DowTokens.InkMuted else DowTokens.Ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
        )
    }
}

// ===========================================================================
// Glyphs
// ===========================================================================

/**
 * Original procedural icon language. No Material icons are used on cards, tokens, tracks or the
 * board. Shape + glyph + label + position always carry the meaning, never color alone.
 */
enum class DowGlyph {
    TIN,
    JERRYCAN,
    PILL,
    RIFLE,
    WRENCH,
    BUST,
    CARTRIDGE,
    FLASK,
    BUNDLE,
    EAR,
    SHAMBLER,
    PLANKS,
    SNOWFLAKE,
    DROP,
    BLACK_DROP,
    TEETH,
    BELL,
    PINNED_SHEET,
    RADIO_TOWER,
    DOOR,
    HOUSE,
    CROSSROADS,
    SEAL,
}

@Composable
fun DowGlyphIcon(
    glyph: DowGlyph,
    modifier: Modifier = Modifier,
    color: Color = DowTokens.Ink,
    contentDescription: String? = null,
) {
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Canvas(modifier.then(semanticsModifier)) {
        drawDowGlyph(glyph, color)
    }
}

/** Draw the shared glyph set into any DrawScope (board, card scene, die face). */
fun DrawScope.drawDowGlyph(glyph: DowGlyph, color: Color) {
    val w = size.width
    val h = size.height
    val s = size.minDimension
    val stroke = (s * 0.09f).coerceAtLeast(1.2f)
    val fill = color
    val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float = stroke) {
        drawLine(color, Offset(x1 * w, y1 * h), Offset(x2 * w, y2 * h), width, StrokeCap.Round)
    }

    when (glyph) {
        DowGlyph.TIN -> {
            drawRoundRect(
                fill,
                topLeft = Offset(w * 0.27f, h * 0.32f),
                size = Size(w * 0.46f, h * 0.46f),
                cornerRadius = CornerRadius(w * 0.05f),
            )
            drawOval(
                color,
                topLeft = Offset(w * 0.27f, h * 0.22f),
                size = Size(w * 0.46f, h * 0.16f),
                style = style,
            )
            line(0.73f, 0.38f, 0.85f, 0.38f, stroke * 1.3f)
            drawCircle(fill, s * 0.045f, Offset(w * 0.85f, h * 0.32f))
        }
        DowGlyph.JERRYCAN -> {
            drawRoundRect(
                color,
                topLeft = Offset(w * 0.27f, h * 0.33f),
                size = Size(w * 0.46f, h * 0.46f),
                cornerRadius = CornerRadius(w * 0.05f),
                style = style,
            )
            drawArc(
                color,
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(w * 0.42f, h * 0.12f),
                size = Size(w * 0.18f, h * 0.24f),
                style = style,
            )
            line(0.36f, 0.45f, 0.64f, 0.65f)
            drawCircle(fill, s * 0.04f, Offset(w * 0.36f, h * 0.30f))
        }
        DowGlyph.PILL -> {
            rotate(-45f, pivot = Offset(w * 0.5f, h * 0.5f)) {
                drawRoundRect(
                    color,
                    topLeft = Offset(w * 0.29f, h * 0.42f),
                    size = Size(w * 0.42f, h * 0.17f),
                    cornerRadius = CornerRadius(h * 0.09f),
                    style = style,
                )
                drawLine(
                    color,
                    Offset(w * 0.5f, h * 0.42f),
                    Offset(w * 0.5f, h * 0.59f),
                    stroke,
                )
            }
        }
        DowGlyph.RIFLE -> {
            line(0.12f, 0.74f, 0.82f, 0.34f, stroke * 1.2f)
            val stock = Path().apply {
                moveTo(w * 0.12f, h * 0.74f)
                lineTo(w * 0.22f, h * 0.82f)
                lineTo(w * 0.30f, h * 0.66f)
                close()
            }
            drawPath(stock, fill)
            drawArc(
                color,
                startAngle = 200f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(w * 0.42f, h * 0.55f),
                size = Size(w * 0.16f, h * 0.18f),
                style = Stroke(stroke * 0.8f),
            )
        }
        DowGlyph.WRENCH -> {
            drawCircle(color, s * 0.17f, Offset(w * 0.34f, h * 0.34f), style = style)
            drawCircle(color, s * 0.07f, Offset(w * 0.34f, h * 0.34f), style = Stroke(stroke * 0.8f))
            line(0.46f, 0.46f, 0.8f, 0.8f, stroke * 1.3f)
            drawCircle(fill, s * 0.06f, Offset(w * 0.82f, h * 0.82f))
        }
        DowGlyph.BUST -> {
            drawCircle(fill, s * 0.13f, Offset(w * 0.5f, h * 0.33f))
            val shoulders = Path().apply {
                moveTo(w * 0.23f, h * 0.82f)
                cubicTo(w * 0.27f, h * 0.57f, w * 0.73f, h * 0.57f, w * 0.77f, h * 0.82f)
                close()
            }
            drawPath(shoulders, fill)
        }
        DowGlyph.CARTRIDGE -> {
            drawRoundRect(
                color,
                topLeft = Offset(w * 0.43f, h * 0.20f),
                size = Size(w * 0.14f, h * 0.48f),
                cornerRadius = CornerRadius(w * 0.07f),
                style = style,
            )
            line(0.38f, 0.70f, 0.62f, 0.70f, stroke * 1.3f)
            line(0.47f, 0.28f, 0.53f, 0.28f, stroke * 0.8f)
        }
        DowGlyph.FLASK -> {
            val flask = Path().apply {
                moveTo(w * 0.43f, h * 0.18f)
                lineTo(w * 0.43f, h * 0.42f)
                lineTo(w * 0.24f, h * 0.79f)
                lineTo(w * 0.76f, h * 0.79f)
                lineTo(w * 0.57f, h * 0.42f)
                lineTo(w * 0.57f, h * 0.18f)
                close()
            }
            drawPath(flask, color, style = style)
            line(0.38f, 0.18f, 0.62f, 0.18f)
            line(0.30f, 0.64f, 0.70f, 0.64f, stroke * 0.8f)
            drawCircle(fill, s * 0.05f, Offset(w * 0.44f, h * 0.70f))
        }
        DowGlyph.BUNDLE -> {
            val bundle = Path().apply {
                moveTo(w * 0.28f, h * 0.40f)
                lineTo(w * 0.42f, h * 0.24f)
                lineTo(w * 0.70f, h * 0.28f)
                lineTo(w * 0.78f, h * 0.56f)
                lineTo(w * 0.60f, h * 0.80f)
                lineTo(w * 0.31f, h * 0.72f)
                close()
            }
            drawPath(bundle, color, style = style)
            line(0.31f, 0.52f, 0.72f, 0.49f, stroke * 0.8f)
            line(0.5f, 0.25f, 0.5f, 0.78f, stroke * 0.8f)
        }
        DowGlyph.EAR -> {
            drawCircle(color, s * 0.12f, Offset(w * 0.34f, h * 0.54f), style = Stroke(stroke * 0.9f))
            drawArc(
                color,
                startAngle = -70f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.40f, h * 0.31f),
                size = Size(w * 0.18f, h * 0.42f),
                style = style,
            )
            drawArc(
                color,
                startAngle = -60f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(w * 0.48f, h * 0.23f),
                size = Size(w * 0.26f, h * 0.58f),
                style = Stroke(stroke * 0.8f),
            )
        }
        DowGlyph.SHAMBLER -> {
            drawCircle(fill, s * 0.12f, Offset(w * 0.42f, h * 0.30f))
            val body = Path().apply {
                moveTo(w * 0.22f, h * 0.80f)
                cubicTo(w * 0.27f, h * 0.52f, w * 0.57f, h * 0.52f, w * 0.63f, h * 0.80f)
                close()
            }
            drawPath(body, fill)
            line(0.26f, 0.58f, 0.14f, 0.79f, stroke * 1.1f)
            line(0.60f, 0.58f, 0.72f, 0.79f, stroke * 1.1f)
            drawCircle(DowTokens.Frost, s * 0.026f, Offset(w * 0.38f, h * 0.27f))
            drawCircle(DowTokens.Frost, s * 0.026f, Offset(w * 0.47f, h * 0.27f))
        }
        DowGlyph.PLANKS -> {
            rotate(-8f, pivot = Offset(w * 0.5f, h * 0.5f)) {
                drawRoundRect(
                    fill,
                    topLeft = Offset(w * 0.18f, h * 0.26f),
                    size = Size(w * 0.64f, h * 0.13f),
                    cornerRadius = CornerRadius(h * 0.03f),
                )
                drawRoundRect(
                    fill,
                    topLeft = Offset(w * 0.22f, h * 0.46f),
                    size = Size(w * 0.60f, h * 0.13f),
                    cornerRadius = CornerRadius(h * 0.03f),
                )
                drawRoundRect(
                    fill,
                    topLeft = Offset(w * 0.25f, h * 0.66f),
                    size = Size(w * 0.56f, h * 0.13f),
                    cornerRadius = CornerRadius(h * 0.03f),
                )
            }
        }
        DowGlyph.SNOWFLAKE -> {
            repeat(3) { index ->
                val angle = index * 60f
                rotate(angle, pivot = Offset(w * 0.5f, h * 0.5f)) {
                    line(0.5f, 0.14f, 0.5f, 0.86f, stroke * 0.8f)
                    line(0.5f, 0.28f, 0.40f, 0.19f, stroke * 0.7f)
                    line(0.5f, 0.28f, 0.60f, 0.19f, stroke * 0.7f)
                    line(0.5f, 0.72f, 0.40f, 0.81f, stroke * 0.7f)
                    line(0.5f, 0.72f, 0.60f, 0.81f, stroke * 0.7f)
                }
            }
        }
        DowGlyph.DROP, DowGlyph.BLACK_DROP -> {
            val drop = Path().apply {
                moveTo(w * 0.5f, h * 0.14f)
                cubicTo(w * 0.68f, h * 0.38f, w * 0.76f, h * 0.56f, w * 0.66f, h * 0.74f)
                cubicTo(w * 0.56f, h * 0.88f, w * 0.36f, h * 0.84f, w * 0.32f, h * 0.68f)
                cubicTo(w * 0.28f, h * 0.52f, w * 0.40f, h * 0.34f, w * 0.5f, h * 0.14f)
                close()
            }
            drawPath(drop, color, style = style)
            if (glyph == DowGlyph.BLACK_DROP) {
                line(0.5f, 0.36f, 0.5f, 0.64f, stroke * 0.9f)
            }
        }
        DowGlyph.TEETH -> {
            drawArc(
                color,
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(w * 0.16f, h * 0.22f),
                size = Size(w * 0.68f, h * 0.52f),
                style = style,
            )
            repeat(3) { index ->
                val centerX = w * (0.34f + index * 0.16f)
                val notch = Path().apply {
                    moveTo(centerX - w * 0.045f, h * 0.33f)
                    lineTo(centerX, h * 0.45f)
                    lineTo(centerX + w * 0.045f, h * 0.33f)
                    close()
                }
                drawPath(notch, fill)
            }
        }
        DowGlyph.BELL -> {
            val bell = Path().apply {
                moveTo(w * 0.30f, h * 0.70f)
                cubicTo(w * 0.34f, h * 0.62f, w * 0.34f, h * 0.30f, w * 0.50f, h * 0.20f)
                cubicTo(w * 0.66f, h * 0.30f, w * 0.66f, h * 0.62f, w * 0.70f, h * 0.70f)
                close()
            }
            drawPath(bell, color, style = style)
            line(0.28f, 0.72f, 0.72f, 0.72f)
            drawCircle(fill, s * 0.055f, Offset(w * 0.5f, h * 0.79f))
            drawCircle(fill, s * 0.04f, Offset(w * 0.5f, h * 0.14f))
        }
        DowGlyph.PINNED_SHEET -> {
            drawRoundRect(
                color,
                topLeft = Offset(w * 0.27f, h * 0.22f),
                size = Size(w * 0.46f, h * 0.58f),
                cornerRadius = CornerRadius(w * 0.03f),
                style = style,
            )
            repeat(3) { index ->
                line(0.35f, 0.42f + index * 0.11f, 0.65f, 0.42f + index * 0.11f, stroke * 0.65f)
            }
            drawCircle(DowTokens.Crimson, s * 0.055f, Offset(w * 0.5f, h * 0.20f))
        }
        DowGlyph.RADIO_TOWER -> {
            line(0.5f, 0.18f, 0.28f, 0.82f, stroke * 0.8f)
            line(0.5f, 0.18f, 0.72f, 0.82f, stroke * 0.8f)
            line(0.36f, 0.58f, 0.64f, 0.58f, stroke * 0.7f)
            line(0.42f, 0.42f, 0.58f, 0.42f, stroke * 0.7f)
            drawArc(
                color,
                startAngle = -60f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(w * 0.53f, h * 0.10f),
                size = Size(w * 0.34f, h * 0.34f),
                style = Stroke(stroke * 0.65f),
            )
            drawCircle(fill, s * 0.05f, Offset(w * 0.5f, h * 0.18f))
        }
        DowGlyph.DOOR -> {
            val arch = Path().apply {
                moveTo(w * 0.30f, h * 0.84f)
                lineTo(w * 0.30f, h * 0.42f)
                cubicTo(w * 0.30f, h * 0.20f, w * 0.70f, h * 0.20f, w * 0.70f, h * 0.42f)
                lineTo(w * 0.70f, h * 0.84f)
                close()
            }
            drawPath(arch, color, style = style)
            line(0.5f, 0.48f, 0.5f, 0.72f, stroke * 0.9f)
            drawCircle(fill, s * 0.04f, Offset(w * 0.5f, h * 0.72f))
            drawCircle(fill, s * 0.04f, Offset(w * 0.5f, h * 0.48f))
            line(0.64f, 0.58f, 0.72f, 0.58f, stroke * 0.8f)
        }
        DowGlyph.HOUSE -> {
            val roof = Path().apply {
                moveTo(w * 0.16f, h * 0.46f)
                lineTo(w * 0.5f, h * 0.18f)
                lineTo(w * 0.84f, h * 0.46f)
            }
            drawPath(roof, color, style = style)
            drawRoundRect(
                color,
                topLeft = Offset(w * 0.26f, h * 0.46f),
                size = Size(w * 0.48f, h * 0.36f),
                cornerRadius = CornerRadius(w * 0.03f),
                style = style,
            )
            drawRoundRect(fill, topLeft = Offset(w * 0.45f, h * 0.60f), size = Size(w * 0.12f, h * 0.22f), cornerRadius = CornerRadius(w * 0.02f))
            drawRect(fill, topLeft = Offset(w * 0.68f, h * 0.20f), size = Size(w * 0.08f, h * 0.18f))
        }
        DowGlyph.CROSSROADS -> {
            line(0.5f, 0.24f, 0.5f, 0.86f, stroke * 1.1f)
            drawRoundRect(fill, topLeft = Offset(w * 0.16f, h * 0.30f), size = Size(w * 0.44f, h * 0.14f), cornerRadius = CornerRadius(w * 0.02f))
            drawRoundRect(fill, topLeft = Offset(w * 0.46f, h * 0.52f), size = Size(w * 0.38f, h * 0.14f), cornerRadius = CornerRadius(w * 0.02f))
            line(0.24f, 0.37f, 0.30f, 0.37f, stroke * 0.6f)
            line(0.70f, 0.59f, 0.76f, 0.59f, stroke * 0.6f)
        }
        DowGlyph.SEAL -> {
            drawCircle(color, s * 0.28f, Offset(w * 0.5f, h * 0.5f), style = style)
            drawCircle(color, s * 0.09f, Offset(w * 0.5f, h * 0.5f), style = Stroke(stroke * 0.7f))
            repeat(4) { index ->
                val angle = index * 90f
                rotate(angle, pivot = Offset(w * 0.5f, h * 0.5f)) {
                    line(0.5f, 0.28f, 0.5f, 0.37f, stroke * 0.7f)
                }
            }
        }
    }
}

// ===========================================================================
// Dice
// ===========================================================================

/**
 * Legacy d6 face kept for existing call sites. New work should prefer [DowPolyhedralDie].
 */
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
            .graphicsLayer { rotationZ = if (spent) 8f else 0f; alpha = if (spent) 0.62f else 1f }
            .shadow(if (selected) 7.dp else 3.dp, RoundedCornerShape(5.dp))
            .clip(RoundedCornerShape(5.dp))
            .background(face)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) DowTokens.Brass else DowTokens.Ink.copy(alpha = 0.7f),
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

/** Face symbols a polyhedral die can display. Mirrors the dice-system symbol vocabulary. */
enum class DowDieFaceGlyph { PIP, STAR, BLANK, WOUND, FROSTBITE, BITTEN }

/**
 * Physical polyhedral die shell. The silhouette is a true n-gon (d6 hex, d8 octagon, d10 decagon,
 * d12 dodecagon, d16 hexadecagon); the face sits on an inner polygon with a cut rim, a cast shadow
 * and a sides badge. Exposure bodies default to [DowTokens.ExposureRose]; action bodies to
 * parchment.
 *
 * The typed `DowDieInstance`/`DowDieKind` overload lands with `DowDiceSystem.kt`; until then the
 * HUD and board map their die state onto these primitives.
 */
@Composable
fun DowPolyhedralDie(
    rank: Int,
    sides: Int,
    modifier: Modifier = Modifier,
    glyph: DowDieFaceGlyph = DowDieFaceGlyph.PIP,
    rimColor: Color = DowTokens.Brass,
    selected: Boolean = false,
    spent: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit = {},
) {
    val faceSides = sides.coerceIn(4, 20)
    val isExposure = glyph == DowDieFaceGlyph.BLANK ||
        glyph == DowDieFaceGlyph.WOUND ||
        glyph == DowDieFaceGlyph.FROSTBITE ||
        glyph == DowDieFaceGlyph.BITTEN
    val body = if (isExposure) DowTokens.ExposureRose else DowTokens.ParchmentLight
    val bodyLight = if (isExposure) Color(0xFFC77A85) else DowTokens.Bone
    val bodyDark = if (isExposure) DowTokens.Blood else DowTokens.ParchmentWarm
    val faceInk = if (isExposure) DowTokens.Bone else DowTokens.Ink

    Box(
        modifier = modifier
            .size(if (faceSides >= 10) 40.dp else 36.dp)
            .graphicsLayer {
                rotationZ = if (spent) 7f else 0f
                alpha = if (spent) 0.5f else 1f
            }
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val radius = size.minDimension * 0.44f
            val outer = polygonPath(faceSides, cx, cy, radius)
            // Contact shadow and die extrusion.
            drawPath(
                polygonPath(faceSides, cx + radius * 0.05f, cy + radius * 0.10f, radius),
                DowTokens.Ink.copy(alpha = 0.22f),
            )
            drawPath(
                polygonPath(faceSides, cx + radius * 0.02f, cy + radius * 0.05f, radius),
                bodyDark,
            )
            drawPath(
                outer,
                Brush.linearGradient(
                    listOf(bodyLight, body, bodyDark),
                    start = Offset(cx - radius, cy - radius),
                    end = Offset(cx + radius, cy + radius),
                ),
            )
            drawPath(outer, rimColor, style = Stroke(w * 0.045f, join = StrokeJoin.Round))
            if (selected) {
                drawPath(
                    polygonPath(faceSides, cx, cy, radius + w * 0.045f),
                    DowTokens.Hazard,
                    style = Stroke(w * 0.035f, join = StrokeJoin.Round),
                )
            }
            // Inner face plate.
            val inner = polygonPath(faceSides, cx, cy, radius * 0.72f)
            drawPath(inner, body.copy(alpha = 0.42f))
            drawPath(inner, DowTokens.Ink.copy(alpha = 0.22f), style = Stroke(w * 0.02f))
            if (glyph == DowDieFaceGlyph.PIP && rank in 1..6) {
                val pipColor = faceInk.copy(alpha = 0.9f)
                val r = radius * 0.11f
                fun pip(x: Float, y: Float) = drawCircle(
                    pipColor,
                    r,
                    Offset(cx + radius * x, cy + radius * y),
                )
                when (rank) {
                    1 -> pip(0f, 0f)
                    2 -> { pip(-0.35f, -0.35f); pip(0.35f, 0.35f) }
                    3 -> { pip(-0.38f, -0.38f); pip(0f, 0f); pip(0.38f, 0.38f) }
                    4 -> { pip(-0.34f, -0.34f); pip(0.34f, -0.34f); pip(-0.34f, 0.34f); pip(0.34f, 0.34f) }
                    5 -> {
                        pip(-0.40f, -0.40f); pip(0.40f, -0.40f); pip(0f, 0f)
                        pip(-0.40f, 0.40f); pip(0.40f, 0.40f)
                    }
                    6 -> {
                        pip(-0.36f, -0.44f); pip(0.36f, -0.44f)
                        pip(-0.36f, 0f); pip(0.36f, 0f)
                        pip(-0.36f, 0.44f); pip(0.36f, 0.44f)
                    }
                }
            } else if (glyph == DowDieFaceGlyph.BLANK) {
                drawCircle(faceInk.copy(alpha = 0.4f), radius * 0.09f, Offset(cx, cy), style = Stroke(w * 0.02f))
            } else if (glyph != DowDieFaceGlyph.PIP) {
                withTransform({
                    translate(left = cx - radius * 0.48f, top = cy - radius * 0.48f)
                    scale(scaleX = 0.52f, scaleY = 0.52f, pivot = Offset.Zero)
                }) {
                    drawDowGlyph(
                        when (glyph) {
                            DowDieFaceGlyph.WOUND -> DowGlyph.DROP
                            DowDieFaceGlyph.FROSTBITE -> DowGlyph.SNOWFLAKE
                            DowDieFaceGlyph.BITTEN -> DowGlyph.TEETH
                            DowDieFaceGlyph.STAR -> DowGlyph.SEAL
                        },
                        faceInk.copy(alpha = 0.85f),
                    )
                }
            }
        }
        if (glyph == DowDieFaceGlyph.PIP && rank > 6) {
            Text(
                rank.toString(),
                color = faceInk,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                fontFamily = DowType.Instrument.fontFamily,
            )
        }
        Text(
            "d$faceSides",
            color = rimColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            fontFamily = DowType.Micro.fontFamily,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 2.dp, bottom = 1.dp),
        )
    }
}

private fun polygonPath(sides: Int, cx: Float, cy: Float, radius: Float): Path {
    val path = Path()
    val n = sides.coerceAtLeast(3)
    for (index in 0 until n) {
        val angle = (-90f + 360f * index / n) * PI.toFloat() / 180f
        val x = cx + cos(angle) * radius
        val y = cy + sin(angle) * radius
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

// ===========================================================================
// Condition and helpless tokens
// ===========================================================================

enum class DowConditionKind { BLEED, FROSTBITE, DESPAIR }

@Composable
fun DowConditionToken(
    kind: DowConditionKind,
    modifier: Modifier = Modifier,
    count: Int = 1,
    size: Dp = 18.dp,
    filled: Boolean = true,
) {
    val accent = when (kind) {
        DowConditionKind.BLEED -> DowTokens.Crimson
        DowConditionKind.FROSTBITE -> DowTokens.Frost
        DowConditionKind.DESPAIR -> DowTokens.Ink
    }
    val glyphInk = when (kind) {
        DowConditionKind.BLEED -> DowTokens.Crimson
        DowConditionKind.FROSTBITE -> DowTokens.Steel
        DowConditionKind.DESPAIR -> DowTokens.Ink
    }
    val glyph = when (kind) {
        DowConditionKind.BLEED -> DowGlyph.DROP
        DowConditionKind.FROSTBITE -> DowGlyph.SNOWFLAKE
        DowConditionKind.DESPAIR -> DowGlyph.BLACK_DROP
    }
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(DowTokens.Blood.copy(alpha = 0.25f), this.size.minDimension * 0.48f, Offset(2f, 2f))
            drawCircle(
                if (filled) DowTokens.Bone else DowTokens.Parchment.copy(alpha = 0.5f),
                this.size.minDimension * 0.45f,
            )
            drawCircle(
                accent,
                this.size.minDimension * 0.45f,
                style = Stroke(this.size.minDimension * 0.09f),
            )
        }
        DowGlyphIcon(glyph, Modifier.fillMaxSize(0.56f), color = glyphInk)
        if (count > 1) {
            Text(
                count.toString(),
                color = DowTokens.Bone,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .background(accent, CircleShape)
                    .padding(horizontal = 2.dp),
            )
        }
    }
}

@Composable
fun DowBleedToken(count: Int = 1, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    DowConditionToken(DowConditionKind.BLEED, modifier, count, size)
}

@Composable
fun DowFrostbiteToken(count: Int = 1, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    DowConditionToken(DowConditionKind.FROSTBITE, modifier, count, size)
}

@Composable
fun DowDespairToken(count: Int = 1, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    DowConditionToken(DowConditionKind.DESPAIR, modifier, count, size)
}

/**
 * A named helpless person: bowed figure, blanket, 24dp visual inside a 48dp hit target. The name
 * is exposed through semantics; the inspector shows the nameplate.
 */
@Composable
fun DowHelplessToken(
    name: String,
    modifier: Modifier = Modifier,
    portraitSeed: Int = name.hashCode(),
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(28.dp)) {
            val w = size.width
            val h = size.height
            val palette = bustPalette(portraitSeed)
            // Seated body and blanket.
            drawOval(DowTokens.Ink.copy(alpha = 0.22f), topLeft = Offset(w * 0.14f, h * 0.78f), size = Size(w * 0.72f, h * 0.16f))
            val blanket = Path().apply {
                moveTo(w * 0.20f, h * 0.50f)
                cubicTo(w * 0.26f, h * 0.28f, w * 0.60f, h * 0.30f, w * 0.66f, h * 0.52f)
                lineTo(w * 0.74f, h * 0.84f)
                lineTo(w * 0.26f, h * 0.86f)
                close()
            }
            drawPath(blanket, DowTokens.Manila)
            drawPath(blanket, DowTokens.PaperShadow.copy(alpha = 0.7f), style = Stroke(1f))
            drawCircle(palette.skin, w * 0.15f, Offset(w * 0.46f, h * 0.34f))
            val hair = Path().apply {
                moveTo(w * 0.31f, h * 0.31f)
                cubicTo(w * 0.34f, h * 0.16f, w * 0.58f, h * 0.16f, w * 0.61f, h * 0.31f)
                close()
            }
            drawPath(hair, palette.hair)
            drawLine(DowTokens.Ink.copy(alpha = 0.5f), Offset(w * 0.33f, h * 0.34f), Offset(w * 0.40f, h * 0.34f), 1.2f)
            drawLine(DowTokens.Ink.copy(alpha = 0.5f), Offset(w * 0.52f, h * 0.34f), Offset(w * 0.59f, h * 0.34f), 1.2f)
            // Bowed shoulders.
            drawArc(
                palette.coat,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.28f, h * 0.48f),
                size = Size(w * 0.36f, h * 0.24f),
                style = Stroke(w * 0.10f, cap = StrokeCap.Round),
            )
        }
        if (selected) {
            Box(Modifier.fillMaxSize().border(2.dp, DowTokens.Brass, CircleShape))
        }
    }
}

// ===========================================================================
// Standees and portraits
// ===========================================================================

/**
 * Legacy standee entry point (avatar-based). Kept for existing board/HUD call sites. The name is
 * now exposed through semantics instead of the old transparent 1sp text.
 */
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
            .graphicsLayer {
                alpha = if (dead) 0.55f else 1f
                rotationZ = if (dead) 12f else 0f
                translationY = if (selected) -4.dp.toPx() else 0f
            }
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawOval(
                color = Color.Black.copy(alpha = 0.32f),
                topLeft = Offset(w * 0.15f, h * 0.78f),
                size = Size(w * 0.7f, h * 0.16f),
            )
            drawOval(
                playerColor.copy(alpha = 0.55f),
                topLeft = Offset(w * 0.14f, h * 0.76f),
                size = Size(w * 0.72f, h * 0.16f),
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
            drawPath(path, DowTokens.Bone.copy(alpha = 0.75f), style = Stroke(w * 0.025f))
            drawCircle(playerColor, w * 0.34f, Offset(w * 0.5f, h * 0.28f))
            drawCircle(DowTokens.Bone, w * 0.26f, Offset(w * 0.5f, h * 0.28f))
        }
        PixelAvatarImage(avatarId, Modifier.size(20.dp).clip(CircleShape))
        if (selected) {
            Box(Modifier.fillMaxSize().border(2.dp, DowTokens.Brass, CircleShape))
        }
        if (wounds > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(DowTokens.Crimson),
                contentAlignment = Alignment.Center,
            ) {
                Text(wounds.toString(), color = DowTokens.Bone, fontSize = 9.sp, fontWeight = FontWeight.Black)
            }
        }
        if (frostbite) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(DowTokens.Frost)
                    .border(1.dp, DowTokens.Bone, CircleShape),
            )
        }
        if (dead) {
            Text(
                "LOST",
                color = DowTokens.Crimson,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.6.sp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer { rotationZ = -16f },
            )
        }
    }
}

/**
 * Die-cut full-body standee with a procedurally drawn 1950s ID portrait. The same portrait seed is
 * used by [DowPortrait], [DowSurvivorMini] and the survivor card.
 *
 * Conditions are three-slot glyphs on the base; dead standees lie flat with a `LOST` stamp.
 */
@Composable
fun DowStandee(
    portraitSeed: Int,
    name: String,
    playerColor: Color,
    wounds: Int = 0,
    frostbite: Int = 0,
    despair: Int = 0,
    dead: Boolean = false,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val conditionText = buildString {
        append(name)
        if (wounds > 0) append(", $wounds wounds")
        if (frostbite > 0) append(", frostbite")
        if (despair > 0) append(", despair")
        if (dead) append(", lost")
        if (selected) append(", selected")
    }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .semantics { contentDescription = conditionText },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .graphicsLayer {
                    alpha = if (dead) 0.55f else 1f
                    rotationZ = if (dead) 84f else 0f
                    translationY = if (selected && !dead) -4.dp.toPx() else 0f
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val palette = bustPalette(portraitSeed)
                // Acrylic base with player-color rim.
                drawOval(Color.Black.copy(alpha = 0.30f), topLeft = Offset(w * 0.12f, h * 0.79f), size = Size(w * 0.76f, h * 0.16f))
                drawOval(playerColor.copy(alpha = 0.55f), topLeft = Offset(w * 0.12f, h * 0.77f), size = Size(w * 0.76f, h * 0.16f))
                drawOval(Color.White.copy(alpha = 0.14f), topLeft = Offset(w * 0.18f, h * 0.78f), size = Size(w * 0.64f, h * 0.10f))
                // Die-cut silhouette with a Bone cut edge and dark extrusion.
                val body = Path().apply {
                    moveTo(w * 0.50f, h * 0.06f)
                    cubicTo(w * 0.64f, h * 0.06f, w * 0.68f, h * 0.24f, w * 0.63f, h * 0.34f)
                    cubicTo(w * 0.81f, h * 0.43f, w * 0.78f, h * 0.78f, w * 0.72f, h * 0.82f)
                    lineTo(w * 0.28f, h * 0.82f)
                    cubicTo(w * 0.22f, h * 0.78f, w * 0.19f, h * 0.43f, w * 0.37f, h * 0.34f)
                    cubicTo(w * 0.32f, h * 0.24f, w * 0.36f, h * 0.06f, w * 0.50f, h * 0.06f)
                    close()
                }
                withTransform({ translate(left = w * 0.015f, top = h * 0.025f) }) {
                    drawPath(body, DowTokens.Ink.copy(alpha = 0.45f))
                }
                drawPath(body, palette.coat)
                drawPath(body, DowTokens.Bone.copy(alpha = 0.85f), style = Stroke(w * 0.035f))
                // Face and collar.
                drawCircle(palette.skin, w * 0.15f, Offset(w * 0.50f, h * 0.27f))
                val hair = Path().apply {
                    moveTo(w * 0.35f, h * 0.25f)
                    cubicTo(w * 0.37f, h * 0.12f, w * 0.63f, h * 0.12f, w * 0.65f, h * 0.25f)
                    lineTo(w * 0.60f, h * 0.19f)
                    lineTo(w * 0.40f, h * 0.19f)
                    close()
                }
                drawPath(hair, palette.hair)
                drawLine(DowTokens.Ink.copy(alpha = 0.7f), Offset(w * 0.43f, h * 0.27f), Offset(w * 0.47f, h * 0.27f), 1.1f)
                drawLine(DowTokens.Ink.copy(alpha = 0.7f), Offset(w * 0.53f, h * 0.27f), Offset(w * 0.57f, h * 0.27f), 1.1f)
                drawLine(palette.hair, Offset(w * 0.50f, h * 0.30f), Offset(w * 0.50f, h * 0.33f), 1f)
                val collar = Path().apply {
                    moveTo(w * 0.38f, h * 0.40f)
                    lineTo(w * 0.50f, h * 0.52f)
                    lineTo(w * 0.62f, h * 0.40f)
                    lineTo(w * 0.58f, h * 0.36f)
                    lineTo(w * 0.50f, h * 0.45f)
                    lineTo(w * 0.42f, h * 0.36f)
                    close()
                }
                drawPath(collar, DowTokens.Bone.copy(alpha = 0.9f))
                // A seeded silhouette prop: scarf, watch cap or shoulder strap. The card portrait
                // and the standee then share both the face and one readable role cue.
                when (portraitSeed.mod(3)) {
                    0 -> drawLine(
                        palette.coatDark,
                        Offset(w * 0.38f, h * 0.40f),
                        Offset(w * 0.62f, h * 0.43f),
                        w * 0.06f,
                        StrokeCap.Round,
                    )
                    1 -> drawRoundRect(
                        palette.hair,
                        topLeft = Offset(w * 0.36f, h * 0.13f),
                        size = Size(w * 0.28f, h * 0.08f),
                        cornerRadius = CornerRadius(w * 0.03f),
                    )
                    else -> drawLine(
                        DowTokens.PaperShadow.copy(alpha = 0.85f),
                        Offset(w * 0.34f, h * 0.42f),
                        Offset(w * 0.66f, h * 0.72f),
                        w * 0.045f,
                        StrokeCap.Round,
                    )
                }
                // Condition notches on the base: bleed, frostbite, despair.
                var notchX = w * 0.30f
                repeat(wounds.coerceAtMost(3)) {
                    drawCircle(DowTokens.Crimson, w * 0.025f, Offset(notchX, h * 0.86f))
                    notchX += w * 0.07f
                }
                repeat(frostbite.coerceAtMost(3)) {
                    drawCircle(DowTokens.Ice, w * 0.025f, Offset(notchX, h * 0.86f))
                    notchX += w * 0.07f
                }
                repeat(despair.coerceAtMost(3)) {
                    drawCircle(DowTokens.Ink, w * 0.025f, Offset(notchX, h * 0.86f))
                    notchX += w * 0.07f
                }
            }
            // The same portrait seed as the card, clipped into the die-cut head.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 2.dp)
                    .size(13.dp)
                    .clip(CircleShape)
                    .border(1.dp, DowTokens.Bone.copy(alpha = 0.8f), CircleShape),
            ) {
                DowPortrait(
                    portraitSeed = portraitSeed,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        if (selected) {
            Text(
                name,
                color = DowTokens.Ink,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 14.dp)
                    .widthIn(max = 92.dp)
                    .background(DowTokens.Bone, RoundedCornerShape(2.dp))
                    .border(1.dp, DowTokens.Brass, RoundedCornerShape(2.dp))
                    .padding(horizontal = 3.dp, vertical = 1.dp),
            )
        }
    }
}

/**
 * Original 1950s ID-badge bust. The portrait seed fixes the palette, hair and coat; the same seed
 * must be used on the card, standee and roster mini-card.
 */
@Composable
fun DowPortrait(
    portraitSeed: Int,
    modifier: Modifier = Modifier,
    playerColor: Color? = null,
    contentDescription: String? = null,
) {
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Canvas(modifier.then(semanticsModifier)) {
        val w = size.width
        val h = size.height
        val palette = bustPalette(portraitSeed)
        drawRect(
            Brush.verticalGradient(
                listOf(palette.backLight, palette.backDark),
            ),
        )
        // Blurred 2-stop location background hint.
        drawCircle(palette.backLight.copy(alpha = 0.5f), w * 0.45f, Offset(w * 0.22f, h * 0.24f))
        drawRect(
            Brush.verticalGradient(
                listOf(Color.Transparent, DowTokens.Ink.copy(alpha = 0.45f)),
                startY = h * 0.45f,
                endY = h,
            ),
        )
        // Bust.
        val headCenter = Offset(w * 0.52f, h * 0.44f)
        val headRadius = size.minDimension * 0.20f
        drawOval(
            palette.coat,
            topLeft = Offset(w * 0.20f, h * 0.58f),
            size = Size(w * 0.64f, h * 0.52f),
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.20f, h * 1.02f)
                cubicTo(w * 0.24f, h * 0.70f, w * 0.40f, h * 0.62f, w * 0.52f, h * 0.62f)
                cubicTo(w * 0.64f, h * 0.62f, w * 0.80f, h * 0.70f, w * 0.84f, h * 1.02f)
                close()
            },
            palette.coatDark,
        )
        drawCircle(palette.skin, headRadius, headCenter)
        drawCircle(palette.skinShadow, headRadius, headCenter + Offset(headRadius * 0.18f, headRadius * 0.12f))
        drawCircle(palette.skin, headRadius * 0.88f, headCenter)
        // Hair cap.
        val hair = Path().apply {
            moveTo(w * 0.32f, h * 0.40f)
            cubicTo(w * 0.34f, h * 0.22f, w * 0.70f, h * 0.22f, w * 0.72f, h * 0.40f)
            lineTo(w * 0.64f, h * 0.35f)
            lineTo(w * 0.40f, h * 0.35f)
            close()
        }
        drawPath(hair, palette.hair)
        // Eyes, brow, mouth.
        val eyeY = h * 0.43f
        drawCircle(DowTokens.Ink.copy(alpha = 0.82f), headRadius * 0.075f, Offset(w * 0.46f, eyeY))
        drawCircle(DowTokens.Ink.copy(alpha = 0.82f), headRadius * 0.075f, Offset(w * 0.58f, eyeY))
        drawLine(palette.hair, Offset(w * 0.42f, h * 0.38f), Offset(w * 0.49f, h * 0.375f), 1.2f)
        drawLine(palette.hair, Offset(w * 0.55f, h * 0.375f), Offset(w * 0.62f, h * 0.38f), 1.2f)
        drawLine(DowTokens.Blood.copy(alpha = 0.55f), Offset(w * 0.48f, h * 0.52f), Offset(w * 0.56f, h * 0.52f), 1.1f)
        // Collar and ID rule.
        drawLine(DowTokens.Bone.copy(alpha = 0.85f), Offset(w * 0.40f, h * 0.64f), Offset(w * 0.50f, h * 0.54f), 1.4f)
        drawLine(DowTokens.Bone.copy(alpha = 0.85f), Offset(w * 0.60f, h * 0.64f), Offset(w * 0.50f, h * 0.54f), 1.4f)
        if (playerColor != null) {
            drawRoundRect(
                playerColor,
                topLeft = Offset(1.5f, 1.5f),
                size = Size(w - 3f, h - 3f),
                cornerRadius = CornerRadius(w * 0.06f),
                style = Stroke(2.dp.toPx().coerceAtLeast(1.5f)),
            )
        }
    }
}

private data class BustPalette(
    val skin: Color,
    val skinShadow: Color,
    val hair: Color,
    val coat: Color,
    val coatDark: Color,
    val backLight: Color,
    val backDark: Color,
)

private fun bustPalette(seed: Int): BustPalette {
    val palettes = listOf(
        BustPalette(
            skin = Color(0xFFE2B18A),
            skinShadow = Color(0xFFC98F66),
            hair = Color(0xFF3A2A20),
            coat = Color(0xFF4E5D4C),
            coatDark = Color(0xFF33402F),
            backLight = Color(0xFF8EA3B0),
            backDark = Color(0xFF3A4A54),
        ),
        BustPalette(
            skin = Color(0xFFD8A078),
            skinShadow = Color(0xFFB97A55),
            hair = Color(0xFF1F1B18),
            coat = Color(0xFF5B4A3A),
            coatDark = Color(0xFF3F3227),
            backLight = Color(0xFFB9C6CC),
            backDark = Color(0xFF46555C),
        ),
        BustPalette(
            skin = Color(0xFFC78E63),
            skinShadow = Color(0xFFA46C45),
            hair = Color(0xFF2B2119),
            coat = Color(0xFF3D4E64),
            coatDark = Color(0xFF283442),
            backLight = Color(0xFFD9D2BF),
            backDark = Color(0xFF6E5C3F),
        ),
        BustPalette(
            skin = Color(0xFFE8C3A0),
            skinShadow = Color(0xFFC79C77),
            hair = Color(0xFF6B4A2F),
            coat = Color(0xFF6F1D27),
            coatDark = Color(0xFF4A1118),
            backLight = Color(0xFFA9B7BE),
            backDark = Color(0xFF43525B),
        ),
        BustPalette(
            skin = Color(0xFFB87A52),
            skinShadow = Color(0xFF965C38),
            hair = Color(0xFF161311),
            coat = Color(0xFF4F6B4E),
            coatDark = Color(0xFF354A34),
            backLight = Color(0xFFBFD2DA),
            backDark = Color(0xFF50626B),
        ),
        BustPalette(
            skin = Color(0xFFD9A57C),
            skinShadow = Color(0xFFB97F58),
            hair = Color(0xFF4A3A2C),
            coat = Color(0xFF5B4565),
            coatDark = Color(0xFF3D2D45),
            backLight = Color(0xFFCBB88E),
            backDark = Color(0xFF6B5A40),
        ),
    )
    return palettes[seed.absoluteValue.mod(palettes.size)]
}

// ===========================================================================
// Threat sockets and legacy clusters
// ===========================================================================

@Composable
fun DowZombieCluster(
    count: Int,
    modifier: Modifier = Modifier,
    max: Int = 4,
    bodyColor: Color = DowTokens.Ink,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        repeat(count.coerceAtMost(max)) {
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
            Text("+${count - max}", color = bodyColor, fontSize = 9.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun DowBarricadeCluster(count: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        repeat(count.coerceAtMost(4)) {
            Canvas(Modifier.size(13.dp, 16.dp)) {
                drawRect(DowTokens.Rust, size = size)
                drawLine(DowTokens.Hazard, Offset(0f, size.height * 0.3f), Offset(size.width, size.height * 0.1f), 2f)
                drawLine(DowTokens.Ink.copy(alpha = 0.5f), Offset(0f, size.height * 0.7f), Offset(size.width, size.height * 0.5f), 1f)
            }
        }
    }
}

/**
 * Three shared sockets per location/door: barricade planks cover a socket, normal zombies are
 * black circles, special zombies are purple hexagons. Empty capacity stays visible.
 */
@Composable
fun DowThreatSockets(
    zombies: Int,
    barricades: Int,
    modifier: Modifier = Modifier,
    specialZombies: Int = 0,
    capacity: Int = 3,
    light: Boolean = false,
) {
    val emptyColor = if (light) DowTokens.Bone.copy(alpha = 0.5f) else DowTokens.Ink.copy(alpha = 0.45f)
    val zombieColor = if (light) DowTokens.Bone else DowTokens.Ink
    val total = zombies + barricades + specialZombies
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(capacity) { index ->
            Canvas(Modifier.size(16.dp)) {
                val w = size.width
                val h = size.height
                when {
                    index < barricades -> {
                        drawRect(DowTokens.Rust, topLeft = Offset(w * 0.18f, h * 0.22f), size = Size(w * 0.64f, h * 0.56f))
                        drawLine(DowTokens.Hazard, Offset(w * 0.18f, h * 0.40f), Offset(w * 0.82f, h * 0.28f), 2f)
                        drawLine(DowTokens.Ink.copy(alpha = 0.5f), Offset(w * 0.18f, h * 0.68f), Offset(w * 0.82f, h * 0.56f), 1f)
                    }
                    index < barricades + zombies -> {
                        drawCircle(zombieColor, w * 0.30f, Offset(w * 0.5f, h * 0.38f))
                        drawOval(zombieColor, topLeft = Offset(w * 0.18f, h * 0.54f), size = Size(w * 0.64f, h * 0.36f))
                    }
                    index < barricades + zombies + specialZombies -> {
                        val hex = polygonPath(6, w * 0.5f, h * 0.5f, w * 0.38f)
                        drawPath(hex, DowTokens.Purple)
                        drawCircle(DowTokens.Frost.copy(alpha = 0.8f), w * 0.06f, Offset(w * 0.42f, h * 0.42f))
                        drawCircle(DowTokens.Frost.copy(alpha = 0.8f), w * 0.06f, Offset(w * 0.58f, h * 0.42f))
                    }
                    else -> {
                        drawCircle(emptyColor, w * 0.32f, Offset(w * 0.5f, h * 0.5f), style = Stroke(1.2f))
                    }
                }
            }
        }
        if (total > capacity) {
            Text("+${total - capacity}", color = zombieColor, fontSize = 9.sp, fontWeight = FontWeight.Black)
        }
    }
}

// ===========================================================================
// Cards and envelopes
// ===========================================================================

/**
 * Paper card shell: stock, deck tab, deterministic handling mark, contact shadow, paper edges and
 * an optional wax selection tab. The caller owns the face layout; keep content clear of the
 * 14dp tab at the top-start.
 */
/** Nine deck-tab silhouettes; items use the shape of their kind, other cards default to RECT. */
enum class DowTabShape { RECT, CIRCLE, SQUARE, PENTAGON, LONG, HEX, BUST, CAPSULE, FLASK, TORN }

private fun DrawScope.drawTabShape(shape: DowTabShape, color: Color) {
    val w = size.width
    val h = size.height
    when (shape) {
        DowTabShape.RECT -> drawRoundRect(
            color,
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        )
        DowTabShape.CIRCLE -> drawOval(color, size = size)
        DowTabShape.SQUARE -> drawRect(color)
        DowTabShape.PENTAGON -> drawPath(
            Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.78f)
                lineTo(w * 0.82f, h)
                lineTo(0f, h)
                close()
            },
            color,
        )
        DowTabShape.LONG -> drawRect(color)
        DowTabShape.HEX -> drawPath(
            Path().apply {
                moveTo(w * 0.12f, 0f)
                lineTo(w * 0.88f, 0f)
                lineTo(w, h * 0.5f)
                lineTo(w * 0.88f, h)
                lineTo(w * 0.12f, h)
                lineTo(0f, h * 0.5f)
                close()
            },
            color,
        )
        DowTabShape.BUST -> drawPath(
            Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.52f)
                lineTo(w * 0.84f, h)
                lineTo(w * 0.16f, h)
                lineTo(0f, h * 0.52f)
                close()
            },
            color,
        )
        DowTabShape.CAPSULE -> drawRoundRect(
            color,
            cornerRadius = CornerRadius(h * 0.5f, h * 0.5f),
        )
        DowTabShape.FLASK -> drawPath(
            Path().apply {
                moveTo(w * 0.34f, 0f)
                lineTo(w * 0.66f, 0f)
                lineTo(w * 0.66f, h * 0.34f)
                lineTo(w, h)
                lineTo(0f, h)
                lineTo(w * 0.34f, h * 0.34f)
                close()
            },
            color,
        )
        DowTabShape.TORN -> drawPath(
            Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.72f)
                lineTo(w * 0.86f, h)
                lineTo(w * 0.68f, h * 0.74f)
                lineTo(w * 0.48f, h)
                lineTo(w * 0.30f, h * 0.72f)
                lineTo(w * 0.12f, h)
                lineTo(0f, h * 0.76f)
                close()
            },
            color,
        )
    }
}

@Composable
fun DowCardFrame(
    modifier: Modifier = Modifier,
    stock: DowPaperStock = DowPaperStock.INDEX,
    selected: Boolean = false,
    rotation: Float = 0f,
    handlingSeed: Int = 0,
    tabColor: Color = DowTokens.Oxblood,
    tabGlyph: DowGlyph? = null,
    tabShape: DowTabShape = DowTabShape.RECT,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    DowPaper(
        modifier = modifier,
        stock = stock,
        rotation = rotation,
        elevation = if (selected) 10.dp else 6.dp,
        selected = selected,
        onClick = onClick,
        handlingSeed = handlingSeed,
    ) {
        val tabInk = if (tabColor.luminance() > 0.18f) DowTokens.Ink else DowTokens.Bone
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .height(16.dp)
                .fillMaxWidth(if (tabShape == DowTabShape.LONG) 0.58f else 0.40f)
                .drawBehind { drawTabShape(tabShape, tabColor) }
                .padding(start = 6.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (tabGlyph != null) {
                    DowGlyphIcon(tabGlyph, Modifier.size(10.dp), color = tabInk)
                }
                Box(
                    Modifier
                        .width(22.dp)
                        .height(2.dp)
                        .background(tabInk.copy(alpha = 0.55f)),
                )
            }
        }
        if (selected) {
            DowWaxSeal(
                "★",
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 1.dp)
                    .size(22.dp),
                color = DowTokens.Oxblood,
                seed = handlingSeed,
            )
        }
        content()
    }
}

/**
 * Survivor card (landscape 7:5). The portrait, name and stats are the identity source for the
 * standee and roster mini-card: pass the same `def.id.hashCode()` seed.
 */
@Composable
fun DowSurvivorCardFace(
    def: DowSurvivorDef,
    state: DowSurvivorState,
    playerColor: Color,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val name = if (strings.isPersian) def.nameFa else def.name
    val role = if (strings.isPersian) def.roleFa else def.role
    val ability = if (strings.isPersian) def.abilityTextFa else def.abilityText
    val seed = def.id.hashCode()
    DowCardFrame(
        modifier = modifier.aspectRatio(7f / 5f),
        stock = DowPaperStock.INDEX,
        selected = selected,
        handlingSeed = seed,
        tabColor = playerColor,
        tabGlyph = DowGlyph.BUST,
        onClick = onClick,
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(start = 10.dp, top = 18.dp, end = 6.dp, bottom = 7.dp),
        ) {
            Box(Modifier.fillMaxHeight().weight(0.38f).clip(RoundedCornerShape(4.dp))) {
                DowPortrait(
                    seed,
                    Modifier.fillMaxSize(),
                    playerColor = null,
                    contentDescription = name,
                )
                Row(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (state.wounds > 0) DowBleedToken(state.wounds, size = 12.dp)
                    if (state.frostbite > 0) DowFrostbiteToken(state.frostbite, size = 12.dp)
                    if (state.despair > 0) DowDespairToken(state.despair, size = 12.dp)
                }
            }
            Column(Modifier.weight(0.62f).padding(start = 7.dp)) {
                Text(
                    name,
                    color = DowTokens.Ink,
                    style = DowType.objectName(strings.isPersian),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    role.uppercase(),
                    color = DowTokens.InkMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        def.influence.toString(),
                        color = DowTokens.Oxblood,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = DowType.Instrument.fontFamily,
                    )
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text(
                            strings.influence.uppercase(),
                            color = DowTokens.InkMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        )
                        Text(
                            "${strings.attackValue.uppercase()} ${def.attack}+ · ${strings.searchValue.uppercase()} ${def.search}+",
                            color = DowTokens.Ink,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(DowTokens.Ink.copy(alpha = 0.07f))
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                when {
                                    def.abilityKind == DowAbilityKind.FLAVOR -> strings.narrativeOnly.uppercase()
                                    def.passive -> strings.passive.uppercase()
                                    else -> strings.ability.uppercase()
                                },
                                color = DowTokens.Oxblood,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp,
                            )
                            if (def.abilityCost > 0) {
                                Spacer(Modifier.weight(1f))
                                Text(
                                    strings.costLine(def.abilityCost),
                                    color = DowTokens.Ink,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                        Text(
                            if (def.abilityKind == DowAbilityKind.FLAVOR) {
                                if (ability.isBlank()) strings.noMechanicalEffect
                                else "$ability · ${strings.noMechanicalEffect}"
                            } else {
                                ability.ifBlank { strings.noMechanicalEffect }
                            },
                            color = DowTokens.Ink,
                            style = DowType.bodySmall(strings.isPersian),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    def.id.uppercase(),
                    color = DowTokens.InkMuted.copy(alpha = 0.7f),
                    fontSize = 8.sp,
                    fontFamily = DowType.Micro.fontFamily,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Crisis card (portrait 5:7). Shows every consequence carried by [DowCrisisDef] — morale, colony
 * zombies, location zombies, despair, waste and bandits — plus the success bonus.
 */
@Composable
fun DowCrisisCardFace(
    crisis: DowCrisisDef,
    score: Int,
    needed: Int,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val title = if (strings.isPersian) crisis.titleFa else crisis.titleEn
    DowCardFrame(
        modifier = modifier.aspectRatio(5f / 7f),
        stock = DowPaperStock.FORM,
        handlingSeed = crisis.id.hashCode(),
        tabColor = DowTokens.Crimson,
        tabGlyph = DowGlyph.RADIO_TOWER,
        onClick = onClick,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = 12.dp, top = 20.dp, end = 7.dp, bottom = 7.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    strings.crisis.uppercase(),
                    color = DowTokens.Crimson,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    strings.ratio(score, needed),
                    color = if (score >= needed) DowTokens.Bone else DowTokens.Ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = DowType.Instrument.fontFamily,
                    modifier = Modifier
                        .background(if (score >= needed) DowTokens.Moss else DowTokens.Hazard, RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                )
            }
            Text(
                title,
                color = DowTokens.Ink,
                style = DowType.cardTitle(strings.isPersian).copy(fontSize = 20.sp, lineHeight = 24.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                Modifier
                    .weight(0.42f)
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(3.dp)),
            ) {
                DowCardScene(crisis.id.hashCode(), crisisTag = 1)
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                crisis.preventSymbols.groupingBy { it }.eachCount().entries.take(3).forEach { (symbol, count) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DowGlyphIcon(symbolGlyph(symbol), Modifier.size(12.dp), color = DowTokens.Ink)
                        Spacer(Modifier.width(2.dp))
                        Text(
                            if (count > 1) {
                                "${symbolShortLabel(symbol, strings)} ×${strings.digit(count)}"
                            } else {
                                symbolShortLabel(symbol, strings)
                            },
                            color = DowTokens.Ink,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(Modifier.weight(0.08f))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp))
                    .background(DowTokens.Ink.copy(alpha = 0.07f))
                    .padding(horizontal = 5.dp, vertical = 3.dp),
            ) {
                Text(
                    if (strings.isPersian) "اگر شکست بخورد" else "IF IT FAILS",
                    color = DowTokens.Crimson,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                )
                val consequences = buildList {
                    if (crisis.failureMorale > 0) add(strings.moraleDelta(-crisis.failureMorale))
                    if (crisis.failureZombiesColony > 0) add("${strings.zombieDelta(crisis.failureZombiesColony)} ${strings.colony}")
                    if (crisis.failureZombiesLocations > 0) add("${strings.zombieDelta(crisis.failureZombiesLocations)} ${strings.survivors}")
                    if (crisis.failureDespair > 0) add("${strings.despair} ${strings.signed(crisis.failureDespair)}")
                    if (crisis.failureWaste > 0) add("${strings.waste} ${strings.signed(crisis.failureWaste)}")
                    if (crisis.failureBandits > 0) add("${strings.bandit} ${strings.signed(crisis.failureBandits)}")
                }
                Text(
                    consequences.joinToString(" · "),
                    color = DowTokens.Ink,
                    style = DowType.bodySmall(strings.isPersian),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${strings.t("If prevented", "اگر جلوگیری شود")}: ${strings.moraleDelta(crisis.bonusMorale)}",
                    color = DowTokens.MossInk,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
            Text(
                crisis.id.uppercase(),
                color = DowTokens.InkMuted.copy(alpha = 0.7f),
                fontSize = 8.sp,
                fontFamily = DowType.Micro.fontFamily,
                maxLines = 1,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/**
 * Crossroads card (portrait 5:7). Trigger tab, scene, narrative and two 48dp tear-off choices.
 */
@Composable
fun DowCrossroadsCardFace(
    card: DowCrossroadsDef,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    onChoose: (Int) -> Unit,
) {
    val title = if (strings.isPersian) card.titleFa else card.titleEn
    val narrative = if (strings.isPersian) card.narrativeFa else card.narrativeEn
    val trigger = if (strings.isPersian) card.triggerFa else card.triggerEn
    DowCardFrame(
        modifier = modifier.aspectRatio(5f / 7f),
        stock = DowPaperStock.FORM,
        handlingSeed = card.id.hashCode(),
        tabColor = triggerColor(card.triggerType),
        tabGlyph = DowGlyph.CROSSROADS,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = 10.dp, top = 20.dp, end = 7.dp, bottom = 7.dp),
        ) {
            Text(
                title,
                color = DowTokens.Ink,
                style = DowType.cardTitle(strings.isPersian).copy(fontSize = 20.sp, lineHeight = 24.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    trigger.uppercase(),
                    color = DowTokens.Oxblood,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (strings.isPersian) 0.sp else 0.7.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                if (card.vote) {
                    Text(
                        strings.storyVote.uppercase(),
                        color = DowTokens.Ink,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .border(1.dp, DowTokens.Ink.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
                            .padding(horizontal = 3.dp, vertical = 1.dp),
                    )
                }
                if (card.mature) {
                    Spacer(Modifier.width(3.dp))
                    Text(
                        strings.mature.uppercase(),
                        color = DowTokens.Crimson,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .border(1.dp, DowTokens.Crimson.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
                            .padding(horizontal = 3.dp, vertical = 1.dp),
                    )
                }
            }
            Box(
                Modifier
                    .weight(0.30f)
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(3.dp)),
            ) {
                DowCardScene(card.id.hashCode(), crisisTag = 0)
            }
            Text(
                narrative,
                color = DowTokens.Ink,
                style = DowType.bodySmall(strings.isPersian),
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.34f),
            )
            Spacer(Modifier.height(3.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                card.options.take(2).forEachIndexed { index, option ->
                    val label = if (strings.isPersian) option.labelFa else option.labelEn
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(DowTokens.Bone.copy(alpha = 0.9f))
                            .border(
                                1.dp,
                                if (index == 0) DowTokens.Oxblood.copy(alpha = 0.7f) else DowTokens.Ink.copy(alpha = 0.45f),
                                RoundedCornerShape(4.dp),
                            )
                            .clickable { onChoose(index) }
                            .padding(horizontal = 5.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            color = DowTokens.Ink,
                            style = DowType.label(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 14.sp),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Manila envelope for secret objectives and privacy hand-off. The deckled edge comes from
 * [paperEdgePath]; the wax seal and string are procedural.
 */
@Composable
fun DowEnvelope(
    modifier: Modifier = Modifier,
    playerName: String? = null,
    label: String? = null,
    personal: Boolean = true,
    opened: Boolean = false,
    handlingSeed: Int = 1954,
    onClick: (() -> Unit)? = null,
    strings: DowStrings? = null,
    content: @Composable BoxScope.() -> Unit = {},
) {
    DowPaper(
        modifier = modifier,
        stock = DowPaperStock.MANILA,
        elevation = 7.dp,
        onClick = onClick,
        handlingSeed = handlingSeed,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Deckled bottom apron.
            withTransform({ translate(left = 0f, top = h * 0.72f) }) {
                val deckle = paperEdgePath(w, h * 0.28f)
                drawPath(deckle, DowTokens.Manila.copy(alpha = 0.55f))
                drawPath(deckle, DowTokens.PaperShadow.copy(alpha = 0.55f), style = Stroke(1f))
            }
            // Flap: closed points down to the middle, opened folds back.
            val flap = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                if (opened) {
                    lineTo(w * 0.62f, h * 0.10f)
                    lineTo(w * 0.5f, h * 0.02f)
                    lineTo(w * 0.38f, h * 0.10f)
                } else {
                    lineTo(w * 0.5f, h * 0.48f)
                }
                close()
            }
            drawPath(flap, DowTokens.ParchmentWarm.copy(alpha = 0.72f))
            drawPath(flap, DowTokens.PaperShadow.copy(alpha = 0.7f), style = Stroke(1f))
            if (!opened) {
                drawLine(DowTokens.InkSoft.copy(alpha = 0.4f), Offset(w * 0.5f, h * 0.48f), Offset(w * 0.30f, h * 0.62f), 1f)
                drawLine(DowTokens.InkSoft.copy(alpha = 0.4f), Offset(w * 0.5f, h * 0.48f), Offset(w * 0.70f, h * 0.62f), 1f)
            }
            drawCircle(DowTokens.Blood.copy(alpha = 0.25f), w * 0.055f, Offset(w * 0.5f, h * 0.48f))
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (personal) {
                    Text(
                        stringsOrFallback(
                            label,
                            strings?.personal?.uppercase() ?: "PERSONAL",
                        ),
                        color = DowTokens.Oxblood,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (strings?.isPersian == true) 0.sp else 1.1.sp,
                        modifier = Modifier
                            .border(1.dp, DowTokens.Oxblood.copy(alpha = 0.55f), RoundedCornerShape(2.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    strings?.private?.uppercase() ?: "PRIVATE",
                    color = DowTokens.InkMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (strings?.isPersian == true) 0.sp else 0.8.sp,
                )
            }
            Spacer(Modifier.weight(0.55f))
            Text(
                playerName ?: "—",
                color = DowTokens.Ink,
                style = DowType.objectName(strings?.isPersian == true).copy(fontSize = 16.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "DR-1954",
                color = DowTokens.InkMuted,
                fontSize = 8.sp,
                fontFamily = DowType.Micro.fontFamily,
            )
        }
        if (!opened) {
            DowWaxSeal(
                "★",
                Modifier
                    .align(Alignment.Center)
                    .offset(y = 8.dp)
                    .size(28.dp),
                color = DowTokens.Oxblood,
                seed = handlingSeed,
            )
        }
        content()
    }
}

private fun stringsOrFallback(value: String?, fallback: String): String =
    if (value.isNullOrBlank()) fallback else value

/**
 * Roster mini-card: 52×36 portrait, name and three condition pips. It uses the same portrait
 * seed as the full card and standee.
 */
@Composable
fun DowSurvivorMini(
    def: DowSurvivorDef,
    state: DowSurvivorState,
    playerColor: Color,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val name = if (strings.isPersian) def.nameFa else def.name
    DowPaper(
        modifier = modifier
            .heightIn(min = 36.dp)
            .widthIn(min = 52.dp),
        stock = DowPaperStock.INDEX,
        elevation = 2.dp,
        selected = selected,
        onClick = onClick,
        handlingSeed = def.id.hashCode(),
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DowPortrait(
                def.id.hashCode(),
                Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(3.dp)),
                playerColor = playerColor,
            )
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    color = DowTokens.Ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (state.wounds > 0) DowBleedToken(state.wounds, size = 10.dp)
                    if (state.frostbite > 0) DowFrostbiteToken(state.frostbite, size = 10.dp)
                    if (state.despair > 0) DowDespairToken(state.despair, size = 10.dp)
                    if (state.wounds + state.frostbite + state.despair == 0) {
                        Text(
                            strings.attackLine(def.attack),
                            color = DowTokens.InkMuted,
                            fontSize = 9.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Redesigned item card face (portrait 5:7, 150×210 at reference size).
 *
 * This is the Foundation implementation. `DowItemCardFace` still lives in `DowHudAndDock.kt`
 * during the parallel build; once the HUD owner removes that declaration it can delegate here
 * with the same parameter list. Cards can adopt `DowItemFace` immediately.
 *
 * No location photos: the specimen plate is an original procedural still-life of the object on a
 * paper sweep tinted by the deck kind, with deterministic wear.
 */
@Composable
fun DowItemFace(
    item: DowItemDef,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val kindColor = dowItemKindColor(item.kind)
    val name = if (strings.isPersian) item.nameFa else item.name
    val effect = if (strings.isPersian) {
        item.textFa.ifBlank { item.equipTextFa }
    } else {
        item.text.ifBlank { item.equipText }
    }.ifBlank { strings.noMechanicalEffect }
    val seed = item.id.hashCode()
    DowCardFrame(
        modifier = modifier.aspectRatio(5f / 7f),
        stock = DowPaperStock.INDEX,
        selected = selected,
        handlingSeed = seed,
        tabColor = kindColor,
        tabGlyph = dowItemKindGlyph(item.kind),
        tabShape = itemTabShape(item.kind),
        onClick = onClick,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = 10.dp, top = 20.dp, end = 7.dp, bottom = 6.dp),
        ) {
            Box(
                Modifier
                    .weight(if (compact) 1f else 0.42f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(bustPalette(seed).backLight.copy(alpha = 0.35f), DowTokens.ParchmentLight),
                        ),
                    ),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val bits = DeterministicBits(seed)
                    val plate = bustPalette(seed)
                    // Paper sweep and shelf line.
                    drawLine(
                        DowTokens.PaperShadow.copy(alpha = 0.55f),
                        Offset(w * 0.08f, h * 0.74f),
                        Offset(w * 0.92f, h * 0.68f),
                        1.2f,
                    )
                    // Cast shadow to the lower right (single key from top-left).
                    drawOval(
                        DowTokens.Ink.copy(alpha = 0.20f),
                        topLeft = Offset(w * 0.30f, h * 0.68f),
                        size = Size(w * 0.52f, h * 0.14f),
                    )
                    // A seeded container behind the object: can, box or bottle. This is what
                    // makes two items of the same kind read as different still-lifes.
                    val containerW = w * (0.26f + bits.nextFloat() * 0.14f)
                    val containerH = h * (0.34f + bits.nextFloat() * 0.16f)
                    val containerX = w * (0.20f + bits.nextFloat() * 0.20f)
                    val containerY = h * (0.34f + bits.nextFloat() * 0.12f)
                    when (seed.mod(3)) {
                        0 -> drawRoundRect(
                            plate.coat.copy(alpha = 0.20f),
                            topLeft = Offset(containerX, containerY),
                            size = Size(containerW, containerH),
                            cornerRadius = CornerRadius(w * 0.025f),
                        )
                        1 -> drawOval(
                            plate.coat.copy(alpha = 0.20f),
                            topLeft = Offset(containerX, containerY),
                            size = Size(containerW, containerH),
                        )
                        else -> {
                            val bottle = Path().apply {
                                moveTo(containerX + containerW * 0.34f, containerY)
                                lineTo(containerX + containerW * 0.66f, containerY)
                                lineTo(containerX + containerW * 0.66f, containerY + containerH * 0.26f)
                                lineTo(containerX + containerW, containerY + containerH)
                                lineTo(containerX, containerY + containerH)
                                lineTo(containerX + containerW * 0.34f, containerY + containerH * 0.26f)
                                close()
                            }
                            drawPath(bottle, plate.coat.copy(alpha = 0.20f))
                        }
                    }
                    // Paper label on the container, always askew.
                    drawRect(
                        DowTokens.Bone.copy(alpha = 0.62f),
                        topLeft = Offset(containerX + containerW * 0.18f, containerY + containerH * 0.38f),
                        size = Size(containerW * 0.64f, containerH * 0.22f),
                    )
                    // Object built from the shared glyph, seeded position, scale and tilt.
                    val glyph = dowItemKindGlyph(item.kind)
                    val objectScale = 0.54f + bits.nextFloat() * 0.16f
                    val dx = w * (0.08f + bits.nextFloat() * 0.14f)
                    val dy = h * (0.06f + bits.nextFloat() * 0.10f)
                    val tilt = (bits.nextFloat() - 0.5f) * 12f
                    withTransform({
                        translate(left = dx, top = dy)
                        rotate(degrees = tilt, pivot = Offset(w * 0.40f, h * 0.42f))
                        scale(scaleX = objectScale, scaleY = objectScale, pivot = Offset.Zero)
                    }) {
                        drawDowGlyph(glyph, kindColor.copy(alpha = 0.92f))
                    }
                    // A small companion mark from the item's own symbol set.
                    val companion = item.symbols.firstOrNull()?.let { symbolGlyph(it) } ?: DowGlyph.BUNDLE
                    withTransform({
                        translate(left = w * 0.66f, top = h * 0.10f)
                        rotate(degrees = -6f, pivot = Offset(w * 0.10f, h * 0.10f))
                        scale(scaleX = 0.22f, scaleY = 0.22f, pivot = Offset.Zero)
                    }) {
                        drawDowGlyph(companion, plate.coatDark.copy(alpha = 0.70f))
                    }
                    // Deterministic wear: frost crystals, rust flecks, tape, grime.
                    when (seed.mod(4)) {
                        0 -> {
                            repeat(3) { index ->
                                drawLine(
                                    DowTokens.Ice.copy(alpha = 0.55f),
                                    Offset(w * (0.70f + index * 0.06f), h * 0.12f),
                                    Offset(w * (0.74f + index * 0.06f), h * 0.22f),
                                    1.2f,
                                )
                            }
                        }
                        1 -> {
                            repeat(5) { index ->
                                drawCircle(
                                    DowTokens.Rust.copy(alpha = 0.30f),
                                    1.2f + index * 0.4f,
                                    Offset(w * (0.18f + bits.nextFloat() * 0.30f), h * (0.16f + bits.nextFloat() * 0.20f)),
                                )
                            }
                        }
                        2 -> {
                            drawRect(
                                DowTokens.Bone.copy(alpha = 0.35f),
                                topLeft = Offset(w * 0.62f, h * 0.04f),
                                size = Size(w * 0.24f, h * 0.08f),
                            )
                        }
                        else -> {
                            drawCircle(
                                DowTokens.Ink.copy(alpha = 0.08f),
                                w * 0.18f,
                                Offset(w * 0.76f, h * 0.62f),
                                style = Stroke(2f),
                            )
                        }
                    }
                    // Photo-paper inner rule.
                    drawRect(
                        DowTokens.Bone.copy(alpha = 0.55f),
                        topLeft = Offset(1f, 1f),
                        size = Size(w - 2f, h - 2f),
                        style = Stroke(1f),
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                name,
                color = DowTokens.Ink,
                style = DowType.objectName(strings.isPersian),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    itemKindText(item.kind, strings).uppercase(),
                    color = DowTokens.InkMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (strings.isPersian) 0.sp else 0.7.sp,
                    maxLines = 1,
                )
                Spacer(Modifier.weight(1f))
                if (item.symbols.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        item.symbols.take(4).forEach { symbol ->
                            DowGlyphIcon(
                                symbolGlyph(symbol),
                                Modifier.size(10.dp),
                                color = DowTokens.InkMuted,
                                contentDescription = null,
                            )
                        }
                    }
                }
            }
            if (!compact) {
                Spacer(Modifier.height(3.dp))
                Text(
                    effect,
                    color = DowTokens.Ink,
                    style = DowType.bodySmall(strings.isPersian),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.height(3.dp))
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (item.equippable) strings.equippable.uppercase() else strings.discardToUse.uppercase(),
                    color = DowTokens.InkMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    itemCardCode(item, strings),
                    color = DowTokens.InkMuted.copy(alpha = 0.75f),
                    fontSize = 8.sp,
                    fontFamily = DowType.Micro.fontFamily,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Short, deterministic card code instead of the internal item id. */
private fun itemCardCode(item: DowItemDef, strings: DowStrings): String {
    val prefix = when (item.kind) {
        DowItemKind.FOOD -> "F"
        DowItemKind.FUEL -> "U"
        DowItemKind.MEDICINE -> "M"
        DowItemKind.WEAPON -> "W"
        DowItemKind.TOOL -> "T"
        DowItemKind.SURVIVOR -> "S"
        DowItemKind.BULLET -> "B"
        DowItemKind.EXPERIMENT -> "X"
        DowItemKind.JUNK -> "J"
    }
    val number = (item.id.hashCode() and 0x7fffffff) % 1000
    return "$prefix-${strings.digit(1000 + number).drop(1)}"
}

/** Nine deck-tab silhouettes from the bible: FOOD circle, FUEL square, MEDICINE pentagon,
 * WEAPON long, TOOL hex, SURVIVOR bust, BULLET capsule, EXPERIMENT flask, JUNK torn. */
private fun itemTabShape(kind: DowItemKind): DowTabShape = when (kind) {
    DowItemKind.FOOD -> DowTabShape.CIRCLE
    DowItemKind.FUEL -> DowTabShape.SQUARE
    DowItemKind.MEDICINE -> DowTabShape.PENTAGON
    DowItemKind.WEAPON -> DowTabShape.LONG
    DowItemKind.TOOL -> DowTabShape.HEX
    DowItemKind.SURVIVOR -> DowTabShape.BUST
    DowItemKind.BULLET -> DowTabShape.CAPSULE
    DowItemKind.EXPERIMENT -> DowTabShape.FLASK
    DowItemKind.JUNK -> DowTabShape.TORN
}

/** Deck-kind color used by item tabs, chips and the specimen sweep. */
fun dowItemKindColor(kind: DowItemKind): Color = when (kind) {    DowItemKind.FOOD -> DowTokens.Moss
    DowItemKind.FUEL -> DowTokens.Rust
    DowItemKind.MEDICINE -> DowTokens.Frost
    DowItemKind.WEAPON -> DowTokens.Steel
    DowItemKind.TOOL -> DowTokens.Hazard
    DowItemKind.SURVIVOR -> DowTokens.Frost
    DowItemKind.BULLET -> DowTokens.InkSoft
    DowItemKind.EXPERIMENT -> DowTokens.MossInk
    DowItemKind.JUNK -> DowTokens.ParchmentDark
}

/** Deck-kind silhouette/tab glyph. FOOD and EXPERIMENT share a green family but not a glyph. */
fun dowItemKindGlyph(kind: DowItemKind): DowGlyph = when (kind) {
    DowItemKind.FOOD -> DowGlyph.TIN
    DowItemKind.FUEL -> DowGlyph.JERRYCAN
    DowItemKind.MEDICINE -> DowGlyph.PILL
    DowItemKind.WEAPON -> DowGlyph.RIFLE
    DowItemKind.TOOL -> DowGlyph.WRENCH
    DowItemKind.SURVIVOR -> DowGlyph.BUST
    DowItemKind.BULLET -> DowGlyph.CARTRIDGE
    DowItemKind.EXPERIMENT -> DowGlyph.FLASK
    DowItemKind.JUNK -> DowGlyph.BUNDLE
}

private fun itemKindText(kind: DowItemKind, strings: DowStrings): String = when (kind) {
    DowItemKind.FOOD -> strings.t("Food", "غذا")
    DowItemKind.FUEL -> strings.t("Fuel", "سوخت")
    DowItemKind.MEDICINE -> strings.t("Medicine", "دارو")
    DowItemKind.WEAPON -> strings.t("Weapon", "سلاح")
    DowItemKind.TOOL -> strings.t("Tool", "ابزار")
    DowItemKind.SURVIVOR -> strings.t("Survivor", "بازمانده")
    DowItemKind.BULLET -> strings.t("Bullet", "گلوله")
    DowItemKind.EXPERIMENT -> strings.t("Experiment", "آزمایش")
    DowItemKind.JUNK -> strings.t("Junk", "آشغال")
}

// ===========================================================================
// Card scene plates
// ===========================================================================

@Composable
private fun DowCardScene(seed: Int, crisisTag: Int) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(
            Brush.verticalGradient(
                listOf(
                    if (crisisTag == 1) DowTokens.ColonyPlate else Color(0xFF3A5062),
                    DowTokens.Ink,
                ),
            ),
        )
        val bits = DeterministicBits(seed)
        // Moon / lamp.
        drawCircle(
            if (crisisTag == 1) DowTokens.Crimson.copy(alpha = 0.55f) else DowTokens.Lamp.copy(alpha = 0.7f),
            w * 0.10f,
            Offset(w * (0.68f + bits.nextFloat() * 0.18f), h * (0.18f + bits.nextFloat() * 0.10f)),
        )
        // Snow ground.
        val ground = Path().apply {
            moveTo(0f, h * 0.78f)
            cubicTo(w * 0.25f, h * 0.66f, w * 0.55f, h * 0.88f, w, h * 0.72f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(ground, DowTokens.Snow.copy(alpha = 0.55f))
        // Building silhouettes.
        repeat(4) { index ->
            val buildingW = w * (0.12f + bits.nextFloat() * 0.12f)
            val buildingH = h * (0.22f + bits.nextFloat() * 0.26f)
            val left = w * (0.06f + index * 0.23f + bits.nextFloat() * 0.04f)
            val top = h * 0.78f - buildingH
            drawRect(DowTokens.Ink.copy(alpha = 0.92f), topLeft = Offset(left, top), size = Size(buildingW, buildingH))
            // Snow load.
            drawRect(
                DowTokens.Snow.copy(alpha = 0.8f),
                topLeft = Offset(left, top),
                size = Size(buildingW, h * 0.035f),
            )
            // Lit windows.
            repeat(2) { window ->
                if (bits.nextFloat() > 0.35f) {
                    drawRect(
                        DowTokens.Lamp.copy(alpha = 0.85f),
                        topLeft = Offset(left + buildingW * (0.18f + window * 0.42f), top + buildingH * 0.35f),
                        size = Size(buildingW * 0.18f, buildingH * 0.14f),
                    )
                }
            }
            // Snow drift at the base.
            drawOval(
                DowTokens.Snow.copy(alpha = 0.8f),
                topLeft = Offset(left - buildingW * 0.1f, h * 0.74f),
                size = Size(buildingW * 1.2f, h * 0.08f),
            )
        }
        if (crisisTag == 1) {
            // Radio tower and waves.
            drawLine(DowTokens.Bone.copy(alpha = 0.8f), Offset(w * 0.80f, h * 0.12f), Offset(w * 0.72f, h * 0.76f), 2f)
            drawLine(DowTokens.Bone.copy(alpha = 0.8f), Offset(w * 0.80f, h * 0.12f), Offset(w * 0.88f, h * 0.76f), 2f)
            drawLine(DowTokens.Bone.copy(alpha = 0.7f), Offset(w * 0.76f, h * 0.46f), Offset(w * 0.84f, h * 0.46f), 1.5f)
            drawArc(
                DowTokens.Hazard.copy(alpha = 0.8f),
                startAngle = -70f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.82f, h * 0.02f),
                size = Size(w * 0.16f, h * 0.24f),
                style = Stroke(2f),
            )
            drawArc(
                DowTokens.Hazard.copy(alpha = 0.6f),
                startAngle = -60f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(w * 0.86f, h * 0.00f),
                size = Size(w * 0.20f, h * 0.34f),
                style = Stroke(2f),
            )
        } else {
            // Signpost at the crossroads.
            drawLine(DowTokens.Bone.copy(alpha = 0.7f), Offset(w * 0.16f, h * 0.30f), Offset(w * 0.16f, h * 0.82f), 2.5f)
            drawRoundRect(
                DowTokens.ParchmentWarm.copy(alpha = 0.9f),
                topLeft = Offset(w * 0.08f, h * 0.36f),
                size = Size(w * 0.20f, h * 0.08f),
                cornerRadius = CornerRadius(2f, 2f),
            )
            drawRoundRect(
                DowTokens.ParchmentWarm.copy(alpha = 0.9f),
                topLeft = Offset(w * 0.14f, h * 0.50f),
                size = Size(w * 0.18f, h * 0.08f),
                cornerRadius = CornerRadius(2f, 2f),
            )
        }
    }
}

// ===========================================================================
// Small shared helpers
// ===========================================================================

private class DeterministicBits(seed: Int) {
    private var state: Int = if (seed == 0) 0x1954 else seed

    fun nextFloat(): Float {
        state = state * 1664525 + 1013904223
        return ((state ushr 8) and 0xFFFFFF) / 16777215f
    }
}

private fun symbolGlyph(symbol: DowSymbol): DowGlyph = when (symbol) {
    DowSymbol.FOOD -> DowGlyph.TIN
    DowSymbol.FUEL -> DowGlyph.JERRYCAN
    DowSymbol.MEDICINE -> DowGlyph.PILL
    DowSymbol.TOOL -> DowGlyph.WRENCH
    DowSymbol.WEAPON -> DowGlyph.RIFLE
    DowSymbol.SURVIVOR -> DowGlyph.BUST
    DowSymbol.BULLET -> DowGlyph.CARTRIDGE
    DowSymbol.JUNK -> DowGlyph.BUNDLE
}

private fun symbolShortLabel(symbol: DowSymbol, strings: DowStrings): String = when (symbol) {
    DowSymbol.FOOD -> strings.t("FOOD", "غذا")
    DowSymbol.FUEL -> strings.t("FUEL", "سوخت")
    DowSymbol.MEDICINE -> strings.t("MED", "دارو")
    DowSymbol.TOOL -> strings.t("TOOL", "ابزار")
    DowSymbol.WEAPON -> strings.t("WPN", "سلاح")
    DowSymbol.SURVIVOR -> strings.t("SURV", "بازمانده")
    DowSymbol.BULLET -> strings.t("AMMO", "گلوله")
    DowSymbol.JUNK -> strings.t("JUNK", "آشغال")
}

private fun triggerColor(trigger: DowTriggerType): Color = when (trigger) {
    DowTriggerType.START_TURN -> DowTokens.Moss
    DowTriggerType.MOVE -> DowTokens.Steel
    DowTriggerType.SEARCH -> DowTokens.Brass
    DowTriggerType.ATTACK -> DowTokens.Oxblood
    DowTriggerType.BARRICADE -> DowTokens.Rust
    DowTriggerType.CLEAN_WASTE -> DowTokens.InkSoft
    DowTriggerType.PLAY_ITEM -> DowTokens.Frost
    DowTriggerType.CRISIS -> DowTokens.Crimson
    DowTriggerType.COLONY_PHASE -> DowTokens.ColonyPlate
    DowTriggerType.ANY -> DowTokens.Purple
}

/*
 * `DowItemCardFace` still lives in DowHudAndDock.kt for the parallel build. Foundation cannot
 * declare a second top-level function with that name in this package without breaking
 * compilation. The redesigned implementation is published here as `DowItemFace` with the same
 * parameter list; the HUD owner deletes its declaration and delegates:
 *
 *   @Composable fun DowItemCardFace(...) = DowItemFace(...)
 *
 * After that one-line move, Cards/HUD call the single Foundation face.
 */
