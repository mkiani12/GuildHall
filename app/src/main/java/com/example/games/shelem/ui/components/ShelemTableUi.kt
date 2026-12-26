package com.example.games.shelem.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.cards.*
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.ShelemPalette
import com.example.core.ui.AsyncDrawableImage
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import com.example.games.shelem.model.ShelemBidDraft
import com.example.games.shelem.model.ShelemBiddingRules
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPenaltyGuide
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.model.ShelemTrick
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemTableTheme
import com.example.games.shelem.viewmodel.ShelemDramaticCue
import com.example.games.shelem.viewmodel.ShelemDramaticCueKind

/**
 * Royal Amethyst Purple & Antique Gold Persian silk carpet room backdrop that frames
 * the carved-walnut Shelem card table with parlor chandelier depth and gold trim.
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
            .background(ShelemPalette.RoyalCarpetBase),
    ) {
        // Ornate woven royal amethyst purple & gold Persian carpet tapestry
        AsyncDrawableImage(
            resId = R.drawable.img_shelem_royal_carpet,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholderColor = ShelemPalette.RoyalCarpetBase,
            modifier = Modifier
                .fillMaxSize()
                .testTag("shelem_royal_carpet_backdrop"),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle warm parlor spotlight & regal plum vignette so the oval table commands focus
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ShelemPalette.RoyalCarpetPlumGlow,
                        ShelemPalette.RoyalCarpetVignette.copy(alpha = 0.56f),
                        ShelemPalette.RoyalCarpetVignette,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.44f),
                    radius = size.maxDimension * 0.72f,
                ),
            )

            // Carved walnut parlor frame & antique gold hairline along outer edges
            val railStroke = 4.dp.toPx()
            drawRect(
                color = ShelemPalette.WalnutRailDark.copy(alpha = 0.78f),
                topLeft = Offset(railStroke / 2f, railStroke / 2f),
                size = Size(size.width - railStroke, size.height - railStroke),
                style = Stroke(width = railStroke),
            )
            val goldInset = 9.dp.toPx()
            drawRoundRect(
                color = ShelemPalette.FiligreeGold.copy(alpha = 0.34f),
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
 * Compact Contract, Score, Trump & Double-Negative Risk Ribbon positioned cleanly under the top bar.
 */
@Composable
fun ShelemContractRiskRibbon(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    onOpenScoreboard: () -> Unit,
    modifier: Modifier = Modifier,
    viewerSeat: Int = 0,
) {
    val guide = ShelemPenaltyGuide.derive(state)
    val sides = ShelemPenaltyGuide.sides(state)
    val trump = state.trumpSuit
    val showLiveHandScores = state.phase == ShelemPhase.PLAYING ||
        state.phase == ShelemPhase.HAND_SCORING ||
        state.phase == ShelemPhase.MATCH_OVER ||
        (state.completedTricks.isNotEmpty() && state.phase != ShelemPhase.BIDDING)
    // The tug-of-war tracks points physically earned on the table this hand.
    // The declaring side also owns the buried widow: its card points plus the
    // phantom trick. Without that the bar stops just short of the bid line even
    // when the contract is already fulfilled. Widow points stay hidden from the
    // defenders, so only a viewer who has seen the burial (the declarer, or the
    // end-of-hand reveal) counts them.
    val widowRevealed = state.phase == ShelemPhase.HAND_SCORING || state.phase == ShelemPhase.MATCH_OVER
    val viewerKnowsWidow = widowRevealed || viewerSeat == state.declarerSeat
    val buriedCardPoints = state.discard.sumOf { it.points }
    // The buried widow always banks one phantom trick (5 points) once the
    // bury exists, so the declaring side starts the hand on 5 rather than 0.
    // The buried card points stay secret until the hand is scored.
    val widowTrickPoints = if (state.discard.isNotEmpty() && state.rules.discardCountsAsTrick) 5 else 0
    val revealedWidowCardPoints = if (widowRevealed) buriedCardPoints else 0
    // Solid fill = points physically won this hand plus the public widow
    // trick. At scoring the full buried value becomes public. The declaring
    // viewer additionally sees the still-hidden card points as a ghost.
    val liveDeclaring = state.liveDeclaringTrickPoints()
    val visibleDeclaringPoints = liveDeclaring + widowTrickPoints + revealedWidowCardPoints
    val liveDeclaringWithWidow = liveDeclaring + widowTrickPoints + buriedCardPoints
    val liveDefending = state.liveDefendingEarned()
    val breakThreshold = state.contractBreakDefendingThreshold()
    val doubleThreshold = state.rules.doubleNegativeDefendingThreshold
    val brokenLive = state.isContractBrokenLive()
    val doubleLive = state.isDoublePenaltyLive()

    // Viewer-relative live sides: viewer versus opponents.
    val viewerOnDeclaringSide = state.isDeclaringSeat(viewerSeat)
    val contractSecuredLive = viewerOnDeclaringSide && viewerKnowsWidow &&
        guide.bid > 0 && liveDeclaringWithWidow >= guide.bid
    val viewerWidowGhostPoints = if (viewerOnDeclaringSide && !widowRevealed) buriedCardPoints else 0
    val viewerLivePoints = if (viewerOnDeclaringSide) visibleDeclaringPoints else liveDefending
    val opponentLivePoints = if (viewerOnDeclaringSide) liveDefending else visibleDeclaringPoints
    // Colour each side by its role, not by the viewer: gold always means declaring,
    // emerald always means defending, matching the contract pills above.
    val viewerBarColor = if (viewerOnDeclaringSide) {
        ShelemPalette.DeclarerCrownGold
    } else {
        ShelemPalette.PartnerEmerald
    }
    val opponentBarColor = if (viewerOnDeclaringSide) {
        ShelemPalette.PartnerEmerald
    } else {
        ShelemPalette.DeclarerCrownGold
    }
    val lastSummary = state.lastRoundSummary ?: state.roundHistory.lastOrNull()
    val lastHandDeltas = lastSummary?.let { summary ->
        val declaringTeam = summary.declaringTeam.coerceIn(0, 1)
        summary.teamScoreDelta.getOrElse(declaringTeam) { 0 } to
            summary.teamScoreDelta.getOrElse(1 - declaringTeam) { 0 }
    }
    fun signed(value: Int): String = if (value > 0) "+$value" else "$value"

    val ribbonBorderColor by animateColorAsState(
        targetValue = when {
            doubleLive -> ShelemPalette.DoubleNegDanger
            brokenLive -> ShelemPalette.DoubleNegWarn
            else -> ShelemPalette.HudPillBorder
        },
        animationSpec = tween(280),
        label = "shelem_ribbon_border",
    )

    Surface(
        onClick = onOpenScoreboard,
        shape = RoundedCornerShape(16.dp),
        color = ShelemPalette.HudPillDark,
        border = BorderStroke(
            width = if (doubleLive || brokenLive) 1.5.dp else 1.dp,
            color = ribbonBorderColor,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("shelem_contract_risk_ribbon"),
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
                    GuildAnimatedCounterText(
                        numericValue = sides.left.headline,
                        formattedText = strings.digits(sides.left.headline),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = if (leftFrozen) ShelemPalette.FrozenIceAccent else IvoryCardSurface,
                    )
                }

                // Center Contract + Trump + Target pill
                GuildChangePopBox(triggerKey = "${trump?.name}_${guide.bid}_${guide.slam}") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ShelemPalette.RoyalCarpetBase.copy(alpha = 0.88f),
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
                                    if (strings.isPersian) "سوپر شلم ${strings.digits(guide.bid)}" else "SUPER SHELEM ${guide.bid}"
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
                                    "۲× در ${strings.digits(guide.threshold)}+ (${strings.digits(guide.doublePenalty)}-)"
                                } else {
                                    "2× at ${guide.threshold}+ (-${guide.doublePenalty})"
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
                                color = if (doubleLive) {
                                    ShelemPalette.DoubleNegDanger
                                } else if (guide.doubleEnabled && guide.bid > 0) {
                                    ShelemPalette.DoubleNegWarn
                                } else {
                                    IvoryCardSurface.copy(alpha = 0.72f)
                                },
                                maxLines = 1,
                            )
                            if (state.rules.playerCount == ShelemPlayerCount.FIVE &&
        state.declarerSeat != null &&
        (state.solo || state.partnerSeat != null)) {
                                Text(
                                    text = if (state.solo) strings.soloTeam else strings.partnerTeam,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Black),
                                    color = if (state.solo) ShelemPalette.DeclarerCrownGold else ShelemPalette.PartnerEmerald,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("shelem_ribbon_team_mode"),
                                )
                            }
                        }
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
                    GuildAnimatedCounterText(
                        numericValue = sides.right.headline,
                        formattedText = strings.digits(sides.right.headline),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = if (rightFrozen) ShelemPalette.FrozenIceAccent else IvoryCardSurface,
                    )
                }
            }

            // Live In-Hand Collected Points Telemetry Bar
            if (showLiveHandScores) {
                // Numeric live labels and the tug-of-war sit on physical sides
                // (opponents left of zero, the viewer's side right). Force LTR so
                // the Persian RTL layout never mirrors the physical zero point.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val liveCardBg by animateColorAsState(
                        targetValue = when {
                            doubleLive -> ShelemPalette.AlertDoubleBg.copy(alpha = 0.90f)
                            brokenLive -> ShelemPalette.AlertBrokenBg.copy(alpha = 0.86f)
                            contractSecuredLive -> ShelemPalette.EmeraldFeltShadow.copy(alpha = 0.92f)
                            else -> ShelemPalette.RoyalCarpetBase.copy(alpha = 0.88f)
                        },
                        animationSpec = tween(260),
                        label = "shelem_live_hand_bg",
                    )
                    val brassFrameBrush = remember(doubleLive, brokenLive, contractSecuredLive) {
                        when {
                            doubleLive -> Brush.horizontalGradient(
                                listOf(
                                    ShelemPalette.DoubleNegDanger,
                                    ShelemPalette.LegalGlowGold,
                                    ShelemPalette.DoubleNegDanger,
                                ),
                            )
                            brokenLive -> Brush.horizontalGradient(
                                listOf(
                                    ShelemPalette.DoubleNegWarn,
                                    ShelemPalette.FiligreeGoldBright,
                                    ShelemPalette.DoubleNegWarn,
                                ),
                            )
                            contractSecuredLive -> Brush.horizontalGradient(
                                listOf(
                                    ShelemPalette.PartnerEmerald,
                                    ShelemPalette.FiligreeGoldBright,
                                    ShelemPalette.PartnerEmerald,
                                ),
                            )
                            else -> Brush.horizontalGradient(
                                listOf(
                                    ShelemPalette.FiligreeGoldMuted,
                                    ShelemPalette.FiligreeGoldBright,
                                    ShelemPalette.FiligreeGold,
                                    ShelemPalette.FiligreeGoldBright,
                                    ShelemPalette.FiligreeGoldMuted,
                                ),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = liveCardBg,
                        border = BorderStroke(1.1.dp, brassFrameBrush),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shelem_contract_meter_frame"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawBehind {
                                    // Subtle top inner brass glint along the instrument bezel
                                    val inset = 14.dp.toPx()
                                    if (size.width > inset * 2f) {
                                        drawLine(
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    ShelemPalette.FiligreeGoldBright.copy(alpha = 0.28f),
                                                    Color.Transparent,
                                                ),
                                                startX = inset,
                                                endX = size.width - inset,
                                            ),
                                            start = Offset(inset, 1.2.dp.toPx()),
                                            end = Offset(size.width - inset, 1.2.dp.toPx()),
                                            strokeWidth = 1.dp.toPx(),
                                        )
                                    }
                                }
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("shelem_live_hand_scores"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = opponentBarColor.copy(alpha = 0.14f),
                                        border = BorderStroke(0.75.dp, opponentBarColor.copy(alpha = 0.42f)),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(opponentBarColor),
                                            )
                                            Text(
                                                text = "${strings.opponents} ${strings.digits(opponentLivePoints)}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                ),
                                                color = opponentBarColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("shelem_live_opponent_points"),
                                            )
                                        }
                                    }
                                }

                                val statusBadge = when {
                                    doubleLive -> if (strings.isPersian) "منفی ۲×!" else "2× PENALTY!"
                                    brokenLive -> if (strings.isPersian) "تعهد شکست!" else "BROKEN!"
                                    else -> null
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ShelemPalette.HudPillDark.copy(alpha = 0.94f),
                                    border = BorderStroke(
                                        0.9.dp,
                                        when {
                                            doubleLive -> ShelemPalette.DoubleNegDanger
                                            brokenLive -> ShelemPalette.DoubleNegWarn
                                            contractSecuredLive -> ShelemPalette.PartnerEmerald.copy(alpha = 0.85f)
                                            else -> ShelemPalette.FiligreeGold.copy(alpha = 0.7f)
                                        },
                                    ),
                                ) {
                                    Text(
                                        text = buildString {
                                            if (statusBadge != null) {
                                                append(statusBadge)
                                                append(" · ")
                                            }
                                            if (guide.bid > 0) {
                                                append(if (strings.isPersian) "تعهد " else "Bid ")
                                                append(strings.digits(guide.bid))
                                                append(" · ")
                                            }
                                            append(strings.targetLabel)
                                            append(" ")
                                            append(strings.digits(state.rules.targetScore))
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Black,
                                        ),
                                        color = when {
                                            doubleLive -> ShelemPalette.LegalGlowGold
                                            brokenLive -> ShelemPalette.DoubleNegWarn
                                            contractSecuredLive -> ShelemPalette.PartnerEmerald
                                            else -> ShelemPalette.FiligreeGoldBright
                                        },
                                        maxLines = 1,
                                        modifier = Modifier
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                            .testTag("shelem_live_tug_target"),
                                    )
                                }

                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterEnd,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = viewerBarColor.copy(alpha = 0.14f),
                                        border = BorderStroke(0.75.dp, viewerBarColor.copy(alpha = 0.42f)),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = "${strings.yourSide} ${strings.digits(viewerLivePoints)}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                ),
                                                color = viewerBarColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("shelem_live_viewer_points"),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(viewerBarColor),
                                            )
                                        }
                                    }
                                }
                            }

                            // Zero-centred live tug-of-war, re-keyed per hand so both
                            // halves begin empty instead of tweening down from the last.
                            key(state.roundNumber) {
                                ShelemLiveTugBar(
                                    viewerPoints = viewerLivePoints,
                                    opponentPoints = opponentLivePoints,
                                    viewerIsDeclaring = viewerOnDeclaringSide,
                                    totalPoints = state.rules.totalPoints,
                                    bid = guide.bid,
                                    breakThreshold = breakThreshold,
                                    doubleThreshold = if (guide.doubleEnabled) doubleThreshold else null,
                                    viewerColor = viewerBarColor,
                                    opponentColor = opponentBarColor,
                                    contractSecured = contractSecuredLive,
                                    contractBroken = brokenLive,
                                    viewerGhostPoints = viewerWidowGhostPoints,
                                    strings = strings,
                                )
                            }
                        }
                    }
                }

                // Last-hand chip lives on its own line so its arrival never re-measures the bar.
                AnimatedVisibility(
                    visible = lastHandDeltas != null,
                    enter = fadeIn(tween(durationMillis = 150)) +
                        scaleIn(initialScale = 0.95f, animationSpec = tween(durationMillis = 150)),
                    exit = fadeOut(tween(durationMillis = 120)),
                    modifier = Modifier.padding(top = 3.dp),
                ) {
                    val deltas = lastHandDeltas
                    if (deltas != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ShelemPalette.HudPillDark,
                            border = BorderStroke(0.8.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.7f)),
                            modifier = Modifier.testTag("shelem_last_hand_chip"),
                        ) {
                            Text(
                                text = "${strings.lastHandChip} ${signed(deltas.first)}/${signed(deltas.second)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold),
                                color = ShelemPalette.FiligreeGoldBright,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * One tappable threshold on the live tug-of-war. [value] is always expressed in
 * table points; [onViewerSide] decides which half owns it (right = viewer,
 * left = opponents), so the marker mirrors when the viewer defends.
 */
private data class ShelemTugThreshold(
    val tag: String,
    val label: String,
    val title: String,
    val body: String,
    val value: Int,
    val onViewerSide: Boolean,
    val color: Color,
)

/**
 * A threshold tick plus the label lane it occupies. Two thresholds that are
 * only a few table points apart (5P break 115 vs double 110) would otherwise
 * print their numbers on top of each other.
 */
private data class ShelemPlacedThreshold(
    val marker: ShelemTugThreshold,
    val xPx: Float,
    val lane: Int,
)

/**
 * Zero-centred live tug-of-war for the current hand.
 *
 * Geometry: the track is split at its exact midpoint by [testTag]
 * `shelem_live_tug_zero_marker`. The viewer's side grows to the RIGHT from the
 * centre and the opposing side grows to the LEFT. Each side is independent and
 * normalised to the whole table:
 *
 *     fillFraction = (sidePoints / rules.totalPoints).coerceIn(0f, 1f)
 *
 * so a side needs every point on the table to fill its whole half, and both
 * halves can be partially filled at the same time. Both start at 0 at hand
 * start because the bar is re-keyed per round and the animation is a plain
 * `tween` that Compose scales with the platform animator duration scale.
 *
 * The declarer's banked widow ghost stacks beyond the solid fill (from
 * [viewerGhostPoints]'s animated solid edge outwards) so hidden points visibly
 * bridge the gap to the bid line instead of hiding underneath the fill.
 *
 * Threshold marker x-fraction (0 = track start, 1 = track end):
 *
 *     fraction = 0.5 ± 0.5 * (value / totalPoints)
 *
 * with `+` when the threshold belongs to the viewer's side and `-` otherwise.
 */
@Composable
private fun ShelemLiveTugBar(
    viewerPoints: Int,
    opponentPoints: Int,
    viewerIsDeclaring: Boolean,
    totalPoints: Int,
    bid: Int,
    breakThreshold: Int?,
    doubleThreshold: Int?,
    viewerColor: Color,
    opponentColor: Color,
    contractSecured: Boolean,
    contractBroken: Boolean,
    viewerGhostPoints: Int = 0,
    strings: ShelemStringBundle,
    modifier: Modifier = Modifier,
) {
    val safeTotal = totalPoints.coerceAtLeast(1)
    val viewerTarget = (viewerPoints.toFloat() / safeTotal).coerceIn(0f, 1f)
    val opponentTarget = (opponentPoints.toFloat() / safeTotal).coerceIn(0f, 1f)
    // 200ms strong ease-out. animateFloatAsState drives frames through the
    // recomposer's MotionDurationScale, so the platform animator scale (including
    // "animations off") is honoured without a second manual multiplier.
    val fillSpec = tween<Float>(
        durationMillis = 200,
        easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f),
    )
    val viewerFill by animateFloatAsState(
        targetValue = viewerTarget,
        animationSpec = fillSpec,
        label = "shelem_tug_viewer_fill",
    )
    val opponentFill by animateFloatAsState(
        targetValue = opponentTarget,
        animationSpec = fillSpec,
        label = "shelem_tug_opponent_fill",
    )
    val ghostTarget = (viewerGhostPoints.toFloat() / safeTotal).coerceIn(0f, 1f)
    val viewerGhostFill by animateFloatAsState(
        targetValue = ghostTarget,
        animationSpec = fillSpec,
        label = "shelem_tug_viewer_ghost",
    )

    val barHeight = 16.dp
    val trackGap = 5.dp
    val labelLaneHeight = 18.dp
    val markerHitWidth = 46.dp
    val statusGap = 3.dp
    val statusHeight = 20.dp
    val trackShape = RoundedCornerShape(999.dp)
    val haptics = rememberBoardHaptics()

    val contractLive = bid > 0
    val markers = buildList {
        if (contractLive) {
            add(
                ShelemTugThreshold(
                    tag = "shelem_threshold_bid",
                    label = strings.digits(bid),
                    title = if (strings.isPersian) "خط تعهد" else "Bid line",
                    body = if (strings.isPersian) {
                        "حاکم باید ${strings.digits(bid)} از ${strings.digits(totalPoints)} امتیاز میز را بگیرد تا تعهد انجام شود."
                    } else {
                        "The declaring side must earn $bid of the table's $totalPoints points to make the contract."
                    },
                    value = bid,
                    onViewerSide = viewerIsDeclaring,
                    color = ShelemPalette.LegalGlowGold,
                ),
            )
        }
        breakThreshold?.takeIf { contractLive && it in 1..safeTotal }?.let { threshold ->
            add(
                ShelemTugThreshold(
                    tag = "shelem_threshold_break",
                    label = strings.digits(threshold),
                    title = if (strings.isPersian) "شکست تعهد" else "Contract break",
                    body = if (strings.isPersian) {
                        "اگر مدافعان به ${strings.digits(threshold)} امتیاز برسند، تعهد ${strings.digits(bid)} می‌شکند."
                    } else {
                        "Defenders break the ${bid} bid once they reach $threshold points."
                    },
                    value = threshold,
                    onViewerSide = !viewerIsDeclaring,
                    color = ShelemPalette.DoubleNegWarn,
                ),
            )
        }
        doubleThreshold?.takeIf { contractLive && it in 1..safeTotal }?.let { threshold ->
            add(
                ShelemTugThreshold(
                    tag = "shelem_threshold_double",
                    label = strings.digits(threshold),
                    title = if (strings.isPersian) "جریمه دوبرابر" else "Double penalty",
                    body = if (strings.isPersian) {
                        "اگر مدافعان بیش از نیمی از امتیاز میز (${strings.digits(threshold)}+) را بگیرند، جریمه حاکم دوبرابر می‌شود."
                    } else {
                        "Defenders reaching $threshold points (more than half of $totalPoints) double the declarer's penalty."
                    },
                    value = threshold,
                    onViewerSide = !viewerIsDeclaring,
                    color = ShelemPalette.DoubleNegDanger,
                ),
            )
        }
    }
    val statusPresent = contractSecured || contractBroken

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("shelem_live_tug_bar"),
    ) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val density = LocalDensity.current
        val markerHitWidthPx = with(density) { markerHitWidth.toPx() }
        val barHeightPx = with(density) { barHeight.toPx() }
        val trackGapPx = with(density) { trackGap.toPx() }
        val labelLaneHeightPx = with(density) { labelLaneHeight.toPx() }
        // Greedy label lanes: a marker stays on the first line where its hit box
        // does not overlap the previous marker on that line.
        val placements = remember(markers, widthPx, markerHitWidthPx) {
            val positioned = markers.map { marker ->
                val fraction = 0.5f +
                    (if (marker.onViewerSide) 1f else -1f) *
                    0.5f * (marker.value.toFloat() / safeTotal).coerceIn(0f, 1f)
                marker to widthPx * fraction
            }.sortedBy { it.second }
            val laneEnds = mutableListOf<Float>()
            positioned.map { (marker, x) ->
                var lane = laneEnds.indexOfFirst { x - it >= markerHitWidthPx + 4f }
                if (lane < 0) {
                    lane = laneEnds.size
                    laneEnds.add(x)
                } else {
                    laneEnds[lane] = x
                }
                ShelemPlacedThreshold(marker, x, lane.coerceAtMost(1))
            }
        }
        // Reserve only the label lanes and status slot actually in use so a
        // single-line or label-free hand never carries a dead band inside the frame.
        val laneCount = (placements.maxOfOrNull { it.lane } ?: -1) + 1
        val labelBlockHeight = if (laneCount > 0) {
            trackGap + labelLaneHeight * laneCount
        } else {
            0.dp
        }
        val statusBlockHeight = if (statusPresent) statusGap + statusHeight else 0.dp
        val widgetHeight = barHeight + labelBlockHeight + statusBlockHeight

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(widgetHeight),
        ) {
            // Carved trough: obsidian-amethyst recess, etched brass calibration
            // scale, and a gilded bezel that stays legible on every alert tint.
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height(barHeight)
                    .clip(trackShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                ShelemPalette.RoyalCarpetVignette,
                                ShelemPalette.WalnutRailDark,
                                ShelemPalette.HudPillDark,
                            ),
                        ),
                    )
                    .drawBehind {
                        // Deep-set top shadow gives the channel real depth.
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.58f), Color.Transparent),
                                endY = size.height * 0.62f,
                            ),
                        )
                        // Warm brass bounce along the lower lip.
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, ShelemPalette.FiligreeGoldBright.copy(alpha = 0.16f)),
                                startY = size.height * 0.55f,
                                endY = size.height,
                            ),
                        )
                        // Engraved calibration scale: quarter marks of each half
                        // plus faint subdivisions, like a brass balance beam.
                        val minorColor = ShelemPalette.FiligreeGoldBright.copy(alpha = 0.16f)
                        val majorColor = ShelemPalette.FiligreeGoldBright.copy(alpha = 0.32f)
                        val stroke = 0.75.dp.toPx()
                        for (i in 1 until 16) {
                            if (i % 4 == 0) continue
                            val x = size.width * i / 16f
                            val half = if (i % 2 == 0) 0.20f else 0.12f
                            drawLine(
                                color = minorColor,
                                start = Offset(x, size.height * (0.5f - half)),
                                end = Offset(x, size.height * (0.5f + half)),
                                strokeWidth = stroke,
                            )
                        }
                        for (i in listOf(4, 12)) {
                            val x = size.width * i / 16f
                            drawLine(
                                color = majorColor,
                                start = Offset(x, size.height * 0.15f),
                                end = Offset(x, size.height * 0.85f),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                    }
                    .border(
                        width = 1.15.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                ShelemPalette.FiligreeGoldMuted.copy(alpha = 0.75f),
                                ShelemPalette.FiligreeGoldBright.copy(alpha = 0.98f),
                                ShelemPalette.FiligreeGold.copy(alpha = 0.90f),
                                ShelemPalette.FiligreeGoldBright.copy(alpha = 0.98f),
                                ShelemPalette.FiligreeGoldMuted.copy(alpha = 0.75f),
                            ),
                        ),
                        shape = trackShape,
                    ),
            ) {
                // Opponent half: grows leftwards from centre.
                ShelemTugOpponentFill(
                    fill = opponentFill,
                    color = opponentColor,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .fillMaxWidth(0.5f),
                )

                // Viewer half: grows rightwards from centre.
                ShelemTugViewerFill(
                    fill = viewerFill,
                    color = viewerColor,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .fillMaxWidth(0.5f),
                )

                // Banked widow ghost stacked outwards from the solid fill edge.
                if (viewerGhostFill > 0.001f) {
                    ShelemTugViewerGhost(
                        solidFill = viewerFill,
                        ghostFill = viewerGhostFill,
                        color = viewerColor,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .fillMaxWidth(0.5f),
                    )
                }

                // Inner lip shadow turns the flat track into a recessed channel.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawBehind {
                            drawRoundRect(
                                color = Color.Black.copy(alpha = 0.42f),
                                topLeft = Offset(1.2.dp.toPx(), 1.2.dp.toPx()),
                                size = Size(
                                    size.width - 2.4.dp.toPx(),
                                    size.height - 2.4.dp.toPx(),
                                ),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                style = Stroke(width = 0.9.dp.toPx()),
                            )
                        },
                )

                // Top specular glass highlight along the brass channel.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.20f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
            }

            // Central fulcrum medallion. The gold lozenge reads as the zero
            // pivot of a balance beam rather than a plain divider line.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-2).dp)
                    .width(14.dp)
                    .height(barHeight + 4.dp)
                    .testTag("shelem_live_tug_zero_marker"),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    // Fine gold seam through the trough.
                    drawLine(
                        color = ShelemPalette.FiligreeGoldBright.copy(alpha = 0.55f),
                        start = Offset(cx, 2.dp.toPx()),
                        end = Offset(cx, size.height - 2.dp.toPx()),
                        strokeWidth = 0.9.dp.toPx(),
                    )
                    val halfW = size.width * 0.30f
                    val halfH = size.height * 0.42f
                    val casing = Path().apply {
                        moveTo(cx, cy - halfH)
                        lineTo(cx + halfW, cy)
                        lineTo(cx, cy + halfH)
                        lineTo(cx - halfW, cy)
                        close()
                    }
                    drawPath(casing, color = ShelemPalette.HudPillDark.copy(alpha = 0.98f))
                    drawPath(
                        casing,
                        color = ShelemPalette.FiligreeGoldBright.copy(alpha = 0.95f),
                        style = Stroke(width = 1.1.dp.toPx()),
                    )
                    val bead = Path().apply {
                        moveTo(cx, cy - halfH * 0.52f)
                        lineTo(cx + halfW * 0.52f, cy)
                        lineTo(cx, cy + halfH * 0.52f)
                        lineTo(cx - halfW * 0.52f, cy)
                        close()
                    }
                    drawPath(bead, color = ShelemPalette.FiligreeGoldBright)
                    drawCircle(
                        color = ShelemPalette.CardIvoryTop.copy(alpha = 0.92f),
                        radius = 1.dp.toPx(),
                        center = Offset(cx - 0.35.dp.toPx(), cy - 0.75.dp.toPx()),
                    )
                }
            }

            // Precision pin overlay: danger-zone hatch, crash stems, gemmed
            // threshold pins, and the tether down to each callout badge.
            if (placements.isNotEmpty()) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val breakX = placements.firstOrNull {
                        it.marker.tag == "shelem_threshold_break"
                    }?.xPx
                    val doubleX = placements.firstOrNull {
                        it.marker.tag == "shelem_threshold_double"
                    }?.xPx
                    if (breakX != null && doubleX != null) {
                        val left = minOf(breakX, doubleX)
                        val right = maxOf(breakX, doubleX)
                        if (right - left > 0.5f) {
                            val radius = CornerRadius(barHeightPx / 2f, barHeightPx / 2f)
                            drawRoundRect(
                                color = ShelemPalette.DoubleNegDanger.copy(alpha = 0.22f),
                                topLeft = Offset(left, 0f),
                                size = Size(right - left, barHeightPx),
                                cornerRadius = radius,
                            )
                            clipRect(
                                left = left + 1f,
                                top = 0f,
                                right = right - 1f,
                                bottom = barHeightPx,
                            ) {
                                val step = 6.5.dp.toPx()
                                var x = left - barHeightPx
                                while (x < right) {
                                    drawLine(
                                        color = ShelemPalette.DoubleNegDanger.copy(alpha = 0.42f),
                                        start = Offset(x, barHeightPx),
                                        end = Offset(x + barHeightPx, 0f),
                                        strokeWidth = 0.9.dp.toPx(),
                                    )
                                    x += step
                                }
                            }
                            drawLine(
                                color = ShelemPalette.DoubleNegDanger.copy(alpha = 0.72f),
                                start = Offset(left, 0f),
                                end = Offset(left, barHeightPx),
                                strokeWidth = 1.dp.toPx(),
                            )
                            drawLine(
                                color = ShelemPalette.DoubleNegDanger.copy(alpha = 0.72f),
                                start = Offset(right, 0f),
                                end = Offset(right, barHeightPx),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                    }
                    placements.forEach { placed ->
                        val marker = placed.marker
                        val x = placed.xPx
                        val pillTopY = barHeightPx + trackGapPx + labelLaneHeightPx * placed.lane
                        // Delicate stem tying the threshold pin on the track to its callout.
                        drawLine(
                            color = marker.color.copy(alpha = 0.60f),
                            start = Offset(x, barHeightPx),
                            end = Offset(x, pillTopY),
                            strokeWidth = 1.dp.toPx(),
                        )
                        // Dark casing keeps the pin crisp over bright fills.
                        drawLine(
                            color = ShelemPalette.HudPillDark.copy(alpha = 0.82f),
                            start = Offset(x, 0f),
                            end = Offset(x, barHeightPx),
                            strokeWidth = 3.4.dp.toPx(),
                        )
                        drawLine(
                            color = marker.color.copy(alpha = 0.98f),
                            start = Offset(x, 0f),
                            end = Offset(x, barHeightPx),
                            strokeWidth = 1.6.dp.toPx(),
                        )
                        // Gemmed diamond jewel at the pin centre.
                        val d = 3.2.dp.toPx()
                        val cy = barHeightPx * 0.5f
                        fun diamond(scale: Float) = Path().apply {
                            moveTo(x, cy - d * scale)
                            lineTo(x + d * scale * 0.8f, cy)
                            lineTo(x, cy + d * scale)
                            lineTo(x - d * scale * 0.8f, cy)
                            close()
                        }
                        drawPath(diamond(1.30f), color = ShelemPalette.HudPillDark.copy(alpha = 0.94f))
                        drawPath(diamond(1f), color = marker.color)
                        drawPath(
                            diamond(1f),
                            color = ShelemPalette.HudPillDark.copy(alpha = 0.62f),
                            style = Stroke(width = 0.7.dp.toPx()),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.76f),
                            radius = 0.75.dp.toPx(),
                            center = Offset(x - 0.75.dp.toPx(), cy - 1.05.dp.toPx()),
                        )
                    }
                }
            }

            // Clean pill-framed threshold callouts (tappable for explanation popover).
            placements.forEach { placed ->
                val marker = placed.marker
                val reached = (if (marker.onViewerSide) viewerPoints else opponentPoints) >= marker.value
                val leftPx = (placed.xPx - markerHitWidthPx / 2f)
                    .coerceIn(0f, (widthPx - markerHitWidthPx).coerceAtLeast(0f))
                val topPx = barHeightPx + trackGapPx + labelLaneHeightPx * placed.lane
                key(marker.tag) {
                    ShelemTugThresholdBadge(
                        marker = marker,
                        reached = reached,
                        strings = strings,
                        modifier = Modifier
                            .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                            .width(markerHitWidth)
                            .height(labelLaneHeight),
                    )
                }
            }

            // Engraved verdict plaque when contract is secured or broken.
            if (statusPresent) {
                val badgeAccent = if (contractSecured) ShelemPalette.PartnerEmerald else ShelemPalette.DoubleNegDanger
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeAccent.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, badgeAccent.copy(alpha = 0.95f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .testTag("shelem_tug_contract_state"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(badgeAccent, CircleShape),
                        )
                        Text(
                            text = if (contractSecured) {
                                if (strings.isPersian) "تعهد تأمین شد ✓" else "Contract secured ✓"
                            } else {
                                if (strings.isPersian) "تعهد شکست ✕" else "Contract broken ✕"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Black,
                            ),
                            color = if (contractSecured) ShelemPalette.PartnerEmerald else IvoryCardSurface,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Opponent half of the tug-of-war. Grows leftwards from the centre; draws the
 * glossy jewel fill, luminous leading edge, and exposes its live fraction via
 * [ProgressBarRangeInfo].
 */
@Composable
private fun ShelemTugOpponentFill(
    fill: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .testTag("shelem_live_tug_opponent_fill")
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(fill, 0f..1f)
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fraction = fill.coerceIn(0f, 1f)
            if (fraction <= 0.001f) return@Canvas
            val startX = size.width * (1f - fraction)
            val fillWidth = size.width - startX
            val bright = lerp(color, Color.White, 0.34f)
            val deep = lerp(color, Color.Black, 0.12f)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(bright, color, deep.copy(alpha = 0.90f)),
                    startX = startX,
                    endX = size.width,
                ),
                topLeft = Offset(startX, 0f),
                size = Size(fillWidth, size.height),
            )
            drawShelemTugFillGloss(left = startX, width = fillWidth, height = size.height)
            // Luminous leading edge at the outer (left) tip.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        lerp(color, Color.White, 0.55f).copy(alpha = 0.62f),
                        Color.Transparent,
                    ),
                    center = Offset(startX, size.height * 0.5f),
                    radius = size.height * 1.15f,
                ),
                radius = size.height * 1.15f,
                center = Offset(startX, size.height * 0.5f),
            )
            drawLine(
                color = Color.White.copy(alpha = 0.86f),
                start = Offset(startX, 1.6.dp.toPx()),
                end = Offset(startX, size.height - 1.6.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Viewer half of the tug-of-war. Grows rightwards from the centre with the
 * mirror-image gloss and leading edge.
 */
@Composable
private fun ShelemTugViewerFill(
    fill: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .testTag("shelem_live_tug_viewer_fill")
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(fill, 0f..1f)
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fraction = fill.coerceIn(0f, 1f)
            if (fraction <= 0.001f) return@Canvas
            val fillWidth = size.width * fraction
            val bright = lerp(color, Color.White, 0.34f)
            val deep = lerp(color, Color.Black, 0.12f)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(deep.copy(alpha = 0.90f), color, bright),
                    startX = 0f,
                    endX = fillWidth,
                ),
                topLeft = Offset.Zero,
                size = Size(fillWidth, size.height),
            )
            drawShelemTugFillGloss(left = 0f, width = fillWidth, height = size.height)
            // Luminous leading edge at the outer (right) tip.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        lerp(color, Color.White, 0.55f).copy(alpha = 0.62f),
                        Color.Transparent,
                    ),
                    center = Offset(fillWidth, size.height * 0.5f),
                    radius = size.height * 1.15f,
                ),
                radius = size.height * 1.15f,
                center = Offset(fillWidth, size.height * 0.5f),
            )
            drawLine(
                color = Color.White.copy(alpha = 0.86f),
                start = Offset(fillWidth, 1.6.dp.toPx()),
                end = Offset(fillWidth, size.height - 1.6.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Banked, still-hidden points stacked beyond the viewer's solid fill. Rendered
 * as a translucent hatched band whose dashed leading boundary shows how far
 * the declarer's buried widow reaches toward the bid line.
 */
@Composable
private fun ShelemTugViewerGhost(
    solidFill: Float,
    ghostFill: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .testTag("shelem_live_tug_viewer_ghost")
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(ghostFill, 0f..1f)
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val solid = solidFill.coerceIn(0f, 1f)
            val ghost = ghostFill.coerceIn(0f, 1f)
            val startX = size.width * solid
            val endX = size.width * (solid + ghost).coerceAtMost(1f)
            val bandWidth = endX - startX
            if (bandWidth <= 0.5f) return@Canvas
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        color.copy(alpha = 0.22f),
                        ShelemPalette.FiligreeGoldBright.copy(alpha = 0.26f),
                    ),
                    startX = startX,
                    endX = endX,
                ),
                topLeft = Offset(startX, 0f),
                size = Size(bandWidth, size.height),
            )
            clipRect(left = startX, top = 0f, right = endX, bottom = size.height) {
                val step = 5.5.dp.toPx()
                var x = startX - size.height
                while (x < endX) {
                    drawLine(
                        color = ShelemPalette.FiligreeGoldBright.copy(alpha = 0.50f),
                        start = Offset(x, size.height),
                        end = Offset(x + size.height, 0f),
                        strokeWidth = 0.95.dp.toPx(),
                    )
                    x += step
                }
                drawLine(
                    color = ShelemPalette.FiligreeGoldBright.copy(alpha = 0.95f),
                    start = Offset(endX, 1.4.dp.toPx()),
                    end = Offset(endX, size.height - 1.4.dp.toPx()),
                    strokeWidth = 1.3.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(3.2.dp.toPx(), 2.2.dp.toPx()),
                    ),
                )
            }
            drawLine(
                color = ShelemPalette.FiligreeGoldBright.copy(alpha = 0.55f),
                start = Offset(startX, 0.8.dp.toPx()),
                end = Offset(endX, 0.8.dp.toPx()),
                strokeWidth = 0.9.dp.toPx(),
            )
        }
    }
}

/**
 * Tappable numeric badge hanging below a threshold pin. Opening it reveals the
 * explanatory [ShelemThresholdPopover].
 */
@Composable
private fun ShelemTugThresholdBadge(
    marker: ShelemTugThreshold,
    reached: Boolean,
    strings: ShelemStringBundle,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    var expanded by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .clickable {
                haptics.cardTap()
                expanded = !expanded
            }
            .testTag(marker.tag),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (reached) {
                marker.color.copy(alpha = 0.30f)
            } else {
                ShelemPalette.HudPillDark.copy(alpha = 0.94f)
            },
            border = BorderStroke(
                width = if (reached) 1.15.dp else 0.85.dp,
                color = marker.color.copy(alpha = if (reached) 1f else 0.78f),
            ),
            shadowElevation = 1.5.dp,
        ) {
            Text(
                text = marker.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (strings.isPersian) 0.sp else 0.2.sp,
                ),
                color = if (reached) IvoryCardSurface else marker.color,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        if (expanded) {
            ShelemThresholdPopover(
                title = marker.title,
                body = marker.body,
                strings = strings,
                testTag = marker.tag,
                onDismiss = { expanded = false },
            )
        }
    }
}

/**
 * Vertical gloss shared by both fills: a bright specular shoulder, a clear
 * middle so the jewel hue reads, and a darkened lower bevel.
 */
private fun DrawScope.drawShelemTugFillGloss(
    left: Float,
    width: Float,
    height: Float,
) {
    if (width <= 0f) return
    drawRect(
        brush = Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.38f),
            0.30f to Color.White.copy(alpha = 0.08f),
            0.56f to Color.Transparent,
            1f to Color.Black.copy(alpha = 0.22f),
            startY = 0f,
            endY = height,
        ),
        topLeft = Offset(left, 0f),
        size = Size(width, height),
    )
}

/**
 * Small parchment popover for a tug-of-war threshold, mirroring the DowHelpTip
 * contract: a focusable [Popup] dismisses on outside tap, the first open fades
 * and scales in over 170ms, and nothing in the ribbon re-measures.
 */
@Composable
private fun ShelemThresholdPopover(
    title: String,
    body: String,
    strings: ShelemStringBundle,
    testTag: String,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val positionProvider = remember {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val x = (anchorBounds.center.x - popupContentSize.width / 2)
                    .coerceAtMost(windowSize.width - popupContentSize.width)
                    .coerceAtLeast(0)
                val below = anchorBounds.bottom + 8
                val y = if (below + popupContentSize.height <= windowSize.height) {
                    below
                } else {
                    (anchorBounds.top - popupContentSize.height - 8).coerceAtLeast(0)
                }
                return IntOffset(x, y)
            }
        }
    }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        // The popover is outside the bar's forced-LTR scope: restore the natural
        // paragraph direction for the parchment copy.
        CompositionLocalProvider(
            LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            var appeared by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { appeared = true }
            AnimatedVisibility(
                visible = appeared,
                enter = fadeIn(tween(durationMillis = 170)) +
                    scaleIn(initialScale = 0.94f, animationSpec = tween(durationMillis = 170)),
                exit = ExitTransition.None,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ShelemPalette.CardIvoryTop,
                    border = BorderStroke(1.4.dp, ShelemPalette.FiligreeGold),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .widthIn(min = 200.dp, max = 264.dp)
                        .testTag("${testTag}_popover"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(ShelemPalette.WalnutRailMid, CircleShape),
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = ShelemPalette.WalnutRailDark,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            IconButton(
                                onClick = {
                                    haptics.cardTap()
                                    onDismiss()
                                },
                                modifier = Modifier.testTag("${testTag}_close"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings.close,
                                    tint = ShelemPalette.WalnutRailMid,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                            color = ShelemPalette.WalnutRailDark,
                        )
                        Text(
                            text = if (strings.isPersian) "برای بستن بیرون را لمس کنید." else "Tap outside to close.",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = ShelemPalette.FiligreeGoldMuted,
                        )
                    }
                }
            }
        }
    }
}

private data class OvalSeatPoint(
    val seatCenterX: Float,
    val seatCenterY: Float,
    val cardLandingX: Float,
    val cardLandingY: Float,
    val cardAngleDeg: Float,
    val angleRad: Double,
    val isSideSeat: Boolean,
    val plaqueWidthPx: Float,
    val plaqueHeightPx: Float,
)

private data class OvalTableGeometry(
    val cx: Float,
    val cy: Float,
    val feltRx: Float,
    val feltRy: Float,
    val seats: List<OvalSeatPoint>,
    val fittedCardWPx: Float,
    val fittedCardHPx: Float,
)

/**
 * Polar angles around the oval table (screen Y points downward: +90° = South / Viewer,
 * 0° = East, -90° = North, 180° = West). Counter-clockwise seating order for 3P, 4P, and 5P.
 *
 * Shared with the last-trick recap so a replayed trick sits exactly where it was played.
 */
internal fun shelemSeatAngleDegrees(relativeOffset: Int, seatCount: Int): Double = when (seatCount) {
    3 -> when (relativeOffset) {
        0 -> 90.0    // South (You)
        1 -> -34.0   // Upper-Right
        else -> -146.0 // Upper-Left
    }
    5 -> when (relativeOffset) {
        0 -> 90.0    // South (You)
        1 -> 12.0    // Lower-East
        2 -> -56.0   // Upper-East
        3 -> -124.0  // Upper-West
        else -> 168.0 // Lower-West
    }
    else -> when (relativeOffset) {
        0 -> 90.0    // South (You)
        1 -> 0.0     // East
        2 -> -90.0   // North (Partner across)
        else -> 180.0 // West
    }
}

private fun computeOvalTableGeometry(
    stageW: Float,
    stageH: Float,
    seatCount: Int,
    topSeatWPx: Float,
    topSeatHPx: Float,
    sideSeatWPx: Float,
    sideSeatHPx: Float,
    cardWPx: Float,
    cardHPx: Float,
    southPadPx: Float,
    clearancePx: Float,
): OvalTableGeometry {
    // Reserve dedicated outer left/right gutters for side seat plaques and top gutter for North seats
    // so player names NEVER overlap cards thrown onto the inner oval felt.
    val edgeMargin = 4f
    val sideGutter = (sideSeatWPx + edgeMargin).coerceAtMost(stageW * 0.25f)
    val topGutter = (topSeatHPx + edgeMargin).coerceAtMost(stageH * 0.26f)
    val bottomGutter = southPadPx.coerceAtLeast(22f).coerceAtMost(stageH * 0.16f)

    val cx = stageW * 0.5f
    val clearInnerW = (stageW - sideGutter * 2f).coerceAtLeast(cardWPx * 2.15f)
    val clearInnerH = (stageH - topGutter - bottomGutter).coerceAtLeast(cardHPx * 1.65f)
    val cy = topGutter + clearInnerH * 0.50f

    // Balanced, non-stretching seat & card ring so vertical proportions stay circular/soft-oval
    // rather than elongating vertically on taller screens.
    val feltRx = (clearInnerW * 0.50f + sideSeatWPx * 0.08f).coerceAtMost(stageW * 0.44f)
    val feltRy = (clearInnerH * 0.48f)
        .coerceAtMost(feltRx * 1.10f)
        .coerceAtMost(stageH * 0.39f)
        .coerceAtLeast(cardHPx * 0.75f)

    data class RawOvalSeat(
        val seatCenterX: Float,
        val seatCenterY: Float,
        val angleRad: Double,
        val isSideSeat: Boolean,
        val plaqueWidthPx: Float,
        val plaqueHeightPx: Float,
    )

    val rawSeats = (0 until seatCount).map { offset ->
        val rad = shelemSeatAngleDegrees(offset, seatCount) * PI / 180.0
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val isSide = offset != 0 && abs(cosA) > 0.55f
        val pW = if (isSide) sideSeatWPx else topSeatWPx
        val pH = if (isSide) sideSeatHPx else topSeatHPx

        val seatCenterX = when {
            offset == 0 -> cx
            isSide && cosA > 0f -> (stageW - pW * 0.5f - edgeMargin).coerceAtLeast(cx + feltRx * 0.78f)
            isSide && cosA < 0f -> (pW * 0.5f + edgeMargin).coerceAtMost(cx - feltRx * 0.78f)
            else -> (cx + cosA * (feltRx * 0.94f)).coerceIn(pW * 0.5f + edgeMargin, stageW - pW * 0.5f - edgeMargin)
        }
        val seatCenterY = when {
            offset == 0 -> (stageH - 10f).coerceIn(cy + feltRy * 0.72f, stageH)
            isSide -> (cy + sinA * (feltRy * 0.88f)).coerceIn(pH * 0.5f + edgeMargin, stageH - bottomGutter - pH * 0.35f)
            else -> (pH * 0.5f + edgeMargin).coerceAtMost(cy - feltRy * 0.84f)
        }

        RawOvalSeat(
            seatCenterX = seatCenterX,
            seatCenterY = seatCenterY,
            angleRad = rad,
            isSideSeat = isSide,
            plaqueWidthPx = pW,
            plaqueHeightPx = pH,
        )
    }

    // Derive exact plaque-free inner carpet arena so played cards never touch seat plaques or each other
    var arenaLeft = edgeMargin + clearancePx
    var arenaRight = stageW - edgeMargin - clearancePx
    var arenaTop = edgeMargin + clearancePx
    val arenaBottom = (stageH - bottomGutter).coerceAtLeast(arenaTop + 24f)

    rawSeats.forEachIndexed { offset, seat ->
        if (offset == 0) return@forEachIndexed
        val plaqueLeft = (seat.seatCenterX - seat.plaqueWidthPx * 0.5f)
            .coerceIn(2f, (stageW - seat.plaqueWidthPx - 2f).coerceAtLeast(2f))
        val plaqueTop = (seat.seatCenterY - seat.plaqueHeightPx * 0.5f)
            .coerceIn(2f, (stageH - seat.plaqueHeightPx - 2f).coerceAtLeast(2f))
        val plaqueRight = plaqueLeft + seat.plaqueWidthPx
        val plaqueBottom = plaqueTop + seat.plaqueHeightPx

        if (seat.isSideSeat) {
            if (seat.seatCenterX < cx) {
                arenaLeft = maxOf(arenaLeft, plaqueRight + clearancePx)
            } else {
                arenaRight = minOf(arenaRight, plaqueLeft - clearancePx)
            }
        } else {
            arenaTop = maxOf(arenaTop, plaqueBottom + clearancePx)
        }
    }
    if (arenaRight - arenaLeft < 40f) {
        val fallbackPad = (stageW * 0.16f).coerceAtLeast(4f)
        arenaLeft = fallbackPad
        arenaRight = (stageW - fallbackPad).coerceAtLeast(arenaLeft + 24f)
    }
    if (arenaBottom - arenaTop < 40f) {
        arenaTop = (stageH * 0.18f).coerceAtLeast(4f)
    }

    val trickLayout = computeNonOverlappingTrickLayout(
        arenaLeft = arenaLeft,
        arenaTop = arenaTop,
        arenaRight = arenaRight,
        arenaBottom = arenaBottom,
        seatAnglesRad = rawSeats.map { it.angleRad },
        preferredCardW = cardWPx,
        preferredCardH = cardHPx,
        minGapPx = clearancePx.coerceAtLeast(5f),
        maxWinnerScale = 1.07f,
    )

    val seats = rawSeats.mapIndexed { idx, raw ->
        val slot = trickLayout.slots[idx]
        OvalSeatPoint(
            seatCenterX = raw.seatCenterX,
            seatCenterY = raw.seatCenterY,
            cardLandingX = slot.centerX,
            cardLandingY = slot.centerY,
            cardAngleDeg = slot.angleDeg,
            angleRad = raw.angleRad,
            isSideSeat = raw.isSideSeat,
            plaqueWidthPx = raw.plaqueWidthPx,
            plaqueHeightPx = raw.plaqueHeightPx,
        )
    }

    return OvalTableGeometry(
        cx = (arenaLeft + arenaRight) * 0.5f,
        cy = (arenaTop + arenaBottom) * 0.5f,
        feltRx = feltRx,
        feltRy = feltRy,
        seats = seats,
        fittedCardWPx = trickLayout.cardWPx,
        fittedCardHPx = trickLayout.cardHPx,
    )
}

private data class ShelemOpeningPromptLayout(
    val maxWidthPx: Float,
    val centerYPx: Float,
)

/**
 * Collision-free placement for the centred opening prompt.
 *
 * Width: the prompt is horizontally centred, so it is capped to the narrowest
 * corridor between the centre line and the inner edge of any seat plaque. A
 * plaque that does not straddle the centre can then never be reached at any
 * height. A plaque that *does* straddle the centre (the four-player North seat)
 * cannot be avoided by narrowing, so its vertical band pushes the prompt below
 * it (or above it) instead.
 *
 * Height: the downward drop is proportional to the real stage height and grows
 * when the table is compact or the seat ring is dense (five players). The
 * resulting centre is clamped between the top seat band and a bottom reserve
 * that keeps the viewer's south pill and the hand dock clear.
 */
private fun computeShelemOpeningPromptLayout(
    stageW: Float,
    stageH: Float,
    cx: Float,
    cy: Float,
    promptHeightPx: Float,
    widthCapPx: Float,
    compact: Boolean,
    denseSeats: Boolean,
    keepOut: List<Rect>,
    bottomReservePx: Float,
    gapPx: Float,
): ShelemOpeningPromptLayout {
    var corridorHalfPx = (stageW * 0.5f - gapPx).coerceAtLeast(gapPx)
    keepOut.forEach { rect ->
        when {
            rect.right <= cx -> corridorHalfPx = minOf(corridorHalfPx, cx - rect.right)
            rect.left >= cx -> corridorHalfPx = minOf(corridorHalfPx, rect.left - cx)
        }
    }
    val corridorWidthPx = (corridorHalfPx * 2f - gapPx * 2f).coerceAtLeast(gapPx)
    val maxWidthPx = minOf(widthCapPx, corridorWidthPx)

    val dropFraction = when {
        compact && denseSeats -> 0.24f
        compact -> 0.17f
        denseSeats -> 0.16f
        else -> 0.10f
    }
    val minCenterY = promptHeightPx / 2f + gapPx
    val maxCenterY = (stageH - bottomReservePx - promptHeightPx / 2f - gapPx)
        .coerceAtLeast(minCenterY)
    var centerY = (cy + stageH * dropFraction).coerceIn(minCenterY, maxCenterY)

    val straddlers = keepOut.filter { it.left < cx && it.right > cx }.sortedBy { it.top }
    repeat(2) {
        straddlers.forEach { rect ->
            val topEdge = centerY - promptHeightPx / 2f - gapPx
            val bottomEdge = centerY + promptHeightPx / 2f + gapPx
            if (bottomEdge > rect.top && topEdge < rect.bottom) {
                val below = rect.bottom + gapPx + promptHeightPx / 2f
                val above = rect.top - gapPx - promptHeightPx / 2f
                centerY = when {
                    below <= maxCenterY -> below
                    above >= minCenterY -> above
                    else -> centerY
                }
            }
        }
    }
    return ShelemOpeningPromptLayout(maxWidthPx = maxWidthPx, centerYPx = centerY)
}

/**
 * Parametrically balanced round/oval Persian parlor card-table stage for 3, 4, and 5 players.
 *
 * - Seats wrap evenly around the carved-walnut oval felt in dedicated outer gutters so player names
 *   NEVER overlap thrown cards.
 * - Thrown cards physically fly with bouncy spring motion from the throwing player's perimeter seat
 *   to their directional inner-ellipse lane closest to that player — ZERO player-name text captions.
 * - Completed tricks hold cleanly (~1.2s) with a golden winner halo before sweeping smoothly
 *   into the trick winner's seat (~380ms).
 * - Displays dramatic shockwave alert banners on Contract Broken and ×2 Double Penalty triggers.
 */
@Composable
fun ShelemRoundTableStage(
    state: ShelemMatchState,
    viewerSeat: Int,
    deckSkin: ShelemDeckSkin,
    tableTheme: ShelemTableTheme,
    strings: ShelemStringBundle,
    modifier: Modifier = Modifier,
    heldCompletedTrick: ShelemTrick? = null,
    trickSweepActive: Boolean = false,
    dramaticCue: ShelemDramaticCue? = null,
    onDismissDramaticCue: () -> Unit = {},
) {
    val seatCount = state.seatCount.coerceIn(3, 5)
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
            .testTag("shelem_round_table_stage"),
    ) {
        val stageW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val stageH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val compactTable = maxHeight < 290.dp || maxWidth < 380.dp

        val topSeatW = if (compactTable) 90.dp else 104.dp
        val topSeatH = if (compactTable) 50.dp else 56.dp
        val sideSeatW = if (compactTable) 64.dp else 72.dp
        val sideSeatH = if (compactTable) 66.dp else 74.dp
        val preferredCardW = if (compactTable) 52.dp else 62.dp
        val preferredCardH = if (compactTable) 74.dp else 88.dp

        val topSeatWPx = with(density) { topSeatW.toPx() }
        val topSeatHPx = with(density) { topSeatH.toPx() }
        val sideSeatWPx = with(density) { sideSeatW.toPx() }
        val sideSeatHPx = with(density) { sideSeatH.toPx() }
        val preferredCardWPx = with(density) { preferredCardW.toPx() }
        val preferredCardHPx = with(density) { preferredCardH.toPx() }
        val southPadPx = with(density) { (if (compactTable) 30.dp else 36.dp).toPx() }
        val clearancePx = with(density) { 8.dp.toPx() }

        val geometry = remember(
            stageW,
            stageH,
            seatCount,
            topSeatWPx,
            topSeatHPx,
            sideSeatWPx,
            sideSeatHPx,
            preferredCardWPx,
            preferredCardHPx,
            southPadPx,
            clearancePx,
        ) {
            computeOvalTableGeometry(
                stageW = stageW,
                stageH = stageH,
                seatCount = seatCount,
                topSeatWPx = topSeatWPx,
                topSeatHPx = topSeatHPx,
                sideSeatWPx = sideSeatWPx,
                sideSeatHPx = sideSeatHPx,
                cardWPx = preferredCardWPx,
                cardHPx = preferredCardHPx,
                southPadPx = southPadPx,
                clearancePx = clearancePx,
            )
        }
        val cardWPx = geometry.fittedCardWPx
        val cardHPx = geometry.fittedCardHPx
        val trickCardW = with(density) { cardWPx.toDp() }
        val trickCardH = with(density) { cardHPx.toDp() }

        // Nominal plaque rectangles for the four/five rendered opponent seats.
        // The actual seat cards are laid out inside these rectangles, so a prompt
        // kept outside them can never cover a plaque or steal its taps.
        val seatPlaqueKeepOuts = remember(geometry, stageW, stageH) {
            geometry.seats.mapIndexedNotNull { offset, point ->
                if (offset == 0) return@mapIndexedNotNull null
                val left = (point.seatCenterX - point.plaqueWidthPx / 2f)
                    .coerceIn(2f, (stageW - point.plaqueWidthPx - 2f).coerceAtLeast(2f))
                val top = (point.seatCenterY - point.plaqueHeightPx / 2f)
                    .coerceIn(2f, (stageH - point.plaqueHeightPx - 2f).coerceAtLeast(2f))
                Rect(
                    left = left,
                    top = top,
                    right = left + point.plaqueWidthPx,
                    bottom = top + point.plaqueHeightPx,
                )
            }
        }
        // Conservative height budget: the prompt itself wraps to at most a few
        // lines at the capped width, but a slightly larger box keeps the bottom
        // clamp safe on tiny stages without changing the normal placement.
        val promptHeightEstimatePx = with(density) { 160.dp.toPx() }
        val promptWidthCapPx = with(density) { (if (compactTable) 198.dp else 236.dp).toPx() }
        val promptBottomReservePx = with(density) { 34.dp.toPx() }
        val promptGapPx = with(density) { 8.dp.toPx() }
        val openingPromptLayout = remember(
            geometry,
            seatPlaqueKeepOuts,
            stageW,
            stageH,
            compactTable,
            seatCount,
            promptHeightEstimatePx,
            promptWidthCapPx,
            promptBottomReservePx,
            promptGapPx,
        ) {
            computeShelemOpeningPromptLayout(
                stageW = stageW,
                stageH = stageH,
                cx = geometry.cx,
                cy = geometry.cy,
                promptHeightPx = promptHeightEstimatePx,
                widthCapPx = promptWidthCapPx,
                compact = compactTable,
                denseSeats = seatCount >= 5,
                keepOut = seatPlaqueKeepOuts,
                bottomReservePx = promptBottomReservePx,
                gapPx = promptGapPx,
            )
        }

        // 1. Open Royal Persian Carpet Stage — no center green/colored oval or circle,
        // letting the woven royal carpet serve as the uninterrupted full-screen background.
        // Only subtle directional antique-gold lane ticks near each seat orient card throws.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("shelem_open_carpet_arena"),
        ) {
            geometry.seats.forEach { seatPt ->
                val cosA = cos(seatPt.angleRad).toFloat()
                val sinA = sin(seatPt.angleRad).toFloat()
                val p1 = Offset(geometry.cx + cosA * geometry.feltRx * 0.68f, geometry.cy + sinA * geometry.feltRy * 0.68f)
                val p2 = Offset(geometry.cx + cosA * geometry.feltRx * 0.84f, geometry.cy + sinA * geometry.feltRy * 0.84f)
                drawLine(
                    color = ShelemPalette.FiligreeGold.copy(alpha = 0.26f),
                    start = p1,
                    end = p2,
                    strokeWidth = 1.2.dp.toPx(),
                )
            }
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
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (geometry.cx - stageW * 0.5f).roundToInt(),
                                (geometry.cy - stageH * 0.5f).roundToInt(),
                            )
                        }
                        .align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy((-20).dp)) {
                        repeat(state.widow.size.coerceIn(1, 6)) {
                            ShelemCardBack(
                                deckSkin = deckSkin,
                                width = if (compactTable) 42.dp else 50.dp,
                                height = if (compactTable) 60.dp else 72.dp,
                            )
                        }
                    }
                    val highest = state.bidding?.highestBid ?: 0
                    val highestName = state.bidding?.highestBidderSeat?.let { state.playerAt(it)?.name }?.let(strings::seatName)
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
                val winnerSeat = displayedTrick?.winnerSeat
                val winnerRel = winnerSeat?.let { Math.floorMod(it - viewerSeat, seatCount) }
                val winnerPoint = winnerRel?.let { geometry.seats.getOrNull(it) }

                plays.forEachIndexed { playIndex, play ->
                    val rel = Math.floorMod(play.seat - viewerSeat, seatCount)
                    val seatPoint = geometry.seats.getOrElse(rel) { geometry.seats.first() }
                    val isWinner = winnerSeat != null && winnerSeat == play.seat
                    val playKey = "${state.roundNumber}_${displayedTrick?.index ?: 0}_${play.seat}_${play.card.id}"
                    key(playKey) {
                        ThrownTrickCard(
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
                            isTrump = play.card.suit != null && play.card.suit == state.trumpSuit,
                            isWinner = isWinner,
                            deckSkin = deckSkin,
                            isPersian = strings.isPersian,
                            compact = compactTable,
                        )
                    }
                }
            } else {
                // Idle / awaiting next lead prompt centered cleanly on the felt
                val activeName = state.playerAt(state.currentSeat)?.name?.let(strings::seatName).orEmpty()
                val hokmOpening = state.phase == ShelemPhase.PLAYING && state.firstLeadPending && state.trumpSuit != null
                val firstLeadDeclaresHokm = state.phase == ShelemPhase.PLAYING &&
                    state.firstLeadPending && state.trumpSuit == null
                val openingHighlight = hokmOpening || firstLeadDeclaresHokm
                // Placement is derived from the live stage height and the seat
                // keep-out rectangles (see computeShelemOpeningPromptLayout):
                // the drop grows on compact/dense tables, the width is capped to
                // the corridor between the side plaques, and the centre is
                // clamped above the viewer's south pill / hand-dock reserve.
                val promptCenterY = if (openingHighlight) openingPromptLayout.centerYPx else geometry.cy
                val promptMaxWidth = with(density) { openingPromptLayout.maxWidthPx.toDp() }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ShelemPalette.HudPillDark.copy(alpha = 0.88f),
                    border = BorderStroke(
                        width = if (openingHighlight) 1.3.dp else 1.dp,
                        color = if (openingHighlight) ShelemPalette.LegalGlowGold else ShelemPalette.HudPillBorder,
                    ),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (geometry.cx - stageW * 0.5f).roundToInt(),
                                (promptCenterY - stageH * 0.5f).roundToInt(),
                            )
                        }
                        .widthIn(max = promptMaxWidth)
                        .align(Alignment.Center)
                        .testTag("shelem_opening_prompt"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = when {
                                hokmOpening -> {
                                    val t = state.trumpSuit
                                    if (strings.isPersian) {
                                        "شروع با حکم (${t.symbol} ${t.nameFa})"
                                    } else {
                                        "Lead Hokm (${t.symbol} ${t.nameEn})"
                                    }
                                }
                                firstLeadDeclaresHokm -> strings.firstLeadDeclaresHokm
                                else -> strings.phaseLabel(state.phase)
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ShelemPalette.FiligreeGoldBright,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (firstLeadDeclaresHokm) {
                            Text(
                                text = strings.firstLeadDeclaresHokmHint,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = IvoryCardSurface.copy(alpha = 0.76f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (activeName.isNotBlank()) {
                            Text(
                                text = if (strings.isPersian) "نوبت $activeName" else "$activeName's turn",
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryCardSurface.copy(alpha = 0.88f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        // 3. Perimeter Seats positioned cleanly in outer gutters — never covering thrown cards
        for (offset in 1 until seatCount) {
            val seat = (viewerSeat + offset) % seatCount
            val player = state.playerAt(seat) ?: continue
            val pt = geometry.seats.getOrElse(offset) { continue }
            val edgeSide = edgeSideForSeat(pt.angleRad, pt.isSideSeat)
            val plaqueW = if (pt.isSideSeat) sideSeatW else topSeatW
            val xPx = (pt.seatCenterX - pt.plaqueWidthPx / 2f)
                .coerceIn(2f, (stageW - pt.plaqueWidthPx - 2f).coerceAtLeast(2f))
            val yPx = (pt.seatCenterY - pt.plaqueHeightPx / 2f)
                .coerceIn(2f, (stageH - pt.plaqueHeightPx - 2f).coerceAtLeast(2f))

            PlacedOpponentEdgeFan(
                cardCount = player.hand.size,
                edgeSide = edgeSide,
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
                ShelemTableSeatNode(
                    player = player,
                    state = state,
                    viewerSeat = viewerSeat,
                    strings = strings,
                    compact = compactTable,
                    verticalSideLayout = pt.isSideSeat,
                )
            }
        }

        // 4. South HUD stack: trick pot/winner pill sits cleanly ABOVE viewer status tags
        // (Frozen / Declarer / Partner / Bid) so points can never slip underneath status pills.
        val viewerPlayer = state.playerAt(viewerSeat)
        val trickWinnerSeat = displayedTrick?.winnerSeat
        val trickPts = if (heldCompletedTrick != null) {
            heldCompletedTrick.points
        } else {
            plays.sumOf { it.card.points } + 5
        }
        val leadSuit = displayedTrick?.leadSuit
        val winnerName = if (heldCompletedTrick != null && trickWinnerSeat != null) {
            state.playerAt(trickWinnerSeat)?.name?.let(strings::seatName)
        } else {
            null
        }
        val showTrickPotPill = plays.isNotEmpty() &&
            (leadSuit != null || displayedTrick?.specialLead == true || winnerName != null)

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 6.dp, vertical = 2.dp)
                .zIndex(28f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        ) {
            if (showTrickPotPill) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (winnerName != null) ShelemPalette.BidLeaderBg else ShelemPalette.HudPillDark.copy(alpha = 0.92f),
                    border = BorderStroke(
                        width = if (winnerName != null) 1.3.dp else 0.9.dp,
                        color = if (winnerName != null) ShelemPalette.BrassGlow else ShelemPalette.FiligreeGold.copy(alpha = 0.72f),
                    ),
                    shadowElevation = if (winnerName != null) 6.dp else 2.dp,
                    modifier = Modifier.testTag("shelem_trick_pot_pill"),
                ) {
                    val badgeText = if (winnerName != null) {
                        if (strings.isPersian) "★ $winnerName +${strings.digits(trickPts)}" else "★ $winnerName +$trickPts"
                    } else {
                        buildString {
                            if (displayedTrick?.specialLead == true) {
                                append("★ ")
                            } else if (leadSuit != null) {
                                append(leadSuit.symbol)
                                append(" ")
                            }
                            append("+${strings.digits(trickPts)}")
                        }
                    }
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (winnerName != null) 10.sp else 9.5.sp,
                            fontWeight = FontWeight.Black,
                        ),
                        color = if (winnerName != null) ShelemPalette.BidLeaderText else ShelemPalette.FiligreeGoldBright,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            if (viewerPlayer != null) {
                ShelemViewerSouthAnchor(
                    player = viewerPlayer,
                    state = state,
                    strings = strings,
                    compactLabels = showTrickPotPill,
                )
            }
        }

        // 5. Dramatic Contract-Broken & Double-Penalty Shockwave Banner
        if (dramaticCue != null) {
            ShelemDramaticAlertBanner(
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

/**
 * GPU-layer curved-arc thrown trick card:
 * - Zero composition-phase reads of animation state (0 recompositions/frame at 60–120fps)
 * - Snappy curved wrist-flick toss with subtle 3D perspective lift onto the directional lane
 * - Two-stage staggered gather-and-glide trick collection into the winning seat.
 */
@Composable
private fun ThrownTrickCard(
    play: com.example.games.shelem.model.ShelemPlay,
    playOrder: Int,
    seatPoint: OvalSeatPoint,
    winnerPoint: OvalSeatPoint?,
    stageRootOrigin: MutableOffsetHolder,
    centerX: Float,
    centerY: Float,
    sweepActive: Boolean,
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
            kotlinx.coroutines.delay(playOrder * TRICK_SWEEP_STAGGER_MS)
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
                    startX = seatPoint.seatCenterX,
                    startY = seatPoint.seatCenterY,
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
                        targetX = winnerPoint?.seatCenterX ?: seatPoint.cardLandingX,
                        targetY = winnerPoint?.seatCenterY ?: seatPoint.cardLandingY,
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
            inFlight = isLocalThrowInFlight || sweepActive,
        )
    }
}

/**
 * Dramatic tabletop shockwave alert fired when defenders break the declarer's contract
 * or push into the ×2 Double Penalty zone (>50% of total table points).
 */
@Composable
fun ShelemDramaticAlertBanner(
    cue: ShelemDramaticCue,
    strings: ShelemStringBundle,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDouble = cue.kind == ShelemDramaticCueKind.DOUBLE_PENALTY
    val pop = remember(cue.id) { Animatable(0.65f) }
    val ringExpand = remember(cue.id) { Animatable(0f) }

    LaunchedEffect(cue.id) {
        pop.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        )
    }
    LaunchedEffect(cue.id) {
        ringExpand.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = if (isDouble) 900 else 700, easing = FastOutSlowInEasing),
        )
    }

    val pulseTransition = rememberInfiniteTransition(label = "shelem_dramatic_pulse_${cue.id}")
    val pulseBorderState = pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "shelem_dramatic_pulse_border",
    )
    val bannerAccentColor = if (isDouble) ShelemPalette.LegalGlowGold else ShelemPalette.DoubleNegWarn
    val bannerStrokeDp = if (isDouble) 2.2.dp else 1.6.dp

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
            .clickable(onClick = onDismiss)
            .testTag("shelem_dramatic_cue_banner"),
        contentAlignment = Alignment.Center,
    ) {
        // Expanding radial shockwave rings behind the banner
        Canvas(modifier = Modifier.size(if (isDouble) 220.dp else 180.dp)) {
            val r1 = size.minDimension * (0.28f + 0.34f * ringExpand.value)
            val a1 = (1f - ringExpand.value).coerceIn(0f, 1f) * 0.65f
            drawCircle(
                color = (if (isDouble) ShelemPalette.DoubleNegDanger else ShelemPalette.DoubleNegWarn).copy(alpha = a1),
                radius = r1,
                style = Stroke(width = (if (isDouble) 4.dp else 2.6.dp).toPx()),
            )
            if (isDouble) {
                val r2 = size.minDimension * (0.18f + 0.44f * ringExpand.value)
                drawCircle(
                    color = ShelemPalette.LegalGlowGold.copy(alpha = a1 * 0.85f),
                    radius = r2,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isDouble) ShelemPalette.AlertDoubleBg else ShelemPalette.AlertBrokenBg,
            shadowElevation = 14.dp,
            modifier = Modifier
                .widthIn(min = 210.dp, max = 310.dp)
                .drawWithContent {
                    drawContent()
                    drawRoundRect(
                        color = bannerAccentColor.copy(alpha = pulseBorderState.value),
                        cornerRadius = CornerRadius(18.dp.toPx()),
                        style = Stroke(width = bannerStrokeDp.toPx()),
                    )
                },
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (isDouble) ShelemPalette.LegalGlowGold else ShelemPalette.DoubleNegWarn,
                        modifier = Modifier.size(if (isDouble) 22.dp else 19.dp),
                    )
                    Text(
                        text = if (isDouble) {
                            if (strings.isPersian) "منفی دوبرابر ×۲!" else "DOUBLE PENALTY ×2!"
                        } else {
                            if (strings.isPersian) "تعهد شکست!" else "CONTRACT BROKEN!"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = if (isDouble) ShelemPalette.LegalGlowGold else IvoryCardSurface,
                        textAlign = TextAlign.Center,
                    )
                }
                Text(
                    text = if (isDouble) {
                        if (strings.isPersian) {
                            "مدافعان ${strings.digits(cue.defendingPoints)} از ${strings.digits(cue.totalPoints)} گرفتند (بیش از نصف) · جریمه -${strings.digits(cue.penaltyAmount)}"
                        } else {
                            "Defenders hit ${cue.defendingPoints}/${cue.totalPoints} (>50%) · Penalty -${cue.penaltyAmount}"
                        }
                    } else {
                        if (strings.isPersian) {
                            "مدافعان ${strings.digits(cue.defendingPoints)} امتیاز گرفتند · تعهد ${strings.digits(cue.bid)} شکست (-${strings.digits(cue.penaltyAmount)})"
                        } else {
                            "Defenders reached ${cue.defendingPoints} pts · Bid ${cue.bid} failed (-${cue.penaltyAmount})"
                        }
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = IvoryCardSurface.copy(alpha = 0.94f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ShelemTableSeatNode(
    player: ShelemPlayer,
    state: ShelemMatchState,
    viewerSeat: Int,
    strings: ShelemStringBundle,
    compact: Boolean,
    verticalSideLayout: Boolean = false,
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
    val isFivePlayer = state.rules.playerCount == com.example.games.shelem.model.ShelemPlayerCount.FIVE &&
        state.declarerSeat != null &&
        (state.solo || state.partnerSeat != null)

    // Read pulse strictly in draw phase so active seat plaques trigger 0 recompositions/sec
    val pulseAlphaState = if (isActiveTurn && !isHighestBidder) {
        val pulseTransition = rememberInfiniteTransition(label = "shelem_seat_pulse_${player.seat}")
        pulseTransition.animateFloat(
            initialValue = 0.58f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(720), RepeatMode.Reverse),
            label = "shelem_seat_pulse_alpha",
        )
    } else {
        null
    }

    val containerColor = when {
        isHighestBidder -> ShelemPalette.SeatCardActive
        isActiveTurn -> ShelemPalette.SeatCardActive
        hasPassed -> ShelemPalette.SeatCardPassed
        else -> ShelemPalette.SeatCardIdle
    }
    val borderColor = when {
        isHighestBidder -> ShelemPalette.BidLeaderBg
        isActiveTurn -> ShelemPalette.LegalGlowGold.copy(alpha = 0.55f)
        isFrozen -> ShelemPalette.FrozenIceBorder
        isDeclarer -> ShelemPalette.DeclarerCrownGold
        isPartner || isTeammate -> ShelemPalette.PartnerEmerald.copy(alpha = 0.85f)
        else -> ShelemPalette.HudPillBorder
    }
    val ringColor = when {
        isHighestBidder -> ShelemPalette.BidLeaderBg
        isActiveTurn -> ShelemPalette.LegalGlowGold
        isFrozen -> ShelemPalette.FrozenIceAccent
        else -> ShelemPalette.seatAccent(player.seat)
    }
    // Seat plaques show role and score only. The number of cards a rival holds is
    // public at the table but it is noise under the avatar, so it is not shown.
    val subline = when {
        isFivePlayer && state.solo && isDeclarer -> if (strings.isPersian) "★ تنها" else "★ Solo"
        isFivePlayer && isDeclarer -> if (strings.isPersian) "★ حاکم" else "★ Decl"
        isFivePlayer && isPartner -> if (strings.isPersian) "شریک" else "Partner"
        isFivePlayer -> if (strings.isPersian) "مدافع" else "Defender"
        isDeclarer -> if (strings.isPersian) "★ حاکم" else "★ Decl"
        isPartner -> if (strings.isPersian) "شریک" else "Part"
        isTeammate -> if (strings.isPersian) "یار" else "Ally"
        state.usesIndividualScores() -> strings.digits(state.seatScore(player.seat))
        else -> if (strings.isPersian) "مدافع" else "Defender"
    }
    val sublineColor = when {
        isDeclarer -> ShelemPalette.DeclarerCrownGold
        isPartner || isTeammate -> ShelemPalette.PartnerEmerald
        isFrozen -> ShelemPalette.FrozenIceAccent
        else -> ShelemPalette.FiligreeGoldBright.copy(alpha = 0.85f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.testTag("shelem_seat_card_${player.seat}"),
    ) {
        Surface(
            shape = RoundedCornerShape(13.dp),
            color = containerColor,
            border = if (pulseAlphaState == null) {
                BorderStroke(if (isActiveTurn || isHighestBidder) 1.8.dp else 1.dp, borderColor)
            } else {
                null
            },
            shadowElevation = if (isActiveTurn || isHighestBidder) 6.dp else 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    if (pulseAlphaState != null) {
                        drawRoundRect(
                            color = ShelemPalette.LegalGlowGold.copy(alpha = pulseAlphaState.value),
                            cornerRadius = CornerRadius(13.dp.toPx()),
                            style = Stroke(width = 1.8.dp.toPx()),
                        )
                    }
                },
        ) {
            if (verticalSideLayout) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    PixelAvatarMedallion(
                        avatarId = player.avatarId,
                        ringColor = ringColor,
                        size = if (compact) 24.dp else 28.dp,
                        isActive = isActiveTurn || isHighestBidder,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = strings.seatName(player.name),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (compact) 9.sp else 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isFrozen) {
                            Icon(
                                imageVector = Icons.Default.AcUnit,
                                contentDescription = if (strings.isPersian) "یخ‌زده" else "Frozen",
                                tint = ShelemPalette.FrozenIceAccent,
                                modifier = Modifier.size(9.dp),
                            )
                        }
                        if (player.disconnectedAtEpochMs != null) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = ShelemPalette.DoubleNegWarn,
                                modifier = Modifier.size(9.dp),
                            )
                        }
                    }
                    Text(
                        text = subline,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = sublineColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    PixelAvatarMedallion(
                        avatarId = player.avatarId,
                        ringColor = ringColor,
                        size = if (compact) 25.dp else 28.dp,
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
                                text = strings.seatName(player.name),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (compact) 9.5.sp else 10.sp,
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
                        Text(
                            text = subline,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = sublineColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
        val singletonCard = if (state.phase == ShelemPhase.PLAYING) {
            player.revealedSingletonCardId?.let { id ->
                player.hand.firstOrNull { it.id == id } ?: ShelemCard.fromId(id)
            }
        } else {
            null
        }
        if (singletonCard != null) {
            val cardShort = if (strings.isPersian) {
                "${singletonCard.displayRankFa}${singletonCard.suit?.symbol.orEmpty()}"
            } else {
                "${singletonCard.displayRankEn}${singletonCard.suit?.symbol.orEmpty()}"
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ShelemPalette.BidLeaderBg,
                border = BorderStroke(1.dp, ShelemPalette.BrassGlow),
                modifier = Modifier.testTag("shelem_singleton_badge_${player.seat}"),
            ) {
                Text(
                    text = "${strings.singletonReveal}: $cardShort",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = ShelemPalette.BidLeaderText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun ShelemViewerSouthAnchor(
    player: ShelemPlayer,
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    modifier: Modifier = Modifier,
    compactLabels: Boolean = false,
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
        horizontalArrangement = Arrangement.spacedBy(5.dp),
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
                        if (compactLabels) {
                            if (strings.isPersian) "★ حاکم" else "★ Declarer"
                        } else {
                            if (strings.isPersian) "★ شما حاکمید" else "★ You are Declarer"
                        }
                    } else {
                        if (compactLabels) {
                            if (strings.isPersian) "شریک" else "Partner"
                        } else {
                            if (strings.isPersian) "شما شریک هستید" else "You are Partner"
                        }
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compactLabels) 9.5.sp else 10.sp,
                        fontWeight = FontWeight.Black,
                    ),
                    color = if (isDeclarer) ShelemPalette.DeclarerCrownGold else ShelemPalette.PartnerEmerald,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = if (compactLabels) 7.dp else 9.dp, vertical = 2.dp),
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
        val viewerSingleton = if (state.phase == ShelemPhase.PLAYING) {
            player.revealedSingletonCardId?.let { id ->
                player.hand.firstOrNull { it.id == id } ?: ShelemCard.fromId(id)
            }
        } else {
            null
        }
        if (viewerSingleton != null) {
            val cardShort = if (strings.isPersian) {
                "${viewerSingleton.displayRankFa}${viewerSingleton.suit?.symbol.orEmpty()}"
            } else {
                "${viewerSingleton.displayRankEn}${viewerSingleton.suit?.symbol.orEmpty()}"
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ShelemPalette.BidLeaderBg,
                border = BorderStroke(1.dp, ShelemPalette.BrassGlow),
                modifier = Modifier.testTag("shelem_viewer_singleton_pill"),
            ) {
                Text(
                    text = "${strings.singletonReveal}: $cardShort",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                    color = ShelemPalette.BidLeaderText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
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
                    // Passing removes you from this auction for the rest of the round:
                    // even if the turn cursor somehow lands here, no bid controls appear.
                    val viewerPassed = bidding?.hasPassed(seat) == true
                    val canBidNow = canAct && !viewerPassed
                    val submitEnabled = ShelemBiddingRules.canSubmit(bidDraft, state.rules, bidding, seat, canBidNow)
                    val passEnabled = ShelemBiddingRules.passEnabled(bidding, seat, canBidNow)
                    if (!canBidNow) {
                        val activeName = state.playerAt(bidding?.currentSeat)?.name?.let(strings::seatName).orEmpty()
                        Text(
                            text = if (viewerPassed) {
                                if (strings.isPersian) "شما این حراج را پاس کردید" else "You passed this auction"
                            } else {
                                if (strings.isPersian) "در انتظار پیشنهاد $activeName…" else "Waiting for $activeName to bid…"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ShelemPalette.FiligreeGoldBright,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shelem_bid_passed_notice"),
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
                                modifier = Modifier.size(48.dp),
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
                                    .heightIn(min = 48.dp)
                                    .testTag("shelem_bid_confirm_btn"),
                            ) {
                                Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                val label = if (bidDraft.isSlam) {
                                    if (strings.isPersian) "سوپر شلم ${strings.digits(bidDraft.value)}" else "SUPER SHELEM ${bidDraft.value}"
                                } else {
                                    if (strings.isPersian) "پیشنهاد ${strings.digits(bidDraft.value)}" else "Bid ${bidDraft.value}"
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = if (bidDraft.isSlam) 12.sp else MaterialTheme.typography.labelLarge.fontSize,
                                    ),
                                    maxLines = 1,
                                )
                            }

                            // +5 stepper
                            Surface(
                                shape = CircleShape,
                                color = ShelemPalette.EmeraldFeltMid,
                                border = BorderStroke(1.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.65f)),
                                modifier = Modifier.size(48.dp),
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
                                    .heightIn(min = 48.dp)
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
                                    .heightIn(min = 48.dp)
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
                                    text = if (strings.isPersian) "سوپر شلم (${strings.digits(state.rules.slamBid)})" else "Super Shelem (${state.rules.slamBid})",
                                    color = ShelemPalette.LegalGlowGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                ShelemPhase.PARTNER_SELECTION -> {
                    val ps = state.partnerState
                    if (!canAct || ps == null) {
                        val declarerName = state.declarer?.name?.let(strings::seatName).orEmpty()
                        Text(
                            text = if (strings.isPersian) "$declarerName در حال انتخاب شریک ۵نفره…" else "$declarerName is choosing a 5-player partner…",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ShelemPalette.FiligreeGoldBright,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Text(
                            text = if (strings.isPersian) "شریک خود را انتخاب کنید یا تنها بازی کنید (سوپر شلم در حالت تنها هم منفی دوبرابر دارد):" else "Invite a partner or go Solo (Super Shelem still doubles below half):",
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
                                        // Who to partner with depends on how the auction went, so each
                                        // candidate shows their final bid (or Pass) right here.
                                        val lastBid = state.bidding?.latestBidForSeat(candidate.seat)
                                        val passedOnly = lastBid == null &&
                                            state.bidding?.hasPassed(candidate.seat) == true
                                        val bidLabel = when {
                                            lastBid != null -> if (strings.isPersian) {
                                                "پیشنهاد ${strings.digits(lastBid)}"
                                            } else {
                                                "Bid $lastBid"
                                            }
                                            passedOnly -> if (strings.isPersian) "پاس" else "Passed"
                                            else -> "—"
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(
                                                text = strings.seatName(candidate.name),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = IvoryCardSurface,
                                            )
                                            Text(
                                                text = bidLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                                                color = if (lastBid != null) {
                                                    ShelemPalette.FiligreeGoldBright
                                                } else {
                                                    IvoryCardSurface.copy(alpha = 0.6f)
                                                },
                                                maxLines = 1,
                                                modifier = Modifier.testTag("shelem_partner_bid_${candidate.seat}"),
                                            )
                                        }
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
                    val declarerName = state.declarer?.name?.let(strings::seatName).orEmpty()
                    if (!canAct) {
                        val candidateName = state.playerAt(state.partnerState?.pendingCandidateSeat)?.name?.let(strings::seatName).orEmpty()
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
                                    .heightIn(min = 48.dp)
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
                                    .heightIn(min = 48.dp)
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
                        val declarerName = state.declarer?.name?.let(strings::seatName).orEmpty()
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
                                if (state.widowPickedCardIds.isNotEmpty()) {
                                    Text(
                                        text = strings.widowPickedLegend,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = ShelemPalette.LegalGlowGold.copy(alpha = 0.9f),
                                    )
                                }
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
                                    .heightIn(min = 48.dp)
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
                    val isFiveSolo = state.rules.playerCount == ShelemPlayerCount.FIVE && state.solo
                    if (!isFiveSolo) {
                        // Explicit Hokm declaration is a five-player solo rule only.
                        Text(
                            text = strings.firstLeadDeclaresHokm,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ShelemPalette.FiligreeGoldBright,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (!canAct) {
                        val declarerName = state.declarer?.name?.let(strings::seatName).orEmpty()
                        Text(
                            text = if (strings.isPersian) "$declarerName در حال اعلام خال حکم…" else "$declarerName is declaring Hokm…",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ShelemPalette.FiligreeGoldBright,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        val hand = state.playerAt(seat)?.hand.orEmpty()
                        val hasStandardCards = hand.any { !it.isSpecial }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (strings.isPersian) {
                                    "خال حکم را اعلام کنید (کارت اول باید از همین خال باشد):"
                                } else {
                                    "Declare Hokm (your opening lead must be this suit):"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ShelemPalette.FiligreeGoldBright,
                            )
                            Text(
                                text = strings.soloTrumpHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryCardSurface.copy(alpha = 0.78f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ShelemSuit.entries.forEach { suit ->
                                val suitCount = hand.count { it.suit == suit && !it.isSpecial }
                                val selectable = !hasStandardCards || suitCount > 0
                                val suitColor = if (suit.isRed) ShelemPalette.SuitCrimsonBright else IvoryCardSurface
                                Surface(
                                    onClick = {
                                        if (selectable) {
                                            haptics.cardTap()
                                            onDeclareSoloTrump(suit)
                                        }
                                    },
                                    enabled = selectable,
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selectable) ShelemPalette.EmeraldFeltMid else ShelemPalette.SeatCardPassed,
                                    border = BorderStroke(
                                        width = if (selectable) 1.3.dp else 0.8.dp,
                                        color = if (selectable) ShelemPalette.FiligreeGold.copy(alpha = 0.78f) else ShelemPalette.HudPillBorder.copy(alpha = 0.3f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .graphicsLayer { alpha = if (selectable) 1f else 0.42f }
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
