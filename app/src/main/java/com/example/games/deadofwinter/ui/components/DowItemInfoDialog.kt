package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Read-only dossier for one item card.
 *
 * Equipped gear leaves the hand, so this is how a player can still read what a card does after
 * it has been attached to a survivor: tapping the survivor's equipped chip (or the gear chip in
 * the survivor card) opens this sheet. It never moves, uses, or unequips anything.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowItemInfoDialog(
    item: DowItemDef,
    strings: DowStrings,
    holderName: String? = null,
    onDismiss: () -> Unit,
) {
    val name = if (strings.isPersian) item.nameFa else item.name
    val effect = if (strings.isPersian) {
        item.textFa.ifBlank { item.equipTextFa }
    } else {
        item.text.ifBlank { item.equipText }
    }
    val equipText = if (strings.isPersian) item.equipTextFa else item.equipText
    val kind = when (item.kind) {
        com.example.games.deadofwinter.model.DowItemKind.JUNK -> strings.t("Junk", "آشغال")
        com.example.games.deadofwinter.model.DowItemKind.FOOD -> strings.t("Food", "غذا")
        com.example.games.deadofwinter.model.DowItemKind.FUEL -> strings.t("Fuel", "سوخت")
        com.example.games.deadofwinter.model.DowItemKind.MEDICINE -> strings.t("Medicine", "دارو")
        com.example.games.deadofwinter.model.DowItemKind.WEAPON -> strings.t("Weapon", "سلاح")
        com.example.games.deadofwinter.model.DowItemKind.TOOL -> strings.t("Tool", "ابزار")
        com.example.games.deadofwinter.model.DowItemKind.SURVIVOR -> strings.t("Survivor", "بازمانده")
        com.example.games.deadofwinter.model.DowItemKind.BULLET -> strings.t("Ammo", "مهمات")
        com.example.games.deadofwinter.model.DowItemKind.EXPERIMENT -> strings.t("Experiment", "آزمایشی")
    }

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
                .testTag("dow_item_info_overlay"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.9f)
                    .padding(horizontal = 18.dp)
                    .clickable(enabled = false) {}
                    .testTag("dow_item_info_dialog"),
                shape = RoundedCornerShape(18.dp),
                color = DeadOfWinterPalette.SnowdriftPaper,
                border = BorderStroke(2.dp, BurnishedGold),
                shadowElevation = 18.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = DeadOfWinterPalette.WeatheredInk,
                                modifier = Modifier.testTag("dow_item_info_name"),
                            )
                            Text(
                                text = buildString {
                                    append(kind)
                                    if (holderName != null) {
                                        append(" · ")
                                        append(
                                            strings.t(
                                                "equipped by $holderName",
                                                "تجهیز‌شده روی $holderName",
                                            ),
                                        )
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = DeadOfWinterPalette.WeatheredInkMuted,
                            )
                        }
                        if (item.symbols.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.widthIn(max = 110.dp),
                            ) {
                                item.symbols.forEach { symbol ->
                                    Icon(
                                        imageVector = dowSymbolIcon(symbol),
                                        contentDescription = dowSymbolLabel(symbol, strings),
                                        tint = dowSymbolColor(symbol),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dow_item_info_close"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.close,
                                tint = DeadOfWinterPalette.WeatheredInkMuted,
                            )
                        }
                    }

                    DowFramedCardArtBanner(
                        artRes = DowCardArtCatalog.itemArtworkRes(item),
                        contentDescription = name,
                        height = 112.dp,
                        cornerRadius = 12.dp,
                        borderColor = BurnishedGold.copy(alpha = 0.72f),
                        tintGlaze = DowCardArtCatalog.itemTintColor(item.kind),
                        scrimAlpha = 0.56f,
                        testTag = "dow_item_info_art",
                    )

                    if (effect.isNotBlank()) {
                        Text(
                            text = effect,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                            color = DeadOfWinterPalette.WeatheredInk,
                            modifier = Modifier.testTag("dow_item_info_text"),
                        )
                    }
                    if (equipText.isNotBlank() && equipText != effect) {
                        Text(
                            text = equipText,
                            style = MaterialTheme.typography.bodySmall,
                            color = DeadOfWinterPalette.GlacierIceDeep,
                        )
                    }

                    val bonuses = buildList {
                        if (item.attackBonus != 0) add("+${strings.digit(item.attackBonus)} ${strings.t("Attack", "حمله")}")
                        if (item.searchBonus != 0) add("+${strings.digit(item.searchBonus)} ${strings.t("Search", "جست‌وجو")}")
                        if (item.influenceBonus != 0) add("+${strings.digit(item.influenceBonus)} ${strings.t("Influence", "نفوذ")}")
                    }
                    if (bonuses.isNotEmpty()) {
                        Text(
                            text = bonuses.joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                            color = DeadOfWinterPalette.MoraleSafeJade,
                            modifier = Modifier.testTag("dow_item_info_bonuses"),
                        )
                    }

                    Text(
                        text = strings.t(
                            "Equipped cards stay with this survivor. Hand them off or request them while both survivors share a location.",
                            "کارت‌های تجهیزشده روی همین بازمانده می‌مانند. برای تحویل یا درخواست، هر دو بازمانده باید در یک مکان باشند.",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                    )
                }
            }
        }
    }
}
