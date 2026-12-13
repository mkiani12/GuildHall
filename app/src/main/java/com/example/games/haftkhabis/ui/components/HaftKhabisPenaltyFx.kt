package com.example.games.haftkhabis.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.theme.HaftKhabisPalette
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.ShelemPalette
import com.example.games.haftkhabis.model.HaftKhabisEventKind
import com.example.games.haftkhabis.model.HaftKhabisMatchState
import com.example.games.haftkhabis.ui.HaftKhabisStringBundle
import com.example.games.haftkhabis.viewmodel.HaftKhabisDramaticCue
import com.example.games.shelem.ui.components.HumanCardThrowEasing
import com.example.games.shelem.ui.components.ShelemCardBack
import com.example.games.shelem.ui.components.computeCurvedTossPose
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Returns a brief damped tabletop micro-shake offset when heavy Haft Khabis penalty events hit
 * (Evil 7 stack/draw, Card 2 targeted hit, Tak-Kart catch).
 */
@Composable
fun rememberTableImpactShakeOffset(cue: HaftKhabisDramaticCue?): Offset {
    val density = LocalDensity.current
    val shakeAnim = remember(cue?.id) { Animatable(0f) }

    val isHeavyImpact = when (cue?.event?.kind) {
        HaftKhabisEventKind.SEVEN_STACKED,
        HaftKhabisEventKind.SEVEN_PENALTY_DRAWN,
        HaftKhabisEventKind.TWO_TARGETED,
        HaftKhabisEventKind.TAK_KART_CAUGHT,
        -> true
        else -> false
    }

    LaunchedEffect(cue?.id) {
        if (isHeavyImpact) {
            shakeAnim.snapTo(0f)
            shakeAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = LinearEasing),
            )
        }
    }

    if (!isHeavyImpact || shakeAnim.value <= 0f || shakeAnim.value >= 1f) {
        return Offset.Zero
    }
    val p = shakeAnim.value
    val damping = (1f - p).toDouble().pow(1.8).toFloat()
    val ampPx = with(density) { 5.5.dp.toPx() } * damping
    val x = sin(p * 6f * PI).toFloat() * ampPx
    val y = cos(p * 4.5f * PI).toFloat() * (ampPx * 0.55f)
    return Offset(x, y)
}

/**
 * Dramatic non-blocking Haft Khabis tabletop penalty FX layer:
 * - Color-coded radial shockwave rings & burst ember sparks on Evil 7, Card 2, Ace Skip, 10 Reverse,
 *   Tak-Kart Catch, 8 Bonus, and Wild Jack.
 * - Glowing targeted strike arc on Card 2, prohibition slash on Ace Skip, and dual orbital
 *   direction arrows on 10 Reverse.
 * - Staggered flying face-down penalty cards arcing from the Draw Stock into the penalized seat's
 *   edge hand on Evil 7 draw, Card 2 hit, and Tak-Kart Catch!
 * - Floating impact callout pill popping upward from the hit point.
 */
@Composable
fun HaftKhabisPenaltyFxOverlay(
    cue: HaftKhabisDramaticCue?,
    state: HaftKhabisMatchState,
    seatAnchors: Map<Int, Offset>,
    stockCenter: Offset,
    discardCenter: Offset,
    deckSkin: ShelemDeckSkin,
    strings: HaftKhabisStringBundle,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    if (cue == null || cue.event.kind == HaftKhabisEventKind.NONE || cue.event.kind == HaftKhabisEventKind.STOCK_RESHUFFLED) {
        return
    }

    val fxSpec = when (cue.event.kind) {
        HaftKhabisEventKind.SEVEN_STACKED -> FxPaletteSpec(
            primary = HaftKhabisPalette.SevenPenaltyAccent,
            secondary = ShelemPalette.FiligreeGoldBright,
            badgeBg = HaftKhabisPalette.SevenPenaltyBg,
            callout = if (strings.isPersian) "۷ خبیث +${strings.digits(cue.event.detailValue)}!" else "EVIL 7 +${cue.event.detailValue}!",
        )
        HaftKhabisEventKind.SEVEN_PENALTY_DRAWN -> FxPaletteSpec(
            primary = HaftKhabisPalette.SevenPenaltyAccent,
            secondary = ShelemPalette.FiligreeGoldBright,
            badgeBg = HaftKhabisPalette.SevenPenaltyBg,
            callout = "+${strings.digits(cue.event.detailValue.coerceAtLeast(2))}!",
        )
        HaftKhabisEventKind.TWO_TARGETED -> FxPaletteSpec(
            primary = HaftKhabisPalette.TwoTargetAccent,
            secondary = ShelemPalette.LegalGlowGold,
            badgeBg = HaftKhabisPalette.TwoTargetBg,
            callout = if (strings.isPersian) "کارت ۲ (+۱)" else "CARD 2 (+1)",
        )
        HaftKhabisEventKind.ACE_SKIPPED -> FxPaletteSpec(
            primary = HaftKhabisPalette.AceSkipAccent,
            secondary = ShelemPalette.FiligreeGoldBright,
            badgeBg = HaftKhabisPalette.AceSkipBg,
            callout = if (strings.isPersian) "پرش نوبت!" else "SKIPPED!",
        )
        HaftKhabisEventKind.TEN_REVERSED -> FxPaletteSpec(
            primary = HaftKhabisPalette.TenReverseAccent,
            secondary = ShelemPalette.FiligreeGoldBright,
            badgeBg = HaftKhabisPalette.TenReverseBg,
            callout = if (state.isClockwise) {
                if (strings.isPersian) "↻ تغییر جهت" else "↻ REVERSED"
            } else {
                if (strings.isPersian) "↺ تغییر جهت" else "↺ REVERSED"
            },
        )
        HaftKhabisEventKind.TAK_KART_CAUGHT -> FxPaletteSpec(
            primary = HaftKhabisPalette.TakKartCatchAccent,
            secondary = HaftKhabisPalette.SevenPenaltyAccent,
            badgeBg = HaftKhabisPalette.TakKartCatchBg,
            callout = if (strings.isPersian) "مچ‌گیری +۲!" else "CAUGHT +2!",
        )
        HaftKhabisEventKind.EIGHT_BONUS -> FxPaletteSpec(
            primary = HaftKhabisPalette.EightBonusAccent,
            secondary = ShelemPalette.FiligreeGoldBright,
            badgeBg = HaftKhabisPalette.EightBonusBg,
            callout = if (strings.isPersian) "جایزه ۸ ★" else "8 BONUS ★",
        )
        HaftKhabisEventKind.JACK_SUIT_CHANGED -> {
            val suit = cue.event.chosenSuit ?: state.activeSuit
            FxPaletteSpec(
                primary = HaftKhabisPalette.JackWildAccent,
                secondary = ShelemPalette.FiligreeGoldBright,
                badgeBg = HaftKhabisPalette.JackWildBg,
                callout = "${suit.symbol} ${strings.suitName(suit)}",
            )
        }
        HaftKhabisEventKind.TAK_KART_DECLARED -> FxPaletteSpec(
            primary = HaftKhabisPalette.TakKartSafeAccent,
            secondary = ShelemPalette.FiligreeGoldBright,
            badgeBg = HaftKhabisPalette.TakKartSafeBg,
            callout = if (strings.isPersian) "تک‌کارت!" else "TAK-KART!",
        )
        HaftKhabisEventKind.STOCK_RESHUFFLED,
        HaftKhabisEventKind.NONE,
        -> return
    }

    key(cue.id) {
        HaftKhabisPenaltyFxBurst(
            cue = cue,
            fxSpec = fxSpec,
            state = state,
            seatAnchors = seatAnchors,
            stockCenter = stockCenter,
            discardCenter = discardCenter,
            deckSkin = deckSkin,
            compact = compact,
            modifier = modifier,
        )
    }
}

@Composable
private fun HaftKhabisPenaltyFxBurst(
    cue: HaftKhabisDramaticCue,
    fxSpec: FxPaletteSpec,
    state: HaftKhabisMatchState,
    seatAnchors: Map<Int, Offset>,
    stockCenter: Offset,
    discardCenter: Offset,
    deckSkin: ShelemDeckSkin,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val ev = cue.event
    val density = LocalDensity.current
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(cue.id) {
        burstProgress.snapTo(0f)
        burstProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
        )
    }

    val p = burstProgress.value
    if (p >= 0.995f) return

    val actorAnchor = ev.actorSeat?.let { seatAnchors[it] } ?: discardCenter
    val targetAnchor = ev.targetSeat?.let { seatAnchors[it] } ?: actorAnchor

    val focalCenter = when (ev.kind) {
        HaftKhabisEventKind.SEVEN_PENALTY_DRAWN -> actorAnchor
        HaftKhabisEventKind.TWO_TARGETED,
        HaftKhabisEventKind.ACE_SKIPPED,
        HaftKhabisEventKind.TAK_KART_CAUGHT,
        -> targetAnchor
        HaftKhabisEventKind.TAK_KART_DECLARED -> actorAnchor
        else -> discardCenter
    }

    val primaryColor = fxSpec.primary
    val secondaryColor = fxSpec.secondary
    val badgeBg = fxSpec.badgeBg
    val calloutText = fxSpec.callout

    // Flying penalty cards specification (Stock -> Penalized Player's Edge Hand)
    val (flyingCardCount, flyingTarget) = when (ev.kind) {
        HaftKhabisEventKind.SEVEN_PENALTY_DRAWN -> ev.detailValue.coerceIn(2, 6) to actorAnchor
        HaftKhabisEventKind.TWO_TARGETED -> 1 to targetAnchor
        HaftKhabisEventKind.TAK_KART_CAUGHT -> 2 to targetAnchor
        else -> 0 to Offset.Zero
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("haft_khabis_penalty_fx_overlay"),
    ) {
            // 1. Shockwave Rings, Ember Sparks & Special Event Glyphs (Zero tap blocking)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxRingR = if (compact) 76.dp.toPx() else 96.dp.toPx()
                val ringFade = (1f - p).coerceIn(0f, 1f)

                // Outer shockwave ring
                drawCircle(
                    color = primaryColor.copy(alpha = ringFade * 0.72f),
                    radius = (14.dp.toPx() + maxRingR * p),
                    center = focalCenter,
                    style = Stroke(width = (3.6.dp.toPx() * (1f - 0.55f * p)).coerceAtLeast(1f)),
                )

                // Secondary delayed inner wave
                val p2 = ((p - 0.14f) / 0.86f).coerceIn(0f, 1f)
                if (p2 > 0f) {
                    drawCircle(
                        color = secondaryColor.copy(alpha = (1f - p2) * 0.58f),
                        radius = (10.dp.toPx() + maxRingR * 0.76f * p2),
                        center = focalCenter,
                        style = Stroke(width = (2.2.dp.toPx() * (1f - 0.5f * p2)).coerceAtLeast(1f)),
                    )
                }

                // Soft glowing aura flash at focal point
                val flashAlpha = (1f - (p * 2.2f).coerceIn(0f, 1f)) * 0.34f
                if (flashAlpha > 0.01f) {
                    drawCircle(
                        color = primaryColor.copy(alpha = flashAlpha),
                        radius = maxRingR * 0.52f * (0.4f + p),
                        center = focalCenter,
                    )
                }

                // 14 radiant ember sparks bursting outward
                val emberCount = 14
                for (i in 0 until emberCount) {
                    val angle = (i.toDouble() / emberCount.toDouble()) * 2.0 * PI + (if (i % 2 == 0) 0.15 else -0.15)
                    val speed = if (i % 3 == 0) 1.15f else if (i % 2 == 0) 0.92f else 0.75f
                    val dist = (12.dp.toPx() + maxRingR * 0.96f * p * speed)
                    val ex = focalCenter.x + cos(angle).toFloat() * dist
                    val ey = focalCenter.y + sin(angle).toFloat() * dist
                    val emberR = (if (i % 2 == 0) 3.4.dp.toPx() else 2.3.dp.toPx()) * (1f - 0.65f * p)
                    drawCircle(
                        color = (if (i % 2 == 0) primaryColor else secondaryColor).copy(alpha = ringFade * 0.92f),
                        radius = emberR.coerceAtLeast(0.8f),
                        center = Offset(ex, ey),
                    )
                }

                // Card 2 Targeted Energy Strike Beam (Actor -> Target)
                if (ev.kind == HaftKhabisEventKind.TWO_TARGETED) {
                    val beamFade = (1f - ((p - 0.45f) / 0.55f).coerceIn(0f, 1f))
                    val mid = Offset(
                        (actorAnchor.x + targetAnchor.x) * 0.5f,
                        (actorAnchor.y + targetAnchor.y) * 0.5f - 28.dp.toPx(),
                    )
                    val path = Path().apply {
                        moveTo(actorAnchor.x, actorAnchor.y)
                        quadraticTo(mid.x, mid.y, targetAnchor.x, targetAnchor.y)
                    }
                    drawPath(
                        path = path,
                        color = primaryColor.copy(alpha = beamFade * 0.78f),
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), phase = -p * 90f),
                        ),
                    )
                    val bt = (p * 1.65f).coerceIn(0f, 1f)
                    val bi = 1f - bt
                    val sparkX = bi * bi * actorAnchor.x + 2f * bi * bt * mid.x + bt * bt * targetAnchor.x
                    val sparkY = bi * bi * actorAnchor.y + 2f * bi * bt * mid.y + bt * bt * targetAnchor.y
                    drawCircle(
                        color = secondaryColor.copy(alpha = beamFade),
                        radius = 6.dp.toPx(),
                        center = Offset(sparkX, sparkY),
                    )
                }

                // Ace Skip Prohibition Slash Pulse over skipped seat
                if (ev.kind == HaftKhabisEventKind.ACE_SKIPPED) {
                    val slashR = if (compact) 22.dp.toPx() else 28.dp.toPx()
                    val slashScale = (0.75f + 0.35f * sin(PI * p.coerceAtMost(0.8f)).toFloat())
                    val r = slashR * slashScale
                    drawCircle(
                        color = primaryColor.copy(alpha = ringFade * 0.92f),
                        radius = r,
                        center = focalCenter,
                        style = Stroke(width = 3.2.dp.toPx()),
                    )
                    val d = r * 0.68f
                    drawLine(
                        color = primaryColor.copy(alpha = ringFade * 0.95f),
                        start = Offset(focalCenter.x - d, focalCenter.y - d),
                        end = Offset(focalCenter.x + d, focalCenter.y + d),
                        strokeWidth = 3.4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // 10 Reverse Dual Swirling Orbital Arcs around center
                if (ev.kind == HaftKhabisEventKind.TEN_REVERSED) {
                    val dirSign = if (state.isClockwise) 1f else -1f
                    val orbitR = if (compact) 48.dp.toPx() else 60.dp.toPx()
                    val spinBase = p * 220f * dirSign
                    for (k in 0..1) {
                        val startAngle = spinBase + k * 180f
                        drawArc(
                            color = (if (k == 0) primaryColor else secondaryColor).copy(alpha = ringFade * 0.90f),
                            startAngle = startAngle,
                            sweepAngle = 115f * dirSign,
                            useCenter = false,
                            topLeft = Offset(discardCenter.x - orbitR, discardCenter.y - orbitR),
                            size = Size(orbitR * 2f, orbitR * 2f),
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
            }

            // 2. Staggered Flying Penalty Cards (Stock Pile -> Penalized Player's Edge Hand)
            if (flyingCardCount > 0) {
                val flyCardW = if (compact) 26.dp else 32.dp
                val flyCardH = if (compact) 38.dp else 46.dp
                val flyCardWPx = with(density) { flyCardW.toPx() }
                val flyCardHPx = with(density) { flyCardH.toPx() }

                val halfFlyW = flyCardWPx / 2f
                val halfFlyH = flyCardHPx / 2f
                for (idx in 0 until flyingCardCount) {
                    key("${cue.id}_fly_$idx") {
                        val flyProgress = remember { Animatable(0f) }
                        LaunchedEffect(Unit) {
                            delay(idx * 65L)
                            flyProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 380, easing = HumanCardThrowEasing),
                            )
                        }
                        val spinSign = if (idx % 2 == 0) 1f else -1f
                        Box(
                            modifier = Modifier
                                .zIndex(34f + idx)
                                .graphicsLayer {
                                    val fp = flyProgress.value
                                    if (fp <= 0.005f || fp >= 0.995f) {
                                        alpha = 0f
                                    } else {
                                        val pose = computeCurvedTossPose(
                                            startX = stockCenter.x,
                                            startY = stockCenter.y,
                                            landX = flyingTarget.x,
                                            landY = flyingTarget.y,
                                            progress = fp,
                                            finalAngleDeg = spinSign * 14f,
                                            spinSign = spinSign,
                                        )
                                        val arrivalFade = (1f - ((fp - 0.72f) / 0.28f).coerceIn(0f, 1f))
                                        translationX = pose.x - halfFlyW
                                        translationY = pose.y - halfFlyH
                                        scaleX = pose.scale
                                        scaleY = pose.scale
                                        rotationZ = pose.rotationDeg
                                        alpha = (pose.alpha * arrivalFade).coerceIn(0f, 1f)
                                    }
                                }
                                .testTag("haft_khabis_penalty_flying_card_$idx"),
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

            // 3. Bold Floating Impact Callout Badge
            val popScale = if (p < 0.22f) {
                0.65f + (p / 0.22f) * 0.48f
            } else {
                1.13f - ((p - 0.22f) / 0.78f) * 0.18f
            }
            val floatUpPx = with(density) { (p * 34f).dp.toPx() }
            val badgeAlpha = (1f - ((p - 0.62f) / 0.38f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
            if (badgeAlpha > 0.02f) {
                val badgeHalfW = with(density) { 52.dp.toPx() }
                val badgeHalfH = with(density) { 16.dp.toPx() }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg,
                    border = BorderStroke(1.6.dp, primaryColor),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (focalCenter.x - badgeHalfW).roundToInt(),
                                (focalCenter.y - badgeHalfH - floatUpPx).roundToInt(),
                            )
                        }
                        .zIndex(38f)
                        .graphicsLayer {
                            scaleX = popScale
                            scaleY = popScale
                            alpha = badgeAlpha
                        }
                        .testTag("haft_khabis_penalty_callout"),
                ) {
                    Text(
                        text = calloutText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = if (compact) 11.sp else 12.5.sp,
                            fontWeight = FontWeight.Black,
                        ),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
        }
}

private data class FxPaletteSpec(
    val primary: Color,
    val secondary: Color,
    val badgeBg: Color,
    val callout: String,
)
