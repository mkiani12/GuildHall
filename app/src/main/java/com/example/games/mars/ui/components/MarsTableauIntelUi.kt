package com.example.games.mars.ui.components

import com.example.core.theme.MarsPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.widthIn
import com.example.core.ui.AsyncDrawableImage
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.LacquerRed
import com.example.games.mars.data.MarsCardSpec
import com.example.games.mars.engine.MarsPlayedCardHistoryItem
import com.example.games.mars.engine.MarsPlayerTableauSnapshot
import com.example.games.mars.model.MarsCardCategory
import com.example.games.mars.model.MarsTag
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens

/**
 * Interactive tag counter grid showing every active tag (Jovian, Earth, Building, Science, Space,
 * Power, Plant, Microbe, Animal, City) and Event count, with tag names + live counts and an optional
 * "All 11 / Active" toggle. Tapping a tag filters played cards below.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarsPlayerTagCounterSection(
    snapshot: MarsPlayerTableauSnapshot,
    strings: MarsStringBundle,
    selectedTag: MarsTag?,
    onSelectTag: (MarsTag?) -> Unit,
    modifier: Modifier = Modifier,
    showAllTagsByDefault: Boolean = false,
    tagPrefix: String = "mars_player_${snapshot.playerId}",
) {
    val haptics = rememberBoardHaptics()
    var showAllTags by remember(snapshot.playerId, showAllTagsByDefault) {
        mutableStateOf(showAllTagsByDefault)
    }

    val entries = remember(snapshot, showAllTags, selectedTag) {
        val base = if (showAllTags) {
            snapshot.allTagCounts()
        } else {
            snapshot.nonZeroTags()
        }
        if (selectedTag != null && base.none { it.first == selectedTag }) {
            base + (selectedTag to snapshot.countForTag(selectedTag))
        } else {
            base
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "${strings.draftTagsLabel} · ${snapshot.totalActiveTags}",
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = MarsTokens.uiAccentGold,
                maxLines = 1,
                softWrap = false,
            )
            if (snapshot.eventCount > 0) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MarsTokens.CardEventRed.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, MarsTokens.CardEventRed.copy(alpha = 0.72f)),
                ) {
                    Text(
                        text = "${strings.eventsCountShort}: ${snapshot.eventCount}",
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            if (selectedTag != null) {
                Surface(
                    onClick = {
                        haptics.cardTap()
                        onSelectTag(null)
                    },
                    shape = RoundedCornerShape(6.dp),
                    color = ImperialJade.copy(alpha = 0.16f),
                    border = BorderStroke(0.9.dp, ImperialJade),
                    modifier = Modifier.testTag("${tagPrefix}_clear_tag_filter"),
                ) {
                    Text(
                        text = strings.clearTagFilterLabel,
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Surface(
                onClick = {
                    haptics.cardTap()
                    showAllTags = !showAllTags
                },
                shape = RoundedCornerShape(6.dp),
                color = if (showAllTags) MarsTokens.TrackCopperMid else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    0.9.dp,
                    if (showAllTags) BurnishedGoldBright else MarsTokens.uiBorder.copy(alpha = 0.55f),
                ),
                modifier = Modifier.testTag("${tagPrefix}_show_all_tags"),
            ) {
                Text(
                    text = if (showAllTags) strings.activeTagsOnlyLabel else strings.showAllTagsLabel,
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                    color = if (showAllTags) MarsTokens.ParchmentEdgeHighlight else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        if (entries.isEmpty()) {
            Text(
                text = strings.draftNoTagsYet,
                fontFamily = MarsTokens.bodyFont(strings.isPersian),
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                entries.forEach { (tag, count) ->
                    val isSelected = selectedTag == tag
                    val isZero = count == 0
                    val isEvent = tag == MarsTag.EVENT
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            onSelectTag(if (isSelected) null else tag)
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = when {
                            isSelected -> BurnishedGold.copy(alpha = 0.24f)
                            isEvent && !isZero -> MarsTokens.CardEventRed.copy(alpha = 0.14f)
                            isZero -> MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.4.dp else 0.85.dp,
                            color = when {
                                isSelected -> BurnishedGoldBright
                                isEvent && !isZero -> MarsTokens.CardEventRed.copy(alpha = 0.72f)
                                isZero -> MarsTokens.uiBorder.copy(alpha = 0.28f)
                                else -> MarsTokens.uiBorder.copy(alpha = 0.58f)
                            },
                        ),
                        modifier = Modifier.testTag("${tagPrefix}_tag_${tag.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            MarsOfficialTagMedallion(tag = tag, size = 14.dp)
                            Text(
                                text = "${strings.tagLabel(tag)} ×$count",
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 9.5.sp,
                                fontWeight = if (isZero) FontWeight.Medium else FontWeight.Black,
                                color = if (isZero) {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact horizontal self tag-summary bar rendered right inside the Research Draft / Buy header so
 * players can verify their live tag counts (Jovian, Earth, Building, Science, Event, ...) without leaving draft.
 */
@Composable
fun MarsCompactSelfTagStrip(
    snapshot: MarsPlayerTableauSnapshot,
    strings: MarsStringBundle,
    onTapTag: (MarsTag) -> Unit,
    modifier: Modifier = Modifier,
) {
    val nonZero = remember(snapshot) { snapshot.nonZeroTags() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .testTag("mars_draft_self_tags_strip"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "${strings.myTagsLabel} (${snapshot.totalActiveTags}):",
            fontFamily = MarsTokens.telemetryMonoFont(),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black,
            color = MarsTokens.uiAccentGold,
            maxLines = 1,
            softWrap = false,
        )
        if (nonZero.isEmpty()) {
            Text(
                text = strings.draftNoTagsYet,
                fontFamily = MarsTokens.bodyFont(strings.isPersian),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        } else {
            nonZero.forEach { (tag, count) ->
                Surface(
                    onClick = { onTapTag(tag) },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        0.9.dp,
                        if (tag == MarsTag.EVENT) MarsTokens.CardEventRed.copy(alpha = 0.7f) else MarsTokens.uiGoldBorder,
                    ),
                    modifier = Modifier.testTag("mars_draft_self_tag_${tag.name.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        MarsOfficialTagMedallion(tag = tag, size = 13.dp)
                        Text(
                            text = "${strings.tagLabel(tag)} ×$count",
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tactile row showing a played project card (Blue Active, Green Automated, or Red Event)
 * with cost badge, name, tags, generation played, stored card resources, and VP badge.
 */
@Composable
fun MarsPlayedCardHistoryRow(
    item: MarsPlayedCardHistoryItem,
    ownerId: String,
    strings: MarsStringBundle,
    onInspect: (MarsPlayedCardHistoryItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val card = item.spec
    val catColor = MarsTokens.categoryColor(card.category)
    val vpText = formatVpBadge(card.vpFormula)

    Surface(
        onClick = { onInspect(item) },
        shape = RoundedCornerShape(11.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (item.isEvent) MarsTokens.CardEventRed.copy(alpha = 0.55f) else catColor.copy(alpha = 0.55f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("mars_played_card_row_${ownerId}_${item.cardId}"),
    ) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(catColor),
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                MarsOfficialCostBadge(cost = card.cost, size = 22.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = card.name(strings.isPersian),
                            fontFamily = MarsTokens.displayFont(strings.isPersian),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        item.generationPlayed?.let { gen ->
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(0.7.dp, MarsTokens.uiGoldBorder),
                            ) {
                                Text(
                                    text = "${strings.genShort} $gen",
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MarsTokens.uiAccentGold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }
                        if (item.isEvent) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MarsTokens.CardEventRed.copy(alpha = 0.2f),
                                border = BorderStroke(0.7.dp, MarsTokens.CardEventRed),
                            ) {
                                Text(
                                    text = strings.eventFaceDownNote,
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }
                        if (item.storedResources > 0) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = ImperialJade.copy(alpha = 0.2f),
                                border = BorderStroke(0.7.dp, ImperialJade),
                            ) {
                                Text(
                                    text = "● ${item.storedResources}",
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = card.summary(strings.isPersian),
                        fontFamily = MarsTokens.bodyFont(strings.isPersian),
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (card.tags.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        card.tags.take(3).forEach { tag ->
                            MarsOfficialTagMedallion(tag = tag, size = 15.dp)
                        }
                    }
                }
                if (vpText.isNotEmpty()) {
                    MarsOfficialVpMedallion(vpText = vpText, compact = true)
                }
            }
        }
    }
}

/**
 * Compact card tile for the Research Draft / Buy Zone 2 "Played & Tags" horizontal shelf.
 */
@Composable
fun MarsPlayedCardShelfTile(
    item: MarsPlayedCardHistoryItem,
    strings: MarsStringBundle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val card = item.spec
    val catColor = MarsTokens.categoryColor(card.category)
    val vp = formatVpBadge(card.vpFormula)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = MarsPalette.Navy_FF1F222A,
        border = BorderStroke(
            width = 1.2.dp,
            color = if (item.isEvent) MarsTokens.CardEventRed else MarsTokens.uiGoldBorder,
        ),
        modifier = modifier
            .width(126.dp)
            .height(94.dp)
            .testTag("mars_draft_played_tile_${item.cardId}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Brush.verticalGradient(listOf(MarsPalette.Ivory_FFF0ECE3, MarsPalette.Ivory_FFDCD4C6))),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(catColor)
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MarsOfficialCostBadge(cost = card.cost, size = 20.dp)
                Spacer(modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    card.tags.take(3).forEach { tag ->
                        MarsOfficialTagMedallion(tag = tag, size = 15.dp)
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = card.name(strings.isPersian).uppercase(),
                    fontFamily = MarsTokens.displayFont(strings.isPersian),
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = MarsPalette.Navy_FF181A1E,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val badgeText = when {
                        item.generationPlayed != null -> "${strings.genShort} ${item.generationPlayed}"
                        item.isEvent -> strings.eventFaceDownNote
                        else -> strings.draftPlayedShort.uppercase()
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (item.isEvent) MarsTokens.CardEventRed else MarsPalette.Navy_FF2A303B,
                    ) {
                        Text(
                            text = badgeText,
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                    if (item.storedResources > 0) {
                        Text(
                            text = "●${item.storedResources}",
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = MarsPalette.Jade_FF1B5E20,
                            maxLines = 1,
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (vp.isNotEmpty()) {
                        MarsOfficialVpMedallion(vpText = vp, compact = true)
                    }
                }
            }
        }
    }
}

/**
 * Shared full parchment project-card inspect modal with named tag pills (Jovian, Earth, Building, ...),
 * requirements, resource/production effects, and optional owner / generation-played metadata.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarsProjectCardInspectDialog(
    card: MarsCardSpec,
    strings: MarsStringBundle,
    onDismiss: () -> Unit,
    generationPlayed: Int? = null,
    ownerName: String? = null,
    storedResources: Int = 0,
) {
    val isPersian = strings.isPersian
    val catColor = MarsTokens.categoryColor(card.category)
    val vpText = formatVpBadge(card.vpFormula)

    GuildEdgeToEdgeDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MarsPalette.Navy_FF1E222B,
            border = BorderStroke(2.dp, MarsTokens.CopperBright),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 16.dp)
                .heightIn(max = 560.dp)
                .testTag("mars_card_inspect_dialog_${card.id}"),
        ) {
            Column(
                modifier = Modifier
                    .padding(4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(MarsPalette.Ivory_FFF2ECE0, MarsPalette.Sepia_FFDDD3C2)))
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(catColor)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        MarsOfficialCostBadge(cost = card.cost, size = 30.dp)
                        Text(
                            text = card.name(isPersian).uppercase(),
                            fontFamily = MarsTokens.displayFont(isPersian),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val dialogHaptics = rememberBoardHaptics()
                    IconButton(
                        onClick = {
                            dialogHaptics.cardTap()
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mars_card_inspect_close_btn"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.logCloseLabel, tint = Color.White)
                    }
                }

                // Authentic Board-Game Framed Artwork Window
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.2.dp, MarsPalette.Sepia_FF3E352B, RoundedCornerShape(8.dp)),
                ) {
                    AsyncDrawableImage(
                        resId = cardArtworkRes(card),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        placeholderColor = MarsPalette.Sepia_FF3E352B,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (card.tags.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            card.tags.forEach { tag -> MarsOfficialTagMedallion(tag = tag, size = 24.dp) }
                        }
                    }
                    if (vpText.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp),
                        ) {
                            MarsOfficialVpMedallion(vpText = vpText, compact = false)
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Metadata & Named Tag Pills
                    if (!ownerName.isNullOrBlank() || generationPlayed != null || storedResources > 0 || card.category == MarsCardCategory.EVENT_RED) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (!ownerName.isNullOrBlank()) {
                                InspectMetaPill(text = ownerName, bg = MarsPalette.Navy_FF2A303B, fg = Color.White)
                            }
                            if (generationPlayed != null) {
                                InspectMetaPill(
                                    text = "${strings.genShort} $generationPlayed",
                                    bg = BurnishedGold.copy(alpha = 0.25f),
                                    fg = MarsPalette.Amber_FF3A1E08,
                                )
                            }
                            if (card.category == MarsCardCategory.EVENT_RED) {
                                InspectMetaPill(
                                    text = strings.eventFaceDownNote.uppercase(),
                                    bg = LacquerRed.copy(alpha = 0.2f),
                                    fg = MarsPalette.Mahogany_FF5D1313,
                                )
                            }
                            if (storedResources > 0) {
                                InspectMetaPill(
                                    text = "● $storedResources",
                                    bg = ImperialJade.copy(alpha = 0.2f),
                                    fg = MarsPalette.Jade_FF0E4932,
                                )
                            }
                        }
                    }

                    if (card.tags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            card.tags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MarsPalette.Gold_FFE7DEC9,
                                    border = BorderStroke(0.9.dp, MarsPalette.Sepia_FF7B654B),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        MarsOfficialTagMedallion(tag = tag, size = 15.dp)
                                        Text(
                                            text = strings.tagLabel(tag),
                                            fontFamily = MarsTokens.telemetryMonoFont(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MarsPalette.Navy_FF1A1D22,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val req = formatRequirementLabel(card.requirement, isPersian)
                    if (req.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = MarsPalette.Gold_FFF6C84C,
                            border = BorderStroke(1.dp, MarsPalette.Amber_FF3A1E08),
                        ) {
                            Text(
                                text = req,
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MarsPalette.Amber_FF1C1005,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    CardIconographyStrip(card = card, compact = false)
                    Text(
                        text = card.summary(isPersian),
                        fontFamily = MarsTokens.bodyFont(isPersian),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MarsPalette.Navy_FF181A1E,
                    )
                    Text(
                        text = cardStoryQuote(card.id, card.tags, isPersian),
                        fontFamily = MarsTokens.bodyFont(isPersian),
                        fontSize = 11.sp,
                        fontStyle = FontStyle.Italic,
                        color = MarsPalette.Navy_FF474B54,
                    )
                }
            }
        }
    }
}

@Composable
private fun InspectMetaPill(
    text: String,
    bg: Color,
    fg: Color,
) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = bg,
    ) {
        Text(
            text = text,
            fontFamily = MarsTokens.telemetryMonoFont(),
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            color = fg,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
