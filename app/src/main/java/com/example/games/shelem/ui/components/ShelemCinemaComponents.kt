package com.example.games.shelem.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import androidx.compose.ui.graphics.drawscope.rotate as rotateDraw
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.ui.theme.ShelemCosmetics
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemMajlisColor
import com.example.games.shelem.ui.theme.ShelemMajlisMotion
import com.example.games.shelem.ui.theme.ShelemMajlisShape
import com.example.games.shelem.ui.theme.ShelemMajlisType
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/*
 * Shared Cinema Majlis / Illuminated Court components for the Shelem match.
 *
 * Motion vocabulary used by these components and by the match controller:
 *  - Flight  a card/block travels on a parabolic arc ([ShelemCinemaFlightMath]);
 *  - Stamp   scale 1.18 -> 1.0 with a 0.82 squash;
 *  - Gather  slot cards converge on the winner (gatherProgress in the slot);
 *  - Count   score counts with a 1.08 bump ([ShelemMajlisMotion.CountMs]);
 *  - Sweep   a brass light band crosses a parchment plaque;
 *  - Pulse   active cue lamp at 980ms ([ShelemMajlisMotion.PulseMs]);
 *  - Unfurl  hand cards rise into the fan.
 *
 * Animation state is UI-owned: these composables never mutate game state, and
 * the only infinite animation is the active-seat cue lamp / empty slot pulse
 * (one instance at a time). Every interactive control keeps a >= 44dp target.
 */

/** Paired EN/FA microcopy: EN 8sp sans, 3dp brass diamond, FA 9.5sp Changa RTL. */
@Composable
fun ShelemCinemaBilingual(
    en: String,
    fa: String,
    modifier: Modifier = Modifier,
    enColor: Color = ShelemMajlisColor.BoneDim,
    faColor: Color = ShelemMajlisColor.Bone,
    enSize: TextUnit = 8.sp,
    faSize: TextUnit = 9.5.sp,
    uppercaseEn: Boolean = true,
    diamondPadding: Dp = 3.dp,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (uppercaseEn) en.uppercase() else en,
            modifier = Modifier.weight(1f, fill = false),
            color = enColor,
            style = ShelemMajlisType.captionEn(enColor, enSize),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        ShelemCinemaDiamond(
            color = ShelemMajlisColor.Brass,
            modifier = Modifier.padding(horizontal = diamondPadding),
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = fa,
                modifier = Modifier.weight(1f, fill = false),
                color = faColor,
                style = ShelemMajlisType.captionFa(faColor, faSize),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A small brass diamond, the system's separator. */
@Composable
fun ShelemCinemaDiamond(
    color: Color = ShelemMajlisColor.Brass,
    size: Dp = 3.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.size(size)) {
        val path = Path().apply {
            moveTo(this@Canvas.size.width / 2f, 0f)
            lineTo(this@Canvas.size.width, this@Canvas.size.height / 2f)
            lineTo(this@Canvas.size.width / 2f, this@Canvas.size.height)
            lineTo(0f, this@Canvas.size.height / 2f)
            close()
        }
        drawPath(path, color)
    }
}

/** Cue lamp: dim when idle, 980ms pulse when active. */
@Composable
fun ShelemCinemaLamp(
    active: Boolean,
    modifier: Modifier = Modifier,
    color: Color = ShelemMajlisColor.CueOrange,
    size: Dp = 6.dp,
) {
    if (active) {
        val transition = rememberInfiniteTransition(label = "shelem-cue-lamp")
        val pulse by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(ShelemMajlisMotion.PulseMs / 2, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "shelem-cue-lamp-value",
        )
        Canvas(modifier.size(size * 2.6f)) {
            val radius = size.toPx() / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(color.copy(alpha = 0.16f * pulse), radius = radius * 2.2f, center = center)
            drawCircle(color.copy(alpha = 0.30f * pulse), radius = radius * 1.6f, center = center)
            drawCircle(color.copy(alpha = 0.55f + 0.45f * pulse), radius = radius, center = center)
            drawCircle(
                color = ShelemMajlisColor.ParchmentHi.copy(alpha = 0.5f),
                radius = radius * 0.36f,
                center = center,
            )
        }
    } else {
        Canvas(modifier.size(size * 2.6f)) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(
                color = color.copy(alpha = 0.22f),
                radius = size.toPx() / 2f,
                center = center,
            )
        }
    }
}

/**
 * Parchment manuscript leaf. Information always sits on this surface:
 * outer 1dp BrassDeep at 55%, inner 0.8dp Ink at 22% inset 4dp, a 2dp stitched
 * top rule and optional 5%-inset corner arabesques. Never a drop shadow.
 */
@Composable
fun ShelemCinemaManuscriptPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 4.dp,
    contentPadding: Dp = 10.dp,
    showCornerArabesques: Boolean = true,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        ShelemMajlisColor.ParchmentHi,
                        ShelemMajlisColor.Parchment,
                        ShelemMajlisColor.ParchmentLo,
                    ),
                ),
            )
            .border(1.dp, ShelemMajlisColor.BrassRule, shape),
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawManuscriptRules(cornerRadius.toPx())
            if (showCornerArabesques) drawCornerArabesques()
        }
        Box(Modifier.padding(contentPadding)) {
            content()
        }
    }
}

/** A brass hairline with an optional central diamond. */
@Composable
fun ShelemCinemaHairline(
    modifier: Modifier = Modifier,
    color: Color = ShelemMajlisColor.Hairline,
    diamond: Boolean = false,
) {
    Box(modifier.fillMaxWidth().height(1.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawLine(
                color = color,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 1.dp.toPx(),
            )
        }
        if (diamond) ShelemCinemaDiamond(size = 4.dp)
    }
}

// ---------------------------------------------------------------------------
// Score duel bar
// ---------------------------------------------------------------------------

/** One side of the score duel: label, names, folio score and member scores. */
@androidx.compose.runtime.Immutable
data class ShelemCinemaScoreSide(
    val labelEn: String,
    val labelFa: String,
    val names: String,
    val score: Int,
    val memberScores: List<String> = emptyList(),
    val badgeEn: String? = null,
    val badgeFa: String? = null,
)

/** Which zone the penalty band points at. */
enum class ShelemCinemaPenalty { NONE, SIMPLE, DOUBLE }

/** Rule that arms the double zone; exposed for the caption, never re-derived here. */
enum class ShelemCinemaArmedRule { NONE, DEFENDERS_AT_OR_ABOVE, DECLARER_BELOW }

/**
 * Penalty zone description produced by the pure score model. The component
 * only draws it: [simple] and [double] are already engine-accurate totals
 * (including the slam base doubling), [scaleMax] the widest zone.
 */
@androidx.compose.runtime.Immutable
data class ShelemCinemaPenaltyBand(
    val simple: Int,
    val double: Int,
    val applied: ShelemCinemaPenalty,
    val doubleEnabled: Boolean,
    val armedRule: ShelemCinemaArmedRule,
    val thresholdLabel: String = "",
) {
    val scaleMax: Int get() = if (doubleEnabled) maxOf(simple, double) else simple
}

/**
 * Two-sided score duel bar. Halves never swap positions; the badge moves.
 *
 * @param left fixed left side (4p team 0 / 3p-5p declaring side).
 * @param right fixed right side.
 * @param facts mono facts line under the score row.
 * @param target match target for the 2dp progress track; <= 0 hides it.
 * @param viewerSide 0/1 adds the 3dp brass edge marker, null for spectators.
 * @param declaringSide 0/1 colors the badge crimson on that half.
 * @param penalty optional penalty band drawn under the declaring half.
 * @param height 72dp for 4p (no member scores); 94dp for 3p/5p.
 */
@Composable
fun ShelemCinemaScoreDuel(
    left: ShelemCinemaScoreSide,
    right: ShelemCinemaScoreSide,
    modifier: Modifier = Modifier,
    facts: String = "",
    target: Int = 0,
    viewerSide: Int? = null,
    declaringSide: Int? = null,
    penalty: ShelemCinemaPenaltyBand? = null,
    height: Dp = 72.dp,
    isPersian: Boolean = false,
    formatScore: (Int) -> String = { it.toString() },
    penaltyFormatAmount: (Int) -> String = { it.toString() },
    penaltyNoDoubleLabel: String = "NO DOUBLE",
    penaltyDescription: String? = null,
    accessibilityDescription: String? = null,
) {
    val band = penalty?.takeIf { it.scaleMax > 0 }
    val description = accessibilityDescription ?: buildString {
        append("${left.labelEn} ${formatScore(left.score)}, ")
        append("${right.labelEn} ${formatScore(right.score)}")
        if (target > 0) append(", target ${formatScore(target)}")
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .background(
                Brush.verticalGradient(
                    listOf(
                        ShelemMajlisColor.Lacquer,
                        ShelemMajlisColor.Tobacco,
                        ShelemMajlisColor.Lacquer,
                    ),
                ),
            ),
    ) {
        Row(Modifier.weight(1f).fillMaxWidth()) {
            ScoreHalf(
                side = left,
                mirrored = false,
                ownerSide = 0,
                target = target,
                declaringSide = declaringSide,
                isPersian = isPersian,
                showMarker = viewerSide == 0,
                formatScore = formatScore,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            ScoreGutter()
            ScoreHalf(
                side = right,
                mirrored = true,
                ownerSide = 1,
                target = target,
                declaringSide = declaringSide,
                isPersian = isPersian,
                showMarker = viewerSide == 1,
                formatScore = formatScore,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        if (facts.isNotEmpty()) {
            Text(
                text = facts,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 1.dp),
                color = ShelemMajlisColor.BoneDim,
                style = ShelemMajlisType.leader(ShelemMajlisColor.BoneDim, 7.sp, 0.16.em),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (band != null) {
            Row(Modifier.fillMaxWidth()) {
                if (declaringSide == 1) {
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.width(12.dp))
                }
                ShelemCinemaPenaltyScale(
                    band = band,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .height(15.dp),
                    onParchment = false,
                    compact = true,
                    formatAmount = penaltyFormatAmount,
                    noDoubleLabel = penaltyNoDoubleLabel,
                    accessibilityDescription = penaltyDescription,
                )
                if (declaringSide == 0) {
                    Spacer(Modifier.width(12.dp))
                    Spacer(Modifier.weight(1f))
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(ShelemMajlisColor.Brass.copy(alpha = 0.35f)),
        )
    }
}

@Composable
private fun ScoreHalf(
    side: ShelemCinemaScoreSide,
    mirrored: Boolean,
    ownerSide: Int,
    target: Int,
    declaringSide: Int?,
    isPersian: Boolean,
    showMarker: Boolean,
    formatScore: (Int) -> String,
    modifier: Modifier = Modifier,
) {
    val shown by animateIntAsState(
        targetValue = side.score,
        animationSpec = tween(ShelemMajlisMotion.CountMs),
        label = "shelem-score-count",
    )
    // Count bump + brass sweep, seeded at rest so the first composition is calm.
    val pulse = remember { Animatable(1f) }
    var lastScore by remember { mutableStateOf(side.score) }
    LaunchedEffect(side.score) {
        if (side.score != lastScore) {
            lastScore = side.score
            pulse.snapTo(0f)
            pulse.animateTo(1f, tween(ShelemMajlisMotion.SweepMs))
        }
    }
    val pulseValue = pulse.value
    val bump = if (pulseValue < 0.5f) {
        max(0f, sin(PI * 2f * pulseValue).toFloat())
    } else {
        0f
    }
    val progress = if (target > 0) {
        side.score.coerceIn(0, target).toFloat() / target.toFloat()
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(ShelemMajlisMotion.CountMs),
        label = "shelem-score-progress",
    )
    val badgeColor = when {
        declaringSide == null -> ShelemMajlisColor.BrassDeep
        declaringSide == ownerSide -> ShelemMajlisColor.Crimson
        else -> ShelemMajlisColor.Lapis
    }
    Box(modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (mirrored) 6.dp else 8.dp,
                    end = if (mirrored) 8.dp else 6.dp,
                    top = 3.dp,
                    bottom = 2.dp,
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (mirrored) {
                    FolioScore(
                        score = formatScore(shown),
                        isPersian = isPersian,
                        scale = 1f + 0.08f * bump,
                        sweep = pulseValue,
                        modifier = Modifier.padding(end = 7.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    ShelemCinemaBilingual(
                        en = side.labelEn,
                        fa = side.labelFa,
                        enColor = ShelemMajlisColor.BrassHi,
                        faColor = ShelemMajlisColor.BrassHi,
                        enSize = 7.sp,
                        faSize = 8.sp,
                    )
                    Text(
                        text = side.names,
                        color = ShelemMajlisColor.Bone,
                        fontFamily = ShelemMajlisType.body(isPersian),
                        fontSize = 8.sp,
                        lineHeight = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (side.memberScores.isNotEmpty()) {
                        Text(
                            text = side.memberScores.joinToString(" · "),
                            color = ShelemMajlisColor.BoneDim,
                            fontFamily = ShelemMajlisType.Mono,
                            fontSize = 7.sp,
                            lineHeight = 9.sp,
                            letterSpacing = 0.02.em,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (side.badgeEn != null) {
                        BadgePill(
                            en = side.badgeEn,
                            fa = side.badgeFa.orEmpty(),
                            color = badgeColor,
                        )
                    }
                }
                if (!mirrored) {
                    FolioScore(
                        score = formatScore(shown),
                        isPersian = isPersian,
                        scale = 1f + 0.08f * bump,
                        sweep = pulseValue,
                        modifier = Modifier.padding(start = 7.dp),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (target > 0) {
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                ) {
                    val trackHeight = 2.dp.toPx()
                    val top = (size.height - trackHeight) / 2f
                    drawRoundRect(
                        color = ShelemMajlisColor.Brass.copy(alpha = 0.18f),
                        topLeft = Offset(0f, top),
                        size = Size(size.width, trackHeight),
                        cornerRadius = CornerRadius(trackHeight / 2f),
                    )
                    val fillWidth = size.width * animatedProgress.coerceIn(0f, 1f)
                    if (fillWidth > 0f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    ShelemMajlisColor.BrassDeep,
                                    ShelemMajlisColor.BrassHi,
                                ),
                            ),
                            topLeft = Offset(0f, top),
                            size = Size(fillWidth, trackHeight),
                            cornerRadius = CornerRadius(trackHeight / 2f),
                        )
                        val markerRadius = 2.dp.toPx()
                        drawPath(
                            Path().apply {
                                moveTo(fillWidth, top + trackHeight / 2f - markerRadius)
                                lineTo(fillWidth + markerRadius, top + trackHeight / 2f)
                                lineTo(fillWidth, top + trackHeight / 2f + markerRadius)
                                lineTo(fillWidth - markerRadius, top + trackHeight / 2f)
                                close()
                            },
                            ShelemMajlisColor.BrassHi,
                        )
                    }
                }
            }
        }
        if (showMarker) {
            Box(
                Modifier
                    .align(if (mirrored) Alignment.CenterEnd else Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(3.dp)
                    .background(ShelemMajlisColor.BrassHi),
            )
        }
    }
}

@Composable
private fun BadgePill(en: String, fa: String, color: Color) {
    Row(
        modifier = Modifier
            .padding(top = 2.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(color.copy(alpha = 0.92f))
            .padding(horizontal = 4.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = en.uppercase(),
            color = ShelemMajlisColor.ParchmentHi,
            style = ShelemMajlisType.leader(
                ShelemMajlisColor.ParchmentHi,
                size = 6.sp,
                tracking = 0.12.em,
                weight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
        Text(
            text = " · $fa",
            color = ShelemMajlisColor.ParchmentHi.copy(alpha = 0.85f),
            fontFamily = ShelemMajlisType.display(true),
            fontSize = 7.sp,
            lineHeight = 8.sp,
            maxLines = 1,
        )
    }
}

/** 46x28dp parchment folio plaque carrying the 22sp score figure. */
@Composable
private fun FolioScore(
    score: String,
    isPersian: Boolean,
    scale: Float,
    sweep: Float,
    modifier: Modifier = Modifier,
) {
    val fontSize = if (score.length > 3) 17.sp else 22.sp
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .size(width = 46.dp, height = 28.dp)
            .clip(ShelemMajlisShape.Folio)
            .background(
                Brush.linearGradient(
                    listOf(
                        ShelemMajlisColor.ParchmentHi,
                        ShelemMajlisColor.Parchment,
                        ShelemMajlisColor.ParchmentLo,
                    ),
                ),
            )
            .border(0.8.dp, ShelemMajlisColor.BrassRule, ShelemMajlisShape.Folio),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val inset = 3.dp.toPx()
            drawRect(
                color = ShelemMajlisColor.BrassDeep.copy(alpha = 0.55f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                style = Stroke(0.7.dp.toPx()),
            )
            drawLine(
                color = ShelemMajlisColor.BrassDeep.copy(alpha = 0.35f),
                start = Offset(inset, size.height * 0.18f),
                end = Offset(size.width - inset, size.height * 0.18f),
                strokeWidth = 1.5.dp.toPx(),
            )
            // Brass Sweep across the leaf; at rest the band sits off the leaf.
            if (sweep < 1f) {
                val bandWidth = size.width * 0.22f
                val bandCenter = size.width * (-0.4f + 1.8f * sweep)
                rotateDraw(14f, pivot = Offset(size.width / 2f, size.height / 2f)) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                ShelemMajlisColor.BrassHi.copy(alpha = 0.30f),
                                Color.Transparent,
                            ),
                            startX = bandCenter - bandWidth,
                            endX = bandCenter + bandWidth,
                        ),
                        topLeft = Offset(bandCenter - bandWidth, -size.height),
                        size = Size(bandWidth * 2f, size.height * 3f),
                    )
                }
            }
        }
        Text(
            text = score,
            color = ShelemMajlisColor.Ink,
            style = if (isPersian) {
                ShelemMajlisType.faFigure(ShelemMajlisColor.Ink, fontSize * 0.86f)
            } else {
                ShelemMajlisType.scoreFigure(ShelemMajlisColor.Ink, fontSize)
            },
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** 12dp brass double-rule gutter; the halves never touch. */
@Composable
private fun ScoreGutter() {
    Box(
        Modifier
            .width(12.dp)
            .fillMaxHeight(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val x = size.width / 2f
            drawLine(
                color = ShelemMajlisColor.Brass.copy(alpha = 0.55f),
                start = Offset(x - 2.dp.toPx(), size.height * 0.06f),
                end = Offset(x - 2.dp.toPx(), size.height * 0.94f),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = ShelemMajlisColor.Brass.copy(alpha = 0.28f),
                start = Offset(x + 2.dp.toPx(), size.height * 0.06f),
                end = Offset(x + 2.dp.toPx(), size.height * 0.94f),
                strokeWidth = 1.dp.toPx(),
            )
            drawPath(
                Path().apply {
                    val r = 2.5.dp.toPx()
                    moveTo(x, size.height / 2f - r)
                    lineTo(x + r, size.height / 2f)
                    lineTo(x, size.height / 2f + r)
                    lineTo(x - r, size.height / 2f)
                    close()
                },
                ShelemMajlisColor.BrassHi,
            )
        }
    }
}

/** One row of the individual standings strip (3p/5p only). */
@androidx.compose.runtime.Immutable
data class ShelemCinemaStanding(
    val name: String,
    val score: Int,
    val isDeclarer: Boolean = false,
    val isViewer: Boolean = false,
)

/**
 * 18dp individual standings strip: every seat sorted by score, rank 1-based,
 * one equal-width chip per seat. Leader gets a crown, the declarer a 2dp
 * crimson bar, the viewer a 1dp brass outline. 4p omits this strip because the
 * two team scores are the standing.
 */
@Composable
fun ShelemCinemaStandingsStrip(
    standings: List<ShelemCinemaStanding>,
    modifier: Modifier = Modifier,
    isPersian: Boolean = false,
    formatScore: (Int) -> String = { it.toString() },
) {
    if (standings.isEmpty()) return
    val sorted = remember(standings) { standings.sortedByDescending { it.score } }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(18.dp)
            .background(ShelemMajlisColor.Lacquer),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        sorted.forEachIndexed { index, standing ->
            val rank = index + 1
            val chipShape = RoundedCornerShape(2.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(chipShape)
                    .background(
                        if (standing.isViewer) {
                            ShelemMajlisColor.Brass.copy(alpha = 0.12f)
                        } else {
                            Color.Transparent
                        },
                    )
                    .then(
                        if (standing.isViewer) {
                            Modifier.border(1.dp, ShelemMajlisColor.BrassHi.copy(alpha = 0.75f), chipShape)
                        } else {
                            Modifier
                        },
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (standing.isDeclarer) {
                    Box(
                        Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(ShelemMajlisColor.Crimson),
                    )
                }
                Box(
                    modifier = Modifier
                        .width(13.dp)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (rank == 1) {
                        StandingsCrown()
                    } else {
                        Text(
                            text = rank.toString(),
                            color = ShelemMajlisColor.BoneDim,
                            style = ShelemMajlisType.leader(ShelemMajlisColor.BoneDim, 6.5.sp, 0.sp),
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    text = standing.name,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp),
                    color = ShelemMajlisColor.Bone,
                    fontFamily = ShelemMajlisType.body(isPersian),
                    fontSize = 7.sp,
                    lineHeight = 8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatScore(standing.score),
                    modifier = Modifier.padding(end = 3.dp),
                    color = ShelemMajlisColor.BrassHi,
                    style = if (isPersian) {
                        ShelemMajlisType.faFigure(ShelemMajlisColor.BrassHi, 9.sp)
                    } else {
                        ShelemMajlisType.scoreFigure(ShelemMajlisColor.BrassHi, 9.sp)
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun StandingsCrown() {
    Canvas(Modifier.size(width = 9.dp, height = 7.dp)) {
        val crown = Path().apply {
            moveTo(0f, size.height)
            lineTo(size.width * 0.12f, size.height * 0.25f)
            lineTo(size.width * 0.36f, size.height * 0.62f)
            lineTo(size.width * 0.5f, 0f)
            lineTo(size.width * 0.64f, size.height * 0.62f)
            lineTo(size.width * 0.88f, size.height * 0.25f)
            lineTo(size.width, size.height)
            close()
        }
        drawPath(crown, ShelemMajlisColor.BrassHi)
    }
}

/**
 * Penalty-zone scale: simple zone, optional double zone, animated marker.
 * The marker springs between zones; labels are numbers and abbreviations only.
 */
@Composable
fun ShelemCinemaPenaltyScale(
    band: ShelemCinemaPenaltyBand,
    modifier: Modifier = Modifier,
    onParchment: Boolean = false,
    compact: Boolean = false,
    formatAmount: (Int) -> String = { it.toString() },
    noDoubleLabel: String = "NO DOUBLE",
    accessibilityDescription: String? = null,
) {
    val labelColor = if (onParchment) ShelemMajlisColor.InkSoft else ShelemMajlisColor.BoneDim
    val baseColor = if (onParchment) {
        ShelemMajlisColor.Ink.copy(alpha = 0.14f)
    } else {
        ShelemMajlisColor.Parchment.copy(alpha = 0.14f)
    }
    val target = when (band.applied) {
        ShelemCinemaPenalty.NONE -> 0f
        ShelemCinemaPenalty.SIMPLE -> if (band.doubleEnabled) 0.5f else 1f
        ShelemCinemaPenalty.DOUBLE -> 1f
    }
    val marker by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 300f),
        label = "shelem-penalty-marker",
    )
    val markerColor = when (band.applied) {
        ShelemCinemaPenalty.DOUBLE -> ShelemMajlisColor.Crimson
        ShelemCinemaPenalty.SIMPLE -> ShelemMajlisColor.Brass
        ShelemCinemaPenalty.NONE -> labelColor.copy(alpha = 0.6f)
    }
    val description = accessibilityDescription ?: buildString {
        append("Simple penalty ${formatAmount(band.simple)}")
        if (band.doubleEnabled) append(", double penalty ${formatAmount(band.double)}")
        if (band.armedRule != ShelemCinemaArmedRule.NONE) {
            append(", ")
            append(
                when (band.armedRule) {
                    ShelemCinemaArmedRule.DEFENDERS_AT_OR_ABOVE -> "defenders at or above threshold"
                    ShelemCinemaArmedRule.DECLARER_BELOW -> "declarer below threshold"
                    ShelemCinemaArmedRule.NONE -> ""
                },
            )
        }
    }
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = description
        },
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(if (compact) 6.dp else 7.dp),
        ) {
            val trackHeight = 4.dp.toPx()
            val top = (size.height - trackHeight) / 2f
            val radius = CornerRadius(trackHeight / 2f)
            drawRoundRect(
                color = baseColor,
                topLeft = Offset(0f, top),
                size = Size(size.width, trackHeight),
                cornerRadius = radius,
            )
            if (band.doubleEnabled) {
                drawRect(
                    color = ShelemMajlisColor.Brass.copy(alpha = 0.30f),
                    topLeft = Offset(1.dp.toPx(), top),
                    size = Size(size.width / 2f - 1.dp.toPx(), trackHeight),
                )
                drawRect(
                    color = ShelemMajlisColor.Crimson.copy(alpha = 0.30f),
                    topLeft = Offset(size.width / 2f, top),
                    size = Size(size.width / 2f - 1.dp.toPx(), trackHeight),
                )
                drawLine(
                    color = labelColor.copy(alpha = 0.45f),
                    start = Offset(size.width / 2f, top - 1.dp.toPx()),
                    end = Offset(size.width / 2f, top + trackHeight + 1.dp.toPx()),
                    strokeWidth = 0.8.dp.toPx(),
                )
            } else {
                drawRect(
                    color = ShelemMajlisColor.Brass.copy(alpha = 0.30f),
                    topLeft = Offset(1.dp.toPx(), top),
                    size = Size(size.width - 2.dp.toPx(), trackHeight),
                )
            }
            // Marker needle.
            val x = size.width * marker.coerceIn(0f, 1f)
            drawLine(
                color = markerColor,
                start = Offset(x, top - 1.5.dp.toPx()),
                end = Offset(x, top + trackHeight + 1.5.dp.toPx()),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
            val head = 2.8.dp.toPx()
            drawPath(
                Path().apply {
                    moveTo(x, top - head)
                    lineTo(x + head, top - head * 1.8f)
                    lineTo(x, top - head * 2.6f)
                    lineTo(x - head, top - head * 1.8f)
                    close()
                },
                markerColor,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "−${formatAmount(band.simple)}",
                color = labelColor,
                style = ShelemMajlisType.leader(labelColor, 6.5.sp, 0.08.em),
                maxLines = 1,
            )
            if (band.thresholdLabel.isNotEmpty()) {
                Text(
                    text = band.thresholdLabel,
                    color = labelColor.copy(alpha = 0.8f),
                    style = ShelemMajlisType.leader(
                        labelColor.copy(alpha = 0.8f),
                        6.sp,
                        0.06.em,
                    ),
                    maxLines = 1,
                )
            }
            Text(
                text = if (band.doubleEnabled) {
                    "−${formatAmount(band.double)}"
                } else {
                    noDoubleLabel.uppercase()
                },
                color = labelColor,
                style = ShelemMajlisType.leader(labelColor, 6.5.sp, 0.08.em),
                maxLines = 1,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Bid controls
// ---------------------------------------------------------------------------

/**
 * Minus / value / plus bid stepper. Minus and plus edit a local draft index
 * only; the caller dispatches on its separate confirm button.
 *
 * @param value already formatted for the active language.
 * @param minusEnabled false at the draft floor.
 * @param plusEnabled false at the draft ceiling.
 * @param valueDescription announced as "Bid 135, minimum 135, maximum 215".
 */
@Composable
fun ShelemCinemaBidStepper(
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    minusEnabled: Boolean,
    plusEnabled: Boolean,
    modifier: Modifier = Modifier,
    valueDescription: String? = null,
    minusDescription: String = "Decrease bid by 5",
    plusDescription: String = "Increase bid by 5",
    valueSize: TextUnit = 25.sp,
    isPersian: Boolean = false,
) {
    val haptics = rememberBoardHaptics()
    val density = LocalDensity.current
    // The value cell is fixed at 44dp. Playfair's digits are wide (about
    // 1.68em for "200"), so the requested 31sp would measure ~52dp and clip.
    // Cap the rendered size by digit count and compensate for the user font
    // scale; the cell and every 44dp target stay exactly as specified.
    val digitCount = value.count { it.isDigit() }
    val maxRenderedSp = when {
        digitCount >= 3 -> 23f
        digitCount == 2 -> 30f
        else -> 34f
    }
    val fittedValueSize =
        (minOf(valueSize.value, maxRenderedSp) / density.fontScale.coerceAtLeast(1f)).sp
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        StepButton(
            increase = false,
            enabled = minusEnabled,
            description = minusDescription,
            onStep = {
                haptics.sliderTick()
                onMinus()
            },
        )
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 44.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(ShelemMajlisColor.ParchmentHi)
                .border(1.dp, ShelemMajlisColor.BrassDeep.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
                .semantics(mergeDescendants = true) {
                    if (valueDescription != null) contentDescription = valueDescription
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = value,
                color = ShelemMajlisColor.Ink,
                style = if (isPersian) {
                    ShelemMajlisType.faFigure(ShelemMajlisColor.Ink, fittedValueSize * 0.86f)
                } else {
                    ShelemMajlisType.scoreFigure(ShelemMajlisColor.Ink, fittedValueSize)
                },
                maxLines = 1,
                softWrap = false,
            )
        }
        StepButton(
            increase = true,
            enabled = plusEnabled,
            description = plusDescription,
            onStep = {
                haptics.sliderTick()
                onPlus()
            },
        )
    }
}

@Composable
private fun StepButton(
    increase: Boolean,
    enabled: Boolean,
    description: String,
    onStep: () -> Unit,
) {
    val ink = if (enabled) ShelemMajlisColor.Ink else ShelemMajlisColor.Ink.copy(alpha = 0.3f)
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 44.dp)
            .alpha(if (enabled) 1f else 0.55f)
            .clip(RoundedCornerShape(3.dp))
            .background(ShelemMajlisColor.ParchmentHi.copy(alpha = 0.55f))
            .border(
                width = 1.dp,
                color = if (enabled) {
                    ShelemMajlisColor.BrassDeep.copy(alpha = 0.6f)
                } else {
                    ShelemMajlisColor.BrassDeep.copy(alpha = 0.3f)
                },
                shape = RoundedCornerShape(3.dp),
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onStep)
            .semantics {
                contentDescription = description
                role = Role.Button
                if (!enabled) disabled()
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(16.dp)) {
            val stroke = 1.7.dp.toPx()
            drawLine(
                color = ink,
                start = Offset(1.dp.toPx(), size.height / 2f),
                end = Offset(size.width - 1.dp.toPx(), size.height / 2f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            if (increase) {
                drawLine(
                    color = ink,
                    start = Offset(size.width / 2f, 1.dp.toPx()),
                    end = Offset(size.width / 2f, size.height - 1.dp.toPx()),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

/** 104x44 brass confirm: the only bid dispatch target. */
@Composable
fun ShelemCinemaConfirmBidButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 104.dp,
    description: String? = null,
    isPersian: Boolean = false,
) {
    val haptics = rememberBoardHaptics()
    Box(
        modifier = modifier
            .width(width)
            .height(44.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(RoundedCornerShape(3.dp))
            .background(
                Brush.verticalGradient(
                    listOf(ShelemMajlisColor.BrassHi, ShelemMajlisColor.Brass),
                ),
            )
            .border(
                1.dp,
                if (enabled) ShelemMajlisColor.BrassDeep else ShelemMajlisColor.Ink.copy(alpha = 0.3f),
                RoundedCornerShape(3.dp),
            )
            .clickable(enabled = enabled, role = Role.Button) {
                haptics.milestoneConfirm()
                onClick()
            }
            .semantics {
                role = Role.Button
                if (description != null) contentDescription = description
                if (!enabled) disabled()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = ShelemMajlisColor.Ink,
            fontFamily = ShelemMajlisType.body(isPersian),
            fontSize = if (isPersian) 13.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = if (isPersian) 0.sp else 0.08.em,
            maxLines = 1,
        )
    }
}

/** Outlined secondary action (pass, solo, bury): 44dp target. */
@Composable
fun ShelemCinemaGhostButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    description: String? = null,
    isPersian: Boolean = false,
) {
    val haptics = rememberBoardHaptics()
    val shape = RoundedCornerShape(3.dp)
    val ink = if (enabled) ShelemMajlisColor.Ink else ShelemMajlisColor.Ink.copy(alpha = 0.32f)
    Box(
        modifier = modifier
            .then(if (width != null) Modifier.width(width) else Modifier)
            .height(44.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .clip(shape)
            .border(
                width = 1.dp,
                color = if (enabled) {
                    ShelemMajlisColor.BrassDeep.copy(alpha = 0.7f)
                } else {
                    ShelemMajlisColor.BrassDeep.copy(alpha = 0.3f)
                },
                shape = shape,
            )
            .clickable(enabled = enabled, role = Role.Button) {
                haptics.cardTap()
                onClick()
            }
            .semantics {
                role = Role.Button
                if (description != null) contentDescription = description
                if (!enabled) disabled()
            }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = ink,
            fontFamily = if (isPersian) {
                ShelemMajlisType.body(true)
            } else {
                ShelemMajlisType.Mono
            },
            fontSize = if (isPersian) 10.sp else 9.sp,
            letterSpacing = if (isPersian) 0.sp else 0.14.em,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------
// Seat plaque and trick slot
// ---------------------------------------------------------------------------

/** One register cell of the seat plaque (cards / points / tricks). */
@androidx.compose.runtime.Immutable
data class ShelemCinemaSeatStat(
    val value: String,
    val labelEn: String,
    val labelFa: String,
)

/**
 * Arch-top parchment seat plaque.
 *
 * @param roleEn/roleFa the seat role in both languages (never stacked unellipsized).
 * @param tagEn/tagFa optional 6sp tag above the name ("DECLARER"/"PARTNER").
 * @param stats up to three register cells with 10sp values and 6sp labels.
 * @param bid value shown in the bottom chip; ignored when 0 and not passed.
 * @param isPassed desaturates the plaque to 70%.
 * @param compact 22dp avatar, 11sp name, tighter register (side plaques).
 */
@Composable
fun ShelemCinemaSeatFrame(
    name: String,
    roleEn: String,
    roleFa: String,
    avatarId: Int,
    stats: List<ShelemCinemaSeatStat>,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    isBot: Boolean = false,
    compact: Boolean = false,
    isDeclarer: Boolean = false,
    isPartner: Boolean = false,
    isPassed: Boolean = false,
    bid: Int = 0,
    bidText: String? = null,
    tagEn: String? = null,
    tagFa: String? = null,
    isPersian: Boolean = false,
) {
    val arch = ShelemMajlisShape.arch()
    val shapeRadius = 46f
    // A compact plaque that shows the full-width role tag replaces the
    // truncated role line, but the tag sits above the avatar row; trim the
    // fixed padding and register gaps so the register and bid chip still fit
    // the 82-94dp compact arch (including font scale 1.3).
    val compactWithTag = compact && tagEn != null
    // The tag row sits inside the narrow top of the arch. Keep its physical
    // size fixed while the rest of the plaque follows the user font scale, so
    // a 1.3x font does not push the bilingual tag into the arch shoulders or
    // off the 103-111dp compact plaque.
    val tagFontScale = if (compact) {
        LocalDensity.current.fontScale.coerceAtLeast(1f)
    } else {
        1f
    }
    val pulseAlpha = if (isActive) {
        val transition = rememberInfiniteTransition(label = "shelem-seat-breath")
        val value by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(ShelemMajlisMotion.PulseMs, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "shelem-seat-breath-value",
        )
        value
    } else {
        0f
    }
    Box(
        modifier = modifier
            .alpha(if (isPassed) 0.7f else 1f)
            .clip(arch)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ShelemMajlisColor.ParchmentHi,
                        ShelemMajlisColor.Parchment,
                        ShelemMajlisColor.ParchmentLo,
                    ),
                ),
            )
            .border(
                width = if (isActive) 1.4.dp else 1.dp,
                color = if (isActive) {
                    ShelemMajlisColor.BrassHi.copy(alpha = 0.55f + 0.45f * pulseAlpha)
                } else {
                    ShelemMajlisColor.BrassDeep.copy(alpha = 0.55f)
                },
                shape = arch,
            ),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            // Radial top highlight.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(w / 2f, h * 0.05f),
                    radius = w * 0.7f,
                ),
                radius = w * 0.7f,
                center = Offset(w / 2f, h * 0.05f),
            )
            // Faint arabesque lattice.
            val lattice = ShelemMajlisColor.Ink.copy(alpha = 0.05f)
            var x = w * 0.1f
            while (x < w) {
                drawLine(
                    color = lattice,
                    start = Offset(x, h * 0.18f),
                    end = Offset(x + w * 0.3f, h),
                    strokeWidth = 0.7.dp.toPx(),
                )
                drawLine(
                    color = lattice,
                    start = Offset(x + w * 0.3f, h * 0.18f),
                    end = Offset(x, h),
                    strokeWidth = 0.7.dp.toPx(),
                )
                x += w * 0.3f
            }
            // Inner ink arch rule, 4dp inset.
            val inset = 4.dp.toPx()
            val shoulder = minOf(w, h) * shapeRadius / 100f
            val inner = Path().apply {
                moveTo(inset, h - inset)
                lineTo(inset, inset + shoulder)
                arcTo(
                    rect = Rect(inset, inset, w - inset, inset + shoulder * 2f),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false,
                )
                lineTo(w - inset, h - inset)
                close()
            }
            drawPath(
                inner,
                ShelemMajlisColor.InkRule,
                style = Stroke(0.8.dp.toPx()),
            )
        }
        // 4dp brass diamond pin at top center.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 2.dp)
                .size(7.dp),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val path = Path().apply {
                    moveTo(size.width / 2f, 0f)
                    lineTo(size.width, size.height / 2f)
                    lineTo(size.width / 2f, size.height)
                    lineTo(0f, size.height / 2f)
                    close()
                }
                drawPath(path, ShelemMajlisColor.BrassDeep)
                drawPath(path, ShelemMajlisColor.BrassHi, style = Stroke(0.5.dp.toPx()))
            }
        }
        if (isActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    // Above the role-tag row so the active cue stays visible.
                    .padding(top = 2.dp)
                    .offset(x = 18.dp),
            ) {
                ShelemCinemaLamp(active = true, size = 5.dp)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (compact) 12.dp else 14.dp,
                    end = if (compact) 12.dp else 14.dp,
                    top = when {
                        compactWithTag -> 9.dp
                        compact -> 13.dp
                        else -> 15.dp
                    },
                    bottom = when {
                        compactWithTag -> 4.dp
                        compact -> 5.dp
                        else -> 6.dp
                    },
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (tagEn != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = tagEn.uppercase(),
                        color = if (isDeclarer) {
                            ShelemMajlisColor.Crimson
                        } else {
                            ShelemMajlisColor.Lapis
                        },
                        style = ShelemMajlisType.leader(
                            if (isDeclarer) {
                                ShelemMajlisColor.Crimson
                            } else {
                                ShelemMajlisColor.Lapis
                            },
                            size = (if (compact) 5.5f else 6f).div(tagFontScale).sp,
                            tracking = if (compact) 0.10.em else 0.14.em,
                            weight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    if (tagFa != null) {
                        Text(
                            text = " · $tagFa",
                            color = if (isDeclarer) {
                                ShelemMajlisColor.Crimson
                            } else {
                                ShelemMajlisColor.Lapis
                            },
                            fontFamily = ShelemMajlisType.display(true),
                            fontSize = (if (compact) 6.5f else 7f).div(tagFontScale).sp,
                            lineHeight = (8f / tagFontScale).sp,
                            maxLines = 1,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PixelAvatarMedallion(
                    avatarId = avatarId,
                    ringColor = if (isDeclarer) {
                        ShelemMajlisColor.Crimson
                    } else {
                        ShelemMajlisColor.BrassDeep
                    },
                    size = if (compact) 22.dp else 26.dp,
                    isActive = isActive,
                    isBot = isBot,
                )
                Spacer(Modifier.width(if (compact) 4.dp else 5.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = name,
                        color = ShelemMajlisColor.Ink,
                        fontFamily = ShelemCosmetics.displayFont(isPersian),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (compact) 11.sp else 12.sp,
                        lineHeight = if (compact) 12.sp else 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // When a role tag is present it owns the role line, so the
                    // name column keeps the full width for the name and the
                    // compact plaque never ellipsizes "DECLARING"/"DEFENDING".
                    if (tagEn == null) {
                        ShelemCinemaBilingual(
                            en = roleEn,
                            fa = roleFa,
                            enColor = ShelemMajlisColor.InkSoft,
                            faColor = ShelemMajlisColor.InkSoft,
                            enSize = if (compact) 6.5.sp else 7.sp,
                            faSize = if (compact) 7.5.sp else 8.sp,
                            diamondPadding = if (compact) 1.5.dp else 3.dp,
                        )
                    }
                }
            }
            if (stats.isNotEmpty()) {
                Spacer(
                    Modifier.height(
                        when {
                            compactWithTag -> 2.dp
                            compact -> 3.dp
                            else -> 4.dp
                        },
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    stats.take(3).forEach { stat ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stat.value,
                                color = ShelemMajlisColor.Ink,
                                style = if (isPersian) {
                                    ShelemMajlisType.faFigure(
                                        ShelemMajlisColor.Ink,
                                        if (compact) 9.sp else 10.sp,
                                    )
                                } else {
                                    ShelemMajlisType.scoreFigure(
                                        ShelemMajlisColor.Ink,
                                        if (compact) 9.sp else 10.sp,
                                    )
                                },
                                maxLines = 1,
                            )
                            Text(
                                text = if (isPersian) stat.labelFa else stat.labelEn,
                                color = ShelemMajlisColor.InkSoft,
                                style = ShelemMajlisType.leader(
                                    ShelemMajlisColor.InkSoft,
                                    if (compact) 5.5.sp else 6.sp,
                                    0.06.em,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            if (bid > 0 || isPassed) {
                Spacer(
                    Modifier.height(
                        when {
                            compactWithTag -> 2.dp
                            compact -> 3.dp
                            else -> 4.dp
                        },
                    ),
                )
                val chipColor = when {
                    isPassed -> ShelemMajlisColor.Ink.copy(alpha = 0.08f)
                    isDeclarer -> ShelemMajlisColor.Crimson
                    isPartner -> ShelemMajlisColor.Lapis
                    else -> ShelemMajlisColor.Lacquer
                }
                val chipInk = when {
                    isPassed -> ShelemMajlisColor.InkSoft
                    isDeclarer || isPartner -> ShelemMajlisColor.ParchmentHi
                    else -> ShelemMajlisColor.BrassHi
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(2.dp))
                        .background(chipColor)
                        .padding(horizontal = 6.dp, vertical = 1.5.dp),
                ) {
                    Text(
                        text = bidText ?: if (isPassed) {
                            if (isPersian) "پاس" else "PASS"
                        } else {
                            bid.toString()
                        },
                        color = chipInk,
                        fontFamily = ShelemMajlisType.Mono,
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        letterSpacing = 0.08.em,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * One seat's trick slot. 56x82dp, never more than a 2-degree tilt.
 *
 * @param card null renders nothing unless [isActive], which shows the pulsing
 *   dashed ghost slot so the next action has a target.
 * @param isWinning draws the 1.5dp BrassHi ring, glow and crown seal.
 * @param gatherProgress 0 idle, 1 fully gathered (scale 0.45, alpha 0).
 */
@Composable
fun ShelemCinemaSeatSlot(
    card: ShelemCard?,
    skin: ShelemDeckSkin,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
    isWinning: Boolean = false,
    isActive: Boolean = false,
    gatherProgress: Float = 0f,
    tiltDegrees: Float = 0f,
    contentDescription: String? = null,
) {
    val tilt = tiltDegrees.coerceIn(-2f, 2f)
    val gather = gatherProgress.coerceIn(0f, 1f)
    val slotSemantics = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
        }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .width(56.dp)
            .aspectRatio(0.68f)
            .then(slotSemantics),
    ) {
        if (card == null) {
            if (isActive) {
                val transition = rememberInfiniteTransition(label = "shelem-ghost-slot")
                val pulse by transition.animateFloat(
                    initialValue = 0.35f,
                    targetValue = 0.9f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(ShelemMajlisMotion.PulseMs, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "shelem-ghost-slot-value",
                )
                Canvas(Modifier.fillMaxSize()) {
                    val inset = 1.dp.toPx()
                    drawRoundRect(
                        color = ShelemMajlisColor.Brass.copy(alpha = 0.55f * pulse),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(4.dp.toPx(), 3.dp.toPx()),
                                0f,
                            ),
                        ),
                    )
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val r = 2.dp.toPx()
                    drawPath(
                        Path().apply {
                            moveTo(center.x, center.y - r)
                            lineTo(center.x + r, center.y)
                            lineTo(center.x, center.y + r)
                            lineTo(center.x - r, center.y)
                            close()
                        },
                        ShelemMajlisColor.Brass.copy(alpha = pulse),
                    )
                }
            }
        } else {
            if (isWinning) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer { scaleX = 1.16f; scaleY = 1.16f }
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    ShelemMajlisColor.BrassHi.copy(alpha = 0.26f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = 1f - 0.55f * gather
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - gather
                        rotationZ = tilt
                    },
            ) {
                ShelemCardFace(
                    card = card,
                    skin = skin,
                    isPersian = isPersian,
                    modifier = Modifier.width(56.dp),
                    showPointBadge = false,
                )
            }
            if (isWinning) {
                Canvas(Modifier.fillMaxSize()) {
                    val inset = 1.dp.toPx()
                    drawRoundRect(
                        color = ShelemMajlisColor.BrassHi.copy(alpha = 0.95f),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                        style = Stroke(1.5.dp.toPx()),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        // Keep the crown inside the slot so a neighbouring
                        // plaque can never clip it on a compact stage.
                        .offset(x = (-2).dp, y = 2.dp)
                        .size(14.dp),
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(ShelemMajlisColor.BrassHi)
                        drawCircle(ShelemMajlisColor.Lacquer, radius = size.minDimension * 0.38f)
                        val crown = Path().apply {
                            moveTo(size.width * 0.22f, size.height * 0.66f)
                            lineTo(size.width * 0.3f, size.height * 0.34f)
                            lineTo(size.width * 0.42f, size.height * 0.52f)
                            lineTo(size.width * 0.5f, size.height * 0.28f)
                            lineTo(size.width * 0.58f, size.height * 0.52f)
                            lineTo(size.width * 0.7f, size.height * 0.34f)
                            lineTo(size.width * 0.78f, size.height * 0.66f)
                            close()
                        }
                        drawPath(crown, ShelemMajlisColor.BrassHi)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Block deal and card flights
// ---------------------------------------------------------------------------

/**
 * One flying block/token. [from] and [to] are fractions of the overlay size so
 * flights are computed in root coordinates, never from nested offset math.
 */
@androidx.compose.runtime.Immutable
data class ShelemCinemaFlight(
    val id: Any,
    val from: Offset,
    val to: Offset,
    val progress: Float,
    val count: Int = 0,
    val label: String? = null,
    val rotationDegrees: Float = 0f,
)

/** Pure flight math shared by the controller and the overlay. */
object ShelemCinemaFlightMath {
    /** Parabolic position at [progress], with [arcLift] as a fraction of height. */
    fun position(from: Offset, to: Offset, progress: Float, arcLift: Float): Offset {
        val t = progress.coerceIn(0f, 1f)
        val x = from.x + (to.x - from.x) * t
        val baseY = from.y + (to.y - from.y) * t
        return Offset(x, baseY - sin(PI * t).toFloat() * arcLift)
    }

    /** A block's own 0..1 progress on a staggered deal timeline. */
    fun blockProgress(
        elapsedMs: Long,
        index: Int,
        staggerMs: Int,
        blockMs: Int,
    ): Float {
        if (blockMs <= 0) return 1f
        val start = index * staggerMs
        return ((elapsedMs - start).toFloat() / blockMs.toFloat()).coerceIn(0f, 1f)
    }
}

/**
 * Decorative block-deal overlay. Draws three layered backs plus a count seal
 * per flight; it never takes pointer input and never adds semantics.
 *
 * @param flights caller-owned per-frame list; empty when idle.
 * @param skin deck skin of the flying blocks.
 * @param arcLift apex height of the parabola.
 */
@Composable
fun ShelemCinemaDealOverlay(
    flights: List<ShelemCinemaFlight>,
    skin: ShelemDeckSkin,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 24.dp,
    arcLift: Dp = 26.dp,
) {
    if (flights.isEmpty()) return
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clearAndSetSemantics { },
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        if (widthPx <= 0f || heightPx <= 0f) return@BoxWithConstraints
        val liftFraction = with(density) { arcLift.toPx() } / heightPx
        flights.forEach { flight ->
            val progress = flight.progress
            if (progress <= 0f || progress >= 1f) return@forEach
            val position = ShelemCinemaFlightMath.position(
                from = flight.from,
                to = flight.to,
                progress = progress,
                arcLift = liftFraction,
            )
            val x = (position.x * widthPx) / density.density - cardWidth.value / 2f
            val y = (position.y * heightPx) / density.density - (cardWidth.value / 0.68f) / 2f
            Box(
                modifier = Modifier
                    .offset(x = x.dp, y = y.dp)
                    .width(cardWidth)
                    .rotate(flight.rotationDegrees),
            ) {
                ShelemCinemaFlightStack(
                    skin = skin,
                    count = flight.count,
                    label = flight.label,
                    cardWidth = cardWidth,
                )
            }
        }
    }
}

/**
 * A small three-layer card block with an optional count seal / label chip.
 * Also the building block of the stock pile.
 */
@Composable
fun ShelemCinemaFlightStack(
    skin: ShelemDeckSkin,
    count: Int,
    modifier: Modifier = Modifier,
    label: String? = null,
    cardWidth: Dp = 24.dp,
) {
    val style = ShelemCosmetics.cardStyle(skin)
    val density = LocalDensity.current
    val seal = cardWidth * 0.52f
    val digit = with(density) { (seal.toPx() * 0.52f).toSp() }.value.coerceIn(5.5f, 10f).sp
    Box(modifier.width(cardWidth)) {
        val step = cardWidth * 0.075f
        repeat(3) { index ->
            ShelemCardBack(
                skin = skin,
                modifier = Modifier
                    .width(cardWidth)
                    .offset(x = step * index, y = step * index * 0.5f),
            )
        }
        if (count > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(seal),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(style.back.edge)
                    drawCircle(style.back.ink, radius = size.minDimension * 0.42f)
                }
                Text(
                    text = count.toString(),
                    color = style.back.accent,
                    fontFamily = ShelemMajlisType.Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = digit,
                    lineHeight = digit,
                    maxLines = 1,
                )
            }
        }
        if (label != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-7).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(ShelemMajlisColor.ParchmentHi)
                    .border(0.6.dp, ShelemMajlisColor.BrassRule, RoundedCornerShape(2.dp))
                    .padding(horizontal = 3.dp, vertical = 0.5.dp),
            ) {
                Text(
                    text = label,
                    color = ShelemMajlisColor.InkSoft,
                    fontFamily = ShelemMajlisType.Mono,
                    fontSize = 6.sp,
                    lineHeight = 7.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * The stock / deal source: a 30x44dp face-down pile with a count seal.
 * @param alpha 1 while bidding, 0.35 once play starts.
 */
@Composable
fun ShelemCinemaStockPile(
    skin: ShelemDeckSkin,
    count: Int,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
) {
    Box(modifier.alpha(alpha.coerceIn(0f, 1f))) {
        ShelemCinemaFlightStack(
            skin = skin,
            count = count,
            cardWidth = 30.dp,
        )
    }
}

// ---------------------------------------------------------------------------
// Drawing helpers
// ---------------------------------------------------------------------------

private fun DrawScope.drawManuscriptRules(cornerPx: Float) {
    val outer = 3.dp.toPx()
    drawRoundRect(
        color = ShelemMajlisColor.BrassDeep.copy(alpha = 0.55f),
        topLeft = Offset(outer, outer),
        size = Size(size.width - outer * 2f, size.height - outer * 2f),
        cornerRadius = CornerRadius(cornerPx),
        style = Stroke(1.dp.toPx()),
    )
    val inner = 4.dp.toPx()
    drawRoundRect(
        color = ShelemMajlisColor.Ink.copy(alpha = 0.22f),
        topLeft = Offset(inner, inner),
        size = Size(size.width - inner * 2f, size.height - inner * 2f),
        cornerRadius = CornerRadius(cornerPx * 0.7f),
        style = Stroke(0.8.dp.toPx()),
    )
    // 2dp stitched top rule.
    val dash = PathEffect.dashPathEffect(
        floatArrayOf(5.dp.toPx(), 3.dp.toPx()),
        0f,
    )
    drawLine(
        color = ShelemMajlisColor.BrassDeep.copy(alpha = 0.55f),
        start = Offset(10.dp.toPx(), 6.dp.toPx()),
        end = Offset(size.width - 10.dp.toPx(), 6.dp.toPx()),
        strokeWidth = 2.dp.toPx(),
        pathEffect = dash,
    )
}

private fun DrawScope.drawCornerArabesques() {
    val inset = size.width * 0.05f
    val arm = minOf(size.width, size.height) * 0.18f
    val color = ShelemMajlisColor.InkSoft.copy(alpha = 0.30f)
    val stroke = 0.8.dp.toPx()
    val w = size.width
    val h = size.height
    fun curl(cx: Float, cy: Float, dx: Float, dy: Float) {
        val path = Path().apply {
            moveTo(cx, cy + dy * arm)
            quadraticTo(cx, cy, cx + dx * arm, cy)
            moveTo(cx + dx * arm * 0.35f, cy)
            quadraticTo(
                cx + dx * arm * 0.7f,
                cy + dy * arm * 0.35f,
                cx,
                cy + dy * arm * 0.7f,
            )
        }
        drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round))
    }
    curl(inset, inset, 1f, 1f)
    curl(w - inset, inset, -1f, 1f)
    curl(inset, h - inset, 1f, -1f)
    curl(w - inset, h - inset, -1f, -1f)
}
