package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

internal fun equipExplanation(item: DowItemDef, strings: DowStrings): String {
    val bonuses = buildList {
        if (item.attackBonus != 0) add(strings.t("Attack +${strings.digit(item.attackBonus)}", "حمله +${strings.digit(item.attackBonus)}"))
        if (item.searchBonus != 0) add(strings.t("Search +${strings.digit(item.searchBonus)}", "جست‌وجو +${strings.digit(item.searchBonus)}"))
        if (item.influenceBonus != 0) add(strings.t("Influence +${strings.digit(item.influenceBonus)}", "نفوذ +${strings.digit(item.influenceBonus)}"))
    }.joinToString(" · ")
    return if (bonuses.isNotBlank()) {
        strings.t(
            "Move the card from your hand onto one of your living survivors. It adds $bonuses and stays equipped.",
            "کارت را از دست خود روی یکی از بازمانده‌های زنده بگذارید. $bonuses اضافه می‌کند و تجهیز می‌ماند.",
        )
    } else {
        strings.t(
            "Move the card from your hand onto one of your living survivors. It stays equipped for the rest of the game.",
            "کارت را از دست خود روی یکی از بازمانده‌های زنده بگذارید. تا پایان بازی تجهیز می‌ماند.",
        )
    }
}

internal class DowItemUseCopy(
    val icon: ImageVector,
    val title: String,
    val explanation: String,
    val needsSurvivor: Boolean = false,
)

internal fun dowItemUseCopy(item: DowItemDef, strings: DowStrings): DowItemUseCopy? {
    val value = item.effectValue
    val n = strings.digit(value)
    return when (item.playEffect) {
        DowPlayEffect.NONE -> null
        DowPlayEffect.ADD_FOOD -> if (value > 0) {
            DowItemUseCopy(
                icon = Icons.Default.Restaurant,
                title = strings.t("Eat — +$n food", "خوردن — +$n غذا"),
                explanation = strings.t(
                    "Add $n food to the colony supply, then discard the card to the waste pile.",
                    "$n غذا به انبار کلنی اضافه کنید، سپس کارت را به زباله بیندازید.",
                ),
            )
        } else {
            DowItemUseCopy(
                icon = Icons.Default.Restaurant,
                title = strings.t("Use printed effect", "اجرای اثر چاپ‌شده"),
                explanation = strings.t(
                    "Resolve the printed text. This copy adds no food; its value is its Fuel symbol for the crisis and trades.",
                    "متن چاپ‌شده را اجرا کنید. این نسخه غذایی اضافه نمی‌کند؛ ارزشش نماد سوخت آن برای بحران و معامله است.",
                ),
            )
        }
        DowPlayEffect.HEAL_WOUND -> DowItemUseCopy(
            icon = Icons.Default.Favorite,
            title = if (value > 1) {
                strings.t("Heal up to $n wounds / frostbite", "درمان تا $n زخم یا سرمازدگی")
            } else {
                strings.t("Heal a wound / frostbite", "درمان زخم یا سرمازدگی")
            },
            explanation = if (value > 1) {
                strings.t(
                    "Choose one of your wounded or frostbitten living survivors to remove up to $n wounds/frostbite (frostbite first), then discard the card.",
                    "یکی از بازمانده‌های زنده زخمی یا سرمازده خود را انتخاب کنید تا حداکثر $n زخم یا سرمازدگی (ابتدا سرمازدگی) برداشته شود، سپس کارت را دور بیندازید.",
                )
            } else {
                strings.t(
                    "Choose one of your wounded or frostbitten living survivors, remove 1 wound (or 1 frostbite first if present), then discard the card.",
                    "یکی از بازمانده‌های زنده زخمی یا سرمازده خود را انتخاب کنید، ۱ زخم (یا ابتدا ۱ سرمازدگی در صورت وجود) را بردارید، سپس کارت را دور بیندازید.",
                )
            },
            needsSurvivor = true,
        )
        DowPlayEffect.REMOVE_DESPAIR -> DowItemUseCopy(
            icon = Icons.Default.Psychology,
            title = strings.t("Clear despair", "زدودن ناامیدی"),
            explanation = strings.t(
                "Choose a living survivor with despair to remove 1 despair token, then discard the card to the waste pile.",
                "یکی از بازمانده‌های زنده ناامید خود را انتخاب کنید تا ۱ نشانه ناامیدی برداشته شود، سپس کارت به زباله می‌رود.",
            ),
            needsSurvivor = true,
        )
        DowPlayEffect.REMOVE_WASTE -> DowItemUseCopy(
            icon = Icons.Default.CleaningServices,
            title = strings.t("Remove waste — $n", "حذف زباله — $n"),
            explanation = strings.t(
                "Remove the top $n cards from the colony waste pile, then discard this card.",
                "$n کارت بالای توده زباله کلنی را بردارید، سپس این کارت را دور بیندازید.",
            ),
        )
        DowPlayEffect.GAIN_MORALE -> DowItemUseCopy(
            icon = Icons.Default.Star,
            title = strings.t("Raise morale +$n", "افزایش روحیه +$n"),
            explanation = strings.t(
                "Raise colony morale by $n, then discard the card to the waste pile.",
                "روحیه کلنی را $n واحد بالا ببرید، سپس کارت را به زباله بیندازید.",
            ),
        )
        DowPlayEffect.ADD_BARRICADE -> DowItemUseCopy(
            icon = Icons.Default.Build,
            title = strings.t("Build a barricade", "ساختن سنگر"),
            explanation = strings.t(
                "Place 1 barricade at your survivor's location, then discard the card.",
                "۱ سنگر در مکان بازمانده خود بگذارید، سپس کارت را دور بیندازید.",
            ),
        )
        DowPlayEffect.KILL_ZOMBIE -> DowItemUseCopy(
            icon = Icons.Default.Gavel,
            title = strings.t("Kill $n zombie(s)", "کشتن $n زامبی"),
            explanation = strings.t(
                "Kill up to $n zombies at your survivor's location, then discard the card.",
                "تا $n زامبی را در مکان بازمانده خود بکشید، سپس کارت را دور بیندازید.",
            ),
        )
        DowPlayEffect.ADD_SURVIVOR -> DowItemUseCopy(
            icon = Icons.Default.Person,
            title = strings.t("Add a survivor", "افزودن بازمانده"),
            explanation = strings.t(
                "Bring a new survivor into play at the colony, then discard the card.",
                "یک بازمانده جدید در کلنی وارد بازی کنید، سپس کارت را دور بیندازید.",
            ),
        )
        DowPlayEffect.ADD_HELPLESS -> DowItemUseCopy(
            icon = Icons.Default.Groups,
            title = strings.t("Add helpless survivors — $n", "افزودن درمانده — $n"),
            explanation = strings.t(
                "Add $n helpless survivors to the colony care corner, then discard the card.",
                "$n درمانده به گوشه مراقبت کلنی اضافه کنید، سپس کارت را دور بیندازید.",
            ),
        )
        DowPlayEffect.DRAW_ITEM -> if (item.id == "raxxon_pill" || item.id.startsWith("raxxon_pill_")) {
            DowItemUseCopy(
                icon = Icons.Default.Inventory2,
                title = strings.t("Take Raxxon pill — draw + exposure", "مصرف قرص راکسون — کشیدن کارت + خطرات"),
                explanation = strings.t(
                    "Choose one of your living survivors to take the pill: draw 1 Raxxon card and roll the Exposure Die for that survivor.",
                    "یکی از بازمانده‌های زنده خود را برای مصرف قرص انتخاب کنید: ۱ کارت راکسون بکشید و تاس خطرات را برای آن بازمانده بیندازید.",
                ),
                needsSurvivor = true,
            )
        } else if (item.id == "raxxon_log" || item.id.startsWith("raxxon_")) {
            DowItemUseCopy(
                icon = Icons.Default.Inventory2,
                title = strings.t("Draw from Raxxon", "کشیدن از دسته راکسون"),
                explanation = strings.t(
                    "Draw 1 item from the Raxxon deck into your hand, then discard this card.",
                    "۱ کالا از دسته راکسون به دست خود بکشید، سپس این کارت را دور بیندازید.",
                ),
            )
        } else {
            DowItemUseCopy(
                icon = Icons.Default.Inventory2,
                title = strings.t("Draw an item", "کشیدن یک کالا"),
                explanation = strings.t(
                    "Draw 1 item from the current location's deck into your hand, then discard the card.",
                    "۱ کالا از دسته مکان فعلی به دست خود بکشید، سپس کارت را دور بیندازید.",
                ),
            )
        }
        DowPlayEffect.GAIN_ACTION_DIE -> DowItemUseCopy(
            icon = Icons.Default.Casino,
            title = strings.t("Gain an action die", "گرفتن یک تاس اقدام"),
            explanation = strings.t(
                "Add 1 action die to your pool this turn, then discard the card.",
                "۱ تاس اقدام به تاس‌های این نوبت خود اضافه کنید، سپس کارت را دور بیندازید.",
            ),
        )
        DowPlayEffect.FUEL_MOVE -> DowItemUseCopy(
            icon = Icons.Default.LocalGasStation,
            title = strings.t("Move with fuel", "حرکت با سوخت"),
            explanation = strings.t(
                "Play while moving: that survivor skips the exposure roll. The card goes to the waste pile.",
                "هنگام حرکت بازی کنید: آن بازمانده تاس مواجهه نمی‌اندازد. کارت به زباله می‌رود.",
            ),
        )
        DowPlayEffect.ATTACK_BONUS -> DowItemUseCopy(
            icon = Icons.Default.Gavel,
            title = strings.t("Attack bonus +$n", "پاداش حمله +$n"),
            explanation = strings.t(
                "Add $n to your attack this turn, then discard the card.",
                "$n به حمله این نوبت اضافه کنید، سپس کارت را دور بیندازید.",
            ),
        )
    }
}

@Composable
internal fun DowFuelDestinationPicker(
    destinations: List<String>,
    state: DowGameState,
    strings: DowStrings,
    onPick: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dow_fuel_destination_picker"),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = strings.t("Choose a destination", "مقصد را انتخاب کنید"),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                color = DeadOfWinterPalette.WeatheredInkMuted,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
            if (destinations.isEmpty()) {
                Text(
                    text = strings.t(
                        "No legal destination: every location is full or this survivor has already moved.",
                        "هیچ مقصد مجازی نیست: همه مکان‌ها پر هستند یا این بازمانده قبلاً حرکت کرده است.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = DeadOfWinterPalette.BiohazardCrimson,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                )
            } else {
                destinations.forEach { destinationId ->
                    val occupants = state.occupiedSurvivorSpaces(destinationId)
                    val capacity = DowEngine.survivorCapacityAt(destinationId)
                    val full = occupants >= capacity
                    val occupancy = "${strings.digit(occupants)}/${strings.digit(capacity)}"
                    val name = DowBoard.nameFor(destinationId, strings.isPersian)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(enabled = !full) { onPick(destinationId) }
                            .testTag("dow_fuel_dest_$destinationId")
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (full) Icons.Default.Warning else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = if (full) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.MoraleSafeJade,
                            modifier = Modifier.size(16.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (full) DeadOfWinterPalette.WeatheredInkMuted else DeadOfWinterPalette.WeatheredInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (full) {
                                    strings.t("$occupancy survivors · Full", "$occupancy بازمانده · پر")
                                } else {
                                    strings.t("$occupancy survivors", "$occupancy بازمانده")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (full) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.WeatheredInkMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DowItemActionRow(
    icon: ImageVector,
    title: String,
    explanation: String,
    enabled: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) accent.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            1.2.dp,
            if (enabled) accent.copy(alpha = 0.7f) else DeadOfWinterPalette.SnowdriftPaperEdge,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) accent else DeadOfWinterPalette.WeatheredInkMuted,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (enabled) DeadOfWinterPalette.WeatheredInk else DeadOfWinterPalette.WeatheredInkMuted,
                )
                Text(
                    text = explanation,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                    color = DeadOfWinterPalette.WeatheredInkMuted,
                )
            }
            if (enabled) {
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.75f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
internal fun DowItemTargetPicker(
    living: List<DowSurvivorState>,
    viewer: DowPlayerState,
    strings: DowStrings,
    onPick: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = strings.t("Choose a survivor", "یک بازمانده انتخاب کنید"),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                color = DeadOfWinterPalette.WeatheredInkMuted,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
            living.forEach { survivor ->
                val def = DowContent.survivorById(survivor.cardId)
                val name = def?.let { if (strings.isPersian) it.nameFa else it.name } ?: survivor.cardId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onPick(survivor.instanceId) }
                        .testTag("dow_item_target_${survivor.instanceId}")
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(26.dp),
                        shape = CircleShape,
                        color = DeadOfWinterPalette.standeeColor(viewer.colorIndex).copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, DeadOfWinterPalette.standeeColor(viewer.colorIndex)),
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = DeadOfWinterPalette.standeeColor(viewer.colorIndex),
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.WeatheredInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = strings.t(
                                "${survivor.wounds} wound(s) · ${survivor.frostbite} frostbite · ${survivor.despair} despair",
                                "${strings.digit(survivor.wounds)} زخم · ${strings.digit(survivor.frostbite)} سرمازدگی · ${strings.digit(survivor.despair)} ناامیدی",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = strings.t("Choose", "انتخاب"),
                        tint = DeadOfWinterPalette.MoraleSafeJade,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            if (living.isEmpty()) {
                Text(
                    text = strings.t("No living survivor to choose.", "بازمانده زنده‌ای برای انتخاب نیست."),
                    style = MaterialTheme.typography.bodySmall,
                    color = DeadOfWinterPalette.WeatheredInkMuted,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }
        }
    }
}
