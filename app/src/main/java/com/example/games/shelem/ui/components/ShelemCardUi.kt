package com.example.games.shelem.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch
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
    isWidowPicked: Boolean = false,
    isDimmed: Boolean = false,
    compact: Boolean = false,
    showPointValues: Boolean = true,
    isOriginHighlighted: Boolean = false,
    originBadgeLabel: String? = null,
    originAccentColor: Color = ShelemPalette.FiligreeGoldBright,
) {
    val shape = remember(compact) { RoundedCornerShape(if (compact) 8.dp else 11.dp) }
    val faceBrush = remember(card.kind, deckSkin.faceTop, deckSkin.faceBottom) {
        if (card.isSpecial) {
            specialCardBrush(card.kind)
        } else {
            Brush.verticalGradient(listOf(deckSkin.faceTop, deckSkin.faceBottom))
        }
    }
    val isBoldPlayable = isHighlighted || isPlayableReady
    val showOriginBadge = isOriginHighlighted && !originBadgeLabel.isNullOrBlank()
    val borderColor = when {
        isSelectedForBury -> ShelemPalette.SelectedLiftCyan
        isHighlighted -> ShelemPalette.LegalGlowGold
        isPlayableReady -> ShelemPalette.LegalGlowGold
        // Widow cards use a non-gameplay rim: LegalGlowGold already means "legal to play",
        // so reusing it here would make one colour mean two things on the declarer's turn.
        isWidowPicked -> ShelemPalette.FiligreeGoldBright
        isOriginHighlighted && !isDimmed -> originAccentColor
        card.isSpecial -> when (card.kind) {
            ShelemCardKind.BARCODE -> ShelemPalette.BarcodeAccent
            ShelemCardKind.JOKER_RED -> ShelemPalette.JokerRedAccent
            ShelemCardKind.JOKER_BLACK -> ShelemPalette.JokerBlackAccent
            ShelemCardKind.STANDARD -> deckSkin.faceBorder
        }
        isDimmed -> ShelemPalette.UnplayableCardMutedBorder
        isTrump -> ShelemPalette.FiligreeGold
        else -> deckSkin.faceBorder
    }
    val borderWidth = when {
        isHighlighted -> 2.6.dp
        isPlayableReady -> 2.3.dp
        isSelectedForBury -> 2.2.dp
        isWidowPicked -> 1.7.dp
        isOriginHighlighted && !isDimmed -> 1.8.dp
        card.isSpecial -> 1.8.dp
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

    // Cards ALWAYS stay 100% opaque (alpha = 1f). Legal playable cards stand out via bold
    // gilded border, golden top sheen, and elevated shadow instead of fading other cards.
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
            .background(faceBrush)
            .border(borderWidth, borderColor, shape)
            .semantics { contentDescription = a11yLabel },
    ) {
        val ultraCompact = width < 44.dp
        if (card.isSpecial) {
            SpecialShelemCardContent(
                card = card,
                isPersian = isPersian,
                compact = compact || ultraCompact,
                ultraCompact = ultraCompact,
                showPointValues = showPointValues,
            )
        } else {
            StandardShelemCardContent(
                card = card,
                deckSkin = deckSkin,
                isTrump = isTrump,
                isPersian = isPersian,
                compact = compact || ultraCompact,
                ultraCompact = ultraCompact,
                hasOriginBadge = showOriginBadge,
                showPointValues = showPointValues,
            )
        }

        if (isOriginHighlighted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(originAccentColor.copy(alpha = 0.08f)),
            )
        }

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

@androidx.annotation.DrawableRes
fun shelemCardArtworkRes(card: ShelemCard): Int? = when (card.kind) {
    ShelemCardKind.BARCODE -> R.drawable.img_shelem_barcode
    ShelemCardKind.JOKER_RED -> R.drawable.img_shelem_joker_red
    ShelemCardKind.JOKER_BLACK -> R.drawable.img_shelem_joker_black
    ShelemCardKind.STANDARD -> when (card.rank) {
        ShelemRank.KING -> R.drawable.img_shelem_court_king
        ShelemRank.QUEEN -> R.drawable.img_shelem_court_queen
        ShelemRank.JACK -> R.drawable.img_shelem_court_jack
        else -> null
    }
}

@Composable
private fun BoxScope.StandardShelemCardContent(
    card: ShelemCard,
    deckSkin: ShelemDeckSkin,
    isTrump: Boolean,
    isPersian: Boolean,
    compact: Boolean,
    ultraCompact: Boolean = false,
    hasOriginBadge: Boolean = false,
    showPointValues: Boolean = true,
) {
    val suit = card.suit ?: ShelemSuit.SPADES
    val ink = if (suit.isRed) deckSkin.redSuitInk else deckSkin.blackSuitInk
    val rankLabel = card.rank?.label.orEmpty()
    val pts = card.points
    val courtPortraitRes = shelemCardArtworkRes(card)

    if (courtPortraitRes != null) {
        // Framed Persian royal miniature portrait (Shah / Bibi / Sarbaz)
        val frameInset = when {
            ultraCompact -> 3.dp
            compact -> 4.dp
            else -> 5.dp
        }
        val artShape = RoundedCornerShape(if (compact) 5.dp else 7.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(frameInset)
                .clip(artShape)
                .border(
                    width = if (isTrump) 1.3.dp else 1.dp,
                    color = if (isTrump) ShelemPalette.FiligreeGoldBright else ShelemPalette.FiligreeGold.copy(alpha = 0.68f),
                    shape = artShape,
                ),
        ) {
            Image(
                painter = painterResource(id = courtPortraitRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Subtle bottom vignette for crisp crest/score legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.62f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.34f),
                        ),
                    ),
            )
        }
    } else {
        val isAce = card.rank == ShelemRank.ACE
        // Antique gold inner parlor hairline frame for pip & Ace cards
        Canvas(modifier = Modifier.fillMaxSize()) {
            val inset = if (compact) 3.dp else 4.dp
            val insetPx = inset.toPx()
            drawRoundRect(
                color = if (isTrump || isAce) {
                    ShelemPalette.FiligreeGold.copy(alpha = if (isTrump) 0.62f else 0.50f)
                } else {
                    deckSkin.innerFrame.copy(alpha = 0.34f)
                },
                topLeft = Offset(insetPx, insetPx),
                size = Size(size.width - insetPx * 2, size.height - insetPx * 2),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = if (isTrump || isAce) 1.dp.toPx() else 0.7.dp.toPx()),
            )
            if (isAce) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension * 0.28f
                drawCircle(
                    color = ShelemPalette.FiligreeGold.copy(alpha = 0.14f),
                    radius = radius,
                    center = center,
                )
                drawCircle(
                    color = ShelemPalette.FiligreeGold.copy(alpha = 0.62f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = ink.copy(alpha = 0.25f),
                    radius = radius * 0.80f,
                    center = center,
                    style = Stroke(width = 0.6.dp.toPx()),
                )
            }
        }

        // Center ornate suit emblem for non-court cards
        Text(
            text = suit.symbol,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = when {
                    ultraCompact -> if (isAce) 18.sp else 16.sp
                    compact -> if (isAce) 24.sp else 22.sp
                    else -> if (isAce) 32.sp else 28.sp
                },
                fontWeight = FontWeight.Normal,
            ),
            color = ink.copy(alpha = 0.92f),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = if (ultraCompact) 7.dp else 0.dp),
        )
    }

    // Top-left crisp corner rank + suit (backed by translucent ivory pill on court art for instant legibility)
    Column(
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(
                start = when {
                    ultraCompact -> 2.5.dp
                    compact -> 3.5.dp
                    else -> 5.dp
                },
                top = when {
                    ultraCompact -> 2.dp
                    compact -> 3.dp
                    else -> 4.dp
                },
            )
            .then(
                if (courtPortraitRes != null) {
                    Modifier
                        .clip(RoundedCornerShape(if (ultraCompact) 4.dp else 5.dp))
                        .background(deckSkin.faceTop.copy(alpha = 0.92f))
                        .border(0.6.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.7f), RoundedCornerShape(if (ultraCompact) 4.dp else 5.dp))
                        .padding(horizontal = if (ultraCompact) 2.dp else if (compact) 2.5.dp else 3.dp, vertical = 0.5.dp)
                } else {
                    Modifier
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = rankLabel,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = when {
                    ultraCompact -> 9.5.sp
                    compact -> 12.sp
                    else -> 14.5.sp
                },
                lineHeight = when {
                    ultraCompact -> 10.sp
                    compact -> 13.sp
                    else -> 15.sp
                },
                fontWeight = FontWeight.Black,
            ),
            color = ink,
            maxLines = 1,
        )
        Text(
            text = suit.symbol,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = when {
                    ultraCompact -> 9.sp
                    compact -> 11.sp
                    else -> 13.5.sp
                },
                lineHeight = when {
                    ultraCompact -> 9.sp
                    compact -> 11.sp
                    else -> 13.5.sp
                },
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
            color = deckSkin.faceTop.copy(alpha = 0.92f),
            border = BorderStroke(0.6.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.78f)),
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

    // Scoring point pill (A=10, 10=10, 5=5) on bottom-right for instant mental math.
    // Games with different scoring (Hearts, Hokm, Haft Khabis) disable this via showPointValues.
    if (pts > 0 && !compact && showPointValues) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = ShelemPalette.FiligreeGold.copy(alpha = 0.22f),
            border = BorderStroke(0.8.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.72f)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 5.dp, bottom = 4.dp)
                .testTag("shelem_point_badge"),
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
    isPersian: Boolean,
    compact: Boolean,
    ultraCompact: Boolean = false,
    showPointValues: Boolean = true,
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
    val artRes = shelemCardArtworkRes(card)
    val frameInset = when {
        ultraCompact -> 2.5.dp
        compact -> 3.5.dp
        else -> 4.5.dp
    }
    val artShape = RoundedCornerShape(if (compact) 5.dp else 7.dp)

    // Framed illustrated card art (unified with Terraforming Mars & royal court cards)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(frameInset)
            .clip(artShape)
            .border(
                width = if (compact) 1.dp else 1.2.dp,
                color = accent.copy(alpha = 0.82f),
                shape = artShape,
            ),
    ) {
        if (artRes != null) {
            Image(
                painter = painterResource(id = artRes),
                contentDescription = titleLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Subtle top & bottom dark scrims for guaranteed badge legibility over painted artwork
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.58f),
                        0.32f to Color.Transparent,
                        0.64f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.68f),
                    ),
                ),
        )
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = ShelemPalette.EmeraldFeltShadow.copy(alpha = 0.84f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.85f)),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = if (ultraCompact) 3.dp else if (compact) 5.dp else 6.dp, start = 2.dp, end = 2.dp),
    ) {
        Text(
            text = titleLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = when {
                    ultraCompact -> 5.8.sp
                    compact -> 6.8.sp
                    else -> 8.2.sp
                },
                fontWeight = FontWeight.Black,
                letterSpacing = if (isPersian || ultraCompact) 0.sp else 0.45.sp,
            ),
            color = accent,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = if (ultraCompact) 3.dp else if (compact) 4.dp else 5.dp, vertical = 1.dp),
        )
    }

    if (showPointValues) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = ShelemPalette.EmeraldFeltShadow.copy(alpha = 0.88f),
            border = BorderStroke(0.9.dp, accent),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (ultraCompact) 3.dp else if (compact) 5.dp else 7.dp)
                .testTag("shelem_point_badge"),
        ) {
            Text(
                text = ptsLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = when {
                        ultraCompact -> 7.sp
                        compact -> 8.sp
                        else -> 9.5.sp
                    },
                    fontWeight = FontWeight.Black,
                ),
                color = accent,
                modifier = Modifier.padding(horizontal = if (ultraCompact) 3.5.dp else if (compact) 5.dp else 6.dp, vertical = 1.dp),
            )
        }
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
    widowPickedIds: Set<String> = emptySet(),
    originHighlightedIds: Set<String> = emptySet(),
    originBadgeLabel: String? = null,
    originAccentColor: Color = ShelemPalette.FiligreeGoldBright,
    showPointValues: Boolean = true,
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

        val isTwoRows = count > 9
        val topCount = if (isTwoRows) count / 2 else 0
        val bottomCount = if (isTwoRows) count - topCount else count

        val horizontalPad = 6.dp
        val availW = (maxWidth - horizontalPad * 2).coerceAtLeast(240.dp)

        val cardWidth = when {
            isTwoRows && (maxWidth < 360.dp || bottomCount >= 10) -> 62.dp
            isTwoRows -> 68.dp
            maxWidth < 360.dp -> 68.dp
            else -> 78.dp
        }
        val cardHeight = cardWidth * (if (isTwoRows) 1.38f else 1.44f)
        val rowVerticalOverlapOffset = cardHeight * 0.54f
        val targetContainerHeight = if (isTwoRows) {
            cardHeight + rowVerticalOverlapOffset + 26.dp
        } else {
            cardHeight + 32.dp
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

        val density = LocalDensity.current
        val coroutineScope = rememberCoroutineScope()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad)
                .height(containerHeight)
                .testTag(if (isTwoRows) "shelem_hand_two_rows" else "shelem_hand_single_row"),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .width(availW)
                    .height(containerHeight),
            ) {
                cards.forEachIndexed { index, card ->
                    key(card.id) {
                        val rowIndex = if (isTwoRows && index < topCount) 0 else 1
                        val rowCount = if (!isTwoRows) count else if (rowIndex == 0) topCount else bottomCount
                        val colIndex = if (!isTwoRows) index else if (rowIndex == 0) index else index - topCount

                        val rawRowStep = if (rowCount <= 1) {
                            cardWidth
                        } else {
                            (availW - cardWidth) / (rowCount - 1)
                        }
                        val minStep = if (isTwoRows) 26.dp else 34.dp
                        val rowStep = rawRowStep.coerceIn(minStep, cardWidth * 0.80f)
                        val rowTotalW = cardWidth + rowStep * (rowCount - 1).coerceAtLeast(0)
                        val rowStartX = ((availW - rowTotalW) / 2f).coerceAtLeast(0.dp)

                        val targetX = rowStartX + rowStep * colIndex
                        val rowBaseOffsetY = if (isTwoRows && rowIndex == 0) {
                            -rowVerticalOverlapOffset
                        } else {
                            0.dp
                        }

                        val isLegal = isBuryMode || (canInteract && card.id in legalCardIds)
                        val isPlayableReady = !isBuryMode && canInteract && isLegal
                        val isSelectedBury = isBuryMode && card.id in selectedBuryIds
                        val isRaised = !isBuryMode && raisedCardId == card.id && isLegal
                        val isWidowPicked = card.id in widowPickedIds

                        val centerFrac = if (rowCount <= 1) 0f else (colIndex.toFloat() / (rowCount - 1)) * 2f - 1f
                        val fanRotation = if (isTwoRows) {
                            (centerFrac * 3.0f).coerceIn(-4f, 4f)
                        } else {
                            (centerFrac * 6.5f).coerceIn(-8f, 8f)
                        }
                        val fanArchDp = if (isTwoRows) {
                            (centerFrac * centerFrac * 4.5f).dp
                        } else {
                            (centerFrac * centerFrac * 9.5f).dp
                        }

                        val targetLift = when {
                            isSelectedBury -> (-14).dp
                            isRaised -> (-24).dp
                            isPlayableReady && hasSubsetFilter -> (-6).dp
                            else -> 0.dp
                        }

                        val targetXPx = with(density) { targetX.toPx() }
                        val targetYPx = with(density) { (rowBaseOffsetY + targetLift + fanArchDp).toPx() }
                        val targetRot = if (isRaised) 0f else fanRotation
                        val targetScale = if (isRaised) 1.07f else 1f

                        // Zero-recomposition GPU-layer Animatables: every hand reflow, Hokm auto-resort,
                        // card raise, and swipe drag reads `.value` ONLY inside `graphicsLayer { ... }`,
                        // eliminating 60-120fps recomposition and relayout of all 10-16 playing cards.
                        val animXPx = remember(card.id) { Animatable(targetXPx) }
                        val animYPx = remember(card.id) { Animatable(targetYPx) }
                        val animRot = remember(card.id) { Animatable(targetRot) }
                        val animScale = remember(card.id) { Animatable(targetScale) }
                        val dragOffsetYPx = remember(card.id) { Animatable(0f) }

                        LaunchedEffect(targetXPx, targetYPx, targetRot, targetScale) {
                            launch {
                                animXPx.animateTo(
                                    targetValue = targetXPx,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                                )
                            }
                            launch {
                                animYPx.animateTo(
                                    targetValue = targetYPx,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                                )
                            }
                            launch {
                                animRot.animateTo(
                                    targetValue = targetRot,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                                )
                            }
                            launch {
                                animScale.animateTo(
                                    targetValue = targetScale,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                                )
                            }
                        }

                        val cardInteraction = remember(card.id) { MutableInteractionSource() }
                        val isCardPressed by cardInteraction.collectIsPressedAsState()
                        val pressScale = remember(card.id) { Animatable(1f) }
                        LaunchedEffect(isCardPressed, canInteract, isLegal) {
                            pressScale.animateTo(
                                targetValue = if (isCardPressed && canInteract && isLegal) 0.955f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessHigh,
                                ),
                            )
                        }

                        val swipeModifier = if (!isBuryMode && isLegal && canInteract) {
                            Modifier.pointerInput(card.id, isLegal, canInteract) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        val finalDrag = dragOffsetYPx.value
                                        if (finalDrag < -58f) {
                                            haptics.cardTap()
                                            onPlayCard(card.id)
                                            onRaiseCard(null)
                                        } else if (finalDrag < -16f) {
                                            onRaiseCard(card.id)
                                        }
                                        coroutineScope.launch {
                                            dragOffsetYPx.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMedium,
                                                ),
                                            )
                                        }
                                    },
                                    onDragCancel = {
                                        coroutineScope.launch {
                                            dragOffsetYPx.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMedium,
                                                ),
                                            )
                                        }
                                    },
                                    onVerticalDrag = { _, dragAmount ->
                                        val nextDrag = (dragOffsetYPx.value + dragAmount).coerceIn(-128f, 16f)
                                        coroutineScope.launch {
                                            dragOffsetYPx.snapTo(nextDrag)
                                        }
                                    },
                                )
                            }
                        } else {
                            Modifier
                        }

                        val cardZOrder = when {
                            isRaised -> 90f + index
                            isTwoRows && rowIndex == 0 -> colIndex.toFloat()
                            isTwoRows -> 30f + colIndex.toFloat()
                            else -> index.toFloat()
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .zIndex(cardZOrder)
                                .graphicsLayer {
                                    val dragY = dragOffsetYPx.value
                                    val dragTilt = (dragY / -128f).coerceIn(0f, 1f) * -8f
                                    val s = animScale.value * pressScale.value
                                    translationX = animXPx.value
                                    translationY = animYPx.value + dragY
                                    rotationZ = animRot.value
                                    rotationX = dragTilt
                                    cameraDistance = 14f * density.density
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
                                isWidowPicked = isWidowPicked,
                                isDimmed = canInteract && !isLegal,
                                compact = isTwoRows && cardWidth < 64.dp,
                                showPointValues = showPointValues,
                                isOriginHighlighted = card.id in originHighlightedIds,
                                originBadgeLabel = originBadgeLabel,
                                originAccentColor = originAccentColor,
                            )

                            if (isWidowPicked) {
                                // Small widow badge: these cards joined the hand from the dealt widow.
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ShelemPalette.FiligreeGoldBright,
                                    border = BorderStroke(0.7.dp, ShelemPalette.EmeraldFeltShadow.copy(alpha = 0.65f)),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 3.dp, y = (-5).dp)
                                        .testTag("shelem_widow_badge_${card.id}"),
                                ) {
                                    Text(
                                        text = if (isPersian) "ز" else "W",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = if (isTwoRows) 8.sp else 9.sp,
                                            fontWeight = FontWeight.Black,
                                        ),
                                        color = ShelemPalette.EmeraldFeltShadow,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp),
                                    )
                                }
                            }

                            if (isRaised) {
                                val bobTransition = rememberInfiniteTransition(label = "raised_chevron_bob_${card.id}")
                                val bobYState = bobTransition.animateFloat(
                                    initialValue = with(density) { (-10).dp.toPx() },
                                    targetValue = with(density) { (-14.5).dp.toPx() },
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
                                        .graphicsLayer { translationY = bobYState.value }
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
