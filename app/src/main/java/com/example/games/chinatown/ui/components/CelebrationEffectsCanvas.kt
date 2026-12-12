package com.example.games.chinatown.ui.components

import com.example.core.theme.ChinatownPalette
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJadeLight
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

private const val TWO_PI = (2.0 * PI).toFloat()

private val CelebrationPalette = listOf(
    BurnishedGoldBright,         // Burnished Lunar Gold
    ChinatownPalette.Crimson_FFFF4E3A,           // Festive Vermilion Red
    ChinatownPalette.Emerald_FF34D399,           // Imperial Jade Spark
    ChinatownPalette.Amber_FFFFC857,           // Warm Lantern Amber
    ChinatownPalette.Gold_FFFFF4D6,           // Pearl Ivory Sparkle
    ChinatownPalette.Cobalt_FF5AB4FF,           // Harbor Sapphire
    LacquerRed,                  // Deep Lacquer Crimson
    ImperialJadeLight,           // Jade Leaf
)

@Immutable
private data class FireworkShellSpec(
    val launchXFrac: Float,
    val burstXFrac: Float,
    val burstYFrac: Float,
    val periodSec: Float,
    val phaseOffsetSec: Float,
    val primaryColor: Color,
    val secondaryColor: Color,
    val sparkCount: Int,
    val radiusFrac: Float,
    val angleSeed: Float,
)

@Immutable
private data class ConfettiPieceSpec(
    val startXFrac: Float,
    val startYOffset: Float,
    val fallSpeed: Float,
    val swayAmplitudeFrac: Float,
    val swayFrequency: Float,
    val swayPhase: Float,
    val widthDpFrac: Float,
    val heightDpFrac: Float,
    val rotationSpeedDeg: Float,
    val tumbleSpeedRad: Float,
    val tumblePhase: Float,
    val color: Color,
    val shapeKind: Int, // 0 = ribbon rect, 1 = diamond, 2 = gold coin circle
)

private fun buildFireworkShells(): List<FireworkShellSpec> = listOf(
    FireworkShellSpec(
        launchXFrac = 0.22f,
        burstXFrac = 0.18f,
        burstYFrac = 0.16f,
        periodSec = 3.4f,
        phaseOffsetSec = 0.2f,
        primaryColor = BurnishedGoldBright,
        secondaryColor = ChinatownPalette.Crimson_FFFF4E3A,
        sparkCount = 26,
        radiusFrac = 0.19f,
        angleSeed = 0.15f,
    ),
    FireworkShellSpec(
        launchXFrac = 0.78f,
        burstXFrac = 0.82f,
        burstYFrac = 0.18f,
        periodSec = 3.8f,
        phaseOffsetSec = 1.45f,
        primaryColor = ChinatownPalette.Crimson_FFFF4E3A,
        secondaryColor = ChinatownPalette.Gold_FFFFF4D6,
        sparkCount = 28,
        radiusFrac = 0.21f,
        angleSeed = 0.72f,
    ),
    FireworkShellSpec(
        launchXFrac = 0.50f,
        burstXFrac = 0.50f,
        burstYFrac = 0.11f,
        periodSec = 4.2f,
        phaseOffsetSec = 2.65f,
        primaryColor = ChinatownPalette.Emerald_FF34D399,
        secondaryColor = BurnishedGoldBright,
        sparkCount = 30,
        radiusFrac = 0.22f,
        angleSeed = 1.18f,
    ),
    FireworkShellSpec(
        launchXFrac = 0.12f,
        burstXFrac = 0.14f,
        burstYFrac = 0.34f,
        periodSec = 4.6f,
        phaseOffsetSec = 3.4f,
        primaryColor = ChinatownPalette.Amber_FFFFC857,
        secondaryColor = ChinatownPalette.Cobalt_FF5AB4FF,
        sparkCount = 22,
        radiusFrac = 0.16f,
        angleSeed = 2.04f,
    ),
    FireworkShellSpec(
        launchXFrac = 0.88f,
        burstXFrac = 0.86f,
        burstYFrac = 0.33f,
        periodSec = 4.3f,
        phaseOffsetSec = 0.9f,
        primaryColor = ChinatownPalette.Cobalt_FF5AB4FF,
        secondaryColor = BurnishedGoldBright,
        sparkCount = 22,
        radiusFrac = 0.16f,
        angleSeed = 2.85f,
    ),
    FireworkShellSpec(
        launchXFrac = 0.36f,
        burstXFrac = 0.34f,
        burstYFrac = 0.23f,
        periodSec = 5.1f,
        phaseOffsetSec = 2.05f,
        primaryColor = ChinatownPalette.Gold_FFFFF4D6,
        secondaryColor = ChinatownPalette.Crimson_FFFF4E3A,
        sparkCount = 24,
        radiusFrac = 0.17f,
        angleSeed = 0.44f,
    ),
    FireworkShellSpec(
        launchXFrac = 0.66f,
        burstXFrac = 0.68f,
        burstYFrac = 0.25f,
        periodSec = 4.9f,
        phaseOffsetSec = 3.85f,
        primaryColor = BurnishedGoldBright,
        secondaryColor = ChinatownPalette.Emerald_FF34D399,
        sparkCount = 24,
        radiusFrac = 0.18f,
        angleSeed = 1.63f,
    ),
)

private fun buildConfettiPieces(count: Int, seed: Int): List<ConfettiPieceSpec> {
    val rng = Random(seed)
    return List(count) { idx ->
        ConfettiPieceSpec(
            startXFrac = rng.nextFloat(),
            startYOffset = rng.nextFloat(),
            fallSpeed = 0.085f + rng.nextFloat() * 0.125f,
            swayAmplitudeFrac = 0.015f + rng.nextFloat() * 0.032f,
            swayFrequency = 1.1f + rng.nextFloat() * 1.9f,
            swayPhase = rng.nextFloat() * TWO_PI,
            widthDpFrac = 0.012f + rng.nextFloat() * 0.011f,
            heightDpFrac = 0.006f + rng.nextFloat() * 0.009f,
            rotationSpeedDeg = (if (rng.nextBoolean()) 1f else -1f) * (55f + rng.nextFloat() * 115f),
            tumbleSpeedRad = 2.2f + rng.nextFloat() * 3.8f,
            tumblePhase = rng.nextFloat() * TWO_PI,
            color = CelebrationPalette[idx % CelebrationPalette.size],
            shapeKind = idx % 3,
        )
    }
}

/**
 * Full-bleed celebratory Chinatown Lunar-Festival Fireworks & Confetti animation layer.
 * Driven by a monotonic Compose frame clock with zero per-frame allocations.
 *
 * Incrementing [burstTrigger] launches an immediate 3-shell Grand Finale Salvo.
 */
@Composable
fun CelebrationFireworksAndConfettiCanvas(
    burstTrigger: Int = 0,
    showFireworks: Boolean = true,
    showConfetti: Boolean = true,
    confettiCount: Int = 52,
    confettiSeed: Int = 1965,
    confettiAlphaScale: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val shells = remember { buildFireworkShells() }
    val confetti = remember(confettiCount, confettiSeed) { buildConfettiPieces(confettiCount, confettiSeed) }

    var elapsedSec by remember { mutableFloatStateOf(0.55f) }
    var salvoStartSec by remember { mutableFloatStateOf(-10f) }

    LaunchedEffect(burstTrigger) {
        if (burstTrigger > 0) {
            salvoStartSec = elapsedSec
        }
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val deltaSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += deltaSec
                }
                lastNanos = frameNanos
            }
        }
    }

    Canvas(
        modifier = modifier.testTag("victory_fireworks_canvas")
    ) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas

        if (showFireworks) {
            // Ambient staggered festival fireworks
            for (shell in shells) {
                val localCycle = ((elapsedSec + shell.phaseOffsetSec) % shell.periodSec) / shell.periodSec
                drawFireworkShell(
                    shell = shell,
                    cycleProgress = localCycle,
                )
            }

            // On-demand Grand Finale Salvo when user taps "Launch Fireworks"
            val salvoAge = elapsedSec - salvoStartSec
            if (salvoAge in 0f..2.6f) {
                val salvoSpecs = listOf(
                    Triple(0.24f, 0.17f, BurnishedGoldBright),
                    Triple(0.50f, 0.12f, ChinatownPalette.Crimson_FFFF4E3A),
                    Triple(0.76f, 0.17f, ChinatownPalette.Emerald_FF34D399),
                )
                salvoSpecs.forEachIndexed { idx, (bx, by, col) ->
                    val delay = idx * 0.14f
                    val t = ((salvoAge - delay) / 2.1f)
                    if (t in 0f..1f) {
                        drawFireworkShell(
                            shell = FireworkShellSpec(
                                launchXFrac = bx,
                                burstXFrac = bx,
                                burstYFrac = by,
                                periodSec = 2.1f,
                                phaseOffsetSec = 0f,
                                primaryColor = col,
                                secondaryColor = IvoryCardSurface,
                                sparkCount = 32,
                                radiusFrac = 0.24f,
                                angleSeed = idx * 0.9f + burstTrigger * 0.37f,
                            ),
                            cycleProgress = t,
                        )
                    }
                }
            }
        }

        if (showConfetti) {
            for (piece in confetti) {
                drawConfettiPiece(
                    piece = piece,
                    elapsedSec = elapsedSec,
                    alphaScale = confettiAlphaScale,
                )
            }
        }
    }
}

private fun DrawScope.drawFireworkShell(
    shell: FireworkShellSpec,
    cycleProgress: Float,
) {
    val ascentEnd = 0.23f
    val launchPos = Offset(size.width * shell.launchXFrac, size.height * 0.92f)
    val burstCenter = Offset(size.width * shell.burstXFrac, size.height * shell.burstYFrac)
    val minDim = size.minDimension

    if (cycleProgress < ascentEnd) {
        // Phase 1: Rising firework rocket with glowing golden tail
        val u = (cycleProgress / ascentEnd).coerceIn(0f, 1f)
        val eased = 1f - (1f - u) * (1f - u)
        val curX = launchPos.x + (burstCenter.x - launchPos.x) * eased
        val curY = launchPos.y + (burstCenter.y - launchPos.y) * eased
        val prevEased = 1f - (1f - (u - 0.14f).coerceAtLeast(0f)) * (1f - (u - 0.14f).coerceAtLeast(0f))
        val tailX = launchPos.x + (burstCenter.x - launchPos.x) * prevEased
        val tailY = launchPos.y + (burstCenter.y - launchPos.y) * prevEased

        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, BurnishedGoldBright.copy(alpha = 0.85f)),
                start = Offset(tailX, tailY),
                end = Offset(curX, curY),
            ),
            start = Offset(tailX, tailY),
            end = Offset(curX, curY),
            strokeWidth = (minDim * 0.007f).coerceIn(2f, 4.5f),
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = IvoryCardSurface.copy(alpha = 0.92f),
            radius = (minDim * 0.0085f).coerceIn(2.5f, 5.5f),
            center = Offset(curX, curY),
        )
        return
    }

    // Phase 2: Chrysanthemum burst, radial flash, gravity droop & sparkling fade
    val t = ((cycleProgress - ascentEnd) / (1f - ascentEnd)).coerceIn(0f, 1f)
    val maxRadius = minDim * shell.radiusFrac
    val dragExpansion = 1f - exp(-4.1f * t)
    val tailExpansion = 1f - exp(-4.1f * (t - 0.085f).coerceAtLeast(0f))
    val gravityDroop = maxRadius * 0.34f * t * t
    val prevGravityDroop = maxRadius * 0.34f * (t - 0.085f).coerceAtLeast(0f) * (t - 0.085f).coerceAtLeast(0f)

    // Brief warm core flash right at detonation
    if (t < 0.28f) {
        val flashAlpha = (1f - t / 0.28f) * 0.65f
        val flashRadius = maxRadius * (0.35f + t * 1.45f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    IvoryCardSurface.copy(alpha = flashAlpha),
                    shell.primaryColor.copy(alpha = flashAlpha * 0.55f),
                    Color.Transparent,
                ),
                center = burstCenter,
                radius = flashRadius.coerceAtLeast(1f),
            ),
            radius = flashRadius,
            center = burstCenter,
        )
    }

    val fade = (1f - t).let { it * it }.coerceIn(0f, 1f)
    if (fade <= 0.01f) return

    val strokeBase = (minDim * 0.0068f).coerceIn(1.8f, 4.2f)
    val sparkCount = shell.sparkCount

    // Outer primary chrysanthemum sparks
    for (i in 0 until sparkCount) {
        val angle = shell.angleSeed + (i.toFloat() / sparkCount) * TWO_PI
        val speedJitter = 0.80f + 0.32f * abs(sin(angle * 3.7f + shell.angleSeed))
        val cosA = cos(angle)
        val sinA = sin(angle)

        val distNow = maxRadius * speedJitter * dragExpansion
        val distPrev = maxRadius * speedJitter * tailExpansion

        val head = Offset(
            x = burstCenter.x + cosA * distNow,
            y = burstCenter.y + sinA * distNow + gravityDroop,
        )
        val tail = Offset(
            x = burstCenter.x + cosA * distPrev,
            y = burstCenter.y + sinA * distPrev + prevGravityDroop,
        )

        val twinkle = if (t > 0.52f) {
            0.55f + 0.45f * sin(t * 42f + i * 2.1f)
        } else 1f
        val sparkAlpha = (fade * twinkle).coerceIn(0f, 1f)
        val sparkColor = if (i % 3 == 0) shell.secondaryColor else shell.primaryColor

        drawLine(
            color = sparkColor.copy(alpha = sparkAlpha * 0.88f),
            start = tail,
            end = head,
            strokeWidth = strokeBase * (0.65f + 0.35f * fade),
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = IvoryCardSurface.copy(alpha = sparkAlpha * 0.92f),
            radius = strokeBase * 0.72f,
            center = head,
        )
    }

    // Inner golden crackle ring
    val innerCount = (sparkCount / 2).coerceAtLeast(10)
    val innerRadius = maxRadius * 0.54f * dragExpansion
    for (j in 0 until innerCount) {
        val angle = shell.angleSeed * 1.7f + (j.toFloat() / innerCount) * TWO_PI
        val cx = burstCenter.x + cos(angle) * innerRadius
        val cy = burstCenter.y + sin(angle) * innerRadius + gravityDroop * 0.75f
        val twinkle = 0.50f + 0.50f * cos(t * 36f + j * 1.9f)
        drawCircle(
            color = shell.secondaryColor.copy(alpha = (fade * twinkle * 0.85f).coerceIn(0f, 1f)),
            radius = strokeBase * 0.62f,
            center = Offset(cx, cy),
        )
    }
}

private fun DrawScope.drawConfettiPiece(
    piece: ConfettiPieceSpec,
    elapsedSec: Float,
    alphaScale: Float,
) {
    val spanY = 1.16f
    val rawY = (piece.startYOffset + elapsedSec * piece.fallSpeed) % spanY
    val yFrac = rawY - 0.08f
    val swayX = sin(elapsedSec * piece.swayFrequency + piece.swayPhase) * piece.swayAmplitudeFrac
    val xPos = ((piece.startXFrac + swayX + 1f) % 1f) * size.width
    val yPos = yFrac * size.height

    val edgeFade = when {
        yFrac < 0.04f -> ((yFrac + 0.08f) / 0.12f).coerceIn(0f, 1f)
        yFrac > 0.90f -> ((1.08f - yFrac) / 0.18f).coerceIn(0f, 1f)
        else -> 1f
    }
    val alpha = (edgeFade * 0.88f * alphaScale).coerceIn(0f, 1f)
    if (alpha <= 0.02f) return

    val minDim = size.minDimension
    val w = (minDim * piece.widthDpFrac).coerceIn(6f, 16f)
    val h = (minDim * piece.heightDpFrac).coerceIn(4f, 12f)
    val flutterScale = (0.28f + 0.72f * abs(cos(elapsedSec * piece.tumbleSpeedRad + piece.tumblePhase)))
    val rotationDeg = (elapsedSec * piece.rotationSpeedDeg) % 360f
    val drawColor = piece.color.copy(alpha = alpha)

    withTransform({
        translate(left = xPos, top = yPos)
        rotate(degrees = rotationDeg, pivot = Offset.Zero)
        scale(scaleX = 1f, scaleY = flutterScale, pivot = Offset.Zero)
    }) {
        when (piece.shapeKind) {
            0 -> {
                // Festive foil ribbon rectangle
                drawRect(
                    color = drawColor,
                    topLeft = Offset(-w / 2f, -h / 2f),
                    size = Size(w, h),
                )
            }
            1 -> {
                // Lucky Chinatown diamond
                val path = Path().apply {
                    moveTo(0f, -w * 0.55f)
                    lineTo(w * 0.42f, 0f)
                    lineTo(0f, w * 0.55f)
                    lineTo(-w * 0.42f, 0f)
                    close()
                }
                drawPath(path = path, color = drawColor)
            }
            else -> {
                // Shimmering gold coin confetti dot
                drawCircle(
                    color = drawColor,
                    radius = (w * 0.34f).coerceAtLeast(3f),
                    center = Offset.Zero,
                )
            }
        }
    }
}
