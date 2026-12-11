package com.example.games.hearts.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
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
import com.example.core.theme.HeartsPalette
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.ShelemPalette
import com.example.games.hearts.model.HeartsCard
import com.example.games.hearts.model.HeartsMatchState
import com.example.games.hearts.model.HeartsPassDirection
import com.example.games.hearts.model.HeartsPhase
import com.example.games.hearts.model.HeartsPlay
import com.example.games.hearts.model.HeartsPlayer
import com.example.games.hearts.model.HeartsTrick
import com.example.games.hearts.ui.HeartsStringBundle
import com.example.games.hearts.viewmodel.HeartsDramaticCue
import com.example.games.hearts.viewmodel.HeartsDramaticCueKind
import com.example.games.shelem.ui.components.CompactEdgeSeatPoint
import com.example.games.shelem.ui.components.HumanCardSweepEasing
import com.example.games.shelem.ui.components.HumanCardThrowEasing
import com.example.games.shelem.ui.components.PlacedOpponentEdgeFan
import com.example.games.shelem.ui.components.ShelemPlayingCard
import com.example.games.shelem.ui.components.computeCompactEdgeTableGeometry
import com.example.games.shelem.ui.components.computeCurvedSweepPose
import com.example.games.shelem.ui.components.computeCurvedTossPose
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Full-screen Imperial Ruby Crimson & Antique Gold Persian silk carpet backdrop.
 * Zero center circle/oval — the woven ruby carpet flows uninterrupted edge-to-edge.
 */
@Composable
fun HeartsRubyCarpetBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HeartsPalette.RubyCarpetBase),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hearts_royal_carpet),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .testTag("hearts_royal_carpet_backdrop"),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        HeartsPalette.RubyCarpetGlow,
                        HeartsPalette.RubyCarpetVignette.copy(alpha = 0.50f),
                        HeartsPalette.RubyCarpetVignette,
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
 * Compact top Hearts Status Ribbon:
 * - Current Pass Direction badge (L / R / Across / Hold)
 * - Hearts Broken / Closed indicator
 * - Goal target (50 / 75 / 100) + Omnibus J♦ chip when enabled
 * - Tapping opens the full Scoreboard + Past Rounds ledger
 */
@Composable
fun HeartsScoreRibbon(
    state: HeartsMatchState,
    strings: HeartsStringBundle,
    onOpenScoreboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val leader = remember(state.players) { state.standingsOrder().firstOrNull() }
    val broken = state.heartsBroken

    Surface(
        onClick = onOpenScoreboard,
        shape = RoundedCornerShape(16.dp),
        color = HeartsPalette.HudPillDark,
        border = BorderStroke(
            width = if (broken) 1.4.dp else 1.dp,
            color = if (broken) HeartsPalette.HeartsBrokenAccent else HeartsPalette.HudPillBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("hearts_score_ribbon"),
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
                // Left: Goal & Current Leader (lowest score)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (strings.isPersian) {
                            "هدف ${strings.digits(state.rules.targetScore)} · ${strings.lowestScoreWins}"
                        } else {
                            "Goal ${state.rules.targetScore} · Lowest Wins"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = ShelemPalette.FiligreeGoldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (leader != null) {
                            if (strings.isPersian) {
                                "پیشتاز: ${leader.name} (${strings.digits(leader.totalScore)})"
                            } else {
                                "Lead: ${leader.name} (${leader.totalScore})"
                            }
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black, fontSize = 13.sp),
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Center: Hearts Broken / Closed Status Pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (broken) HeartsPalette.HeartsBrokenBg else HeartsPalette.HudPillChip,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (broken) HeartsPalette.HeartsBrokenAccent else ShelemPalette.FiligreeGold.copy(alpha = 0.55f),
                    ),
                    modifier = Modifier.testTag("hearts_broken_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (broken) Icons.Default.HeartBroken else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (broken) HeartsPalette.HeartsBrokenAccent else ShelemPalette.FiligreeGoldBright,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (broken) strings.heartsBroken else strings.heartsIntact,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = IvoryCardSurface,
                            maxLines = 1,
                        )
                    }
                }

                // Right: Pass Cycle Pill (L / R / Across / Hold)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HeartsPalette.HudPillChip,
                    border = BorderStroke(1.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("hearts_pass_direction_pill"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${state.passDirection.arrow} ${strings.passLabel(state.passDirection)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = HeartsPalette.PassSelectGold,
                            maxLines = 1,
                        )
                        val totalTricks = state.totalTricksPerHand.coerceAtLeast(1)
                        val currentTrickNum = (state.completedTricks.size + 1).coerceAtMost(totalTricks)
                        val subLabel = if (state.rules.jackOfDiamondsBonus) {
                            if (strings.isPersian) "سرباز خشت ۱۰−" else "J♦ -10 ON"
                        } else {
                            if (strings.isPersian) {
                                "دست ${strings.digits(currentTrickNum)}/${strings.digits(totalTricks)}"
                            } else {
                                "Trick $currentTrickNum/$totalTricks"
                            }
                        }
                        Text(
                            text = subLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                            color = if (state.rules.jackOfDiamondsBonus) HeartsPalette.JackDiamondsAccent else IvoryCardSurface.copy(alpha = 0.8f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Non-blocking center-stage Shattering Ruby Heart Canvas overlay triggered whenever
 * Hearts break for the first time in a hand (`heartsBroken` transitions false → true).
 */
@Composable
fun HeartsBrokenShatterOverlay(
    effectToken: Long,
    strings: HeartsStringBundle,
    modifier: Modifier = Modifier,
) {
    if (effectToken <= 0L) return

    val progress = remember(effectToken) { Animatable(0f) }
    LaunchedEffect(effectToken) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1850, easing = FastOutSlowInEasing),
        )
    }

    val p = progress.value
    if (p >= 0.995f) return

    val enterAlpha = (0.18f + 0.82f * (p / 0.14f)).coerceIn(0f, 1f)
    val exitAlpha = ((1f - p) / 0.22f).coerceIn(0f, 1f)
    val overallAlpha = minOf(enterAlpha, exitAlpha)
    val crackPhase = ((p - 0.18f) / 0.22f).coerceIn(0f, 1f)
    val splitPhase = ((p - 0.36f) / 0.64f).coerceIn(0f, 1f)
    val heartScale = when {
        p < 0.20f -> 0.55f + 0.58f * (p / 0.20f)
        p < 0.36f -> 1.13f - 0.08f * ((p - 0.20f) / 0.16f)
        else -> 1.05f - 0.12f * splitPhase
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overallAlpha }
            .testTag("hearts_broken_shatter_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(180.dp)
                .testTag("hearts_broken_shatter_canvas"),
        ) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.46f
            val baseRadius = size.minDimension * 0.26f * heartScale

            // Radial ruby glow burst
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        HeartsPalette.HeartsBrokenAccent.copy(alpha = 0.48f * (1f - splitPhase * 0.55f)),
                        HeartsPalette.HeartsBrokenBg.copy(alpha = 0.22f * (1f - splitPhase * 0.7f)),
                        HeartsPalette.RubyCarpetBase.copy(alpha = 0f),
                    ),
                    center = Offset(cx, cy),
                    radius = baseRadius * (1.8f + splitPhase * 1.15f),
                ),
                radius = baseRadius * (1.8f + splitPhase * 1.15f),
                center = Offset(cx, cy),
            )

            // Reusable parametric ruby heart path centered at (cx, cy)
            val heartPath = Path().apply {
                val topDipY = cy - baseRadius * 0.28f
                val bottomTipY = cy + baseRadius * 0.96f
                moveTo(cx, bottomTipY)
                cubicTo(
                    cx - baseRadius * 1.28f, cy + baseRadius * 0.28f,
                    cx - baseRadius * 1.14f, cy - baseRadius * 0.92f,
                    cx, topDipY,
                )
                cubicTo(
                    cx + baseRadius * 1.14f, cy - baseRadius * 0.92f,
                    cx + baseRadius * 1.28f, cy + baseRadius * 0.28f,
                    cx, bottomTipY,
                )
                close()
            }

            val splitDx = splitPhase * baseRadius * 0.78f
            val splitDy = splitPhase * baseRadius * 0.22f
            val halfTilt = splitPhase * 24f

            // Left shattered half
            translate(left = -splitDx, top = splitDy) {
                rotate(degrees = -halfTilt, pivot = Offset(cx, cy)) {
                    clipRect(left = 0f, top = 0f, right = cx, bottom = size.height) {
                        drawPath(path = heartPath, color = HeartsPalette.HeartsBrokenAccent)
                        drawPath(
                            path = heartPath,
                            color = ShelemPalette.FiligreeGoldBright,
                            style = Stroke(width = 3.dp.toPx()),
                        )
                    }
                }
            }

            // Right shattered half
            translate(left = splitDx, top = splitDy) {
                rotate(degrees = halfTilt, pivot = Offset(cx, cy)) {
                    clipRect(left = cx, top = 0f, right = size.width, bottom = size.height) {
                        drawPath(path = heartPath, color = HeartsPalette.HeartsBrokenAccent)
                        drawPath(
                            path = heartPath,
                            color = ShelemPalette.FiligreeGoldBright,
                            style = Stroke(width = 3.dp.toPx()),
                        )
                    }
                }
            }

            // Jagged golden fracture bolt along the heart center seam
            if (crackPhase > 0f && splitPhase < 0.65f) {
                val boltAlpha = (1f - splitPhase / 0.65f).coerceIn(0f, 1f)
                val crackPoints = listOf(
                    Offset(cx, cy - baseRadius * 0.34f),
                    Offset(cx - baseRadius * 0.14f, cy - baseRadius * 0.04f),
                    Offset(cx + baseRadius * 0.16f, cy + baseRadius * 0.22f),
                    Offset(cx - baseRadius * 0.10f, cy + baseRadius * 0.54f),
                    Offset(cx + baseRadius * 0.04f, cy + baseRadius * 0.94f),
                )
                val crackPath = Path().apply {
                    moveTo(crackPoints.first().x, crackPoints.first().y)
                    val segments = crackPoints.size - 1
                    val drawnSegments = crackPhase * segments
                    for (i in 0 until segments) {
                        val segT = (drawnSegments - i).coerceIn(0f, 1f)
                        if (segT > 0f) {
                            val from = crackPoints[i]
                            val to = crackPoints[i + 1]
                            lineTo(
                                from.x + (to.x - from.x) * segT,
                                from.y + (to.y - from.y) * segT,
                            )
                        }
                    }
                }
                drawPath(
                    path = crackPath,
                    color = ShelemPalette.FiligreeGoldBright.copy(alpha = boltAlpha),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Miter),
                )
                drawPath(
                    path = crackPath,
                    color = IvoryCardSurface.copy(alpha = boltAlpha * 0.9f),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Miter),
                )
            }

            // 14 crimson & antique-gold spark embers bursting outward on shatter
            if (splitPhase > 0f) {
                val emberCount = 14
                for (i in 0 until emberCount) {
                    val angle = (i.toFloat() / emberCount) * 2f * PI.toFloat() + 0.18f
                    val speed = if (i % 2 == 0) 1.55f else 1.15f
                    val dist = baseRadius * (0.35f + splitPhase * speed)
                    val ex = cx + cos(angle) * dist
                    val ey = cy + sin(angle) * dist + splitPhase * splitPhase * 18f
                    val emberRadius = (if (i % 3 == 0) 4.2.dp else 2.8.dp).toPx() * (1f - splitPhase * 0.65f)
                    val emberColor = if (i % 2 == 0) ShelemPalette.FiligreeGoldBright else HeartsPalette.HeartsBrokenAccent
                    drawCircle(
                        color = emberColor.copy(alpha = (1f - splitPhase).coerceIn(0f, 1f)),
                        radius = emberRadius.coerceAtLeast(1f),
                        center = Offset(ex, ey),
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = HeartsPalette.HeartsBrokenBg,
            border = BorderStroke(1.5.dp, ShelemPalette.FiligreeGoldBright),
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 52.dp)
                .testTag("hearts_broken_shatter_label"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.HeartBroken,
                    contentDescription = null,
                    tint = HeartsPalette.HeartsBrokenAccent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (strings.isPersian) "دل شکسته شد!" else "Hearts Broken!",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = ShelemPalette.FiligreeGoldBright,
                )
            }
        }
    }
}

/**
 * Static Open-Carpet 2–5 Player Hearts Table Stage.
 * - ZERO center oval/circle — the Imperial Ruby Crimson silk carpet shines uninterrupted.
 * - Compact Shelem-style edge profiles + visible fanned miniature opponent hands hugging edges.
 * - Human-like curved Bézier card throws with subtle wrist spin & staggered winner sweeps.
 */
@Composable
fun HeartsRoundTableStage(
    state: HeartsMatchState,
    viewerSeat: Int,
    deckSkin: ShelemDeckSkin,
    strings: HeartsStringBundle,
    heldCompletedTrick: HeartsTrick?,
    trickSweepActive: Boolean,
    dramaticCue: HeartsDramaticCue?,
    onDismissDramaticCue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("hearts_round_table_stage"),
    ) {
        val density = LocalDensity.current
        val stageW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val stageH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val isCompact = maxWidth < 380.dp || maxHeight < 290.dp

        val displayedTrick = heldCompletedTrick ?: state.currentTrick
        val displayedPlays = displayedTrick?.plays.orEmpty()
        val trickWinnerSeat = displayedTrick?.winnerSeat
        val seatCount = state.seatCount.coerceIn(HeartsMatchState.MIN_PLAYERS, HeartsMatchState.MAX_PLAYERS)

        val topSeatW = if (isCompact) 92.dp else 106.dp
        val topSeatH = if (isCompact) 48.dp else 54.dp
        val sideSeatW = if (isCompact) 62.dp else 70.dp
        val sideSeatH = if (isCompact) 66.dp else 74.dp
        val trickCardW = if (isCompact) 46.dp else 54.dp
        val trickCardH = if (isCompact) 66.dp else 78.dp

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
                    cardWPx = trickCardW.toPx(),
                    cardHPx = trickCardH.toPx(),
                    southPadPx = (if (isCompact) 18.dp else 24.dp).toPx(),
                    edgeHandPeekPx = (if (isCompact) 14.dp else 16.dp).toPx(),
                    clearancePx = 8.dp.toPx(),
                )
            }
        }
        val cardWPx = with(density) { trickCardW.toPx() }
        val cardHPx = with(density) { trickCardH.toPx() }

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
                HeartsPhase.PASSING -> !player.hasSubmittedPass
                HeartsPhase.PLAYING -> state.currentSeat == seatIdx && heldCompletedTrick == null
                HeartsPhase.MOON_DECISION -> state.moonShooterSeat == seatIdx
                else -> false
            }
            val isTrickWinner = trickWinnerSeat == seatIdx && heldCompletedTrick != null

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
                    .zIndex(if (isActiveTurn || isTrickWinner) 26f else 22f),
                contentAlignment = Alignment.Center,
            ) {
                HeartsSeatMedallion(
                    player = player,
                    isActiveTurn = isActiveTurn,
                    isTrickWinner = isTrickWinner,
                    isPassingPhase = state.phase == HeartsPhase.PASSING,
                    jackBonusEnabled = state.rules.jackOfDiamondsBonus,
                    strings = strings,
                    compact = isCompact || seatCount >= 5,
                    verticalSideLayout = pt.isSideSeat,
                )
            }
        }

        // 1b. 2-Player Draw Stock Pile Badge (visible while 26-card draw stock has cards)
        if (state.drawStock.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = HeartsPalette.DockGlassBg,
                border = BorderStroke(1.2.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.85f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .zIndex(15f)
                    .testTag("hearts_draw_stock_badge"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 32.dp, height = 44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(HeartsPalette.HeartsBrokenBg)
                            .border(1.2.dp, ShelemPalette.FiligreeGoldBright, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.digits(state.drawStock.size),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            color = ShelemPalette.FiligreeGoldBright,
                        )
                    }
                    Text(
                        text = strings.drawStockLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface.copy(alpha = 0.9f),
                        maxLines = 1,
                    )
                }
            }
        }

        // 2. Center Open-Carpet Trick Arena with human-like curved toss + staggered curved winner sweep
        if (displayedPlays.isNotEmpty()) {
            val winnerRel = trickWinnerSeat?.let { (it - viewerSeat + seatCount) % seatCount }
            val winnerPoint = winnerRel?.let { geometry.seats.getOrNull(it) }

            displayedPlays.forEachIndexed { playOrder, play ->
                val rel = (play.seat - viewerSeat + seatCount) % seatCount
                val seatPoint = geometry.seats.getOrElse(rel) { geometry.seats.first() }
                val isWinnerCard = trickWinnerSeat == play.seat && heldCompletedTrick != null
                key("hearts_trick_${displayedTrick?.index}_${play.card.id}") {
                    HeartsThrownTrickCard(
                        play = play,
                        playOrder = playOrder,
                        seatPoint = seatPoint,
                        winnerPoint = winnerPoint,
                        centerX = geometry.cx,
                        centerY = geometry.cy,
                        sweepActive = trickSweepActive && heldCompletedTrick != null,
                        cardW = trickCardW,
                        cardH = trickCardH,
                        cardWPx = cardWPx,
                        cardHPx = cardHPx,
                        zOrder = if (isWinnerCard) 28f else 18f + playOrder,
                        isWinnerCard = isWinnerCard,
                        deckSkin = deckSkin,
                        isPersian = strings.isPersian,
                        compact = isCompact,
                    )
                }
            }
        } else if (state.phase == HeartsPhase.PASSING) {
            // Subtle centered directional emblem on the open ruby carpet during Pass phase
            val passDir = state.passDirection
            val submittedCount = state.players.count { it.hasSubmittedPass }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = HeartsPalette.DockGlassBg,
                border = BorderStroke(1.2.dp, HeartsPalette.PassSelectGold.copy(alpha = 0.72f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .zIndex(14f)
                    .testTag("hearts_passing_center_badge"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${passDir.arrow}  ${strings.passLabel(passDir)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = HeartsPalette.PassSelectGold,
                    )
                    Text(
                        text = if (strings.isPersian) {
                            "${strings.digits(submittedCount)} از ${strings.digits(seatCount)} بازیکن آماده"
                        } else {
                            "$submittedCount / $seatCount players ready"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = IvoryCardSurface.copy(alpha = 0.88f),
                    )
                }
            }
        }

        // 3. Dramatic Cue Banner (Hearts Broken / Queen of Spades / Jack of Diamonds / Shoot the Moon / Tie-Breaker)
        if (dramaticCue != null) {
            HeartsDramaticCueBanner(
                cue = dramaticCue,
                state = state,
                strings = strings,
                onDismiss = onDismissDramaticCue,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .zIndex(40f),
            )
        }
    }
}

@Composable
private fun HeartsThrownTrickCard(
    play: HeartsPlay,
    playOrder: Int,
    seatPoint: CompactEdgeSeatPoint,
    winnerPoint: CompactEdgeSeatPoint?,
    centerX: Float,
    centerY: Float,
    sweepActive: Boolean,
    cardW: Dp,
    cardH: Dp,
    cardWPx: Float,
    cardHPx: Float,
    zOrder: Float,
    isWinnerCard: Boolean,
    deckSkin: ShelemDeckSkin,
    isPersian: Boolean,
    compact: Boolean,
) {
    val throwProgress = remember { Animatable(0f) }
    val sweepProgress = remember { Animatable(0f) }

    LaunchedEffect(play.card.id) {
        throwProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 290, easing = HumanCardThrowEasing),
        )
    }

    LaunchedEffect(sweepActive) {
        if (sweepActive) {
            delay(playOrder * 28L)
            sweepProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 300, easing = HumanCardSweepEasing),
            )
        } else {
            sweepProgress.snapTo(0f)
        }
    }

    val spinSign = if (cos(seatPoint.angleRad) >= 0.0) -1f else 1f
    val halfW = cardWPx / 2f
    val halfH = cardHPx / 2f
    val winnerHighlight = isWinnerCard && !sweepActive

    Box(
        modifier = Modifier
            .zIndex(zOrder)
            .graphicsLayer {
                val tossPose = computeCurvedTossPose(
                    startX = seatPoint.handAnchorX,
                    startY = seatPoint.handAnchorY,
                    landX = seatPoint.cardLandingX,
                    landY = seatPoint.cardLandingY,
                    progress = throwProgress.value,
                    finalAngleDeg = seatPoint.cardAngleDeg,
                    spinSign = spinSign,
                    isWinnerHighlight = winnerHighlight,
                )
                val sp = sweepProgress.value
                val pose = if (sp > 0.001f) {
                    computeCurvedSweepPose(
                        fromX = tossPose.x,
                        fromY = tossPose.y,
                        targetX = winnerPoint?.handAnchorX ?: seatPoint.cardLandingX,
                        targetY = winnerPoint?.handAnchorY ?: seatPoint.cardLandingY,
                        centerX = centerX,
                        centerY = centerY,
                        sweepProgress = sp,
                        baseAngleDeg = tossPose.rotationDeg,
                        baseScale = tossPose.scale,
                    )
                } else {
                    tossPose
                }
                translationX = pose.x - halfW
                translationY = pose.y - halfH
                rotationZ = pose.rotationDeg
                scaleX = pose.scale
                scaleY = pose.scale
                alpha = pose.alpha
            }
            .testTag("hearts_trick_card_${play.seat}"),
    ) {
        ShelemPlayingCard(
            card = play.card.toRenderCard(),
            deckSkin = deckSkin,
            isPersian = isPersian,
            width = cardW,
            height = cardH,
            isHighlighted = isWinnerCard,
            compact = compact,
        )
    }
}

@Composable
private fun HeartsSeatMedallion(
    player: HeartsPlayer,
    isActiveTurn: Boolean,
    isTrickWinner: Boolean,
    isPassingPhase: Boolean,
    jackBonusEnabled: Boolean,
    strings: HeartsStringBundle,
    compact: Boolean,
    verticalSideLayout: Boolean,
) {
    val pulseTransition = rememberInfiniteTransition(label = "hearts_seat_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(780),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "hearts_seat_border_alpha",
    )

    val borderColor = when {
        isTrickWinner -> ShelemPalette.LegalGlowGold
        isActiveTurn -> HeartsPalette.PassSelectGold.copy(alpha = pulseAlpha)
        else -> HeartsPalette.HudPillBorder.copy(alpha = 0.55f)
    }

    val statusText: String
    val statusColor = when {
        isPassingPhase -> if (player.hasSubmittedPass) HeartsPalette.CleanHandEmerald else HeartsPalette.PassSelectGold
        player.capturedQueenOfSpades -> HeartsPalette.QueenSpadesAccent
        player.capturedHeartsCount > 0 -> HeartsPalette.HeartsBrokenAccent
        jackBonusEnabled && player.capturedJackOfDiamonds -> HeartsPalette.JackDiamondsAccent
        else -> ShelemPalette.FiligreeGoldBright
    }
    statusText = if (isPassingPhase) {
        if (player.hasSubmittedPass) {
            if (strings.isPersian) "✓ آماده" else "✓ Ready"
        } else {
            if (strings.isPersian) "پاس..." else "Pass..."
        }
    } else {
        buildString {
            append(strings.digits(player.totalScore))
            val tags = buildList {
                if (player.capturedHeartsCount > 0) add("♥${strings.digits(player.capturedHeartsCount)}")
                if (player.capturedQueenOfSpades) add("Q♠")
                if (jackBonusEnabled && player.capturedJackOfDiamonds) add("J♦")
            }
            if (tags.isNotEmpty()) {
                append(" · ")
                append(tags.joinToString(""))
            } else if (player.roundPenaltyPoints != 0) {
                append(" (${strings.signedPoints(player.roundPenaltyPoints)})")
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isActiveTurn || isTrickWinner) HeartsPalette.SeatCardActive else HeartsPalette.SeatCardIdle,
        border = BorderStroke(if (isActiveTurn || isTrickWinner) 1.6.dp else 1.dp, borderColor),
        shadowElevation = if (isActiveTurn || isTrickWinner) 7.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hearts_seat_plaque_${player.seat}"),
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
                        ringColor = if (isActiveTurn || isTrickWinner) HeartsPalette.PassSelectGold else ShelemPalette.FiligreeGold,
                        size = if (compact) 23.dp else 27.dp,
                        isActive = isActiveTurn || isTrickWinner,
                    )
                    if (player.effectiveIsBot) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(HeartsPalette.HudPillDark)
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
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                    ),
                    color = statusColor,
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
                    ringColor = if (isActiveTurn || isTrickWinner) HeartsPalette.PassSelectGold else ShelemPalette.FiligreeGold,
                    size = if (compact) 24.dp else 28.dp,
                    isActive = isActiveTurn || isTrickWinner,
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
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                        ),
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeartsDramaticCueBanner(
    cue: HeartsDramaticCue,
    state: HeartsMatchState,
    strings: HeartsStringBundle,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actorName = state.playerAt(cue.actorSeat)?.name.orEmpty()
    val (bg, accent, title, subtitle) = when (cue.kind) {
        HeartsDramaticCueKind.HEARTS_BROKEN -> Quadruple(
            HeartsPalette.HeartsBrokenBg,
            HeartsPalette.HeartsBrokenAccent,
            "♥ ${strings.heartsBroken}",
            if (strings.isPersian) "از این پس می‌توان خال دل را شروع کرد" else "Hearts may now be led on any trick",
        )
        HeartsDramaticCueKind.QUEEN_OF_SPADES -> Quadruple(
            HeartsPalette.QueenSpadesBg,
            HeartsPalette.QueenSpadesAccent,
            "Q♠ ${strings.queenOfSpades}",
            if (strings.isPersian) "$actorName بی‌بی پیک (۱۳+ امتیاز) را گرفت!" else "$actorName took the Queen of Spades (+13)!",
        )
        HeartsDramaticCueKind.JACK_OF_DIAMONDS -> Quadruple(
            HeartsPalette.JackDiamondsBg,
            HeartsPalette.JackDiamondsAccent,
            "J♦ ${strings.jackOfDiamonds}",
            if (strings.isPersian) "$actorName سرباز خشت (۱۰− امتیاز) را برد!" else "$actorName captured the Jack of Diamonds (-10)!",
        )
        HeartsDramaticCueKind.SHOOT_THE_MOON -> Quadruple(
            HeartsPalette.MoonShootBg,
            HeartsPalette.MoonShootAccent,
            "☾ ${strings.shootTheMoon}",
            if (strings.isPersian) "$actorName تمام ۲۶ امتیاز جریمه را تسخیر کرد!" else "$actorName swept all 26 penalty points!",
        )
        HeartsDramaticCueKind.TIE_BREAKER -> Quadruple(
            HeartsPalette.MoonShootBg,
            ShelemPalette.FiligreeGoldBright,
            strings.tieBreaker,
            if (strings.isPersian) "تساوی در کمترین امتیاز — یک دست اضافه!" else "Tied for lowest score — extra tie-breaker hand!",
        )
    }

    Surface(
        onClick = onDismiss,
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.5.dp, accent),
        shadowElevation = 10.dp,
        modifier = modifier
            .padding(horizontal = 16.dp)
            .testTag("hearts_dramatic_cue_banner"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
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

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/**
 * Context-sensitive Floating Action Dock positioned directly above the player's hand:
 * - PASSING phase: shows direction arrow, selected count (0..3), Clear button, and "Pass 3 Cards" CTA.
 * - MOON_DECISION phase: dramatic interactive choice between "+26 to All Rivals" and "-26 to Yourself".
 * - PLAYING phase with raised card: quick "Play Card" CTA button (in addition to double-tap / swipe-up).
 */
@Composable
fun HeartsFloatingActionDock(
    state: HeartsMatchState,
    viewerSeat: Int,
    canAct: Boolean,
    selectedPassCount: Int,
    raisedCard: HeartsCard?,
    onClearPassSelection: () -> Unit,
    onConfirmPass: () -> Unit,
    onResolveMoon: (subtractFromSelf: Boolean) -> Unit,
    onPlayRaisedCard: (String) -> Unit,
    strings: HeartsStringBundle,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val viewerPlayer = state.playerAt(viewerSeat)

    when {
        state.phase == HeartsPhase.PASSING -> {
            val alreadySubmitted = viewerPlayer?.hasSubmittedPass == true
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = HeartsPalette.DockGlassBg,
                border = BorderStroke(1.3.dp, HeartsPalette.PassSelectGold.copy(alpha = 0.85f)),
                shadowElevation = 8.dp,
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("hearts_pass_dock"),
            ) {
                if (alreadySubmitted || !canAct) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = HeartsPalette.CleanHandEmerald,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.passWaiting,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = strings.passInstruction(state.passDirection, selectedPassCount),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = HeartsPalette.PassSelectGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (selectedPassCount > 0) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.cardTap()
                                        onClearPassSelection()
                                    },
                                    border = BorderStroke(1.dp, IvoryCardSurface.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .testTag("hearts_pass_clear_btn"),
                                ) {
                                    Text(
                                        text = strings.clearSelection,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryCardSurface,
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                haptics.cardTap()
                                onConfirmPass()
                            },
                            enabled = selectedPassCount == HeartsMatchState.PASS_CARD_COUNT,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShelemPalette.FiligreeGold,
                                contentColor = HeartsPalette.RubyCarpetBase,
                                disabledContainerColor = HeartsPalette.HudPillChip,
                                disabledContentColor = IvoryCardSurface.copy(alpha = 0.55f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("hearts_pass_confirm_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${strings.passCardsButton} (${strings.digits(selectedPassCount)}/${strings.digits(3)})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            )
                        }
                    }
                }
            }
        }

        state.phase == HeartsPhase.MOON_DECISION -> {
            val shooter = state.playerAt(state.moonShooterSeat)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = HeartsPalette.MoonShootBg,
                border = BorderStroke(1.6.dp, HeartsPalette.MoonShootAccent),
                shadowElevation = 10.dp,
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("hearts_moon_decision_dock"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.NightsStay,
                            contentDescription = null,
                            tint = HeartsPalette.MoonShootAccent,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.shootTheMoon,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = HeartsPalette.MoonShootAccent,
                            )
                            Text(
                                text = if (canAct) {
                                    if (strings.isPersian) "همه ۲۶ امتیاز جریمه را گرفتید! پاداش خود را انتخاب کنید:"
                                    else "You captured all 26 penalty points! Choose your reward:"
                                } else {
                                    if (strings.isPersian) "${shooter?.name ?: ""} ماه را تسخیر کرد و در حال انتخاب است..."
                                    else "${shooter?.name ?: "Player"} shot the Moon and is choosing..."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryCardSurface.copy(alpha = 0.9f),
                            )
                        }
                    }

                    if (canAct) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    onResolveMoon(false)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HeartsPalette.HeartsBrokenBg,
                                    contentColor = IvoryCardSurface,
                                ),
                                border = BorderStroke(1.dp, HeartsPalette.HeartsBrokenAccent),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("hearts_moon_add_rivals_btn"),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = strings.moonAddRivalsTitle,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = strings.moonAddRivalsSub,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = IvoryCardSurface.copy(alpha = 0.82f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    onResolveMoon(true)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ShelemPalette.FiligreeGold,
                                    contentColor = HeartsPalette.RubyCarpetBase,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("hearts_moon_sub_self_btn"),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = strings.moonSubSelfTitle,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = strings.moonSubSelfSub,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = HeartsPalette.RubyCarpetBase.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        state.phase == HeartsPhase.PLAYING && canAct && raisedCard != null -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = HeartsPalette.DockGlassBg,
                border = BorderStroke(1.2.dp, ShelemPalette.LegalGlowGold),
                shadowElevation = 6.dp,
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("hearts_play_raised_dock"),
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
                            onPlayRaisedCard(raisedCard.id)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShelemPalette.FiligreeGold,
                            contentColor = HeartsPalette.RubyCarpetBase,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("hearts_play_raised_btn"),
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
