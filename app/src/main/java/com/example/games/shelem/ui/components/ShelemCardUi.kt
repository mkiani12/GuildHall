package com.example.games.shelem.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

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
                    .background(vignetteBrush),
            )
        }
    } else {
        val isAce = card.rank == ShelemRank.ACE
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
    deckSkin: ShelemDeckSkin,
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

/**
 * Lightweight mutable transition holder for a single card in [ShelemFannedHand].
 * Collapses X, Y, rotation, and scale interpolation into ONE `Animatable(0f..1f)` per card
 * (cutting simultaneous reflow coroutines by 75% and keeping all animation reads in `graphicsLayer`).
 */
private class HandSlotPoseInterpolator(
    initialX: Float,
    initialY: Float,
    initialRot: Float,
    initialScale: Float,
) {
    var fromX: Float = initialX
    var fromY: Float = initialY
    var fromRot: Float = initialRot
    var fromScale: Float = initialScale

    var toX: Float = initialX
    var toY: Float = initialY
    var toRot: Float = initialRot
    var toScale: Float = initialScale

    fun currentX(t: Float): Float = fromX + (toX - fromX) * t
    fun currentY(t: Float): Float = fromY + (toY - fromY) * t
    fun currentRot(t: Float): Float = fromRot + (toRot - fromRot) * t
    fun currentScale(t: Float): Float = fromScale + (toScale - fromScale) * t

    fun needsUpdate(nx: Float, ny: Float, nRot: Float, nScale: Float): Boolean =
        abs(toX - nx) > 0.5f ||
            abs(toY - ny) > 0.5f ||
            abs(toRot - nRot) > 0.08f ||
            abs(toScale - nScale) > 0.002f

    fun retarget(currentT: Float, nx: Float, ny: Float, nRot: Float, nScale: Float) {
        fromX = currentX(currentT)
        fromY = currentY(currentT)
        fromRot = currentRot(currentT)
        fromScale = currentScale(currentT)
        toX = nx
        toY = ny
        toRot = nRot
        toScale = nScale
    }
}

/**
 * Ergonomic adaptive hand tray with:
 * - **Automatic Two-Row Layout (`> 9` cards)**: Splits large hands (Widow Burial, 3P/4P/5P opening)
 *   into two balanced, unclipped rows so every card's rank, suit, and burial badge is visible at once.
 * - **Zero-Recomposition GPU Reflow**: Every card is keyed by `card.id` and interpolates X, Y,
 *   rotation, and scale via a single unified GPU-layer spring without relayout thrash.
 * - **120Hz Velocity-Aware Swipe & Instant Tap-to-Throw**: Direct `awaitEachGesture` + `VelocityTracker`
 *   with density-independent thresholds, natural wrist-follow drag, zero snap-back on commit, and
 *   seamless root-coordinate handoff to [CardThrowFlightCoordinator] across swipe, double-tap,
 *   and Play button paths.
 * - **Bold Playable Cards (Zero Transparency)**: All cards remain 100% opaque.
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
    val flightCoordinator = LocalCardThrowCoordinator.current
    val handBoxOrigin = remember { MutableOffsetHolder() }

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
        val containerHeight = if (isTwoRows) {
            cardHeight + rowVerticalOverlapOffset + 26.dp
        } else {
            cardHeight + 32.dp
        }

        val hasSubsetFilter = !isBuryMode && canInteract && legalCardIds.isNotEmpty() && legalCardIds.size < count

        val density = LocalDensity.current
        val densityFloat = density.density
        val cardWPx = with(density) { cardWidth.toPx() }
        val cardHPx = with(density) { cardHeight.toPx() }
        val containerHPx = with(density) { containerHeight.toPx() }
        val maxDragUpPx = CardSwipePhysics.MAX_DRAG_UP_DP * densityFloat
        val maxDragDownPx = CardSwipePhysics.MAX_DRAG_DOWN_DP * densityFloat
        val maxDragSidePx = CardSwipePhysics.MAX_DRAG_SIDE_DP * densityFloat
        val commitDistPx = CardSwipePhysics.COMMIT_DISTANCE_DP * densityFloat
        val syntheticTapVelocityY = CardSwipePhysics.SYNTHETIC_BUTTON_VELOCITY_DP_PER_SEC * densityFloat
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
                    .height(containerHeight)
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        handBoxOrigin.x = pos.x
                        handBoxOrigin.y = pos.y
                    },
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
                        val isTrumpCard = card.suit != null && card.suit == trumpSuit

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

                        // Single unified GPU-layer slot interpolator (1 coroutine max per moved card,
                        // 0 coroutines if slot didn't change, 0 recompositions/frame).
                        val slotPose = remember(card.id) {
                            HandSlotPoseInterpolator(targetXPx, targetYPx, targetRot, targetScale)
                        }
                        val slotProgress = remember(card.id) { Animatable(1f) }

                        LaunchedEffect(targetXPx, targetYPx, targetRot, targetScale) {
                            if (slotPose.needsUpdate(targetXPx, targetYPx, targetRot, targetScale)) {
                                slotPose.retarget(
                                    currentT = slotProgress.value,
                                    nx = targetXPx,
                                    ny = targetYPx,
                                    nRot = targetRot,
                                    nScale = targetScale,
                                )
                                slotProgress.snapTo(0f)
                                slotProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                                )
                            }
                        }

                        // Synchronous 120Hz finger drag state read ONLY inside graphicsLayer (zero
                        // recompositions and zero coroutine spawns per touch move event).
                        var liveDragXPx by remember(card.id) { mutableFloatStateOf(0f) }
                        var liveDragYPx by remember(card.id) { mutableFloatStateOf(0f) }
                        var isActivelyDragging by remember(card.id) { mutableStateOf(false) }
                        var isLaunchingOut by remember(card.id) { mutableStateOf(false) }
                        val snapBackAnim = remember(card.id) { Animatable(0f) }

                        // Safety auto-recovery if a move is rejected (e.g. online lag / validation error)
                        LaunchedEffect(isLaunchingOut) {
                            if (isLaunchingOut) {
                                delay(420L)
                                isLaunchingOut = false
                                liveDragXPx = 0f
                                liveDragYPx = 0f
                            }
                        }

                        // Keep the coordinator's non-snapshot hand anchor continuously synced to this
                        // card's exact visual center so Play button, Double-Tap, and Swipe all launch
                        // from the exact sub-pixel location of this card.
                        val syncAnchor = {
                            val t = slotProgress.value
                            val curX = slotPose.currentX(t)
                            val curY = slotPose.currentY(t)
                            val curRot = slotPose.currentRot(t)
                            val curScale = slotPose.currentScale(t)
                            flightCoordinator?.updateHandAnchor(
                                cardId = card.id,
                                card = card,
                                rootCenterX = handBoxOrigin.x + curX + cardWPx * 0.5f,
                                rootCenterY = handBoxOrigin.y + (containerHPx - cardHPx * 0.5f) + curY,
                                rotationDeg = curRot,
                                scale = curScale,
                                widthPx = cardWPx,
                                heightPx = cardHPx,
                                isTrump = isTrumpCard,
                                showPointValues = showPointValues,
                            )
                        }
                        DisposableEffect(card.id, flightCoordinator) {
                            onDispose {
                                flightCoordinator?.removeHandAnchor(card.id)
                            }
                        }

                        val latestOnPlayCard by rememberUpdatedState(onPlayCard)
                        val latestOnRaiseCard by rememberUpdatedState(onRaiseCard)
                        val latestOnToggleBury by rememberUpdatedState(onToggleBuryCard)
                        val latestIsRaised by rememberUpdatedState(isRaised)
                        val latestIsBuryMode by rememberUpdatedState(isBuryMode)

                        val commitCardLaunch: (Float, Float, Float, Float, Float, Float) -> Unit =
                            { dragX, dragY, velX, velY, visualRot, visualScale ->
                                syncAnchor()
                                flightCoordinator?.launchCardFromHand(
                                    cardId = card.id,
                                    fallbackCard = card,
                                    extraOffsetXPx = dragX,
                                    extraOffsetYPx = dragY,
                                    rotationOverrideDeg = visualRot,
                                    scaleOverride = visualScale,
                                    velocityXPxPerSec = velX,
                                    velocityYPxPerSec = velY,
                                )
                                if (flightCoordinator != null) {
                                    isLaunchingOut = true
                                }
                                latestOnPlayCard(card.id)
                                latestOnRaiseCard(null)
                            }

                        val swipeModifier = if (!isBuryMode && isLegal && canInteract) {
                            Modifier.pointerInput(card.id, isLegal, canInteract) {
                                val velocityTracker = VelocityTracker()
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    velocityTracker.resetTracking()
                                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                                    var crossedCommitHaptic = false
                                    var activeDrag = false

                                    val slopChange = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                                        change.consume()
                                        activeDrag = true
                                        isActivelyDragging = true
                                        liveDragYPx = over.coerceIn(-maxDragUpPx, maxDragDownPx)
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    }
                                    if (slopChange != null) {
                                        val completed = drag(slopChange.id) { change ->
                                            val delta = change.positionChange()
                                            if (delta != Offset.Zero) {
                                                change.consume()
                                                liveDragYPx = (liveDragYPx + delta.y).coerceIn(-maxDragUpPx, maxDragDownPx)
                                                liveDragXPx = (liveDragXPx + delta.x * 0.48f).coerceIn(-maxDragSidePx, maxDragSidePx)
                                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                                if (!crossedCommitHaptic && liveDragYPx <= -commitDistPx) {
                                                    crossedCommitHaptic = true
                                                    haptics.cardTap()
                                                } else if (crossedCommitHaptic && liveDragYPx > -commitDistPx * 0.72f) {
                                                    crossedCommitHaptic = false
                                                }
                                            }
                                        }

                                        isActivelyDragging = false
                                        val finalDragX = liveDragXPx
                                        val finalDragY = liveDragYPx
                                        val velocity = velocityTracker.calculateVelocity()
                                        val action = if (completed) {
                                            evaluateCardSwipeRelease(
                                                dragYPx = finalDragY,
                                                velocityYPxPerSec = velocity.y,
                                                density = densityFloat,
                                            )
                                        } else {
                                            CardSwipeReleaseAction.NONE
                                        }

                                        when (action) {
                                            CardSwipeReleaseAction.THROW -> {
                                                if (!crossedCommitHaptic) {
                                                    haptics.cardTap()
                                                }
                                                val t = slotProgress.value
                                                val dragFrac = (finalDragY / -maxDragUpPx).coerceIn(0f, 1f)
                                                val sideRoll = (finalDragX / maxDragSidePx.coerceAtLeast(1f)) * 7.5f
                                                val releaseRot = slotPose.currentRot(t) * (1f - dragFrac * 0.75f) + sideRoll
                                                val releaseScale = slotPose.currentScale(t) * (1f + 0.055f * dragFrac)
                                                val launchVy = velocity.y.coerceAtMost(syntheticTapVelocityY * 0.65f)
                                                commitCardLaunch(
                                                    finalDragX,
                                                    finalDragY,
                                                    velocity.x * 0.45f,
                                                    launchVy,
                                                    releaseRot,
                                                    releaseScale,
                                                )
                                                if (flightCoordinator == null) {
                                                    liveDragXPx = 0f
                                                    liveDragYPx = 0f
                                                }
                                            }
                                            CardSwipeReleaseAction.RAISE -> {
                                                haptics.cardTap()
                                                latestOnRaiseCard(card.id)
                                                coroutineScope.launch {
                                                    snapBackAnim.snapTo(1f)
                                                    snapBackAnim.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessMediumLow,
                                                        ),
                                                    ) {
                                                        liveDragXPx = finalDragX * value
                                                        liveDragYPx = finalDragY * value
                                                    }
                                                }
                                            }
                                            CardSwipeReleaseAction.NONE -> {
                                                if (activeDrag && (abs(finalDragX) > 0.5f || abs(finalDragY) > 0.5f)) {
                                                    coroutineScope.launch {
                                                        snapBackAnim.snapTo(1f)
                                                        snapBackAnim.animateTo(
                                                            targetValue = 0f,
                                                            animationSpec = spring(
                                                                dampingRatio = Spring.DampingRatioLowBouncy,
                                                                stiffness = Spring.StiffnessMedium,
                                                            ),
                                                        ) {
                                                            liveDragXPx = finalDragX * value
                                                            liveDragYPx = finalDragY * value
                                                        }
                                                    }
                                                } else {
                                                    liveDragXPx = 0f
                                                    liveDragYPx = 0f
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Modifier
                        }

                        val cardZOrder = when {
                            isActivelyDragging -> 120f + index
                            isRaised -> 90f + index
                            isTwoRows && rowIndex == 0 -> colIndex.toFloat()
                            isTwoRows -> 30f + colIndex.toFloat()
                            else -> index.toFloat()
                        }

                        val cardInteraction = remember(card.id) { MutableInteractionSource() }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .zIndex(cardZOrder)
                                .graphicsLayer {
                                    val t = slotProgress.value
                                    val baseX = slotPose.currentX(t)
                                    val baseY = slotPose.currentY(t)
                                    val baseRot = slotPose.currentRot(t)
                                    val baseScale = slotPose.currentScale(t)

                                    // Keep hand anchor hot in root coordinates with zero recomposition
                                    flightCoordinator?.updateHandAnchor(
                                        cardId = card.id,
                                        card = card,
                                        rootCenterX = handBoxOrigin.x + baseX + cardWPx * 0.5f,
                                        rootCenterY = handBoxOrigin.y + (containerHPx - cardHPx * 0.5f) + baseY,
                                        rotationDeg = baseRot,
                                        scale = baseScale,
                                        widthPx = cardWPx,
                                        heightPx = cardHPx,
                                        isTrump = isTrumpCard,
                                        showPointValues = showPointValues,
                                    )

                                    if (isLaunchingOut) {
                                        alpha = 0f
                                        return@graphicsLayer
                                    }

                                    val dragX = liveDragXPx
                                    val dragY = liveDragYPx
                                    val dragFrac = (dragY / -maxDragUpPx).coerceIn(0f, 1f)
                                    val sideRoll = (dragX / maxDragSidePx.coerceAtLeast(1f)) * 7.5f
                                    val dragTiltX = dragFrac * -7.5f
                                    val s = baseScale * (1f + 0.055f * dragFrac)

                                    translationX = baseX + dragX
                                    translationY = baseY + dragY
                                    rotationZ = baseRot * (1f - dragFrac * 0.75f) + sideRoll
                                    rotationX = dragTiltX
                                    cameraDistance = 14f * this.density
                                    scaleX = s
                                    scaleY = s
                                    alpha = 1f
                                }
                                .then(swipeModifier)
                                .clickable(
                                    interactionSource = cardInteraction,
                                    indication = null,
                                    enabled = canInteract && isLegal && !isLaunchingOut,
                                    role = Role.Button,
                                ) {
                                    haptics.cardTap()
                                    if (latestIsBuryMode) {
                                        latestOnToggleBury(card.id)
                                    } else if (latestIsRaised) {
                                        val t = slotProgress.value
                                        commitCardLaunch(
                                            0f,
                                            0f,
                                            0f,
                                            syntheticTapVelocityY,
                                            slotPose.currentRot(t),
                                            slotPose.currentScale(t),
                                        )
                                    } else {
                                        latestOnRaiseCard(card.id)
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
                                isTrump = isTrumpCard,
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
                                inFlight = isActivelyDragging,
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

                            if (isRaised && !isActivelyDragging && !isLaunchingOut) {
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
                                    border = BorderStroke(1.dp, ShelemPalette.EmeraldFeltShadow.copy(alpha = 0.55f)),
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
