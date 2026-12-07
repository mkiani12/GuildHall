package com.example.games.shelem.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemCardKind
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.ui.theme.ShelemCosmetics
import com.example.games.shelem.ui.theme.ShelemDeckPalette
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ShelemCardFace(
    card: ShelemCard,
    skin: ShelemDeckSkin,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    showPointBadge: Boolean = true,
) {
    val palette = ShelemCosmetics.deckPalette(skin)
    val lift by animateFloatAsState(
        targetValue = if (selected) 11f else 0f,
        animationSpec = spring(stiffness = 520f, dampingRatio = 0.72f),
        label = "shelem-card-lift",
    )
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.48f,
        label = "shelem-card-alpha",
    )
    val description = if (isPersian) card.accessibilityLabelFa else card.accessibilityLabelEn
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .aspectRatio(0.68f)
            .offset(y = (-lift).dp)
            .shadow(
                elevation = if (selected) 12.dp else 3.dp,
                shape = RoundedCornerShape(11.dp),
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.4f),
            )
            .clip(RoundedCornerShape(11.dp))
            .background(Color.Transparent)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .alpha(alpha)
            .semantics { contentDescription = description },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCardFaceBase(palette)
            drawFaceOrnament(palette)
            if (card.isSpecial) {
                drawSpecialArt(card, palette)
            } else {
                drawSuitWatermark(card.suit ?: ShelemSuit.SPADES, palette)
                if (card.rank == ShelemRank.JACK ||
                    card.rank == ShelemRank.QUEEN ||
                    card.rank == ShelemRank.KING
                ) {
                    drawCourtFigure(card.rank, palette)
                }
            }
        }

        if (card.isSpecial) {
            SpecialCardText(card, palette, isPersian)
        } else {
            StandardCardText(card, palette, showPointBadge)
        }
    }
}

@Composable
fun ShelemCardBack(
    skin: ShelemDeckSkin,
    modifier: Modifier = Modifier,
) {
    val palette = ShelemCosmetics.deckPalette(skin)
    Box(
        modifier = modifier
            .aspectRatio(0.68f)
            .shadow(3.dp, RoundedCornerShape(11.dp))
            .clip(RoundedCornerShape(11.dp))
            .border(1.dp, palette.gold.copy(alpha = 0.75f), RoundedCornerShape(11.dp)),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    listOf(palette.backTop, palette.backBottom),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
            )
            drawBackPattern(palette)
        }
    }
}

@Composable
fun ShelemFaceDownStack(
    skin: ShelemDeckSkin,
    count: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    BoxWithConstraints(modifier = modifier) {
        val cardWidth = if (compact) maxWidth * 0.56f else maxWidth * 0.68f
        val step = cardWidth * 0.09f
        repeat(count.coerceIn(0, 8)) { index ->
            ShelemCardBack(
                skin = skin,
                modifier = Modifier
                    .width(cardWidth)
                    .offset(x = step * index, y = step * index * 0.4f),
            )
        }
    }
}

@Composable
private fun StandardCardText(
    card: ShelemCard,
    palette: ShelemDeckPalette,
    showPointBadge: Boolean,
) {
    val ink = if (card.suit?.isRed == true) palette.redInk else palette.ink
    val rank = card.rank?.label.orEmpty()
    val suit = card.suit?.symbol.orEmpty()
    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 5.dp, top = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy((-2).dp),
        ) {
            Text(
                text = rank,
                color = ink,
                fontFamily = ShelemCosmetics.displayFont(false),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                lineHeight = 18.sp,
            )
            Text(
                text = suit,
                color = ink,
                fontSize = 12.sp,
                lineHeight = 12.sp,
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 5.dp, bottom = 3.dp)
                .rotate(180f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy((-2).dp),
        ) {
            Text(
                text = rank,
                color = ink,
                fontFamily = ShelemCosmetics.displayFont(false),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                lineHeight = 18.sp,
            )
            Text(
                text = suit,
                color = ink,
                fontSize = 12.sp,
                lineHeight = 12.sp,
            )
        }
        Text(
            text = suit,
            modifier = Modifier.align(Alignment.Center),
            color = ink.copy(alpha = 0.92f),
            fontSize = 36.sp,
            textAlign = TextAlign.Center,
        )
        if (showPointBadge && card.points > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .size(18.dp)
                    .clip(RoundedCornerShape(50))
                    .background(palette.gold.copy(alpha = 0.92f))
                    .border(0.8.dp, palette.facePaper, RoundedCornerShape(50)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = card.points.toString(),
                    color = palette.backInk,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ShelemCosmetics.bodyFont(false),
                )
            }
        }
    }
}

@Composable
private fun SpecialCardText(
    card: ShelemCard,
    palette: ShelemDeckPalette,
    isPersian: Boolean,
) {
    val isBarcode = card.kind == ShelemCardKind.BARCODE
    val isRed = card.kind == ShelemCardKind.JOKER_RED
    val ink = if (isRed) palette.redInk else palette.ink
    Box(Modifier.fillMaxSize()) {
        Text(
            text = if (isBarcode) "BARCODE" else if (isRed) "JOKER" else "JOKER",
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 5.dp, top = 4.dp),
            color = ink,
            fontSize = if (isBarcode) 8.sp else 9.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = ShelemCosmetics.bodyFont(false),
        )
        Text(
            text = if (isBarcode) "BARCODE" else "JOKER",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 5.dp, bottom = 4.dp)
                .rotate(180f),
            color = ink,
            fontSize = if (isBarcode) 8.sp else 9.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = ShelemCosmetics.bodyFont(false),
        )
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (isBarcode) {
                Text(
                    text = "25",
                    color = palette.gold,
                    fontFamily = ShelemCosmetics.displayFont(false),
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                )
                Text(
                    text = if (isPersian) "بارکد" else "BARCODE",
                    color = ink,
                    fontFamily = ShelemCosmetics.bodyFont(isPersian),
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                )
            } else {
                Text(
                    text = if (isPersian) "جوکر" else "JOKER",
                    color = ink,
                    fontFamily = ShelemCosmetics.displayFont(isPersian),
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                )
                Text(
                    text = if (isRed) "20" else "15",
                    color = palette.gold,
                    fontFamily = ShelemCosmetics.displayFont(false),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
            }
        }
    }
}

private fun DrawScope.drawCardFaceBase(palette: ShelemDeckPalette) {
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(palette.faceTop, palette.faceBottom),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
        cornerRadius = CornerRadius(11.dp.toPx()),
    )
    drawRoundRect(
        color = palette.gold.copy(alpha = 0.9f),
        cornerRadius = CornerRadius(11.dp.toPx()),
        style = Stroke(width = 1.1.dp.toPx()),
    )
    val inset = 4.dp.toPx()
    drawRoundRect(
        color = palette.border.copy(alpha = 0.35f),
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = CornerRadius(8.dp.toPx()),
        style = Stroke(width = 0.8.dp.toPx()),
    )
}

private fun DrawScope.drawFaceOrnament(palette: ShelemDeckPalette) {
    val inset = 7.dp.toPx()
    val w = size.width
    val h = size.height
    val arm = minOf(w, h) * 0.13f
    val stroke = 0.8.dp.toPx()
    listOf(
        Offset(inset, inset) to 1f,
        Offset(w - inset, inset) to -1f,
        Offset(inset, h - inset) to 1f,
        Offset(w - inset, h - inset) to -1f,
    ).forEach { (corner, dir) ->
        val path = Path().apply {
            moveTo(corner.x, corner.y + arm)
            quadraticTo(corner.x, corner.y, corner.x + arm, corner.y)
            moveTo(corner.x + arm * 0.28f, corner.y)
            quadraticTo(corner.x + arm * 0.55f, corner.y + arm * 0.28f, corner.x, corner.y + arm * 0.55f)
            moveTo(corner.x + arm * 0.45f, corner.y)
            quadraticTo(corner.x + arm * 0.72f, corner.y + arm * 0.45f, corner.x + arm * 0.25f, corner.y + arm * 0.72f)
        }
        drawPath(path, palette.gold.copy(alpha = 0.5f), style = Stroke(stroke))
        if (dir < 0) {
            // The path is symmetric enough; the loop keeps the corners balanced.
        }
    }
}

private fun DrawScope.drawSuitWatermark(suit: ShelemSuit, palette: ShelemDeckPalette) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = minOf(size.width, size.height) * 0.34f
    repeat(2) { ring ->
        drawCircle(
            color = palette.gold.copy(alpha = if (ring == 0) 0.16f else 0.08f),
            radius = radius * (1f - ring * 0.24f),
            center = center,
            style = Stroke(width = 0.7.dp.toPx()),
        )
    }
    val points = 8
    val star = Path()
    repeat(points * 2) { index ->
        val angle = (PI / 2.0) + index * PI / points
        val r = if (index % 2 == 0) radius else radius * 0.48f
        val x = center.x + cos(angle).toFloat() * r
        val y = center.y + sin(angle).toFloat() * r
        if (index == 0) star.moveTo(x, y) else star.lineTo(x, y)
    }
    star.close()
    drawPath(star, palette.gold.copy(alpha = 0.10f))
    drawPath(star, palette.gold.copy(alpha = 0.2f), style = Stroke(0.5.dp.toPx()))
}

private fun DrawScope.drawCourtFigure(rank: ShelemRank, palette: ShelemDeckPalette) {
    val center = Offset(size.width / 2f, size.height * 0.55f)
    val scale = minOf(size.width, size.height)
    val ink = palette.ink.copy(alpha = 0.82f)
    val red = palette.redInk.copy(alpha = 0.9f)
    val gold = palette.gold
    val faceRadius = scale * 0.10f
    val shoulderTop = center.y + faceRadius * 0.75f
    val shoulderWidth = scale * 0.25f
    val shoulder = Path().apply {
        moveTo(center.x - shoulderWidth, center.y + scale * 0.28f)
        quadraticTo(center.x - shoulderWidth * 0.75f, shoulderTop, center.x, shoulderTop - scale * 0.01f)
        quadraticTo(center.x + shoulderWidth * 0.75f, shoulderTop, center.x + shoulderWidth, center.y + scale * 0.28f)
        close()
    }
    drawPath(shoulder, ink.copy(alpha = 0.16f))
    drawPath(shoulder, gold.copy(alpha = 0.55f), style = Stroke(0.8.dp.toPx()))
    drawCircle(ink.copy(alpha = 0.14f), faceRadius, center)
    drawCircle(gold.copy(alpha = 0.55f), faceRadius, center, style = Stroke(0.8.dp.toPx()))
    // Eyes + mouth, deliberately tiny and abstract.
    drawCircle(ink.copy(alpha = 0.75f), faceRadius * 0.08f, center + Offset(-faceRadius * 0.34f, -faceRadius * 0.08f))
    drawCircle(ink.copy(alpha = 0.75f), faceRadius * 0.08f, center + Offset(faceRadius * 0.34f, -faceRadius * 0.08f))
    drawLine(
        color = red.copy(alpha = 0.75f),
        start = center + Offset(-faceRadius * 0.24f, faceRadius * 0.38f),
        end = center + Offset(faceRadius * 0.24f, faceRadius * 0.38f),
        strokeWidth = 0.8.dp.toPx(),
        cap = StrokeCap.Round,
    )
    // Crown / tiara / feather.
    val crownTop = center.y - faceRadius * 1.08f
    val crown = Path().apply {
        when (rank) {
            ShelemRank.KING -> {
                moveTo(center.x - faceRadius * 0.85f, crownTop + faceRadius * 0.25f)
                lineTo(center.x - faceRadius * 0.58f, crownTop - faceRadius * 0.55f)
                lineTo(center.x - faceRadius * 0.18f, crownTop - faceRadius * 0.05f)
                lineTo(center.x, crownTop - faceRadius * 0.82f)
                lineTo(center.x + faceRadius * 0.18f, crownTop - faceRadius * 0.05f)
                lineTo(center.x + faceRadius * 0.58f, crownTop - faceRadius * 0.55f)
                lineTo(center.x + faceRadius * 0.85f, crownTop + faceRadius * 0.25f)
                close()
            }
            ShelemRank.QUEEN -> {
                moveTo(center.x - faceRadius * 0.8f, crownTop + faceRadius * 0.3f)
                quadraticTo(center.x - faceRadius * 0.65f, crownTop - faceRadius * 0.45f, center.x, crownTop - faceRadius * 0.18f)
                quadraticTo(center.x + faceRadius * 0.65f, crownTop - faceRadius * 0.45f, center.x + faceRadius * 0.8f, crownTop + faceRadius * 0.3f)
                close()
            }
            else -> {
                moveTo(center.x - faceRadius * 0.5f, crownTop + faceRadius * 0.38f)
                lineTo(center.x + faceRadius * 0.18f, crownTop - faceRadius * 0.8f)
                lineTo(center.x + faceRadius * 0.6f, crownTop - faceRadius * 0.55f)
                close()
            }
        }
    }
    drawPath(crown, gold.copy(alpha = 0.8f))
    drawPath(crown, palette.goldSoft.copy(alpha = 0.8f), style = Stroke(0.6.dp.toPx()))
}

private fun DrawScope.drawSpecialArt(card: ShelemCard, palette: ShelemDeckPalette) {
    val center = Offset(size.width / 2f, size.height * 0.53f)
    val scale = minOf(size.width, size.height)
    val ink = palette.ink.copy(alpha = 0.82f)
    val accent = palette.gold
    if (card.kind == ShelemCardKind.BARCODE) {
        val bars = 17
        val barWidth = size.width * 0.034f
        val gap = size.width * 0.019f
        val total = bars * barWidth + (bars - 1) * gap
        var x = (size.width - total) / 2f
        repeat(bars) { index ->
            val width = if (index % 4 == 0) barWidth * 1.8f else if (index % 3 == 0) barWidth * 0.7f else barWidth
            val height = size.height * if (index % 5 == 0) 0.24f else 0.18f
            drawRoundRect(
                color = ink.copy(alpha = if (index % 2 == 0) 0.86f else 0.6f),
                topLeft = Offset(x, center.y - height / 2),
                size = Size(width, height),
                cornerRadius = CornerRadius(0.5.dp.toPx()),
            )
            x += width + gap
        }
        drawCircle(accent.copy(alpha = 0.18f), scale * 0.32f, center, style = Stroke(0.8.dp.toPx()))
    } else {
        val isRed = card.kind == ShelemCardKind.JOKER_RED
        val color = if (isRed) palette.redInk else ink
        val hat = Path().apply {
            moveTo(center.x - scale * 0.22f, center.y - scale * 0.13f)
            lineTo(center.x - scale * 0.28f, center.y - scale * 0.34f)
            lineTo(center.x - scale * 0.1f, center.y - scale * 0.22f)
            lineTo(center.x, center.y - scale * 0.4f)
            lineTo(center.x + scale * 0.1f, center.y - scale * 0.22f)
            lineTo(center.x + scale * 0.28f, center.y - scale * 0.34f)
            lineTo(center.x + scale * 0.22f, center.y - scale * 0.13f)
            close()
        }
        drawPath(hat, color.copy(alpha = 0.18f))
        drawPath(hat, palette.gold.copy(alpha = 0.75f), style = Stroke(1.dp.toPx()))
        drawCircle(color.copy(alpha = 0.16f), scale * 0.14f, center + Offset(0f, scale * 0.02f))
        drawCircle(palette.gold.copy(alpha = 0.7f), scale * 0.14f, center + Offset(0f, scale * 0.02f), style = Stroke(0.8.dp.toPx()))
        drawCircle(color.copy(alpha = 0.75f), scale * 0.017f, center + Offset(-scale * 0.05f, scale * 0.005f))
        drawCircle(color.copy(alpha = 0.75f), scale * 0.017f, center + Offset(scale * 0.05f, scale * 0.005f))
        drawArc(
            color = color.copy(alpha = 0.7f),
            startAngle = 12f,
            sweepAngle = 156f,
            useCenter = false,
            topLeft = center + Offset(-scale * 0.06f, scale * 0.04f),
            size = Size(scale * 0.12f, scale * 0.07f),
            style = Stroke(0.8.dp.toPx(), cap = StrokeCap.Round),
        )
        // Collar points.
        val collar = Path().apply {
            moveTo(center.x - scale * 0.18f, center.y + scale * 0.2f)
            lineTo(center.x - scale * 0.24f, center.y + scale * 0.34f)
            lineTo(center.x - scale * 0.06f, center.y + scale * 0.24f)
            lineTo(center.x, center.y + scale * 0.36f)
            lineTo(center.x + scale * 0.06f, center.y + scale * 0.24f)
            lineTo(center.x + scale * 0.24f, center.y + scale * 0.34f)
            lineTo(center.x + scale * 0.18f, center.y + scale * 0.2f)
            close()
        }
        drawPath(collar, color.copy(alpha = 0.14f))
        drawPath(collar, palette.gold.copy(alpha = 0.6f), style = Stroke(0.7.dp.toPx()))
    }
}

private fun DrawScope.drawBackPattern(palette: ShelemDeckPalette) {
    val inset = 6.dp.toPx()
    drawRoundRect(
        color = palette.backAccent.copy(alpha = 0.75f),
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = CornerRadius(7.dp.toPx()),
        style = Stroke(1.dp.toPx()),
    )
    val step = size.width * 0.18f
    var row = 0
    var y = inset + step * 0.5f
    while (y < size.height - inset) {
        var x = inset + if (row % 2 == 0) step * 0.5f else step
        while (x < size.width - inset) {
            drawDiamond(Offset(x, y), step * 0.27f, palette.backPattern.copy(alpha = 0.18f))
            drawDiamond(Offset(x, y), step * 0.13f, palette.backAccent.copy(alpha = 0.22f))
            x += step
        }
        y += step * 0.85f
        row++
    }
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = minOf(size.width, size.height) * 0.25f
    repeat(2) { ring ->
        drawCircle(
            color = palette.backAccent.copy(alpha = 0.35f - ring * 0.12f),
            radius = radius * (1f - ring * 0.28f),
            center = center,
            style = Stroke(0.9.dp.toPx()),
        )
    }
    val star = Path()
    repeat(16) { index ->
        val angle = -PI / 2 + index * PI / 8
        val r = if (index % 2 == 0) radius * 0.78f else radius * 0.36f
        val point = Offset(
            center.x + cos(angle).toFloat() * r,
            center.y + sin(angle).toFloat() * r,
        )
        if (index == 0) star.moveTo(point.x, point.y) else star.lineTo(point.x, point.y)
    }
    star.close()
    drawPath(star, palette.backPattern.copy(alpha = 0.45f))
    drawPath(star, palette.backAccent.copy(alpha = 0.8f), style = Stroke(0.8.dp.toPx()))
    drawCircle(palette.backAccent.copy(alpha = 0.9f), radius * 0.12f, center)
    drawCircle(palette.backInk.copy(alpha = 0.7f), radius * 0.055f, center)
}

private fun DrawScope.drawDiamond(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.7f, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.7f, center.y)
        close()
    }
    drawPath(path, color)
}

/**
 * A fanned hand row. Cards overlap and lift when selected; the whole row is
 * kept LTR even in Persian UI so the deck's physical order never flips.
 */
@Composable
fun ShelemHandRow(
    cards: List<ShelemCard>,
    skin: ShelemDeckSkin,
    isPersian: Boolean,
    selectedIds: Set<String>,
    legalIds: Set<String>,
    enabled: Boolean,
    onCardClick: (ShelemCard) -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 68.dp,
    overlap: Dp = 27.dp,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            val density = LocalDensity.current
            val widthPx = constraints.maxWidth.toFloat()
            val cardWidthPx = with(density) { cardWidth.toPx() }
            val overlapPx = with(density) { overlap.toPx() }
            val count = cards.size
            val naturalWidth = if (count == 0) 0f else cardWidthPx + (count - 1) * (cardWidthPx - overlapPx)
            val clusterWidth = minOf(naturalWidth, widthPx)
            val effectiveStep = if (count <= 1) 0f else {
                (clusterWidth - cardWidthPx) / (count - 1)
            }
            val startX = (widthPx - clusterWidth) / 2f
            val heightDp = cardWidth / 0.68f + 16.dp
            Box(Modifier.fillMaxWidth().height(heightDp)) {
                cards.forEachIndexed { index, card ->
                    val t = if (count <= 1) 0f else index / (count - 1f)
                    val arc = sin(t * PI).toFloat() * 8f
                    ShelemCardFace(
                        card = card,
                        skin = skin,
                        isPersian = isPersian,
                        selected = card.id in selectedIds,
                        enabled = enabled && card.id in legalIds,
                        onClick = { onCardClick(card) },
                        modifier = Modifier
                            .width(cardWidth)
                            .offset(
                                x = with(density) { (startX + index * effectiveStep).toDp() },
                                y = (arc + if (card.id in selectedIds) -8f else 0f).dp,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
fun ShelemTrickCard(
    card: ShelemCard,
    skin: ShelemDeckSkin,
    isPersian: Boolean,
    isWinning: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = ShelemCosmetics.deckPalette(skin)
    Box(modifier = modifier) {
        if (isWinning) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(1.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(2.dp, palette.gold.copy(alpha = 0.95f), RoundedCornerShape(12.dp)),
            )
        }
        ShelemCardFace(
            card = card,
            skin = skin,
            isPersian = isPersian,
            modifier = Modifier.width(48.dp),
            showPointBadge = false,
        )
    }
}
