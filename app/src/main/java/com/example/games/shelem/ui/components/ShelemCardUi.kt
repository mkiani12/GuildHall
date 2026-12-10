package com.example.games.shelem.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.ShelemPalette
import com.example.core.ui.guildNavBarSafePadding
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemCardKind
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import kotlin.math.roundToInt

/**
 * Luxury gilded parlor playing card for Shelem.
 * Renders warm ivory/linen/obsidian stock, corner rank+suit indices, point badges for scoring
 * cards (A/10/5), and bespoke high-legibility art for Black Joker (15), Red Joker (20),
 * and the 5-player Barcode (25). All pigments resolve from [ShelemPalette].
 */
@Composable
fun ShelemPlayingCard(
    card: ShelemCard,
    deckSkin: ShelemDeckSkin,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
    width: Dp = 64.dp,
    height: Dp = 94.dp,
    isTrump: Boolean = false,
    isHighlighted: Boolean = false,
    isSelectedForBury: Boolean = false,
    isDimmed: Boolean = false,
    compact: Boolean = false,
) {
    val shape = RoundedCornerShape(if (compact) 8.dp else 11.dp)
    val borderColor = when {
        isSelectedForBury -> ShelemPalette.SelectedLiftCyan
        isHighlighted -> ShelemPalette.LegalGlowGold
        card.isSpecial -> when (card.kind) {
            ShelemCardKind.BARCODE -> ShelemPalette.BarcodeAccent
            ShelemCardKind.JOKER_RED -> ShelemPalette.JokerRedAccent
            ShelemCardKind.JOKER_BLACK -> ShelemPalette.JokerBlackAccent
            ShelemCardKind.STANDARD -> deckSkin.faceBorder
        }
        isTrump -> ShelemPalette.FiligreeGold
        else -> deckSkin.faceBorder
    }
    val borderWidth = if (isHighlighted || isSelectedForBury || card.isSpecial) 1.8.dp else 1.1.dp

    val a11yLabel = if (isPersian) card.accessibilityLabelFa else card.accessibilityLabelEn

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .alpha(if (isDimmed) 0.44f else 1f)
            .shadow(
                elevation = if (isHighlighted || isSelectedForBury) 10.dp else 4.dp,
                shape = shape,
                ambientColor = ShelemPalette.CardShadow,
                spotColor = ShelemPalette.CardShadow,
            )
            .clip(shape)
            .then(
                if (card.isSpecial) {
                    Modifier.background(specialCardBrush(card.kind))
                } else {
                    Modifier.background(
                        Brush.verticalGradient(listOf(deckSkin.faceTop, deckSkin.faceBottom)),
                    )
                },
            )
            .border(borderWidth, borderColor, shape)
            .semantics { contentDescription = a11yLabel },
    ) {
        if (card.isSpecial) {
            SpecialShelemCardContent(
                card = card,
                isPersian = isPersian,
                compact = compact,
            )
        } else {
            StandardShelemCardContent(
                card = card,
                deckSkin = deckSkin,
                isTrump = isTrump,
                isPersian = isPersian,
                compact = compact,
            )
        }

        if (isSelectedForBury) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 3.dp)
                    .size(if (compact) 15.dp else 18.dp)
                    .clip(CircleShape)
                    .background(ShelemPalette.SelectedLiftCyan)
                    .border(1.dp, ShelemPalette.EmeraldFeltShadow.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = ShelemPalette.EmeraldFeltShadow,
                    modifier = Modifier.size(if (compact) 10.dp else 13.dp),
                )
            }
        }
    }
}

private fun specialCardBrush(kind: ShelemCardKind): Brush = when (kind) {
    ShelemCardKind.BARCODE -> Brush.verticalGradient(
        listOf(ShelemPalette.BarcodeBg, ShelemPalette.EmeraldFeltShadow),
    )
    ShelemCardKind.JOKER_RED -> Brush.verticalGradient(
        listOf(ShelemPalette.JokerRedBg, ShelemPalette.PersianRubyDeep),
    )
    ShelemCardKind.JOKER_BLACK -> Brush.verticalGradient(
        listOf(ShelemPalette.JokerBlackBg, ShelemPalette.ObsidianParlorDeep),
    )
    ShelemCardKind.STANDARD -> Brush.verticalGradient(
        listOf(ShelemPalette.CardIvoryTop, ShelemPalette.CardIvoryBottom),
    )
}

@Composable
private fun BoxScope.StandardShelemCardContent(
    card: ShelemCard,
    deckSkin: ShelemDeckSkin,
    isTrump: Boolean,
    isPersian: Boolean,
    compact: Boolean,
) {
    val suit = card.suit ?: ShelemSuit.SPADES
    val ink = if (suit.isRed) deckSkin.redSuitInk else deckSkin.blackSuitInk
    val rankLabel = card.rank?.label.orEmpty()
    val pts = card.points
    val courtPortraitRes = when (card.rank) {
        ShelemRank.KING -> R.drawable.img_shelem_court_king
        ShelemRank.QUEEN -> R.drawable.img_shelem_court_queen
        ShelemRank.JACK -> R.drawable.img_shelem_court_jack
        else -> null
    }

    if (courtPortraitRes != null) {
        // Framed Persian royal miniature portrait (Shah / Bibi / Sarbaz)
        val frameInset = if (compact) 4.dp else 5.dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(frameInset)
                .clip(RoundedCornerShape(if (compact) 5.dp else 7.dp))
                .border(
                    width = if (isTrump) 1.2.dp else 0.9.dp,
                    color = if (isTrump) ShelemPalette.FiligreeGoldBright else ink.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(if (compact) 5.dp else 7.dp),
                ),
        ) {
            Image(
                painter = painterResource(id = courtPortraitRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    } else {
        // Antique gold inner parlor hairline frame for pip & Ace cards
        Canvas(modifier = Modifier.fillMaxSize()) {
            val inset = if (compact) 3.dp else 4.dp
            val insetPx = inset.toPx()
            drawRoundRect(
                color = if (isTrump) ShelemPalette.FiligreeGold.copy(alpha = 0.55f) else deckSkin.innerFrame.copy(alpha = 0.34f),
                topLeft = Offset(insetPx, insetPx),
                size = Size(size.width - insetPx * 2, size.height - insetPx * 2),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = if (isTrump) 1.dp.toPx() else 0.7.dp.toPx()),
            )
        }

        // Center ornate suit emblem for non-court cards
        Text(
            text = suit.symbol,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = if (compact) 20.sp else 27.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = ink.copy(alpha = 0.9f),
            modifier = Modifier.align(Alignment.Center),
        )
    }

    // Top-left crisp corner rank + suit (backed by translucent ivory pill on court art for instant legibility)
    Column(
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(start = if (compact) 3.dp else 5.dp, top = if (compact) 3.dp else 4.dp)
            .then(
                if (courtPortraitRes != null) {
                    Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(deckSkin.faceTop.copy(alpha = 0.92f))
                        .border(0.6.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                        .padding(horizontal = if (compact) 2.dp else 3.dp, vertical = 1.dp)
                } else {
                    Modifier
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = rankLabel,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = if (compact) 11.sp else 13.5.sp,
                lineHeight = if (compact) 12.sp else 14.sp,
                fontWeight = FontWeight.Black,
            ),
            color = ink,
            maxLines = 1,
        )
        Text(
            text = suit.symbol,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = if (compact) 10.5.sp else 12.5.sp,
                lineHeight = if (compact) 10.5.sp else 12.5.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = ink,
            maxLines = 1,
        )
    }

    // Bottom-right subtle suit crest on court cards so fanned cards show clear royal identity
    if (courtPortraitRes != null && !compact) {
        Surface(
            shape = RoundedCornerShape(5.dp),
            color = deckSkin.faceTop.copy(alpha = 0.9f),
            border = BorderStroke(0.6.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.72f)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 5.dp, bottom = 5.dp),
        ) {
            Text(
                text = "$rankLabel${suit.symbol}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                ),
                color = ink,
                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
            )
        }
    }

    // Scoring point pill (A=10, 10=10, 5=5) on bottom-right for instant mental math
    if (pts > 0 && !compact) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = ShelemPalette.FiligreeGold.copy(alpha = 0.22f),
            border = BorderStroke(0.8.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.72f)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 5.dp, bottom = 4.dp),
        ) {
            Text(
                text = "+${if (isPersian) ShelemStringBundle(true).digits(pts) else pts}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                ),
                color = ink,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
    }

    // Trump indicator dot on top-right
    if (isTrump) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 5.dp, end = 5.dp)
                .size(if (compact) 5.dp else 7.dp)
                .clip(CircleShape)
                .background(ShelemPalette.FiligreeGoldBright),
        )
    }
}

@Composable
private fun BoxScope.SpecialShelemCardContent(
    card: ShelemCard,
    isPersian: Boolean,
    compact: Boolean,
) {
    val accent = when (card.kind) {
        ShelemCardKind.BARCODE -> ShelemPalette.BarcodeAccent
        ShelemCardKind.JOKER_RED -> ShelemPalette.JokerRedAccent
        ShelemCardKind.JOKER_BLACK -> ShelemPalette.JokerBlackAccent
        ShelemCardKind.STANDARD -> ShelemPalette.FiligreeGold
    }
    val ptsLabel = if (isPersian) {
        "+${ShelemStringBundle(true).digits(card.points)}"
    } else {
        "+${card.points}"
    }
    val titleLabel = when (card.kind) {
        ShelemCardKind.BARCODE -> if (isPersian) "بارکد" else "BARCODE"
        ShelemCardKind.JOKER_RED -> if (isPersian) "جوکر سرخ" else "RED JKR"
        ShelemCardKind.JOKER_BLACK -> if (isPersian) "جوکر سیاه" else "BLK JKR"
        ShelemCardKind.STANDARD -> ""
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val inset = 4.dp.toPx()
        drawRoundRect(
            color = accent.copy(alpha = 0.52f),
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2, size.height - inset * 2),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(width = 1.dp.toPx()),
        )

        if (card.kind == ShelemCardKind.BARCODE) {
            // Crisp luxury barcode stripes in center
            val stripeWidths = floatArrayOf(2.5f, 1.2f, 3.2f, 1.4f, 2.0f, 3.6f, 1.3f, 2.4f, 1.5f)
            val totalW = size.width * 0.64f
            val startX = (size.width - totalW) / 2f
            val topY = size.height * 0.34f
            val barH = size.height * 0.30f
            val step = totalW / stripeWidths.size
            stripeWidths.forEachIndexed { idx, w ->
                drawRect(
                    color = if (idx % 2 == 0) ShelemPalette.BarcodeStripe else accent,
                    topLeft = Offset(startX + idx * step, topY),
                    size = Size(w.dp.toPx().coerceAtMost(step * 0.72f), barH),
                )
            }
        } else {
            // Ornate diamond star emblem for Jokers
            val cx = size.width / 2f
            val cy = size.height * 0.48f
            val r = size.minDimension * 0.22f
            val star = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r * 0.42f, cy - r * 0.35f)
                lineTo(cx + r, cy)
                lineTo(cx + r * 0.42f, cy + r * 0.35f)
                lineTo(cx, cy + r)
                lineTo(cx - r * 0.42f, cy + r * 0.35f)
                lineTo(cx - r, cy)
                lineTo(cx - r * 0.42f, cy - r * 0.35f)
                close()
            }
            drawPath(star, color = accent.copy(alpha = 0.92f))
        }
    }

    Text(
        text = titleLabel,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = if (compact) 7.5.sp else 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = if (isPersian) 0.sp else 0.5.sp,
        ),
        color = accent,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = if (compact) 5.dp else 7.dp, start = 4.dp, end = 4.dp),
    )

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.22f),
        border = BorderStroke(0.9.dp, accent),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = if (compact) 5.dp else 7.dp),
    ) {
        Text(
            text = ptsLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compact) 8.5.sp else 10.sp,
                fontWeight = FontWeight.Black,
            ),
            color = accent,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
        )
    }
}

/**
 * Ornate Persian diamond-filigree card back for opponent stacks, widow packet, and deal stacks.
 */
@Composable
fun ShelemCardBack(
    deckSkin: ShelemDeckSkin,
    modifier: Modifier = Modifier,
    width: Dp = 40.dp,
    height: Dp = 56.dp,
) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = modifier
            .size(width = width, height = height)
            .shadow(3.dp, shape)
            .clip(shape)
            .background(deckSkin.backColor)
            .border(1.2.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.8f), shape),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val inset = 4.dp.toPx()
            drawRoundRect(
                color = ShelemPalette.CardBackPattern.copy(alpha = 0.65f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = 0.9.dp.toPx()),
            )
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rx = size.width * 0.24f
            val ry = size.height * 0.24f
            val diamond = Path().apply {
                moveTo(cx, cy - ry)
                lineTo(cx + rx, cy)
                lineTo(cx, cy + ry)
                lineTo(cx - rx, cy)
                close()
            }
            drawPath(diamond, color = ShelemPalette.CardBackPattern.copy(alpha = 0.35f))
            drawPath(diamond, color = ShelemPalette.CardBackPattern.copy(alpha = 0.85f), style = Stroke(width = 1.dp.toPx()))
        }
    }
}

/**
 * Ergonomic fanned card hand with:
 * - **Tap to raise** a legal card with spring elevation & luminous gold rim
 * - **Tap again OR swipe upward** to play the card straight onto the trick felt
 * - **Multi-select bury mode** during [WIDOW_DISCARD]
 * - Automatic [guildNavBarSafePadding] so 3-button Android navigation bars never cover cards
 */
@Composable
fun ShelemFannedHand(
    cards: List<ShelemCard>,
    legalCardIds: Set<String>,
    selectedBuryIds: Set<String>,
    raisedCardId: String?,
    trumpSuit: ShelemSuit?,
    deckSkin: ShelemDeckSkin,
    isPersian: Boolean,
    isBuryMode: Boolean,
    canInteract: Boolean,
    onRaiseCard: (String?) -> Unit,
    onPlayCard: (String) -> Unit,
    onToggleBuryCard: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .guildNavBarSafePadding(extraBottom = 4.dp),
    ) {
        val count = cards.size
        if (count == 0) return@BoxWithConstraints

        val cardWidth = when {
            maxWidth < 360.dp -> 58.dp
            count >= 14 -> 62.dp
            else -> 68.dp
        }
        val cardHeight = cardWidth * 1.46f

        // Keep >= 60% of every card (including its center, corner index, and burial badge) unobstructed
        // so tapping any card never collides with its right-hand neighbor; smooth scroll handles 14–22 card hands.
        val horizontalPad = 12.dp
        val availW = (maxWidth - horizontalPad * 2).coerceAtLeast(240.dp)
        val rawStep = if (count <= 1) cardWidth else (availW - cardWidth) / (count - 1)
        val minReadableStep = 38.dp
        val step = rawStep.coerceIn(minReadableStep, cardWidth * 0.80f)
        val totalHandWidth = cardWidth + step * (count - 1).coerceAtLeast(0)
        val needsScroll = totalHandWidth > availW + 4.dp

        val containerModifier = if (needsScroll) {
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = horizontalPad)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad)
        }

        Box(
            modifier = containerModifier
                .height(cardHeight + 34.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .width(totalHandWidth)
                    .height(cardHeight + 32.dp),
            ) {
                cards.forEachIndexed { index, card ->
                    val isLegal = isBuryMode || (canInteract && card.id in legalCardIds)
                    val isSelectedBury = isBuryMode && card.id in selectedBuryIds
                    val isRaised = !isBuryMode && raisedCardId == card.id && isLegal
                    val centerFrac = if (count <= 1) 0f else (index.toFloat() / (count - 1)) * 2f - 1f
                    val fanRotation = (centerFrac * 6.5f).coerceIn(-8f, 8f)
                    val fanArchDp = (centerFrac * centerFrac * 10f).dp

                    var dragOffsetY by remember(card.id) { mutableFloatStateOf(0f) }

                    val targetLift = when {
                        isSelectedBury -> (-16).dp
                        isRaised -> (-24).dp
                        else -> 0.dp
                    }
                    val liftDp by animateDpAsState(
                        targetValue = targetLift,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "shelem_card_lift_${card.id}",
                    )
                    // Only single-card trick preview inflates/promotes; multi-select Widow Burial
                    // keeps exact deck z-order, normal scale, and fan angle so adjacent cards
                    // never slip underneath and remain 100% visible & tappable.
                    val scale by animateFloatAsState(
                        targetValue = if (isRaised) 1.07f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "shelem_card_scale_${card.id}",
                    )

                    val swipeModifier = if (!isBuryMode && isLegal && canInteract) {
                        Modifier.pointerInput(card.id, isLegal, canInteract) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (dragOffsetY < -64f) {
                                        haptics.cardTap()
                                        onPlayCard(card.id)
                                        onRaiseCard(null)
                                    } else if (dragOffsetY < -18f) {
                                        onRaiseCard(card.id)
                                    }
                                    dragOffsetY = 0f
                                },
                                onDragCancel = { dragOffsetY = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    dragOffsetY = (dragOffsetY + dragAmount).coerceIn(-120f, 18f)
                                },
                            )
                        }
                    } else {
                        Modifier
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = step * index, y = liftDp + fanArchDp)
                            .offset { IntOffset(0, dragOffsetY.roundToInt()) }
                            .zIndex(if (isRaised) 40f + index else index.toFloat())
                            .graphicsLayer {
                                rotationZ = if (isRaised) 0f else fanRotation
                                scaleX = scale
                                scaleY = scale
                            }
                            .then(swipeModifier)
                            .clickable(
                                enabled = canInteract && isLegal,
                                role = Role.Button,
                            ) {
                                haptics.cardTap()
                                if (isBuryMode) {
                                    onToggleBuryCard(card.id)
                                } else if (isRaised) {
                                    onPlayCard(card.id)
                                    onRaiseCard(null)
                                } else {
                                    onRaiseCard(card.id)
                                }
                            }
                            .testTag("shelem_hand_card_${card.id}"),
                    ) {
                        ShelemPlayingCard(
                            card = card,
                            deckSkin = deckSkin,
                            isPersian = isPersian,
                            width = cardWidth,
                            height = cardHeight,
                            isTrump = card.suit != null && card.suit == trumpSuit,
                            isHighlighted = isRaised,
                            isSelectedForBury = isSelectedBury,
                            isDimmed = canInteract && !isLegal,
                        )

                        if (isRaised) {
                            Surface(
                                shape = CircleShape,
                                color = ShelemPalette.LegalGlowGold,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = (-10).dp)
                                    .size(20.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = null,
                                        tint = ShelemPalette.EmeraldFeltShadow,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
