package com.example.games.haftkhabis.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.filled.Sync
import com.example.core.ui.GuildAnimatedCounterText
import com.example.core.ui.GuildChangePopBox
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.HaftKhabisPalette
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.ShelemPalette
import com.example.games.haftkhabis.model.HaftKhabisCard
import com.example.games.haftkhabis.model.HaftKhabisEventKind
import com.example.games.haftkhabis.model.HaftKhabisMatchState
import com.example.games.haftkhabis.model.HaftKhabisPhase
import com.example.games.haftkhabis.model.HaftKhabisPlayer
import com.example.games.haftkhabis.model.HaftKhabisSuit
import com.example.games.haftkhabis.ui.HaftKhabisStringBundle
import com.example.games.haftkhabis.viewmodel.HaftKhabisDramaticCue
import com.example.games.shelem.ui.components.CARD_THROW_DURATION_MS
import com.example.games.shelem.ui.components.DECK_DRAW_DURATION_MS
import com.example.games.shelem.ui.components.HumanCardThrowEasing
import com.example.games.shelem.ui.components.LocalCardThrowCoordinator
import com.example.games.shelem.ui.components.MutableCardFlightPose
import com.example.games.shelem.ui.components.MutableOffsetHolder
import com.example.games.shelem.ui.components.PhysicalCardThrowEasing
import com.example.games.shelem.ui.components.PlacedOpponentEdgeFan
import com.example.games.shelem.ui.components.ShelemCardBack
import com.example.games.shelem.ui.components.ShelemPlayingCard
import com.example.games.shelem.ui.components.computeCompactEdgeTableGeometry
import com.example.games.shelem.ui.components.computeDeckDrawPose
import com.example.games.shelem.ui.components.evaluatePhysicalCardThrowPose
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Full-screen Imperial Emerald-Teal & Antique Gold Persian silk carpet backdrop.
 * Zero center circle/oval — woven emerald silk flows uninterrupted edge-to-edge.
 */
@Composable
fun HaftKhabisEmeraldCarpetBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HaftKhabisPalette.EmeraldCarpetBase),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_haft_khabis_royal_carpet),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .testTag("haft_khabis_royal_carpet_backdrop"),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        HaftKhabisPalette.EmeraldCarpetGlow,
                        HaftKhabisPalette.EmeraldCarpetVignette.copy(alpha = 0.48f),
                        HaftKhabisPalette.EmeraldCarpetVignette,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.45f),
                    radius = size.maxDimension * 0.72f,
                ),
            )
            val railStroke = 4.dp.toPx()
            drawRect(
                color = ShelemPalette.WalnutRailDark.copy(alpha = 0.80f),
                topLeft = Offset(railStroke / 2f, railStroke / 2f),
                size = Size(size.width - railStroke, size.height - railStroke),
                style = Stroke(width = railStroke),
            )
            val goldInset = 9.dp.toPx()
            drawRoundRect(
                color = ShelemPalette.FiligreeGold.copy(alpha = 0.36f),
                topLeft = Offset(goldInset, goldInset),
                size = Size(size.width - goldInset * 2, size.height - goldInset * 2),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        content()
    }
}

/**
 * Compact top Haft Khabis Status Ribbon:
 * - Active Suit medallion (updated dynamically on Jack wild choice!)
 * - Turn Direction indicator (↻ / ↺)
 * - Pulsing Evil-Seven (+N) penalty badge when active, or Draw Stock count
 * - Match Mode chip (Single / 100 / 200) — tapping opens Scoreboard + Past Rounds ledger
 */
@Composable
fun HaftKhabisStatusRibbon(
    state: HaftKhabisMatchState,
    strings: HaftKhabisStringBundle,
    onOpenScoreboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val penaltyActive = state.pendingDrawPenalty > 0
    val activePlayer = state.playerAt(state.pendingActorSeat ?: state.currentSeat)
    val ribbonBorderColor by animateColorAsState(
        targetValue = if (penaltyActive) HaftKhabisPalette.SevenPenaltyAccent else HaftKhabisPalette.HudPillBorder,
        animationSpec = tween(260),
        label = "hk_ribbon_border",
    )
    val directionSpinDegState = animateFloatAsState(
        targetValue = if (state.isClockwise) 0f else 180f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "hk_direction_spin",
    )
    val penaltyScaleState = if (penaltyActive) {
        val dangerPulse = rememberInfiniteTransition(label = "hk_seven_danger_pulse")
        dangerPulse.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(520, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "hk_penalty_scale",
        )
    } else {
        null
    }

    Surface(
        onClick = onOpenScoreboard,
        shape = RoundedCornerShape(16.dp),
        color = HaftKhabisPalette.HudPillDark,
        border = BorderStroke(
            width = if (penaltyActive) 1.6.dp else 1.dp,
            color = ribbonBorderColor,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("haft_khabis_status_ribbon"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Left: Active Turn & Animated Direction Reversal Indicator
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        tint = ShelemPalette.FiligreeGoldBright,
                        modifier = Modifier
                            .size(12.dp)
                            .graphicsLayer {
                                rotationZ = directionSpinDegState.value
                                scaleX = if (state.isClockwise) 1f else -1f
                            },
                    )
                    Text(
                        text = "${strings.matchModeLabel(state.rules.matchMode)} · ${if (state.isClockwise) strings.clockwiseLabel else strings.counterClockwiseLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = ShelemPalette.FiligreeGoldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = if (activePlayer != null) {
                        if (strings.isPersian) "نوبت: ${activePlayer.name}" else "Turn: ${activePlayer.name}"
                    } else {
                        "—"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black, fontSize = 13.sp),
                    color = IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Center: Active Suit Medallion (springs dramatically whenever suit changes, e.g. Jack wild)
            GuildChangePopBox(triggerKey = state.activeSuit, peakScale = 1.18f) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = HaftKhabisPalette.HudPillChip,
                    border = BorderStroke(1.2.dp, ShelemPalette.FiligreeGoldBright.copy(alpha = 0.75f)),
                    modifier = Modifier.testTag("haft_khabis_active_suit_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = state.activeSuit.symbol,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = if (state.activeSuit.isRed) HaftKhabisPalette.SevenPenaltyAccent else IvoryCardSurface,
                        )
                        Text(
                            text = strings.suitName(state.activeSuit),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = IvoryCardSurface,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Right: Evil-7 Stack Alert OR Bonus 8 Pill OR Rolling Stock Counter
            if (penaltyActive) {
                GuildChangePopBox(triggerKey = state.pendingDrawPenalty, peakScale = 1.2f) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HaftKhabisPalette.SevenPenaltyBg,
                        border = BorderStroke(1.5.dp, HaftKhabisPalette.SevenPenaltyAccent),
                        modifier = Modifier
                            .graphicsLayer {
                                val s = penaltyScaleState?.value ?: 1f
                                scaleX = s
                                scaleY = s
                            }
                            .testTag("haft_khabis_seven_penalty_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = HaftKhabisPalette.SevenPenaltyAccent,
                                modifier = Modifier.size(14.dp),
                            )
                            GuildAnimatedCounterText(
                                numericValue = state.pendingDrawPenalty,
                                formattedText = "+${strings.digits(state.pendingDrawPenalty)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                color = IvoryCardSurface,
                            )
                        }
                    }
                }
            } else if (state.bonusPlayActive) {
                GuildChangePopBox(triggerKey = state.bonusPlayActive, peakScale = 1.16f) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HaftKhabisPalette.EightBonusBg,
                        border = BorderStroke(1.2.dp, HaftKhabisPalette.EightBonusAccent),
                        modifier = Modifier.testTag("haft_khabis_eight_bonus_pill"),
                    ) {
                        Text(
                            text = if (strings.isPersian) "جایزه ۸ ★" else "8 Bonus ★",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = HaftKhabisPalette.EightBonusAccent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = HaftKhabisPalette.HudPillChip,
                    border = BorderStroke(1.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("haft_khabis_stock_count_pill"),
                ) {
                    GuildAnimatedCounterText(
                        numericValue = state.drawStock.size,
                        formattedText = "${strings.stockLabel} ${strings.digits(state.drawStock.size)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ShelemPalette.FiligreeGoldBright,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

/**
 * Static Open-Carpet 2–5 Player Haft Khabis Table Stage.
 * - ZERO center circle/oval — the Imperial Emerald-Teal silk carpet flows edge-to-edge.
 * - Compact Shelem-style edge profiles + visible fanned miniature opponent hands hugging edges.
 * - Directional human-like curved tosses from the throwing seat onto the discard pile.
 * - Bold penalty bursts, tabletop micro-shake pulse, and flying penalty cards from the Draw Stock.
 */
@Composable
fun HaftKhabisRoundTableStage(
    state: HaftKhabisMatchState,
    viewerSeat: Int,
    canDrawFromStock: Boolean,
    deckSkin: ShelemDeckSkin,
    strings: HaftKhabisStringBundle,
    dramaticCue: HaftKhabisDramaticCue?,
    onTapDrawStock: () -> Unit,
    onDismissDramaticCue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val shakeOffset = rememberTableImpactShakeOffset(dramaticCue)
    val stageRootOrigin = remember { MutableOffsetHolder() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                stageRootOrigin.x = pos.x
                stageRootOrigin.y = pos.y
            }
            .graphicsLayer {
                translationX = shakeOffset.x
                translationY = shakeOffset.y
            }
            .testTag("haft_khabis_round_table_stage"),
    ) {
        val density = LocalDensity.current
        val stageW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val stageH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val isCompact = maxWidth < 380.dp || maxHeight < 290.dp

        val seatCount = state.seatCount.coerceIn(HaftKhabisMatchState.MIN_PLAYERS, HaftKhabisMatchState.MAX_PLAYERS)
        val topSeatW = if (isCompact) 90.dp else 104.dp
        val topSeatH = if (isCompact) 46.dp else 52.dp
        val sideSeatW = if (isCompact) 62.dp else 70.dp
        val sideSeatH = if (isCompact) 62.dp else 70.dp
        val cardW = if (isCompact) 58.dp else 68.dp
        val cardH = if (isCompact) 84.dp else 98.dp

        val geometry = remember(stageW, stageH, seatCount, isCompact) {
            with(density) {
                computeCompactEdgeTableGeometry(
                    stageW = stageW,
                    stageH = stageH,
                    seatCount = seatCount,
                    topSeatWPx = topSeatW.toPx(),
                    topSeatHPx = topSeatH.toPx(),
                    sideSeatWPx = sideSeatW.toPx(),
                    sideSeatHPx = sideSeatH.toPx(),
                    cardWPx = cardW.toPx(),
                    cardHPx = cardH.toPx(),
                    southPadPx = (if (isCompact) 18.dp else 24.dp).toPx(),
                    edgeHandPeekPx = (if (isCompact) 14.dp else 16.dp).toPx(),
                    clearancePx = 8.dp.toPx(),
                )
            }
        }

        // Map every absolute seat -> hand anchor coordinate for directional throws & penalty card flight
        val seatAnchors = remember(geometry, viewerSeat, seatCount) {
            buildMap {
                for (rel in 0 until seatCount) {
                    val absSeat = (viewerSeat + rel) % seatCount
                    val pt = geometry.seats.getOrNull(rel) ?: continue
                    put(absSeat, Offset(pt.handAnchorX, pt.handAnchorY))
                }
            }
        }

        // 1. Opponent Edge Fanned Hands + Compact Edge-Hugging Seat Medallions (2–5 players)
        for (rel in 1 until seatCount) {
            val seatIdx = (viewerSeat + rel) % seatCount
            val player = state.playerAt(seatIdx) ?: continue
            val pt = geometry.seats.getOrElse(rel) { continue }
            val plaqueW = if (pt.isSideSeat) sideSeatW else topSeatW
            val xPx = (pt.seatCenterX - pt.plaqueWidthPx / 2f)
                .coerceIn(2f, (stageW - pt.plaqueWidthPx - 2f).coerceAtLeast(2f))
            val yPx = (pt.seatCenterY - pt.plaqueHeightPx / 2f)
                .coerceIn(2f, (stageH - pt.plaqueHeightPx - 2f).coerceAtLeast(2f))

            val isActiveTurn = when (state.phase) {
                HaftKhabisPhase.PLAYING -> state.currentSeat == seatIdx
                HaftKhabisPhase.CHOOSE_SUIT, HaftKhabisPhase.CHOOSE_TARGET -> state.pendingActorSeat == seatIdx
                else -> false
            }

            PlacedOpponentEdgeFan(
                cardCount = player.hand.size,
                edgeSide = pt.edgeSide,
                seatCenterX = pt.seatCenterX,
                seatCenterY = pt.seatCenterY,
                stageW = stageW,
                stageH = stageH,
                deckSkin = deckSkin,
                seatIndex = seatIdx,
                compact = isCompact,
                zOrder = 12f,
            )

            Box(
                modifier = Modifier
                    .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                    .width(plaqueW)
                    .zIndex(if (isActiveTurn) 26f else 22f),
                contentAlignment = Alignment.Center,
            ) {
                HaftKhabisSeatMedallion(
                    player = player,
                    isActiveTurn = isActiveTurn,
                    isPointsMode = state.rules.isPointsMode,
                    strings = strings,
                    compact = isCompact || seatCount >= 5,
                    verticalSideLayout = pt.isSideSeat,
                )
            }
        }

        // 2. Center Open-Carpet Stock & Discard Arena (ZERO circle/oval container, strictly plaque-free & non-overlapping)
        val arenaW = (geometry.arenaRight - geometry.arenaLeft).coerceAtLeast(120f)
        val arenaH = (geometry.arenaBottom - geometry.arenaTop).coerceAtLeast(90f)
        val desiredPileGapPx = with(density) { (if (isCompact) 18.dp else 24.dp).toPx() }
        val minPileGapPx = with(density) { 12.dp.toPx() }
        val rawCardWPx = with(density) { cardW.toPx() }
        val rawCardHPx = with(density) { cardH.toPx() }
        val aspect = rawCardHPx / rawCardWPx.coerceAtLeast(1f)
        val stackDepthPadPx = with(density) { 8.dp.toPx() }

        val maxCardWByArenaW = ((arenaW - minPileGapPx - stackDepthPadPx) * 0.5f).coerceAtLeast(36f)
        val maxCardWByArenaH = ((arenaH - stackDepthPadPx) / aspect).coerceAtLeast(36f)
        val cardWPx = minOf(rawCardWPx, maxCardWByArenaW, maxCardWByArenaH)
        val cardHPx = cardWPx * aspect
        val fittedCardW = with(density) { cardWPx.toDp() }
        val fittedCardH = with(density) { cardHPx.toDp() }
        val pileGapPx = (arenaW - cardWPx * 2f - stackDepthPadPx).coerceIn(minPileGapPx, desiredPileGapPx)

        val stockCenter = Offset(
            x = geometry.cx - (cardWPx * 0.5f + pileGapPx * 0.5f),
            y = geometry.cy,
        )
        val discardCenter = Offset(
            x = geometry.cx + (cardWPx * 0.5f + pileGapPx * 0.5f),
            y = geometry.cy,
        )

        val topCard = state.topDiscard
        val previousDiscardCard = state.discardPile.getOrNull(state.discardPile.size - 2)
        val stackDepthLayers = (state.discardPile.size - 1).coerceIn(0, 2)

        // 2a. Interactive Face-Down Draw Stock Pile (read pulse strictly in graphicsLayer -> 0 table recompositions/sec!)
        val stockScaleState = if (canDrawFromStock) {
            val stockPulse = rememberInfiniteTransition(label = "hk_stock_pulse")
            stockPulse.animateFloat(
                initialValue = 1f,
                targetValue = 1.04f,
                animationSpec = infiniteRepeatable(tween(760), RepeatMode.Reverse),
                label = "hk_stock_scale",
            )
        } else {
            null
        }
        val penaltyActive = state.pendingDrawPenalty > 0

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (stockCenter.x - cardWPx / 2f).roundToInt(),
                        (stockCenter.y - cardHPx / 2f).roundToInt(),
                    )
                }
                .size(width = fittedCardW, height = fittedCardH)
                .zIndex(18f)
                .graphicsLayer {
                    val s = stockScaleState?.value ?: 1f
                    scaleX = s
                    scaleY = s
                }
                .clip(RoundedCornerShape(10.dp))
                .background(if (penaltyActive) HaftKhabisPalette.SevenPenaltyBg else HaftKhabisPalette.HudPillChip)
                .border(
                    width = if (canDrawFromStock) 2.dp else 1.2.dp,
                    color = when {
                        penaltyActive && canDrawFromStock -> HaftKhabisPalette.SevenPenaltyAccent
                        canDrawFromStock -> ShelemPalette.LegalGlowGold
                        else -> ShelemPalette.FiligreeGold.copy(alpha = 0.65f)
                    },
                    shape = RoundedCornerShape(10.dp),
                )
                .clickable(enabled = canDrawFromStock) {
                    haptics.cardTap()
                    onTapDrawStock()
                }
                .testTag("haft_khabis_draw_stock_pile"),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = if (penaltyActive) Icons.Default.Bolt else Icons.Default.Style,
                    contentDescription = strings.drawCard,
                    tint = if (penaltyActive) HaftKhabisPalette.SevenPenaltyAccent else ShelemPalette.FiligreeGoldBright,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = if (penaltyActive) "+${strings.digits(state.pendingDrawPenalty)}" else strings.digits(state.drawStock.size),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = IvoryCardSurface,
                )
                Text(
                    text = if (canDrawFromStock) {
                        if (strings.isPersian) "بکشید" else "DRAW"
                    } else {
                        strings.stockLabel
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                    color = ShelemPalette.FiligreeGoldBright,
                )
            }
        }

        // 2b. Clean Parchment Deck-Thickness Rim (shows pile depth without burying face-up cards)
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (discardCenter.x - (cardWPx + stackDepthPadPx) / 2f).roundToInt(),
                        (discardCenter.y - (cardHPx + stackDepthPadPx) / 2f).roundToInt(),
                    )
                }
                .size(width = fittedCardW + 8.dp, height = fittedCardH + 8.dp)
                .zIndex(19f)
                .testTag("haft_khabis_discard_pile"),
            contentAlignment = Alignment.Center,
        ) {
            for (layer in stackDepthLayers downTo 1) {
                val shiftDp = (layer * 2.2f).dp
                Surface(
                    shape = RoundedCornerShape(if (isCompact) 8.dp else 10.dp),
                    color = deckSkin.faceBottom.copy(alpha = 0.72f - layer * 0.14f),
                    border = BorderStroke(0.9.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.50f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(width = fittedCardW, height = fittedCardH)
                        .offset(x = shiftDp, y = shiftDp),
                ) {}
            }
        }

        // 2b-ii. Previous discard card seated cleanly beneath the incoming thrown card
        if (previousDiscardCard != null) {
            Box(
                modifier = Modifier
                    .zIndex(20f)
                    .graphicsLayer {
                        translationX = discardCenter.x - cardWPx / 2f
                        translationY = discardCenter.y - cardHPx / 2f
                        rotationZ = if ((state.discardPile.size % 2) == 0) -2.4f else 2.4f
                    },
            ) {
                ShelemPlayingCard(
                    card = previousDiscardCard.toRenderCard(),
                    deckSkin = deckSkin,
                    isPersian = strings.isPersian,
                    width = fittedCardW,
                    height = fittedCardH,
                    isHighlighted = false,
                    compact = isCompact,
                )
            }
        }

        // 2c. Top Discard Card: Seamless hand-to-discard overlay flight OR zero-allocation opponent toss
        if (topCard != null) {
            val throwerSeat = state.lastPlayedBySeat
            val throwStart = throwerSeat?.let { seatAnchors[it] } ?: Offset(discardCenter.x, discardCenter.y + 42f)
            val spinSign = if (throwStart.x >= discardCenter.x) -1f else 1f
            val isHighlightedTop = state.pendingDrawPenalty > 0 || state.bonusPlayActive
            val coordinator = LocalCardThrowCoordinator.current

            key("hk_top_${state.discardPile.size}_${topCard.id}") {
                val boundFlight = remember(topCard.id, state.discardPile.size) {
                    coordinator?.bindTableTarget(
                        cardId = topCard.id,
                        landRootX = stageRootOrigin.x + discardCenter.x,
                        landRootY = stageRootOrigin.y + discardCenter.y,
                        finalAngleDeg = 0f,
                        cardW = fittedCardW,
                        cardH = fittedCardH,
                        cardWPx = cardWPx,
                        compact = isCompact,
                        isWinner = isHighlightedTop,
                    )
                }
                SideEffect {
                    if (boundFlight != null && boundFlight.isOverlayActive) {
                        coordinator?.updateBoundTarget(
                            flight = boundFlight,
                            landRootX = stageRootOrigin.x + discardCenter.x,
                            landRootY = stageRootOrigin.y + discardCenter.y,
                            finalAngleDeg = 0f,
                            isWinner = isHighlightedTop,
                        )
                    }
                }

                val anim = remember { Animatable(if (boundFlight != null) 1f else 0f) }
                var isLocalThrowInFlight by remember { mutableStateOf(boundFlight == null) }
                val poseScratch = remember { MutableCardFlightPose() }

                LaunchedEffect(topCard.id, state.discardPile.size) {
                    if (boundFlight == null) {
                        anim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = CARD_THROW_DURATION_MS, easing = PhysicalCardThrowEasing),
                        )
                        isLocalThrowInFlight = false
                    }
                }
                val halfW = cardWPx / 2f
                val halfH = cardHPx / 2f
                Box(
                    modifier = Modifier
                        .zIndex(21f)
                        .graphicsLayer {
                            if (boundFlight != null && boundFlight.isOverlayActive) {
                                translationX = discardCenter.x - halfW
                                translationY = discardCenter.y - halfH
                                alpha = 0f
                                return@graphicsLayer
                            }
                            evaluatePhysicalCardThrowPose(
                                startX = throwStart.x,
                                startY = throwStart.y,
                                landX = discardCenter.x,
                                landY = discardCenter.y,
                                progress = anim.value,
                                finalAngleDeg = 0f,
                                spinSign = spinSign,
                                isWinnerHighlight = false,
                                out = poseScratch,
                            )
                            translationX = poseScratch.x - halfW
                            translationY = poseScratch.y - halfH
                            scaleX = poseScratch.scale
                            scaleY = poseScratch.scale
                            rotationZ = poseScratch.rotationDeg
                            rotationX = poseScratch.rotationXDeg
                            cameraDistance = 14f * this.density
                            alpha = poseScratch.alpha
                        }
                        .testTag("haft_khabis_top_discard_card"),
                ) {
                    ShelemPlayingCard(
                        card = topCard.toRenderCard(),
                        deckSkin = deckSkin,
                        isPersian = strings.isPersian,
                        width = fittedCardW,
                        height = fittedCardH,
                        isHighlighted = isHighlightedTop,
                        compact = isCompact,
                        inFlight = isLocalThrowInFlight,
                    )
                }
            }
        }

        // 2d. Silky normal stock-draw card flight (when a player draws from stock outside penalty FX)
        HaftKhabisNormalDrawFlightOverlay(
            state = state,
            seatAnchors = seatAnchors,
            stockCenter = stockCenter,
            deckSkin = deckSkin,
            compact = isCompact,
            modifier = Modifier.zIndex(29f),
        )

        // 3. Bold Penalty Animations, Shockwaves & Flying Penalty Cards
        HaftKhabisPenaltyFxOverlay(
            cue = dramaticCue,
            state = state,
            seatAnchors = seatAnchors,
            stockCenter = stockCenter,
            discardCenter = discardCenter,
            deckSkin = deckSkin,
            strings = strings,
            compact = isCompact,
            modifier = Modifier.zIndex(32f),
        )

        // 4. Dramatic Special-Card Event Banner
        if (dramaticCue != null) {
            HaftKhabisDramaticCueBanner(
                cue = dramaticCue,
                state = state,
                strings = strings,
                onDismiss = onDismissDramaticCue,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .zIndex(40f),
            )
        }
    }
}

@Composable
private fun HaftKhabisSeatMedallion(
    player: HaftKhabisPlayer,
    isActiveTurn: Boolean,
    isPointsMode: Boolean,
    strings: HaftKhabisStringBundle,
    compact: Boolean,
    verticalSideLayout: Boolean,
) {
    val shouldPulse = isActiveTurn || player.takKartVulnerable
    val pulseAlphaState = if (shouldPulse) {
        val pulseTransition = rememberInfiniteTransition(label = "hk_seat_pulse_${player.seat}")
        pulseTransition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(760), RepeatMode.Reverse),
            label = "hk_seat_alpha_${player.seat}",
        )
    } else {
        null
    }

    val pulseAccentColor = if (player.takKartVulnerable) {
        HaftKhabisPalette.TakKartCatchAccent
    } else {
        ShelemPalette.LegalGlowGold
    }
    val borderColor = when {
        player.takKartVulnerable -> HaftKhabisPalette.TakKartCatchAccent
        player.takKartDeclared -> HaftKhabisPalette.TakKartSafeAccent
        isActiveTurn -> ShelemPalette.LegalGlowGold
        else -> HaftKhabisPalette.HudPillBorder.copy(alpha = 0.55f)
    }

    val sublineText = when {
        player.takKartVulnerable -> if (strings.isPersian) "مچ‌گیری!" else "CATCH!"
        player.takKartDeclared -> if (strings.isPersian) "تک‌کارت ✓" else "SAFE ✓"
        isPointsMode -> if (strings.isPersian) {
            "${strings.digits(player.hand.size)}ک · ${strings.digits(player.totalPoints)}م"
        } else {
            "${player.hand.size}c · ${player.totalPoints}pt"
        }
        else -> if (strings.isPersian) {
            "${strings.digits(player.hand.size)} کارت"
        } else {
            "${player.hand.size} cards"
        }
    }
    val sublineColor = when {
        player.takKartVulnerable -> HaftKhabisPalette.TakKartCatchAccent
        player.takKartDeclared -> HaftKhabisPalette.TakKartSafeAccent
        player.hand.size <= 1 -> HaftKhabisPalette.SevenPenaltyAccent
        else -> ShelemPalette.FiligreeGoldBright
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isActiveTurn) HaftKhabisPalette.SeatCardActive else HaftKhabisPalette.SeatCardIdle,
        border = if (pulseAlphaState == null) {
            BorderStroke(if (isActiveTurn || player.takKartVulnerable) 1.6.dp else 1.dp, borderColor)
        } else {
            null
        },
        shadowElevation = if (isActiveTurn) 7.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                if (pulseAlphaState != null) {
                    drawRoundRect(
                        color = pulseAccentColor.copy(alpha = pulseAlphaState.value),
                        cornerRadius = CornerRadius(12.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                }
            }
            .testTag("haft_khabis_seat_plaque_${player.seat}"),
    ) {
        if (verticalSideLayout) {
            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    PixelAvatarMedallion(
                        avatarId = player.avatarId,
                        ringColor = if (isActiveTurn) ShelemPalette.LegalGlowGold else ShelemPalette.FiligreeGold,
                        size = if (compact) 23.dp else 27.dp,
                        isActive = isActiveTurn,
                    )
                    if (player.effectiveIsBot) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(HaftKhabisPalette.HudPillDark)
                                .border(0.8.dp, ShelemPalette.FiligreeGold, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.SmartToy,
                                contentDescription = null,
                                tint = ShelemPalette.FiligreeGoldBright,
                                modifier = Modifier.size(7.dp),
                            )
                        }
                    }
                }
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (compact) 9.sp else 9.5.sp,
                    ),
                    color = IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = sublineText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                    ),
                    color = sublineColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                PixelAvatarMedallion(
                    avatarId = player.avatarId,
                    ringColor = if (isActiveTurn) ShelemPalette.LegalGlowGold else ShelemPalette.FiligreeGold,
                    size = if (compact) 24.dp else 28.dp,
                    isActive = isActiveTurn,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (compact) 9.5.sp else 10.sp,
                            ),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (player.effectiveIsBot) {
                            Icon(
                                imageVector = Icons.Default.SmartToy,
                                contentDescription = null,
                                tint = ShelemPalette.FiligreeGoldBright,
                                modifier = Modifier.size(9.dp),
                            )
                        }
                    }
                    Text(
                        text = sublineText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                        ),
                        color = sublineColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun HaftKhabisDramaticCueBanner(
    cue: HaftKhabisDramaticCue,
    state: HaftKhabisMatchState,
    strings: HaftKhabisStringBundle,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ev = cue.event
    val actorName = state.playerAt(ev.actorSeat)?.name.orEmpty()
    val targetName = state.playerAt(ev.targetSeat)?.name.orEmpty()

    val (bg, accent, title, subtitle) = when (ev.kind) {
        HaftKhabisEventKind.SEVEN_STACKED -> HKQuad(
            HaftKhabisPalette.SevenPenaltyBg,
            HaftKhabisPalette.SevenPenaltyAccent,
            if (strings.isPersian) "۷ هفت خبیث! (+${strings.digits(ev.detailValue)})" else "Evil 7 Stacked! (+${ev.detailValue})",
            if (strings.isPersian) "$actorName جریمه را روی $targetName انباشت!" else "$actorName stacked +${ev.detailValue} on $targetName!",
        )
        HaftKhabisEventKind.SEVEN_PENALTY_DRAWN -> HKQuad(
            HaftKhabisPalette.SevenPenaltyBg,
            HaftKhabisPalette.SevenPenaltyAccent,
            if (strings.isPersian) "جریمه هفت خبیث (+${strings.digits(ev.detailValue)})" else "Penalty Drawn (+${ev.detailValue})",
            if (strings.isPersian) "$actorName مجبور شد ${strings.digits(ev.detailValue)} کارت بکشد!" else "$actorName drew ${ev.detailValue} penalty cards!",
        )
        HaftKhabisEventKind.TWO_TARGETED -> HKQuad(
            HaftKhabisPalette.TwoTargetBg,
            HaftKhabisPalette.TwoTargetAccent,
            if (strings.isPersian) "کارت ۲ · هدف‌گیری حریف" else "Card 2 · Targeted Draw",
            if (strings.isPersian) "$actorName به $targetName یک کارت هدیه داد!" else "$actorName forced $targetName to draw 1 card!",
        )
        HaftKhabisEventKind.EIGHT_BONUS -> HKQuad(
            HaftKhabisPalette.EightBonusBg,
            HaftKhabisPalette.EightBonusAccent,
            if (strings.isPersian) "جایزه ۸ · نوبت اضافه!" else "8 Bonus · Extra Play!",
            if (strings.isPersian) "$actorName یک حرکت جایزه دارد" else "$actorName earned a bonus follow-up play",
        )
        HaftKhabisEventKind.TEN_REVERSED -> HKQuad(
            HaftKhabisPalette.TenReverseBg,
            HaftKhabisPalette.TenReverseAccent,
            if (strings.isPersian) "کارت ۱۰ · تغییر جهت بازی!" else "10 Reverse · Direction Flipped!",
            if (strings.isPersian) "$actorName جهت گردش میز را برعکس کرد" else "$actorName reversed table turn order",
        )
        HaftKhabisEventKind.ACE_SKIPPED -> HKQuad(
            HaftKhabisPalette.AceSkipBg,
            HaftKhabisPalette.AceSkipAccent,
            if (strings.isPersian) "آس · پرش از نوبت!" else "Ace Skip · Turn Skipped!",
            if (strings.isPersian) "نوبت $targetName پرید!" else "$targetName's turn was skipped!",
        )
        HaftKhabisEventKind.JACK_SUIT_CHANGED -> {
            val suit = ev.chosenSuit ?: state.activeSuit
            HKQuad(
                HaftKhabisPalette.JackWildBg,
                HaftKhabisPalette.JackWildAccent,
                if (strings.isPersian) "سرباز · خال ${suit.symbol} ${suit.titleFa}" else "Wild Jack · Suit ${suit.symbol} ${suit.titleEn}",
                if (strings.isPersian) "$actorName خال فعال را تغییر داد" else "$actorName changed the active suit",
            )
        }
        HaftKhabisEventKind.TAK_KART_DECLARED -> HKQuad(
            HaftKhabisPalette.TakKartSafeBg,
            HaftKhabisPalette.TakKartSafeAccent,
            if (strings.isPersian) "تک‌کارت! (یک کارت باقی ماند)" else "Tak-Kart! Last Card!",
            if (strings.isPersian) "$actorName تک‌کارت را اعلام کرد" else "$actorName called Last Card!",
        )
        HaftKhabisEventKind.TAK_KART_CAUGHT -> HKQuad(
            HaftKhabisPalette.TakKartCatchBg,
            HaftKhabisPalette.TakKartCatchAccent,
            if (strings.isPersian) "مچ‌گیری! (+۲ کارت جریمه)" else "Caught! (+2 Penalty Cards)",
            if (strings.isPersian) "$actorName مچ $targetName را گرفت!" else "$actorName caught $targetName without calling Last Card!",
        )
        HaftKhabisEventKind.STOCK_RESHUFFLED -> HKQuad(
            HaftKhabisPalette.HudPillDark,
            ShelemPalette.FiligreeGoldBright,
            if (strings.isPersian) "بُر خوردن مجدد دسته کارت" else "Deck Reshuffled",
            if (strings.isPersian) "کارت‌های روی میز دوباره به دسته برگشتند" else "Discard pile reshuffled into the Draw Stock",
        )
        HaftKhabisEventKind.NONE -> return
    }

    Surface(
        onClick = onDismiss,
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.5.dp, accent),
        shadowElevation = 10.dp,
        modifier = modifier
            .padding(horizontal = 16.dp)
            .testTag("haft_khabis_dramatic_cue_banner"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                color = accent,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = IvoryCardSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}

private data class HKQuad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/**
 * Context-sensitive Floating Action Dock positioned above the local player's hand:
 * - CHOOSE_SUIT: 4 gilded suit buttons (`♠ ♥ ♣ ♦`) after playing a wild Jack.
 * - CHOOSE_TARGET: opponent target chips after playing a `2` in 3–5P.
 * - PLAYING + pendingDrawPenalty > 0: Draw +N Penalty CTA (when unable/unwilling to stack a 7).
 * - PLAYING + bonusPlayActive: End 8 Bonus button.
 * - PLAYING + drawnPlayableCardId != null: Play Drawn Card / Pass Turn bar.
 * - Tak-Kart Call button ("تک‌کارت! / Last Card!") & Catch button ("مچ‌گیری! +2") whenever eligible.
 * - Raised card quick-play CTA.
 */
@Composable
fun HaftKhabisFloatingActionDock(
    state: HaftKhabisMatchState,
    viewerSeat: Int,
    canAct: Boolean,
    canDeclareTakKart: Boolean,
    catchableTargets: List<HaftKhabisPlayer>,
    raisedCard: HaftKhabisCard?,
    onChooseSuit: (HaftKhabisSuit) -> Unit,
    onChooseTarget: (Int) -> Unit,
    onDrawFromStock: () -> Unit,
    onPassAfterDraw: () -> Unit,
    onEndBonusPlay: () -> Unit,
    onPlayCard: (String) -> Unit,
    onDeclareTakKart: () -> Unit,
    onCatchTakKart: (Int) -> Unit,
    strings: HaftKhabisStringBundle,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val viewerPlayer = state.playerAt(viewerSeat)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        // Off-turn or on-turn Tak-Kart Call / Catch bar (compact, high-energy)
        if (canDeclareTakKart || catchableTargets.isNotEmpty() || viewerPlayer?.takKartArmed == true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (canDeclareTakKart) {
                    Button(
                        onClick = {
                            haptics.cardTap()
                            onDeclareTakKart()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HaftKhabisPalette.TakKartSafeBg,
                            contentColor = HaftKhabisPalette.TakKartSafeAccent,
                        ),
                        border = BorderStroke(1.5.dp, HaftKhabisPalette.TakKartSafeAccent),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("haft_khabis_tak_kart_btn"),
                    ) {
                        Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.takKartButton, fontWeight = FontWeight.Black)
                    }
                } else if (viewerPlayer?.takKartArmed == true) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HaftKhabisPalette.TakKartSafeBg,
                        border = BorderStroke(1.2.dp, HaftKhabisPalette.TakKartSafeAccent),
                        modifier = Modifier.testTag("haft_khabis_tak_kart_armed_chip"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = HaftKhabisPalette.TakKartSafeAccent, modifier = Modifier.size(15.dp))
                            Text(strings.takKartArmed, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = HaftKhabisPalette.TakKartSafeAccent)
                        }
                    }
                }

                catchableTargets.firstOrNull()?.let { target ->
                    Button(
                        onClick = {
                            haptics.tradeRejected()
                            onCatchTakKart(target.seat)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HaftKhabisPalette.TakKartCatchBg,
                            contentColor = IvoryCardSurface,
                        ),
                        border = BorderStroke(1.5.dp, HaftKhabisPalette.TakKartCatchAccent),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("haft_khabis_catch_btn_${target.seat}"),
                    ) {
                        Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${strings.catchButton} · ${target.name}",
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        when {
            // 1. Wild Jack 4-Suit Picker
            state.phase == HaftKhabisPhase.CHOOSE_SUIT && canAct -> {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = HaftKhabisPalette.JackWildBg,
                    border = BorderStroke(1.6.dp, HaftKhabisPalette.JackWildAccent),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("haft_khabis_suit_picker_dock"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) "سرباز (حکم)! خال جدید را انتخاب کنید:" else "Wild Jack! Choose the new active suit:",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            color = HaftKhabisPalette.JackWildAccent,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HaftKhabisSuit.entries.forEach { suit ->
                                Button(
                                    onClick = {
                                        haptics.cardTap()
                                        onChooseSuit(suit)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HaftKhabisPalette.HudPillChip,
                                        contentColor = if (suit.isRed) HaftKhabisPalette.SevenPenaltyAccent else IvoryCardSurface,
                                    ),
                                    border = BorderStroke(1.2.dp, ShelemPalette.FiligreeGoldBright),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("haft_khabis_pick_suit_${suit.name.lowercase()}"),
                                ) {
                                    Text(
                                        text = suit.symbol,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Card 2 Opponent Target Picker (3-5P)
            state.phase == HaftKhabisPhase.CHOOSE_TARGET && canAct -> {
                val opponents = state.players.filter { it.seat != viewerSeat }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = HaftKhabisPalette.TwoTargetBg,
                    border = BorderStroke(1.6.dp, HaftKhabisPalette.TwoTargetAccent),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("haft_khabis_target_picker_dock"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) "کارت ۲! کدام حریف ۱ کارت بکشد؟" else "Card 2! Choose which rival draws 1 card:",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            color = HaftKhabisPalette.TwoTargetAccent,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            opponents.forEach { opp ->
                                Button(
                                    onClick = {
                                        haptics.cardTap()
                                        onChooseTarget(opp.seat)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HaftKhabisPalette.HudPillChip,
                                        contentColor = IvoryCardSurface,
                                    ),
                                    border = BorderStroke(1.2.dp, HaftKhabisPalette.TwoTargetAccent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("haft_khabis_pick_target_${opp.seat}"),
                                ) {
                                    Text(
                                        text = "${opp.name} (${strings.digits(opp.hand.size)})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Active Drawn-Card Play or Pass Bar
            state.phase == HaftKhabisPhase.PLAYING && canAct && state.drawnPlayableCardId != null -> {
                val drawnCard = viewerPlayer?.hand?.firstOrNull { it.id == state.drawnPlayableCardId }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = HaftKhabisPalette.DockGlassBg,
                    border = BorderStroke(1.3.dp, ShelemPalette.LegalGlowGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("haft_khabis_drawn_decision_dock"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (drawnCard != null) {
                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    onPlayCard(drawnCard.id)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ShelemPalette.FiligreeGold,
                                    contentColor = HaftKhabisPalette.EmeraldCarpetBase,
                                ),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .heightIn(min = 48.dp)
                                    .testTag("haft_khabis_play_drawn_btn"),
                            ) {
                                Text(
                                    text = "${strings.playCard} (${if (strings.isPersian) drawnCard.accessibilityLabelFa() else drawnCard.accessibilityLabelEn()})",
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onPassAfterDraw()
                            },
                            border = BorderStroke(1.dp, IvoryCardSurface.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(0.8f)
                                .heightIn(min = 48.dp)
                                .testTag("haft_khabis_pass_drawn_btn"),
                        ) {
                            Text(strings.passTurn, color = IvoryCardSurface, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 4. Active 8 Bonus Play Dock
            state.phase == HaftKhabisPhase.PLAYING && canAct && state.bonusPlayActive -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = HaftKhabisPalette.EightBonusBg,
                    border = BorderStroke(1.3.dp, HaftKhabisPalette.EightBonusAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("haft_khabis_bonus_dock"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = HaftKhabisPalette.EightBonusAccent, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (strings.isPersian) "جایزه ۸! کارت هم‌خال بازی کنید یا پایان بزنید" else "8 Bonus! Play a follow-up or finish",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = IvoryCardSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onEndBonusPlay()
                            },
                            border = BorderStroke(1.2.dp, HaftKhabisPalette.EightBonusAccent),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("haft_khabis_end_bonus_btn"),
                        ) {
                            Text(strings.endBonus, color = HaftKhabisPalette.EightBonusAccent, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }

            // 5. Evil-7 Penalty Active Dock (can still counter with a 7, or tap Draw +N)
            state.phase == HaftKhabisPhase.PLAYING && canAct && state.pendingDrawPenalty > 0 -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = HaftKhabisPalette.SevenPenaltyBg,
                    border = BorderStroke(1.5.dp, HaftKhabisPalette.SevenPenaltyAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("haft_khabis_seven_penalty_dock"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (strings.isPersian) "۷ بازی کنید یا جریمه بکشید!" else "Stack a 7 or take the penalty!",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                            color = IvoryCardSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                haptics.tradeRejected()
                                onDrawFromStock()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HaftKhabisPalette.SevenPenaltyAccent,
                                contentColor = HaftKhabisPalette.EmeraldCarpetBase,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("haft_khabis_draw_penalty_btn"),
                        ) {
                            Text(strings.drawPenaltyLabel(state.pendingDrawPenalty), fontWeight = FontWeight.Black)
                        }
                    }
                }
            }

            // 6. Raised Card Quick-Play CTA
            state.phase == HaftKhabisPhase.PLAYING && canAct && raisedCard != null -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = HaftKhabisPalette.DockGlassBg,
                    border = BorderStroke(1.2.dp, ShelemPalette.LegalGlowGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("haft_khabis_play_raised_dock"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (strings.isPersian) raisedCard.accessibilityLabelFa() else raisedCard.accessibilityLabelEn(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                haptics.cardTap()
                                onPlayCard(raisedCard.id)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShelemPalette.FiligreeGold,
                                contentColor = HaftKhabisPalette.EmeraldCarpetBase,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("haft_khabis_play_raised_btn"),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.playCard, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

private data class HaftKhabisDrawFlight(
    val id: Long,
    val seat: Int,
    val count: Int,
)

@Composable
private fun HaftKhabisNormalDrawFlightOverlay(
    state: HaftKhabisMatchState,
    seatAnchors: Map<Int, Offset>,
    stockCenter: Offset,
    deckSkin: ShelemDeckSkin,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var prevHandSizes by remember(state.sessionId, state.roundNumber) {
        mutableStateOf(state.players.associate { it.seat to it.hand.size })
    }
    var activeFlight by remember(state.sessionId, state.roundNumber) {
        mutableStateOf<HaftKhabisDrawFlight?>(null)
    }

    val handSignature = state.players.map { it.hand.size }
    LaunchedEffect(state.stateVersion, handSignature) {
        val penaltyAlreadyAnimates = state.lastEvent.kind == HaftKhabisEventKind.SEVEN_PENALTY_DRAWN ||
            state.lastEvent.kind == HaftKhabisEventKind.TWO_TARGETED ||
            state.lastEvent.kind == HaftKhabisEventKind.TAK_KART_CAUGHT
        if (!penaltyAlreadyAnimates && state.phase == HaftKhabisPhase.PLAYING) {
            val grower = state.players.firstOrNull { player ->
                val prev = prevHandSizes[player.seat] ?: player.hand.size
                prev > 0 && player.hand.size > prev
            }
            if (grower != null) {
                val delta = (grower.hand.size - (prevHandSizes[grower.seat] ?: grower.hand.size)).coerceIn(1, 4)
                activeFlight = HaftKhabisDrawFlight(
                    id = state.stateVersion,
                    seat = grower.seat,
                    count = delta,
                )
            }
        }
        prevHandSizes = state.players.associate { it.seat to it.hand.size }
    }

    val flight = activeFlight ?: return
    val targetAnchor = seatAnchors[flight.seat] ?: return

    LaunchedEffect(flight.id) {
        delay(DECK_DRAW_DURATION_MS + (flight.count - 1) * 40L + 60L)
        if (activeFlight?.id == flight.id) {
            activeFlight = null
        }
    }

    val flyCardW = if (compact) 26.dp else 32.dp
    val flyCardH = if (compact) 38.dp else 46.dp
    val halfFlyW = with(density) { flyCardW.toPx() } / 2f
    val halfFlyH = with(density) { flyCardH.toPx() } / 2f

    Box(modifier = modifier.fillMaxSize()) {
        for (idx in 0 until flight.count) {
            key("hk_draw_${flight.id}_$idx") {
                val progress = remember { Animatable(0f) }
                LaunchedEffect(flight.id, idx) {
                    delay(idx * 40L)
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = DECK_DRAW_DURATION_MS, easing = HumanCardThrowEasing),
                    )
                }
                Box(
                    modifier = Modifier
                        .zIndex(30f + idx)
                        .graphicsLayer {
                            val p = progress.value
                            if (p <= 0.005f || p >= 0.995f) {
                                alpha = 0f
                            } else {
                                val pose = computeDeckDrawPose(
                                    stockX = stockCenter.x,
                                    stockY = stockCenter.y,
                                    targetX = targetAnchor.x,
                                    targetY = targetAnchor.y,
                                    progress = p,
                                    fanIndex = idx,
                                )
                                translationX = pose.x - halfFlyW
                                translationY = pose.y - halfFlyH
                                scaleX = pose.scale
                                scaleY = pose.scale
                                rotationZ = pose.rotationDeg
                                rotationX = pose.rotationXDeg
                                cameraDistance = 14f * this.density
                                alpha = pose.alpha
                            }
                        }
                        .testTag("haft_khabis_draw_flight_card_$idx"),
                ) {
                    ShelemCardBack(
                        deckSkin = deckSkin,
                        width = flyCardW,
                        height = flyCardH,
                    )
                }
            }
        }
    }
}

