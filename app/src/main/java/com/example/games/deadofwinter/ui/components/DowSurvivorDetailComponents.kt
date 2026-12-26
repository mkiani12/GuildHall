package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DowSurvivorStatusSection(
    survivor: DowSurvivorState,
    woundsAgainstLimit: String,
    isHelpless: Boolean,
    strings: DowStrings,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dow_survivor_detail_status"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = strings.t("LIVE STATUS", "وضعیت زنده"),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
            ),
            color = DeadOfWinterPalette.WeatheredInkMuted,
        )
        val hasStatus = survivor.wounds > 0 || survivor.frostbite > 0 ||
            survivor.despair > 0 || survivor.isDead || isHelpless
        if (hasStatus) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (survivor.wounds > 0) {
                    DetailStatusChip(
                        name = "wounds",
                        icon = Icons.Default.Favorite,
                        art = { DowBleedArt(size = 12.dp) },
                        label = strings.wounds,
                        value = woundsAgainstLimit,
                        accent = DeadOfWinterPalette.BiohazardCrimson,
                        titleEn = "Wounds",
                        titleFa = "زخم",
                        bodyEn = "Each Wound token counts against this survivor's printed wound limit. When Wounds, Frostbite, and Despair together reach that limit, the survivor dies. $woundsAgainstLimit now.",
                        bodyFa = "هر ژتون زخم علیه سقف زخم چاپ‌شده این بازمانده حساب می‌شود. وقتی زخم، سرمازدگی و ناامیدی با هم به این سقف برسند، بازمانده می‌میرد. الان $woundsAgainstLimit.",
                        strings = strings,
                    )
                }
                if (survivor.frostbite > 0) {
                    DetailStatusChip(
                        name = "frostbite",
                        icon = Icons.Default.AcUnit,
                        art = { DowFrostbiteArt(size = 12.dp) },
                        label = strings.frostbite,
                        value = strings.digit(survivor.frostbite),
                        accent = DeadOfWinterPalette.FrostbiteCyan,
                        titleEn = "Frostbite",
                        titleFa = "سرمازدگی",
                        bodyEn = "Frostbite counts toward the wound limit and spreads +1 Wound at the start of this survivor's turn until it is healed. ${strings.digit(survivor.frostbite)} token(s) now.",
                        bodyFa = "سرمازدگی جزو سقف زخم است و تا درمان نشود، آغاز هر نوبت این بازمانده +۱ زخم اضافه می‌کند. الان ${strings.digit(survivor.frostbite)} ژتون.",
                        strings = strings,
                    )
                }
                if (survivor.despair > 0) {
                    DetailStatusChip(
                        name = "despair",
                        icon = Icons.Default.Warning,
                        label = strings.despair,
                        value = strings.digit(survivor.despair),
                        accent = DeadOfWinterPalette.DespairViolet,
                        titleEn = "Despair",
                        titleFa = "ناامیدی",
                        bodyEn = "Despair counts toward the wound limit. Specific abilities, items, and colony effects remove it; ${strings.digit(survivor.despair)} token(s) now.",
                        bodyFa = "ناامیدی جزو سقف زخم است. توانایی‌ها، کالاها و اثرهای مشخص کلنی آن را برمی‌دارند؛ الان ${strings.digit(survivor.despair)} ژتون.",
                        strings = strings,
                    )
                }
                if (survivor.isDead) {
                    DetailStatusChip(
                        name = "dead",
                        icon = Icons.Default.Warning,
                        label = strings.t("Fallen", "افتاده"),
                        value = null,
                        accent = DeadOfWinterPalette.BiohazardDark,
                        titleEn = "Fallen",
                        titleFa = "افتاده",
                        bodyEn = "This survivor is dead. Fallen survivors are removed from the board, cannot act or be attacked, and no longer carry items.",
                        bodyFa = "این بازمانده مرده است. بازماندگان افتاده از صفحه حذف می‌شوند، نمی‌توانند عمل کنند یا هدف حمله باشند و دیگر کالایی حمل نمی‌کنند.",
                        strings = strings,
                    )
                }
                if (isHelpless) {
                    DetailStatusChip(
                        name = "helpless",
                        icon = Icons.Default.Warning,
                        label = strings.helpless,
                        value = null,
                        accent = DeadOfWinterPalette.StarvationRust,
                        titleEn = "Helpless",
                        titleFa = "درمانده",
                        bodyEn = "A helpless survivor cannot take actions or use abilities, but still counts as a mouth to feed during the Colony food phase.",
                        bodyFa = "بازمانده درمانده نمی‌تواند عمل کند یا از توانایی استفاده کند، اما در مرحله غذای کلنی هنوز یک دهان برای سیر کردن است.",
                        strings = strings,
                    )
                }
            }
        } else {
            Text(
                text = strings.t("No active status effects.", "هیچ اثر وضعیتی فعال نیست."),
                style = MaterialTheme.typography.bodySmall,
                color = DeadOfWinterPalette.MoraleSafeJade,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DowSurvivorEquippedSection(
    survivor: DowSurvivorState,
    expandedItemId: String?,
    onToggleItem: (String) -> Unit,
    strings: DowStrings,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = strings.equipped.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
            ),
            color = DeadOfWinterPalette.WeatheredInkMuted,
        )
        if (survivor.equippedItemIds.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = null,
                    tint = DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.6f),
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = strings.t("No items equipped.", "هیچ کالایی تجهیز نشده است."),
                    style = MaterialTheme.typography.bodySmall,
                    color = DeadOfWinterPalette.WeatheredInkMuted,
                )
            }
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                survivor.equippedItemIds.forEach { itemId ->
                    val item = DowContent.itemById(itemId)
                    val itemName = item?.let {
                        if (strings.isPersian) it.nameFa else it.name
                    } ?: itemId
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.55f),
                        border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clickable { onToggleItem(itemId) }
                            .testTag("dow_equipped_item_${survivor.instanceId}_$itemId"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = DeadOfWinterPalette.WeatheredInkMuted,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = itemName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = DeadOfWinterPalette.WeatheredInk,
                            )
                        }
                    }
                }
            }
        }
        expandedItemId?.let { itemId ->
            val item = DowContent.itemById(itemId)
            if (item != null) {
                val effect = if (strings.isPersian) {
                    item.textFa.ifBlank { item.equipTextFa }
                } else {
                    item.text.ifBlank { item.equipText }
                }
                val bonuses = buildList {
                    if (item.attackBonus != 0) add("+${strings.digit(item.attackBonus)} ${strings.t("Attack", "حمله")}")
                    if (item.searchBonus != 0) add("+${strings.digit(item.searchBonus)} ${strings.t("Search", "جست‌وجو")}")
                    if (item.influenceBonus != 0) add("+${strings.digit(item.influenceBonus)} ${strings.t("Influence", "نفوذ")}")
                }
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.4f),
                    border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dow_equipped_item_info_${survivor.instanceId}"),
                ) {
                    Column(
                        modifier = Modifier.padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        if (effect.isNotBlank()) {
                            Text(
                                text = effect,
                                style = MaterialTheme.typography.bodySmall,
                                color = DeadOfWinterPalette.WeatheredInk,
                            )
                        }
                        if (bonuses.isNotEmpty()) {
                            Text(
                                text = bonuses.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = DeadOfWinterPalette.MoraleSafeJade,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DetailStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = DeadOfWinterPalette.WeatheredInk,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = DeadOfWinterPalette.WeatheredInkMuted,
            )
        }
    }
}

@Composable
internal fun AbilityTextBlock(
    text: String,
    isRtl: Boolean,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            lineHeight = 17.sp,
            textDirection = if (isRtl) TextDirection.Rtl else TextDirection.Ltr,
        ),
        color = DeadOfWinterPalette.WeatheredInk,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun DetailStatusChip(
    name: String,
    icon: ImageVector,
    label: String,
    value: String?,
    accent: Color,
    titleEn: String,
    titleFa: String,
    bodyEn: String,
    bodyFa: String,
    strings: DowStrings,
    art: (@Composable () -> Unit)? = null,
) {
    DowStatusHint(
        titleEn = titleEn,
        titleFa = titleFa,
        bodyEn = bodyEn,
        bodyFa = bodyFa,
        strings = strings,
        testTag = "dow_status_chip_$name",
        popoverTestTag = "dow_status_chip_tooltip_$name",
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = accent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (art != null) {
                    art()
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(11.dp),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = accent,
                )
                if (value != null) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                        ),
                        color = DeadOfWinterPalette.WeatheredInk,
                    )
                }
            }
        }
    }
}
