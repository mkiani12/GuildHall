package com.example.games.hokm.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.HokmPalette
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.hokm.model.HokmPlayMode
import com.example.games.hokm.stats.HokmCareerStats
import com.example.games.hokm.stats.HokmMatchRecord
import com.example.games.hokm.ui.components.HokmCareerHeroCard
import com.example.games.hokm.ui.components.HokmHonorsShowcaseGrid
import com.example.games.hokm.ui.components.HokmMasteryBreakdownCard
import com.example.games.hokm.ui.components.HokmMatchHistoryCard

enum class HokmHistoryResultFilter {
    ALL,
    WINS,
    LOSSES,
    HONORS,
}

/**
 * Dedicated Persian Hokm Player Statistics Tracker & Expandable Match History Screen
 * integrated into GuildHall Profile Stats.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HokmStatsScreen(
    displayName: String,
    stats: HokmCareerStats,
    records: List<HokmMatchRecord>,
    onPlayHokm: () -> Unit,
    onClearLocalHistory: () -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val isFa = strings.isPersian
    val haptics = rememberBoardHaptics()

    var resultFilter by remember { mutableStateOf(HokmHistoryResultFilter.ALL) }
    var modeFilter by remember { mutableStateOf<HokmPlayMode?>(null) }
    var expandedMatchIds by remember { mutableStateOf(setOf<String>()) }
    var showClearDialog by remember { mutableStateOf(false) }

    val hasLocalOnlyRecords = remember(records) { records.any { !it.syncedToCloud } }

    val filteredRecords = remember(records, resultFilter, modeFilter) {
        records.filter { rec ->
            val matchesResult = when (resultFilter) {
                HokmHistoryResultFilter.ALL -> true
                HokmHistoryResultFilter.WINS -> rec.wonMatch
                HokmHistoryResultFilter.LOSSES -> !rec.wonMatch
                HokmHistoryResultFilter.HONORS -> rec.hasSpecialHonors
            }
            val matchesMode = modeFilter == null || rec.mode == modeFilter
            matchesResult && matchesMode
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isFa) "آمار و تاریخچه حُکم" else "Persian Hokm Stats",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onBack()
                        },
                        modifier = Modifier.testTag("hokm_stats_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backLabel,
                        )
                    }
                },
                actions = {
                    if (hasLocalOnlyRecords) {
                        IconButton(
                            onClick = {
                                haptics.cardTap()
                                showClearDialog = true
                            },
                            modifier = Modifier.testTag("hokm_stats_clear_local_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = if (isFa) "پاکسازی تاریخچه محلی" else "Clear local history",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("hokm_stats_screen"),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .testTag("hokm_stats_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 1. Royal Career Hero Banner & Win-Rate Gauge
                item(key = "hero") {
                    HokmCareerHeroCard(
                        displayName = displayName,
                        stats = stats,
                        strings = strings,
                    )
                }

                // 2. Kot, Hakem Koti, Baam & Hakem Mastery Honors Grid
                item(key = "honors") {
                    HokmHonorsShowcaseGrid(
                        stats = stats,
                        strings = strings,
                    )
                }

                // 3. Hands, Tricks, Trump Call Distribution & Play Modes
                item(key = "mastery") {
                    HokmMasteryBreakdownCard(
                        stats = stats,
                        strings = strings,
                    )
                }

                // 4. Match History Header & Filters
                item(key = "history_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = if (isFa) {
                                    "تاریخچه مسابقات حکم (${strings.digits(filteredRecords.size)})"
                                } else {
                                    "Hokm Match History (${filteredRecords.size})"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        // Outcome Filter Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HokmHistoryResultFilter.entries.forEach { filter ->
                                val label = when (filter) {
                                    HokmHistoryResultFilter.ALL -> if (isFa) "همه" else "All"
                                    HokmHistoryResultFilter.WINS -> if (isFa) "بردها" else "Wins"
                                    HokmHistoryResultFilter.LOSSES -> if (isFa) "باخت‌ها" else "Losses"
                                    HokmHistoryResultFilter.HONORS -> if (isFa) "کُت و بام" else "Kot & Baam"
                                }
                                FilterChip(
                                    selected = resultFilter == filter,
                                    onClick = {
                                        haptics.cardTap()
                                        resultFilter = filter
                                    },
                                    label = { Text(label, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = HokmPalette.SeatCardActive,
                                        selectedLabelColor = HokmPalette.HakemCrownGold,
                                    ),
                                    modifier = Modifier.testTag("hokm_stats_filter_${filter.name}"),
                                )
                            }
                        }

                        // Mode Filter Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val modeOptions = listOf<Pair<HokmPlayMode?, String>>(
                                null to (if (isFa) "همه حالت‌ها" else "All Modes"),
                                HokmPlayMode.ONLINE to strings.modeLabelOnline,
                                HokmPlayMode.NEARBY to strings.modeLabelNearbyLocal,
                                HokmPlayMode.PASS_AND_PLAY to strings.modeLabelPassAndPlay,
                            )
                            modeOptions.forEach { (mode, label) ->
                                val tagKey = mode?.name ?: "ALL"
                                FilterChip(
                                    selected = modeFilter == mode,
                                    onClick = {
                                        haptics.cardTap()
                                        modeFilter = mode
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("hokm_stats_mode_$tagKey"),
                                )
                            }
                        }
                    }
                }

                // 5. History List or Illustrated Empty State
                if (records.isEmpty()) {
                    item(key = "empty_all") {
                        HokmStatsEmptyStateCard(
                            isFilteredEmpty = false,
                            onPlayHokm = {
                                haptics.cardTap()
                                onPlayHokm()
                            },
                            onResetFilters = {},
                        )
                    }
                } else if (filteredRecords.isEmpty()) {
                    item(key = "empty_filtered") {
                        HokmStatsEmptyStateCard(
                            isFilteredEmpty = true,
                            onPlayHokm = onPlayHokm,
                            onResetFilters = {
                                haptics.cardTap()
                                resultFilter = HokmHistoryResultFilter.ALL
                                modeFilter = null
                            },
                        )
                    }
                } else {
                    items(items = filteredRecords, key = { it.matchId }) { rec ->
                        val isExpanded = rec.matchId in expandedMatchIds
                        HokmMatchHistoryCard(
                            record = rec,
                            expanded = isExpanded,
                            onToggleExpand = {
                                haptics.cardTap()
                                expandedMatchIds = if (isExpanded) {
                                    expandedMatchIds - rec.matchId
                                } else {
                                    expandedMatchIds + rec.matchId
                                }
                            },
                            strings = strings,
                        )
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (showClearDialog) {
        GuildEdgeToEdgeDialog(
            onDismissRequest = { showClearDialog = false },
            scrimColor = MahoganyInk.copy(alpha = 0.62f),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .padding(horizontal = 20.dp)
                    .testTag("hokm_stats_clear_dialog"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.4.dp, BurnishedGold.copy(alpha = 0.72f)),
                shadowElevation = 10.dp,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (isFa) "پاکسازی تاریخچه محلی حُکم؟" else "Clear Local Hokm History?",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isFa) {
                            "مسابقات محلی همگام‌سازی‌نشده از این دستگاه حذف می‌شوند. سوابق ذخیره شده در فضای ابری حفظ خواهند شد."
                        } else {
                            "Unsynced local Hokm matches on this device will be removed. Cloud-synced records remain preserved."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { showClearDialog = false },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hokm_stats_cancel_clear_btn"),
                        ) {
                            Text(strings.cancelLabel)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                showClearDialog = false
                                onClearLocalHistory()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hokm_stats_confirm_clear_btn"),
                        ) {
                            Text(if (isFa) "پاکسازی" else "Clear")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HokmStatsEmptyStateCard(
    isFilteredEmpty: Boolean,
    onPlayHokm: () -> Unit,
    onResetFilters: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val isFa = strings.isPersian

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hokm_stats_empty_state"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            com.example.core.ui.AsyncDrawableImage(
                resId = R.drawable.img_hokm_icon_royal,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                targetWidthDp = 58.dp,
                targetHeightDp = 58.dp,
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.4.dp, BurnishedGold, RoundedCornerShape(14.dp)),
            )
            Text(
                text = if (isFilteredEmpty) {
                    if (isFa) "مسابقه‌ای با این فیلتر یافت نشد" else "No Matches Match These Filters"
                } else {
                    if (isFa) "هنوز مسابقه‌ای در حُکم ثبت نشده است" else "No Hokm Matches Recorded Yet"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (isFilteredEmpty) {
                    if (isFa) "فیلترها را بازنشانی کنید تا کل تاریخچه مسابقات شما نمایش داده شود." else "Reset your active filters to view your full Persian Hokm match history."
                } else {
                    if (isFa) {
                        "یک دست حُکم بازی کنید تا درصد پیروزی، کُت، حاکم کُتی، بام و شرح دست‌به‌دست مسابقات شما ثبت شود."
                    } else {
                        "Complete a game of Hokm to track your win rate, Kot & Hakem Koti sweeps, 13–0 Baam slams, favorite trumps, and round-by-round history."
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (isFilteredEmpty) {
                Button(
                    onClick = onResetFilters,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HokmPalette.SeatCardActive,
                        contentColor = IvoryCardSurface,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hokm_stats_reset_filters_btn"),
                ) {
                    Text(if (isFa) "نمایش همه مسابقات" else "Show All Matches", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onPlayHokm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HokmPalette.SeatCardActive,
                        contentColor = HokmPalette.HakemCrownGold,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hokm_stats_play_now_btn"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isFa) "شروع بازی حُکم" else "Play Hokm", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
