package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
 * Multi-select picker for abilities that reroll more than one action die.
 *
 * James Meyers ("reroll 1 or more of your unused action dice") cannot be expressed by the
 * single-die tray selection, so his ability opens this sheet: tap any number of unspent dice,
 * then confirm. The engine keeps the second result; nothing here rerolls twice or undoes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowAbilityDicePickerDialog(
    survivorName: String,
    dice: List<Int>,
    selectedIndices: List<Int>,
    strings: DowStrings,
    onToggleDie: (Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    requiredCount: Int? = null,
    titleOverride: String? = null,
    instructionOverride: String? = null,
) {
    val selected = selectedIndices.toSet()
    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        dismissOnBackPress = true,
        dismissOnClickOutside = true,
        applySafeDrawingPadding = false,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.62f))
                .clickable { onDismiss() }
                .testTag("dow_ability_dice_overlay"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .clickable(enabled = false) {}
                    .testTag("dow_ability_dice_picker"),
                shape = RoundedCornerShape(20.dp),
                color = DeadOfWinterPalette.SnowdriftPaper,
                border = BorderStroke(2.dp, BurnishedGold),
                shadowElevation = 18.dp,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BurnishedGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, BurnishedGold),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = titleOverride ?: strings.t("Reroll action dice", "دوباره‌ریختن تاس‌های اقدام"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = DeadOfWinterPalette.WeatheredInk,
                            )
                            Text(
                                text = if (requiredCount != null) {
                                    "$survivorName · " + strings.t(
                                        "choose exactly ${strings.digit(requiredCount)} unused dice",
                                        "دقیقاً ${strings.digit(requiredCount)} تاس استفاده‌نشده را انتخاب کنید",
                                    )
                                } else {
                                    "$survivorName · " +
                                        strings.t("choose one or more unused dice", "یک یا چند تاس استفاده‌نشده را انتخاب کنید")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = DeadOfWinterPalette.WeatheredInkMuted,
                            )
                        }
                    }

                    Text(
                        text = instructionOverride ?: strings.t(
                            "The chosen dice are rerolled together and you must keep the second result.",
                            "تاس‌های انتخاب‌شده با هم دوباره ریخته می‌شوند و باید نتیجه دوم را نگه دارید.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = DeadOfWinterPalette.WeatheredInk,
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        dice.forEachIndexed { index, value ->
                            DowPhysicalActionDie(
                                value = value,
                                selected = index in selected,
                                testTagName = "dow_ability_die_$index",
                                onClick = { onToggleDie(index) },
                            )
                        }
                    }

                    Text(
                        text = strings.t(
                            "${strings.digit(selected.size)} of ${strings.digit(dice.size)} dice selected",
                            "${strings.digit(selected.size)} از ${strings.digit(dice.size)} تاس انتخاب شده",
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                        modifier = Modifier.testTag("dow_ability_dice_count"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dow_ability_dice_cancel"),
                        ) {
                            Text(strings.cancel)
                        }
                        Button(
                            onClick = onConfirm,
                            enabled = if (requiredCount != null) selected.size == requiredCount else selected.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dow_ability_dice_confirm"),
                        ) {
                            Text(
                                text = if (requiredCount != null) {
                                    strings.t(
                                        "Spend ${strings.digit(selected.size)}",
                                        "خرج ${strings.digit(selected.size)}",
                                    )
                                } else {
                                    strings.t(
                                        "Reroll ${strings.digit(selected.size)}",
                                        "دوباره‌ریزی ${strings.digit(selected.size)}",
                                    )
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
