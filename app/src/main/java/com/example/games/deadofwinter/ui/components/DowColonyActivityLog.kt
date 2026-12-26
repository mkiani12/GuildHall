package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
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
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLogEntry
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Filter categories for the Colony Hub's parchment Activity Log ledger.
 */
enum class DowActivityFilter {
    ALL,
    MOVEMENTS,
    LOCATION_ACTIONS,
}

/**
 * The six core outer board-game locations tracked in the Colony Activity Log.
 */
val DOW_SIX_CORE_LOCATION_IDS: List<String> = listOf(
    DowBoard.POLICE,
    DowBoard.GROCERY,
    DowBoard.SCHOOL,
    DowBoard.LIBRARY,
    DowBoard.HOSPITAL,
    DowBoard.GAS,
)

/**
 * Enriched log record with attributed board location and movement/action classification.
 */
data class DowActivityLogItem(
    val entry: DowLogEntry,
    val locationId: String?,
    val isMovement: Boolean,
    val isLocationAction: Boolean,
)

private val LOCATION_ACTION_CATEGORIES: Set<String> = setOf(
    "SEARCH",
    "ATTACK",
    "BARRICADE",
    "WASTE",
    "ABILITY",
    "CARD",
    "BANDIT",
    "RAXXON",
    "IMPROVEMENT",
    "BETRAYAL",
    "CROSSROADS",
    "CRISIS",
    "VOTE",
    "DEATH",
    "ZOMBIE",
    "COLONY",
    "PANIC",
    "REST",
)

/**
 * Detects which physical Dead of Winter location (one of the 6 outer locations, Colony, or an
 * active expansion site) an engine log entry refers to. For MOVE entries, prioritizes the
 * destination portion after " to " so travel from The Colony to Hospital attributes to Hospital.
 */
fun detectLocationIdFromLog(entry: DowLogEntry): String? {
    val rawSummary = entry.summary.trim()
    val rawArgs = entry.args.joinToString(" ")
    val combined = "$rawSummary $rawArgs".lowercase()

    // For MOVE logs ("Alice moves to Hospital..."), inspect the destination clause first.
    val destinationSlice = if (entry.category.equals("MOVE", ignoreCase = true)) {
        val toIdx = combined.lastIndexOf(" to ")
        if (toIdx >= 0) combined.substring(toIdx + 4) else combined
    } else {
        null
    }

    fun matchIn(text: String): String? {
        // Check all outer locations first (longer / more specific names before generic colony)
        for (loc in DowBoard.allLocations) {
            if (text.contains(loc.nameEn.lowercase()) ||
                text.contains(loc.nameFa.lowercase()) ||
                text.contains(loc.id.lowercase())
            ) {
                return loc.id
            }
        }
        if (text.contains("the colony") || text.contains("colony") || text.contains("کلنی")) {
            return DowBoard.COLONY_ID
        }
        return null
    }

    if (destinationSlice != null) {
        matchIn(destinationSlice)?.let { return it }
    }
    return matchIn(combined)
}

/**
 * Produces the privacy-safe, filtered, newest-first Activity Log list for [viewerId].
 * Private Betrayer or player-only intel entries (`privateToPlayerId != null`) are strictly hidden
 * from all other players.
 */
fun filterActivityLog(
    state: DowGameState,
    viewerId: String?,
    filter: DowActivityFilter = DowActivityFilter.ALL,
    locationFilterId: String? = null,
): List<DowActivityLogItem> {
    return state.log
        .asSequence()
        .filter { entry ->
            entry.privateToPlayerId == null || entry.privateToPlayerId == viewerId
        }
        .map { entry ->
            val locationId = detectLocationIdFromLog(entry)
            val isMove = entry.category.equals("MOVE", ignoreCase = true)
            val isAction = !isMove && (
                entry.category.uppercase() in LOCATION_ACTION_CATEGORIES || locationId != null
                )
            DowActivityLogItem(
                entry = entry,
                locationId = locationId,
                isMovement = isMove,
                isLocationAction = isAction,
            )
        }
        .filter { item ->
            when (filter) {
                DowActivityFilter.ALL -> true
                DowActivityFilter.MOVEMENTS -> item.isMovement
                DowActivityFilter.LOCATION_ACTIONS -> item.isLocationAction
            }
        }
        .filter { item ->
            locationFilterId == null || item.locationId == locationFilterId
        }
        .toList()
        .asReversed()
}

/**
 * Scrollable, parchment-styled Colony Hub Activity Log mimicking a weathered physical Dead of
 * Winter field ledger. Tracks player movements and actions across the six outer locations
 * (Police Station, Grocery Store, School, Library, Hospital, Gas Station) and the Colony.
 */
@Composable
fun DowColonyActivityLogCard(
    state: DowGameState,
    viewerId: String?,
    strings: DowStrings,
    onInspectLocation: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    var selectedFilter by rememberSaveable { mutableStateOf(DowActivityFilter.ALL) }
    var selectedLocationId by rememberSaveable { mutableStateOf<String?>(null) }

    val allVisible = remember(state.log, viewerId) {
        filterActivityLog(state = state, viewerId = viewerId)
    }
    val filteredEntries = remember(state.log, viewerId, selectedFilter, selectedLocationId) {
        filterActivityLog(
            state = state,
            viewerId = viewerId,
            filter = selectedFilter,
            locationFilterId = selectedLocationId,
        )
    }
    val countsByLocation = remember(allVisible) {
        allVisible.mapNotNull { it.locationId }.groupingBy { it }.eachCount()
    }

    val scrollState = rememberScrollState()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .testTag("dow_colony_activity_log"),
        shape = RoundedCornerShape(16.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(1.8.dp, BurnishedGold),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Weathered parchment ledger background lines & crimson margin rule
            ParchmentLedgerBackdrop(modifier = Modifier.matchParentSize())

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Masthead header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(DeadOfWinterPalette.CrossroadsHeaderAmber),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = strings.t("Activity Log", "دفتر رویدادها"),
                                tint = DeadOfWinterPalette.SnowdriftPaper,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column {
                            Text(
                                text = strings.t("COLONY ACTIVITY LOG", "دفتر رویدادهای کلنی"),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                                ),
                                color = DeadOfWinterPalette.WeatheredInk,
                            )
                            Text(
                                text = strings.t(
                                    "Movements & actions across the 6 locations",
                                    "حرکت‌ها و اقدام‌ها در ۶ مکان بیرونی",
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = DeadOfWinterPalette.WeatheredInkMuted,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = DeadOfWinterPalette.CrossroadsHeaderAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.8f)),
                    ) {
                        Text(
                            text = strings.digit(filteredEntries.size),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                            color = DeadOfWinterPalette.WeatheredInk,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }

                // Filter bar: Category pills + 6 Core Location pills
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dow_activity_log_filters"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ActivityFilterChip(
                            label = strings.t("All", "همه"),
                            selected = selectedFilter == DowActivityFilter.ALL && selectedLocationId == null,
                            accent = DeadOfWinterPalette.CrossroadsHeaderAmber,
                            tag = "dow_activity_filter_all",
                            onClick = {
                                haptics.cardTap()
                                selectedFilter = DowActivityFilter.ALL
                                selectedLocationId = null
                            },
                        )
                        ActivityFilterChip(
                            label = strings.t("Moves", "حرکت‌ها"),
                            selected = selectedFilter == DowActivityFilter.MOVEMENTS,
                            accent = DeadOfWinterPalette.GlacierIceDeep,
                            tag = "dow_activity_filter_moves",
                            onClick = {
                                haptics.cardTap()
                                selectedFilter = if (selectedFilter == DowActivityFilter.MOVEMENTS) {
                                    DowActivityFilter.ALL
                                } else {
                                    DowActivityFilter.MOVEMENTS
                                }
                            },
                        )
                        ActivityFilterChip(
                            label = strings.t("Location Actions", "اقدام مکان‌ها"),
                            selected = selectedFilter == DowActivityFilter.LOCATION_ACTIONS,
                            accent = DeadOfWinterPalette.CrisisHeaderCrimson,
                            tag = "dow_activity_filter_actions",
                            onClick = {
                                haptics.cardTap()
                                selectedFilter = if (selectedFilter == DowActivityFilter.LOCATION_ACTIONS) {
                                    DowActivityFilter.ALL
                                } else {
                                    DowActivityFilter.LOCATION_ACTIONS
                                }
                            },
                        )
                    }

                    // Six outer locations + Colony quick filter strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        val locationChoices = DOW_SIX_CORE_LOCATION_IDS + DowBoard.COLONY_ID
                        locationChoices.forEach { locId ->
                            val count = countsByLocation[locId] ?: 0
                            val shortName = shortLocationLabel(locId, strings)
                            val active = selectedLocationId == locId
                            ActivityFilterChip(
                                label = if (count > 0) "$shortName (${strings.digit(count)})" else shortName,
                                selected = active,
                                accent = if (locId == DowBoard.COLONY_ID) {
                                    DeadOfWinterPalette.SurvivorHeaderSlate
                                } else {
                                    DeadOfWinterPalette.BarricadeTimberDark
                                },
                                tag = "dow_activity_loc_$locId",
                                onClick = {
                                    haptics.cardTap()
                                    selectedLocationId = if (active) null else locId
                                },
                            )
                        }
                    }
                }

                // Scrollable parchment ledger viewport
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 236.dp)
                            .verticalScroll(scrollState)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("dow_colony_activity_log_scroll"),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (filteredEntries.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = strings.t(
                                        "No movements or actions recorded here yet.",
                                        "هنوز حرکت یا اقدامی برای این بخش ثبت نشده است.",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeadOfWinterPalette.WeatheredInkMuted,
                                )
                            }
                        } else {
                            filteredEntries.forEachIndexed { index, item ->
                                ActivityLogRow(
                                    item = item,
                                    strings = strings,
                                    onInspectLocation = { locId ->
                                        haptics.cardTap()
                                        onInspectLocation(locId)
                                    },
                                )
                                if (index < filteredEntries.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.16f)),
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

@Composable
private fun ActivityLogRow(
    item: DowActivityLogItem,
    strings: DowStrings,
    onInspectLocation: (String) -> Unit,
) {
    val (icon, badgeLabel, badgeColor) = activityBadgeMeta(item.entry.category, strings)
    val locId = item.locationId
    val locName = locId?.let { DowBoard.nameFor(it, strings.isPersian) }
    val inspectableOuter = locId != null && locId != DowBoard.COLONY_ID

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dow_activity_entry_${item.entry.id}"),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Round wax/brass stamp
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = DeadOfWinterPalette.SurvivorHeaderSlate,
            ) {
                Text(
                    text = "R${strings.digit(item.entry.round)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                    ),
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                )
            }

            // Action category pill
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = badgeColor.copy(alpha = 0.14f),
                border = BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = badgeLabel,
                        tint = badgeColor,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = badgeColor,
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Attributed location tag (tappable to jump to that outer location)
            if (locName != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    border = BorderStroke(
                        width = 0.9.dp,
                        color = if (inspectableOuter) BurnishedGold else DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.4f),
                    ),
                    modifier = if (inspectableOuter) {
                        Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onInspectLocation(locId) }
                            .testTag("dow_activity_inspect_${item.entry.id}")
                    } else {
                        Modifier
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = if (inspectableOuter) DeadOfWinterPalette.CrossroadsHeaderAmber else DeadOfWinterPalette.WeatheredInkMuted,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = locName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = DeadOfWinterPalette.WeatheredInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Text(
            text = item.entry.summary,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = DeadOfWinterPalette.WeatheredInk,
        )
    }
}

@Composable
private fun ActivityFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent else DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.7f),
        border = BorderStroke(
            width = if (selected) 1.3.dp else 0.9.dp,
            color = if (selected) BurnishedGoldBright else DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.35f),
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 32.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                ),
                color = if (selected) DeadOfWinterPalette.SnowdriftPaper else DeadOfWinterPalette.WeatheredInk,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ParchmentLedgerBackdrop(modifier: Modifier = Modifier) {
    val inkLine = DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.10f)
    val marginRule = DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.16f)
    val agedEdge = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.55f)

    Canvas(modifier = modifier) {
        // Warm aged edge vignette
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(agedEdge, Color.Transparent, agedEdge),
            ),
        )
        // Faint horizontal ruled parchment lines
        val spacing = 24.dp.toPx()
        var y = spacing
        while (y < size.height) {
            drawLine(
                color = inkLine,
                start = Offset(10.dp.toPx(), y),
                end = Offset(size.width - 10.dp.toPx(), y),
                strokeWidth = 0.8.dp.toPx(),
            )
            y += spacing
        }
        // Subtle vertical red margin ledger rule
        val marginX = 20.dp.toPx()
        drawLine(
            color = marginRule,
            start = Offset(marginX, 8.dp.toPx()),
            end = Offset(marginX, size.height - 8.dp.toPx()),
            strokeWidth = 1.dp.toPx(),
        )
    }
}

private fun shortLocationLabel(locationId: String, strings: DowStrings): String = when (locationId) {
    DowBoard.POLICE -> strings.t("Police", "کلانتری")
    DowBoard.GROCERY -> strings.t("Grocery", "فروشگاه")
    DowBoard.SCHOOL -> strings.t("School", "مدرسه")
    DowBoard.LIBRARY -> strings.t("Library", "کتابخانه")
    DowBoard.HOSPITAL -> strings.t("Hospital", "بیمارستان")
    DowBoard.GAS -> strings.t("Gas Station", "پمپ بنزین")
    DowBoard.COLONY_ID -> strings.t("Colony", "کلنی")
    else -> DowBoard.nameFor(locationId, strings.isPersian)
}

private fun activityBadgeMeta(category: String, strings: DowStrings): Triple<ImageVector, String, Color> =
    when (category.uppercase()) {
        "MOVE" -> Triple(Icons.AutoMirrored.Filled.DirectionsWalk, strings.t("MOVED", "حرکت"), DeadOfWinterPalette.GlacierIceDeep)
        "SEARCH" -> Triple(Icons.Default.Search, strings.t("SEARCH", "جست‌وجو"), DeadOfWinterPalette.CrossroadsHeaderAmber)
        "ATTACK" -> Triple(Icons.Default.Gavel, strings.t("ATTACK", "حمله"), DeadOfWinterPalette.BiohazardCrimson)
        "BARRICADE" -> Triple(Icons.Default.Shield, strings.t("BARRICADE", "سنگر"), DeadOfWinterPalette.BarricadeTimberDark)
        "WASTE" -> Triple(Icons.Default.CleaningServices, strings.t("WASTE", "زباله"), DeadOfWinterPalette.WasteMoss)
        "ABILITY" -> Triple(Icons.Default.Star, strings.t("ABILITY", "توانایی"), DeadOfWinterPalette.SymbolSurvivor)
        "IMPROVEMENT" -> Triple(Icons.Default.Build, strings.t("BUILD", "بهسازی"), DeadOfWinterPalette.SymbolTool)
        "CRISIS" -> Triple(Icons.Default.Warning, strings.t("CRISIS", "بحران"), DeadOfWinterPalette.CrisisHeaderCrimson)
        "CROSSROADS" -> Triple(Icons.Default.Warning, strings.t("CROSSROADS", "چهارراه"), DeadOfWinterPalette.CrossroadsHeaderAmber)
        "DEATH", "BETRAYAL", "MORALE" -> Triple(Icons.Default.Warning, category.uppercase(), DeadOfWinterPalette.BetrayerCrimson)
        "PANIC" -> Triple(Icons.Default.Warning, strings.t("PANIC", "وحشت"), DeadOfWinterPalette.CrisisHeaderCrimson)
        "REST" -> Triple(Icons.Default.Shield, strings.t("REST", "استراحت"), DeadOfWinterPalette.MoraleSafeJade)
        "VOTE" -> Triple(Icons.Default.Gavel, strings.t("EXILE", "تبعید"), DeadOfWinterPalette.ExilePurple)
        else -> Triple(Icons.Default.History, strings.t("EVENT", "رویداد"), DeadOfWinterPalette.SurvivorHeaderSlate)
    }
