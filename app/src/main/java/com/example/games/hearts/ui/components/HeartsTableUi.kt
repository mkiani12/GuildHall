package com.example.games.hearts.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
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
import com.example.games.hearts.viewmodel.HeartsPassSwapAnimation
import com.example.games.shelem.ui.components.CARD_THROW_DURATION_MS
import com.example.games.shelem.ui.components.CompactEdgeSeatPoint
import com.example.games.shelem.ui.components.CompactEdgeTableGeometry
import com.example.games.shelem.ui.components.HumanCardSweepEasing
import com.example.games.shelem.ui.components.LocalCardThrowCoordinator
import com.example.games.shelem.ui.components.MutableCardFlightPose
import com.example.games.shelem.ui.components.MutableOffsetHolder
import com.example.games.shelem.ui.components.PhysicalCardThrowEasing
import com.example.games.shelem.ui.components.PlacedOpponentEdgeFan
import com.example.games.shelem.ui.components.ShelemCardBack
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

    val ribbonBorder by animateColorAsState(
        targetValue = if (broken) HeartsPalette.HeartsBrokenAccent else HeartsPalette.HudPillBorder,
        animationSpec = tween(280),
        label = "hearts_ribbon_border",
    )
    val brokenHeartScaleState = if (broken) {
        val brokenPulse = rememberInfiniteTransition(label = "hearts_broken_heartbeat")
        brokenPulse.animateFloat(
            initialValue = 1f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(720, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "hearts_broken_icon_scale",
        )
    } else {
        null
    }

    Surface(
        onClick = onOpenScoreboard,
        shape = RoundedCornerShape(16.dp),
        color = HeartsPalette.HudPillDark,
        border = BorderStroke(
            width = if (broken) 1.5.dp else 1.dp,
            color = ribbonBorder,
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
                    GuildAnimatedCounterText(
                        numericValue = leader?.totalScore ?: 0,
                        formattedText = if (leader != null) {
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
                    )
                }

                // Center: Hearts Broken / Closed Status Pill
                GuildChangePopBox(triggerKey = broken, peakScale = 1.18f) {
                    val badgeBg by animateColorAsState(
                        targetValue = if (broken) HeartsPalette.HeartsBrokenBg else HeartsPalette.HudPillChip,
                        animationSpec = tween(260),
                        label = "hearts_broken_bg",
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = badgeBg,
                        border = BorderStroke(
                            width = if (broken) 1.3.dp else 1.dp,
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
                                modifier = Modifier
                                    .size(14.dp)
                                    .graphicsLayer {
                                        val s = brokenHeartScaleState?.value ?: 1f
                                        scaleX = s
                                        scaleY = s
                                    },
                            )
                            Text(
                                text = if (broken) strings.heartsBroken else strings.heartsIntact,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = IvoryCardSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Right: Pass Cycle Pill (L / R / Across / Hold)
                val totalTricks = state.totalTricksPerHand.coerceAtLeast(1)
                val currentTrickNum = (state.completedTricks.size + 1).coerceAtMost(totalTricks)
                GuildChangePopBox(triggerKey = "${state.passDirection.name}_$currentTrickNum", peakScale = 1.09f) {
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
    passSwapAnimation: HeartsPassSwapAnimation? = null,
    dramaticCue: HeartsDramaticCue?,
    onDismissDramaticCue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stageRootOrigin = remember { MutableOffsetHolder() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                stageRootOrigin.x = pos.x
                stageRootOrigin.y = pos.y
            }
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
        val ultraCompactSeats = seatCount >= 8
        val denseSeats = seatCount >= 6

        val topSeatW = when {
            ultraCompactSeats -> if (isCompact) 66.dp else 74.dp
            denseSeats -> if (isCompact) 76.dp else 86.dp
            else -> if (isCompact) 92.dp else 106.dp
        }
        val topSeatH = when {
            ultraCompactSeats -> if (isCompact) 38.dp else 42.dp
            denseSeats -> if (isCompact) 42.dp else 46.dp
            else -> if (isCompact) 48.dp else 54.dp
        }
        val sideSeatW = when {
            ultraCompactSeats -> if (isCompact) 54.dp else 60.dp
            denseSeats -> if (isCompact) 58.dp else 64.dp
            else -> if (isCompact) 62.dp else 70.dp
        }
        val sideSeatH = when {
            ultraCompactSeats -> if (isCompact) 54.dp else 58.dp
            denseSeats -> if (isCompact) 58.dp else 64.dp
            else -> if (isCompact) 66.dp else 74.dp
        }
        val preferredCardW = when {
            ultraCompactSeats -> if (isCompact) 44.dp else 50.dp
            denseSeats -> if (isCompact) 46.dp else 52.dp
            else -> if (isCompact) 48.dp else 56.dp
        }
        val preferredCardH = when {
            ultraCompactSeats -> if (isCompact) 62.dp else 70.dp
            denseSeats -> if (isCompact) 65.dp else 74.dp
            else -> if (isCompact) 68.dp else 80.dp
        }
        val edgeHandPeekDp = when {
            ultraCompactSeats -> if (isCompact) 9.dp else 11.dp
            denseSeats -> if (isCompact) 11.dp else 13.dp
            else -> if (isCompact) 14.dp else 16.dp
        }
        // Reserve a constant kitty-safe bottom gutter so stage geometry stays state-invariant:
        // seats and trick cards must not drift when a Withheld Kitty badge appears or resolves.
        val southPadDp = if (isCompact) 44.dp else 50.dp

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
                    cardWPx = preferredCardW.toPx(),
                    cardHPx = preferredCardH.toPx(),
                    southPadPx = southPadDp.toPx(),
                    edgeHandPeekPx = edgeHandPeekDp.toPx(),
                    clearancePx = (if (denseSeats) 6.dp else 8.dp).toPx(),
                )
            }
        }
        val cardWPx = geometry.fittedCardWPx.takeIf { it > 0f } ?: with(density) { preferredCardW.toPx() }
        val cardHPx = geometry.fittedCardHPx.takeIf { it > 0f } ?: with(density) { preferredCardH.toPx() }
        val trickCardW = with(density) { cardWPx.toDp() }
        val trickCardH = with(density) { cardHPx.toDp() }

        // 1. Opponent Edge Fanned Hands + Compact Edge-Hugging Seat Medallions (2–10 players)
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
                HeartsPhase.PASSING -> !player.hasSubmittedPassFor(state.passCardCount)
                HeartsPhase.PLAYING -> state.currentSeat == seatIdx && heldCompletedTrick == null && passSwapAnimation == null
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
                compact = isCompact || denseSeats,
                zOrder = 12f,
                seatPlaqueHeightPx = if (seatCount == 8) pt.plaqueHeightPx else null,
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
                    requiredPassCount = state.passCardCount,
                    jackBonusEnabled = state.rules.jackOfDiamondsBonus,
                    strings = strings,
                    compact = isCompact || seatCount >= 5,
                    ultraCompact = ultraCompactSeats,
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

        // 1c. Cancelling Hearts Withheld Kitty Pile Badge (accumulated all-cancelled tricks waiting for next winner)
        if (state.withheldCards.isNotEmpty()) {
            val kittyHearts = state.withheldCards.count { it.isHeart }
            val kittyQueens = state.withheldCards.count { it.isQueenOfSpades }
            val kittyJacks = if (state.rules.jackOfDiamondsBonus) state.withheldCards.count { it.isJackOfDiamonds } else 0
            val kittySummary = buildList {
                if (kittyHearts > 0) add("♥${strings.digits(kittyHearts)}")
                if (kittyQueens > 0) add(if (kittyQueens > 1) "${strings.digits(kittyQueens)}×Q♠" else "Q♠")
                if (kittyJacks > 0) add(if (kittyJacks > 1) "${strings.digits(kittyJacks)}×J♦" else "J♦")
            }.joinToString(" ")

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = HeartsPalette.HeartsBrokenBg.copy(alpha = 0.94f),
                border = BorderStroke(1.4.dp, ShelemPalette.FiligreeGoldBright),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 4.dp, bottom = 4.dp)
                    .zIndex(30f)
                    .testTag("hearts_withheld_kitty_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 24.dp, height = 32.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(HeartsPalette.DockGlassBg)
                            .border(1.dp, ShelemPalette.FiligreeGoldBright, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.digits(state.withheldCards.size),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black, fontSize = 11.sp),
                            color = ShelemPalette.FiligreeGoldBright,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "${strings.withheldKittyTitle} (${strings.digits(state.withheldTrickCount)})",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold),
                            color = IvoryCardSurface,
                            maxLines = 1,
                        )
                        if (kittySummary.isNotEmpty()) {
                            Text(
                                text = kittySummary,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                                color = HeartsPalette.PassSelectGold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // 2. Center Open-Carpet Trick Arena with human-like curved toss + cancellation badges + winner/kitty sweep
        if (displayedPlays.isNotEmpty()) {
            val winnerRel = trickWinnerSeat?.let { (it - viewerSeat + seatCount) % seatCount }
            val winnerPoint = winnerRel?.let { geometry.seats.getOrNull(it) }
            val cancelledIndices = remember(displayedTrick, state.isCancelling) {
                displayedTrick?.cancelledIndices(state.isCancelling).orEmpty()
            }
            val sweepToCenterKitty = heldCompletedTrick?.wasAllCancelled == true && heldCompletedTrick.winnerSeat == null

            displayedPlays.forEachIndexed { playOrder, play ->
                val rel = (play.seat - viewerSeat + seatCount) % seatCount
                val seatPoint = geometry.seats.getOrElse(rel) { geometry.seats.first() }
                val isCancelled = playOrder in cancelledIndices
                val isWinnerCard = !isCancelled && trickWinnerSeat == play.seat && heldCompletedTrick != null
                key("hearts_trick_${displayedTrick?.index}_${play.card.id}") {
                    HeartsThrownTrickCard(
                        play = play,
                        playOrder = playOrder,
                        seatPoint = seatPoint,
                        winnerPoint = winnerPoint,
                        stageRootOrigin = stageRootOrigin,
                        centerX = geometry.cx,
                        centerY = geometry.cy,
                        sweepActive = trickSweepActive && heldCompletedTrick != null,
                        sweepToCenter = sweepToCenterKitty,
                        cardW = trickCardW,
                        cardH = trickCardH,
                        cardWPx = cardWPx,
                        cardHPx = cardHPx,
                        zOrder = if (isWinnerCard) 28f else 18f + playOrder,
                        isWinnerCard = isWinnerCard,
                        isCancelled = isCancelled,
                        cancelledLabel = strings.cancelledBadge,
                        deckSkin = deckSkin,
                        isPersian = strings.isPersian,
                        compact = isCompact || denseSeats,
                        voidPlaqueTag = "hearts_void_plaque_${play.card.id}",
                    )
                }
            }
        } else if (state.phase == HeartsPhase.PASSING) {
            // Centered directional emblem + live per-seat readiness dots on the open ruby carpet during Pass phase
            val passDir = state.passDirection
            val requiredPass = state.passCardCount
            val submittedCount = state.players.count { it.hasSubmittedPassFor(requiredPass) }
            val readyPulse = rememberInfiniteTransition(label = "hearts_pass_badge_pulse")
            val arrowScaleState = readyPulse.animateFloat(
                initialValue = 0.94f,
                targetValue = 1.08f,
                animationSpec = infiniteRepeatable(
                    animation = tween(860, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "hearts_pass_arrow_scale",
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = HeartsPalette.DockGlassBg,
                border = BorderStroke(1.3.dp, HeartsPalette.PassSelectGold.copy(alpha = 0.80f)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .zIndex(14f)
                    .testTag("hearts_passing_center_badge"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = passDir.arrow,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = HeartsPalette.PassSelectGold,
                            modifier = Modifier.graphicsLayer {
                                val s = arrowScaleState.value
                                scaleX = s
                                scaleY = s
                            },
                        )
                        Text(
                            text = strings.passLabel(passDir),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = HeartsPalette.PassSelectGold,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = HeartsPalette.HudPillChip,
                            border = BorderStroke(0.9.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.65f)),
                        ) {
                            Text(
                                text = if (strings.isPersian) {
                                    "${strings.digits(requiredPass)} کارت"
                                } else {
                                    "$requiredPass cards"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Black),
                                color = ShelemPalette.FiligreeGoldBright,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }

                    // Per-seat readiness indicator pips (emerald check = ready, pulsing gold = choosing)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag("hearts_pass_ready_dots"),
                    ) {
                        for (rel in 0 until seatCount) {
                            val sIdx = (viewerSeat + rel) % seatCount
                            val isReady = state.playerAt(sIdx)?.hasSubmittedPassFor(requiredPass) == true
                            Box(
                                modifier = Modifier
                                    .size(if (isReady) 11.dp else 9.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isReady) {
                                            HeartsPalette.CleanHandEmerald
                                        } else {
                                            HeartsPalette.PassSelectGold.copy(alpha = 0.28f)
                                        },
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isReady) IvoryCardSurface.copy(alpha = 0.9f) else HeartsPalette.PassSelectGold,
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isReady) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = HeartsPalette.RubyCarpetBase,
                                        modifier = Modifier.size(7.dp),
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = if (strings.isPersian) {
                            "${strings.digits(submittedCount)} از ${strings.digits(seatCount)} بازیکن آماده"
                        } else {
                            "$submittedCount / $seatCount players ready"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = IvoryCardSurface.copy(alpha = 0.9f),
                    )
                }
            }

            // Per-seat ready lock-in micro-glide: each ready player's facedown pass packet slides onto the felt lip
            HeartsReadyPassSeatPackets(
                state = state,
                viewerSeat = viewerSeat,
                seatCount = seatCount,
                requiredPass = requiredPass,
                geometry = geometry,
                deckSkin = deckSkin,
                strings = strings,
                compact = isCompact || denseSeats,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(13f),
            )
        }

        // 2b. Simultaneous Staggered Multi-Card Gliding Pass-Swap Overlay across the crimson carpet
        if (passSwapAnimation != null) {
            HeartsPassSwapFlightOverlay(
                animation = passSwapAnimation,
                viewerSeat = viewerSeat,
                geometry = geometry,
                deckSkin = deckSkin,
                strings = strings,
                compact = isCompact || denseSeats,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(34f),
            )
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
private fun HeartsReadyPassSeatPackets(
    state: HeartsMatchState,
    viewerSeat: Int,
    seatCount: Int,
    requiredPass: Int,
    geometry: CompactEdgeTableGeometry,
    deckSkin: ShelemDeckSkin,
    strings: HeartsStringBundle,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val cardW = if (compact) 18.dp else 22.dp
    val cardH = if (compact) 25.dp else 31.dp
    val density = LocalDensity.current
    val halfW = with(density) { (cardW + 8.dp).toPx() / 2f }
    val halfH = with(density) { (cardH + 6.dp).toPx() / 2f }

    Box(modifier = modifier.testTag("hearts_ready_pass_packets")) {
        for (rel in 0 until seatCount) {
            val seatIdx = (viewerSeat + rel) % seatCount
            val isReady = state.playerAt(seatIdx)?.hasSubmittedPassFor(requiredPass) == true
            if (!isReady) continue
            val pt = geometry.seats.getOrNull(rel) ?: continue

            key("hearts_ready_packet_${state.roundNumber}_$seatIdx") {
                val glide = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    glide.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                }
                val g = glide.value
                // Glide from hand anchor partway toward the felt center staging lip
                val targetX = pt.handAnchorX + (pt.cardLandingX - pt.handAnchorX) * 0.48f
                val targetY = pt.handAnchorY + (pt.cardLandingY - pt.handAnchorY) * 0.48f
                val curX = pt.handAnchorX + (targetX - pt.handAnchorX) * g
                val curY = pt.handAnchorY + (targetY - pt.handAnchorY) * g
                val visibleCards = requiredPass.coerceIn(2, 3)

                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = curX - halfW
                            translationY = curY - halfH
                            rotationZ = pt.cardAngleDeg * 0.35f * g
                            scaleX = 0.72f + 0.28f * g
                            scaleY = 0.72f + 0.28f * g
                            alpha = g.coerceIn(0f, 1f)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier.size(width = cardW + 8.dp, height = cardH + 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        for (idx in 0 until visibleCards) {
                            val offset = idx - (visibleCards - 1) / 2f
                            ShelemCardBack(
                                deckSkin = deckSkin,
                                width = cardW,
                                height = cardH,
                                modifier = Modifier.graphicsLayer {
                                    translationX = offset * 3.2f
                                    rotationZ = offset * 6f
                                },
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = HeartsPalette.CleanHandEmerald,
                            border = BorderStroke(1.dp, IvoryCardSurface),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(14.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = strings.digits(requiredPass),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 7.5.sp,
                                        fontWeight = FontWeight.Black,
                                    ),
                                    color = HeartsPalette.RubyCarpetBase,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeartsPassSwapFlightOverlay(
    animation: HeartsPassSwapAnimation,
    viewerSeat: Int,
    geometry: CompactEdgeTableGeometry,
    deckSkin: ShelemDeckSkin,
    strings: HeartsStringBundle,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val progress = remember(animation.token) { Animatable(0f) }
    LaunchedEffect(animation.token) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1_040, easing = FastOutSlowInEasing),
        )
    }

    val p = progress.value
    val seatCount = animation.seatCount.coerceIn(HeartsMatchState.MIN_PLAYERS, geometry.seats.size)
    val denseRing = seatCount >= 7
    val cardW = when {
        denseRing && compact -> 20.dp
        denseRing || compact -> 24.dp
        else -> 29.dp
    }
    val cardH = when {
        denseRing && compact -> 28.dp
        denseRing || compact -> 34.dp
        else -> 41.dp
    }
    val density = LocalDensity.current
    val halfW = with(density) { cardW.toPx() / 2f }
    val halfH = with(density) { cardH.toPx() / 2f }
    val cardsPerLeg = animation.cardCount.coerceIn(1, 6)
    val legs = remember(animation.token, seatCount) {
        animation.legs.ifEmpty {
            HeartsPassSwapAnimation.buildFlightLegs(animation.direction, seatCount, animation.cardCount)
        }
    }

    Box(
        modifier = modifier.testTag("hearts_pass_swap_flight"),
    ) {
        // 1. Sweeping directional guide ribbons + viewer arrival glow pulse
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ribbonAlpha = sin(p * PI.toFloat()).coerceIn(0f, 1f)
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), phase = -p * 64f)

            legs.forEach { leg ->
                val senderRel = (leg.fromSeat - viewerSeat + seatCount) % seatCount
                val recipientRel = (leg.toSeat - viewerSeat + seatCount) % seatCount
                val fromPt = geometry.seats.getOrNull(senderRel) ?: return@forEach
                val toPt = geometry.seats.getOrNull(recipientRel) ?: return@forEach

                val isViewerOutgoing = leg.fromSeat == viewerSeat
                val isViewerIncoming = leg.toSeat == viewerSeat

                val midX = (fromPt.handAnchorX + toPt.handAnchorX) * 0.5f
                val midY = (fromPt.handAnchorY + toPt.handAnchorY) * 0.5f
                val pull = if (animation.direction == HeartsPassDirection.ACROSS) 0.22f else 0.54f
                val ctrlX = midX + (geometry.cx - midX) * pull
                val ctrlY = midY + (geometry.cy - midY) * pull

                val arcPath = Path().apply {
                    moveTo(fromPt.handAnchorX, fromPt.handAnchorY)
                    quadraticTo(ctrlX, ctrlY, toPt.handAnchorX, toPt.handAnchorY)
                }

                when {
                    isViewerOutgoing -> {
                        drawPath(
                            path = arcPath,
                            color = HeartsPalette.PassSelectGold.copy(alpha = 0.52f * ribbonAlpha),
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashEffect),
                        )
                    }
                    isViewerIncoming -> {
                        drawPath(
                            path = arcPath,
                            color = HeartsPalette.CleanHandEmerald.copy(alpha = 0.55f * ribbonAlpha),
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashEffect),
                        )
                    }
                    else -> {
                        drawPath(
                            path = arcPath,
                            color = ShelemPalette.FiligreeGold.copy(alpha = 0.16f * ribbonAlpha),
                            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
            }

            // Warm arrival halo at the viewer's hand anchor as incoming cards settle
            if (p > 0.62f) {
                val viewerPt = geometry.seats.firstOrNull()
                if (viewerPt != null) {
                    val arriveT = ((p - 0.62f) / 0.38f).coerceIn(0f, 1f)
                    val haloAlpha = sin(arriveT * PI.toFloat()).coerceIn(0f, 1f)
                    val radius = (22.dp.toPx() + 44.dp.toPx() * arriveT)
                    drawCircle(
                        color = HeartsPalette.CleanHandEmerald.copy(alpha = 0.36f * haloAlpha),
                        radius = radius,
                        center = Offset(viewerPt.handAnchorX, viewerPt.handAnchorY),
                        style = Stroke(width = 3.dp.toPx()),
                    )
                    drawCircle(
                        color = HeartsPalette.PassSelectGold.copy(alpha = 0.22f * haloAlpha),
                        radius = radius * 0.68f,
                        center = Offset(viewerPt.handAnchorX, viewerPt.handAnchorY),
                    )
                }
            }
        }

        // 2. Individual staggered gliding cards flowing along smooth quadratic Bézier lanes
        legs.forEach { leg ->
            val senderRel = (leg.fromSeat - viewerSeat + seatCount) % seatCount
            val recipientRel = (leg.toSeat - viewerSeat + seatCount) % seatCount
            val fromPt = geometry.seats.getOrNull(senderRel) ?: return@forEach
            val toPt = geometry.seats.getOrNull(recipientRel) ?: return@forEach

            val isViewerPath = leg.fromSeat == viewerSeat || leg.toSeat == viewerSeat
            val startX = fromPt.handAnchorX
            val startY = fromPt.handAnchorY
            val endX = toPt.handAnchorX
            val endY = toPt.handAnchorY

            val midX = (startX + endX) * 0.5f
            val midY = (startY + endY) * 0.5f
            val basePull = if (animation.direction == HeartsPassDirection.ACROSS) 0.22f else 0.54f
            val baseCtrlX = midX + (geometry.cx - midX) * basePull
            val baseCtrlY = midY + (geometry.cy - midY) * basePull

            // Perpendicular normal so individual cards fan slightly into distinct silk-smooth lanes
            val dx = endX - startX
            val dy = endY - startY
            val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
            val nx = -dy / len
            val ny = dx / len
            val laneSpreadPx = with(density) { (if (denseRing) 5.5.dp else 8.dp).toPx() }

            // Subtle wave stagger per seat so the whole ring glides in a unified flow
            val seatDelay = (senderRel.toFloat() / seatCount.coerceAtLeast(1)) * 0.09f

            for (cardIdx in 0 until cardsPerLeg) {
                val cardFrac = if (cardsPerLeg <= 1) 0f else (cardIdx.toFloat() / (cardsPerLeg - 1)) - 0.5f
                val cardDelay = seatDelay + cardIdx * (0.24f / cardsPerLeg.coerceAtLeast(1))
                val flightWindow = (1f - cardDelay).coerceAtLeast(0.45f)
                val rawT = ((p - cardDelay) / flightWindow).coerceIn(0f, 1f)
                // Smoothstep ease-in-out per card for ultra-fluid departure and cushioned landing
                val t = rawT * rawT * (3f - 2f * rawT)
                val inv = 1f - t

                val ctrlX = baseCtrlX + nx * (cardFrac * laneSpreadPx * 2.2f)
                val ctrlY = baseCtrlY + ny * (cardFrac * laneSpreadPx * 2.2f)

                val curX = inv * inv * startX + 2f * inv * t * ctrlX + t * t * endX
                val curY = inv * inv * startY + 2f * inv * t * ctrlY + t * t * endY

                // Tangent heading for gentle natural aerodynamic tilt during flight
                val tanX = 2f * inv * (ctrlX - startX) + 2f * t * (endX - ctrlX)
                val tanY = 2f * inv * (ctrlY - startY) + 2f * t * (endY - ctrlY)
                val arcPeak = sin(t * PI.toFloat())
                val bankSign = if (animation.direction.isRightward) -1f else 1f
                val headingTilt = (kotlin.math.atan2(tanY, tanX) * (180f / PI.toFloat())) * 0.08f
                val rotDeg = (bankSign * 14f + cardFrac * 18f) * arcPeak + headingTilt * arcPeak

                val cardScale = (if (isViewerPath) 0.96f else 0.84f) + (if (isViewerPath) 0.24f else 0.16f) * arcPeak
                val cardAlpha = when {
                    rawT <= 0.01f -> 0f
                    rawT < 0.10f -> (rawT / 0.10f).coerceIn(0f, 1f)
                    rawT > 0.88f -> ((1f - rawT) / 0.12f).coerceIn(0f, 1f)
                    else -> if (isViewerPath) 1f else 0.88f
                }

                if (cardAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .zIndex((if (isViewerPath) 12f else 4f) + cardIdx * 0.2f)
                            .graphicsLayer {
                                translationX = curX - halfW
                                translationY = curY - halfH
                                rotationZ = rotDeg
                                scaleX = cardScale
                                scaleY = cardScale
                                alpha = cardAlpha
                            },
                    ) {
                        ShelemCardBack(
                            deckSkin = deckSkin,
                            width = cardW,
                            height = cardH,
                            modifier = if (isViewerPath) {
                                Modifier.border(
                                    width = 1.dp,
                                    color = if (leg.toSeat == viewerSeat) {
                                        HeartsPalette.CleanHandEmerald.copy(alpha = 0.85f)
                                    } else {
                                        HeartsPalette.PassSelectGold.copy(alpha = 0.85f)
                                    },
                                    shape = RoundedCornerShape(if (compact) 4.dp else 5.dp),
                                )
                            } else {
                                Modifier
                            },
                        )
                    }
                }
            }
        }

        // 3. Crisp floating direction pill at center while cards glide across the oval ring
        val bannerAlpha = sin(p * PI.toFloat()).coerceIn(0f, 1f)
        if (bannerAlpha > 0.05f) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = HeartsPalette.DockGlassBg.copy(alpha = 0.92f),
                border = BorderStroke(1.2.dp, HeartsPalette.PassSelectGold.copy(alpha = 0.85f)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .zIndex(24f)
                    .graphicsLayer {
                        alpha = bannerAlpha
                        scaleX = 0.92f + 0.08f * bannerAlpha
                        scaleY = 0.92f + 0.08f * bannerAlpha
                    }
                    .testTag("hearts_pass_flight_direction_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = animation.direction.arrow,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = HeartsPalette.PassSelectGold,
                    )
                    Text(
                        text = if (strings.isPersian) {
                            "انتقال ${strings.digits(animation.cardCount)} کارت · ${strings.passLabel(animation.direction)}"
                        } else {
                            "Passing ${animation.cardCount} · ${strings.passLabel(animation.direction)}"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeartsThrownTrickCard(
    play: HeartsPlay,
    playOrder: Int,
    seatPoint: CompactEdgeSeatPoint,
    winnerPoint: CompactEdgeSeatPoint?,
    stageRootOrigin: MutableOffsetHolder,
    centerX: Float,
    centerY: Float,
    sweepActive: Boolean,
    sweepToCenter: Boolean,
    cardW: Dp,
    cardH: Dp,
    cardWPx: Float,
    cardHPx: Float,
    zOrder: Float,
    isWinnerCard: Boolean,
    isCancelled: Boolean,
    cancelledLabel: String,
    deckSkin: ShelemDeckSkin,
    isPersian: Boolean,
    compact: Boolean,
    voidPlaqueTag: String = "hearts_void_plaque",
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
            isWinner = isWinnerCard,
        )
    }
    SideEffect {
        if (boundFlight != null && boundFlight.isOverlayActive) {
            coordinator?.updateBoundTarget(
                flight = boundFlight,
                landRootX = stageRootOrigin.x + seatPoint.cardLandingX,
                landRootY = stageRootOrigin.y + seatPoint.cardLandingY,
                finalAngleDeg = seatPoint.cardAngleDeg,
                isWinner = isWinnerCard,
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
    val winnerHighlight = isWinnerCard && !sweepActive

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
                        targetX = if (sweepToCenter) centerX else (winnerPoint?.handAnchorX ?: seatPoint.cardLandingX),
                        targetY = if (sweepToCenter) centerY else (winnerPoint?.handAnchorY ?: seatPoint.cardLandingY),
                        centerX = centerX,
                        centerY = centerY,
                        sweepProgress = sp,
                        baseAngleDeg = poseScratch.rotationDeg,
                        baseScale = poseScratch.scale,
                    )
                    translationX = swept.x - halfW
                    translationY = swept.y - halfH
                    rotationZ = swept.rotationDeg
                    rotationX = swept.rotationXDeg
                    scaleX = swept.scale
                    scaleY = swept.scale
                    alpha = swept.alpha
                } else {
                    translationX = poseScratch.x - halfW
                    translationY = poseScratch.y - halfH
                    rotationZ = poseScratch.rotationDeg
                    rotationX = poseScratch.rotationXDeg
                    scaleX = poseScratch.scale
                    scaleY = poseScratch.scale
                    alpha = poseScratch.alpha
                }
                cameraDistance = 14f * density
            }
            .testTag("hearts_trick_card_${play.seat}"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            ShelemPlayingCard(
                card = play.card.toRenderCard(),
                deckSkin = deckSkin,
                isPersian = isPersian,
                width = cardW,
                height = cardH,
                isHighlighted = isWinnerCard,
                compact = compact,
                showPointValues = false,
                inFlight = isLocalThrowInFlight || sweepActive,
            )
            if (isCancelled) {
                HeartsCancelledCardOverlay(
                    cardW = cardW,
                    cardH = cardH,
                    compact = compact,
                    cancelledLabel = cancelledLabel,
                    plaqueTag = voidPlaqueTag,
                    modifier = Modifier.testTag("hearts_cancelled_card_${play.card.id}"),
                )
            }
        }
    }
}

/**
 * Shared Cancelling Hearts VOID treatment: a darkening scrim that mutes the card face, a crimson
 * border, and a centered VOID plaque that fades/scales in when two identical cards cancel.
 */
@Composable
internal fun HeartsCancelledCardOverlay(
    cardW: Dp,
    cardH: Dp,
    compact: Boolean,
    cancelledLabel: String,
    modifier: Modifier = Modifier,
    plaqueTag: String = "hearts_void_plaque",
) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        reveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        )
    }
    val shape = remember(compact) { RoundedCornerShape(if (compact) 7.dp else 9.dp) }
    val badgeFontSize = when {
        cardW < 40.dp -> 6.sp
        cardW < 44.dp -> 6.5.sp
        compact -> 7.5.sp
        else -> 9.sp
    }
    Box(
        modifier = modifier
            .size(width = cardW, height = cardH)
            .graphicsLayer { alpha = reveal.value.coerceIn(0f, 1f) }
            .clip(shape)
            .background(HeartsPalette.RubyCarpetBase.copy(alpha = 0.38f))
            .border(
                width = 1.6.dp,
                color = HeartsPalette.HeartsBrokenAccent,
                shape = shape,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = HeartsPalette.HeartsBrokenBg.copy(alpha = 0.94f),
            border = BorderStroke(0.9.dp, ShelemPalette.FiligreeGoldBright),
            modifier = Modifier
                .padding(bottom = if (compact) 2.dp else 3.dp)
                .testTag(plaqueTag)
                .graphicsLayer {
                    val p = reveal.value.coerceIn(0f, 1f)
                    alpha = p
                    val s = 0.86f + 0.14f * p
                    scaleX = s
                    scaleY = s
                },
        ) {
            Text(
                text = cancelledLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = badgeFontSize,
                    fontWeight = FontWeight.Black,
                ),
                color = ShelemPalette.FiligreeGoldBright,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HeartsSeatMedallion(
    player: HeartsPlayer,
    isActiveTurn: Boolean,
    isTrickWinner: Boolean,
    isPassingPhase: Boolean,
    requiredPassCount: Int = HeartsMatchState.PASS_CARD_COUNT,
    jackBonusEnabled: Boolean,
    strings: HeartsStringBundle,
    compact: Boolean,
    ultraCompact: Boolean = false,
    verticalSideLayout: Boolean,
) {
    val isPassReady = isPassingPhase && player.hasSubmittedPassFor(requiredPassCount)
    val shouldPulse = isActiveTurn && !isTrickWinner && !isPassReady
    val pulseAlphaState = if (shouldPulse) {
        val pulseTransition = rememberInfiniteTransition(label = "hearts_seat_pulse_${player.seat}")
        pulseTransition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(780),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "hearts_seat_border_alpha_${player.seat}",
        )
    } else {
        null
    }

    val borderColor = when {
        isTrickWinner -> ShelemPalette.LegalGlowGold
        isPassReady -> HeartsPalette.CleanHandEmerald
        isActiveTurn -> HeartsPalette.PassSelectGold
        else -> HeartsPalette.HudPillBorder.copy(alpha = 0.55f)
    }
    val medallionCornerDp = if (ultraCompact) 9.dp else 12.dp

    val queenCount = player.effectiveQueenCount
    val jackCount = player.effectiveJackCount

    val statusText: String
    val statusColor = when {
        isPassingPhase -> if (isPassReady) HeartsPalette.CleanHandEmerald else HeartsPalette.PassSelectGold
        queenCount > 0 -> HeartsPalette.QueenSpadesAccent
        player.capturedHeartsCount > 0 -> HeartsPalette.HeartsBrokenAccent
        jackBonusEnabled && jackCount > 0 -> HeartsPalette.JackDiamondsAccent
        else -> ShelemPalette.FiligreeGoldBright
    }
    statusText = if (isPassingPhase) {
        if (isPassReady) {
            if (strings.isPersian) "✓ آماده" else "✓ Ready"
        } else {
            if (strings.isPersian) "پاس..." else "Pass..."
        }
    } else {
        buildString {
            append(strings.digits(player.totalScore))
            val tags = buildList {
                if (player.capturedHeartsCount > 0) add("♥${strings.digits(player.capturedHeartsCount)}")
                if (queenCount > 0) add(if (queenCount > 1) "${strings.digits(queenCount)}Q♠" else "Q♠")
                if (jackBonusEnabled && jackCount > 0) add(if (jackCount > 1) "${strings.digits(jackCount)}J♦" else "J♦")
            }
            if (tags.isNotEmpty()) {
                append("·")
                append(tags.joinToString(""))
            } else if (player.roundPenaltyPoints != 0) {
                append("(${strings.signedPoints(player.roundPenaltyPoints)})")
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(medallionCornerDp),
        color = if (isActiveTurn || isTrickWinner) HeartsPalette.SeatCardActive else HeartsPalette.SeatCardIdle,
        border = if (pulseAlphaState == null) {
            BorderStroke(if (isActiveTurn || isTrickWinner || isPassReady) 1.5.dp else 0.9.dp, borderColor)
        } else {
            null
        },
        shadowElevation = if (isActiveTurn || isTrickWinner) 6.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                if (pulseAlphaState != null) {
                    drawRoundRect(
                        color = HeartsPalette.PassSelectGold.copy(alpha = pulseAlphaState.value),
                        cornerRadius = CornerRadius(medallionCornerDp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
            }
            .testTag("hearts_seat_plaque_${player.seat}"),
    ) {
        if (verticalSideLayout) {
            Column(
                modifier = Modifier.padding(
                    horizontal = if (ultraCompact) 2.5.dp else 4.dp,
                    vertical = if (ultraCompact) 2.5.dp else 4.dp,
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (ultraCompact) 1.dp else 2.dp),
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    PixelAvatarMedallion(
                        avatarId = player.avatarId,
                        ringColor = when {
                            isPassReady -> HeartsPalette.CleanHandEmerald
                            isActiveTurn || isTrickWinner -> HeartsPalette.PassSelectGold
                            else -> ShelemPalette.FiligreeGold
                        },
                        size = when {
                            ultraCompact -> 19.dp
                            compact -> 23.dp
                            else -> 27.dp
                        },
                        isActive = isActiveTurn || isTrickWinner || isPassReady,
                    )
                    if (isPassReady) {
                        Box(
                            modifier = Modifier
                                .size(if (ultraCompact) 10.dp else 12.dp)
                                .clip(CircleShape)
                                .background(HeartsPalette.CleanHandEmerald)
                                .border(0.8.dp, HeartsPalette.RubyCarpetBase, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = HeartsPalette.RubyCarpetBase,
                                modifier = Modifier.size(if (ultraCompact) 6.dp else 8.dp),
                            )
                        }
                    } else if (player.effectiveIsBot && !ultraCompact) {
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
                        fontSize = when {
                            ultraCompact -> 8.sp
                            compact -> 9.sp
                            else -> 9.5.sp
                        },
                    ),
                    color = IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (ultraCompact) 7.5.sp else 8.5.sp,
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
                modifier = Modifier.padding(
                    horizontal = if (ultraCompact) 4.dp else 6.dp,
                    vertical = if (ultraCompact) 2.5.dp else 4.dp,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 3.dp else 5.dp),
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    PixelAvatarMedallion(
                        avatarId = player.avatarId,
                        ringColor = when {
                            isPassReady -> HeartsPalette.CleanHandEmerald
                            isActiveTurn || isTrickWinner -> HeartsPalette.PassSelectGold
                            else -> ShelemPalette.FiligreeGold
                        },
                        size = when {
                            ultraCompact -> 19.dp
                            compact -> 24.dp
                            else -> 28.dp
                        },
                        isActive = isActiveTurn || isTrickWinner || isPassReady,
                    )
                    if (isPassReady) {
                        Box(
                            modifier = Modifier
                                .size(if (ultraCompact) 10.dp else 12.dp)
                                .clip(CircleShape)
                                .background(HeartsPalette.CleanHandEmerald)
                                .border(0.8.dp, HeartsPalette.RubyCarpetBase, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = HeartsPalette.RubyCarpetBase,
                                modifier = Modifier.size(if (ultraCompact) 6.dp else 8.dp),
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(0.5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = when {
                                    ultraCompact -> 8.sp
                                    compact -> 9.5.sp
                                    else -> 10.sp
                                },
                            ),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (player.effectiveIsBot && !ultraCompact) {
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
                            fontSize = if (ultraCompact) 7.5.sp else 8.5.sp,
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
        HeartsDramaticCueKind.QUEEN_OF_SPADES -> {
            val pts = if (cue.detailValue > 0) cue.detailValue else 13
            Quadruple(
                HeartsPalette.QueenSpadesBg,
                HeartsPalette.QueenSpadesAccent,
                "Q♠ ${strings.queenOfSpades}",
                if (strings.isPersian) "$actorName بی‌بی پیک (${strings.digits(pts)}+ امتیاز) را گرفت!" else "$actorName took the Queen of Spades (+$pts)!",
            )
        }
        HeartsDramaticCueKind.JACK_OF_DIAMONDS -> {
            val pts = if (cue.detailValue < 0) -cue.detailValue else 10
            Quadruple(
                HeartsPalette.JackDiamondsBg,
                HeartsPalette.JackDiamondsAccent,
                "J♦ ${strings.jackOfDiamonds}",
                if (strings.isPersian) "$actorName سرباز خشت (${strings.digits(pts)}− امتیاز) را برد!" else "$actorName captured the Jack of Diamonds (-$pts)!",
            )
        }
        HeartsDramaticCueKind.SHOOT_THE_MOON -> {
            val pts = if (cue.detailValue > 0) cue.detailValue else state.rules.moonPoints
            Quadruple(
                HeartsPalette.MoonShootBg,
                HeartsPalette.MoonShootAccent,
                "☾ ${strings.shootTheMoon}",
                if (strings.isPersian) "$actorName تمام ${strings.digits(pts)} امتیاز جریمه را تسخیر کرد!" else "$actorName swept all $pts penalty points!",
            )
        }
        HeartsDramaticCueKind.TIE_BREAKER -> Quadruple(
            HeartsPalette.MoonShootBg,
            ShelemPalette.FiligreeGoldBright,
            strings.tieBreaker,
            if (strings.isPersian) "تساوی در کمترین امتیاز — یک دست اضافه!" else "Tied for lowest score — extra tie-breaker hand!",
        )
        HeartsDramaticCueKind.TRICK_CANCELLED -> {
            val count = cue.detailValue.coerceAtLeast(state.withheldCards.size)
            Quadruple(
                HeartsPalette.HeartsBrokenBg,
                ShelemPalette.FiligreeGoldBright,
                "✕ ${strings.trickCancelled}",
                if (strings.isPersian) {
                    "${strings.digits(count)} کارت در بانک معوق ماند · $actorName دوباره شروع می‌کند"
                } else {
                    "$count cards held in Kitty · $actorName leads again"
                },
            )
        }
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
            val requiredPass = state.passCardCount
            val alreadySubmitted = viewerPlayer?.hasSubmittedPassFor(requiredPass) == true
            val recipientSeat = state.passDirection.recipientSeat(viewerSeat, state.seatCount)
            val recipientName = state.playerAt(recipientSeat)?.name
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = HeartsPalette.DockGlassBg,
                border = BorderStroke(
                    width = 1.3.dp,
                    color = if (alreadySubmitted) {
                        HeartsPalette.CleanHandEmerald.copy(alpha = 0.85f)
                    } else {
                        HeartsPalette.PassSelectGold.copy(alpha = 0.85f)
                    },
                ),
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
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = strings.passRecipientLabel(state.passDirection, recipientName),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = HeartsPalette.PassSelectGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.testTag("hearts_pass_selection_pips"),
                                ) {
                                    for (slot in 0 until requiredPass) {
                                        val filled = slot < selectedPassCount
                                        Box(
                                            modifier = Modifier
                                                .size(width = if (filled) 18.dp else 12.dp, height = 6.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    if (filled) {
                                                        ShelemPalette.FiligreeGoldBright
                                                    } else {
                                                        IvoryCardSurface.copy(alpha = 0.24f)
                                                    },
                                                ),
                                        )
                                    }
                                }
                            }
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
                            enabled = selectedPassCount == requiredPass,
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
                                text = "${strings.passCardsButtonFor(requiredPass)} (${strings.digits(selectedPassCount)}/${strings.digits(requiredPass)})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            )
                        }
                    }
                }
            }
        }

        state.phase == HeartsPhase.MOON_DECISION -> {
            val shooter = state.playerAt(state.moonShooterSeat)
            val moonPts = state.rules.moonPoints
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
                                    if (strings.isPersian) {
                                        "همه ${strings.digits(moonPts)} امتیاز جریمه را گرفتید! پاداش خود را انتخاب کنید:"
                                    } else {
                                        "You captured all $moonPts penalty points! Choose your reward:"
                                    }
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
                                        text = strings.moonAddRivalsTitleFor(moonPts),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = strings.moonAddRivalsSubFor(moonPts),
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
                                        text = strings.moonSubSelfTitleFor(moonPts),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = strings.moonSubSelfSubFor(moonPts),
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
