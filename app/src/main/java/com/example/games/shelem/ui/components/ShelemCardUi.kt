package com.example.games.shelem.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    isPlayableReady: Boolean = false,
    isSelectedForBury: Boolean = false,
    isDimmed: Boolean = false,
    compact: Boolean = false,
    isOriginHighlighted: Boolean = false,
    originBadgeLabel: String? = null,
    originAccentColor: Color = ShelemPalette.FiligreeGoldBright,
) {
    val shape = RoundedCornerShape(if (compact) 8.dp else 11.dp)
    val isBoldPlayable = isHighlighted || isPlayableReady
    val showOriginBadge = isOriginHighlighted && !originBadgeLabel.isNullOrBlank()
    val borderColor = when {
        isSelectedForBury -> ShelemPalette.SelectedLiftCyan
        isHighlighted -> ShelemPalette.LegalGlowGold
        isPlayableReady -> ShelemPalette.LegalGlowGold
        isOriginHighlighted && !isDimmed -> originAccentColor
        isDimmed -> ShelemPalette.UnplayableCardMutedBorder
        card.isSpecial -> ShelemPalette.FiligreeGold
        isTrump -> ShelemPalette.FiligreeGold
        else -> deckSkin.faceBorder
    }
    val borderWidth = when {
        isHighlighted -> 2.6.dp
        isPlayableReady -> 2.3.dp
        isSelectedForBury -> 2.2.dp
        isOriginHighlighted && !isDimmed -> 1.8.dp
        card.isSpecial -> 1.5.dp
        isDimmed -> 0.9.dp
        else -> 1.1.dp
    }
    val shadowElev = when {
        isHighlighted -> 12.dp
        isPlayableReady -> 9.dp
        isSelectedForBury -> 8.dp
        isOriginHighlighted && !isDimmed -> 6.dp
        isDimmed -> 2.dp
        else -> 4.dp
    }
    val shadowTint = if (isBoldPlayable) ShelemPalette.PlayableCardGlowShadow else ShelemPalette.CardShadow

    val a11yLabel = if (isPersian) card.accessibilityLabelFa else card.accessibilityLabelEn

    // Cards ALWAYS stay 100% opaque (alpha = 1f). All standard AND special cards share the exact
    // same luxury ivory/deck stock so Jokers and Barcode feel native to the deck.
    Box(
        modifier = modifier
            .size(width = width, height = height)
            .shadow(
                elevation = shadowElev,
                shape = shape,
                ambientColor = shadowTint,
                spotColor = shadowTint,
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(deckSkin.faceTop, deckSkin.faceBottom)),
            )
            .border(borderWidth, borderColor, shape)
            .semantics { contentDescription = a11yLabel },
    ) {
        if (card.isSpecial) {
            SpecialShelemCardContent(
                card = card,
                deckSkin = deckSkin,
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
                hasOriginBadge = showOriginBadge,
            )
        }

        if (isOriginHighlighted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(originAccentColor.copy(alpha = 0.08f)),
            )
        }

        // Opaque darker shade overlay on unplayable cards — animated strictly in GPU graphicsLayer
        // so turn changes never force 13 simultaneous per-frame card recompositions.
        val isDarkOverlayTarget = isDimmed && !isSelectedForBury && !isBoldPlayable
        val unplayableScrimAlphaState = animateFloatAsState(
            targetValue = if (isDarkOverlayTarget) 0.36f else 0f,
            animationSpec = tween(durationMillis = 140),
            label = "card_unplayable_scrim_${card.id}",
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = unplayableScrimAlphaState.value }
                .background(ShelemPalette.UnplayableCardScrim)
                .then(
                    if (isDarkOverlayTarget) {
                        Modifier.testTag("card_dark_overlay_${card.id}")
                    } else {
                        Modifier
                    },
                ),
        )

        // Bold luminous gold top glint bar on legal playable cards
        if (isBoldPlayable && !isSelectedForBury) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                ShelemPalette.LegalGlowGold.copy(alpha = 0.25f),
                                ShelemPalette.PlayableCardTopSheen,
                                ShelemPalette.LegalGlowGold.copy(alpha = 0.25f),
                            ),
                        ),
                    ),
            )
        }

        if (showOriginBadge) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ShelemPalette.EmeraldFeltShadow.copy(alpha = 0.90f),
                border = BorderStroke(0.9.dp, originAccentColor),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = if (compact) 2.5.dp else 3.5.dp, end = if (compact) 2.5.dp else 3.5.dp)
                    .testTag("card_origin_badge_${card.id}"),
            ) {
                Text(
                    text = originBadgeLabel.orEmpty(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 6.5.sp else 7.5.sp,
                        lineHeight = if (compact) 8.sp else 9.sp,
                        fontWeight = FontWeight.Black,
                    ),
                    color = originAccentColor,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = if (compact) 3.dp else 4.dp, vertical = 1.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = isSelectedForBury,
            enter = scaleIn(
                initialScale = 0.45f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            ) + fadeIn(tween(120)),
            exit = scaleOut(targetScale = 0.5f, animationSpec = tween(100)) + fadeOut(tween(100)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 3.dp),
        ) {
            Box(
                modifier = Modifier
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

@Composable
private fun BoxScope.StandardShelemCardContent(
    card: ShelemCard,
    deckSkin: ShelemDeckSkin,
    isTrump: Boolean,
    isPersian: Boolean,
    compact: Boolean,
    hasOriginBadge: Boolean = false,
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

    // Trump indicator dot on top-right (shifted down neatly if an origin badge occupies the top-right corner)
    if (isTrump) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(
                    top = when {
                        hasOriginBadge && compact -> 15.dp
                        hasOriginBadge -> 18.dp
                        else -> 5.dp
                    },
                    end = 5.dp,
                )
                .size(if (compact) 5.dp else 7.dp)
                .clip(CircleShape)
                .background(ShelemPalette.FiligreeGoldBright),
        )
    }
}

@Composable
private fun BoxScope.SpecialShelemCardContent(
    card: ShelemCard,
    deckSkin: ShelemDeckSkin,
    isPersian: Boolean,
    compact: Boolean,
) {
    val artRes = when (card.kind) {
        ShelemCardKind.BARCODE -> R.drawable.img_shelem_barcode
        ShelemCardKind.JOKER_RED -> R.drawable.img_shelem_joker_red
        ShelemCardKind.JOKER_BLACK -> R.drawable.img_shelem_joker_black
        ShelemCardKind.STANDARD -> R.drawable.img_shelem_joker_black
    }
    val ink = when (card.kind) {
        ShelemCardKind.JOKER_RED -> deckSkin.redSuitInk
        ShelemCardKind.BARCODE -> ShelemPalette.BarcodeBg
        ShelemCardKind.JOKER_BLACK -> deckSkin.blackSuitInk
        ShelemCardKind.STANDARD -> deckSkin.blackSuitInk
    }
    val suitedJokerSuit = card.suit
    val cornerCode = when {
        suitedJokerSuit != null && (card.kind == ShelemCardKind.JOKER_BLACK || card.kind == ShelemCardKind.JOKER_RED) ->
            if (isPersian) "۰" else "0"
        card.kind == ShelemCardKind.BARCODE -> "BC"
        card.kind == ShelemCardKind.JOKER_RED -> "JK"
        card.kind == ShelemCardKind.JOKER_BLACK -> "JK"
        else -> ""
    }
    val cornerSymbol = when {
        suitedJokerSuit != null && (card.kind == ShelemCardKind.JOKER_BLACK || card.kind == ShelemCardKind.JOKER_RED) ->
            suitedJokerSuit.symbol
        card.kind == ShelemCardKind.BARCODE -> "❖"
        card.kind == ShelemCardKind.JOKER_RED -> "★"
        card.kind == ShelemCardKind.JOKER_BLACK -> "★"
        else -> ""
    }
    val bottomBadgeLabel = when {
        suitedJokerSuit != null && (card.kind == ShelemCardKind.JOKER_BLACK || card.kind == ShelemCardKind.JOKER_RED) -> "JK"
        isPersian -> "+${ShelemStringBundle(true).digits(card.points)}"
        else -> "+${card.points}"
    }

    // Exact same framed Persian miniature artwork inset as King / Queen / Jack court cards
    val frameInset = if (compact) 4.dp else 5.dp
    val frameShape = RoundedCornerShape(if (compact) 5.dp else 7.dp)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(frameInset)
            .clip(frameShape)
            .border(
                width = 1.1.dp,
                color = ShelemPalette.FiligreeGoldBright,
                shape = frameShape,
            ),
    ) {
        Image(
            painter = painterResource(id = artRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }

    // Matching top-left translucent ivory corner index pill (identifies card cleanly even in a tight fan)
    Column(
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(start = if (compact) 3.dp else 5.dp, top = if (compact) 3.dp else 4.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(deckSkin.faceTop.copy(alpha = 0.93f))
            .border(0.6.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.78f), RoundedCornerShape(5.dp))
            .padding(horizontal = if (compact) 2.dp else 3.dp, vertical = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = cornerCode,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = if (compact) 9.5.sp else 11.sp,
                lineHeight = if (compact) 10.sp else 11.5.sp,
                fontWeight = FontWeight.Black,
            ),
            color = ink,
            maxLines = 1,
        )
        Text(
            text = cornerSymbol,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = if (compact) 9.5.sp else 11.sp,
                lineHeight = if (compact) 10.sp else 11.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = ink,
            maxLines = 1,
        )
    }

    // Matching bottom-right scoring point pill (+15 / +20 / +25) or JK badge on warm ivory crest
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = deckSkin.faceTop.copy(alpha = 0.94f),
        border = BorderStroke(0.8.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.85f)),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = if (compact) 3.dp else 5.dp, bottom = if (compact) 3.dp else 4.dp),
    ) {
        Text(
            text = bottomBadgeLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compact) 7.5.sp else 8.5.sp,
                fontWeight = FontWeight.Black,
            ),
            color = ink,
            modifier = Modifier.padding(horizontal = if (compact) 3.5.dp else 4.5.dp, vertical = 1.dp),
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
 * Ergonomic adaptive hand tray with:
 * - **Automatic Two-Row Layout (`> 9` cards)**: Splits large hands (Widow Burial, 3P/4P/5P opening)
 *   into two balanced, unclipped rows so every card's rank, suit, and burial badge is visible at once.
 * - **Smooth Auto-Sort Slide Animation**: Every card is keyed by `card.id` and interpolates X, Y,
 *   and rotation via gentle springs whenever auto-sorting runs, widow cards join/leave, or the hand
 *   transitions smoothly from 2 rows down to 1 curved fan.
 * - **Bold Playable Cards (Zero Transparency)**: All cards remain 100% opaque; playable cards gain
 *   a bold gilded border, top sheen, elevated shadow, and confident ready-stance micro-lift.
 * - **Tap to raise, tap again or swipe up to play** + **In-deck Widow Burial lift**
 * - Automatic [guildNavBarSafePadding] so 3-button Android navigation bars never cover cards.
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
    originHighlightedIds: Set<String> = emptySet(),
    originBadgeLabel: String? = null,
    originAccentColor: Color = ShelemPalette.FiligreeGoldBright,
) {
    val haptics = rememberBoardHaptics()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .guildNavBarSafePadding(extraBottom = 4.dp),
    ) {
        val count = cards.size
        if (count == 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .testTag("shelem_hand_empty"),
            )
            return@BoxWithConstraints
        }

        val numRows = when {
            count > 16 -> 3
            count > 9 -> 2
            else -> 1
        }
        val isMultiRow = numRows > 1
        val row0Count = when (numRows) {
            3 -> count / 3
            2 -> count / 2
            else -> 0
        }
        val row1Count = when (numRows) {
            3 -> (count - row0Count) / 2
            2 -> count - row0Count
            else -> 0
        }
        val row2Count = when (numRows) {
            3 -> count - row0Count - row1Count
            else -> count
        }

        val horizontalPad = 10.dp
        val availW = (maxWidth - horizontalPad * 2).coerceAtLeast(240.dp)

        val cardWidth = when {
            numRows == 3 && maxWidth < 360.dp -> 46.dp
            numRows == 3 -> 50.dp
            numRows == 2 && (maxWidth < 360.dp || row1Count >= 10) -> 52.dp
            numRows == 2 -> 58.dp
            maxWidth < 360.dp -> 58.dp
            else -> 66.dp
        }
        val cardHeight = cardWidth * when (numRows) {
            3 -> 1.36f
            2 -> 1.40f
            else -> 1.46f
        }
        val rowVerticalOverlapOffset = cardHeight * if (numRows == 3) 0.47f else 0.56f
        val targetContainerHeight = when (numRows) {
            3 -> cardHeight + rowVerticalOverlapOffset * 2 + 24.dp
            2 -> cardHeight + rowVerticalOverlapOffset + 28.dp
            else -> cardHeight + 34.dp
        }
        val containerHeight by animateDpAsState(
            targetValue = targetContainerHeight,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "shelem_hand_container_h",
        )

        val hasSubsetFilter = !isBuryMode && canInteract && legalCardIds.isNotEmpty() && legalCardIds.size < count

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad)
                .height(containerHeight)
                .testTag(
                    when (numRows) {
                        3 -> "shelem_hand_three_rows"
                        2 -> "shelem_hand_two_rows"
                        else -> "shelem_hand_single_row"
                    },
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .width(availW)
                    .height(containerHeight),
            ) {
                cards.forEachIndexed { index, card ->
                    key(card.id) {
                        val rowIndex = when (numRows) {
                            3 -> when {
                                index < row0Count -> 0
                                index < row0Count + row1Count -> 1
                                else -> 2
                            }
                            2 -> if (index < row0Count) 0 else 1
                            else -> 0
                        }
                        val rowCount = when (numRows) {
                            3 -> when (rowIndex) {
                                0 -> row0Count
                                1 -> row1Count
                                else -> row2Count
                            }
                            2 -> if (rowIndex == 0) row0Count else row1Count
                            else -> count
                        }
                        val colIndex = when (numRows) {
                            3 -> when (rowIndex) {
                                0 -> index
                                1 -> index - row0Count
                                else -> index - row0Count - row1Count
                            }
                            2 -> if (rowIndex == 0) index else index - row0Count
                            else -> index
                        }

                        val rawRowStep = if (rowCount <= 1) {
                            cardWidth
                        } else {
                            (availW - cardWidth) / (rowCount - 1)
                        }
                        val minStep = when (numRows) {
                            3 -> 20.dp
                            2 -> 24.dp
                            else -> 32.dp
                        }
                        val rowStep = rawRowStep.coerceIn(minStep, cardWidth * 0.80f)
                        val rowTotalW = cardWidth + rowStep * (rowCount - 1).coerceAtLeast(0)
                        val rowStartX = ((availW - rowTotalW) / 2f).coerceAtLeast(0.dp)

                        val targetX = rowStartX + rowStep * colIndex
                        val rowsFromBottom = (numRows - 1) - rowIndex
                        val rowBaseOffsetY = -rowVerticalOverlapOffset * rowsFromBottom

                        val isLegal = isBuryMode || (canInteract && card.id in legalCardIds)
                        val isPlayableReady = !isBuryMode && canInteract && isLegal
                        val isSelectedBury = isBuryMode && card.id in selectedBuryIds
                        val isRaised = !isBuryMode && raisedCardId == card.id && isLegal

                        val centerFrac = if (rowCount <= 1) 0f else (colIndex.toFloat() / (rowCount - 1)) * 2f - 1f
                        val fanRotation = when (numRows) {
                            3 -> (centerFrac * 2.2f).coerceIn(-3f, 3f)
                            2 -> (centerFrac * 3.0f).coerceIn(-4f, 4f)
                            else -> (centerFrac * 6.5f).coerceIn(-8f, 8f)
                        }
                        val fanArchDp = when (numRows) {
                            3 -> (centerFrac * centerFrac * 2.5f).dp
                            2 -> (centerFrac * centerFrac * 4.5f).dp
                            else -> (centerFrac * centerFrac * 9.5f).dp
                        }

                        val dragOffsetYState = remember(card.id) { mutableFloatStateOf(0f) }

                        val targetLift = when {
                            isSelectedBury -> (-14).dp
                            isRaised -> (-24).dp
                            isPlayableReady && hasSubsetFilter -> (-6).dp
                            else -> 0.dp
                        }

                        // Deferred State reads (read strictly inside offset lambda & graphicsLayer) so
                        // fanning, raising, dragging, and sorting NEVER recompose ShelemPlayingCard per frame!
                        val animXState = animateDpAsState(
                            targetValue = targetX,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "shelem_card_x_${card.id}",
                        )
                        val animYState = animateDpAsState(
                            targetValue = rowBaseOffsetY + targetLift + fanArchDp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "shelem_card_y_${card.id}",
                        )
                        val animRotState = animateFloatAsState(
                            targetValue = if (isRaised) 0f else fanRotation,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "shelem_card_rot_${card.id}",
                        )
                        // Only single-card trick preview inflates/promotes; multi-select Widow Burial
                        // keeps exact deck z-order, normal scale, and fan angle so adjacent cards
                        // never slip underneath and remain 100% visible & tappable.
                        val scaleState = animateFloatAsState(
                            targetValue = if (isRaised) 1.07f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "shelem_card_scale_${card.id}",
                        )

                        val swipeModifier = if (!isBuryMode && isLegal && canInteract) {
                            Modifier.pointerInput(card.id, isLegal, canInteract) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        val finalDrag = dragOffsetYState.floatValue
                                        if (finalDrag < -64f) {
                                            haptics.cardTap()
                                            onPlayCard(card.id)
                                            onRaiseCard(null)
                                        } else if (finalDrag < -18f) {
                                            onRaiseCard(card.id)
                                        }
                                        dragOffsetYState.floatValue = 0f
                                    },
                                    onDragCancel = { dragOffsetYState.floatValue = 0f },
                                    onVerticalDrag = { _, dragAmount ->
                                        dragOffsetYState.floatValue = (dragOffsetYState.floatValue + dragAmount).coerceIn(-120f, 18f)
                                    },
                                )
                            }
                        } else {
                            Modifier
                        }

                        val cardZOrder = when {
                            isRaised -> 120f + index
                            isMultiRow -> rowIndex * 30f + colIndex.toFloat()
                            else -> index.toFloat()
                        }

                        val cardInteraction = remember(card.id) { MutableInteractionSource() }
                        val isCardPressed by cardInteraction.collectIsPressedAsState()
                        val pressScaleState = animateFloatAsState(
                            targetValue = if (isCardPressed && canInteract && isLegal) 0.955f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessHigh,
                            ),
                            label = "shelem_card_press_${card.id}",
                        )

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset {
                                    IntOffset(
                                        x = animXState.value.roundToPx(),
                                        y = animYState.value.roundToPx() + dragOffsetYState.floatValue.roundToInt(),
                                    )
                                }
                                .zIndex(cardZOrder)
                                .graphicsLayer {
                                    val s = scaleState.value * pressScaleState.value
                                    rotationZ = animRotState.value
                                    scaleX = s
                                    scaleY = s
                                }
                                .then(swipeModifier)
                                .clickable(
                                    interactionSource = cardInteraction,
                                    indication = null,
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
                                isPlayableReady = isPlayableReady && hasSubsetFilter,
                                isSelectedForBury = isSelectedBury,
                                isDimmed = canInteract && !isLegal,
                                compact = isMultiRow,
                                isOriginHighlighted = card.id in originHighlightedIds,
                                originBadgeLabel = originBadgeLabel,
                                originAccentColor = originAccentColor,
                            )

                            if (isRaised) {
                                val bobTransition = rememberInfiniteTransition(label = "raised_chevron_bob_${card.id}")
                                val bobY by bobTransition.animateFloat(
                                    initialValue = -10f,
                                    targetValue = -14.5f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(560, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse,
                                    ),
                                    label = "raised_chevron_y_${card.id}",
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = ShelemPalette.LegalGlowGold,
                                    shadowElevation = 5.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .offset(y = bobY.dp)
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
}
