package com.example.games.mars.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.ImperialJade
import com.example.games.mars.engine.MarsDetailedVpBreakdown
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens

private data class VpCategoryTileData(
    val key: String,
    val label: String,
    val value: Int,
    val detailHint: String,
    val accent: Color,
    val icon: @Composable () -> Unit,
)

/**
 * Unified Terraforming Mars Victory Points Breakdown Panel used both live mid-game
 * (inside Players/Rivals Intel) and on the Endgame Scoreboard.
 * Always shows full, unambiguous source names instead of 2-letter abbreviations, plus a
 * collapsible source drill-down listing claimed Milestones, funded Awards, and each VP card.
 */
@Composable
fun MarsVpBreakdownPanel(
    detailed: MarsDetailedVpBreakdown,
    strings: MarsStringBundle,
    isLiveMidGame: Boolean,
    isSoloMode: Boolean,
    defaultSourcesExpanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val summary = detailed.summary
    val playerId = summary.playerId
    val haptics = rememberBoardHaptics()
    var sourcesExpanded by remember(playerId, defaultSourcesExpanded) {
        mutableStateOf(defaultSourcesExpanded)
    }

    val milestonesHint = when {
        isSoloMode -> "Solo"
        detailed.claimedMilestones.isEmpty() -> strings.vpNoPointsYet
        else -> detailed.claimedMilestones.joinToString(", ") { strings.milestoneTitle(it).substringBefore(" (") }
    }
    val awardsHint = when {
        isSoloMode -> "Solo"
        detailed.awardItems.isEmpty() -> strings.vpNoPointsYet
        else -> detailed.awardItems.joinToString(", ") { item ->
            "${strings.awardTitle(item.award).substringBefore(" (")} ${strings.vpPlaceLabel(item.placement)}"
        }
    }
    val greeneriesHint = if (summary.greeneryVp == 0) strings.vpNoPointsYet else strings.vpTilesCount(summary.greeneryVp)
    val citiesHint = if (detailed.ownedCityCount == 0 && summary.cityVp == 0) {
        strings.vpNoPointsYet
    } else {
        strings.vpCitiesAdjSummary(detailed.ownedCityCount, summary.cityVp)
    }
    val cardsHint = if (detailed.cardVpItems.isEmpty()) {
        strings.vpNoPointsYet
    } else {
        strings.vpScoringCardsCount(detailed.cardVpItems.size)
    }

    val tiles = listOf(
        VpCategoryTileData(
            key = "tr",
            label = strings.vpCategoryTr,
            value = summary.trVp,
            detailHint = if (strings.isPersian) "نرخ ۱ به ۱" else "1 VP / TR",
            accent = MarsTokens.uiAccentGold,
            icon = { MarsTrGlobeIcon(size = 15.dp) },
        ),
        VpCategoryTileData(
            key = "milestones",
            label = strings.vpCategoryMilestones,
            value = summary.milestoneVp,
            detailHint = milestonesHint,
            accent = MarsTokens.uiJadeAccent,
            icon = {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = MarsTokens.uiJadeAccent,
                    modifier = Modifier.size(15.dp),
                )
            },
        ),
        VpCategoryTileData(
            key = "awards",
            label = strings.vpCategoryAwards,
            value = summary.awardVp,
            detailHint = awardsHint,
            accent = BurnishedGold,
            icon = {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = null,
                    tint = BurnishedGold,
                    modifier = Modifier.size(15.dp),
                )
            },
        ),
        VpCategoryTileData(
            key = "greeneries",
            label = strings.vpCategoryGreeneries,
            value = summary.greeneryVp,
            detailHint = greeneriesHint,
            accent = MarsTokens.ResPlants,
            icon = { MarsMiniHexTileIcon(tileType = MarsTileType.GREENERY, size = 15.dp) },
        ),
        VpCategoryTileData(
            key = "cities",
            label = strings.vpCategoryCities,
            value = summary.cityVp,
            detailHint = citiesHint,
            accent = MarsTokens.ResTitanium,
            icon = { MarsMiniHexTileIcon(tileType = MarsTileType.CITY, size = 15.dp) },
        ),
        VpCategoryTileData(
            key = "cards",
            label = strings.vpCategoryCards,
            value = summary.cardVp,
            detailHint = cardsHint,
            accent = MarsTokens.CardActiveBlue,
            icon = {
                Icon(
                    imageVector = Icons.Default.Style,
                    contentDescription = null,
                    tint = MarsTokens.CardActiveBlue,
                    modifier = Modifier.size(15.dp),
                )
            },
        ),
    )

    val hasDetailedSources = detailed.claimedMilestones.isNotEmpty() ||
        detailed.awardItems.isNotEmpty() ||
        detailed.cardVpItems.isNotEmpty()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (isLiveMidGame) strings.vpLiveSectionTitle else strings.vpSectionTitle,
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = MarsTokens.uiAccentGold,
            )
            if (isLiveMidGame && detailed.awardItems.isNotEmpty()) {
                Text(
                    text = strings.vpLiveAwardEstNote,
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 2x3 clear symmetric grid with full category names and source hints
        tiles.chunked(2).forEach { rowTiles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowTiles.forEach { tile ->
                    VpCategorySourceTile(
                        tile = tile,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mars_vp_cat_${tile.key}_$playerId"),
                    )
                }
            }
        }

        // Collapsible Exact Score Sources List (Milestones, Awards, Individual Project Cards)
        if (hasDetailedSources) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                border = BorderStroke(0.9.dp, BurnishedGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.cardTap()
                                sourcesExpanded = !sourcesExpanded
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("mars_vp_sources_toggle_$playerId"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.vpSourcesDetailsToggle(sourcesExpanded),
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MarsTokens.uiAccentGold,
                        )
                        Icon(
                            imageVector = if (sourcesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MarsTokens.uiAccentGold,
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    if (sourcesExpanded) {
                        HorizontalDivider(color = MarsTokens.uiBorder.copy(alpha = 0.25f))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            detailed.claimedMilestones.forEach { ms ->
                                VpSourceLineRow(
                                    categoryTag = strings.vpCategoryMilestones,
                                    label = strings.milestoneTitle(ms),
                                    vp = 5,
                                    accent = ImperialJade,
                                    isPersian = strings.isPersian,
                                )
                            }
                            detailed.awardItems.forEach { item ->
                                val placeText = "${strings.vpPlaceLabel(item.placement)} (${item.metricValue})"
                                val suffix = if (isLiveMidGame) " · ${strings.vpLiveAwardEstNote}" else ""
                                VpSourceLineRow(
                                    categoryTag = strings.vpCategoryAwards,
                                    label = "${strings.awardTitle(item.award)} · $placeText$suffix",
                                    vp = item.vp,
                                    accent = BurnishedGold,
                                    isPersian = strings.isPersian,
                                )
                            }
                            detailed.cardVpItems.forEach { cardItem ->
                                val cardTitle = if (strings.isPersian) cardItem.titleFa else cardItem.titleEn
                                VpSourceLineRow(
                                    categoryTag = strings.vpCategoryCards,
                                    label = cardTitle,
                                    vp = cardItem.vp,
                                    accent = if (cardItem.vp >= 0) MarsTokens.CardActiveBlue else MarsTokens.TempCoral,
                                    isPersian = strings.isPersian,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VpCategorySourceTile(
    tile: VpCategoryTileData,
    modifier: Modifier = Modifier,
) {
    val valueText = if (tile.value > 0 && tile.key == "cards") "+${tile.value}" else "${tile.value}"
    val valueColor = when {
        tile.value < 0 -> MarsTokens.TempCoral
        tile.value > 0 -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, tile.accent.copy(alpha = 0.50f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            tile.icon()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tile.label,
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tile.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = tile.detailHint,
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 8.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = valueText,
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                color = valueColor,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun VpSourceLineRow(
    categoryTag: String,
    label: String,
    vp: Int,
    accent: Color,
    isPersian: Boolean,
) {
    val signedVp = if (vp >= 0) "+$vp VP" else "$vp VP"
    val vpColor = if (vp >= 0) ImperialJade else MarsTokens.TempCoral
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(5.dp),
            color = accent.copy(alpha = 0.16f),
            border = BorderStroke(0.8.dp, accent.copy(alpha = 0.55f)),
        ) {
            Text(
                text = categoryTag,
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
        Text(
            text = label,
            fontFamily = MarsTokens.bodyFont(isPersian),
            fontSize = 10.5.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = signedVp,
            fontFamily = MarsTokens.telemetryMonoFont(),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Black,
            color = vpColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}
