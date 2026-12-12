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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.core.ui.guildNavBarSafePadding
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Read-only rival survivor dossier shown when any standee is tapped on the tabletop board.
 *
 * The sheet is intentionally passive: it never selects, moves, heals, or spends anything. It
 * only surfaces the printed card, the live [DowSurvivorState], the owner, and the current
 * location so players can read a rival's board state without leaving the board.
 *
 * Note: [DowSurvivorState] stores no exposure-token counter. Exposure is resolved immediately
 * into Wounds, Frostbite, or death by the engine, so the sheet renders only state it can prove.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowSurvivorDetailSheet(
    state: DowGameState,
    survivorId: String?,
    strings: DowStrings,
    onDismiss: () -> Unit,
) {
    if (survivorId == null) return
    val entry = state.allSurvivors().firstOrNull { it.second.instanceId == survivorId } ?: return
    val (owner, survivor) = entry
    val def = state.survivorCard(survivor.cardId)
    val haptics = rememberBoardHaptics()
    var expandedItemId by remember { mutableStateOf<String?>(null) }

    val name = def?.let { if (strings.isPersian) it.nameFa else it.name } ?: survivor.cardId
    val role = def?.let { if (strings.isPersian) it.roleFa else it.role } ?: ""
    val locationName = DowBoard.nameFor(survivor.locationId, strings.isPersian)
    val standeeColor = DeadOfWinterPalette.standeeColor(owner.colorIndex)
    val woundLimit = survivor.woundLimit.coerceAtLeast(def?.woundLimit ?: 1)
    // "2 / 3" rather than "2/3": the live wound count reads against the printed limit.
    val woundsAgainstLimit = strings.ratio(survivor.wounds, woundLimit).replace("/", " / ")
    // A survivor at or past the printed limit without the engine's dead flag has no actions left.
    val isHelpless = !survivor.isDead && survivor.totalWounds() >= woundLimit
    val abilityEn = def?.abilityText?.takeIf { it.isNotBlank() }
        ?: "No special ability printed."
    val abilityFa = def?.abilityTextFa?.takeIf { it.isNotBlank() }
        ?: "توانایی ویژه‌ای ثبت نشده است."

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
                .clickable {
                    haptics.cardTap()
                    onDismiss()
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .clickable(enabled = false) {}
                    .testTag("dow_survivor_detail_sheet"),
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = DeadOfWinterPalette.SnowdriftPaper,
                border = BorderStroke(2.dp, BurnishedGold),
                shadowElevation = 18.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .guildNavBarSafePadding(),
                ) {
                    // Wax-sealed dossier header: owner colour, portrait, name, role, location.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        DeadOfWinterPalette.SurvivorHeaderSlate,
                                        DeadOfWinterPalette.FrostTableNight,
                                    ),
                                ),
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .size(width = 44.dp, height = 4.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(BurnishedGoldBright.copy(alpha = 0.75f)),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                DowSurvivorPortraitMedallion(
                                    cardId = survivor.cardId,
                                    displayName = name,
                                    playerColorIndex = owner.colorIndex,
                                    size = 52.dp,
                                    selected = false,
                                    influence = survivor.influenceOrDefault(),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = if (survivor.isLeader) "★ $name" else name,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Black,
                                        ),
                                        color = DeadOfWinterPalette.SnowdriftPaper,
                                    )
                                    if (role.isNotBlank()) {
                                        Text(
                                            text = role,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = DeadOfWinterPalette.GlacierIce,
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(standeeColor)
                                                .testTag("dow_survivor_detail_owner_color"),
                                        )
                                        Text(
                                            text = owner.name,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = BurnishedGoldBright,
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = locationName,
                                            tint = DeadOfWinterPalette.GlacierIce,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = locationName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeadOfWinterPalette.GlacierIce,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        haptics.cardTap()
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("dow_survivor_detail_close"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.close,
                                        tint = DeadOfWinterPalette.SnowdriftPaper,
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Printed stat line: Influence / Attack / Search.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DetailStatTile(
                                icon = Icons.Default.Favorite,
                                label = strings.influence,
                                value = strings.digit(survivor.influenceOrDefault()),
                                accent = BurnishedGold,
                                modifier = Modifier.weight(1f),
                            )
                            DetailStatTile(
                                icon = Icons.Default.Gavel,
                                label = strings.attackValue,
                                value = strings.digit(def?.attack ?: 0),
                                accent = DeadOfWinterPalette.SymbolWeapon,
                                modifier = Modifier.weight(1f),
                            )
                            DetailStatTile(
                                icon = Icons.Default.Search,
                                label = strings.searchValue,
                                value = strings.digit(def?.search ?: 0),
                                accent = DeadOfWinterPalette.SymbolTool,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        // Live status effects. Chips appear only when the value is non-zero.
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
                                    letterSpacing = 0.6.sp,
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

                        // Printed ability in the active language only; the app has one UI
                        // language, so both readings at once would double every sheet.
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dow_survivor_detail_ability"),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = strings.ability.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
                                ),
                                color = DeadOfWinterPalette.WeatheredInkMuted,
                            )
                            // Only the active-language reading is printed: a per-language "EN"/"FA"
                            // badge above the text was visual noise on an already single-language UI.
                            AbilityTextBlock(
                                text = if (strings.isPersian) abilityFa else abilityEn,
                                isRtl = strings.isPersian,
                            )
                        }

                        // Equipped gear resolved through DowContent.itemById.
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = strings.equipped.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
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
                                                .clickable {
                                                    haptics.cardTap()
                                                    expandedItemId = if (expandedItemId == itemId) null else itemId
                                                }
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
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                    ),
                                                    color = DeadOfWinterPalette.WeatheredInk,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            // Equipped gear stays readable after it leaves the hand: tapping a
                            // chip expands its printed effect and stat bonuses in place.
                            expandedItemId?.let { itemId ->
                                val item = DowContent.itemById(itemId)
                                if (item != null) {
                                    val effect = if (strings.isPersian) {
                                        item.textFa.ifBlank { item.equipTextFa }
                                    } else {
                                        item.text.ifBlank { item.equipText }
                                    }
                                    val bonuses = buildList {
                                        if (item.attackBonus != 0) add("+${item.attackBonus} ${strings.t("Attack", "حمله")}")
                                        if (item.searchBonus != 0) add("+${item.searchBonus} ${strings.t("Search", "جست‌وجو")}")
                                        if (item.influenceBonus != 0) add("+${item.influenceBonus} ${strings.t("Influence", "نفوذ")}")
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
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Black,
                                                    ),
                                                    color = DeadOfWinterPalette.MoraleSafeJade,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = strings.t(
                                "Read-only dossier · tap outside to close",
                                "پرونده فقط‌خواندنی · برای بستن بیرون را لمس کنید",
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailStatTile(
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
private fun AbilityTextBlock(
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

/**
 * Status chip with its own mechanics tooltip. The visible chip stays compact; [DowStatusHint]
 * supplies the 40dp touch target and the parchment popover.
 */
@Composable
private fun DetailStatusChip(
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
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(11.dp),
                )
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
