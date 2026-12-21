package com.example.games.monopoly.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DarkLacquerSurface
import com.example.core.theme.EspressoText
import com.example.core.theme.ImperialJade
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.MonopolyPalette
import com.example.core.theme.WarmIvoryText
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.monopoly.model.MonopolyBoardData
import com.example.games.monopoly.model.MonopolyCardDeck
import com.example.games.monopoly.model.MonopolyCardEffect
import com.example.games.monopoly.model.MonopolyDrawnCard
import com.example.games.monopoly.model.MonopolyPlayerState
import com.example.games.monopoly.ui.MonopolyStrings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Heirloom Vintage Parlor Chance / Community Chest Card Reveal Dialog.
 * Features a tactile 3D flip-and-spring reveal, Art Deco filigree parchment frame,
 * bespoke vector deck crest, player attribution, effect highlight pill, and optional
 * auto-dismiss progress bar for bot turns.
 */
@Composable
fun MonopolyCardRevealDialog(
    card: MonopolyDrawnCard,
    drawnBy: MonopolyPlayerState?,
    isBotDraw: Boolean,
    isPersian: Boolean,
    onDismiss: () -> Unit,
) {
    val isChance = card.deckEnum() == MonopolyCardDeck.CHANCE
    val deckTopColor = if (isChance) MonopolyPalette.CardDeckChanceTop else MonopolyPalette.CardDeckChestTop
    val deckEdgeColor = if (isChance) MonopolyPalette.CardDeckChanceEdge else MonopolyPalette.CardDeckChestEdge
    val accentColor = if (isChance) MonopolyPalette.ChanceAmber else MonopolyPalette.CommunityChestTeal

    val density = LocalDensity.current
    val flipProgress = remember(card.seq) { Animatable(0f) }
    val botTimerProgress = remember(card.seq) { Animatable(1f) }

    LaunchedEffect(card.seq) {
        flipProgress.snapTo(0f)
        flipProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }

    LaunchedEffect(card.seq, isBotDraw) {
        if (isBotDraw) {
            botTimerProgress.snapTo(1f)
            botTimerProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 2700, easing = LinearEasing),
            )
            onDismiss()
        }
    }

    val haptics = rememberBoardHaptics()
    val effectBadge = remember(card.cardId, isPersian) {
        resolveCardEffectBadge(card.cardId, isPersian)
    }

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        scrimColor = MahoganyInk.copy(alpha = 0.72f),
    ) {
        val animVal = flipProgress.value
        val scale = 0.80f + 0.20f * animVal
        val rotY = (1f - animVal.coerceIn(0f, 1f)) * -28f
        val alpha = (animVal * 1.4f).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .widthIn(min = 320.dp, max = 440.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationY = rotY
                    this.alpha = alpha
                    cameraDistance = 14f * density.density
                }
                .testTag("monopoly_card_reveal_dialog"),
            contentAlignment = Alignment.Center,
        ) {
            // Outer Enamel & Brass Envelope Frame
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = deckTopColor,
                border = BorderStroke(2.2.dp, MonopolyPalette.BrassHighlight),
                shadowElevation = 18.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(deckTopColor, deckEdgeColor),
                            ),
                        )
                        .padding(8.dp),
                ) {
                    // Inner Tactile Vintage Parchment Card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MonopolyPalette.BoardTileParchmentLight,
                        border = BorderStroke(1.5.dp, MonopolyPalette.BrassMid),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            MonopolyPalette.BoardTileParchmentLight,
                                            MonopolyPalette.BoardTileParchment,
                                            MonopolyPalette.BoardTileParchmentEdge,
                                        ),
                                    ),
                                ),
                        ) {
                            // Art Deco Sunburst & Filigree Border Artwork behind content
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val w = size.width
                                val h = size.height
                                val cx = w / 2f
                                val cy = h * 0.36f
                                val outerR = maxOf(w, h) * 0.56f
                                for (i in 0 until 20) {
                                    val angle = i * 2.0 * PI / 20.0
                                    drawLine(
                                        color = accentColor.copy(alpha = if (i % 2 == 0) 0.09f else 0.045f),
                                        start = Offset(cx, cy),
                                        end = Offset(
                                            cx + (cos(angle) * outerR).toFloat(),
                                            cy + (sin(angle) * outerR).toFloat(),
                                        ),
                                        strokeWidth = 1.6f,
                                    )
                                }
                                // Double gold inner filigree frame
                                val inset1 = 7.dp.toPx()
                                val inset2 = 11.dp.toPx()
                                drawRoundRect(
                                    color = MonopolyPalette.BrassMid.copy(alpha = 0.72f),
                                    topLeft = Offset(inset1, inset1),
                                    size = Size(w - inset1 * 2f, h - inset1 * 2f),
                                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                                    style = Stroke(width = 1.4.dp.toPx()),
                                )
                                drawRoundRect(
                                    color = accentColor.copy(alpha = 0.35f),
                                    topLeft = Offset(inset2, inset2),
                                    size = Size(w - inset2 * 2f, h - inset2 * 2f),
                                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                                    style = Stroke(width = 0.9.dp.toPx()),
                                )
                                // 4 Corner Art Deco diamonds
                                val d = 4.dp.toPx()
                                val corners = listOf(
                                    Offset(inset2 + 2f, inset2 + 2f),
                                    Offset(w - inset2 - 2f, inset2 + 2f),
                                    Offset(w - inset2 - 2f, h - inset2 - 2f),
                                    Offset(inset2 + 2f, h - inset2 - 2f),
                                )
                                for (pt in corners) {
                                    val diamond = Path().apply {
                                        moveTo(pt.x, pt.y - d)
                                        lineTo(pt.x + d, pt.y)
                                        lineTo(pt.x, pt.y + d)
                                        lineTo(pt.x - d, pt.y)
                                        close()
                                    }
                                    drawPath(diamond, color = accentColor.copy(alpha = 0.75f))
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 22.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                // Top Row: Deck Crest Ribbon + Player Attribution Pill
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = accentColor,
                                        border = BorderStroke(1.dp, MonopolyPalette.BrassHighlight),
                                    ) {
                                        Text(
                                            text = if (isChance) MonopolyStrings.cardDeckChance(isPersian)
                                            else MonopolyStrings.cardDeckChest(isPersian),
                                            color = WarmIvoryText,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = if (isPersian) 0.sp else 1.5.sp,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        )
                                    }

                                    if (drawnBy != null) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MonopolyPalette.BoardWoodOuter.copy(alpha = 0.12f),
                                            border = BorderStroke(0.8.dp, MonopolyPalette.BrassDark.copy(alpha = 0.5f)),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                PixelAvatarMedallion(
                                                    avatarId = drawnBy.avatarId,
                                                    ringColor = MonopolyPalette.seatColor(drawnBy.seatIndex),
                                                    size = 18.dp,
                                                )
                                                Text(
                                                    text = drawnBy.name,
                                                    color = EspressoText,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Center Bespoke Vector Deck Medallion
                                DeckEmblemMedallion(
                                    isChance = isChance,
                                    accentColor = accentColor,
                                    modifier = Modifier.size(54.dp),
                                )

                                // Card Title
                                Text(
                                    text = card.title(isPersian),
                                    color = EspressoText,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 20.sp,
                                )

                                // Ornamental Gold Rule
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(0.65f),
                                ) {
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .height(1.2.dp)
                                            .background(MonopolyPalette.BrassMid.copy(alpha = 0.7f)),
                                    )
                                    Box(
                                        Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(accentColor),
                                    )
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .height(1.2.dp)
                                            .background(MonopolyPalette.BrassMid.copy(alpha = 0.7f)),
                                    )
                                }

                                // Card Story / Instruction Body
                                Text(
                                    text = card.body(isPersian),
                                    color = EspressoText.copy(alpha = 0.88f),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 17.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                )

                                // Highlighted Effect Tag
                                if (effectBadge != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = effectBadge.second.copy(alpha = 0.14f),
                                        border = BorderStroke(1.2.dp, effectBadge.second),
                                    ) {
                                        Text(
                                            text = effectBadge.first,
                                            color = effectBadge.second,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                        )
                                    }
                                }

                                Spacer(Modifier.height(2.dp))

                                // Bot auto-dismiss progress bar (subtle & sleek)
                                if (isBotDraw) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.7f)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(MonopolyPalette.BrassDark.copy(alpha = 0.22f)),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(botTimerProgress.value.coerceIn(0f, 1f))
                                                .height(3.dp)
                                                .background(accentColor),
                                        )
                                    }
                                }

                                // Tactile Brass Continue Button (48dp min touch target)
                                BeveledLacquerCtaButton(
                                    onClick = {
                                        haptics.cardTap()
                                        onDismiss()
                                    },
                                    accentStart = accentColor,
                                    accentEnd = deckEdgeColor,
                                    bevelBottomColor = MonopolyPalette.BoardWoodOuter,
                                    cornerRadius = 12.dp,
                                    modifier = Modifier
                                        .fillMaxWidth(0.75f)
                                        .testTag("monopoly_card_dialog_continue_btn"),
                                ) {
                                    Text(
                                        text = MonopolyStrings.cardContinueBtn(isPersian),
                                        color = WarmIvoryText,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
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

/**
 * Compact non-blocking parlor chip shown in the board corner after dismissing a drawn card,
 * allowing players to re-open the full Vintage Card Reveal Dialog with one tap.
 */
@Composable
fun MonopolyLastCardRecallChip(
    card: MonopolyDrawnCard,
    isPersian: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val isChance = card.deckEnum() == MonopolyCardDeck.CHANCE
    val accent = if (isChance) MonopolyPalette.ChanceAmber else MonopolyPalette.CommunityChestTeal
    val desc = "${if (isChance) MonopolyStrings.cardDeckChance(isPersian) else MonopolyStrings.cardDeckChest(isPersian)}: ${card.title(isPersian)}"

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics { contentDescription = desc }
            .testTag("monopoly_last_card_chip")
            .clickable {
                haptics.cardTap()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = DarkLacquerSurface.copy(alpha = 0.90f),
            border = BorderStroke(1.3.dp, accent),
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Text(
                    text = card.title(isPersian),
                    color = WarmIvoryText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 140.dp),
                )
            }
        }
    }
}

@Composable
private fun DeckEmblemMedallion(
    isChance: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(accentColor, MonopolyPalette.BoardWoodOuter),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Double gilded ring
            drawCircle(
                color = MonopolyPalette.BrassHighlight,
                radius = size.minDimension * 0.46f,
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = MonopolyPalette.BrassMid.copy(alpha = 0.65f),
                radius = size.minDimension * 0.39f,
                style = Stroke(width = 0.9.dp.toPx()),
            )

            if (isChance) {
                // Sculpted Art Deco Question Mark
                val strokeW = size.minDimension * 0.11f
                val left = size.width * 0.33f
                val right = size.width * 0.67f
                val top = size.height * 0.22f
                val cx = size.width * 0.50f
                val path = Path().apply {
                    moveTo(left, top + size.height * 0.15f)
                    cubicTo(
                        left, top - size.height * 0.02f,
                        right, top - size.height * 0.02f,
                        right, top + size.height * 0.16f,
                    )
                    cubicTo(
                        right, top + size.height * 0.30f,
                        cx, top + size.height * 0.30f,
                        cx, top + size.height * 0.44f,
                    )
                }
                drawPath(path, color = WarmIvoryText, style = Stroke(width = strokeW, cap = StrokeCap.Round))
                drawCircle(
                    color = BurnishedGoldBright,
                    radius = strokeW * 0.62f,
                    center = Offset(cx, size.height * 0.77f),
                )
            } else {
                // Sculpted Brass-Strapped Treasure Chest
                val cw = size.width * 0.48f
                val ch = size.height * 0.36f
                val cl = (size.width - cw) / 2f
                val ct = (size.height - ch) / 2f
                drawRoundRect(
                    color = MonopolyPalette.BoardWoodMid,
                    topLeft = Offset(cl, ct),
                    size = Size(cw, ch),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
                drawLine(
                    color = MonopolyPalette.BrassHighlight,
                    start = Offset(cl, ct + ch * 0.42f),
                    end = Offset(cl + cw, ct + ch * 0.42f),
                    strokeWidth = 2.dp.toPx(),
                )
                drawLine(
                    color = MonopolyPalette.BrassMid,
                    start = Offset(cl + cw * 0.24f, ct),
                    end = Offset(cl + cw * 0.24f, ct + ch),
                    strokeWidth = 1.6.dp.toPx(),
                )
                drawLine(
                    color = MonopolyPalette.BrassMid,
                    start = Offset(cl + cw * 0.76f, ct),
                    end = Offset(cl + cw * 0.76f, ct + ch),
                    strokeWidth = 1.6.dp.toPx(),
                )
                drawRoundRect(
                    color = MonopolyPalette.BrassHighlight,
                    topLeft = Offset(cl, ct),
                    size = Size(cw, ch),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                drawRect(
                    color = BurnishedGoldBright,
                    topLeft = Offset(size.width * 0.45f, ct + ch * 0.28f),
                    size = Size(size.width * 0.10f, ch * 0.30f),
                )
            }
        }
    }
}

private fun resolveCardEffectBadge(cardId: String, isPersian: Boolean): Pair<String, Color>? {
    val spec = MonopolyBoardData.cardById[cardId] ?: return null
    return when (val e = spec.effect) {
        is MonopolyCardEffect.CollectBank ->
            (if (isPersian) "+$${e.amount} دریافت از بانک" else "+$${e.amount} Collect from Bank") to ImperialJade
        is MonopolyCardEffect.PayBank ->
            (if (isPersian) "-$${e.amount} پرداخت به خزانه" else "-$${e.amount} Pay to Treasury") to LacquerRed
        is MonopolyCardEffect.CollectFromEachPlayer ->
            (if (isPersian) "+$${e.amount} از هر بازیکن" else "+$${e.amount} from Each Player") to ImperialJade
        is MonopolyCardEffect.PayEachPlayer ->
            (if (isPersian) "-$${e.amount} به هر بازیکن" else "-$${e.amount} to Each Player") to LacquerRed
        is MonopolyCardEffect.MoveTo -> {
            val dest = MonopolyBoardData.space(e.targetSpace).name(isPersian)
            (if (isPersian) "انتقال به $dest" else "Advance → $dest") to MonopolyPalette.BoardTradeSelectBlue
        }
        is MonopolyCardEffect.MoveBack ->
            (if (isPersian) "عقب‌گرد ${e.steps} خانه" else "Move Back ${e.steps} Spaces") to MonopolyPalette.ChanceAmber
        is MonopolyCardEffect.AdvanceNearestRailroadDoubleRent ->
            (if (isPersian) "نزدیک‌ترین راه‌آهن (۲× اجاره)" else "Nearest Railroad · 2× Rent") to MonopolyPalette.RailroadSlate
        is MonopolyCardEffect.AdvanceNearestUtilityTenTimes ->
            (if (isPersian) "نزدیک‌ترین تأسیسات (۱۰× تاس)" else "Nearest Utility · 10× Dice") to MonopolyPalette.UtilityBrass
        is MonopolyCardEffect.Repairs ->
            (if (isPersian) "تعمیرات: $${e.perHouse}/خانه · $${e.perHotel}/هتل" else "Repairs: $${e.perHouse}/House · $${e.perHotel}/Hotel") to LacquerRed
        is MonopolyCardEffect.GoToJail ->
            (if (isPersian) "مستقیم به زندان!" else "Go Directly to Jail") to LacquerRed
        is MonopolyCardEffect.GetOutOfJailFree ->
            (if (isPersian) "کارت آزادی رایگان · نگه‌دارید" else "Keep Card · Get Out of Jail Free") to ImperialJade
    }
}
