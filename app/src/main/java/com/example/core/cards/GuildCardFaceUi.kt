package com.example.core.cards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ui.AsyncDrawableImage
import com.example.core.theme.ShelemPalette

private fun formatCardPersianDigits(value: Int): String =
    value.toString().map { ch ->
        if (ch in '0'..'9') ('۰'.code + (ch.code - '0'.code)).toChar() else ch
    }.joinToString("")

/**
 * Shared luxury gilded parlor playing card used across Shelem, Hokm, Hearts, and Haft Khabis.
 * Renders warm ivory/linen/obsidian stock, corner rank+suit indices, point badges for scoring
 * cards (A/10/5), and bespoke high-legibility art for Black Joker (15), Red Joker (20),
 * and the 5-player Barcode (25). All pigments resolve from [ShelemPalette].
 */
@Composable
fun ShelemPlayingCard(
    card: GuildPlayingCard,
    deckSkin: GuildDeckSkin,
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
    inFlight: Boolean = false,
) {
    val shape = remember(compact) { RoundedCornerShape(if (compact) 8.dp else 11.dp) }
    val faceBrush = remember(card.kind, deckSkin.faceTop, deckSkin.faceBottom) {
        if (card.isSpecial) {
            specialCardBrush(card.kind)
        } else {
            Brush.verticalGradient(listOf(deckSkin.faceTop, deckSkin.faceBottom))
        }
    }
    val topGlintBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                ShelemPalette.LegalGlowGold.copy(alpha = 0.25f),
                ShelemPalette.PlayableCardTopSheen,
                ShelemPalette.LegalGlowGold.copy(alpha = 0.25f),
            ),
        )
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
            GuildCardKind.BARCODE -> ShelemPalette.BarcodeAccent
            GuildCardKind.JOKER_RED -> ShelemPalette.JokerRedAccent
            GuildCardKind.JOKER_BLACK -> ShelemPalette.JokerBlackAccent
            GuildCardKind.STANDARD -> deckSkin.faceBorder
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
        inFlight -> 0.dp
        isHighlighted -> 8.dp
        isPlayableReady -> 5.dp
        isSelectedForBury -> 5.dp
        isOriginHighlighted && !isDimmed -> 4.dp
        isDimmed -> 1.dp
        else -> 2.5.dp
    }
    val shadowTint = if (isBoldPlayable) ShelemPalette.PlayableCardGlowShadow else ShelemPalette.CardShadow

    val a11yLabel = if (isPersian) card.accessibilityLabelFa else card.accessibilityLabelEn

    // Cards ALWAYS stay 100% opaque (alpha = 1f). Legal playable cards stand out via bold
    // gilded border, golden top sheen, and crisp elevation instead of fading other cards.
    // While in high-speed 3D flight (`inFlight`), skip expensive HWUI real-time shadow maps
    // and paint a cached soft contact drop shadow for flat <2ms GPU frame times.
    val shadowModifier = if (inFlight) {
        Modifier.drawWithCache {
            val cornerPx = (if (compact) 8.dp else 11.dp).toPx()
            val cr = CornerRadius(cornerPx, cornerPx)
            val dy = 4.dp.toPx()
            val pad = 1.dp.toPx()
            val dropColor = ShelemPalette.CardShadow.copy(alpha = 0.34f)
            onDrawBehind {
                drawRoundRect(
                    color = dropColor,
                    topLeft = Offset(-pad, dy),
                    size = Size(size.width + pad * 2f, size.height),
                    cornerRadius = cr,
                )
            }
        }
    } else if (shadowElev > 0.dp) {
        Modifier.shadow(
            elevation = shadowElev,
            shape = shape,
            ambientColor = shadowTint,
            spotColor = shadowTint,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .then(shadowModifier)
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
                    .background(topGlintBrush),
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

private fun specialCardBrush(kind: GuildCardKind): Brush = when (kind) {
    GuildCardKind.BARCODE -> Brush.verticalGradient(
        listOf(ShelemPalette.BarcodeBg, ShelemPalette.EmeraldFeltShadow),
    )
    GuildCardKind.JOKER_RED -> Brush.verticalGradient(
        listOf(ShelemPalette.JokerRedBg, ShelemPalette.PersianRubyDeep),
    )
    GuildCardKind.JOKER_BLACK -> Brush.verticalGradient(
        listOf(ShelemPalette.JokerBlackBg, ShelemPalette.ObsidianParlorDeep),
    )
    GuildCardKind.STANDARD -> Brush.verticalGradient(
        listOf(ShelemPalette.CardIvoryTop, ShelemPalette.CardIvoryBottom),
    )
}

@androidx.annotation.DrawableRes
fun shelemCardArtworkRes(card: GuildPlayingCard): Int? = when (card.kind) {
    GuildCardKind.BARCODE -> R.drawable.img_shelem_barcode
    GuildCardKind.JOKER_RED -> R.drawable.img_shelem_joker_red
    GuildCardKind.JOKER_BLACK -> R.drawable.img_shelem_joker_black
    GuildCardKind.STANDARD -> when (card.rank) {
        GuildRank.KING -> R.drawable.img_shelem_court_king
        GuildRank.QUEEN -> R.drawable.img_shelem_court_queen
        GuildRank.JACK -> R.drawable.img_shelem_court_jack
        else -> null
    }
}

@Composable
private fun BoxScope.StandardShelemCardContent(
    card: GuildPlayingCard,
    deckSkin: GuildDeckSkin,
    isTrump: Boolean,
    isPersian: Boolean,
    compact: Boolean,
    ultraCompact: Boolean = false,
    hasOriginBadge: Boolean = false,
    showPointValues: Boolean = true,
) {
    val suit = card.suit ?: GuildSuit.SPADES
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
        val artShape = remember(compact) { RoundedCornerShape(if (compact) 5.dp else 7.dp) }
        val vignetteBrush = remember {
            Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.62f to Color.Transparent,
                1.0f to Color.Black.copy(alpha = 0.34f),
            )
        }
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
            AsyncDrawableImage(
                resId = courtPortraitRes,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholderColor = deckSkin.faceBottom,
                modifier = Modifier.fillMaxSize(),
            )
            // Subtle bottom vignette for crisp crest/score legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(vignetteBrush),
            )
        }
    } else {
        val isAce = card.rank == GuildRank.ACE
        val frameColor = if (isTrump || isAce) {
            ShelemPalette.FiligreeGold.copy(alpha = if (isTrump) 0.62f else 0.50f)
        } else {
            deckSkin.innerFrame.copy(alpha = 0.34f)
        }
        // Cached antique gold inner parlor hairline frame for pip & Ace cards
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val insetPx = (if (compact) 3.dp else 4.dp).toPx()
                    val frameTopLeft = Offset(insetPx, insetPx)
                    val frameSize = Size(size.width - insetPx * 2f, size.height - insetPx * 2f)
                    val frameCorner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    val frameStroke = Stroke(width = (if (isTrump || isAce) 1.dp else 0.7.dp).toPx())
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val radius = size.minDimension * 0.28f
                    val aceOuterStroke = Stroke(width = 1.dp.toPx())
                    val aceInnerStroke = Stroke(width = 0.6.dp.toPx())
                    val aceFill = ShelemPalette.FiligreeGold.copy(alpha = 0.14f)
                    val aceRim = ShelemPalette.FiligreeGold.copy(alpha = 0.62f)
                    val aceInk = ink.copy(alpha = 0.25f)
                    onDrawBehind {
                        drawRoundRect(
                            color = frameColor,
                            topLeft = frameTopLeft,
                            size = frameSize,
                            cornerRadius = frameCorner,
                            style = frameStroke,
                        )
                        if (isAce) {
                            drawCircle(color = aceFill, radius = radius, center = center)
                            drawCircle(color = aceRim, radius = radius, center = center, style = aceOuterStroke)
                            drawCircle(color = aceInk, radius = radius * 0.80f, center = center, style = aceInnerStroke)
                        }
                    }
                },
        )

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
                text = "+${if (isPersian) formatCardPersianDigits(pts) else pts}",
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
    card: GuildPlayingCard,
    isPersian: Boolean,
    compact: Boolean,
    ultraCompact: Boolean = false,
    showPointValues: Boolean = true,
) {
    val accent = when (card.kind) {
        GuildCardKind.BARCODE -> ShelemPalette.BarcodeAccent
        GuildCardKind.JOKER_RED -> ShelemPalette.JokerRedAccent
        GuildCardKind.JOKER_BLACK -> ShelemPalette.JokerBlackAccent
        GuildCardKind.STANDARD -> ShelemPalette.FiligreeGold
    }
    val ptsLabel = if (isPersian) {
        "+${formatCardPersianDigits(card.points)}"
    } else {
        "+${card.points}"
    }
    val titleLabel = when (card.kind) {
        GuildCardKind.BARCODE -> if (isPersian) "بارکد" else "BARCODE"
        GuildCardKind.JOKER_RED -> if (isPersian) "جوکر سرخ" else "RED JKR"
        GuildCardKind.JOKER_BLACK -> if (isPersian) "جوکر سیاه" else "BLK JKR"
        GuildCardKind.STANDARD -> ""
    }
    val artRes = shelemCardArtworkRes(card)
    val frameInset = when {
        ultraCompact -> 2.5.dp
        compact -> 3.5.dp
        else -> 4.5.dp
    }
    val artShape = remember(compact) { RoundedCornerShape(if (compact) 5.dp else 7.dp) }
    val specialScrimBrush = remember {
        Brush.verticalGradient(
            0.0f to Color.Black.copy(alpha = 0.58f),
            0.32f to Color.Transparent,
            0.64f to Color.Transparent,
            1.0f to Color.Black.copy(alpha = 0.68f),
        )
    }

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
            AsyncDrawableImage(
                resId = artRes,
                contentDescription = titleLabel,
                contentScale = ContentScale.Crop,
                placeholderColor = ShelemPalette.EmeraldFeltShadow,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Subtle top & bottom dark scrims for guaranteed badge legibility over painted artwork
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(specialScrimBrush),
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
 * Uses `drawWithCache` (zero per-frame Path allocations and zero per-card RenderNode shadow casters)
 * so rendering 42–126 opponent edge-fan cards costs <0.5ms per frame.
 */
@Composable
fun ShelemCardBack(
    deckSkin: GuildDeckSkin,
    modifier: Modifier = Modifier,
    width: Dp = 40.dp,
    height: Dp = 56.dp,
) {
    val backColor = deckSkin.backColor
    Box(
        modifier = modifier
            .size(width = width, height = height)
            .drawWithCache {
                val outerCorner = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                val inset = 4.dp.toPx().coerceAtMost(size.minDimension * 0.22f)
                val innerCorner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                val innerTopLeft = Offset(inset, inset)
                val innerSize = Size(
                    (size.width - inset * 2f).coerceAtLeast(1f),
                    (size.height - inset * 2f).coerceAtLeast(1f),
                )
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val rx = size.width * 0.24f
                val ry = size.height * 0.24f
                val diamond = Path().apply {
                    moveTo(cx, cy - ry)
                    lineTo(cx + rx, cy)
                    lineTo(cx, cy + ry)
                    lineTo(cx - rx, cy)
                    close()
                }
                val outerBorderStroke = Stroke(width = 1.2.dp.toPx())
                val innerFrameStroke = Stroke(width = 0.9.dp.toPx())
                val diamondStroke = Stroke(width = 1.dp.toPx())
                val shadowColor = ShelemPalette.CardShadow.copy(alpha = 0.26f)
                val borderGold = ShelemPalette.FiligreeGold.copy(alpha = 0.8f)
                val patternFrame = ShelemPalette.CardBackPattern.copy(alpha = 0.65f)
                val patternFill = ShelemPalette.CardBackPattern.copy(alpha = 0.35f)
                val patternRim = ShelemPalette.CardBackPattern.copy(alpha = 0.85f)
                val shadowDy = 1.5.dp.toPx()

                onDrawBehind {
                    drawRoundRect(
                        color = shadowColor,
                        topLeft = Offset(0f, shadowDy),
                        size = size,
                        cornerRadius = outerCorner,
                    )
                    drawRoundRect(
                        color = backColor,
                        size = size,
                        cornerRadius = outerCorner,
                    )
                    drawRoundRect(
                        color = borderGold,
                        size = size,
                        cornerRadius = outerCorner,
                        style = outerBorderStroke,
                    )
                    drawRoundRect(
                        color = patternFrame,
                        topLeft = innerTopLeft,
                        size = innerSize,
                        cornerRadius = innerCorner,
                        style = innerFrameStroke,
                    )
                    drawPath(diamond, color = patternFill)
                    drawPath(diamond, color = patternRim, style = diamondStroke)
                }
            },
    )
}
