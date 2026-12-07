package com.example.games.shelem.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemCardKind
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.ui.theme.ShelemBackMotif
import com.example.games.shelem.ui.theme.ShelemBackPalette
import com.example.games.shelem.ui.theme.ShelemCardStyle
import com.example.games.shelem.ui.theme.ShelemCosmetics
import com.example.games.shelem.ui.theme.ShelemCourtPalette
import com.example.games.shelem.ui.theme.ShelemCourtTone
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemFacePalette
import com.example.games.shelem.ui.theme.ShelemMajlisColor
import com.example.games.shelem.ui.theme.ShelemMajlisShape
import com.example.games.shelem.ui.theme.ShelemMajlisType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Procedural Shelem card art.
 *
 * Construction follows the merged Cinema Majlis / Illuminated Court system:
 *  - parchment base with two fibre gradients, 7% corner radius, a 1.1dp brass
 *    outer rule and a 0.8dp ink rule at 4% inset;
 *  - hand-painted court alcove (shared 100x140 silhouette, suit-coded sky and
 *    robe, rank-specific crown / tiara / plume);
 *  - ace star medallion, dense pip fields and a brass point seal;
 *  - a designed back per skin rather than a generic diamond tile.
 *
 * All type is proportional to the card width, so a card stays legible and
 * correct at a 48dp trick slot, a 54-64dp hand card and a 176dp preview.
 */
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
    val style = ShelemCosmetics.cardStyle(skin)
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
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val width = maxWidth
            val widthPx = with(density) { width.toPx() }
            val shape = ShelemMajlisShape.card(width)
            val rankSize = with(density) { (widthPx * 0.30f).toSp() }
                .value.coerceIn(12f, 30f).sp
            val suitSize = width * 0.19f
            val isSpecial = card.isSpecial
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(
                        elevation = if (selected) 14.dp else 4.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.4f),
                        spotColor = Color.Black.copy(alpha = 0.45f),
                    )
                    .clip(shape),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    if (isSpecial) {
                        drawSpecialFace(card, style, widthPx * ShelemMajlisShape.CardCornerFraction)
                    } else {
                        drawMajlisFaceBase(style.face, widthPx * ShelemMajlisShape.CardCornerFraction)
                        drawManuscriptMargin(style.face, widthPx * ShelemMajlisShape.CardCornerFraction)
                        val suit = card.suit ?: ShelemSuit.SPADES
                        when {
                            card.rank == ShelemRank.ACE -> drawAceStarMedallion(suit, style)
                            card.rank == ShelemRank.KING ||
                                card.rank == ShelemRank.QUEEN ||
                                card.rank == ShelemRank.JACK -> drawCourtAlcove(
                                    rank = card.rank,
                                    suit = suit,
                                    style = style,
                                )
                            else -> drawPipField(card, style)
                        }
                        // The arabesque frame sits above the art, like the prototype.
                        drawArabesqueCorners(style.face)
                    }
                }

                if (isSpecial) {
                    SpecialCardLabels(
                        card = card,
                        style = style,
                        isPersian = isPersian,
                        width = width,
                    )
                } else {
                    val inkColor = if (card.suit?.isRed == true) style.face.redInk else style.face.ink
                    val rankText = card.rank?.label.orEmpty()
                    CardCornerIndex(
                        rank = if (isPersian) persianDigits(rankText) else rankText,
                        suit = card.suit ?: ShelemSuit.SPADES,
                        inkColor = inkColor,
                        rankSize = rankSize,
                        suitSize = suitSize,
                        isPersian = isPersian,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = width * 0.055f, top = width * 0.035f),
                    )
                    CardCornerIndex(
                        rank = if (isPersian) persianDigits(rankText) else rankText,
                        suit = card.suit ?: ShelemSuit.SPADES,
                        inkColor = inkColor,
                        rankSize = rankSize,
                        suitSize = suitSize,
                        isPersian = isPersian,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = width * 0.055f, bottom = width * 0.035f)
                            .rotate(180f),
                    )
                    if (showPointBadge && card.points > 0) {
                        CardPointSeal(
                            points = if (isPersian) persianDigits(card.points.toString()) else card.points.toString(),
                            face = style.face,
                            size = width * 0.19f,
                            isPersian = isPersian,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = width * 0.035f, end = width * 0.045f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ShelemCardBack(
    skin: ShelemDeckSkin,
    modifier: Modifier = Modifier,
) {
    val style = ShelemCosmetics.cardStyle(skin)
    BoxWithConstraints(modifier.aspectRatio(0.68f)) {
        val density = LocalDensity.current
        val width = maxWidth
        val widthPx = with(density) { width.toPx() }
        val shape = ShelemMajlisShape.card(width)
        val wordSp = with(density) { (widthPx * 0.052f).toSp() }
            .value.coerceIn(4.5f, 9.5f).sp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(3.dp, shape, ambientColor = Color.Black.copy(alpha = 0.4f))
                .clip(shape),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCardBackField(style.back, widthPx * ShelemMajlisShape.CardCornerFraction)
                drawBackStarMedallion(style.back, widthPx)
            }
            Text(
                text = "شلم",
                color = style.back.wordmark,
                fontFamily = ShelemCosmetics.displayFont(true),
                fontSize = wordSp,
                lineHeight = wordSp * 1.4f,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = width * 0.11f),
            )
            Text(
                text = "SHELEM",
                color = style.back.wordmarkSub,
                fontFamily = com.example.games.shelem.ui.theme.ShelemMajlisType.Mono,
                fontSize = wordSp,
                lineHeight = wordSp,
                letterSpacing = 0.24.em,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = width * 0.11f),
            )
        }
    }
}

/**
 * Three layered backs plus a count seal. Delivers a whole block in one visual
 * object, never a fan of individual cards.
 */
@Composable
fun ShelemFaceDownStack(
    skin: ShelemDeckSkin,
    count: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val style = ShelemCosmetics.cardStyle(skin)
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val widthRatio = if (compact) 0.56f else 0.68f
        val baseWidth = if (constraints.hasBoundedHeight) {
            minOf(maxWidth * widthRatio, maxHeight * 0.68f * widthRatio)
        } else {
            maxWidth * widthRatio
        }
        val layerStep = baseWidth * 0.075f
        repeat(3) { index ->
            ShelemCardBack(
                skin = skin,
                modifier = Modifier
                    .width(baseWidth)
                    .offset(x = layerStep * index, y = layerStep * index * 0.5f),
            )
        }
        if (count > 0) {
            val seal = baseWidth * (if (compact) 0.46f else 0.40f)
            val sealPx = with(density) { seal.toPx() }
            val digit = with(density) { (sealPx * 0.46f).toSp() }.value
                .coerceIn(6f, 11f).sp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(seal),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(style.back.edge)
                    drawCircle(
                        color = style.back.ink,
                        radius = size.minDimension * 0.42f,
                    )
                    drawCircle(
                        color = style.back.accent.copy(alpha = 0.6f),
                        radius = size.minDimension * 0.5f,
                        style = Stroke(0.8.dp.toPx()),
                    )
                }
                Text(
                    text = count.toString(),
                    color = style.back.accent,
                    fontFamily = ShelemMajlisType.Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = digit,
                    lineHeight = digit,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CardCornerIndex(
    rank: String,
    suit: ShelemSuit,
    inkColor: Color,
    rankSize: TextUnit,
    suitSize: Dp,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy((-1).dp),
    ) {
        Text(
            text = rank,
            color = inkColor,
            fontFamily = ShelemCosmetics.displayFont(isPersian),
            fontWeight = FontWeight.Bold,
            fontSize = rankSize,
            lineHeight = rankSize,
            maxLines = 1,
        )
        val suitPx = with(density) { suitSize.toPx() }
        Canvas(Modifier.size(suitSize)) {
            drawSuit(suit, suitPx, inkColor)
        }
    }
}

@Composable
private fun CardPointSeal(
    points: String,
    face: ShelemFacePalette,
    size: Dp,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val sizePx = with(density) { size.toPx() }
    val digit = with(density) { (sizePx * 0.52f).toSp() }.value.coerceIn(5.5f, 10f).sp
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(face.brassHi, face.brass),
                    center = Offset(this.size.width * 0.36f, this.size.height * 0.3f),
                    radius = this.size.minDimension * 0.8f,
                ),
                radius = this.size.minDimension * 0.5f,
            )
            drawCircle(
                color = face.line.copy(alpha = 0.65f),
                radius = this.size.minDimension * 0.5f,
                style = Stroke(0.7.dp.toPx()),
            )
            drawCircle(
                color = face.paperTop.copy(alpha = 0.55f),
                radius = this.size.minDimension * 0.4f,
                style = Stroke(0.5.dp.toPx()),
            )
        }
        Text(
            text = points,
            color = face.ink,
            fontFamily = if (isPersian) {
                ShelemCosmetics.displayFont(true)
            } else {
                ShelemMajlisType.Mono
            },
            fontWeight = FontWeight.Bold,
            fontSize = digit,
            lineHeight = digit,
            maxLines = 1,
        )
    }
}

@Composable
private fun SpecialCardLabels(
    card: ShelemCard,
    style: ShelemCardStyle,
    isPersian: Boolean,
    width: Dp,
) {
    val isBarcode = card.kind == ShelemCardKind.BARCODE
    val isRed = card.kind == ShelemCardKind.JOKER_RED
    val ink = if (isBarcode) style.face.ink else style.face.paperTop
    val accent = if (isBarcode) style.face.brass else ShelemMajlisColor.BrassHi
    val label = when {
        isBarcode -> if (isPersian) "بارکد" else "BARCODE"
        isPersian -> "جوکر"
        else -> "JOKER"
    }
    val subLabel = when {
        isBarcode -> "SHELEM · MAJLIS"
        isRed -> if (isPersian) "قرمز" else "RED"
        else -> if (isPersian) "سیاه" else "BLACK"
    }
    val value = if (isPersian) persianDigits(card.points.toString()) else card.points.toString()
    val density = LocalDensity.current
    val topSize = with(density) { (width.toPx() * 0.072f).toSp() }
        .value.coerceIn(5.5f, 11f).sp
    val valueSize = with(density) { (width.toPx() * 0.16f).toSp() }
        .value.coerceIn(11f, 22f).sp
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = width * 0.07f),
            color = accent,
            fontFamily = ShelemMajlisType.Mono,
            fontSize = topSize,
            lineHeight = topSize,
            letterSpacing = 0.22.em,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        Box(Modifier.weight(1f))
        Text(
            text = value,
            color = if (isBarcode) style.face.ink else ShelemMajlisColor.BrassHi,
            fontFamily = ShelemCosmetics.displayFont(isPersian),
            fontWeight = FontWeight.Bold,
            fontSize = valueSize,
            lineHeight = valueSize,
            maxLines = 1,
        )
        Text(
            text = subLabel,
            modifier = Modifier.padding(bottom = width * 0.065f, top = width * 0.01f),
            color = ink.copy(alpha = 0.7f),
            fontFamily = ShelemMajlisType.Mono,
            fontSize = topSize * 0.78f,
            lineHeight = topSize,
            letterSpacing = 0.18.em,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------
// Face construction
// ---------------------------------------------------------------------------

private fun DrawScope.drawMajlisFaceBase(face: ShelemFacePalette, cornerPx: Float) {
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(face.paperTop, face.paperBottom),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
        cornerRadius = CornerRadius(cornerPx),
    )
    // Glaze at the light corner.
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(face.paperHi.copy(alpha = 0.62f), Color.Transparent),
            center = Offset(size.width * 0.24f, size.height * 0.06f),
            radius = max(size.width, size.height) * 0.8f,
        ),
        cornerRadius = CornerRadius(cornerPx),
    )
    // Two fibre gradients: horizontal laid paper, vertical chain lines.
    clipRect {
        val step = 3.dp.toPx()
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = face.fiber.copy(alpha = 0.035f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
            )
            y += step
        }
        val vStep = 4.dp.toPx()
        var x = 0f
        while (x < size.width) {
            drawLine(
                color = face.fiber.copy(alpha = 0.022f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f,
            )
            x += vStep
        }
    }
    drawRoundRect(
        color = face.brass.copy(alpha = 0.9f),
        cornerRadius = CornerRadius(cornerPx),
        style = Stroke(width = 1.1.dp.toPx()),
    )
}

/** 0.8dp ink rule at 4% inset: the inner manuscript margin. */
private fun DrawScope.drawManuscriptMargin(face: ShelemFacePalette, cornerPx: Float) {
    val inset = size.width * 0.04f
    drawRoundRect(
        color = face.line.copy(alpha = 0.22f),
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2f, size.height - inset * 2f),
        cornerRadius = CornerRadius(cornerPx * 0.72f),
        style = Stroke(width = 0.8.dp.toPx()),
    )
}

/** Four corner arabesque curls, drawn in the deck's gold. */
private fun DrawScope.drawArabesqueCorners(face: ShelemFacePalette) {
    val inset = size.width * 0.07f
    val arm = min(size.width, size.height) * 0.15f
    val stroke = 0.8.dp.toPx()
    val color = face.brass.copy(alpha = 0.5f)
    val w = size.width
    val h = size.height

    fun corner(cx: Float, cy: Float, dx: Float, dy: Float) {
        val path = Path().apply {
            moveTo(cx, cy + dy * arm)
            quadraticTo(cx, cy, cx + dx * arm, cy)
            moveTo(cx + dx * arm * 0.3f, cy)
            quadraticTo(
                cx + dx * arm * 0.58f,
                cy + dy * arm * 0.3f,
                cx,
                cy + dy * arm * 0.58f,
            )
            moveTo(cx + dx * arm * 0.5f, cy)
            quadraticTo(
                cx + dx * arm * 0.78f,
                cy + dy * arm * 0.48f,
                cx + dx * arm * 0.28f,
                cy + dy * arm * 0.76f,
            )
        }
        drawPath(path, color, style = Stroke(width = stroke))
        drawCircle(
            color = face.brass.copy(alpha = 0.55f),
            radius = max(0.8.dp.toPx(), w * 0.008f),
            center = Offset(cx + dx * arm * 0.36f, cy + dy * arm * 0.36f),
        )
    }
    corner(inset, inset, 1f, 1f)
    corner(w - inset, inset, -1f, 1f)
    corner(inset, h - inset, 1f, -1f)
    corner(w - inset, h - inset, -1f, -1f)
}

/** Ace: 16-point Persian star medallion behind a large suit glyph. */
private fun DrawScope.drawAceStarMedallion(suit: ShelemSuit, style: ShelemCardStyle) {
    val center = Offset(size.width / 2f, size.height * 0.53f)
    val outer = min(size.width, size.height) * 0.34f
    val star = starPath(center, outer, outer * 0.42f, 16, -90f)
    drawPath(star, style.face.brass.copy(alpha = 0.10f))
    drawPath(star, style.face.brass.copy(alpha = 0.42f), style = Stroke(0.9.dp.toPx()))
    drawCircle(
        color = style.face.brass.copy(alpha = 0.30f),
        radius = outer * 0.62f,
        center = center,
        style = Stroke(0.8.dp.toPx()),
    )
    drawCircle(
        color = style.face.brass.copy(alpha = 0.22f),
        radius = outer * 0.9f,
        center = center,
        style = Stroke(0.6.dp.toPx()),
    )
    val ink = if (suit.isRed) style.face.redInk else style.face.ink
    drawSuit(suit, size.width * 0.40f, ink, center = center)
}

/**
 * Pip field: 0.9em pips, 0.73em for 7-10. Layouts are the Illuminated Court
 * positions in a 100x100 field between the two corner indexes.
 */
private fun DrawScope.drawPipField(card: ShelemCard, style: ShelemCardStyle) {
    val suit = card.suit ?: return
    val strength = card.rank?.strength ?: return
    val layout = pipLayout(strength)
    val left = size.width * 0.11f
    val top = size.height * 0.18f
    val fieldW = size.width * 0.78f
    val fieldH = size.height * 0.65f
    val dense = strength >= 7
    val pipSize = size.width * if (dense) 0.105f else 0.128f
    val ink = if (suit.isRed) style.face.redInk else style.face.ink
    layout.forEach { pip ->
        val cx = left + fieldW * pip.x / 100f
        val cy = top + fieldH * pip.y / 100f
        drawSuit(
            suit = suit,
            sizePx = pipSize,
            color = ink.copy(alpha = 0.94f),
            center = Offset(cx, cy),
            rotationDegrees = if (pip.flipped) 180f else 0f,
        )
    }
}

/**
 * Court miniature: the shared 100x140 Illuminated alcove, a gold halo, a bust
 * with head, hair, robe, collar and a chest suit emblem, plus a rank-specific
 * crown, tiara or plume. Suit-coded sky and robe; 0.8dp gold line art; no text
 * inside the miniature so the silhouette survives a 48dp slot.
 */
private fun DrawScope.drawCourtAlcove(
    rank: ShelemRank,
    suit: ShelemSuit,
    style: ShelemCardStyle,
) {
    val court = style.court
    val tone = court.tone(suit)
    val face = style.face
    val areaW = size.width * 0.72f
    val areaH = areaW * 1.4f
    val area = Rect(
        offset = Offset((size.width - areaW) / 2f, (size.height - areaH) / 2f),
        size = Size(areaW, areaH),
    )
    fun nx(v: Float): Float = area.left + area.width * v / 100f
    fun ny(v: Float): Float = area.top + area.height * v / 140f
    fun s(v: Float): Float = area.height * v / 140f
    fun build(block: Path.() -> Unit): Path = Path().apply(block)

    // 1. Suit-coded sky field.
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(tone.skyTop, tone.skyBottom),
            startY = area.top,
            endY = area.bottom,
        ),
        topLeft = area.topLeft,
        size = area.size,
        cornerRadius = CornerRadius(s(2f)),
    )
    // 2. Parchment inner arch.
    val innerArch = build {
        moveTo(nx(12f), ny(133f))
        lineTo(nx(12f), ny(55f))
        quadraticTo(nx(12f), ny(20f), nx(50f), ny(11f))
        quadraticTo(nx(88f), ny(20f), nx(88f), ny(55f))
        lineTo(nx(88f), ny(133f))
        close()
    }
    drawPath(innerArch, face.paperTop)
    // 3. Two gold arches.
    drawPath(
        build {
            moveTo(nx(16.5f), ny(133f))
            lineTo(nx(16.5f), ny(56f))
            quadraticTo(nx(16.5f), ny(27f), nx(50f), ny(18f))
            quadraticTo(nx(83.5f), ny(27f), nx(83.5f), ny(56f))
            lineTo(nx(83.5f), ny(133f))
        },
        court.gold.copy(alpha = 0.9f),
        style = Stroke(0.8.dp.toPx()),
    )
    drawPath(
        build {
            moveTo(nx(21.5f), ny(133f))
            lineTo(nx(21.5f), ny(58f))
            quadraticTo(nx(21.5f), ny(32f), nx(50f), ny(24f))
            quadraticTo(nx(78.5f), ny(32f), nx(78.5f), ny(58f))
            lineTo(nx(78.5f), ny(133f))
        },
        tone.robe.copy(alpha = 0.42f),
        style = Stroke(0.6.dp.toPx()),
    )
    // 4. Rays behind the bust.
    val rayStroke = 0.55.dp.toPx()
    listOf(
        Offset(nx(25f), ny(31f)),
        Offset(nx(37f), ny(23f)),
        Offset(nx(50f), ny(16f)),
        Offset(nx(63f), ny(23f)),
        Offset(nx(75f), ny(31f)),
    ).forEach { end ->
        drawLine(
            color = court.gold.copy(alpha = 0.5f),
            start = Offset(nx(50f), ny(59f)),
            end = end,
            strokeWidth = rayStroke,
        )
    }
    // 5. Side hairlines and chevrons.
    val sideStroke = 0.5.dp.toPx()
    drawLine(court.gold.copy(alpha = 0.5f), Offset(nx(6f), ny(70f)), Offset(nx(6f), ny(110f)), sideStroke)
    drawLine(court.gold.copy(alpha = 0.5f), Offset(nx(94f), ny(70f)), Offset(nx(94f), ny(110f)), sideStroke)
    listOf(82f, 92f).forEach { y ->
        drawLine(court.gold.copy(alpha = 0.5f), Offset(nx(7f), ny(y)), Offset(nx(11f), ny(y + 5f)), sideStroke)
        drawLine(court.gold.copy(alpha = 0.5f), Offset(nx(11f), ny(y + 5f)), Offset(nx(7f), ny(y + 10f)), sideStroke)
        drawLine(court.gold.copy(alpha = 0.5f), Offset(nx(93f), ny(y)), Offset(nx(89f), ny(y + 5f)), sideStroke)
        drawLine(court.gold.copy(alpha = 0.5f), Offset(nx(89f), ny(y + 5f)), Offset(nx(93f), ny(y + 10f)), sideStroke)
    }
    // 6. Gold halo at (50, 44), r=24.
    drawCircle(tone.halo, radius = s(24f), center = Offset(nx(50f), ny(44f)))
    drawCircle(
        color = court.gold.copy(alpha = 0.5f),
        radius = s(24f),
        center = Offset(nx(50f), ny(44f)),
        style = Stroke(0.7.dp.toPx()),
    )
    // 7. Robe and under-robe.
    drawPath(
        build {
            moveTo(nx(26f), ny(133f))
            quadraticTo(nx(28f), ny(103f), nx(50f), ny(96f))
            quadraticTo(nx(72f), ny(103f), nx(74f), ny(133f))
            close()
        },
        tone.robe,
    )
    drawPath(
        build {
            moveTo(nx(38f), ny(133f))
            lineTo(nx(43f), ny(106f))
            lineTo(nx(50f), ny(112f))
            lineTo(nx(57f), ny(106f))
            lineTo(nx(62f), ny(133f))
            close()
        },
        tone.robeDeep,
    )
    drawPath(
        build {
            moveTo(nx(34f), ny(111f))
            quadraticTo(nx(50f), ny(121f), nx(66f), ny(111f))
        },
        court.gold.copy(alpha = 0.85f),
        style = Stroke(1.dp.toPx()),
    )
    // 8. Head, hair, face.
    drawCircle(court.skin, radius = s(16.5f), center = Offset(nx(50f), ny(64f)))
    drawPath(
        build {
            moveTo(nx(33.5f), ny(64f))
            quadraticTo(nx(33.5f), ny(46f), nx(50f), ny(46f))
            quadraticTo(nx(66.5f), ny(46f), nx(66.5f), ny(64f))
            lineTo(nx(62f), ny(56f))
            quadraticTo(nx(50f), ny(50f), nx(38f), ny(56f))
            close()
        },
        court.hair,
    )
    drawRect(
        color = court.line,
        topLeft = Offset(nx(39f), ny(61f)),
        size = Size(s(8f), s(2.6f)),
    )
    drawRect(
        color = court.line,
        topLeft = Offset(nx(53f), ny(61f)),
        size = Size(s(8f), s(2.6f)),
    )
    drawArc(
        color = court.line,
        startAngle = 12f,
        sweepAngle = 156f,
        useCenter = false,
        topLeft = Offset(nx(44f), ny(69f)),
        size = Size(s(12f), s(7f)),
        style = Stroke(0.9.dp.toPx(), cap = StrokeCap.Round),
    )
    drawRoundRect(
        color = court.gold.copy(alpha = 0.75f),
        topLeft = Offset(nx(43f), ny(80f)),
        size = Size(s(14f), s(2f)),
        cornerRadius = CornerRadius(s(1f)),
    )
    drawCircle(court.gold, radius = s(1.4f), center = Offset(nx(34.5f), ny(68f)))
    drawCircle(court.gold, radius = s(1.4f), center = Offset(nx(65.5f), ny(68f)))
    // 9. Rank headgear.
    when (rank) {
        ShelemRank.KING -> {
            drawPath(
                build {
                    moveTo(nx(33f), ny(47f))
                    lineTo(nx(38f), ny(28f))
                    lineTo(nx(45f), ny(38f))
                    lineTo(nx(50f), ny(22f))
                    lineTo(nx(55f), ny(38f))
                    lineTo(nx(62f), ny(28f))
                    lineTo(nx(67f), ny(47f))
                    close()
                },
                court.gold,
            )
            drawRect(
                color = court.gold,
                topLeft = Offset(nx(33f), ny(45.5f)),
                size = Size(s(34f), s(3f)),
            )
        }
        ShelemRank.QUEEN -> {
            drawPath(
                build {
                    moveTo(nx(34f), ny(47f))
                    quadraticTo(nx(50f), ny(27f), nx(66f), ny(47f))
                    close()
                },
                court.gold,
            )
            drawCircle(court.gold, radius = s(2.7f), center = Offset(nx(50f), ny(25f)))
            drawPath(
                build {
                    moveTo(nx(30f), ny(42f))
                    quadraticTo(nx(50f), ny(14f), nx(70f), ny(42f))
                },
                court.gold.copy(alpha = 0.5f),
                style = Stroke(0.6.dp.toPx()),
            )
        }
        else -> {
            drawPath(
                build {
                    moveTo(nx(36f), ny(47f))
                    lineTo(nx(50f), ny(32f))
                    lineTo(nx(64f), ny(47f))
                    close()
                },
                court.gold,
            )
            drawPath(
                build {
                    moveTo(nx(56f), ny(36f))
                    quadraticTo(nx(66f), ny(26f), nx(71f), ny(18f))
                    quadraticTo(nx(71f), ny(31f), nx(62f), ny(40f))
                    close()
                },
                court.goldSoft,
            )
        }
    }
    // 10. Chest suit emblem.
    drawPath(
        build {
            moveTo(nx(50f), ny(103f))
            lineTo(nx(61f), ny(114f))
            lineTo(nx(50f), ny(125f))
            lineTo(nx(39f), ny(114f))
            close()
        },
        tone.robeDeep,
    )
    drawPath(
        build {
            moveTo(nx(50f), ny(103f))
            lineTo(nx(61f), ny(114f))
            lineTo(nx(50f), ny(125f))
            lineTo(nx(39f), ny(114f))
            close()
        },
        court.gold.copy(alpha = 0.85f),
        style = Stroke(0.6.dp.toPx()),
    )
    drawSuit(
        suit = suit,
        sizePx = s(15f),
        color = face.paperTop,
        center = Offset(nx(50f), ny(114f)),
    )
    // 11. Base line and corner studs.
    drawLine(
        color = court.gold.copy(alpha = 0.38f),
        start = Offset(nx(24f), ny(128f)),
        end = Offset(nx(76f), ny(128f)),
        strokeWidth = 1.dp.toPx(),
    )
    listOf(
        Offset(nx(15f), ny(15f)),
        Offset(nx(85f), ny(15f)),
        Offset(nx(15f), ny(125f)),
        Offset(nx(85f), ny(125f)),
    ).forEach { drawCircle(court.gold, radius = s(1.3f), center = it) }
}

// ---------------------------------------------------------------------------
// Special cards
// ---------------------------------------------------------------------------

private fun DrawScope.drawSpecialFace(
    card: ShelemCard,
    style: ShelemCardStyle,
    cornerPx: Float,
) {
    val isBarcode = card.kind == ShelemCardKind.BARCODE
    val isRed = card.kind == ShelemCardKind.JOKER_RED
    if (isBarcode) {
        drawMajlisFaceBase(style.face, cornerPx)
        drawManuscriptMargin(style.face, cornerPx)
        val ink = style.face.ink
        val barsTop = size.height * 0.22f
        val barsHeight = size.height * 0.34f
        val barWidth = size.width * 0.022f
        var x = size.width * 0.16f
        var index = 0
        while (x < size.width * 0.84f) {
            val width = when {
                index % 5 == 0 -> barWidth * 2.2f
                index % 3 == 0 -> barWidth * 0.7f
                else -> barWidth
            }
            drawRect(
                color = ink.copy(alpha = if (index % 2 == 0) 0.84f else 0.55f),
                topLeft = Offset(x, barsTop),
                size = Size(width, barsHeight),
            )
            x += width + barWidth * 1.1f
            index++
        }
        drawLine(
            color = style.face.brass.copy(alpha = 0.7f),
            start = Offset(size.width * 0.25f, size.height * 0.69f),
            end = Offset(size.width * 0.75f, size.height * 0.69f),
            strokeWidth = 1.dp.toPx(),
        )
        return
    }

    // Joker: lacquer field, brass frame, jester silhouette.
    val fieldTop = if (isRed) Color(0xFF3B1610) else style.back.fieldTop
    val fieldBottom = if (isRed) Color(0xFF0E0807) else style.back.ink
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(fieldTop, fieldBottom),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
        cornerRadius = CornerRadius(cornerPx),
    )
    drawRoundRect(
        color = ShelemMajlisColor.Brass.copy(alpha = 0.85f),
        cornerRadius = CornerRadius(cornerPx),
        style = Stroke(1.1.dp.toPx()),
    )
    val inset = size.width * 0.055f
    drawRoundRect(
        color = ShelemMajlisColor.BrassHi.copy(alpha = 0.22f),
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2f, size.height - inset * 2f),
        cornerRadius = CornerRadius(cornerPx * 0.7f),
        style = Stroke(0.8.dp.toPx()),
    )
    // Rays.
    val center = Offset(size.width / 2f, size.height * 0.40f)
    val rayColor = ShelemMajlisColor.Brass.copy(alpha = 0.28f)
    listOf(-64f, -36f, -8f, 24f, 52f, 80f).forEach { degrees ->
        val radians = degrees * PI / 180f
        val radius = size.width * 0.44f
        drawLine(
            color = rayColor,
            start = center,
            end = Offset(
                center.x + cos(radians).toFloat() * radius,
                center.y + sin(radians).toFloat() * radius,
            ),
            strokeWidth = 0.55.dp.toPx(),
        )
    }
    drawCircle(
        color = rayColor,
        radius = size.width * 0.34f,
        center = center,
        style = Stroke(0.6.dp.toPx()),
    )
    val art = Rect(
        offset = Offset(size.width * 0.18f, size.height * 0.17f),
        size = Size(size.width * 0.64f, size.width * 0.64f * 1.15f),
    )
    fun ax(v: Float) = art.left + art.width * v / 100f
    fun ay(v: Float) = art.top + art.height * v / 100f
    fun asz(v: Float) = art.height * v / 100f
    val hatColor = if (isRed) ShelemMajlisColor.CueOrange else ShelemMajlisColor.Brass
    drawPath(
        Path().apply {
            moveTo(ax(50f), ay(22f))
            cubicTo(ax(43f), ay(12f), ax(33f), ay(14f), ax(26f), ay(20f))
            cubicTo(ax(33f), ay(21f), ax(37f), ay(27f), ax(40f), ay(35f))
            lineTo(ax(50f), ay(29f))
            lineTo(ax(60f), ay(35f))
            cubicTo(ax(63f), ay(27f), ax(67f), ay(21f), ax(74f), ay(20f))
            cubicTo(ax(67f), ay(14f), ax(57f), ay(12f), ax(50f), ay(22f))
            close()
        },
        hatColor,
    )
    drawPath(
        Path().apply {
            moveTo(ax(50f), ay(26f))
            lineTo(ax(60f), ay(17f))
            lineTo(ax(67f), ay(28f))
            lineTo(ax(54f), ay(35f))
            close()
        },
        if (isRed) ShelemMajlisColor.Brass else ShelemMajlisColor.TealHi,
    )
    drawCircle(ShelemMajlisColor.TealHi, radius = asz(3f), center = Offset(ax(25f), ay(18f)))
    drawCircle(ShelemMajlisColor.TealHi, radius = asz(3f), center = Offset(ax(75f), ay(18f)))
    drawCircle(style.face.paperTop, radius = asz(15f), center = Offset(ax(50f), ay(55f)))
    drawRect(
        color = ShelemMajlisColor.Lacquer,
        topLeft = Offset(ax(39f), ay(52f)),
        size = Size(asz(9f), asz(4f)),
    )
    drawRect(
        color = ShelemMajlisColor.Lacquer,
        topLeft = Offset(ax(52f), ay(52f)),
        size = Size(asz(9f), asz(4f)),
    )
    drawArc(
        color = ShelemMajlisColor.Lacquer,
        startAngle = 12f,
        sweepAngle = 156f,
        useCenter = false,
        topLeft = Offset(ax(45f), ay(61f)),
        size = Size(asz(10f), asz(7f)),
        style = Stroke(1.dp.toPx(), cap = StrokeCap.Round),
    )
    drawPath(
        Path().apply {
            moveTo(ax(29f), ay(75f))
            lineTo(ax(39f), ay(69f))
            lineTo(ax(50f), ay(76f))
            lineTo(ax(61f), ay(69f))
            lineTo(ax(71f), ay(75f))
            lineTo(ax(63f), ay(84f))
            lineTo(ax(50f), ay(80f))
            lineTo(ax(37f), ay(84f))
            close()
        },
        ShelemMajlisColor.Brass,
    )
    drawPath(
        Path().apply {
            moveTo(ax(33f), ay(86f))
            lineTo(ax(67f), ay(86f))
            lineTo(ax(74f), ay(120f))
            lineTo(ax(26f), ay(120f))
            close()
        },
        ShelemMajlisColor.Lacquer,
    )
    drawPath(
        Path().apply {
            moveTo(ax(33f), ay(86f))
            lineTo(ax(67f), ay(86f))
            lineTo(ax(74f), ay(120f))
            lineTo(ax(26f), ay(120f))
            close()
        },
        ShelemMajlisColor.Brass.copy(alpha = 0.8f),
        style = Stroke(0.8.dp.toPx()),
    )
    drawPath(
        Path().apply {
            moveTo(ax(50f), ay(94f))
            lineTo(ax(59f), ay(105f))
            lineTo(ax(50f), ay(116f))
            lineTo(ax(41f), ay(105f))
            close()
        },
        if (isRed) ShelemMajlisColor.CueOrange else ShelemMajlisColor.TealHi,
    )
}

// ---------------------------------------------------------------------------
// Back construction
// ---------------------------------------------------------------------------

private fun DrawScope.drawCardBackField(back: ShelemBackPalette, cornerPx: Float) {
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(back.fieldTop, back.fieldBottom),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
        cornerRadius = CornerRadius(cornerPx),
    )
    // Soft glow behind the medallion.
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(back.accent.copy(alpha = 0.12f), Color.Transparent),
            center = Offset(size.width / 2f, size.height / 2f),
            radius = size.width * 0.62f,
        ),
        radius = size.width * 0.62f,
        center = Offset(size.width / 2f, size.height / 2f),
    )
    val margin = size.width * 0.10f
    clipRect(
        left = margin,
        top = margin,
        right = size.width - margin,
        bottom = size.height - margin,
    ) {
        drawBackMotif(back)
    }
    // Double manuscript margin: 6% gold edge, 10% inner hairline.
    val outerInset = size.width * 0.06f
    drawRoundRect(
        color = back.innerLine.copy(alpha = 0.85f),
        topLeft = Offset(outerInset, outerInset),
        size = Size(size.width - outerInset * 2f, size.height - outerInset * 2f),
        cornerRadius = CornerRadius(cornerPx * 0.7f),
        style = Stroke(0.9.dp.toPx()),
    )
    drawRoundRect(
        color = back.innerLine.copy(alpha = 0.5f),
        topLeft = Offset(margin, margin),
        size = Size(size.width - margin * 2f, size.height - margin * 2f),
        cornerRadius = CornerRadius(cornerPx * 0.5f),
        style = Stroke(0.7.dp.toPx()),
    )
    drawRoundRect(
        color = back.edge.copy(alpha = 0.9f),
        cornerRadius = CornerRadius(cornerPx),
        style = Stroke(1.dp.toPx()),
    )
    // Four corner lozenges.
    val lx = size.width * 0.115f
    val ly = size.height * 0.20f
    val r1 = size.width * 0.075f
    val r2 = size.width * 0.042f
    listOf(
        Offset(lx, ly),
        Offset(size.width - lx, ly),
        Offset(lx, size.height - ly),
        Offset(size.width - lx, size.height - ly),
    ).forEach { center ->
        drawDiamondOutline(center, r1, back.innerLine.copy(alpha = 0.6f), 0.8.dp.toPx())
        drawDiamondOutline(center, r2, back.innerLine.copy(alpha = 0.45f), 0.6.dp.toPx())
    }
}

private fun DrawScope.drawBackMotif(back: ShelemBackPalette) {
    val w = size.width
    val h = size.height
    val line = back.pattern.copy(alpha = 0.22f)
    val hair = back.pattern.copy(alpha = 0.12f)
    when (back.motif) {
        ShelemBackMotif.SHIRAZ_LATTICE -> {
            val step = w * 0.18f
            var offset = -h
            while (offset < w + h) {
                drawLine(line, Offset(offset, 0f), Offset(offset + h, h), 0.8.dp.toPx())
                drawLine(line, Offset(offset, h), Offset(offset + h, 0f), 0.8.dp.toPx())
                offset += step
            }
        }
        ShelemBackMotif.ISFAHAN_GRID -> {
            val step = w * 0.26f
            var x = 0f
            while (x <= w) {
                drawLine(line, Offset(x, 0f), Offset(x, h), 0.7.dp.toPx())
                x += step
            }
            var y = 0f
            while (y <= h) {
                drawLine(line, Offset(0f, y), Offset(w, y), 0.7.dp.toPx())
                y += step
            }
            var gy = step / 2f
            while (gy < h) {
                var gx = step / 2f
                while (gx < w) {
                    drawCircle(hair, radius = w * 0.02f, center = Offset(gx, gy))
                    gx += step
                }
                gy += step
            }
        }
        ShelemBackMotif.QAJAR_DIAMOND -> {
            val center = Offset(w / 2f, h / 2f)
            listOf(0.34f, 0.27f, 0.20f, 0.13f).forEachIndexed { index, fraction ->
                drawDiamondOutline(
                    center = center,
                    radius = w * fraction,
                    color = if (index % 2 == 0) line else hair,
                    strokeWidth = 0.8.dp.toPx(),
                )
            }
            drawCircle(hair, radius = w * 0.018f, center = Offset(w * 0.18f, h * 0.3f))
            drawCircle(hair, radius = w * 0.018f, center = Offset(w * 0.82f, h * 0.3f))
            drawCircle(hair, radius = w * 0.018f, center = Offset(w * 0.18f, h * 0.7f))
            drawCircle(hair, radius = w * 0.018f, center = Offset(w * 0.82f, h * 0.7f))
        }
        ShelemBackMotif.SAFFRON_GARDEN -> {
            val stepX = w * 0.20f
            val stepY = h * 0.14f
            var y = 0f
            while (y < h + stepY) {
                var x = 0f
                while (x < w + stepX) {
                    drawLine(hair, Offset(x, y), Offset(x + stepX, y + stepY), 0.7.dp.toPx())
                    drawLine(hair, Offset(x, y + stepY), Offset(x + stepX, y), 0.7.dp.toPx())
                    x += stepX
                }
                y += stepY
            }
            var ly = stepY / 2f
            while (ly < h) {
                var lx = stepX / 2f
                while (lx < w) {
                    drawCircle(line, radius = w * 0.012f, center = Offset(lx, ly))
                    lx += stepX
                }
                ly += stepY
            }
        }
        ShelemBackMotif.MAJLIS_ARABESQUE -> {
            // Diagonal hairline field.
            val step = w * 0.22f
            var offset = -h
            while (offset < w + h) {
                drawLine(hair, Offset(offset, 0f), Offset(offset + h, h), 0.7.dp.toPx())
                offset += step
            }
            // Four corner arabesque quarter-arcs.
            val arm = w * 0.30f
            fun arc(cx: Float, cy: Float, start: Float) {
                drawArc(
                    color = line,
                    startAngle = start,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(cx - arm, cy - arm),
                    size = Size(arm * 2f, arm * 2f),
                    style = Stroke(0.8.dp.toPx()),
                )
            }
            arc(w * 0.12f, h * 0.16f, 0f)
            arc(w * 0.88f, h * 0.16f, 90f)
            arc(w * 0.88f, h * 0.84f, 180f)
            arc(w * 0.12f, h * 0.84f, 270f)
            // Four small rosettes.
            val spot = w * 0.014f
            listOf(
                Offset(w * 0.20f, h * 0.42f),
                Offset(w * 0.80f, h * 0.42f),
                Offset(w * 0.20f, h * 0.58f),
                Offset(w * 0.80f, h * 0.58f),
            ).forEach { center ->
                drawCircle(line, radius = spot, center = center)
                drawCircle(hair, radius = spot * 2.2f, center = center, style = Stroke(0.6.dp.toPx()))
            }
        }
    }
}

/** Central 16-point star, dashed ring, rotated square and a 2.6dp jewel. */
private fun DrawScope.drawBackStarMedallion(back: ShelemBackPalette, cardWidthPx: Float) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = cardWidthPx * 0.21f
    val star = starPath(center, radius, radius * 0.42f, 16, -90f)
    drawPath(star, back.pattern.copy(alpha = 0.30f))
    drawPath(star, back.accent.copy(alpha = 0.85f), style = Stroke(0.9.dp.toPx()))
    drawCircle(
        color = back.accent.copy(alpha = 0.55f),
        radius = radius * 0.76f,
        center = center,
        style = Stroke(0.7.dp.toPx()),
    )
    // Dashed inner ring.
    val dashes = 24
    repeat(dashes) { index ->
        val a0 = index * 360f / dashes
        val a1 = a0 + 4.5f
        val r = radius * 0.60f
        drawArc(
            color = back.accent.copy(alpha = 0.55f),
            startAngle = a0,
            sweepAngle = a1 - a0,
            useCenter = false,
            topLeft = Offset(center.x - r, center.y - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(0.6.dp.toPx()),
        )
    }
    // Rotated square.
    withTransform({
        rotate(45f, pivot = center)
    }) {
        val side = radius * 0.72f
        drawRect(
            color = back.innerLine.copy(alpha = 0.7f),
            topLeft = Offset(center.x - side / 2f, center.y - side / 2f),
            size = Size(side, side),
            style = Stroke(0.7.dp.toPx()),
        )
    }
    val jewel = max(2.6.dp.toPx(), cardWidthPx * 0.028f)
    drawCircle(back.accent, radius = jewel, center = center)
    drawCircle(back.ink, radius = jewel * 0.42f, center = center)
    drawCircle(
        color = back.accent.copy(alpha = 0.5f),
        radius = jewel * 1.8f,
        center = center,
        style = Stroke(0.6.dp.toPx()),
    )
}

// ---------------------------------------------------------------------------
// Geometry helpers
// ---------------------------------------------------------------------------

private fun starPath(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    points: Int,
    startAngleDegrees: Float,
): Path {
    val path = Path()
    val total = points * 2
    repeat(total) { index ->
        val angle = (startAngleDegrees + index * 360f / total) * PI / 180f
        val radius = if (index % 2 == 0) outerRadius else innerRadius
        val x = center.x + cos(angle).toFloat() * radius
        val y = center.y + sin(angle).toFloat() * radius
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun DrawScope.drawDiamondOutline(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float,
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.72f, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.72f, center.y)
        close()
    }
    drawPath(path, color, style = Stroke(strokeWidth))
}

private data class Pip(val x: Float, val y: Float, val flipped: Boolean = false)

private fun pipLayout(strength: Int): List<Pip> = when (strength) {
    2 -> listOf(Pip(50f, 16f), Pip(50f, 84f, true))
    3 -> listOf(Pip(50f, 13f), Pip(50f, 50f), Pip(50f, 87f, true))
    4 -> listOf(Pip(30f, 20f), Pip(70f, 20f), Pip(30f, 80f, true), Pip(70f, 80f, true))
    5 -> listOf(
        Pip(30f, 14f), Pip(70f, 14f), Pip(50f, 50f),
        Pip(30f, 86f, true), Pip(70f, 86f, true),
    )
    6 -> listOf(
        Pip(30f, 11f), Pip(70f, 11f), Pip(30f, 50f), Pip(70f, 50f),
        Pip(30f, 89f, true), Pip(70f, 89f, true),
    )
    7 -> listOf(
        Pip(30f, 10f), Pip(70f, 10f), Pip(30f, 34f), Pip(70f, 34f), Pip(50f, 50f),
        Pip(30f, 66f, true), Pip(70f, 66f, true),
    )
    8 -> listOf(
        Pip(30f, 10f), Pip(70f, 10f), Pip(30f, 35f), Pip(70f, 35f),
        Pip(30f, 65f, true), Pip(70f, 65f, true),
        Pip(30f, 90f, true), Pip(70f, 90f, true),
    )
    9 -> listOf(
        Pip(30f, 9f), Pip(70f, 9f), Pip(30f, 34f), Pip(70f, 34f), Pip(50f, 50f),
        Pip(30f, 66f, true), Pip(70f, 66f, true),
        Pip(30f, 91f, true), Pip(70f, 91f, true),
    )
    10 -> listOf(
        Pip(30f, 8f), Pip(70f, 8f), Pip(30f, 29f), Pip(70f, 29f),
        Pip(50f, 18f), Pip(50f, 50f),
        Pip(30f, 71f, true), Pip(70f, 71f, true),
        Pip(30f, 92f, true), Pip(70f, 92f, true),
    )
    else -> listOf(Pip(50f, 50f))
}

/**
 * Suit glyphs are vector paths in a 24x24 box, never font dingbats, so they
 * keep the same weight at every card size and never fall back to emoji.
 */
private fun DrawScope.drawSuit(
    suit: ShelemSuit,
    sizePx: Float,
    color: Color,
    center: Offset = Offset(this.size.width / 2f, this.size.height / 2f),
    rotationDegrees: Float = 0f,
) {
    val scale = sizePx / 24f
    withTransform({
        translate(center.x - sizePx / 2f, center.y - sizePx / 2f)
        scale(scale, scale, pivot = Offset.Zero)
        if (rotationDegrees != 0f) {
            rotate(rotationDegrees, pivot = Offset(12f, 12f))
        }
    }) {
        when (suit) {
            ShelemSuit.HEARTS -> drawPath(SuitPaths.heart, color)
            ShelemSuit.DIAMONDS -> drawPath(SuitPaths.diamond, color)
            ShelemSuit.SPADES -> {
                drawPath(SuitPaths.spadeBody, color)
                drawPath(SuitPaths.spadeStem, color)
            }
            ShelemSuit.CLUBS -> {
                drawCircle(color, radius = 4.7f, center = Offset(12f, 7.2f))
                drawCircle(color, radius = 4.7f, center = Offset(6.5f, 14.2f))
                drawCircle(color, radius = 4.7f, center = Offset(17.5f, 14.2f))
                drawPath(SuitPaths.clubStem, color)
            }
        }
    }
}

private object SuitPaths {
    val heart: Path = Path().apply {
        moveTo(12f, 21.2f)
        cubicTo(12f, 21.2f, 2.6f, 15.1f, 2.6f, 8.9f)
        cubicTo(2.6f, 5.6f, 5.1f, 3.1f, 8.2f, 3.1f)
        cubicTo(9.8f, 3.1f, 11.2f, 3.9f, 12f, 5.3f)
        cubicTo(12.8f, 3.9f, 14.2f, 3.1f, 15.8f, 3.1f)
        cubicTo(18.9f, 3.1f, 21.4f, 5.6f, 21.4f, 8.9f)
        cubicTo(21.4f, 15.1f, 12f, 21.2f, 12f, 21.2f)
        close()
    }

    val diamond: Path = Path().apply {
        moveTo(12f, 2f)
        lineTo(21.4f, 12f)
        lineTo(12f, 22f)
        lineTo(2.6f, 12f)
        close()
    }

    val spadeBody: Path = Path().apply {
        moveTo(12f, 2f)
        cubicTo(12f, 2f, 3.2f, 8.6f, 3.2f, 13.9f)
        cubicTo(3.2f, 16.7f, 5.3f, 18.8f, 8f, 18.8f)
        cubicTo(9.6f, 18.8f, 11f, 18f, 12f, 16.8f)
        cubicTo(13f, 18f, 14.4f, 18.8f, 16f, 18.8f)
        cubicTo(18.7f, 18.8f, 20.8f, 16.7f, 20.8f, 13.9f)
        cubicTo(20.8f, 8.6f, 12f, 2f, 12f, 2f)
        close()
    }

    val spadeStem: Path = Path().apply {
        moveTo(12f, 16.6f)
        cubicTo(10.2f, 18.8f, 9.2f, 20.6f, 9.2f, 22f)
        lineTo(14.8f, 22f)
        cubicTo(14.8f, 20.6f, 13.8f, 18.8f, 12f, 16.6f)
        close()
    }

    val clubStem: Path = Path().apply {
        moveTo(10.6f, 15.2f)
        cubicTo(10.6f, 18f, 9.5f, 20.2f, 8.4f, 22f)
        lineTo(15.6f, 22f)
        cubicTo(14.5f, 20.2f, 13.4f, 18f, 13.4f, 15.2f)
        close()
    }
}

private const val ZERO = '0'
private const val PERSIAN_ZERO = '\u06F0'

private fun persianDigits(text: String): String = buildString(text.length) {
    text.forEach { char ->
        if (char in '0'..'9') append((PERSIAN_ZERO + (char - ZERO))) else append(char)
    }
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
            val naturalWidth = if (count == 0) 0f else {
                cardWidthPx + (count - 1) * (cardWidthPx - overlapPx)
            }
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

/**
 * A single trick card with the winner treatment: BrassHi ring and a small
 * crown seal. The dedicated seat slot uses the same semantics.
 */
@Composable
fun ShelemTrickCard(
    card: ShelemCard,
    skin: ShelemDeckSkin,
    isPersian: Boolean,
    isWinning: Boolean,
    modifier: Modifier = Modifier,
) {
    val style = ShelemCosmetics.cardStyle(skin)
    Box(modifier = modifier) {
        if (isWinning) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(ShelemMajlisShape.card(48.dp))
                    .then(
                        Modifier.background(
                            Brush.radialGradient(
                                listOf(
                                    ShelemMajlisColor.BrassHi.copy(alpha = 0.28f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                    ),
            )
        }
        ShelemCardFace(
            card = card,
            skin = skin,
            isPersian = isPersian,
            modifier = Modifier.width(48.dp),
            showPointBadge = false,
        )
        if (isWinning) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 5.dp, y = (-5).dp)
                    .size(14.dp),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(style.court.gold)
                    drawCircle(ShelemMajlisColor.Lacquer, radius = size.minDimension * 0.36f)
                    val crown = Path().apply {
                        moveTo(size.width * 0.22f, size.height * 0.66f)
                        lineTo(size.width * 0.3f, size.height * 0.36f)
                        lineTo(size.width * 0.42f, size.height * 0.52f)
                        lineTo(size.width * 0.5f, size.height * 0.3f)
                        lineTo(size.width * 0.58f, size.height * 0.52f)
                        lineTo(size.width * 0.7f, size.height * 0.36f)
                        lineTo(size.width * 0.78f, size.height * 0.66f)
                        close()
                    }
                    drawPath(crown, ShelemMajlisColor.BrassHi)
                }
            }
        }
    }
}
