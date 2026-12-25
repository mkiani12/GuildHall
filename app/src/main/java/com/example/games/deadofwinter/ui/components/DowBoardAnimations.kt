package com.example.games.deadofwinter.ui.components

import android.animation.ValueAnimator
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.games.deadofwinter.ui.DowStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/** API 26+ system animator setting with a safe fallback for Android 7.x (minSdk 24). */
internal fun areDowAnimatorsEnabled(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        ValueAnimator.areAnimatorsEnabled()
    } else {
        true
    }

private data class SnowFlakeSeed(
    val xFraction: Float,
    val yOffset: Float,
    val radiusDp: Float,
    val speed: Float,
    val swayAmplitude: Float,
    val alpha: Float,
)

private val BoardSnowSeeds = List(34) { idx ->
    val f = idx.toFloat()
    SnowFlakeSeed(
        xFraction = ((f * 0.371f + 0.13f) % 1f),
        yOffset = ((f * 0.619f) % 1f),
        radiusDp = 1.0f + (idx % 4) * 0.55f,
        speed = 0.55f + (idx % 5) * 0.22f,
        swayAmplitude = 6f + (idx % 3) * 5f,
        alpha = 0.14f + (idx % 4) * 0.08f,
    )
}

/**
 * Full-bleed frosted winter tabletop atmosphere: subtle tactical contour lines,
 * icy radial vignette, and gentle drifting snowfall particles.
 */
@Composable
fun DowWinterAtmosphereCanvas(
    animationsEnabled: Boolean,
    morale: Int,
    modifier: Modifier = Modifier,
) {
    val systemAnimators = remember { areDowAnimatorsEnabled() }
    val animate = animationsEnabled && systemAnimators

    val snowPhase = if (animate) {
        val transition = rememberInfiniteTransition(label = "dow_board_snow")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "dow_board_snow_phase",
        ).value
    } else {
        0.25f
    }

    val lowMoraleGlow = if (animate && morale <= 3) {
        val pulse = rememberInfiniteTransition(label = "dow_low_morale_vignette")
        pulse.animateFloat(
            initialValue = 0.08f,
            targetValue = 0.22f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dow_low_morale_alpha",
        ).value
    } else if (morale <= 3) {
        0.14f
    } else {
        0f
    }

    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 12f), 0f) }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Deep sub-zero slate gradient tabletop felt
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    DeadOfWinterPalette.FrostTableNight,
                    DeadOfWinterPalette.FrostTableSlate,
                    DeadOfWinterPalette.FrostTableNight,
                ),
            ),
        )

        // Subtle frosted lantern glow behind the top Colony area
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    DeadOfWinterPalette.GlacierIceDeep.copy(alpha = 0.20f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.18f),
                radius = size.maxDimension * 0.58f,
            ),
            radius = size.maxDimension * 0.58f,
            center = Offset(size.width * 0.5f, size.height * 0.18f),
        )

        // Subtle cartographic snow-trail rings radiating outward from Colony
        val hubCenter = Offset(size.width * 0.5f, size.height * 0.24f)
        for (ring in 1..3) {
            drawCircle(
                color = DeadOfWinterPalette.GlacierIce.copy(alpha = 0.06f),
                radius = size.width * (0.28f * ring),
                center = hubCenter,
                style = Stroke(width = 1.2.dp.toPx(), pathEffect = dashEffect),
            )
        }

        // Low-morale crimson frost edge warning
        if (lowMoraleGlow > 0.01f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        DeadOfWinterPalette.BiohazardCrimson.copy(alpha = lowMoraleGlow),
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = size.maxDimension * 0.65f,
                ),
            )
        }

        // Drifting snowfall flakes
        BoardSnowSeeds.forEach { flake ->
            val progress = (flake.yOffset + snowPhase * flake.speed) % 1f
            val sway = sin((progress * 2.0 * PI) + flake.xFraction * 9.0).toFloat() * flake.swayAmplitude
            val x = (flake.xFraction * size.width + sway + size.width) % size.width
            val y = progress * size.height
            drawCircle(
                color = DeadOfWinterPalette.SnowdriftPaper.copy(alpha = flake.alpha),
                radius = flake.radiusDp.dp.toPx(),
                center = Offset(x, y),
            )
        }
    }
}

/**
 * Physical carved 10 -> 0 Colony Morale rail with spring-animated marker,
 * low-morale heartbeat glow, and floating +/- delta pop badge.
 */
@Composable
fun DowMoraleSlideTrack(
    morale: Int,
    strings: DowStrings,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val clamped = morale.coerceIn(0, 10)
    val systemAnimators = remember { areDowAnimatorsEnabled() }
    val animate = animationsEnabled && systemAnimators

    var prevMorale by remember { mutableIntStateOf(clamped) }
    var lastDelta by remember { mutableIntStateOf(0) }
    var showDelta by remember { mutableStateOf(false) }
    val shakeX = remember { Animatable(0f) }

    LaunchedEffect(clamped) {
        val diff = clamped - prevMorale
        if (diff != 0) {
            lastDelta = diff
            showDelta = true
            prevMorale = clamped
            if (animate && diff < 0) {
                shakeX.snapTo(-6f)
                shakeX.animateTo(0f, spring(dampingRatio = 0.25f, stiffness = 900f))
            }
            delay(1_400L)
            showDelta = false
        }
    }

    val moraleAccent by animateColorAsState(
        targetValue = when {
            clamped <= 2 -> DeadOfWinterPalette.BiohazardCrimson
            clamped <= 5 -> DeadOfWinterPalette.NoiseAmber
            else -> DeadOfWinterPalette.MoraleSafeJade
        },
        animationSpec = tween(260),
        label = "dow_board_morale_color",
    )

    val lowPulse = if (animate && clamped <= 3) {
        val inf = rememberInfiniteTransition(label = "dow_morale_heartbeat")
        inf.animateFloat(
            initialValue = 0.86f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(680, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dow_morale_beat",
        ).value
    } else {
        1f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = shakeX.value },
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = strings.morale,
                    tint = moraleAccent,
                    modifier = Modifier
                        .size(14.dp)
                        .graphicsLayer {
                            scaleX = lowPulse
                            scaleY = lowPulse
                        },
                )
                Text(
                    text = if (strings.isPersian) strings.morale else strings.morale.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                        fontSize = 10.sp,
                    ),
                    color = DeadOfWinterPalette.SnowdriftPaper,
                )
                AnimatedVisibility(
                    visible = showDelta && lastDelta != 0,
                    enter = scaleIn(spring(dampingRatio = 0.45f, stiffness = 540f)) + fadeIn(tween(120)),
                    exit = scaleOut(tween(180)) + fadeOut(tween(180)),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (lastDelta > 0) ImperialJade else DeadOfWinterPalette.BiohazardCrimson,
                    ) {
                        Text(
                            text = strings.signed(lastDelta),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                            ),
                            color = IvoryCardSurface,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            Text(
                text = strings.ratio(clamped, 10),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                color = moraleAccent,
            )
        }

        // Physical notched 10..0 morale track with animated brass marker
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (step in 10 downTo 0) {
                val isCurrent = step == clamped
                val isAbove = step > clamped
                val notchHeight by animateDpAsState(
                    targetValue = if (isCurrent) 24.dp else 18.dp,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
                    label = "dow_morale_notch_$step",
                )
                val bg = when {
                    isCurrent -> moraleAccent
                    step == 0 -> DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.34f)
                    isAbove -> DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.55f)
                    else -> moraleAccent.copy(alpha = 0.24f)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(notchHeight)
                        .clip(RoundedCornerShape(5.dp))
                        .background(bg)
                        .border(
                            width = if (isCurrent) 1.6.dp else 0.7.dp,
                            color = if (isCurrent) BurnishedGoldBright else DeadOfWinterPalette.FrostTableBorder.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(5.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = strings.digit(step),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (isCurrent) 10.sp else 8.sp,
                            fontWeight = if (isCurrent) FontWeight.Black else FontWeight.SemiBold,
                        ),
                        color = if (isCurrent) IvoryCardSurface else DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.72f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Animated physical entrance/location gate socket row:
 * - Zombie spawn triggers crimson lunge & tremor
 * - Zombie kill flashes a crisp diagonal slash & recoil
 * - Barricade build slams timber plank into place with brass spark ring
 * - Full gate pulses a rhythmic crimson breach alert
 */
@Composable
fun DowAnimatedGateSockets(
    zombies: Int,
    barricades: Int,
    capacity: Int,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    slotSize: Dp = 17.dp,
) {
    val systemAnimators = remember { areDowAnimatorsEnabled() }
    val animate = animationsEnabled && systemAnimators

    var prevZombies by remember { mutableIntStateOf(zombies) }
    var prevBarricades by remember { mutableIntStateOf(barricades) }
    val shakeX = remember { Animatable(0f) }
    val slamScale = remember { Animatable(1f) }
    val slashFlash = remember { Animatable(0f) }
    val timberGlow = remember { Animatable(0f) }

    LaunchedEffect(zombies) {
        val diff = zombies - prevZombies
        prevZombies = zombies
        if (animate && diff > 0) {
            // Zombie lunge tremor
            shakeX.snapTo(5f)
            slamScale.snapTo(1.12f)
            launch { shakeX.animateTo(0f, spring(dampingRatio = 0.28f, stiffness = 850f)) }
            launch { slamScale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 500f)) }
        } else if (animate && diff < 0) {
            // Zombie killed slash flash
            slashFlash.snapTo(1f)
            slamScale.snapTo(1.09f)
            launch { slashFlash.animateTo(0f, tween(360, easing = FastOutSlowInEasing)) }
            launch { slamScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 480f)) }
        }
    }

    LaunchedEffect(barricades) {
        val diff = barricades - prevBarricades
        prevBarricades = barricades
        if (animate && diff > 0) {
            // Timber barricade slam-down
            timberGlow.snapTo(1f)
            slamScale.snapTo(1.14f)
            launch { timberGlow.animateTo(0f, tween(450, easing = FastOutSlowInEasing)) }
            launch { slamScale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 560f)) }
        }
    }

    val isOverrunRisk = zombies >= capacity && capacity > 0
    val dangerPulse = if (animate && isOverrunRisk) {
        val inf = rememberInfiniteTransition(label = "dow_gate_breach")
        inf.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(560, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dow_gate_breach_alpha",
        ).value
    } else if (isOverrunRisk) {
        0.85f
    } else {
        0f
    }

    Box(
        modifier = modifier.graphicsLayer {
            translationX = shakeX.value
            scaleX = slamScale.value
            scaleY = slamScale.value
        },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val slots = capacity.coerceAtLeast(1)
            for (i in 0 until slots) {
                val isZombie = i < zombies
                val isBarricade = !isZombie && i < zombies + barricades
                val fill by animateColorAsState(
                    targetValue = when {
                        isZombie -> DeadOfWinterPalette.BiohazardCrimson
                        isBarricade -> DeadOfWinterPalette.BarricadeTimber
                        else -> DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.65f)
                    },
                    animationSpec = tween(220),
                    label = "dow_gate_slot_fill_$i",
                )
                val borderColor = when {
                    isZombie && isOverrunRisk -> BurnishedGoldBright.copy(alpha = dangerPulse)
                    isZombie -> DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.72f)
                    isBarricade && timberGlow.value > 0.05f -> BurnishedGoldBright
                    isBarricade -> BurnishedGold
                    else -> DeadOfWinterPalette.FrostTableBorder
                }
                Box(
                    modifier = Modifier
                        .size(slotSize)
                        .clip(RoundedCornerShape(4.dp))
                        .background(fill)
                        .border(if (isZombie && isOverrunRisk) 1.4.dp else 1.dp, borderColor, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isZombie) {
                        val isPersian = LocalAppStrings.current.isPersian
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = if (isPersian) "زامبی" else "Zombie",
                            tint = DeadOfWinterPalette.SnowdriftPaper,
                            modifier = Modifier.size(slotSize * 0.62f),
                        )
                    } else if (isBarricade) {
                        // Crossed timber planks feel
                        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                            drawLine(
                                color = DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.92f),
                                start = Offset(0f, size.height * 0.25f),
                                end = Offset(size.width, size.height * 0.75f),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = BurnishedGoldBright.copy(alpha = 0.85f),
                                start = Offset(0f, size.height * 0.75f),
                                end = Offset(size.width, size.height * 0.25f),
                                strokeWidth = 1.6.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
            }
            if (zombies > slots) {
                Text(
                    text = "+${zombies - slots}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 10.sp),
                    color = DeadOfWinterPalette.BiohazardCrimson,
                )
            }
        }

        // Crisp white-gold slash streak across gate when a zombie is eliminated
        if (slashFlash.value > 0.02f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawLine(
                    color = BurnishedGoldBright.copy(alpha = slashFlash.value),
                    start = Offset(0f, size.height),
                    end = Offset(size.width, 0f),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

/**
 * Acoustic Noise Radar badge: emits expanding amber soundwave rings when noise is present
 * and bursts outward when a new noise token drops on the location.
 */
@Composable
fun DowAnimatedNoiseRadar(
    noise: Int,
    strings: DowStrings,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val systemAnimators = remember { areDowAnimatorsEnabled() }
    val animate = animationsEnabled && systemAnimators

    var prevNoise by remember { mutableIntStateOf(noise) }
    val burstScale = remember { Animatable(1f) }
    LaunchedEffect(noise) {
        if (noise != prevNoise) {
            prevNoise = noise
            if (animate && noise > 0) {
                burstScale.snapTo(1.26f)
                burstScale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 520f))
            }
        }
    }

    val waveProgress = if (animate && noise > 0) {
        val inf = rememberInfiniteTransition(label = "dow_noise_wave")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_350, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "dow_noise_wave_ring",
        ).value
    } else {
        0f
    }

    AnimatedVisibility(
        visible = noise > 0,
        enter = scaleIn(spring(dampingRatio = 0.45f, stiffness = 520f)) + fadeIn(tween(150)),
        exit = scaleOut(tween(160)) + fadeOut(tween(150)),
        modifier = modifier,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (animate && noise > 0) {
                Canvas(modifier = Modifier.size(34.dp)) {
                    val radius = size.minDimension * (0.36f + waveProgress * 0.48f)
                    drawCircle(
                        color = DeadOfWinterPalette.NoiseAmber.copy(alpha = (1f - waveProgress) * 0.65f),
                        radius = radius,
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = DeadOfWinterPalette.NoiseAmber.copy(alpha = 0.24f),
                border = BorderStroke(1.2.dp, DeadOfWinterPalette.NoiseAmber),
                modifier = Modifier.graphicsLayer {
                    scaleX = burstScale.value
                    scaleY = burstScale.value
                },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = strings.noise,
                        tint = DeadOfWinterPalette.NoiseAmber,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = strings.number(noise),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                        ),
                        color = DeadOfWinterPalette.SnowdriftPaper,
                    )
                }
            }
        }
    }
}

/**
 * Miniature Search Deck badge that rustles & lifts a ghost card whenever items are drawn.
 */
@Composable
fun DowAnimatedDeckStack(
    deckCount: Int,
    strings: DowStrings,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val systemAnimators = remember { areDowAnimatorsEnabled() }
    val animate = animationsEnabled && systemAnimators

    var prevCount by remember { mutableIntStateOf(deckCount) }
    val rustleTilt = remember { Animatable(0f) }
    val drawLift = remember { Animatable(0f) }

    LaunchedEffect(deckCount) {
        if (deckCount != prevCount) {
            prevCount = deckCount
            if (animate) {
                rustleTilt.snapTo(-8f)
                drawLift.snapTo(-5f)
                launch { rustleTilt.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = 500f)) }
                launch { drawLift.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 480f)) }
            }
        }
    }

    val isEmpty = deckCount <= 0
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.86f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isEmpty) DeadOfWinterPalette.FrostTableBorder else BurnishedGold.copy(alpha = 0.82f),
        ),
        modifier = modifier.graphicsLayer {
            rotationZ = rustleTilt.value
            translationY = drawLift.value
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Layers,
                contentDescription = strings.itemDeck,
                tint = if (isEmpty) DeadOfWinterPalette.WeatheredInkMuted else BurnishedGoldBright,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = strings.number(deckCount),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                ),
                color = if (isEmpty) DeadOfWinterPalette.GlacierIce.copy(alpha = 0.5f) else DeadOfWinterPalette.SnowdriftPaper,
            )
        }
    }
}

/**
 * Tactile on-board survivor standee token with bespoke micro-animations:
 * - Landing arrival ripple when the survivor arrives at this location
 * - Breathing burnished-gold halo when selected
 * - Crimson recoil on new wound & icy frost shiver on frostbite
 * - Resting moon badge & leader crown indicator
 */
@Composable
fun DowAnimatedBoardStandee(
    instanceId: String,
    name: String,
    cardId: String,
    locationId: String,
    playerColorIndex: Int,
    wounds: Int,
    frostbite: Int,
    isResting: Boolean,
    selected: Boolean,
    isLeader: Boolean,
    isMine: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val systemAnimators = remember { areDowAnimatorsEnabled() }
    val animate = animationsEnabled && systemAnimators

    val standeeColor = DeadOfWinterPalette.standeeColor(playerColorIndex)
    val arrivalScale = remember(instanceId, locationId) { Animatable(if (animate) 0.78f else 1f) }
    val arrivalRing = remember(instanceId, locationId) { Animatable(if (animate) 1f else 0f) }
    val woundRecoil = remember(instanceId) { Animatable(0f) }
    var prevWounds by remember(instanceId) { mutableIntStateOf(wounds + frostbite) }

    LaunchedEffect(instanceId, locationId) {
        if (animate) {
            launch { arrivalScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 460f)) }
            launch { arrivalRing.animateTo(0f, tween(520, easing = FastOutSlowInEasing)) }
        }
    }

    LaunchedEffect(wounds, frostbite) {
        val total = wounds + frostbite
        if (total > prevWounds && animate) {
            woundRecoil.snapTo(6f)
            woundRecoil.animateTo(0f, spring(dampingRatio = 0.24f, stiffness = 920f))
        }
        prevWounds = total
    }

    val selectedScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 440f),
        label = "dow_standee_sel_scale",
    )

    val spotlightPulse = if (animate && selected) {
        val inf = rememberInfiniteTransition(label = "dow_standee_spotlight")
        inf.animateFloat(
            initialValue = 0.5f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(760, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dow_standee_spot_alpha",
        ).value
    } else if (selected) {
        0.95f
    } else {
        0f
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = arrivalScale.value * selectedScale
                scaleY = arrivalScale.value * selectedScale
                translationX = woundRecoil.value
            },
        contentAlignment = Alignment.Center,
    ) {
        if (arrivalRing.value > 0.04f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val r = size.minDimension * (0.45f + (1f - arrivalRing.value) * 0.42f)
                drawCircle(
                    color = BurnishedGoldBright.copy(alpha = arrivalRing.value * 0.72f),
                    radius = r,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }

        Surface(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .shadow(if (selected) 7.dp else 2.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .testTag("dow_board_standee_$instanceId"),
            shape = RoundedCornerShape(12.dp),
            color = when {
                selected -> BurnishedGoldBright.copy(alpha = 0.94f)
                isMine -> DeadOfWinterPalette.SnowdriftPaper
                else -> DeadOfWinterPalette.FrostTableSlate.copy(alpha = 0.92f)
            },
            border = BorderStroke(
                width = if (selected) 2.2.dp else 1.4.dp,
                color = when {
                    selected -> BurnishedGold.copy(alpha = spotlightPulse.coerceAtLeast(0.75f))
                    frostbite > 0 -> DeadOfWinterPalette.FrostbiteCyan
                    wounds > 0 -> DeadOfWinterPalette.BiohazardCrimson
                    else -> standeeColor
                },
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                DowSurvivorPortraitDisc(
                    cardId = cardId,
                    displayName = name,
                    playerColorIndex = playerColorIndex,
                    size = 30.dp,
                    selected = selected,
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = if (isLeader) "★ ${name.substringBefore(" ")}" else name.substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                        ),
                        color = if (selected || isMine) DeadOfWinterPalette.WeatheredInk else DeadOfWinterPalette.SnowdriftPaper,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (wounds > 0 || frostbite > 0 || isResting) {
                        val isPersian = LocalAppStrings.current.isPersian
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(wounds.coerceAtMost(3)) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = if (isPersian) "زخم" else "Wound",
                                    tint = DeadOfWinterPalette.BiohazardCrimson,
                                    modifier = Modifier.size(10.dp),
                                )
                            }
                            repeat(frostbite.coerceAtMost(3)) {
                                Icon(
                                    imageVector = Icons.Default.AcUnit,
                                    contentDescription = if (isPersian) "سرمازدگی" else "Frostbite",
                                    tint = DeadOfWinterPalette.FrostbiteCyan,
                                    modifier = Modifier.size(10.dp),
                                )
                            }
                            if (isResting) {
                                Icon(
                                    imageVector = Icons.Default.Bedtime,
                                    contentDescription = if (isPersian) "در حال استراحت" else "Resting",
                                    tint = DeadOfWinterPalette.GlacierIceDeep,
                                    modifier = Modifier.size(10.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tactile tabletop Action Die with round-roll tumble animation, arm-select elevation lift,
 * +1 food-boost shimmer, and clean spent stamp state.
 */
@Composable
fun DowAnimatedActionDie(
    dieKey: String,
    value: Int,
    selected: Boolean,
    spent: Boolean,
    enabled: Boolean,
    animationsEnabled: Boolean,
    testTagName: String? = null,
    dieSize: Dp = 44.dp,
    onClick: (() -> Unit)? = null,
) {
    val systemAnimators = remember { areDowAnimatorsEnabled() }
    val animate = animationsEnabled && systemAnimators

    val tumbleRotation = remember(dieKey) { Animatable(if (animate && !spent) -165f else 0f) }
    val dropOffsetY = remember(dieKey) { Animatable(if (animate && !spent) -14f else 0f) }
    var prevValue by remember(dieKey) { mutableIntStateOf(value) }
    val boostFlash = remember(dieKey) { Animatable(0f) }

    LaunchedEffect(dieKey) {
        if (animate && !spent) {
            launch { tumbleRotation.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 360f)) }
            launch { dropOffsetY.animateTo(0f, spring(dampingRatio = 0.44f, stiffness = 500f)) }
        }
    }

    LaunchedEffect(value) {
        if (value != prevValue && animate) {
            boostFlash.snapTo(1f)
            tumbleRotation.snapTo(18f)
            launch { tumbleRotation.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = 520f)) }
            launch { boostFlash.animateTo(0f, tween(420, easing = FastOutSlowInEasing)) }
        }
        prevValue = value
    }

    val liftY by animateDpAsState(
        targetValue = if (selected && !spent) (-4).dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 460f),
        label = "dow_anim_die_lift",
    )
    val scale by animateFloatAsState(
        targetValue = if (selected && !spent) 1.09f else if (spent) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 440f),
        label = "dow_anim_die_scale",
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            spent -> DeadOfWinterPalette.ActionDieSpent.copy(alpha = 0.35f)
            selected -> BurnishedGoldBright
            else -> DeadOfWinterPalette.ActionDieIvory
        },
        animationSpec = tween(180),
        label = "dow_anim_die_bg",
    )
    val borderColor = when {
        boostFlash.value > 0.1f -> ImperialJade
        selected && !spent -> BurnishedGold
        spent -> DeadOfWinterPalette.FrostTableBorder.copy(alpha = 0.55f)
        else -> DeadOfWinterPalette.ActionDieBorder
    }
    val pipColor = if (spent) DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.38f) else DeadOfWinterPalette.ActionDiePip

    Box(
        modifier = Modifier
            .offset(y = liftY)
            .graphicsLayer {
                rotationZ = tumbleRotation.value
                translationY = dropOffsetY.value
                scaleX = scale
                scaleY = scale
            }
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .let { m -> if (testTagName != null) m.testTag(testTagName) else m }
            .let { m -> if (onClick != null && enabled && !spent) m.clickable(onClick = onClick) else m },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(dieSize)
                .shadow(if (selected && !spent) 8.dp else 2.dp, RoundedCornerShape(11.dp))
                .clip(RoundedCornerShape(11.dp))
                .background(bgColor)
                .border(if (selected && !spent) 2.2.dp else 1.2.dp, borderColor, RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(dieSize * 0.72f)) {
                val r = size.minDimension * 0.115f
                val l = size.width * 0.22f
                val c = size.width * 0.50f
                val ri = size.width * 0.78f
                val t = size.height * 0.22f
                val m = size.height * 0.50f
                val b = size.height * 0.78f
                val pips = when (value.coerceIn(1, 6)) {
                    1 -> listOf(Offset(c, m))
                    2 -> listOf(Offset(l, t), Offset(ri, b))
                    3 -> listOf(Offset(l, t), Offset(c, m), Offset(ri, b))
                    4 -> listOf(Offset(l, t), Offset(ri, t), Offset(l, b), Offset(ri, b))
                    5 -> listOf(Offset(l, t), Offset(ri, t), Offset(c, m), Offset(l, b), Offset(ri, b))
                    else -> listOf(Offset(l, t), Offset(ri, t), Offset(l, m), Offset(ri, m), Offset(l, b), Offset(ri, b))
                }
                pips.forEach { pos ->
                    drawCircle(color = pipColor, radius = r, center = pos)
                }
            }
            if (spent) {
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    drawLine(
                        color = DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.45f),
                        start = Offset(0f, size.height),
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

/**
 * Animated Colony Resource instrument chip (Food, Waste, Starvation, Care) with
 * clink pop, clean-sweep sparkle, or high-waste danger throb.
 */
@Composable
fun DowBoardInstrumentChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    count: Int,
    accent: Color,
    danger: Boolean,
    strings: DowStrings,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    actionHint: String? = null,
    testTagName: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val systemAnimators = remember { areDowAnimatorsEnabled() }
    val animate = animationsEnabled && systemAnimators

    var prevCount by remember { mutableIntStateOf(count) }
    var lastDelta by remember { mutableIntStateOf(0) }
    var showDelta by remember { mutableStateOf(false) }
    val popScale = remember { Animatable(1f) }
    val glowAlpha = remember { Animatable(0f) }

    LaunchedEffect(count) {
        val diff = count - prevCount
        if (diff != 0) {
            lastDelta = diff
            showDelta = true
            prevCount = count
            if (animate) {
                popScale.snapTo(if (diff > 0) 1.12f else 0.92f)
                glowAlpha.snapTo(1f)
                launch { popScale.animateTo(1f, spring(dampingRatio = 0.46f, stiffness = 500f)) }
                launch { glowAlpha.animateTo(0f, tween(420)) }
            }
            delay(1_200L)
            showDelta = false
        }
    }

    val dangerPulse = if (animate && danger) {
        val inf = rememberInfiniteTransition(label = "dow_inst_danger_$label")
        inf.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(720, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dow_inst_danger_alpha",
        ).value
    } else if (danger) {
        0.9f
    } else {
        0.55f
    }

    val effectiveAccent = if (danger) DeadOfWinterPalette.BiohazardCrimson else accent

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
            .defaultMinSize(minHeight = 48.dp)
            .let { m -> if (testTagName != null) m.testTag(testTagName) else m }
            .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m },
        shape = RoundedCornerShape(12.dp),
        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.84f),
        border = BorderStroke(
            width = if (danger || glowAlpha.value > 0.1f) 1.5.dp else 1.dp,
            color = if (glowAlpha.value > 0.1f) BurnishedGoldBright else effectiveAccent.copy(alpha = dangerPulse),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(effectiveAccent.copy(alpha = 0.22f))
                    .border(1.dp, effectiveAccent.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = effectiveAccent,
                    modifier = Modifier.size(15.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = strings.digit(count),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = DeadOfWinterPalette.SnowdriftPaper,
                    )
                    AnimatedVisibility(
                        visible = showDelta && lastDelta != 0,
                        enter = scaleIn() + fadeIn(tween(120)),
                        exit = scaleOut() + fadeOut(tween(180)),
                    ) {
                        Text(
                            text = strings.signed(lastDelta),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                            color = if (lastDelta > 0) BurnishedGoldBright else ImperialJade,
                        )
                    }
                }
                Text(
                    text = actionHint ?: label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = if (actionHint != null) BurnishedGoldBright else DeadOfWinterPalette.GlacierIce.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Animated wax-seal Crisis contribution pill that pops & radiates a gold shockwave
 * whenever another card is contributed face-down to the Crisis pile.
 */
@Composable
fun DowAnimatedCrisisSeal(
    contributedCount: Int,
    neededCount: Int,
    strings: DowStrings,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val systemAnimators = remember { areDowAnimatorsEnabled() }
    val animate = animationsEnabled && systemAnimators

    var prevCount by remember { mutableIntStateOf(contributedCount) }
    val stampScale = remember { Animatable(1f) }
    val shockwave = remember { Animatable(0f) }

    LaunchedEffect(contributedCount) {
        if (contributedCount != prevCount) {
            prevCount = contributedCount
            if (animate) {
                stampScale.snapTo(1.24f)
                shockwave.snapTo(1f)
                launch { stampScale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 540f)) }
                launch { shockwave.animateTo(0f, tween(500, easing = FastOutSlowInEasing)) }
            }
        }
    }

    val satisfied = contributedCount >= neededCount && neededCount > 0
    val sealColor = if (satisfied) ImperialJade else DeadOfWinterPalette.CrisisHeaderCrimson

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (shockwave.value > 0.03f) {
            Canvas(modifier = Modifier.size(44.dp)) {
                drawCircle(
                    color = BurnishedGoldBright.copy(alpha = shockwave.value * 0.8f),
                    radius = size.minDimension * (0.35f + (1f - shockwave.value) * 0.45f),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
        Surface(
            modifier = Modifier.graphicsLayer {
                scaleX = stampScale.value
                scaleY = stampScale.value
            },
            shape = RoundedCornerShape(999.dp),
            color = sealColor,
            border = BorderStroke(1.2.dp, BurnishedGoldBright),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = if (satisfied) Icons.Default.Shield else Icons.Default.LocalFireDepartment,
                    contentDescription = strings.crisis,
                    tint = IvoryCardSurface,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = strings.ratio(contributedCount, neededCount),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                    ),
                    color = IvoryCardSurface,
                )
            }
        }
    }
}

/**
 * Animated pulsing spotlight frame for a location targeted by a bot/remote action beat
 * or selected as a travel/action target.
 */
@Composable
fun dowBoardSpotlightAlpha(
    highlighted: Boolean,
    animationsEnabled: Boolean,
): Float {
    val systemAnimators = remember { areDowAnimatorsEnabled() }
    if (!highlighted) return 0f
    if (!animationsEnabled || !systemAnimators) return 0.9f
    val inf = rememberInfiniteTransition(label = "dow_tile_spotlight")
    return inf.animateFloat(
        initialValue = 0.52f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(640, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dow_tile_spotlight_alpha",
    ).value
}
