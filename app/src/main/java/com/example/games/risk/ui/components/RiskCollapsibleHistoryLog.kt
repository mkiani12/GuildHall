package com.example.games.risk.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.games.risk.model.RiskLogEntry
import com.example.games.risk.ui.RiskStringBundle

enum class RiskHistoryFilter {
    ALL,
    BATTLES,
    REINFORCE,
    MOVES,
}

fun RiskLogEntry.matchesFilter(filter: RiskHistoryFilter): Boolean = when (filter) {
    RiskHistoryFilter.ALL -> true
    RiskHistoryFilter.BATTLES ->
        category == "BATTLE" || category == "CONQUEST" || category == "VICTORY" ||
            (category == "DIPLOMACY" && summary.startsWith("BETRAYAL", ignoreCase = true))
    RiskHistoryFilter.REINFORCE -> category == "REINFORCE" || category == "CARD"
    RiskHistoryFilter.MOVES -> category == "MOVE" || category == "INFO" || category == "DIPLOMACY"
}

/**
 * Collapsible War Chronicle / History Log for Risk: Global Conquest.
 * - Collapsed: compact gilded ticker strip displaying the latest recorded move, battle, or reinforcement
 *   plus total event count and animated chevron toggle.
 * - Expanded: smooth spring drawer with category filter chips (All / Battles / Reinforce / Moves)
 *   and a scrollable reverse-chronological timeline of every session event.
 */
@Composable
fun RiskCollapsibleHistoryLog(
    entries: List<RiskLogEntry>,
    expanded: Boolean,
    strings: RiskStringBundle,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberBoardHaptics()
    var activeFilter by rememberSaveable { mutableStateOf(RiskHistoryFilter.ALL) }

    val latestEntry = entries.lastOrNull()
    val filteredEntries = remember(entries, activeFilter) {
        entries.asReversed().filter { it.matchesFilter(activeFilter) }
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "risk_history_chevron",
    )

    val containerBg = if (isDark) Color(0xFF1E1613) else MaterialTheme.colorScheme.surface
    val borderColor = BurnishedGold.copy(alpha = if (expanded) 0.78f else 0.45f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerBg,
        tonalElevation = if (expanded) 6.dp else 2.dp,
        shadowElevation = if (expanded) 8.dp else 2.dp,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("risk_collapsible_history_log"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Collapsible Header Ticker Bar (meets 48.dp minimum touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable {
                        haptics.cardTap()
                        onToggleExpanded()
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("risk_history_toggle_bar"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val latestVisual = latestEntry?.let { categoryVisual(it.category, it.summary) }
                    ?: CategoryVisual(Icons.Default.History, BurnishedGold)

                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(latestVisual.accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = latestVisual.icon,
                        contentDescription = strings.historyLogTitle,
                        tint = latestVisual.accent,
                        modifier = Modifier.size(15.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = strings.historyLogTitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
                            ),
                            color = BurnishedGold,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BurnishedGold.copy(alpha = 0.2f),
                        ) {
                            Text(
                                text = strings.digits(entries.size),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (isDark) BurnishedGoldBright else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(
                        text = latestEntry?.let { "T${strings.digits(it.turn)} · ${it.summary}" }
                            ?: strings.emptyHistoryLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = if (expanded) strings.collapseHistoryLabel else strings.expandHistoryLabel,
                    tint = BurnishedGold,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation),
                )
            }

            // Smooth Expandable Chronicle Drawer
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMedium)) + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                ) {
                    HorizontalDivider(color = BurnishedGold.copy(alpha = 0.3f))

                    // Category Filter Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val filters = listOf(
                            RiskHistoryFilter.ALL to strings.filterAllLabel,
                            RiskHistoryFilter.BATTLES to strings.filterBattlesLabel,
                            RiskHistoryFilter.REINFORCE to strings.filterReinforceLabel,
                            RiskHistoryFilter.MOVES to strings.filterMovesLabel,
                        )
                        filters.forEach { (filter, label) ->
                            val count = entries.count { it.matchesFilter(filter) }
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = {
                                    haptics.cardTap()
                                    activeFilter = filter
                                },
                                label = {
                                    Text(
                                        text = "$label (${strings.digits(count)})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag("risk_history_filter_${filter.name}"),
                            )
                        }
                    }

                    if (filteredEntries.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.emptyHistoryLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 96.dp, max = 212.dp)
                                .padding(horizontal = 12.dp)
                                .testTag("risk_history_list"),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(filteredEntries, key = { it.id }) { entry ->
                                HistoryEntryRow(entry = entry, strings = strings)
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class CategoryVisual(
    val icon: ImageVector,
    val accent: Color,
)

private fun categoryVisual(category: String, summary: String = ""): CategoryVisual = when (category) {
    "BATTLE" -> CategoryVisual(Icons.Default.Casino, LacquerRed)
    "CONQUEST" -> CategoryVisual(Icons.Default.Flag, BurnishedGoldBright)
    "VICTORY" -> CategoryVisual(Icons.Default.EmojiEvents, BurnishedGoldBright)
    "REINFORCE" -> CategoryVisual(Icons.Default.Shield, ImperialJade)
    "CARD" -> CategoryVisual(Icons.Default.Style, Color(0xFFD99B29))
    "MOVE" -> CategoryVisual(Icons.AutoMirrored.Filled.CompareArrows, Color(0xFF3E6FA8))
    "DIPLOMACY" -> if (summary.startsWith("BETRAYAL", ignoreCase = true)) {
        CategoryVisual(Icons.Default.Groups, LacquerRed)
    } else {
        CategoryVisual(Icons.Default.Groups, ImperialJade)
    }
    else -> CategoryVisual(Icons.Default.Info, BurnishedGold)
}

@Composable
private fun HistoryEntryRow(
    entry: RiskLogEntry,
    strings: RiskStringBundle,
) {
    val visual = categoryVisual(entry.category, entry.summary)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, visual.accent.copy(alpha = 0.32f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("risk_history_item_${entry.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(visual.accent),
            )
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(visual.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = visual.icon,
                    contentDescription = entry.category,
                    tint = visual.accent,
                    modifier = Modifier.size(14.dp),
                )
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = visual.accent.copy(alpha = 0.16f),
            ) {
                Text(
                    text = "T${strings.digits(entry.turn)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                    ),
                    color = visual.accent,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            Text(
                text = entry.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
