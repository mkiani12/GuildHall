package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.ui.DowStrings
import kotlinx.coroutines.delay

/**
 * Board-state beats worth a screen-space stamp over the fullscreen table: colony gauges, the
 * crisis, the dead at the doors and the crossroads deck. The kind picks the glyph and pigment;
 * the sign of [DowBoardFxEvent.delta] colors the number, never the label.
 */
enum class DowBoardFxKind { MORALE, FOOD, WASTE, CRISIS, ZOMBIES, VERDICT, CROSSROADS }

/** One transient beat. [id] must be unique per occurrence so the layer replays a repeated kind. */
data class DowBoardFxEvent(
    val id: Long,
    val kind: DowBoardFxKind,
    val labelEn: String,
    val labelFa: String,
    val delta: Int = 0,
)

private const val FX_IN_MS = 160
private const val FX_OUT_MS = 160
private const val FX_HOLD_MS = 800L
private const val FX_STATIC_HOLD_MS = 900L
private const val FX_SLIDE_DP = 12f
private const val FX_BANNER_IN_MS = 180
private const val FX_BANNER_OUT_MS = 140

private fun fxGlyph(kind: DowBoardFxKind): DowBoardGlyphKind = when (kind) {
    DowBoardFxKind.MORALE -> DowBoardGlyphKind.HEART
    DowBoardFxKind.FOOD -> DowBoardGlyphKind.TIN
    DowBoardFxKind.WASTE -> DowBoardGlyphKind.TRASH
    DowBoardFxKind.CRISIS -> DowBoardGlyphKind.BOOK
    DowBoardFxKind.ZOMBIES -> DowBoardGlyphKind.CROSS
    DowBoardFxKind.VERDICT -> DowBoardGlyphKind.SHIELD
    DowBoardFxKind.CROSSROADS -> DowBoardGlyphKind.RADIO
}

private fun fxAccent(kind: DowBoardFxKind): Color = when (kind) {
    DowBoardFxKind.MORALE -> DeadOfWinterPalette.MoraleHeart
    DowBoardFxKind.FOOD -> DeadOfWinterPalette.SymbolFood
    DowBoardFxKind.WASTE -> DeadOfWinterPalette.SymbolJunk
    DowBoardFxKind.CRISIS -> DeadOfWinterPalette.BetrayerCrimson
    DowBoardFxKind.ZOMBIES -> DeadOfWinterPalette.BiohazardCrimson
    DowBoardFxKind.VERDICT -> DeadOfWinterPalette.ExposureDieGold
    DowBoardFxKind.CROSSROADS -> DeadOfWinterPalette.NoiseAmber
}

/** Positive jade, negative crimson, neutral bone — sign is the only thing color carries here. */
private fun fxDeltaColor(delta: Int): Color = when {
    delta > 0 -> DeadOfWinterPalette.MoraleSafeJade
    delta < 0 -> DeadOfWinterPalette.BiohazardCrimson
    else -> DeadOfWinterPalette.SnowdriftPaper
}

private fun localizedLabel(strings: DowStrings, en: String, fa: String): String =
    (if (strings.isPersian) fa else en).ifBlank { if (strings.isPersian) en else fa }

/**
 * One cinematic pill at the top center of the layer, below the status bar. It never handles
 * pointer input: taps fall through to the board. [event] is keyed by id, so a new beat replaces
 * the current one mid-flight and an identical kind replays; [onFinished] fires once the beat has
 * played (or after the static hold when [animationsEnabled] is off).
 */
@Composable
fun DowBoardEventFxLayer(
    event: DowBoardFxEvent?,
    strings: DowStrings,
    animationsEnabled: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fx = event ?: return
    val currentEnabled by rememberUpdatedState(animationsEnabled)
    val currentOnFinished by rememberUpdatedState(onFinished)
    val progress = remember(fx.id) { Animatable(0f) }

    LaunchedEffect(fx.id) {
        if (!currentEnabled) {
            progress.snapTo(1f)
            delay(FX_STATIC_HOLD_MS)
            currentOnFinished()
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = FX_IN_MS, easing = FastOutSlowInEasing))
        delay(FX_HOLD_MS)
        progress.animateTo(2f, tween(durationMillis = FX_OUT_MS, easing = FastOutSlowInEasing))
        currentOnFinished()
    }

    val p = progress.value
    val entrance = p.coerceIn(0f, 1f)
    val shown = (if (p <= 1f) entrance else 2f - p).coerceIn(0f, 1f)
    val lift = (-(1f - entrance) * FX_SLIDE_DP).dp
    val accent = fxAccent(fx.kind)
    val label = localizedLabel(strings, fx.labelEn, fx.labelFa)
    val deltaColor = fxDeltaColor(fx.delta)

    Box(
        modifier = modifier.testTag("dow_board_fx_layer"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = DeadOfWinterPalette.WeatheredCardDark.copy(alpha = 0.94f),
            border = BorderStroke(1.4.dp, accent.copy(alpha = 0.85f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .offset(y = lift)
                .alpha(shown)
                .testTag("dow_board_fx_${fx.kind.name.lowercase()}")
                .semantics(mergeDescendants = true) { contentDescription = label },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    drawBoardGlyph(fxGlyph(fx.kind), accent)
                }
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    maxLines = 2,
                )
                if (fx.delta != 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = deltaColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, deltaColor.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = strings.signed(fx.delta),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = deltaColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Gold-ruled crossroads announcement at the top center. It fades and settles from above with the
 * card title; it owns no pointer input, so the board underneath stays live. The tag exists only
 * while the banner is on screen.
 */
@Composable
fun DowBoardCrossroadsBanner(
    textEn: String,
    textFa: String,
    strings: DowStrings,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    val gold = DeadOfWinterPalette.ExposureDieGold
    val title = localizedLabel(strings, textEn, textFa)

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(FX_BANNER_IN_MS)) +
                slideInVertically(
                    animationSpec = tween(FX_BANNER_IN_MS, easing = FastOutSlowInEasing),
                    initialOffsetY = { -it / 2 },
                ),
            exit = fadeOut(tween(FX_BANNER_OUT_MS)) +
                slideOutVertically(
                    animationSpec = tween(FX_BANNER_OUT_MS, easing = FastOutSlowInEasing),
                    targetOffsetY = { -it / 2 },
                ),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.92f),
                border = BorderStroke(1.2.dp, gold.copy(alpha = 0.8f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("dow_board_crossroads_banner")
                    .semantics(mergeDescendants = true) {},
            ) {
                Column {
                    GoldRule(gold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Canvas(modifier = Modifier.size(16.dp)) {
                            drawBoardGlyph(DowBoardGlyphKind.RADIO, gold)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = strings.crossroads,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = gold,
                            )
                            Text(
                                text = title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeadOfWinterPalette.SnowdriftPaper,
                                maxLines = 2,
                            )
                        }
                    }
                    GoldRule(gold)
                }
            }
        }
    }
}

@Composable
private fun GoldRule(gold: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(gold.copy(alpha = 0.7f)),
    )
}
