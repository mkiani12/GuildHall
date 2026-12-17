package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.core.ui.GuildEdgeToEdgeDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.PressableTabletopCard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowVictoryType
import com.example.games.deadofwinter.ui.DowStrings

enum class DowArchiveTab { RULES, STORIES, CHARACTERS, CROSSROADS, ITEMS, CRISES }

/**
 * GuildHall-styled Rules Codex, Story Scenarios, Survivors, Crossroads, Items & Crises Archive dialog.
 * Respects global Light/Dark [MaterialTheme.colorScheme].
 */
@Composable
fun DowArchiveDialog(
    strings: DowStrings,
    initialTab: DowArchiveTab = DowArchiveTab.RULES,
    onDismiss: () -> Unit,
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    val scenarios = remember { DowContent.storyArchiveScenarios() }
    val characters = remember { DowContent.characterArchive() }
    val crossroadsList = remember { DowContent.crossroadsArchive() }
    val itemsList = remember { DowContent.items }
    val crisesList = remember { DowContent.crises }

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.92f)
                .testTag("dow_archive_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.7f)),
            shadowElevation = 10.dp,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = BurnishedGold,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.storyArchive,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${strings.title} · ${strings.subtitle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dow_archive_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.close,
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = activeTab == DowArchiveTab.RULES,
                            onClick = { activeTab = DowArchiveTab.RULES },
                            label = { Text(strings.rules) },
                            modifier = Modifier.testTag("dow_archive_tab_rules"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = activeTab == DowArchiveTab.STORIES,
                            onClick = { activeTab = DowArchiveTab.STORIES },
                            label = { Text("${strings.stories} (${strings.digit(scenarios.size)})") },
                            modifier = Modifier.testTag("dow_archive_tab_stories"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = activeTab == DowArchiveTab.CHARACTERS,
                            onClick = { activeTab = DowArchiveTab.CHARACTERS },
                            label = { Text("${strings.characters} (${strings.digit(characters.size)})") },
                            modifier = Modifier.testTag("dow_archive_tab_characters"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = activeTab == DowArchiveTab.CROSSROADS,
                            onClick = { activeTab = DowArchiveTab.CROSSROADS },
                            label = { Text("${strings.crossroads} (${strings.digit(crossroadsList.size)})") },
                            modifier = Modifier.testTag("dow_archive_tab_crossroads"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = activeTab == DowArchiveTab.ITEMS,
                            onClick = { activeTab = DowArchiveTab.ITEMS },
                            label = { Text("${strings.items} (${strings.digit(itemsList.size)})") },
                            modifier = Modifier.testTag("dow_archive_tab_items"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = activeTab == DowArchiveTab.CRISES,
                            onClick = { activeTab = DowArchiveTab.CRISES },
                            label = { Text("${strings.crisis} (${strings.digit(crisesList.size)})") },
                            modifier = Modifier.testTag("dow_archive_tab_crises"),
                        )
                    }
                }

                BrassOrnamentDivider(modifier = Modifier.padding(vertical = 8.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (activeTab) {
                        DowArchiveTab.RULES -> {
                            items(DowContent.rulesSections) { section ->
                                PressableTabletopCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = if (strings.isPersian) section.titleFa else section.titleEn,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = if (strings.isPersian) section.bodyFa else section.bodyEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }

                        DowArchiveTab.STORIES -> {
                            items(scenarios, key = { it.id }) { obj ->
                                PressableTabletopCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = if (strings.isPersian) obj.titleFa else obj.titleEn,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = "${strings.morale} ${strings.digit(obj.startingMorale)} · ${strings.round} ${strings.digit(obj.rounds)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = BurnishedGold,
                                            )
                                        }
                                        Text(
                                            text = if (strings.isPersian) obj.goal.descriptionFa.ifBlank { obj.narrativeFa }
                                            else obj.goal.descriptionEn.ifBlank { obj.narrativeEn },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        DowArchiveTab.CHARACTERS -> {
                            items(characters, key = { it.id }) { survivor ->
                                PressableTabletopCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${if (strings.isPersian) survivor.nameFa else survivor.name} — ${if (strings.isPersian) survivor.roleFa else survivor.role}",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = "${strings.attackStat} ${strings.digit(survivor.attack)}+ · ${strings.searchStat} ${strings.digit(survivor.search)}+",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        val ability = if (strings.isPersian) survivor.abilityTextFa else survivor.abilityText
                                        if (ability.isNotBlank()) {
                                            Text(
                                                text = ability,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        DowArchiveTab.CROSSROADS -> {
                            items(crossroadsList, key = { it.id }) { card ->
                                PressableTabletopCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = if (strings.isPersian) card.titleFa else card.titleEn,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = if (strings.isPersian) card.set.labelFa else card.set.labelEn,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = BurnishedGold,
                                            )
                                        }
                                        Text(
                                            text = if (strings.isPersian) card.triggerFa else card.triggerEn,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = if (strings.isPersian) card.narrativeFa else card.narrativeEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        DowArchiveTab.ITEMS -> {
                            items(itemsList, key = { it.id }) { item ->
                                PressableTabletopCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = if (strings.isPersian) item.nameFa else item.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = item.symbols.joinToString(" · ") { dowSymbolLabel(it, strings) }
                                                    .ifBlank { strings.noSymbol },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = BurnishedGold,
                                            )
                                        }
                                        val desc = if (strings.isPersian) item.textFa else item.text
                                        if (desc.isNotBlank()) {
                                            Text(
                                                text = desc,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        DowArchiveTab.CRISES -> {
                            items(crisesList, key = { it.id }) { crisis ->
                                PressableTabletopCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = if (strings.isPersian) crisis.titleFa else crisis.titleEn,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = crisis.preventSymbols.joinToString(" / ") { dowSymbolLabel(it, strings) },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = DeadOfWinterPalette.CrisisHeaderCrimson,
                                            )
                                        }
                                        Text(
                                            text = if (strings.isPersian) crisis.narrativeFa else crisis.narrativeEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * End-of-Story Epilogue Overlay revealing the Main Objective outcome,
 * every player's true Secret Objective (unmasking the Betrayer), and winners.
 */
@Composable
fun DowVictoryOverlay(
    state: DowGameState,
    strings: DowStrings,
    canRematch: Boolean,
    onRematch: () -> Unit,
    onExitToHub: () -> Unit,
) {
    val colonySurvived = state.victoryTypeEnum() == DowVictoryType.MAIN_OBJECTIVE
    val headline = when {
        strings.isPersian -> state.victoryTitleFa ?: strings.gameOver
        else -> state.victoryTitleEn ?: strings.gameOver
    }
    val summary = when {
        strings.isPersian -> state.victorySummaryFa ?: ""
        else -> state.victorySummaryEn ?: ""
    }

    GuildEdgeToEdgeDialog(
        onDismissRequest = {},
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.92f)
                .testTag("dow_victory_overlay"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, if (colonySurvived) BurnishedGold else DeadOfWinterPalette.BiohazardCrimson),
            shadowElevation = 14.dp,
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val compact = maxHeight < 340.dp
                Column(
                    modifier = Modifier.padding(if (compact) 10.dp else 18.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp),
                ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
                ) {
                    Icon(
                        imageVector = if (colonySurvived) Icons.Default.EmojiEvents else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (colonySurvived) BurnishedGold else DeadOfWinterPalette.BiohazardCrimson,
                        modifier = Modifier.size(if (compact) 24.dp else 34.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = headline,
                            style = (if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall).copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (summary.isNotBlank()) {
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Final Colony Telemetry
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
                ) {
                    DowTokenPill(
                        icon = Icons.Default.EmojiEvents,
                        labelText = strings.morale,
                        valueText = strings.digit(state.colony.morale),
                        tint = if (state.colony.morale > 0) ImperialJade else DeadOfWinterPalette.BiohazardCrimson,
                        contentDescription = strings.morale,
                    )
                    DowTokenPill(
                        icon = Icons.Default.Refresh,
                        labelText = strings.round,
                        valueText = strings.ratio(state.round, state.maxRounds),
                        tint = BurnishedGold,
                        contentDescription = strings.round,
                    )
                }

                if (!compact) {
                    BrassOrnamentDivider()
                }

                // Reveal Secret Objectives & Winners
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("dow_victory_player_list"),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
                ) {
                    items(state.players, key = { it.id }) { player ->
                        val isWinner = player.id in state.winnerIds
                        val secret = DowContent.secretObjectiveById(
                            if (player.isExiled) player.exileObjectiveId ?: player.secretObjectiveId else player.secretObjectiveId,
                        )
                        val roleLabel = when {
                            player.isBetrayer -> strings.betrayer
                            player.isExiled -> strings.exile
                            else -> strings.t("Loyal", "وفادار")
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(
                                width = if (isWinner) 1.6.dp else 1.dp,
                                color = if (isWinner) BurnishedGold else MaterialTheme.colorScheme.outlineVariant,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(if (compact) 6.dp else 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
                            ) {
                                PixelAvatarMedallion(
                                    avatarId = player.avatarId,
                                    ringColor = DeadOfWinterPalette.standeeColor(player.colorIndex),
                                    size = if (compact) 30.dp else 42.dp,
                                    isActive = isWinner,
                                    isBot = player.isBot,
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = player.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "• $roleLabel",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (player.isBetrayer) DeadOfWinterPalette.BetrayerCrimson else MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                    Text(
                                        text = secret?.let { if (strings.isPersian) it.titleFa else it.titleEn }
                                            ?: strings.t("Main Objective", "هدف اصلی"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = strings.t(
                                            "Zombies: ${player.stats.zombiesKilled} · Searches: ${player.stats.searches} · Crisis: ${player.stats.crisisCardsAdded}",
                                            "زامبی: ${strings.digit(player.stats.zombiesKilled)} · جست‌وجو: ${strings.digit(player.stats.searches)} · بحران: ${strings.digit(player.stats.crisisCardsAdded)}",
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (isWinner) {
                                    Surface(shape = RoundedCornerShape(999.dp), color = BurnishedGold) {
                                        Text(
                                            text = strings.winner,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = DeadOfWinterPalette.WeatheredInk,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onExitToHub,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = if (compact) 38.dp else 48.dp)
                            .testTag("dow_victory_exit_btn"),
                    ) {
                        Text(strings.returnToHall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (canRematch) {
                        BeveledLacquerCtaButton(
                            onClick = onRematch,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = if (compact) 38.dp else 48.dp)
                                .testTag("dow_victory_rematch_btn"),
                        ) {
                            Text(
                                text = strings.rematch,
                                color = IvoryCardSurface,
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
}
