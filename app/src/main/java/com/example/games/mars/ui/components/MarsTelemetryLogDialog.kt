package com.example.games.mars.ui.components

import com.example.core.theme.MarsPalette
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.ui.AsyncDrawableImage
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCardSpec
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsGenerationLogGroup
import com.example.games.mars.engine.MarsLogFilterMode
import com.example.games.mars.engine.MarsLogGroupingHelper
import com.example.games.mars.model.MarsLogCategory
import com.example.games.mars.model.MarsLogEntry
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens

/**
 * Rich, Generation-Grouped Mission Telemetry Log Dialog for Terraforming Mars.
 *
 * Separates logs cleanly into collapsible Generation sections (with Generation & Category filters),
 * differentiates Rival actions from your own, details exact payments/resources/tiles/bonuses,
 * and renders complete played Project Cards inline with tap-to-inspect full parchment preview.
 */
@Composable
fun MarsTelemetryLogDialog(
    state: MarsMatchState,
    viewingPlayerId: String,
    strings: MarsStringBundle,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val isPersian = strings.isPersian

    var selectedGeneration by remember { mutableStateOf<Int?>(null) }
    var filterMode by remember { mutableStateOf(MarsLogFilterMode.ALL) }
    var newestFirstWithinGen by remember { mutableStateOf(true) }
    var inspectedCardSpec by remember { mutableStateOf<MarsCardSpec?>(null) }
    val collapsedGenerations = remember { mutableStateMapOf<Int, Boolean>() }

    val allEntries = remember(state.structuredLog, state.turnLog) {
        MarsLogGroupingHelper.resolveEntries(state)
    }
    val genChips = remember(allEntries) {
        MarsLogGroupingHelper.availableGenerations(allEntries)
    }
    val totalCardsPlayed = remember(allEntries) {
        allEntries.count { it.category == MarsLogCategory.CARD_PLAYED }
    }
    val groups = remember(state, viewingPlayerId, filterMode, selectedGeneration, newestFirstWithinGen) {
        MarsLogGroupingHelper.groupByGeneration(
            state = state,
            viewingPlayerId = viewingPlayerId,
            filterMode = filterMode,
            selectedGeneration = selectedGeneration,
            newestFirstWithinGen = newestFirstWithinGen,
        )
    }

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.8.dp, MarsTokens.TrackCopperLight),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .widthIn(max = 580.dp)
                .testTag("mars_telemetry_log_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Copper-Accented Physical Header Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(MarsTokens.TrackCopperDark, MarsTokens.TrackCopperMid, MarsTokens.TrackCopperDark),
                            ),
                        )
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = MarsTokens.ParchmentEdgeHighlight,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.logTitle,
                            fontFamily = MarsTokens.displayFont(isPersian),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = MarsTokens.ParchmentEdgeHighlight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${genChips.size} ${strings.genShort} · ${strings.logEventsCount(allEntries.size)} · ${strings.logCardsCount(totalCardsPlayed)}",
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MarsTokens.TrackCopperSheen,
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
                            .testTag("mars_log_close_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.logCloseLabel,
                            tint = MarsTokens.ParchmentEdgeHighlight,
                        )
                    }
                }

                // 2. Generation Selector Strip (All Gens + per-Generation chips)
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(vertical = 8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item(key = "gen_all") {
                        val selected = selectedGeneration == null
                        MarsLogFilterChip(
                            label = strings.logAllGenerations,
                            selected = selected,
                            accent = MarsTokens.TrackCopperLight,
                            tag = "mars_log_gen_chip_all",
                            onClick = {
                                haptics.cardTap()
                                selectedGeneration = null
                            },
                        )
                    }
                    items(genChips, key = { "gen_${it.first}" }) { (gen, count) ->
                        val selected = selectedGeneration == gen
                        MarsLogFilterChip(
                            label = "${strings.genShort} $gen · $count",
                            selected = selected,
                            accent = BurnishedGold,
                            tag = "mars_log_gen_chip_$gen",
                            onClick = {
                                haptics.cardTap()
                                selectedGeneration = if (selected) null else gen
                            },
                        )
                    }
                }

                // 3. Scope Filter & Order Controls (All / Cards / Others / Newest-Oldest)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MarsLogFilterChip(
                            label = strings.logFilterAll,
                            selected = filterMode == MarsLogFilterMode.ALL,
                            accent = MaterialTheme.colorScheme.primary,
                            tag = "mars_log_filter_all",
                            onClick = {
                                haptics.cardTap()
                                filterMode = MarsLogFilterMode.ALL
                            },
                        )
                        MarsLogFilterChip(
                            label = strings.logFilterCards,
                            selected = filterMode == MarsLogFilterMode.CARDS_PLAYED,
                            accent = MarsTokens.CardActiveBlue,
                            tag = "mars_log_filter_cards",
                            onClick = {
                                haptics.cardTap()
                                filterMode = MarsLogFilterMode.CARDS_PLAYED
                            },
                        )
                        MarsLogFilterChip(
                            label = strings.logFilterOthers,
                            selected = filterMode == MarsLogFilterMode.OTHER_PLAYERS,
                            accent = ImperialJade,
                            tag = "mars_log_filter_others",
                            onClick = {
                                haptics.cardTap()
                                filterMode = MarsLogFilterMode.OTHER_PLAYERS
                            },
                        )
                    }

                    Surface(
                        onClick = {
                            haptics.cardTap()
                            newestFirstWithinGen = !newestFirstWithinGen
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MarsTokens.uiGoldBorder),
                        modifier = Modifier.testTag("mars_log_sort_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = null,
                                tint = MarsTokens.uiAccentGold,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (newestFirstWithinGen) strings.logNewestFirst else strings.logOldestFirst,
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                HorizontalDivider(color = MarsTokens.uiBorder.copy(alpha = 0.4f))

                // 4. Generation-Grouped Event List
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("mars_log_list"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (groups.isEmpty()) {
                        item(key = "empty_state") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MarsTokens.uiGoldBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp),
                            ) {
                                Text(
                                    text = strings.logEmptyFilter,
                                    fontFamily = MarsTokens.bodyFont(isPersian),
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp),
                                )
                            }
                        }
                    } else {
                        groups.forEach { group ->
                            val isCollapsed = collapsedGenerations[group.generation] == true
                            item(key = "gen_hdr_${group.generation}") {
                                MarsLogGenerationHeader(
                                    group = group,
                                    isCollapsed = isCollapsed,
                                    strings = strings,
                                    onToggle = {
                                        haptics.cardTap()
                                        collapsedGenerations[group.generation] = !isCollapsed
                                    },
                                )
                            }

                            if (!isCollapsed) {
                                items(
                                    items = group.entries,
                                    key = { "entry_${group.generation}_${it.id}" },
                                ) { entry ->
                                    MarsLogEntryCard(
                                        entry = entry,
                                        viewingPlayerId = viewingPlayerId,
                                        strings = strings,
                                        onInspectCard = { spec ->
                                            haptics.cardTap()
                                            inspectedCardSpec = spec
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Sticky Footer Close CTA
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    BeveledLacquerCtaButton(
                        onClick = onDismiss,
                        shimmer = false,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mars_log_footer_close_btn"),
                    ) {
                        Text(
                            text = strings.logCloseLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = IvoryCardSurface,
                        )
                    }
                }
            }
        }
    }

    // 6. Full Parchment Card Inspector Modal on Card Tap
    inspectedCardSpec?.let { spec ->
        GuildEdgeToEdgeDialog(onDismissRequest = { inspectedCardSpec = null }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.6.dp, MarsTokens.TrackCopperLight),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(horizontal = 16.dp)
                    .testTag("mars_log_card_inspector_dialog"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.logInspectCardTitle,
                            fontFamily = MarsTokens.displayFont(isPersian),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        IconButton(
                            onClick = {
                                haptics.cardTap()
                                inspectedCardSpec = null
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mars_log_inspector_close_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.logCloseLabel,
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    MarsParchmentDeckCardFace(
                        card = spec,
                        isPersian = isPersian,
                    )

                    spec.action?.let { act ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MarsTokens.CardActiveBlue.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MarsTokens.CardActiveBlue.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "${strings.logActionPrefix} ${if (isPersian) act.labelFa else act.labelEn}",
                                fontFamily = MarsTokens.bodyFont(isPersian),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }

                    BeveledLacquerCtaButton(
                        onClick = { inspectedCardSpec = null },
                        shimmer = false,
                        cornerRadius = 12.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = strings.logCloseLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = IvoryCardSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarsLogFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.testTag(tag),
    ) {
        Text(
            text = label,
            fontFamily = MarsTokens.telemetryMonoFont(),
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun MarsLogGenerationHeader(
    group: MarsGenerationLogGroup,
    isCollapsed: Boolean,
    strings: MarsStringBundle,
    onToggle: () -> Unit,
) {
    val isPersian = strings.isPersian
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(12.dp),
        color = MarsTokens.uiCopperTrackBg,
        border = BorderStroke(1.3.dp, MarsTokens.TrackCopperLight),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mars_log_gen_header_${group.generation}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = MarsTokens.TrackCopperMid,
                border = BorderStroke(1.dp, MarsTokens.TrackCopperSheen),
            ) {
                Text(
                    text = "${strings.genShort} ${group.generation}",
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = MarsTokens.ParchmentEdgeHighlight,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }

            Text(
                text = "${strings.generationLabel} ${group.generation}",
                fontFamily = MarsTokens.displayFont(isPersian),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            ) {
                Text(
                    text = strings.logEventsCount(group.totalEventsInGen),
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }

            if (group.cardsPlayedInGen > 0) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MarsTokens.CardActiveBlue.copy(alpha = 0.2f),
                    border = BorderStroke(0.8.dp, MarsTokens.CardActiveBlue.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = strings.logCardsCount(group.cardsPlayedInGen),
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Icon(
                imageVector = if (isCollapsed) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                contentDescription = null,
                tint = MarsTokens.uiCopperAccentText,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun MarsLogEntryCard(
    entry: MarsLogEntry,
    viewingPlayerId: String,
    strings: MarsStringBundle,
    onInspectCard: (MarsCardSpec) -> Unit,
) {
    val isPersian = strings.isPersian
    val isOtherPlayer = entry.actorPlayerId != null && entry.actorPlayerId != viewingPlayerId
    val isSelf = entry.actorPlayerId != null && entry.actorPlayerId == viewingPlayerId
    val actorAccent = if (entry.actorPlayerId != null) Color(entry.actorColorHex) else MarsTokens.TrackCopperLight
    val categoryAccent = categoryAccentColor(entry.category)

    val playedCardSpec = if (entry.category == MarsLogCategory.CARD_PLAYED && entry.cardId != null) {
        MarsCardCatalog.get(entry.cardId)
    } else null
    val secondaryActionCard = if (entry.category != MarsLogCategory.CARD_PLAYED) {
        entry.cardId?.let { MarsCardCatalog.get(it) }
    } else null
    val linkedSecondaryCard = entry.secondaryCardId?.let { MarsCardCatalog.get(it) }
    val corpSpec = entry.corporationId?.let { MarsCorpCatalog.get(it) }

    Surface(
        shape = RoundedCornerShape(13.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isOtherPlayer) 0.92f else 0.72f),
        border = BorderStroke(
            width = if (playedCardSpec != null || isOtherPlayer) 1.2.dp else 0.9.dp,
            color = when {
                playedCardSpec != null -> MarsTokens.categoryColor(playedCardSpec.category).copy(alpha = 0.72f)
                entry.category == MarsLogCategory.ATTACK -> LacquerRed.copy(alpha = 0.7f)
                isOtherPlayer -> actorAccent.copy(alpha = 0.58f)
                else -> MarsTokens.uiBorder.copy(alpha = 0.45f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mars_log_entry_${entry.id}"),
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            // Player / System Color Accent Bar
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(actorAccent),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Header: Category Icon + Actor Badge + You/Rival Tag + Entry Title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = categoryAccent.copy(alpha = 0.18f),
                        border = BorderStroke(0.9.dp, categoryAccent.copy(alpha = 0.7f)),
                        modifier = Modifier.size(24.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = categoryIcon(entry.category),
                                contentDescription = null,
                                tint = categoryAccent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    val entryTitle = entry.title(isPersian).ifBlank { entry.actorName }
                    Text(
                        text = entryTitle,
                        fontFamily = MarsTokens.displayFont(isPersian),
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )

                    if (isSelf || isOtherPlayer) {
                        val roleBadge = if (isOtherPlayer) strings.logRivalBadge else strings.logYouBadge
                        val badgeLabel = if (entry.actorName.isNotBlank() && !entryTitle.contains(entry.actorName)) {
                            "${entry.actorName} · $roleBadge"
                        } else {
                            roleBadge
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isOtherPlayer) actorAccent.copy(alpha = 0.22f) else ImperialJade.copy(alpha = 0.2f),
                            border = BorderStroke(
                                0.8.dp,
                                if (isOtherPlayer) actorAccent else ImperialJade,
                            ),
                        ) {
                            Text(
                                text = badgeLabel,
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                // Detail Text (multiline — shows full yields, payments, bonuses)
                val detailText = entry.detail(isPersian)
                if (detailText.isNotBlank()) {
                    Text(
                        text = detailText,
                        fontFamily = MarsTokens.bodyFont(isPersian),
                        fontSize = 11.5.sp,
                        lineHeight = 15.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Metadata Pills (Hex coordinates, Diff deltas, Victim target)
                if (entry.hexLabel.isNotBlank() || entry.targetPlayerName.isNotBlank() || (entry.deltasSummary.isNotBlank() && playedCardSpec != null)) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (entry.hexLabel.isNotBlank()) {
                            LogMetadataBadge(
                                text = entry.hexLabel,
                                accent = ImperialJade,
                            )
                        }
                        if (entry.targetPlayerName.isNotBlank()) {
                            LogMetadataBadge(
                                text = "⚔ ${entry.targetPlayerName}",
                                accent = LacquerRed,
                            )
                        }
                        if (playedCardSpec != null && entry.deltasSummary.isNotBlank()) {
                            LogMetadataBadge(
                                text = "${strings.logPassivePrefix} ${entry.deltasSummary}",
                                accent = BurnishedGold,
                            )
                        }
                    }
                }

                // Complete Inline Played Project Card for ALL CARD_PLAYED logs
                if (playedCardSpec != null) {
                    MarsLogCompletePlayedCard(
                        card = playedCardSpec,
                        paidCostMc = entry.paidCostMc,
                        paymentSummary = entry.paymentSummary,
                        strings = strings,
                        onClick = { onInspectCard(playedCardSpec) },
                    )
                } else {
                    // Interactive card reference chips for Blue Card Actions / Revealed Search For Life / Copied Robotic Workforce
                    if (secondaryActionCard != null || linkedSecondaryCard != null) {
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            secondaryActionCard?.let { card ->
                                MarsLogCardRefChip(
                                    prefix = null,
                                    card = card,
                                    isPersian = isPersian,
                                    onClick = { onInspectCard(card) },
                                )
                            }
                            linkedSecondaryCard?.let { card ->
                                val prefix = when (entry.cardId) {
                                    "c005_search_for_life" -> strings.logRevealedCardLabel
                                    "c086_robotic_workforce" -> strings.logCopiedCardLabel
                                    else -> null
                                }
                                MarsLogCardRefChip(
                                    prefix = prefix,
                                    card = card,
                                    isPersian = isPersian,
                                    onClick = { onInspectCard(card) },
                                )
                            }
                        }
                    }

                    // Corporation Starting Ability Strip
                    if (corpSpec != null && entry.category == MarsLogCategory.CORPORATION) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = Color(corpSpec.accentHex).copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(corpSpec.accentHex).copy(alpha = 0.72f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = corpSpec.name(isPersian),
                                    fontFamily = MarsTokens.displayFont(isPersian),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = corpSpec.ability(isPersian),
                                    fontFamily = MarsTokens.bodyFont(isPersian),
                                    fontSize = 11.sp,
                                    lineHeight = 14.5.sp,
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

/**
 * Renders the **complete** physical parchment Project Card inline inside the log feed whenever
 * any player (you or a rival) plays a card — showing category banner, octagonal M€ cost paid,
 * card #number, ALL tags, full title, artwork thumbnail, global requirement ribbon, full
 * production/resource iconography strip, FULL untruncated effect text & action description,
 * payment breakdown, and VP medallion. Tapping opens the full-size card inspector.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarsLogCompletePlayedCard(
    card: MarsCardSpec,
    paidCostMc: Int?,
    paymentSummary: String,
    strings: MarsStringBundle,
    onClick: () -> Unit,
) {
    val isPersian = strings.isPersian
    val catColor = MarsTokens.categoryColor(card.category)
    val displayCost = paidCostMc ?: card.cost
    val isDiscounted = displayCost < card.cost
    val reqLabel = remember(card.id, isPersian) { formatRequirementLabel(card.requirement, isPersian) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MarsTokens.CardOuterBezel,
        border = BorderStroke(1.4.dp, catColor.copy(alpha = 0.9f)),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mars_log_played_card_${card.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MarsTokens.ParchmentFaceTop,
                            MarsTokens.ParchmentFaceMid,
                            MarsTokens.ParchmentFaceBottom,
                        ),
                    ),
                ),
        ) {
            // 1. Official Colored Category Bar + Octagonal Gold Cost Coin + #Number + ALL Tag Medallions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(catColor, catColor.copy(alpha = 0.88f))))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MarsOfficialCostBadge(
                    cost = displayCost,
                    isDiscounted = isDiscounted,
                    size = 26.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${MarsTokens.cardNumberTag(card)} · ${MarsTokens.categoryLabel(card.category, isPersian)}",
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        color = MarsTokens.ParchmentEdgeHighlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isDiscounted) {
                        Text(
                            text = "${card.cost} M€ → $displayCost M€",
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = MarsPalette.Emerald_FFD5F9E0,
                            maxLines = 1,
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    card.tags.forEach { tag ->
                        MarsOfficialTagMedallion(tag = tag, size = 20.dp)
                    }
                }
            }

            // 2. Title + Framed Illustration + Requirement + Full Iconography Strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 74.dp, height = 50.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.dp, MarsTokens.TrackCopperDark.copy(alpha = 0.7f), RoundedCornerShape(6.dp)),
                    ) {
                        AsyncDrawableImage(
                            resId = cardArtworkRes(card),
                            contentDescription = card.name(isPersian),
                            contentScale = ContentScale.Crop,
                            targetWidthDp = 74.dp,
                            targetHeightDp = 50.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = card.name(isPersian).uppercase(),
                            fontFamily = MarsTokens.displayFont(isPersian),
                            fontSize = 12.5.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = MarsTokens.CardInkDark,
                        )
                        if (reqLabel.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MarsTokens.RequirementMetGold,
                                border = BorderStroke(0.9.dp, MarsTokens.TrackCopperDark),
                            ) {
                                Text(
                                    text = reqLabel,
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MarsTokens.CardInkDark,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }

                // Official Production Box + Resource / Parameter Icons
                CardIconographyStrip(
                    card = card,
                    compact = false,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Complete Untruncated Rules Summary
                Text(
                    text = card.summary(isPersian),
                    fontFamily = MarsTokens.bodyFont(isPersian),
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MarsTokens.CardInkDark,
                )

                // Blue Active Card Repeatable Action (if present)
                card.action?.let { act ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MarsTokens.CardActiveBlue.copy(alpha = 0.14f),
                        border = BorderStroke(0.8.dp, MarsTokens.CardActiveBlue.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "${strings.logActionPrefix} ${if (isPersian) act.labelFa else act.labelEn}",
                            fontFamily = MarsTokens.bodyFont(isPersian),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MarsTokens.CardInkDark,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        )
                    }
                }

                if (paymentSummary.isNotBlank()) {
                    Text(
                        text = "${strings.logPaidLabel} $paymentSummary",
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MarsTokens.CardInkSepiaMuted,
                    )
                }
            }

            // 3. Footer Strip: Expansion + Inspect Cue + VP Medallion
            HorizontalDivider(color = MarsTokens.ParchmentEdgeShadow, thickness = 0.8.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MarsTokens.ParchmentFaceBottom.copy(alpha = 0.88f))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "${MarsTokens.expansionBadgeLabel(card, isPersian)} · ${strings.logTapToInspectCard}",
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MarsTokens.CardInkSepiaMuted,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                MarsOfficialVpMedallion(
                    vpText = formatVpBadge(card.vpFormula),
                    compact = true,
                )
            }
        }
    }
}

@Composable
private fun MarsLogCardRefChip(
    prefix: String?,
    card: MarsCardSpec,
    isPersian: Boolean,
    onClick: () -> Unit,
) {
    val catColor = MarsTokens.categoryColor(card.category)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = MarsTokens.ParchmentFaceMid,
        border = BorderStroke(1.dp, catColor),
        modifier = Modifier.testTag("mars_log_card_ref_${card.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(catColor),
            )
            Text(
                text = listOfNotNull(prefix, "${card.name(isPersian)} (#${card.number})").joinToString(" "),
                fontFamily = MarsTokens.bodyFont(isPersian),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MarsTokens.CardInkDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LogMetadataBadge(
    text: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.55f)),
    ) {
        Text(
            text = text,
            fontFamily = MarsTokens.telemetryMonoFont(),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

private fun categoryAccentColor(category: MarsLogCategory): Color = when (category) {
    MarsLogCategory.GENERATION -> MarsTokens.TrackCopperLight
    MarsLogCategory.CORPORATION -> BurnishedGold
    MarsLogCategory.CARD_PLAYED -> MarsTokens.CardActiveBlue
    MarsLogCategory.CARD_ACTION -> MarsTokens.CardActiveBlue
    MarsLogCategory.STANDARD_PROJECT -> MarsTokens.ResSteel
    MarsLogCategory.TILE_PLACED -> MarsTokens.OxygenEmerald
    MarsLogCategory.CONVERSION -> MarsTokens.ResHeat
    MarsLogCategory.MILESTONE_AWARD -> BurnishedGoldBright
    MarsLogCategory.ATTACK -> LacquerRed
    MarsLogCategory.GLOBAL_BONUS -> MarsTokens.SolarCoronaAmber
    MarsLogCategory.RESEARCH_PASS -> MarsTokens.SubtleText
}

private fun categoryIcon(category: MarsLogCategory): ImageVector = when (category) {
    MarsLogCategory.GENERATION -> Icons.Default.Layers
    MarsLogCategory.CORPORATION -> Icons.Default.Business
    MarsLogCategory.CARD_PLAYED -> Icons.Default.Style
    MarsLogCategory.CARD_ACTION -> Icons.Default.Bolt
    MarsLogCategory.STANDARD_PROJECT -> Icons.Default.Construction
    MarsLogCategory.TILE_PLACED -> Icons.Default.LocationCity
    MarsLogCategory.CONVERSION -> Icons.Default.LocalFireDepartment
    MarsLogCategory.MILESTONE_AWARD -> Icons.Default.EmojiEvents
    MarsLogCategory.ATTACK -> Icons.Default.Warning
    MarsLogCategory.GLOBAL_BONUS -> Icons.Default.AutoAwesome
    MarsLogCategory.RESEARCH_PASS -> Icons.Default.SwapVert
}
