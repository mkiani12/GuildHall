package com.example.core.missions

import com.example.core.theme.HubPalette
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import kotlinx.coroutines.launch

/**
 * Smoothly animated radial progress ring for Daily Mission objectives.
 * Features:
 * - Spring-interpolated arc sweep & color morph (Burnished Gold -> Imperial Jade)
 * - Rolling animated percentage readout morphing smoothly into a spring-popping Check medallion
 * - Subtle scale bounce + expanding luminous pulse ring whenever progress increases
 */
@Composable
fun AnimatedMissionCircularRing(
    targetFraction: Float,
    isCompleted: Boolean,
    activeColor: Color,
    trackColor: Color,
    size: Dp = 54.dp,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val clampedTarget = targetFraction.coerceIn(0f, 1f)

    // Smooth initial fill from 0 on first appear and springy interpolation on subsequent updates
    var appeared by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { appeared = 1 }
    val effectiveTarget = if (appeared == 0) 0f else clampedTarget

    val animatedFraction by animateFloatAsState(
        targetValue = effectiveTarget,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessLow,
        ),
        label = "circular_ring_sweep",
    )

    val animatedColor by animateColorAsState(
        targetValue = activeColor,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "circular_ring_color",
    )

    val animatedPercent by animateIntAsState(
        targetValue = (clampedTarget * 100f).toInt().coerceIn(0, 100),
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "circular_ring_percent",
    )

    // Trigger subtle bounce & halo ripple whenever progress increases
    var previousFraction by remember { mutableFloatStateOf(clampedTarget) }
    val popScale = remember { Animatable(1f) }
    val rippleProgress = remember { Animatable(0f) }

    LaunchedEffect(clampedTarget) {
        if (clampedTarget > previousFraction) {
            launch {
                popScale.animateTo(1.10f, animationSpec = tween(120, easing = FastOutSlowInEasing))
                popScale.animateTo(
                    1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            }
            launch {
                rippleProgress.snapTo(0f)
                rippleProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
                )
            }
        }
        previousFraction = clampedTarget
    }

    Box(
        modifier = modifier
            .size(size)
            .scale(popScale.value),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 5.5.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            // Expanding subtle halo ring on objective progress update
            val rT = rippleProgress.value
            if (rT > 0.01f && rT < 0.99f) {
                val baseRadius = this.size.minDimension / 2f - strokePx * 0.5f
                drawCircle(
                    color = animatedColor.copy(alpha = (1f - rT) * 0.45f),
                    radius = baseRadius + rT * 7.dp.toPx(),
                    center = center,
                    style = Stroke(width = (2.2f * (1f - rT) + 0.5f).dp.toPx()),
                )
            }

            // Background track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Active smoothly animated sweep
            val sweep = animatedFraction.coerceIn(0f, 1f) * 360f
            if (sweep > 0.5f) {
                drawArc(
                    color = animatedColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }

        // Smooth morph between animated % readout and completed jade Check medallion
        AnimatedContent(
            targetState = isCompleted,
            transitionSpec = {
                (fadeIn(tween(240)) + scaleIn(
                    initialScale = 0.55f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )) togetherWith (fadeOut(tween(180)) + scaleOut(targetScale = 0.7f))
            },
            label = "ring_center_state",
        ) { done ->
            if (done) {
                Surface(
                    shape = CircleShape,
                    color = ImperialJade,
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = IvoryCardSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            } else {
                Text(
                    text = "${strings.digits(animatedPercent)}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/**
 * Smoothly animated linear progress bar for Daily Mission objectives with:
 * - Spring-damped fill animation
 * - Smooth color transition from gilded gold to Imperial Jade on completion
 * - Luminous shimmer glint sweep whenever the objective progresses
 */
@Composable
fun AnimatedMissionProgressBar(
    targetFraction: Float,
    isCompleted: Boolean,
    trackColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
    height: Dp = 9.dp,
    modifier: Modifier = Modifier,
) {
    val clampedTarget = targetFraction.coerceIn(0f, 1f)

    var appeared by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { appeared = 1 }
    val effectiveTarget = if (appeared == 0) 0f else clampedTarget

    val animatedFraction by animateFloatAsState(
        targetValue = effectiveTarget,
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = Spring.StiffnessLow,
        ),
        label = "linear_bar_fraction",
    )

    val startColor by animateColorAsState(
        targetValue = if (isCompleted) ImperialJade else BurnishedGold,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "linear_bar_start_color",
    )
    val endColor by animateColorAsState(
        targetValue = if (isCompleted) HubPalette.Emerald_FF2FA37A else BurnishedGoldBright,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "linear_bar_end_color",
    )

    // Luminous glint sweep across the filled segment whenever progress increases
    var previousFraction by remember { mutableFloatStateOf(clampedTarget) }
    val shimmerProgress = remember { Animatable(1f) }
    LaunchedEffect(clampedTarget) {
        if (clampedTarget > previousFraction) {
            shimmerProgress.snapTo(0f)
            shimmerProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            )
        }
        previousFraction = clampedTarget
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp)),
    ) {
        val corner = CornerRadius(size.height / 2f, size.height / 2f)

        // Track background
        drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = corner,
        )

        val fillWidth = (size.width * animatedFraction).coerceIn(0f, size.width)
        if (fillWidth > 1f) {
            val effectiveWidth = fillWidth.coerceAtLeast(size.height)
            // Gradient fill bar
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(startColor, endColor),
                    startX = 0f,
                    endX = effectiveWidth,
                ),
                size = Size(effectiveWidth, size.height),
                cornerRadius = corner,
            )

            // Shimmer highlight band sweeping across the filled segment on update
            val sT = shimmerProgress.value
            if (sT in 0.01f..0.99f) {
                val bandWidth = (effectiveWidth * 0.42f).coerceAtLeast(24.dp.toPx())
                val bandCenter = -bandWidth * 0.5f + (effectiveWidth + bandWidth) * sT
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.52f * (1f - sT * 0.3f)),
                            Color.Transparent,
                        ),
                        startX = bandCenter - bandWidth / 2f,
                        endX = bandCenter + bandWidth / 2f,
                    ),
                    size = Size(effectiveWidth, size.height),
                    cornerRadius = corner,
                )
            }
        }
    }
}

/**
 * Multi-segment milestone track (e.g., 3-step Daily Chest & Home Hub Missions Banner)
 * where each segment smoothly fills left-to-right and transitions color when missions progress or get claimed.
 */
@Composable
fun AnimatedMilestonePipTrack(
    totalSegments: Int,
    filledSegments: Int,
    readySegments: Int = 0,
    filledColor: Color = MaterialTheme.colorScheme.secondary,
    readyColor: Color = BurnishedGoldBright,
    trackColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
    height: Dp = 7.dp,
    spacing: Dp = 6.dp,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
        repeat(totalSegments) { idx ->
            val isFilled = idx < filledSegments
            val isReady = !isFilled && idx < (filledSegments + readySegments)

            val segFraction by animateFloatAsState(
                targetValue = if (isFilled || isReady) 1f else 0f,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "milestone_pip_fill_$idx",
            )
            val segColor by animateColorAsState(
                targetValue = when {
                    isFilled -> filledColor
                    isReady -> readyColor
                    else -> trackColor
                },
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                label = "milestone_pip_color_$idx",
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(height)
                    .clip(RoundedCornerShape(999.dp))
                    .background(trackColor),
            ) {
                if (segFraction > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(segFraction.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(segColor),
                    )
                }
            }
        }
    }
}
