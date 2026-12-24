package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLogEntry
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.ui.DowStrings

/** Snow Log categories mirroring a Risk-style war ledger. */
enum class DowSnowLogCategory(val tag: String) {
    ALL("all"),
    MOVE("move"),
    COMBAT("combat"),
    SEARCH("search"),
    ABILITY("ability"),
    CRISIS("crisis"),
    CROSSROADS("crossroads"),
    BITE("bite"),
    VOTE("vote"),
    COLONY("colony"),
}

fun snowLogCategoryFor(rawCategory: String): DowSnowLogCategory = when (rawCategory.uppercase()) {
    "MOVE", "TRAVEL" -> DowSnowLogCategory.MOVE
    "ATTACK", "BANDIT", "ZOMBIE", "BARRICADE", "IMPROVEMENT", "RAXXON" -> DowSnowLogCategory.COMBAT
    "SEARCH", "SCAVENGE", "CARD" -> DowSnowLogCategory.SEARCH
    "ABILITY", "WASTE", "REST", "FOOD", "STARVATION", "PANIC", "BETRAYAL" -> DowSnowLogCategory.ABILITY
    "CRISIS" -> DowSnowLogCategory.CRISIS
    "CROSSROADS" -> DowSnowLogCategory.CROSSROADS
    "BITE", "DEATH", "EXPOSURE", "ELIMINATION", "SURVIVOR" -> DowSnowLogCategory.BITE
    "VOTE", "EXILE", "TURN" -> DowSnowLogCategory.VOTE
    "COLONY", "ROUND", "HELPLESS", "INFO" -> DowSnowLogCategory.COLONY
    else -> DowSnowLogCategory.COLONY
}

/** Privacy-safe, filtered Snow Log entries newest-first. */
fun filterSnowLog(
    state: DowGameState,
    viewerId: String?,
    category: DowSnowLogCategory = DowSnowLogCategory.ALL,
    playerId: String? = null,
): List<DowLogEntry> {
    return state.log
        .asSequence()
        .filter { it.privateToPlayerId == null || it.privateToPlayerId == viewerId }
        .filter { entry ->
            category == DowSnowLogCategory.ALL || snowLogCategoryFor(entry.category) == category
        }
        .filter { entry ->
            playerId == null || entry.actorPlayerId == playerId
        }
        .toList()
        .asReversed()
}

private fun categoryLabel(category: DowSnowLogCategory, strings: DowStrings): String = when (category) {
    DowSnowLogCategory.ALL -> strings.t("All", "همه")
    DowSnowLogCategory.MOVE -> strings.t("Moves", "حرکت‌ها")
    DowSnowLogCategory.COMBAT -> strings.t("Combat", "نبرد")
    DowSnowLogCategory.SEARCH -> strings.t("Search", "جست‌وجو")
    DowSnowLogCategory.ABILITY -> strings.t("Abilities & Items", "توانایی و کالا")
    DowSnowLogCategory.CRISIS -> strings.t("Crisis", "بحران")
    DowSnowLogCategory.CROSSROADS -> strings.t("Crossroads", "چهارراه")
    DowSnowLogCategory.BITE -> strings.t("Bite & Death", "گازگرفتگی و مرگ")
    DowSnowLogCategory.VOTE -> strings.t("Votes & Turns", "رأی و نوبت")
    DowSnowLogCategory.COLONY -> strings.t("Colony", "کلنی")
}

private fun categoryAccent(category: DowSnowLogCategory): Color = when (category) {
    DowSnowLogCategory.ALL -> BurnishedGoldBright
    DowSnowLogCategory.MOVE -> DeadOfWinterPalette.GlacierIce
    DowSnowLogCategory.COMBAT -> DeadOfWinterPalette.BiohazardCrimson
    DowSnowLogCategory.SEARCH -> DeadOfWinterPalette.FrostbiteCyan
    DowSnowLogCategory.ABILITY -> BurnishedGoldBright
    DowSnowLogCategory.CRISIS -> DeadOfWinterPalette.CrisisHeaderCrimson
    DowSnowLogCategory.CROSSROADS -> DeadOfWinterPalette.CrossroadsHeaderAmber
    DowSnowLogCategory.BITE -> DeadOfWinterPalette.BetrayerCrimson
    DowSnowLogCategory.VOTE -> DeadOfWinterPalette.ExilePurple
    DowSnowLogCategory.COLONY -> DeadOfWinterPalette.MoraleSafeJade
}

@Composable
fun DowSnowLogSheet(
    state: DowGameState,
    viewerId: String?,
    strings: DowStrings,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    var category by rememberSaveable { mutableStateOf(DowSnowLogCategory.ALL) }
    var playerId by rememberSaveable { mutableStateOf<String?>(null) }
    val entries = remember(state.log, viewerId, category, playerId) {
        filterSnowLog(state, viewerId, category, playerId)
    }
    val scrollState = rememberScrollState()

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        dismissOnBackPress = true,
        dismissOnClickOutside = true,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.92f)
                .testTag("dow_snow_log_sheet"),
            shape = RoundedCornerShape(20.dp),
            color = DeadOfWinterPalette.FrostTableNight,
            border = BorderStroke(1.8.dp, BurnishedGold),
            shadowElevation = 18.dp,
        ) {
            Column(modifier = Modifier.fillMaxHeight()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(DeadOfWinterPalette.GlacierIceDeep),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.HistoryEdu,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.t("SNOW LOG", "دفتر برف"),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = if (strings.isPersian) 0.sp else 1.1.sp,
                            ),
                            color = DeadOfWinterPalette.SnowdriftPaper,
                        )
                        Text(
                            text = strings.t(
                                "Every player action, filtered by category and player",
                                "همه اقدام‌های بازیکنان، با فیلتر دسته و بازیکن",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = DeadOfWinterPalette.GlacierIce,
                        )
                    }
                    Text(
                        text = strings.digit(entries.size),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                        color = BurnishedGoldBright,
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("dow_snow_log_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.close,
                            tint = DeadOfWinterPalette.SnowdriftPaper,
                        )
                    }
                }

                // Category filter strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DowSnowLogCategory.entries.forEach { option ->
                        SnowLogFilterChip(
                            label = categoryLabel(option, strings),
                            selected = category == option,
                            accent = categoryAccent(option),
                            tag = "dow_snow_log_category_${option.tag}",
                            onClick = {
                                haptics.cardTap()
                                category = option
                            },
                        )
                    }
                }

                // Player filter strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SnowLogFilterChip(
                        label = strings.t("All players", "همه بازیکنان"),
                        selected = playerId == null,
                        accent = BurnishedGold,
                        tag = "dow_snow_log_player_all",
                        onClick = {
                            haptics.cardTap()
                            playerId = null
                        },
                    )
                    state.players.forEach { player ->
                        SnowLogFilterChip(
                            label = player.name,
                            selected = playerId == player.id,
                            accent = DeadOfWinterPalette.standeeColor(player.colorIndex),
                            tag = "dow_snow_log_player_${player.id}",
                            onClick = {
                                haptics.cardTap()
                                playerId = if (playerId == player.id) null else player.id
                            },
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = DeadOfWinterPalette.FrostTableSlate.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, DeadOfWinterPalette.FrostTableBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("dow_snow_log_list"),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (entries.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = strings.t(
                                        "No Snow Log entries match this filter yet.",
                                        "هنوز هیچ رویدادی با این فیلتر در دفتر برف ثبت نشده است.",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeadOfWinterPalette.GlacierIce,
                                )
                            }
                        } else {
                            entries.forEach { entry ->
                                val cat = snowLogCategoryFor(entry.category)
                                val actor = entry.actorPlayerId?.let { id ->
                                    state.players.firstOrNull { it.id == id }
                                }
                                SnowLogRow(entry = entry, category = cat, actor = actor, strings = strings)
                            }
                        }
                    }
                }
                Spacer(Modifier.padding(bottom = 4.dp))
            }
        }
    }
}

@Composable
private fun SnowLogFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent.copy(alpha = 0.26f) else DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, if (selected) accent else DeadOfWinterPalette.FrostTableBorder),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) BurnishedGoldBright else DeadOfWinterPalette.SnowdriftPaper,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SnowLogRow(
    entry: DowLogEntry,
    category: DowSnowLogCategory,
    actor: DowPlayerState?,
    strings: DowStrings,
) {
    val accent = categoryAccent(category)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dow_snow_log_row_${entry.id}"),
        shape = RoundedCornerShape(10.dp),
        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.78f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.widthIn(min = 46.dp),
            ) {
                Text(
                    text = strings.t("R${strings.digit(entry.round)}", "د${strings.digit(entry.round)}"),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                    color = BurnishedGoldBright,
                )
                if (actor != null) {
                    Text(
                        text = actor.name,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.standeeColor(actor.colorIndex),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = accent.copy(alpha = 0.18f),
                border = BorderStroke(0.7.dp, accent.copy(alpha = 0.65f)),
            ) {
                Text(
                    text = if (strings.isPersian) categoryLabel(category, strings) else categoryLabel(category, strings).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (strings.isPersian) 0.sp else 0.4.sp,
                    ),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    maxLines = 1,
                )
            }
            Text(
                text = entry.summary,
                style = MaterialTheme.typography.labelSmall,
                color = DeadOfWinterPalette.SnowdriftPaper,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
