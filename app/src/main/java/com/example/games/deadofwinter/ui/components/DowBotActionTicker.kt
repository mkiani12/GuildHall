package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.ImperialJade
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.model.DowBotActionNotice
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.viewmodel.DowBotPacing
import kotlinx.coroutines.delay

/**
 * Tick-by-tick narration of bot actions for a lone human in pass-and-play.
 *
 * The bots resolve quickly, so each accepted bot action leaves a small parchment
 * note behind ("✓ Arash · Search — Grocery Store") that auto-clears after the
 * pacing beat for that action, or on tap, with a counter for anything still
 * queued behind it. One notice is queued per accepted bot action.
 */
@Composable
fun DowBotActionTicker(
    notice: DowBotActionNotice,
    queuedCount: Int,
    strings: DowStrings,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Time the notice stays up before advancing. The host passes the pacing beat
     * recorded for this exact bot action; the default keeps standalone previews readable.
     */
    autoAdvanceMs: Long = DowBotPacing.BASE_BEAT_MS,
) {
    var appeared by remember(notice.id) { mutableStateOf(false) }
    LaunchedEffect(notice.id) {
        appeared = true
        delay(autoAdvanceMs)
        onDismiss()
    }

    AnimatedVisibility(
        visible = appeared,
        enter = fadeIn(tween(durationMillis = 160, easing = DowMotionEaseOut)) +
            scaleIn(initialScale = 0.96f, animationSpec = tween(durationMillis = 160, easing = DowMotionEaseOut)),
        exit = fadeOut(tween(durationMillis = 120, easing = DowMotionEaseOut)),
        modifier = modifier,
    ) {
        Surface(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            color = DeadOfWinterPalette.SnowdriftPaper,
            border = BorderStroke(1.4.dp, BurnishedGold),
            shadowElevation = 8.dp,
            modifier = Modifier
                .widthIn(max = 340.dp)
                .testTag("dow_bot_action_ticker"),
        ) {
            Column {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier.size(30.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ImperialJade.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ImperialJade),
                            modifier = Modifier.size(28.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = strings.t("Done", "انجام شد"),
                                    tint = ImperialJade,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .testTag("dow_bot_action_tick_icon"),
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = "${notice.playerName} · ${strings.t(notice.labelEn, notice.labelFa)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = DeadOfWinterPalette.WeatheredInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val detail = strings.t(notice.detailEn, notice.detailFa)
                        if (detail.isNotBlank()) {
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = DeadOfWinterPalette.WeatheredInkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (queuedCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = DeadOfWinterPalette.CrossroadsHeaderAmber.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, DeadOfWinterPalette.CrossroadsHeaderAmber),
                        ) {
                            Text(
                                text = strings.t("+$queuedCount", "+${strings.digit(queuedCount)}"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = DeadOfWinterPalette.CrossroadsHeaderAmber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                DowBotActionVignette(notice, strings)
            }
        }
    }
}
