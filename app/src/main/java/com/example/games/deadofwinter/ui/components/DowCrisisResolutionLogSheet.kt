package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.guildNavBarSafePadding
import com.example.games.deadofwinter.model.DowCrisisOutcomeTypes
import com.example.games.deadofwinter.model.DowCrisisResolutionRecord
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowMoraleEventRecord
import com.example.games.deadofwinter.model.DowMoraleSourceTypes
import com.example.games.deadofwinter.ui.DowStrings
import kotlin.math.abs

enum class DowCrisisLogFilter { ALL, CRISES, MORALE }

private sealed interface DowCrisisChronicleItem {
    val stableKey: String
    val round: Int
    val sequenceOrder: Int

    data class Crisis(
        val record: DowCrisisResolutionRecord,
        override val sequenceOrder: Int,
    ) : DowCrisisChronicleItem {
        override val stableKey: String = "crisis_${record.id}_$sequenceOrder"
        override val round: Int = record.round
    }

    data class Morale(
        val record: DowMoraleEventRecord,
        override val sequenceOrder: Int,
    ) : DowCrisisChronicleItem {
        override val stableKey: String = "morale_${record.id}_$sequenceOrder"
        override val round: Int = record.round
    }
}

/**
 * Parchment-styled chronological Crisis Resolution & Morale Delta Log modal bottom sheet.
 * Tracks every resolved Crisis outcome (Prevented, Bonus, Failed) and every Colony Morale shift
 * round-by-round, with filtering and safe clearance above Android 3-button navigation bars.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DowCrisisResolutionLogSheet(
    state: DowGameState,
    strings: DowStrings,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeFilter by remember { mutableStateOf(DowCrisisLogFilter.ALL) }

    val preventedCount = remember(state.crisisHistory) {
        state.crisisHistory.count {
            it.outcome == DowCrisisOutcomeTypes.PREVENTED || it.outcome == DowCrisisOutcomeTypes.BONUS
        }
    }
    val failedCount = remember(state.crisisHistory) {
        state.crisisHistory.count { it.outcome == DowCrisisOutcomeTypes.FAILED }
    }
    val netMoraleDelta = remember(state.moraleHistory) {
        state.moraleHistory.sumOf { it.delta }
    }

    val timelineItems = remember(state.crisisHistory, state.moraleHistory, activeFilter) {
        when (activeFilter) {
            DowCrisisLogFilter.CRISES -> state.crisisHistory
                .mapIndexed { idx, rec -> DowCrisisChronicleItem.Crisis(rec, idx) }
                .sortedWith(compareByDescending<DowCrisisChronicleItem> { it.round }.thenByDescending { it.sequenceOrder })

            DowCrisisLogFilter.MORALE -> state.moraleHistory
                .mapIndexed { idx, rec -> DowCrisisChronicleItem.Morale(rec, idx) }
                .sortedWith(compareByDescending<DowCrisisChronicleItem> { it.round }.thenByDescending { it.sequenceOrder })

            DowCrisisLogFilter.ALL -> {
                val crises = state.crisisHistory.mapIndexed { idx, rec ->
                    DowCrisisChronicleItem.Crisis(rec, idx * 2 + 1)
                }
                val nonCrisisMorale = state.moraleHistory
                    .filter { it.source != DowMoraleSourceTypes.CRISIS || state.crisisHistory.none { c -> c.round == it.round && c.moraleDelta == it.delta } }
                    .mapIndexed { idx, rec ->
                        DowCrisisChronicleItem.Morale(rec, idx * 2)
                    }
                (crises + nonCrisisMorale)
                    .sortedWith(compareByDescending<DowCrisisChronicleItem> { it.round }.thenByDescending { it.sequenceOrder })
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeadOfWinterPalette.SnowdriftPaper,
        contentColor = DeadOfWinterPalette.WeatheredInk,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        modifier = Modifier.testTag("dow_crisis_resolution_log_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .guildNavBarSafePadding()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 1. Wax-Sealed Parchment Header
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DeadOfWinterPalette.CrisisHeaderCrimson,
                border = BorderStroke(1.4.dp, BurnishedGold),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    DeadOfWinterPalette.CrisisHeaderCrimson,
                                    DeadOfWinterPalette.BiohazardDark,
                                ),
                            ),
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(BurnishedGold.copy(alpha = 0.2f))
                            .border(1.3.dp, BurnishedGoldBright, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.t("Crisis & Morale Ledger", "دفترچه بحران و روحیه"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = strings.t(
                                "Chronological crisis resolutions & colony morale shifts",
                                "تاریخچه زمانی نتایج بحران‌ها و تغییرات روحیه کلنی",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = BurnishedGoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dow_crisis_log_close_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.close,
                            tint = IvoryCardSurface,
                        )
                    }
                }
            }

            // 2. Summary Telemetry Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LedgerSummaryTile(
                    label = strings.morale,
                    value = "${strings.digit(state.colony.morale)}/${strings.digit(10)}",
                    accent = when {
                        state.colony.morale <= 3 -> DeadOfWinterPalette.BiohazardCrimson
                        state.colony.morale <= 6 -> DeadOfWinterPalette.NoiseAmber
                        else -> DeadOfWinterPalette.MoraleSafeJade
                    },
                    modifier = Modifier.weight(1f),
                )
                LedgerSummaryTile(
                    label = strings.t("Crises Held", "بحران مهارشده"),
                    value = "${strings.digit(preventedCount)} / ${strings.digit(preventedCount + failedCount)}",
                    accent = if (failedCount > 0) DeadOfWinterPalette.NoiseAmber else DeadOfWinterPalette.MoraleSafeJade,
                    modifier = Modifier.weight(1f),
                )
                val netPrefix = when {
                    netMoraleDelta > 0 -> "+"
                    netMoraleDelta < 0 -> "−"
                    else -> ""
                }
                LedgerSummaryTile(
                    label = strings.t("Net Delta", "تغییر خالص"),
                    value = "$netPrefix${strings.digit(abs(netMoraleDelta))}",
                    accent = when {
                        netMoraleDelta > 0 -> DeadOfWinterPalette.MoraleSafeJade
                        netMoraleDelta < 0 -> DeadOfWinterPalette.BiohazardCrimson
                        else -> DeadOfWinterPalette.WeatheredInkMuted
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            // 3. Filter Chips (All | Crises | Morale)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LedgerFilterChip(
                    selected = activeFilter == DowCrisisLogFilter.ALL,
                    label = strings.t("All", "همه"),
                    count = state.crisisHistory.size + state.moraleHistory.size,
                    strings = strings,
                    testTag = "dow_crisis_log_filter_all",
                    onClick = {
                        haptics.cardTap()
                        activeFilter = DowCrisisLogFilter.ALL
                    },
                    modifier = Modifier.weight(1f),
                )
                LedgerFilterChip(
                    selected = activeFilter == DowCrisisLogFilter.CRISES,
                    label = strings.t("Crises", "بحران‌ها"),
                    count = state.crisisHistory.size,
                    strings = strings,
                    testTag = "dow_crisis_log_filter_crises",
                    onClick = {
                        haptics.cardTap()
                        activeFilter = DowCrisisLogFilter.CRISES
                    },
                    modifier = Modifier.weight(1f),
                )
                LedgerFilterChip(
                    selected = activeFilter == DowCrisisLogFilter.MORALE,
                    label = strings.t("Morale", "روحیه"),
                    count = state.moraleHistory.size,
                    strings = strings,
                    testTag = "dow_crisis_log_filter_morale",
                    onClick = {
                        haptics.cardTap()
                        activeFilter = DowCrisisLogFilter.MORALE
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            // 4. Reverse-Chronological Ledger List or Parchment Empty State
            if (timelineItems.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    border = BorderStroke(1.2.dp, DeadOfWinterPalette.SnowdriftPaperEdge),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dow_crisis_log_empty"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(30.dp),
                        )
                        Text(
                            text = strings.t("No Resolutions Recorded Yet", "هنوز بحرانی ثبت نشده است"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = DeadOfWinterPalette.WeatheredInk,
                        )
                        Text(
                            text = strings.t(
                                "Past crisis outcomes and every colony morale gain or loss will appear here chronologically as rounds progress.",
                                "نتایج بحران‌های گذشته و تمام افزایش‌ها یا کاهش‌های روحیه کلنی به‌ترتیب زمانی در اینجا ثبت می‌شوند.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .testTag("dow_crisis_log_list"),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(timelineItems, key = { it.stableKey }) { entry ->
                        when (entry) {
                            is DowCrisisChronicleItem.Crisis -> CrisisResolutionLedgerCard(
                                record = entry.record,
                                strings = strings,
                            )
                            is DowCrisisChronicleItem.Morale -> MoraleEventLedgerCard(
                                record = entry.record,
                                strings = strings,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun LedgerSummaryTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(1.1.dp, accent.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = DeadOfWinterPalette.WeatheredInkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                color = accent,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LedgerFilterChip(
    selected: Boolean,
    label: String,
    count: Int,
    strings: DowStrings,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = "$label (${strings.digit(count)})",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = DeadOfWinterPalette.CrisisHeaderCrimson,
            selectedLabelColor = IvoryCardSurface,
            containerColor = DeadOfWinterPalette.SnowdriftPaper,
            labelColor = DeadOfWinterPalette.WeatheredInk,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = DeadOfWinterPalette.SnowdriftPaperEdge,
            selectedBorderColor = BurnishedGold,
        ),
        modifier = modifier.testTag(testTag),
    )
}

@Composable
private fun CrisisResolutionLedgerCard(
    record: DowCrisisResolutionRecord,
    strings: DowStrings,
) {
    val isFailed = record.outcome == DowCrisisOutcomeTypes.FAILED
    val isBonus = record.outcome == DowCrisisOutcomeTypes.BONUS
    val accent = when {
        isFailed -> DeadOfWinterPalette.BiohazardCrimson
        isBonus -> DeadOfWinterPalette.MoraleSafeJade
        else -> BurnishedGold
    }
    val outcomeLabel = when {
        isFailed -> strings.t("CRISIS FAILED", "شکست در بحران")
        isBonus -> strings.t("PREVENTED · BONUS", "مهار + پاداش")
        else -> strings.t("PREVENTED", "مهار شد")
    }
    val title = if (strings.isPersian && record.titleFa.isNotBlank()) record.titleFa else record.titleEn

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(1.3.dp, accent.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dow_crisis_log_item_${record.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RoundTagPill(round = record.round, accent = accent, strings = strings)
                Icon(
                    imageVector = if (isFailed) Icons.Default.Warning else Icons.Default.CheckCircle,
                    contentDescription = outcomeLabel,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = DeadOfWinterPalette.WeatheredInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                SignedMoralePill(delta = record.moraleDelta, strings = strings, tagSuffix = record.id)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (isFailed) {
                    DowStatusHint(
                        titleEn = "Failed crisis",
                        titleFa = "شکست بحران",
                        bodyEn = "A failed crisis means the colony missed the required contributions. This resolution finished at ${record.score} of ${record.needed} and cost ${record.moraleDelta} Morale. Apply the printed penalty (zombies and/or waste) shown on the card.",
                        bodyFa = "شکست بحران یعنی کلنی کمک‌های لازم را نرسانده است. این حل با ${strings.digit(record.score)} از ${strings.digit(record.needed)} تمام شد و ${strings.digit(record.moraleDelta)} روحیه گرفت. جریمه چاپ‌شده (زامبی و/یا زباله) که روی کارت آمده اعمال می‌شود.",
                        strings = strings,
                        testTag = "dow_status_hint_crisis_failed_${record.id}",
                        popoverTestTag = "dow_status_hint_popover_crisis_failed_${record.id}",
                    ) {
                        Text(
                            text = "$outcomeLabel · ${strings.ratio(record.score, record.needed)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                        )
                    }
                } else {
                    Text(
                        text = "$outcomeLabel · ${strings.ratio(record.score, record.needed)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                    )
                }
                Text(
                    text = strings.t(
                        "Morale -> ${record.moraleAfter}",
                        "روحیه ← ${strings.digit(record.moraleAfter)}",
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = DeadOfWinterPalette.WeatheredInkMuted,
                )
            }

            if (isFailed && (record.zombiesAdded > 0 || record.wasteAdded > 0)) {
                Text(
                    text = buildString {
                        if (record.zombiesAdded > 0) {
                            append(
                                strings.t(
                                    "+${record.zombiesAdded} zombies added",
                                    "+${strings.digit(record.zombiesAdded)} زامبی اضافه شد",
                                ),
                            )
                        }
                        if (record.wasteAdded > 0) {
                            if (isNotEmpty()) append(" · ")
                            append(
                                strings.t(
                                    "+${record.wasteAdded} waste",
                                    "+${strings.digit(record.wasteAdded)} زباله",
                                ),
                            )
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = DeadOfWinterPalette.BiohazardCrimson,
                )
            }
        }
    }
}

@Composable
private fun MoraleEventLedgerCard(
    record: DowMoraleEventRecord,
    strings: DowStrings,
) {
    val isGain = record.delta > 0
    val accent = if (isGain) DeadOfWinterPalette.MoraleSafeJade else DeadOfWinterPalette.BiohazardCrimson
    val icon: ImageVector = when (record.source) {
        DowMoraleSourceTypes.STARVATION -> Icons.Default.Restaurant
        DowMoraleSourceTypes.WASTE -> Icons.Default.DeleteOutline
        DowMoraleSourceTypes.SURVIVOR_DEATH -> Icons.Default.LocalHospital
        DowMoraleSourceTypes.CROSSROADS -> Icons.Default.Explore
        DowMoraleSourceTypes.PANIC -> Icons.Default.Warning
        DowMoraleSourceTypes.IMPROVEMENT -> Icons.Default.Build
        DowMoraleSourceTypes.EXILE -> Icons.Default.Gavel
        DowMoraleSourceTypes.CRISIS -> Icons.Default.Shield
        else -> if (isGain) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown
    }
    val reason = if (strings.isPersian && record.reasonFa.isNotBlank()) record.reasonFa else record.reasonEn

    Surface(
        shape = RoundedCornerShape(13.dp),
        color = DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dow_morale_log_item_${record.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RoundTagPill(round = record.round, accent = accent, strings = strings)
            Icon(
                imageVector = icon,
                contentDescription = reason,
                tint = accent,
                modifier = Modifier.size(16.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = reason,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = DeadOfWinterPalette.WeatheredInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = strings.t(
                        "Morale ${record.moraleBefore} -> ${record.moraleAfter}",
                        "روحیه ${strings.digit(record.moraleBefore)} ← ${strings.digit(record.moraleAfter)}",
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = DeadOfWinterPalette.WeatheredInkMuted,
                )
            }
            SignedMoralePill(delta = record.delta, strings = strings, tagSuffix = record.id)
        }
    }
}

@Composable
private fun RoundTagPill(
    round: Int,
    accent: Color,
    strings: DowStrings,
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.55f)),
    ) {
        Text(
            text = strings.t("R$round", "د${strings.digit(round)}"),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Black,
                fontSize = 10.sp,
            ),
            color = accent,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun SignedMoralePill(
    delta: Int,
    strings: DowStrings,
    tagSuffix: String,
) {
    val bg = when {
        delta > 0 -> DeadOfWinterPalette.MoraleSafeJade
        delta < 0 -> DeadOfWinterPalette.BiohazardCrimson
        else -> DeadOfWinterPalette.WeatheredInkMuted
    }
    val text = when {
        delta > 0 -> "+${strings.digit(delta)}"
        delta < 0 -> "−${strings.digit(abs(delta))}"
        else -> strings.digit(0)
    }
    DowStatusHint(
        titleEn = "Morale change",
        titleFa = "تغییر روحیه",
        bodyEn = when {
            delta < 0 -> "Morale fell by ${abs(delta)}. The colony loses at 0 morale; failed crises, starvation, and waste are common causes."
            delta > 0 -> "Morale rose by $delta. Positive morale keeps the colony alive but does not complete the main objective."
            else -> "No morale change from this entry."
        },
        bodyFa = when {
            delta < 0 -> "روحیه ${strings.digit(abs(delta))} کاهش یافت. کلنی با رسیدن روحیه به صفر می‌بازد؛ شکست بحران، قحطی و زباله از دلایل رایج هستند."
            delta > 0 -> "روحیه ${strings.digit(delta)} افزایش یافت. روحیه مثبت کلنی را زنده نگه می‌دارد اما هدف اصلی را کامل نمی‌کند."
            else -> "این مورد تغییری در روحیه ایجاد نکرد."
        },
        strings = strings,
        testTag = "dow_status_hint_morale_delta_$tagSuffix",
        popoverTestTag = "dow_status_hint_popover_morale_delta_$tagSuffix",
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = bg,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = IvoryCardSurface,
                    modifier = Modifier.size(10.dp),
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                    ),
                    color = IvoryCardSurface,
                )
            }
        }
    }
}
