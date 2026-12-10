package com.example.games.shelem.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.ShelemPalette
import kotlin.math.roundToInt
import com.example.games.shelem.model.ShelemBidDraft
import com.example.games.shelem.model.ShelemBiddingRules
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPenaltyGuide
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemTableTheme

/**
 * Lush Persian emerald velvet tabletop canvas with warm parlor spotlight, carved walnut rail,
 * and antique gold geometric filigree borders. Adapts across all 4 [ShelemTableTheme] finishes.
 */
@Composable
fun ShelemPersianFeltBackdrop(
    tableTheme: ShelemTableTheme,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tableTheme.feltDeep),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Radial parlor chandelier glow centered over the trick felt
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tableTheme.feltLight,
                        tableTheme.feltMid,
                        tableTheme.feltDeep,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.42f),
                    radius = size.maxDimension * 0.72f,
                ),
            )

            // Carved walnut parlor rail frame along outer perimeter
            val railStroke = 6.dp.toPx()
            drawRect(
                color = ShelemPalette.WalnutRailDark.copy(alpha = 0.72f),
                topLeft = Offset(railStroke / 2f, railStroke / 2f),
                size = Size(size.width - railStroke, size.height - railStroke),
                style = Stroke(width = railStroke),
            )

            // Inner antique gold Persian filigree frame
            val goldInset = 12.dp.toPx()
            drawRoundRect(
                color = ShelemPalette.FiligreeGold.copy(alpha = 0.24f),
                topLeft = Offset(goldInset, goldInset),
                size = Size(size.width - goldInset * 2, size.height - goldInset * 2),
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                style = Stroke(width = 1.dp.toPx()),
            )

            // Subtle central Persian diamond medallion inlaid on the felt
            val cx = size.width * 0.5f
            val cy = size.height * 0.41f
            val rx = size.minDimension * 0.28f
            val ry = size.minDimension * 0.21f
            val medallion = Path().apply {
                moveTo(cx, cy - ry)
                lineTo(cx + rx, cy)
                lineTo(cx, cy + ry)
                lineTo(cx - rx, cy)
                close()
            }
            drawPath(
                path = medallion,
                color = ShelemPalette.FiligreeGold.copy(alpha = 0.14f),
                style = Stroke(width = 1.2.dp.toPx()),
            )
            drawOval(
                color = ShelemPalette.FiligreeGold.copy(alpha = 0.10f),
                topLeft = Offset(cx - rx * 1.18f, cy - ry * 1.18f),
                size = Size(rx * 2.36f, ry * 2.36f),
                style = Stroke(width = 0.9.dp.toPx()),
            )
        }
        content()
    }
}

/**
 * Compact Contract, Score, Trump & Double-Negative Risk Ribbon positioned cleanly under the top bar.
 */
@Composable
fun ShelemContractRiskRibbon(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    onOpenScoreboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val guide = ShelemPenaltyGuide.derive(state)
    val sides = ShelemPenaltyGuide.sides(state)
    val trump = state.trumpSuit

    Surface(
        onClick = onOpenScoreboard,
        shape = RoundedCornerShape(16.dp),
        color = ShelemPalette.HudPillDark,
        border = BorderStroke(1.dp, ShelemPalette.HudPillBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("shelem_contract_risk_ribbon"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Left standing pill
            val leftFrozen = !state.usesIndividualScores() && state.isTeamFrozen(0)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (state.usesIndividualScores()) {
                            if (strings.isPersian) "حاکم" else "Declaring"
                        } else {
                            if (strings.isPersian) "تیم ۱" else "Team A"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = if (leftFrozen) ShelemPalette.FrozenIceAccent else ShelemPalette.DeclarerCrownGold,
                        maxLines = 1,
                    )
                    if (leftFrozen) {
                        Icon(
                            imageVector = Icons.Default.AcUnit,
                            contentDescription = if (strings.isPersian) "یخ‌زده" else "Frozen",
                            tint = ShelemPalette.FrozenIceAccent,
                            modifier = Modifier.size(11.dp),
                        )
                    }
                }
                Text(
                    text = strings.digits(sides.left.headline),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = if (leftFrozen) ShelemPalette.FrozenIceAccent else IvoryCardSurface,
                    maxLines = 1,
                )
            }

            // Center Contract + Trump + Target pill
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ShelemPalette.EmeraldFeltDeep.copy(alpha = 0.92f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (guide.slam) ShelemPalette.LegalGlowGold else ShelemPalette.FiligreeGold.copy(alpha = 0.55f),
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (trump != null) {
                        val suitTint = if (trump.isRed) ShelemPalette.SuitCrimsonBright else IvoryCardSurface
                        Text(
                            text = trump.symbol,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = suitTint,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val bidText = if (guide.bid > 0) {
                            if (guide.slam) {
                                if (strings.isPersian) "شلم ${strings.digits(guide.bid)}" else "SHELEM ${guide.bid}"
                            } else {
                                if (strings.isPersian) "تعهد ${strings.digits(guide.bid)}" else "Bid ${guide.bid}"
                            }
                        } else {
                            if (strings.isPersian) "حراج باز" else "Open Bid"
                        }
                        Text(
                            text = bidText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ShelemPalette.FiligreeGoldBright,
                            maxLines = 1,
                        )
                        val riskLine = if (guide.doubleEnabled && guide.threshold != null && guide.bid > 0) {
                            if (strings.isPersian) {
                                "منفی ۲×: ${strings.digits(guide.doublePenalty)}-"
                            } else {
                                "2× Risk: -${guide.doublePenalty}"
                            }
                        } else {
                            if (strings.isPersian) {
                                "هدف ${strings.digits(state.rules.targetScore)}"
                            } else {
                                "Goal ${state.rules.targetScore}"
                            }
                        }
                        Text(
                            text = riskLine,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = if (guide.doubleEnabled && guide.bid > 0) {
                                ShelemPalette.DoubleNegWarn
                            } else {
                                IvoryCardSurface.copy(alpha = 0.72f)
                            },
                            maxLines = 1,
                        )
                    }
                }
            }

            // Right standing pill
            val rightFrozen = !state.usesIndividualScores() && state.isTeamFrozen(1)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (rightFrozen) {
                        Icon(
                            imageVector = Icons.Default.AcUnit,
                            contentDescription = if (strings.isPersian) "یخ‌زده" else "Frozen",
                            tint = ShelemPalette.FrozenIceAccent,
                            modifier = Modifier.size(11.dp),
                        )
                    }
                    Text(
                        text = if (state.usesIndividualScores()) {
                            if (strings.isPersian) "مدافع" else "Defending"
                        } else {
                            if (strings.isPersian) "تیم ۲" else "Team B"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = if (rightFrozen) ShelemPalette.FrozenIceAccent else ShelemPalette.PartnerEmerald,
                        maxLines = 1,
                    )
                }
                Text(
                    text = strings.digits(sides.right.headline),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = if (rightFrozen) ShelemPalette.FrozenIceAccent else IvoryCardSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

private data class SeatTableAnchor(
    val seatFx: Float,
    val seatFy: Float,
    val cardLandingFx: Float,
    val cardLandingFy: Float,
    val cardAngleDeg: Float,
)

private fun seatTableAnchorFor(relativeOffset: Int, seatCount: Int): SeatTableAnchor = when (seatCount) {
    3 -> when (relativeOffset) {
        0 -> SeatTableAnchor(0.50f, 0.92f, 0.50f, 0.63f, -2f)   // South (You)
        1 -> SeatTableAnchor(0.82f, 0.22f, 0.62f, 0.41f, 9f)    // Upper-Right (CCW next)
        else -> SeatTableAnchor(0.18f, 0.22f, 0.38f, 0.41f, -9f) // Upper-Left
    }
    5 -> when (relativeOffset) {
        0 -> SeatTableAnchor(0.50f, 0.92f, 0.50f, 0.65f, -2f)   // South (You)
        1 -> SeatTableAnchor(0.86f, 0.60f, 0.64f, 0.54f, 10f)   // East / Lower-Right
        2 -> SeatTableAnchor(0.76f, 0.14f, 0.59f, 0.36f, 6f)    // North-East
        3 -> SeatTableAnchor(0.24f, 0.14f, 0.41f, 0.36f, -6f)   // North-West
        else -> SeatTableAnchor(0.14f, 0.60f, 0.36f, 0.54f, -10f) // West / Lower-Left
    }
    else -> when (relativeOffset) {
        0 -> SeatTableAnchor(0.50f, 0.92f, 0.50f, 0.64f, -2f)   // South (You)
        1 -> SeatTableAnchor(0.86f, 0.48f, 0.65f, 0.48f, 8f)    // East (Right)
        2 -> SeatTableAnchor(0.50f, 0.11f, 0.50f, 0.33f, 2f)    // North (Partner across)
        else -> SeatTableAnchor(0.14f, 0.48f, 0.35f, 0.48f, -8f) // West (Left)
    }
}

/**
 * True round/oval Persian parlor card-table stage for 3, 4, and 5 players.
 *
 * - Seats wrap naturally around the carved-walnut emerald oval felt in counter-clockwise order
 *   with the local viewer anchored at South.
 * - Thrown cards physically fly with bouncy spring motion from the throwing player's perimeter seat
 *   to land closest to that player inside the center trick zone — ZERO player-name text captions.
 * - During bidding, the highest/last bidder shines with a bold gilded plaque while earlier bidders
 *   keep their prior bid visible right beside their seat.
 */
@Composable
fun ShelemRoundTableStage(
    state: ShelemMatchState,
    viewerSeat: Int,
    deckSkin: ShelemDeckSkin,
    tableTheme: ShelemTableTheme,
    strings: ShelemStringBundle,
    modifier: Modifier = Modifier,
) {
    val seatCount = state.seatCount.coerceIn(3, 5)
    val trick = state.currentTrick
    val plays = trick?.plays.orEmpty()
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("shelem_round_table_stage"),
    ) {
        val stageW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val stageH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val compactTable = maxHeight < 300.dp || maxWidth < 360.dp

        // 1. Carved walnut & inlaid gold oval table rim centered in the stage
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ovalLeft = size.width * 0.11f
            val ovalTop = size.height * 0.13f
            val ovalW = size.width * 0.78f
            val ovalH = size.height * 0.72f

            // Soft table drop shadow
            drawOval(
                color = ShelemPalette.EmeraldFeltShadow.copy(alpha = 0.55f),
                topLeft = Offset(ovalLeft - 4.dp.toPx(), ovalTop + 4.dp.toPx()),
                size = Size(ovalW + 8.dp.toPx(), ovalH + 6.dp.toPx()),
            )
            // Outer carved walnut table rail
            drawOval(
                color = ShelemPalette.WalnutRailMid.copy(alpha = 0.92f),
                topLeft = Offset(ovalLeft - 6.dp.toPx(), ovalTop - 6.dp.toPx()),
                size = Size(ovalW + 12.dp.toPx(), ovalH + 12.dp.toPx()),
            )
            drawOval(
                color = ShelemPalette.WalnutRailHighlight.copy(alpha = 0.55f),
                topLeft = Offset(ovalLeft - 6.dp.toPx(), ovalTop - 6.dp.toPx()),
                size = Size(ovalW + 12.dp.toPx(), ovalH + 12.dp.toPx()),
                style = Stroke(width = 1.6.dp.toPx()),
            )
            // Lush inner oval felt surface
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tableTheme.feltLight,
                        tableTheme.feltMid,
                        tableTheme.feltDeep,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.48f),
                    radius = maxOf(ovalW, ovalH) * 0.62f,
                ),
                topLeft = Offset(ovalLeft, ovalTop),
                size = Size(ovalW, ovalH),
            )
            // Inlaid antique gold parlor oval trim
            drawOval(
                color = ShelemPalette.FiligreeGold.copy(alpha = 0.36f),
                topLeft = Offset(ovalLeft + 5.dp.toPx(), ovalTop + 5.dp.toPx()),
                size = Size(ovalW - 10.dp.toPx(), ovalH - 10.dp.toPx()),
                style = Stroke(width = 1.1.dp.toPx()),
            )
            // Subtle center play circle guide
            val innerRx = ovalW * 0.30f
            val innerRy = ovalH * 0.28f
            val cx = size.width * 0.5f
            val cy = size.height * 0.49f
            drawOval(
                color = ShelemPalette.FiligreeGold.copy(alpha = 0.14f),
                topLeft = Offset(cx - innerRx, cy - innerRy),
                size = Size(innerRx * 2f, innerRy * 2f),
                style = Stroke(width = 0.9.dp.toPx()),
            )
        }

        // 2. Center felt content: Widow packet during bidding OR radially thrown trick cards
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("shelem_center_trick_arena"),
        ) {
            if (state.phase == ShelemPhase.BIDDING && plays.isEmpty()) {
                // Face-down widow packet gleaming on the center felt
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy((-18).dp)) {
                        repeat(state.widow.size.coerceIn(1, 6)) {
                            ShelemCardBack(
                                deckSkin = deckSkin,
                                width = if (compactTable) 36.dp else 44.dp,
                                height = if (compactTable) 52.dp else 62.dp,
                            )
                        }
                    }
                    val highest = state.bidding?.highestBid ?: 0
                    val highestName = state.bidding?.highestBidderSeat?.let { state.playerAt(it)?.name }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (highest > 0) ShelemPalette.BidLeaderBg else ShelemPalette.HudPillDark,
                        border = BorderStroke(
                            width = if (highest > 0) 1.4.dp else 1.dp,
                            color = if (highest > 0) ShelemPalette.BrassGlow else ShelemPalette.FiligreeGold.copy(alpha = 0.65f),
                        ),
                        shadowElevation = if (highest > 0) 6.dp else 2.dp,
                    ) {
                        val msg = if (highest > 0 && highestName != null) {
                            if (strings.isPersian) {
                                "★ ${strings.digits(highest)} · $highestName"
                            } else {
                                "★ $highest · $highestName"
                            }
                        } else {
                            if (strings.isPersian) {
                                "زمین ${strings.digits(state.widow.size)} کارتی"
                            } else {
                                "${state.widow.size}-Card Widow"
                            }
                        }
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Black,
                            ),
                            color = if (highest > 0) ShelemPalette.BidLeaderText else ShelemPalette.FiligreeGoldBright,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            } else if (plays.isNotEmpty()) {
                val trickCardW = if (compactTable) 50.dp else 58.dp
                val trickCardH = if (compactTable) 74.dp else 86.dp
                val cardWPx = with(density) { trickCardW.toPx() }
                val cardHPx = with(density) { trickCardH.toPx() }

                plays.forEachIndexed { playIndex, play ->
                    val rel = Math.floorMod(play.seat - viewerSeat, seatCount)
                    val anchor = seatTableAnchorFor(rel, seatCount)
                    val playKey = "${state.roundNumber}_${trick?.index ?: 0}_${play.seat}_${play.card.id}"
                    key(playKey) {
                        ThrownTrickCard(
                            play = play,
                            anchor = anchor,
                            stageW = stageW,
                            stageH = stageH,
                            cardW = trickCardW,
                            cardH = trickCardH,
                            cardWPx = cardWPx,
                            cardHPx = cardHPx,
                            zOrder = 10f + playIndex,
                            isTrump = play.card.suit != null && play.card.suit == state.trumpSuit,
                            isWinner = trick?.winnerSeat == play.seat,
                            deckSkin = deckSkin,
                            isPersian = strings.isPersian,
                            compact = compactTable,
                        )
                    }
                }

                // Subtle center trick pot badge tucked unobtrusively at top-center inside the oval
                val trickPts = plays.sumOf { it.card.points } + 5
                val leadSuit = trick?.leadSuit
                if (leadSuit != null || trick?.specialLead == true) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ShelemPalette.HudPillDark.copy(alpha = 0.84f),
                        border = BorderStroke(0.8.dp, ShelemPalette.HudPillBorder),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .zIndex(2f),
                    ) {
                        Text(
                            text = buildString {
                                if (trick.specialLead) {
                                    append("★ ")
                                } else if (leadSuit != null) {
                                    append(leadSuit.symbol)
                                    append(" ")
                                }
                                append("+${strings.digits(trickPts)}")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                            ),
                            color = ShelemPalette.FiligreeGoldBright,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            } else {
                // Idle / awaiting next lead prompt centered cleanly on the felt
                val activeName = state.playerAt(state.currentSeat)?.name.orEmpty()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ShelemPalette.HudPillDark.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, ShelemPalette.HudPillBorder),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = strings.phaseLabel(state.phase),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ShelemPalette.FiligreeGoldBright,
                        )
                        if (activeName.isNotBlank()) {
                            Text(
                                text = if (strings.isPersian) "نوبت $activeName" else "$activeName's turn",
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryCardSurface.copy(alpha = 0.88f),
                            )
                        }
                    }
                }
            }
        }

        // 3. Perimeter Seats positioned around the oval table in counter-clockwise order
        val seatNodeW = if (compactTable) 88.dp else 104.dp
        val seatNodeH = if (compactTable) 62.dp else 72.dp
        val seatNodeWPx = with(density) { seatNodeW.toPx() }
        val seatNodeHPx = with(density) { seatNodeH.toPx() }

        for (offset in 1 until seatCount) {
            val seat = (viewerSeat + offset) % seatCount
            val player = state.playerAt(seat) ?: continue
            val anchor = seatTableAnchorFor(offset, seatCount)
            val xPx = (anchor.seatFx * stageW - seatNodeWPx / 2f)
                .coerceIn(2f, (stageW - seatNodeWPx - 2f).coerceAtLeast(2f))
            val yPx = (anchor.seatFy * stageH - seatNodeHPx / 2f)
                .coerceIn(2f, (stageH - seatNodeHPx - 2f).coerceAtLeast(2f))

            Box(
                modifier = Modifier
                    .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                    .width(seatNodeW)
                    .zIndex(25f),
                contentAlignment = Alignment.Center,
            ) {
                ShelemTableSeatNode(
                    player = player,
                    state = state,
                    viewerSeat = viewerSeat,
                    strings = strings,
                    compact = compactTable,
                )
            }
        }

        // 4. Viewer's South table anchor pill (shows viewer's own Bid / High-Bidder / Role / Frozen status)
        val viewerPlayer = state.playerAt(viewerSeat)
        if (viewerPlayer != null) {
            ShelemViewerSouthAnchor(
                player = viewerPlayer,
                state = state,
                strings = strings,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .zIndex(26f),
            )
        }
    }
}

/**
 * Spring-animated card physically thrown from a player's seat perimeter to their seat-closest
 * inner resting slot on the emerald felt. Intentionally displays ZERO player-name text captions.
 */
@Composable
private fun ThrownTrickCard(
    play: com.example.games.shelem.model.ShelemPlay,
    anchor: SeatTableAnchor,
    stageW: Float,
    stageH: Float,
    cardW: androidx.compose.ui.unit.Dp,
    cardH: androidx.compose.ui.unit.Dp,
    cardWPx: Float,
    cardHPx: Float,
    zOrder: Float,
    isTrump: Boolean,
    isWinner: Boolean,
    deckSkin: ShelemDeckSkin,
    isPersian: Boolean,
    compact: Boolean,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }

    val t = progress.value
    val startX = anchor.seatFx * stageW - cardWPx / 2f
    val startY = anchor.seatFy * stageH - cardHPx / 2f
    val endX = anchor.cardLandingFx * stageW - cardWPx / 2f
    val endY = anchor.cardLandingFy * stageH - cardHPx / 2f

    val curX = startX + (endX - startX) * t
    val curY = startY + (endY - startY) * t
    val curScale = 0.72f + 0.28f * t
    val curRot = anchor.cardAngleDeg + (1f - t) * (if (anchor.cardAngleDeg >= 0f) 18f else -18f)

    Box(
        modifier = Modifier
            .offset { IntOffset(curX.roundToInt(), curY.roundToInt()) }
            .zIndex(zOrder)
            .graphicsLayer {
                scaleX = curScale
                scaleY = curScale
                rotationZ = curRot
                alpha = (0.35f + 0.65f * t).coerceIn(0f, 1f)
            }
            .testTag("shelem_trick_card_seat_${play.seat}"),
    ) {
        ShelemPlayingCard(
            card = play.card,
            deckSkin = deckSkin,
            isPersian = isPersian,
            width = cardW,
            height = cardH,
            isTrump = isTrump,
            isHighlighted = isWinner,
            compact = compact,
        )
    }
}

@Composable
private fun ShelemTableSeatNode(
    player: ShelemPlayer,
    state: ShelemMatchState,
    viewerSeat: Int,
    strings: ShelemStringBundle,
    compact: Boolean,
) {
    val isActiveTurn = state.currentSeat == player.seat &&
        state.phase != ShelemPhase.HAND_SCORING &&
        state.phase != ShelemPhase.MATCH_OVER
    val bidding = state.bidding
    val isBidding = state.phase == ShelemPhase.BIDDING
    val isHighestBidder = isBidding && bidding?.highestBidderSeat == player.seat && (bidding.highestBid > 0)
    val priorBid = if (isBidding) bidding?.latestBidForSeat(player.seat) else null
    val hasPassed = isBidding && bidding?.hasPassed(player.seat) == true
    val isDeclarer = state.declarerSeat == player.seat
    val isPartner = !state.solo && state.partnerSeat == player.seat
    val isTeammate = state.rules.playerCount == com.example.games.shelem.model.ShelemPlayerCount.FOUR &&
        state.playerAt(viewerSeat)?.teamId == player.teamId
    val isFrozen = state.isSeatFrozen(player.seat)

    val pulseTransition = rememberInfiniteTransition(label = "shelem_seat_pulse_${player.seat}")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.58f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(720), RepeatMode.Reverse),
        label = "shelem_seat_pulse_alpha",
    )

    val containerColor = when {
        isHighestBidder -> ShelemPalette.SeatCardActive
        isActiveTurn -> ShelemPalette.SeatCardActive
        hasPassed -> ShelemPalette.SeatCardPassed
        else -> ShelemPalette.SeatCardIdle
    }
    val borderColor = when {
        isHighestBidder -> ShelemPalette.BidLeaderBg
        isActiveTurn -> ShelemPalette.LegalGlowGold.copy(alpha = pulseAlpha)
        isFrozen -> ShelemPalette.FrozenIceBorder
        isDeclarer -> ShelemPalette.DeclarerCrownGold
        isPartner || isTeammate -> ShelemPalette.PartnerEmerald.copy(alpha = 0.85f)
        else -> ShelemPalette.HudPillBorder
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.testTag("shelem_seat_card_${player.seat}"),
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = containerColor,
            border = BorderStroke(if (isActiveTurn || isHighestBidder) 1.8.dp else 1.dp, borderColor),
            shadowElevation = if (isActiveTurn || isHighestBidder) 6.dp else 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                PixelAvatarMedallion(
                    avatarId = player.avatarId,
                    ringColor = when {
                        isHighestBidder -> ShelemPalette.BidLeaderBg
                        isActiveTurn -> ShelemPalette.LegalGlowGold
                        isFrozen -> ShelemPalette.FrozenIceAccent
                        else -> ShelemPalette.seatAccent(player.seat)
                    },
                    size = if (compact) 26.dp else 30.dp,
                    isActive = isActiveTurn || isHighestBidder,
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
                                fontSize = if (compact) 9.5.sp else 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (player.isBot) {
                            Icon(
                                imageVector = Icons.Default.SmartToy,
                                contentDescription = strings.bot,
                                tint = ShelemPalette.FiligreeGoldBright,
                                modifier = Modifier.size(10.dp),
                            )
                        }
                        if (isFrozen) {
                            Icon(
                                imageVector = Icons.Default.AcUnit,
                                contentDescription = if (strings.isPersian) "یخ‌زده" else "Frozen",
                                tint = ShelemPalette.FrozenIceAccent,
                                modifier = Modifier.size(10.dp),
                            )
                        }
                        if (player.disconnectedAtEpochMs != null) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = ShelemPalette.DoubleNegWarn,
                                modifier = Modifier.size(10.dp),
                            )
                        }
                    }

                    val subline = when {
                        isDeclarer -> if (strings.isPersian) "★ حاکم · ${strings.digits(player.handSize)}" else "★ Decl · ${player.handSize}"
                        isPartner -> if (strings.isPersian) "شریک · ${strings.digits(player.handSize)}" else "Part · ${player.handSize}"
                        isTeammate -> if (strings.isPersian) "یار · ${strings.digits(player.handSize)}" else "Ally · ${player.handSize}"
                        state.usesIndividualScores() ->
                            "${strings.digits(state.seatScore(player.seat))} · ${strings.digits(player.handSize)}"
                        else -> if (strings.isPersian) "${strings.digits(player.handSize)} کارت" else "${player.handSize} cards"
                    }
                    Text(
                        text = subline,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = when {
                            isDeclarer -> ShelemPalette.DeclarerCrownGold
                            isPartner || isTeammate -> ShelemPalette.PartnerEmerald
                            isFrozen -> ShelemPalette.FrozenIceAccent
                            else -> ShelemPalette.FiligreeGoldBright.copy(alpha = 0.85f)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Explicit Bidding Status Plaque: Bold gilded highlight for current highest bidder,
        // visible prior bid amount for earlier bidders, and subtle chip for passed seats.
        if (isBidding) {
            ShelemSeatBidBadge(
                seat = player.seat,
                isHighestBidder = isHighestBidder,
                highestBid = bidding?.highestBid ?: 0,
                priorBid = priorBid,
                hasPassed = hasPassed,
                strings = strings,
            )
        }
    }
}

@Composable
private fun ShelemViewerSouthAnchor(
    player: ShelemPlayer,
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    modifier: Modifier = Modifier,
) {
    val isBidding = state.phase == ShelemPhase.BIDDING
    val bidding = state.bidding
    val isHighestBidder = isBidding && bidding?.highestBidderSeat == player.seat && (bidding.highestBid > 0)
    val priorBid = if (isBidding) bidding?.latestBidForSeat(player.seat) else null
    val hasPassed = isBidding && bidding?.hasPassed(player.seat) == true
    val isDeclarer = state.declarerSeat == player.seat
    val isPartner = !state.solo && state.partnerSeat == player.seat
    val isFrozen = state.isSeatFrozen(player.seat)

    val hasContent = isBidding && (isHighestBidder || priorBid != null || hasPassed) ||
        isDeclarer || isPartner || isFrozen || state.usesIndividualScores()
    if (!hasContent) return

    Row(
        modifier = modifier.testTag("shelem_viewer_south_anchor"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (isBidding) {
            ShelemSeatBidBadge(
                seat = player.seat,
                isHighestBidder = isHighestBidder,
                highestBid = bidding?.highestBid ?: 0,
                priorBid = priorBid,
                hasPassed = hasPassed,
                strings = strings,
            )
        }
        if (isDeclarer || isPartner) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ShelemPalette.HudPillDark,
                border = BorderStroke(
                    1.dp,
                    if (isDeclarer) ShelemPalette.DeclarerCrownGold else ShelemPalette.PartnerEmerald,
                ),
            ) {
                Text(
                    text = if (isDeclarer) {
                        if (strings.isPersian) "★ شما حاکمید" else "★ You are Declarer"
                    } else {
                        if (strings.isPersian) "شما شریک هستید" else "You are Partner"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Black),
                    color = if (isDeclarer) ShelemPalette.DeclarerCrownGold else ShelemPalette.PartnerEmerald,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                )
            }
        }
        if (state.usesIndividualScores()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ShelemPalette.HudPillDark,
                border = BorderStroke(1.dp, ShelemPalette.HudPillBorder),
            ) {
                Text(
                    text = if (strings.isPersian) {
                        "امتیاز شما: ${strings.digits(state.seatScore(player.seat))}"
                    } else {
                        "You: ${state.seatScore(player.seat)}"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = IvoryCardSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
        if (isFrozen) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ShelemPalette.FrozenIceBg,
                border = BorderStroke(1.dp, ShelemPalette.FrozenIceBorder),
                modifier = Modifier.testTag("shelem_viewer_frozen_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.AcUnit,
                        contentDescription = null,
                        tint = ShelemPalette.FrozenIceAccent,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = if (strings.isPersian) "یخ‌زده (باید تعهد بدهید)" else "Frozen (Must Bid)",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                        color = ShelemPalette.FrozenIceAccent,
                    )
                }
            }
        }
    }
}

/**
 * Per-seat auction badge:
 * - Current highest/last bidder renders BOLD & gilded so leadership is unmistakable.
 * - Earlier outbid players keep their previous bid amount clearly visible (even if they later passed).
 * - Players who passed without bidding show a subtle dimmed Pass chip.
 */
@Composable
private fun ShelemSeatBidBadge(
    seat: Int,
    isHighestBidder: Boolean,
    highestBid: Int,
    priorBid: Int?,
    hasPassed: Boolean,
    strings: ShelemStringBundle,
) {
    when {
        isHighestBidder && highestBid > 0 -> {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ShelemPalette.BidLeaderBg,
                border = BorderStroke(1.5.dp, ShelemPalette.BrassGlow),
                shadowElevation = 6.dp,
                modifier = Modifier.testTag("shelem_bid_leader_badge_$seat"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Gavel,
                        contentDescription = null,
                        tint = ShelemPalette.BidLeaderText,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = strings.digits(highestBid),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                        ),
                        color = ShelemPalette.BidLeaderText,
                    )
                }
            }
        }

        priorBid != null && priorBid > 0 -> {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ShelemPalette.BidPriorBg,
                border = BorderStroke(1.dp, ShelemPalette.FiligreeGold.copy(alpha = if (hasPassed) 0.38f else 0.72f)),
                modifier = Modifier.testTag("shelem_prior_bid_badge_$seat"),
            ) {
                Text(
                    text = if (hasPassed) {
                        if (strings.isPersian) "${strings.digits(priorBid)} · پاس" else "$priorBid · Pass"
                    } else {
                        strings.digits(priorBid)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (hasPassed) IvoryCardSurface.copy(alpha = 0.65f) else ShelemPalette.FiligreeGoldBright,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }

        hasPassed -> {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ShelemPalette.SeatCardPassed,
                border = BorderStroke(0.8.dp, IvoryCardSurface.copy(alpha = 0.22f)),
                modifier = Modifier.testTag("shelem_passed_badge_$seat"),
            ) {
                Text(
                    text = strings.pass,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = IvoryCardSurface.copy(alpha = 0.58f),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }
    }
}

/**
 * Floating Action Dock positioned cleanly right above the fanned hand so the Persian felt table,
 * opponent ring, and center trick remain unobstructed across Bidding, 5P Partner Selection/Response,
 * Widow Burial, Solo Trump, and Raised-Card Play confirmation.
 */
@Composable
fun ShelemFloatingActionDock(
    state: ShelemMatchState,
    viewerSeat: Int?,
    canAct: Boolean,
    bidDraft: ShelemBidDraft,
    onBidDraftChange: (ShelemBidDraft) -> Unit,
    onSubmitBid: (Int) -> Unit,
    onPassBid: () -> Unit,
    onProposePartner: (Int) -> Unit,
    onGoSolo: () -> Unit,
    onRespondPartner: (Boolean) -> Unit,
    selectedBuryIds: Set<String>,
    onConfirmBury: () -> Unit,
    onDeclareSoloTrump: (ShelemSuit) -> Unit,
    raisedCard: ShelemCard?,
    onPlayRaisedCard: (String) -> Unit,
    strings: ShelemStringBundle,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val seat = viewerSeat ?: return

    // Only render when there's an interactive dock control or active prompt
    val shouldShow = when (state.phase) {
        ShelemPhase.BIDDING,
        ShelemPhase.PARTNER_SELECTION,
        ShelemPhase.PARTNER_RESPONSE,
        ShelemPhase.WIDOW_DISCARD,
        ShelemPhase.SOLO_TRUMP,
        -> true
        ShelemPhase.PLAYING -> raisedCard != null && canAct
        else -> false
    }
    if (!shouldShow) return

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ShelemPalette.DockGlassBg,
        border = BorderStroke(1.2.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.7f)),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("shelem_floating_action_dock"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (state.phase) {
                ShelemPhase.BIDDING -> {
                    val bidding = state.bidding
                    val submitEnabled = ShelemBiddingRules.canSubmit(bidDraft, state.rules, bidding, seat, canAct)
                    val passEnabled = ShelemBiddingRules.passEnabled(bidding, seat, canAct)
                    if (!canAct) {
                        val activeName = state.playerAt(bidding?.currentSeat)?.name.orEmpty()
                        Text(
                            text = if (strings.isPersian) "در انتظار پیشنهاد $activeName…" else "Waiting for $activeName to bid…",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ShelemPalette.FiligreeGoldBright,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // -5 stepper
                            Surface(
                                shape = CircleShape,
                                color = ShelemPalette.EmeraldFeltMid,
                                border = BorderStroke(1.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.65f)),
                                modifier = Modifier.size(44.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics.cardTap()
                                        onBidDraftChange(bidDraft.decrease())
                                    },
                                    enabled = bidDraft.canDecrease,
                                    modifier = Modifier.testTag("shelem_bid_minus_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = "-",
                                        tint = if (bidDraft.canDecrease) IvoryCardSurface else IvoryCardSurface.copy(alpha = 0.3f),
                                    )
                                }
                            }

                            // Primary Bid Confirm Button
                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    onSubmitBid(bidDraft.value)
                                },
                                enabled = submitEnabled,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ShelemPalette.FiligreeGold,
                                    contentColor = ShelemPalette.EmeraldFeltShadow,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .testTag("shelem_bid_confirm_btn"),
                            ) {
                                Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                val label = if (bidDraft.isSlam) {
                                    if (strings.isPersian) "شلم ${strings.digits(bidDraft.value)}" else "SHELEM ${bidDraft.value}"
                                } else {
                                    if (strings.isPersian) "پیشنهاد ${strings.digits(bidDraft.value)}" else "Bid ${bidDraft.value}"
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                    maxLines = 1,
                                )
                            }

                            // +5 stepper
                            Surface(
                                shape = CircleShape,
                                color = ShelemPalette.EmeraldFeltMid,
                                border = BorderStroke(1.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.65f)),
                                modifier = Modifier.size(44.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics.cardTap()
                                        onBidDraftChange(bidDraft.increase())
                                    },
                                    enabled = bidDraft.canIncrease,
                                    modifier = Modifier.testTag("shelem_bid_plus_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "+",
                                        tint = if (bidDraft.canIncrease) IvoryCardSurface else IvoryCardSurface.copy(alpha = 0.3f),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    onPassBid()
                                },
                                enabled = passEnabled,
                                shape = RoundedCornerShape(11.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (passEnabled) ShelemPalette.DefenderRose else IvoryCardSurface.copy(alpha = 0.2f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp)
                                    .testTag("shelem_bid_pass_btn"),
                            ) {
                                Text(
                                    text = if (strings.isPersian) "پاس" else "Pass",
                                    color = if (passEnabled) ShelemPalette.DefenderRose else IvoryCardSurface.copy(alpha = 0.4f),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    onBidDraftChange(bidDraft.setToSlam())
                                },
                                enabled = !bidDraft.isSlam && bidDraft.isWithinBounds,
                                shape = RoundedCornerShape(11.dp),
                                border = BorderStroke(1.dp, ShelemPalette.LegalGlowGold.copy(alpha = 0.8f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp)
                                    .testTag("shelem_bid_slam_shortcut_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = ShelemPalette.LegalGlowGold,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (strings.isPersian) "شلم (${strings.digits(state.rules.slamBid)})" else "Shelem (${state.rules.slamBid})",
                                    color = ShelemPalette.LegalGlowGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                ShelemPhase.PARTNER_SELECTION -> {
                    val ps = state.partnerState
                    if (!canAct || ps == null) {
                        val declarerName = state.declarer?.name.orEmpty()
                        Text(
                            text = if (strings.isPersian) "$declarerName در حال انتخاب شریک ۵نفره…" else "$declarerName is choosing a 5-player partner…",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ShelemPalette.FiligreeGoldBright,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Text(
                            text = if (strings.isPersian) "شریک خود را انتخاب کنید یا تنها (بدون منفی دوبرابر) بازی کنید:" else "Invite a partner or go Solo (exempt from Double-Negative):",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.players.filter { ps.isEligible(it.seat) }.forEach { candidate ->
                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        onProposePartner(candidate.seat)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = ShelemPalette.EmeraldFeltMid,
                                    border = BorderStroke(1.dp, ShelemPalette.PartnerEmerald),
                                    modifier = Modifier.testTag("shelem_partner_candidate_${candidate.seat}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        PixelAvatarMedallion(
                                            avatarId = candidate.avatarId,
                                            ringColor = ShelemPalette.PartnerEmerald,
                                            size = 24.dp,
                                        )
                                        Text(
                                            text = candidate.name,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = IvoryCardSurface,
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    onGoSolo()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = ShelemPalette.FiligreeGold.copy(alpha = 0.22f),
                                border = BorderStroke(1.2.dp, ShelemPalette.FiligreeGoldBright),
                                modifier = Modifier.testTag("shelem_go_solo_btn"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = ShelemPalette.FiligreeGoldBright, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (strings.isPersian) "تکی (تنها)" else "Go Solo",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ShelemPalette.FiligreeGoldBright,
                                    )
                                }
                            }
                        }
                    }
                }

                ShelemPhase.PARTNER_RESPONSE -> {
                    val declarerName = state.declarer?.name.orEmpty()
                    if (!canAct) {
                        val candidateName = state.playerAt(state.partnerState?.pendingCandidateSeat)?.name.orEmpty()
                        Text(
                            text = if (strings.isPersian) "در انتظار پاسخ $candidateName به دعوت شراکت…" else "Waiting for $candidateName to answer partner invite…",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ShelemPalette.FiligreeGoldBright,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Text(
                            text = if (strings.isPersian) {
                                "$declarerName شما را به شراکت دعوت کرد (تعهد ${strings.digits(state.bidding?.highestBid ?: 0)})"
                            } else {
                                "$declarerName invited you to partner on Bid ${state.bidding?.highestBid ?: 0}"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    onRespondPartner(false)
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.2.dp, ShelemPalette.DefenderRose),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .testTag("shelem_partner_decline_btn"),
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, tint = ShelemPalette.DefenderRose, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (strings.isPersian) "رد دعوت" else "Decline", color = ShelemPalette.DefenderRose, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    onRespondPartner(true)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ShelemPalette.PartnerEmerald,
                                    contentColor = ShelemPalette.EmeraldFeltShadow,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .testTag("shelem_partner_accept_btn"),
                            ) {
                                Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (strings.isPersian) "قبول شراکت" else "Accept", fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }

                ShelemPhase.WIDOW_DISCARD -> {
                    val needed = state.rules.widowSize
                    val ready = selectedBuryIds.size == needed
                    if (!canAct) {
                        val declarerName = state.declarer?.name.orEmpty()
                        Text(
                            text = if (strings.isPersian) "$declarerName در حال دفن ${strings.digits(needed)} کارت زمین…" else "$declarerName is burying $needed widow cards…",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ShelemPalette.FiligreeGoldBright,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (strings.isPersian) {
                                        "دفن کارت‌های زمین (${strings.digits(selectedBuryIds.size)}/${strings.digits(needed)})"
                                    } else {
                                        "Bury Widow (${selectedBuryIds.size}/$needed)"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ShelemPalette.SelectedLiftCyan,
                                )
                                Text(
                                    text = if (strings.isPersian) "روی کارت‌های دست خود بزنید تا انتخاب شوند." else "Tap cards in your hand to bury face-down.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IvoryCardSurface.copy(alpha = 0.78f),
                                )
                            }
                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    onConfirmBury()
                                },
                                enabled = ready,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ShelemPalette.SelectedLiftCyan,
                                    contentColor = ShelemPalette.EmeraldFeltShadow,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("shelem_bury_widow_btn"),
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (strings.isPersian) "دفن زمین" else "Bury", fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }

                ShelemPhase.SOLO_TRUMP -> {
                    if (!canAct) {
                        val declarerName = state.declarer?.name.orEmpty()
                        Text(
                            text = if (strings.isPersian) "$declarerName در حال اعلام خال حکم…" else "$declarerName is naming the trump suit…",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ShelemPalette.FiligreeGoldBright,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        val hand = state.playerAt(seat)?.hand.orEmpty()
                        Text(
                            text = if (strings.isPersian) "خال حکم دست را انتخاب کنید:" else "Choose your trump suit:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ShelemPalette.FiligreeGoldBright,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ShelemSuit.entries.forEach { suit ->
                                val suitCount = hand.count { it.suit == suit }
                                val suitColor = if (suit.isRed) ShelemPalette.SuitCrimsonBright else IvoryCardSurface
                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        onDeclareSoloTrump(suit)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = ShelemPalette.EmeraldFeltMid,
                                    border = BorderStroke(1.2.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.72f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("shelem_solo_trump_${suit.id}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = suit.symbol,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                            color = suitColor,
                                        )
                                        Text(
                                            text = if (strings.isPersian) strings.digits(suitCount) else "$suitCount",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ShelemPalette.FiligreeGoldBright,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ShelemPhase.PLAYING -> {
                    val card = raisedCard ?: return@Column
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isPersian) card.accessibilityLabelFa else card.accessibilityLabelEn,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = ShelemPalette.LegalGlowGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (strings.isPersian) "دوباره لمس کنید یا به بالا بکشید" else "Tap card again or swipe up to play",
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryCardSurface.copy(alpha = 0.78f),
                                maxLines = 1,
                            )
                        }
                        Button(
                            onClick = {
                                haptics.cardTap()
                                onPlayRaisedCard(card.id)
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShelemPalette.LegalGlowGold,
                                contentColor = ShelemPalette.EmeraldFeltShadow,
                            ),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("shelem_play_raised_card_btn"),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (strings.isPersian) "بازی کارت" else "Play", fontWeight = FontWeight.Black)
                        }
                    }
                }

                else -> Unit
            }
        }
    }
}
