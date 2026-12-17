package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Mandatory card chooser for survivor abilities that spend an item card from hand
 * (e.g. Chemist Edward White spending a Medicine card, Cole Winters discarding a card,
 * Ruckus Burley discarding Junk). The game never silently picks a card when the hand has
 * multiple eligible options.
 */
@Composable
fun DowAbilityCardPickerDialog(
    survivorName: String,
    requiredKind: DowItemKind?,
    cards: List<DowItemDef>,
    strings: DowStrings,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val kindLabel = when (requiredKind) {
        DowItemKind.MEDICINE -> strings.t("Medicine", "دارو")
        DowItemKind.JUNK -> strings.t("Junk", "آشغال")
        else -> strings.t("item", "کالا")
    }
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
                .testTag("dow_ability_card_picker"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .fillMaxHeight(0.9f)
                    .padding(horizontal = 16.dp)
                    .testTag("dow_ability_card_picker_dialog"),
                shape = RoundedCornerShape(18.dp),
                color = DeadOfWinterPalette.SnowdriftPaper,
                border = BorderStroke(2.dp, BurnishedGold),
                shadowElevation = 18.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Text(
                        text = strings.t(
                            "$survivorName — choose a $kindLabel card",
                            "$survivorName — یک کارت $kindLabel انتخاب کنید",
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = DeadOfWinterPalette.WeatheredInk,
                    )
                    Text(
                        text = strings.t(
                            "Choose which card from your hand this ability uses. The chosen card is spent without triggering its own effect.",
                            "انتخاب کنید این توانایی کدام کارت دست شما را مصرف کند. کارت انتخاب‌شده بدون اجرای اثر خودش مصرف می‌شود.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        cards.forEach { item ->
                            val name = if (strings.isPersian) item.nameFa else item.name
                            val text = if (strings.isPersian) item.textFa.ifBlank { item.equipTextFa } else item.text.ifBlank { item.equipText }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPick(item.id) }
                                    .testTag("dow_ability_card_option_${item.id}"),
                            ) {
                                DowFramedCardArtBanner(
                                    artRes = DowCardArtCatalog.itemArtworkRes(item),
                                    contentDescription = name,
                                    height = 64.dp,
                                    cornerRadius = 10.dp,
                                    borderColor = BurnishedGold.copy(alpha = 0.4f),
                                    tintGlaze = DowCardArtCatalog.itemTintColor(item.kind),
                                    scrimAlpha = 0.35f,
                                    modifier = Modifier.padding(top = 0.dp),
                                    overlayContent = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.34f))
                                                .padding(8.dp),
                                            contentAlignment = Alignment.BottomStart,
                                        ) {
                                            Text(
                                                text = name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                                color = DeadOfWinterPalette.SnowdriftPaper,
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .testTag("dow_ability_card_cancel"),
                        ) {
                            Text(strings.t("Cancel", "انصراف"))
                        }
                        Button(
                            onClick = { cards.firstOrNull()?.let { onPick(it.id) } },
                            enabled = cards.size == 1,
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = ImperialJade),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .testTag("dow_ability_card_single_confirm"),
                        ) {
                            Text(strings.t("Use the only card", "استفاده از تنها کارت"), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
