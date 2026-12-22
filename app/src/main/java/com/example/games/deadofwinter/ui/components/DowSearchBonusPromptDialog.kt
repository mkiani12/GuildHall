package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Optional once-per-round search specialist prompt. The player can choose whether to spend
 * the bonus on this search or save it for a later search this round.
 */
@Composable
fun DowSearchBonusPromptDialog(
    survivorName: String,
    abilityLabel: String,
    extraCards: Int,
    strings: DowStrings,
    onUseBonus: () -> Unit,
    onSaveBonus: () -> Unit,
    onDismiss: () -> Unit,
) {
    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        dismissOnBackPress = true,
        dismissOnClickOutside = false,
        applySafeDrawingPadding = false,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.68f))
                .testTag("dow_search_bonus_overlay"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 430.dp)
                    .padding(horizontal = 18.dp)
                    .testTag("dow_search_bonus_dialog"),
                shape = RoundedCornerShape(18.dp),
                color = DeadOfWinterPalette.SnowdriftPaper,
                border = BorderStroke(2.dp, BurnishedGold),
                shadowElevation = 18.dp,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = strings.t(
                            "$survivorName — use search ability?",
                            "$survivorName — استفاده از توانایی جست‌وجو؟",
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = DeadOfWinterPalette.WeatheredInk,
                    )
                    Text(
                        text = strings.t(
                            "$abilityLabel can reveal ${strings.digit(extraCards)} additional card(s). Use it once this round — you may save it for a later search instead.",
                            "$abilityLabel می‌تواند ${strings.digit(extraCards)} کارت اضافه را نشان دهد. این توانایی هر دور یک بار است و می‌توانید آن را برای جست‌وجوی بعدی نگه دارید.",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DeadOfWinterPalette.WeatheredInk,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onSaveBonus,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dow_search_bonus_save"),
                        ) {
                            Text(strings.t("Search normally", "جست‌وجوی عادی"))
                        }
                        Button(
                            onClick = onUseBonus,
                            colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dow_search_bonus_use"),
                        ) {
                            Text(strings.t("Use ability (+${strings.digit(extraCards)})", "استفاده (+${strings.digit(extraCards)})"), maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dow_search_bonus_cancel"),
                    ) {
                        Text(strings.cancel)
                    }
                }
            }
        }
    }
}
