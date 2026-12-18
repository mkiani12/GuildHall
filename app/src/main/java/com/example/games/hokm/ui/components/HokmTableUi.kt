package com.example.games.hokm.ui.components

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.HokmPalette
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.ShelemPalette
import com.example.games.hokm.model.HokmCard
import com.example.games.hokm.model.HokmMatchState
import com.example.games.hokm.model.HokmPhase
import com.example.games.hokm.model.HokmPlay
import com.example.games.hokm.model.HokmPlayer
import com.example.games.hokm.model.HokmTrick
import com.example.games.hokm.model.HokmTrumpMode
import com.example.games.hokm.ui.HokmStringBundle
import com.example.games.hokm.viewmodel.HokmDramaticCue
import com.example.games.hokm.viewmodel.HokmDramaticCueKind
import com.example.games.shelem.ui.components.CARD_THROW_DURATION_MS
import com.example.games.shelem.ui.components.CompactEdgeSeatPoint
import com.example.games.shelem.ui.components.HumanCardSweepEasing
import com.example.games.shelem.ui.components.LocalCardThrowCoordinator
import com.example.games.shelem.ui.components.MutableCardFlightPose
import com.example.games.shelem.ui.components.MutableOffsetHolder
import com.example.games.shelem.ui.components.PhysicalCardThrowEasing
import com.example.games.shelem.ui.components.PlacedOpponentEdgeFan
import com.example.games.shelem.ui.components.ShelemPlayingCard
import com.example.games.shelem.ui.components.TRICK_SWEEP_DURATION_MS
import com.example.games.shelem.ui.components.TRICK_SWEEP_STAGGER_MS
import com.example.games.shelem.ui.components.computeCompactEdgeTableGeometry
import com.example.games.shelem.ui.components.computeCurvedSweepPose
import com.example.games.shelem.ui.components.evaluatePhysicalCardThrowPose
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Full-screen Royal Sapphire & Antique Gold Persian silk carpet backdrop.
 * Zero center circle/oval — the woven carpet flows uninterrupted edge-to-edge.
 */
@Composable
fun HokmSapphireCarpetBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HokmPalette.SapphireCarpetBase),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hokm_royal_carpet),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .testTag("hokm_royal_carpet_backdrop"),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        HokmPalette.SapphireCarpetGlow,
                        HokmPalette.SapphireCarpetVignette.copy(alpha = 0.52f),
                        HokmPalette.SapphireCarpetVignette,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.44f),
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
 * Compact top Match Score, Declared Hokm / Saras / Naras, and Live Hand Trick Ribbon.
 */
@Composable
fun HokmScoreRibbon(
    state: HokmMatchState,
    strings: HokmStringBundle,
    onOpenScoreboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val trump = state.trumpMode
    val baamActive = state.baamPursuitActive
    val showTricks = state.phase == HokmPhase.PLAYING || state.phase == HokmPhase.BAAM_DECISION
    val targetTricks = if (baamActive) 13 else 7

    Surface(
        onClick = onOpenScoreboard,
        shape = RoundedCornerShape(16.dp),
        color = HokmPalette.HudPillDark,
        border = BorderStroke(
            width = if (baamActive) 1.5.dp else 1.dp,
            color = if (baamActive) HokmPalette.BaamRoyalAccent else HokmPalette.HudPillBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("hokm_score_ribbon"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Team A Match Points
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.teamAShort,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = HokmPalette.TeamAGold,
                        maxLines = 1,
                    )
                    GuildAnimatedCounterText(
                        numericValue = state.teamScore(0),
                        formattedText = "★ ${strings.digits(state.teamScore(0))} / ${strings.digits(state.rules.targetScore)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = IvoryCardSurface,
                    )
                }

                // Center Hokm / Saras / Naras Pill
                GuildChangePopBox(triggerKey = "${trump?.name}_$baamActive", peakScale = 1.14f) {
                    val centerBorderColor by animateColorAsState(
                        targetValue = when {
                            baamActive -> HokmPalette.BaamRoyalAccent
                            trump?.isSaras == true -> HokmPalette.SarasCyan
                            trump?.isNaras == true -> HokmPalette.NarasRose
                            else -> ShelemPalette.FiligreeGold.copy(alpha = 0.65f)
                        },
                        animationSpec = tween(260),
                        label = "hokm_trump_border",
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HokmPalette.HudPillChip,
                        border = BorderStroke(
                            width = 1.2.dp,
                            color = centerBorderColor,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (trump != null) {
                                val symbolColor = when {
                                    trump.isSaras -> HokmPalette.SarasCyan
                                    trump.isNaras -> HokmPalette.NarasRose
                                    trump.suit?.isRed == true -> ShelemPalette.SuitCrimsonBright
                                    else -> IvoryCardSurface
                                }
                                Text(
                                    text = trump.symbol,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = symbolColor,
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = strings.trumpLabel(trump),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ShelemPalette.FiligreeGoldBright,
                                    maxLines = 1,
                                )
                                val sub = if (baamActive) {
                                    if (strings.isPersian) "تلاش برای بام ۱۳–۰!" else "BAAM PUSH · 13–0"
                                } else {
                                    val hakemName = state.hakem?.name.orEmpty()
                                    if (strings.isPersian) "حاکم: $hakemName" else "Hakem: $hakemName"
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                                    color = if (baamActive) HokmPalette.BaamRoyalAccent else IvoryCardSurface.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Team B Match Points
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = strings.teamBShort,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = HokmPalette.TeamBAzure,
                        maxLines = 1,
                    )
                    GuildAnimatedCounterText(
                        numericValue = state.teamScore(1),
                        formattedText = "★ ${strings.digits(state.teamScore(1))} / ${strings.digits(state.rules.targetScore)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = IvoryCardSurface,
                    )
                }
            }

            // Live Trick Tally Bar with animated spring trick-race fills
            if (showTricks) {
                val teamATricks = state.teamTrickCount(0)
                val teamBTricks = state.teamTrickCount(1)
                val teamAFrac by animateFloatAsState(
                    targetValue = (teamATricks.toFloat() / targetTricks.coerceAtLeast(1)).coerceIn(0f, 1f),
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    label = "hokm_team_a_trick_frac",
                )
                val teamBFrac by animateFloatAsState(
                    targetValue = (teamBTricks.toFloat() / targetTricks.coerceAtLeast(1)).coerceIn(0f, 1f),
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    label = "hokm_team_b_trick_frac",
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (baamActive) HokmPalette.BaamRoyalBg else HokmPalette.HudPillChip.copy(alpha = 0.85f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("hokm_live_trick_bar"),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        GuildAnimatedCounterText(
                            numericValue = teamATricks,
                            formattedText = if (strings.isPersian) {
                                "دست تیم ۱: ${strings.digits(teamATricks)} / ${strings.digits(targetTricks)}"
                            } else {
                                "Team A: $teamATricks / $targetTricks"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                            color = HokmPalette.TeamAGold,
                        )
                        if (baamActive) {
                            GuildChangePopBox(triggerKey = "baam_$teamATricks$teamBTricks", peakScale = 1.15f) {
                                Text(
                                    text = if (strings.isPersian) "★ تعقیب بام" else "★ BAAM",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Black),
                                    color = HokmPalette.BaamRoyalAccent,
                                )
                            }
                        } else if (teamATricks == 0 || teamBTricks == 0) {
                            val leaderTricks = maxOf(teamATricks, teamBTricks)
                            if (leaderTricks >= 4) {
                                GuildChangePopBox(triggerKey = leaderTricks, peakScale = 1.16f) {
                                    Text(
                                        text = if (strings.isPersian) "خطر کُت!" else "KOT ALERT",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Black),
                                        color = HokmPalette.KotAmberAccent,
                                    )
                                }
                            }
                        }
                        GuildAnimatedCounterText(
                            numericValue = teamBTricks,
                            formattedText = if (strings.isPersian) {
                                "دست تیم ۲: ${strings.digits(teamBTricks)} / ${strings.digits(targetTricks)}"
                            } else {
                                "Team B: $teamBTricks / $targetTricks"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                            color = HokmPalette.TeamBAzure,
                        )
                    }
                    // Dual opposing trick race progress meters
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(IvoryCardSurface.copy(alpha = 0.12f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(teamAFrac)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(HokmPalette.TeamAGold),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(IvoryCardSurface.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(teamBFrac)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(HokmPalette.TeamBAzure),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Static 4-player open Royal Sapphire carpet table stage.
 * - Zero center colored circle (pure carpet background).
 * - Compact Shelem-style edge profiles + visible fanned miniature opponent hands hugging edges.
 * - Human-like curved Bézier card tosses with subtle wrist spin & staggered winner sweeps.
 */
@Composable
fun HokmRoundTableStage(
    state: HokmMatchState,
    viewerSeat: Int,
    deckSkin: ShelemDeckSkin,
    strings: HokmStringBundle,
    modifier: Modifier = Modifier,
    heldCompletedTrick: HokmTrick? = null,
    trickSweepActive: Boolean = false,
    dramaticCue: HokmDramaticCue? = null,
    onDismissDramaticCue: () -> Unit = {},
) {
    val displayedTrick = heldCompletedTrick ?: state.currentTrick
    val plays = displayedTrick?.plays.orEmpty()
    val density = LocalDensity.current
    val stageRootOrigin = remember { MutableOffsetHolder() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                stageRootOrigin.x = pos.x
                stageRootOrigin.y = pos.y
            }
            .testTag("hokm_round_table_stage"),
    ) {
        val stageW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val stageH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val compactTable = maxHeight < 290.dp || maxWidth < 380.dp

        val topSeatW = if (compactTable) 90.dp else 104.dp
        val topSeatH = if (compactTable) 46.dp else 52.dp
        val sideSeatW = if (compactTable) 62.dp else 70.dp
        val sideSeatH = if (compactTable) 62.dp else 70.dp
        val preferredCardW = if (compactTable) 46.dp else 54.dp
        val preferredCardH = if (compactTable) 66.dp else 78.dp

        val geometry = remember(stageW, stageH, compactTable) {
            with(density) {
                computeCompactEdgeTableGeometry(
                    stageW = stageW,
                    stageH = stageH,
                    seatCount = 4,
                    topSeatWPx = topSeatW.toPx(),
                    topSeatHPx = topSeatH.toPx(),
                    sideSeatWPx = sideSeatW.toPx(),
                    sideSeatHPx = sideSeatH.toPx(),
                    cardWPx = preferredCardW.toPx(),
                    cardHPx = preferredCardH.toPx(),
                    southPadPx = (if (compactTable) 30.dp else 36.dp).toPx(),
                    edgeHandPeekPx = (if (compactTable) 14.dp else 16.dp).toPx(),
                    clearancePx = 8.dp.toPx(),
                )
            }
        }
        val cardWPx = geometry.fittedCardWPx.takeIf { it > 0f } ?: with(density) { preferredCardW.toPx() }
        val cardHPx = geometry.fittedCardHPx.takeIf { it > 0f } ?: with(density) { preferredCardH.toPx() }
        val trickCardW = with(density) { cardWPx.toDp() }
        val trickCardH = with(density) { cardHPx.toDp() }

        // 1. Open Royal Sapphire Carpet — only subtle antique-gold lane ticks near each seat
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("hokm_open_carpet_arena"),
        ) {
            geometry.seats.forEach { seatPt ->
                val cosA = cos(seatPt.angleRad).toFloat()
                val sinA = sin(seatPt.angleRad).toFloat()
                val p1 = Offset(geometry.cx + cosA * geometry.ringRx * 0.68f, geometry.cy + sinA * geometry.ringRy * 0.68f)
                val p2 = Offset(geometry.cx + cosA * geometry.ringRx * 0.84f, geometry.cy + sinA * geometry.ringRy * 0.84f)
                drawLine(
                    color = ShelemPalette.FiligreeGold.copy(alpha = 0.28f),
                    start = p1,
                    end = p2,
                    strokeWidth = 1.2.dp.toPx(),
                )
            }
        }

        // 2. Center Arena: Ace-Draw Hakem Selection OR Thrown Trick Cards OR Active Turn Prompt
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("hokm_center_trick_arena"),
        ) {
            if (state.phase == HokmPhase.HAKEM_SELECTION) {
                val winningDraw = state.hakemDrawCards.lastOrNull()
                val hakemName = state.hakem?.name.orEmpty()
                Column(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (geometry.cx - stageW * 0.5f).roundToInt(),
                                (geometry.cy - stageH * 0.5f).roundToInt(),
                            )
                        }
                        .align(Alignment.Center)
                        .testTag("hokm_ace_draw_center"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (winningDraw != null) {
                        ShelemPlayingCard(
                            card = winningDraw.card.toRenderCard(),
                            deckSkin = deckSkin,
                            isPersian = strings.isPersian,
                            width = if (compactTable) 56.dp else 66.dp,
                            height = if (compactTable) 82.dp else 96.dp,
                            isHighlighted = true,
                            compact = compactTable,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ShelemPalette.BidLeaderBg,
                        border = BorderStroke(1.4.dp, ShelemPalette.BrassGlow),
                        shadowElevation = 6.dp,
                    ) {
                        Text(
                            text = if (strings.isPersian) "★ تک افتاد · حاکم: $hakemName" else "★ Ace Drawn · Hakem: $hakemName",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                            color = ShelemPalette.BidLeaderText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            } else if (plays.isNotEmpty()) {
                val winnerSeat = displayedTrick?.winnerSeat
                val winnerRel = winnerSeat?.let { Math.floorMod(it - viewerSeat, 4) }
                val winnerPoint = winnerRel?.let { geometry.seats.getOrNull(it) }

                plays.forEachIndexed { playIndex, play ->
                    val rel = Math.floorMod(play.seat - viewerSeat, 4)
                    val seatPoint = geometry.seats.getOrElse(rel) { geometry.seats.first() }
                    val isWinner = winnerSeat != null && winnerSeat == play.seat
                    val playKey = "${state.roundNumber}_${displayedTrick?.index ?: 0}_${play.seat}_${play.card.id}"
                    key(playKey) {
                        HokmThrownTrickCard(
                            play = play,
                            playOrder = playIndex,
                            seatPoint = seatPoint,
                            winnerPoint = winnerPoint,
                            stageRootOrigin = stageRootOrigin,
                            centerX = geometry.cx,
                            centerY = geometry.cy,
                            sweepActive = trickSweepActive && heldCompletedTrick != null,
                            cardW = trickCardW,
                            cardH = trickCardH,
                            cardWPx = cardWPx,
                            cardHPx = cardHPx,
                            zOrder = if (isWinner && heldCompletedTrick != null) 20f else 10f + playIndex,
                            isTrump = state.trumpMode?.suit != null && play.card.suit == state.trumpMode.suit,
                            isWinner = isWinner,
                            deckSkin = deckSkin,
                            isPersian = strings.isPersian,
                            compact = compactTable,
                        )
                    }
                }

                // Winner callout pill docked cleanly in the dedicated bottom reserve strip so it NEVER covers any played card
                if (heldCompletedTrick != null && winnerSeat != null) {
                    val winnerName = state.playerAt(winnerSeat)?.name.orEmpty()
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ShelemPalette.BidLeaderBg,
                        border = BorderStroke(1.3.dp, ShelemPalette.BrassGlow),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp)
                            .zIndex(22f)
                            .testTag("hokm_trick_winner_pill"),
                    ) {
                        Text(
                            text = if (strings.isPersian) "★ دست برای $winnerName" else "★ $winnerName wins trick",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Black),
                            color = ShelemPalette.BidLeaderText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
            } else {
                val activeName = state.playerAt(state.currentSeat)?.name.orEmpty()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HokmPalette.HudPillDark.copy(alpha = 0.90f),
                    border = BorderStroke(
                        width = if (state.baamPursuitActive) 1.4.dp else 1.dp,
                        color = if (state.baamPursuitActive) HokmPalette.BaamRoyalAccent else HokmPalette.HudPillBorder,
                    ),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (geometry.cx - stageW * 0.5f).roundToInt(),
                                (geometry.cy - stageH * 0.5f).roundToInt(),
                            )
                        }
                        .align(Alignment.Center),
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

        // 3. Perimeter Seats + Visible Edge-Hugging Opponent Fanned Hands (East = 1, North = 2, West = 3)
        for (offset in 1 until 4) {
            val seat = (viewerSeat + offset) % 4
            val player = state.playerAt(seat) ?: continue
            val pt = geometry.seats[offset]
            val plaqueW = if (pt.isSideSeat) sideSeatW else topSeatW
            val xPx = (pt.seatCenterX - pt.plaqueWidthPx / 2f)
                .coerceIn(2f, (stageW - pt.plaqueWidthPx - 2f).coerceAtLeast(2f))
            val yPx = (pt.seatCenterY - pt.plaqueHeightPx / 2f)
                .coerceIn(2f, (stageH - pt.plaqueHeightPx - 2f).coerceAtLeast(2f))

            PlacedOpponentEdgeFan(
                cardCount = player.hand.size,
                edgeSide = pt.edgeSide,
                seatCenterX = pt.seatCenterX,
                seatCenterY = pt.seatCenterY,
                stageW = stageW,
                stageH = stageH,
                deckSkin = deckSkin,
                seatIndex = seat,
                compact = compactTable,
                zOrder = 14f,
            )

            Box(
                modifier = Modifier
                    .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                    .width(plaqueW)
                    .zIndex(25f),
                contentAlignment = Alignment.Center,
            ) {
                HokmSeatPlaque(
                    player = player,
                    state = state,
                    viewerSeat = viewerSeat,
                    strings = strings,
                    compact = compactTable,
                    verticalSideLayout = pt.isSideSeat,
                )
            }
        }

        // 4. Dramatic Kot / Hakem Koti / Baam / Par-Baam Banner
        if (dramaticCue != null) {
            HokmDramaticAlertBanner(
                cue = dramaticCue,
                strings = strings,
                onDismiss = onDismissDramaticCue,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 20.dp)
                    .zIndex(40f),
            )
        }
    }
}

@Composable
private fun HokmThrownTrickCard(
    play: HokmPlay,
    playOrder: Int,
    seatPoint: CompactEdgeSeatPoint,
    winnerPoint: CompactEdgeSeatPoint?,
    stageRootOrigin: MutableOffsetHolder,
    centerX: Float,
    centerY: Float,
    sweepActive: Boolean,
    cardW: Dp,
    cardH: Dp,
    cardWPx: Float,
    cardHPx: Float,
    zOrder: Float,
    isTrump: Boolean,
    isWinner: Boolean,
    deckSkin: ShelemDeckSkin,
    isPersian: Boolean,
    compact: Boolean,
) {
    val coordinator = LocalCardThrowCoordinator.current
    val boundFlight = remember(play.card.id) {
        coordinator?.bindTableTarget(
            cardId = play.card.id,
            landRootX = stageRootOrigin.x + seatPoint.cardLandingX,
            landRootY = stageRootOrigin.y + seatPoint.cardLandingY,
            finalAngleDeg = seatPoint.cardAngleDeg,
            cardW = cardW,
            cardH = cardH,
            cardWPx = cardWPx,
            compact = compact,
            isWinner = isWinner,
        )
    }
    SideEffect {
        if (boundFlight != null && boundFlight.isOverlayActive) {
            coordinator?.updateBoundTarget(
                flight = boundFlight,
                landRootX = stageRootOrigin.x + seatPoint.cardLandingX,
                landRootY = stageRootOrigin.y + seatPoint.cardLandingY,
                finalAngleDeg = seatPoint.cardAngleDeg,
                isWinner = isWinner,
            )
        }
    }

    val throwProgress = remember(play.card.id) { Animatable(if (boundFlight != null) 1f else 0f) }
    val sweepProgress = remember(play.card.id) { Animatable(0f) }
    var isLocalThrowInFlight by remember(play.card.id) { mutableStateOf(boundFlight == null) }
    val poseScratch = remember(play.card.id) { MutableCardFlightPose() }

    LaunchedEffect(play.card.id) {
        if (boundFlight == null) {
            throwProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = CARD_THROW_DURATION_MS, easing = PhysicalCardThrowEasing),
            )
            isLocalThrowInFlight = false
        }
    }

    LaunchedEffect(sweepActive) {
        if (sweepActive) {
            delay(playOrder * TRICK_SWEEP_STAGGER_MS)
            sweepProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = TRICK_SWEEP_DURATION_MS, easing = HumanCardSweepEasing),
            )
        } else {
            sweepProgress.snapTo(0f)
        }
    }

    val spinSign = if (cos(seatPoint.angleRad) >= 0.0) -1f else 1f
    val halfW = cardWPx / 2f
    val halfH = cardHPx / 2f
    val winnerHighlight = isWinner && !sweepActive

    Box(
        modifier = Modifier
            .zIndex(zOrder)
            .graphicsLayer {
                if (boundFlight != null && boundFlight.isOverlayActive) {
                    translationX = seatPoint.cardLandingX - halfW
                    translationY = seatPoint.cardLandingY - halfH
                    alpha = 0f
                    return@graphicsLayer
                }
                evaluatePhysicalCardThrowPose(
                    startX = seatPoint.handAnchorX,
                    startY = seatPoint.handAnchorY,
                    landX = seatPoint.cardLandingX,
                    landY = seatPoint.cardLandingY,
                    progress = throwProgress.value,
                    finalAngleDeg = seatPoint.cardAngleDeg,
                    spinSign = spinSign,
                    isWinnerHighlight = winnerHighlight,
                    out = poseScratch,
                )
                val sp = sweepProgress.value
                if (sp > 0.001f) {
                    val swept = computeCurvedSweepPose(
                        fromX = poseScratch.x,
                        fromY = poseScratch.y,
                        targetX = winnerPoint?.handAnchorX ?: seatPoint.cardLandingX,
                        targetY = winnerPoint?.handAnchorY ?: seatPoint.cardLandingY,
                        centerX = centerX,
                        centerY = centerY,
                        sweepProgress = sp,
                        baseAngleDeg = poseScratch.rotationDeg,
                        baseScale = poseScratch.scale,
                    )
                    translationX = swept.x - halfW
                    translationY = swept.y - halfH
                    scaleX = swept.scale
                    scaleY = swept.scale
                    rotationZ = swept.rotationDeg
                    rotationX = swept.rotationXDeg
                    alpha = swept.alpha
                } else {
                    translationX = poseScratch.x - halfW
                    translationY = poseScratch.y - halfH
                    scaleX = poseScratch.scale
                    scaleY = poseScratch.scale
                    rotationZ = poseScratch.rotationDeg
                    rotationX = poseScratch.rotationXDeg
                    alpha = poseScratch.alpha
                }
                cameraDistance = 14f * density
            }
            .testTag("hokm_trick_card_seat_${play.seat}"),
    ) {
        ShelemPlayingCard(
            card = play.card.toRenderCard(),
            deckSkin = deckSkin,
            isPersian = isPersian,
            width = cardW,
            height = cardH,
            isTrump = isTrump,
            isHighlighted = isWinner,
            compact = compact,
            inFlight = isLocalThrowInFlight || sweepActive,
        )
    }
}

@Composable
private fun HokmSeatPlaque(
    player: HokmPlayer,
    state: HokmMatchState,
    viewerSeat: Int,
    strings: HokmStringBundle,
    compact: Boolean,
    verticalSideLayout: Boolean,
) {
    val isActive = state.currentSeat == player.seat &&
        (state.phase == HokmPhase.TRUMP_SELECTION || state.phase == HokmPhase.PLAYING || state.phase == HokmPhase.BAAM_DECISION)
    val isHakem = state.hakemSeat == player.seat
    val isPartner = (player.seat % 2) == (viewerSeat % 2) && player.seat != viewerSeat
    val accent = if (player.teamId == 0) HokmPalette.TeamAGold else HokmPalette.TeamBAzure

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) HokmPalette.SeatCardActive else HokmPalette.SeatCardIdle,
        border = BorderStroke(
            width = if (isActive) 1.6.dp else 1.dp,
            color = when {
                isActive -> ShelemPalette.LegalGlowGold
                isHakem -> HokmPalette.HakemCrownGold
                else -> accent.copy(alpha = 0.55f)
            },
        ),
        shadowElevation = if (isActive) 6.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hokm_seat_plaque_${player.seat}"),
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
                        ringColor = if (isHakem) HokmPalette.HakemCrownGold else accent,
                        size = if (compact) 24.dp else 28.dp,
                        isActive = isActive || isHakem,
                    )
                    if (player.effectiveIsBot) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(HokmPalette.HudPillDark)
                                .border(0.8.dp, ShelemPalette.FiligreeGold, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.SmartToy, contentDescription = null, tint = ShelemPalette.FiligreeGoldBright, modifier = Modifier.size(7.dp))
                        }
                    }
                }
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 9.sp else 9.5.sp, fontWeight = FontWeight.ExtraBold),
                    color = if (isActive) ShelemPalette.LegalGlowGold else IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                val badge = when {
                    isHakem -> "★ ${strings.hakem}"
                    else -> "${strings.digits(player.hand.size)} ${if (strings.isPersian) "کارت" else "cards"}"
                }
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                    color = if (isHakem) HokmPalette.HakemCrownGold else accent.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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
                    ringColor = if (isHakem) HokmPalette.HakemCrownGold else accent,
                    size = if (compact) 24.dp else 28.dp,
                    isActive = isActive || isHakem,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 9.5.sp else 10.sp, fontWeight = FontWeight.ExtraBold),
                        color = if (isActive) ShelemPalette.LegalGlowGold else IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val roleLine = buildString {
                        if (isHakem) append("★ ${strings.hakem}")
                        else if (isPartner) append(strings.partner)
                        if (player.hand.isNotEmpty()) {
                            if (isNotEmpty()) append(" · ")
                            append(strings.digits(player.hand.size))
                        }
                    }
                    Text(
                        text = roleLine,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                        color = if (isHakem) HokmPalette.HakemCrownGold else HokmPalette.PartnerTeal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Dramatic animated alert banner for Kot (+2), Hakem Koti (+3), Baam (13-0), Par-Baam, and Failed Baam.
 */
@Composable
fun HokmDramaticAlertBanner(
    cue: HokmDramaticCue,
    strings: HokmStringBundle,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "hokm_cue_pulse")
    val pulseState = infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "hokm_cue_scale",
    )

    val (bg, accent, title, detail) = when (cue.kind) {
        HokmDramaticCueKind.BAAM -> Quad(
            HokmPalette.BaamRoyalBg,
            HokmPalette.BaamRoyalAccent,
            if (strings.isPersian) "★ بام ۱۳–۰!" else "★ BAAM 13–0!",
            if (strings.isPersian) "${strings.teamName(cue.winningTeam)} کل بازی را یکجا برد!" else "${strings.teamName(cue.winningTeam)} swept all 13 tricks — Match Won!",
        )
        HokmDramaticCueKind.PAR_BAAM -> Quad(
            HokmPalette.BaamRoyalBg,
            HokmPalette.BaamRoyalAccent,
            if (strings.isPersian) "👑 پَربام ۱۳–۰!" else "👑 PAR-BAAM 13–0!",
            if (strings.isPersian) "تیم غیرحاکم هر ۱۳ دست را برد — پیروزی افسانه‌ای!" else "Defenders swept Hakem 13–0 — Instant Match Victory!",
        )
        HokmDramaticCueKind.HAKEM_KOTI -> Quad(
            HokmPalette.HakemKotiCrimsonBg,
            HokmPalette.HakemKotiCrimsonAccent,
            if (strings.isPersian) "🔥 حاکم کُتی! (+۳)" else "🔥 HAKEM KOTI! (+3)",
            if (strings.isPersian) "تیم حاکم ۷–۰ شکست خورد!" else "Hakem's team was shut out 7–0!",
        )
        HokmDramaticCueKind.KOT -> Quad(
            HokmPalette.KotAmberBg,
            HokmPalette.KotAmberAccent,
            if (strings.isPersian) "⚡ کُت ۷–۰! (+۲)" else "⚡ KOT 7–0! (+2)",
            if (strings.isPersian) "${strings.teamName(cue.winningTeam)} بدون دادن دست پیروز شد!" else "${strings.teamName(cue.winningTeam)} swept 7–0 for +2 points!",
        )
        HokmDramaticCueKind.FAILED_BAAM -> Quad(
            HokmPalette.HudPillDark,
            ShelemPalette.FiligreeGoldBright,
            if (strings.isPersian) "بام متوقف شد (+۱)" else "Baam Streak Broken (+1)",
            if (strings.isPersian) "حریف یک دست گرفت · +۱ امتیاز عادی ثبت شد" else "Opponents took a trick · +1 standard point awarded",
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(2.dp, accent),
        shadowElevation = 14.dp,
        modifier = modifier
            .graphicsLayer {
                val p = pulseState.value
                scaleX = p
                scaleY = p
            }
            .clickable(onClick = onDismiss)
            .testTag("hokm_dramatic_cue_banner"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = when (cue.kind) {
                    HokmDramaticCueKind.BAAM, HokmDramaticCueKind.PAR_BAAM -> Icons.Default.EmojiEvents
                    HokmDramaticCueKind.HAKEM_KOTI -> Icons.Default.LocalFireDepartment
                    else -> Icons.Default.AutoAwesome
                },
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = accent,
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = IvoryCardSurface,
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

/**
 * Floating Action Dock layered neatly above the hand for:
 * - Ace-Draw Hakem Confirmation
 * - 5-Card Hokm / Saras / Naras Declaration
 * - 7-0 Take Kot vs Push for 13-0 Baam Choice
 * - Raised-Card Play Confirmation
 */
@Composable
fun HokmFloatingActionDock(
    state: HokmMatchState,
    viewerSeat: Int,
    canAct: Boolean,
    isAuthoritative: Boolean,
    raisedCard: HokmCard?,
    onConfirmHakemDraw: () -> Unit,
    onDeclareTrump: (HokmTrumpMode) -> Unit,
    onDecideBaam: (Boolean) -> Unit,
    onPlayRaisedCard: (String) -> Unit,
    strings: HokmStringBundle,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val shouldShow = when (state.phase) {
        HokmPhase.HAKEM_SELECTION,
        HokmPhase.TRUMP_SELECTION,
        HokmPhase.BAAM_DECISION,
        -> true
        HokmPhase.PLAYING -> raisedCard != null && canAct
        else -> false
    }
    if (!shouldShow) return

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = HokmPalette.DockGlassBg,
        border = BorderStroke(
            width = if (state.phase == HokmPhase.BAAM_DECISION) 1.6.dp else 1.2.dp,
            color = if (state.phase == HokmPhase.BAAM_DECISION) HokmPalette.BaamRoyalAccent else ShelemPalette.FiligreeGold.copy(alpha = 0.72f),
        ),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("hokm_floating_action_dock"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (state.phase) {
                HokmPhase.HAKEM_SELECTION -> {
                    val hakemName = state.hakem?.name.orEmpty()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isPersian) "قرعه حاکم اول انجام شد" else "First Hakem Crowned",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = HokmPalette.HakemCrownGold,
                            )
                            Text(
                                text = if (strings.isPersian) "$hakemName اولین تک را دریافت کرد و ۵ کارت اول را می‌بیند." else "$hakemName drew the Ace and will inspect 5 cards to call Hokm.",
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryCardSurface.copy(alpha = 0.85f),
                            )
                        }
                        if (isAuthoritative) {
                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    onConfirmHakemDraw()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ShelemPalette.FiligreeGold,
                                    contentColor = HokmPalette.SapphireCarpetBase,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("hokm_confirm_ace_draw_btn"),
                            ) {
                                Text(if (strings.isPersian) "پخش ۵ کارت" else "Deal 5 Cards", fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }

                HokmPhase.TRUMP_SELECTION -> {
                    if (!canAct) {
                        val hakemName = state.hakem?.name.orEmpty()
                        Text(
                            text = if (strings.isPersian) "$hakemName با دیدن ۵ کارت اول در حال اعلام حکم است…" else "$hakemName is inspecting 5 cards to declare Hokm…",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ShelemPalette.FiligreeGoldBright,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Text(
                            text = if (strings.isPersian) "با توجه به ۵ کارت دست خود، حکم را اعلام کنید:" else "Inspect your first 5 cards and declare Hokm:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = HokmPalette.HakemCrownGold,
                        )
                        val hand = state.playerAt(viewerSeat)?.hand.orEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HokmTrumpMode.CLASSIC_SUITS.forEach { mode ->
                                val count = hand.count { it.suit == mode.suit }
                                val suitColor = if (mode.suit?.isRed == true) ShelemPalette.SuitCrimsonBright else IvoryCardSurface
                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        onDeclareTrump(mode)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = HokmPalette.HudPillChip,
                                    border = BorderStroke(1.3.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.8f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("hokm_declare_trump_${mode.id}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = mode.symbol,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                            color = suitColor,
                                        )
                                        Text(
                                            text = strings.digits(count),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ShelemPalette.FiligreeGoldBright,
                                        )
                                    }
                                }
                            }
                        }
                        if (state.rules.allowNoTrumpModes) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(HokmTrumpMode.SARAS, HokmTrumpMode.NARAS).forEach { mode ->
                                    val accent = if (mode == HokmTrumpMode.SARAS) HokmPalette.SarasCyan else HokmPalette.NarasRose
                                    Surface(
                                        onClick = {
                                            haptics.cardTap()
                                            onDeclareTrump(mode)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = HokmPalette.HudPillChip,
                                        border = BorderStroke(1.3.dp, accent),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("hokm_declare_trump_${mode.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = if (strings.isPersian) {
                                                    if (mode == HokmTrumpMode.SARAS) "↑ سرس (بدون حکم · تک بالا)" else "↓ نرس (بدون حکم · ۲ بالا)"
                                                } else {
                                                    if (mode == HokmTrumpMode.SARAS) "↑ Saras (No Trump · A High)" else "↓ Naras (No Trump · 2 High)"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = accent,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HokmPhase.BAAM_DECISION -> {
                    val decisionSeat = state.baamDecisionSeat ?: state.currentSeat
                    val leadingTeam = decisionSeat % 2
                    val isHakemKoti = leadingTeam != state.hakemTeam
                    val kotPts = if (isHakemKoti) 3 else 2
                    val kotLabel = if (isHakemKoti) {
                        if (strings.isPersian) "حاکم کُتی (+۳)" else "Hakem Koti (+3)"
                    } else {
                        if (strings.isPersian) "کُت (+۲)" else "Kot (+2)"
                    }

                    if (!canAct) {
                        val captain = state.playerAt(decisionSeat)?.name.orEmpty()
                        Text(
                            text = if (strings.isPersian) "$captain در نتیجه ۷–۰ بین $kotLabel و ادامه برای بام تصمیم می‌گیرد…" else "$captain is deciding at 7–0: Take $kotLabel or Push for 13–0 Baam…",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = HokmPalette.BaamRoyalAccent,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (strings.isPersian) "۷ بر صفر! کُت را می‌گیرید یا برای بام (۱۳–۰) ادامه می‌دهید؟" else "7–0 Shutout! Take $kotLabel or Push for 13–0 Baam?",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                color = HokmPalette.BaamRoyalAccent,
                            )
                            Text(
                                text = if (strings.isPersian) {
                                    "برد ۱۳–۰ کل بازی را می‌برد؛ اگر حریف ۱ دست بگیرد امتیاز به +۱ کاهش می‌یابد."
                                } else {
                                    "Sweeping 13–0 wins the whole match; losing 1 trick drops reward to +1 pt."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryCardSurface.copy(alpha = 0.84f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    onDecideBaam(false)
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.3.dp, HokmPalette.KotAmberAccent),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("hokm_take_kot_btn"),
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = HokmPalette.KotAmberAccent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (strings.isPersian) "قبول $kotLabel" else "Take +$kotPts Kot",
                                    color = HokmPalette.KotAmberAccent,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                )
                            }
                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    onDecideBaam(true)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HokmPalette.BaamRoyalAccent,
                                    contentColor = HokmPalette.SapphireCarpetBase,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("hokm_push_baam_btn"),
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (strings.isPersian) "ادامه برای بام!" else "Push Baam 13–0!",
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                HokmPhase.PLAYING -> {
                    val card = raisedCard ?: return@Column
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isPersian) card.accessibilityLabelFa() else card.accessibilityLabelEn(),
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
                                contentColor = HokmPalette.SapphireCarpetBase,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("hokm_play_raised_card_btn"),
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
