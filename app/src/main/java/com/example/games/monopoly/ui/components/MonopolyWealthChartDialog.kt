package com.example.games.monopoly.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DarkLacquerSurface
import com.example.core.theme.DarkLacquerSurfaceVariant
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.MonopolyPalette
import com.example.core.theme.WarmIvoryText
import com.example.core.theme.WarmSepiaSubtext
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.model.MonopolyBoardData
import com.example.games.monopoly.model.MonopolyColorGroup
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolyPlayerState
import com.example.games.monopoly.ui.MonopolyStrings

data class MonopolyPlayerWealthRow(
    val player: MonopolyPlayerState,
    val cash: Int,
    val equity: Int,
    val netWorth: Int,
    val deedCount: Int,
    val monopolyCount: Int,
    val buildingCount: Int,
)

data class MonopolyRentThreatEntry(
    val spaceIndex: Int,
    val name: String,
    val group: MonopolyColorGroup,
    val ownerName: String,
    val ownerSeatIndex: Int,
    val liveRent: Int,
    val buildingLevel: Int,
)

object MonopolyWealthAnalytics {
    fun buildWealthRows(state: MonopolyGameState): List<MonopolyPlayerWealthRow> {
        return state.players.map { player ->
            val net = MonopolyEngine.calculateNetWorth(state, player.id)
            val cash = if (player.bankrupt) 0 else player.cash.coerceAtLeast(0)
            val equity = (net - cash).coerceAtLeast(0)
            val owned = MonopolyEngine.ownedSpaces(state, player.id)
            val monopolies = MonopolyColorGroup.entries.count { grp ->
                grp.isBuildableStreet() && MonopolyEngine.ownsFullColorGroup(state, player.id, grp)
            }
            val buildings = owned.sumOf { it.buildingLevel }
            MonopolyPlayerWealthRow(
                player = player,
                cash = cash,
                equity = equity,
                netWorth = net,
                deedCount = owned.size,
                monopolyCount = monopolies,
                buildingCount = buildings,
            )
        }.sortedByDescending { it.netWorth }
    }

    fun topRentThreats(state: MonopolyGameState, isPersian: Boolean, limit: Int = 6): List<MonopolyRentThreatEntry> {
        return state.properties.values
            .filter { it.ownerId != null && !it.mortgaged }
            .mapNotNull { prop ->
                val owner = state.playerById(prop.ownerId) ?: return@mapNotNull null
                val rent = MonopolyEngine.calculateRent(state, prop.spaceIndex, diceTotal = 7)
                if (rent <= 0) return@mapNotNull null
                val spec = MonopolyBoardData.space(prop.spaceIndex)
                MonopolyRentThreatEntry(
                    spaceIndex = prop.spaceIndex,
                    name = if (isPersian) spec.nameFa else spec.nameEn,
                    group = spec.group,
                    ownerName = owner.name,
                    ownerSeatIndex = owner.seatIndex,
                    liveRent = rent,
                    buildingLevel = prop.buildingLevel,
                )
            }
            .sortedByDescending { it.liveRent }
            .take(limit)
    }
}

/**
 * Vintage GuildHall Tycoon Wealth Breakdown & Live Rent Threat Analytics Dialog.
 */
@Composable
fun MonopolyWealthChartDialog(
    state: MonopolyGameState,
    isPersian: Boolean,
    showRentHeatmap: Boolean,
    onToggleRentHeatmap: () -> Unit,
    onInspectSpace: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val wealthRows = remember(state) { MonopolyWealthAnalytics.buildWealthRows(state) }
    val rentThreats = remember(state, isPersian) { MonopolyWealthAnalytics.topRentThreats(state, isPersian) }
    val maxWealth = remember(wealthRows) { (wealthRows.maxOfOrNull { it.netWorth } ?: 1).coerceAtLeast(1) }

    var animateBars by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateBars = true }
    val barProgress by animateFloatAsState(
        targetValue = if (animateBars) 1f else 0f,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "wealth_bar_reveal",
    )

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        scrimColor = MahoganyInk.copy(alpha = 0.76f),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = DarkLacquerSurface,
            border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.80f)),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("monopoly_wealth_chart_dialog"),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                GildedCornerOrnamentCanvas(
                    modifier = Modifier.matchParentSize(),
                    color = BurnishedGold,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Header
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
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MonopolyPalette.BoardWoodMid,
                                border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.7f)),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Leaderboard,
                                    contentDescription = null,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(20.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = MonopolyStrings.wealthChartTitle(isPersian),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = WarmIvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = MonopolyStrings.wealthChartSubtitle(isPersian),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmSepiaSubtext,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                haptics.cardTap()
                                onDismiss()
                            },
                            modifier = Modifier.testTag("monopoly_wealth_close_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = MonopolyStrings.close(isPersian),
                                tint = WarmSepiaSubtext,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    HorizontalDivider(color = BurnishedGold.copy(alpha = 0.25f))

                    // Adaptive Landscape 2-Pane Body: Stacked Net Worth Bars (Left) + Top Rent Traps (Right)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Left Pane: Stacked Wealth Breakdown
                        Column(
                            modifier = Modifier
                                .weight(1.15f)
                                .verticalScroll(rememberScrollState())
                                .testTag("monopoly_wealth_chart_bars"),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Legend
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                LegendSwatch(
                                    color = MonopolyPalette.WealthCashEmerald,
                                    label = MonopolyStrings.wealthLegendCash(isPersian),
                                )
                                LegendSwatch(
                                    color = MonopolyPalette.WealthEquityGold,
                                    label = MonopolyStrings.wealthLegendEquity(isPersian),
                                )
                            }

                            wealthRows.forEachIndexed { idx, row ->
                                val seatCol = MonopolyPalette.seatColor(row.player.seatIndex)
                                val cashFrac = (row.cash.toFloat() / maxWealth.toFloat()).coerceIn(0f, 1f) * barProgress
                                val eqFrac = (row.equity.toFloat() / maxWealth.toFloat()).coerceIn(0f, 1f) * barProgress

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = DarkLacquerSurfaceVariant.copy(alpha = if (row.player.bankrupt) 0.45f else 0.88f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (idx == 0 && !row.player.bankrupt) BurnishedGold.copy(alpha = 0.72f)
                                        else BurnishedGold.copy(alpha = 0.22f),
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(seatCol),
                                                )
                                                Text(
                                                    text = "${idx + 1}. ${row.player.name}",
                                                    color = WarmIvoryText,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Text(
                                                text = if (row.player.bankrupt) {
                                                    MonopolyStrings.bankruptBadge(isPersian)
                                                } else {
                                                    "$${row.netWorth}"
                                                },
                                                color = if (row.player.bankrupt) LacquerRed else BurnishedGoldBright,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Black,
                                            )
                                        }

                                        // Stacked Cash + Equity Bar
                                        Canvas(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(5.dp)),
                                        ) {
                                            drawRoundRect(
                                                color = MonopolyPalette.WealthBarTrack,
                                                size = size,
                                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                                            )
                                            val cashW = size.width * cashFrac
                                            val eqW = (size.width * eqFrac).coerceAtMost(size.width - cashW)
                                            if (cashW > 0.5f) {
                                                drawRoundRect(
                                                    color = MonopolyPalette.WealthCashEmerald,
                                                    topLeft = Offset.Zero,
                                                    size = Size(cashW, size.height),
                                                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                                                )
                                            }
                                            if (eqW > 0.5f) {
                                                drawRect(
                                                    color = MonopolyPalette.WealthEquityGold,
                                                    topLeft = Offset(cashW, 0f),
                                                    size = Size(eqW, size.height),
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "$${row.cash} ${MonopolyStrings.cashLabel(isPersian)} · +$${row.equity}",
                                                color = WarmSepiaSubtext,
                                                fontSize = 10.sp,
                                            )
                                            Text(
                                                text = MonopolyStrings.wealthStatsMeta(
                                                    isPersian,
                                                    row.deedCount,
                                                    row.monopolyCount,
                                                    row.buildingCount,
                                                ),
                                                color = WarmSepiaSubtext,
                                                fontSize = 10.sp,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Right Pane: Top Live Rent Threats Leaderboard
                        Column(
                            modifier = Modifier
                                .weight(0.95f)
                                .verticalScroll(rememberScrollState())
                                .testTag("monopoly_rent_threats_section"),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Whatshot,
                                    contentDescription = null,
                                    tint = MonopolyPalette.HeatmapHigh,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = MonopolyStrings.wealthRentThreatsTitle(isPersian),
                                    color = BurnishedGoldBright,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (rentThreats.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = DarkLacquerSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = MonopolyStrings.wealthNoOwnedDeeds(isPersian),
                                        color = WarmSepiaSubtext,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            } else {
                                rentThreats.forEach { threat ->
                                    val heatCol = monopolyRentHeatColor(threat.liveRent)
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = DarkLacquerSurfaceVariant.copy(alpha = 0.90f),
                                        border = BorderStroke(1.dp, heatCol.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                haptics.cardTap()
                                                onDismiss()
                                                onInspectSpace(threat.spaceIndex)
                                            }
                                            .testTag("monopoly_rent_threat_${threat.spaceIndex}"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 9.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(6.dp)
                                                    .height(28.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(monopolyGroupColor(threat.group)),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = threat.name,
                                                    color = WarmIvoryText,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(7.dp)
                                                            .clip(CircleShape)
                                                            .background(MonopolyPalette.seatColor(threat.ownerSeatIndex)),
                                                    )
                                                    Text(
                                                        text = threat.ownerName,
                                                        color = WarmSepiaSubtext,
                                                        fontSize = 10.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    if (threat.buildingLevel > 0) {
                                                        Text(
                                                            text = if (threat.buildingLevel >= 5) "· HTL" else "· ${threat.buildingLevel}H",
                                                            color = BurnishedGoldBright,
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                    }
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = heatCol.copy(alpha = 0.22f),
                                                border = BorderStroke(1.dp, heatCol),
                                            ) {
                                                Text(
                                                    text = "$${threat.liveRent}",
                                                    color = WarmIvoryText,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = MonopolyStrings.wealthTapToInspectHint(isPersian),
                                    color = WarmSepiaSubtext,
                                    fontSize = 9.5.sp,
                                )
                            }
                        }
                    }

                    // Bottom Action Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BeveledLacquerCtaButton(
                            onClick = {
                                haptics.cardTap()
                                onToggleRentHeatmap()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("monopoly_wealth_toggle_heatmap_btn"),
                        ) {
                            Text(
                                text = if (showRentHeatmap) {
                                    if (isPersian) "خاموش کردن نقشه حرارتی" else "Hide Rent Heatmap"
                                } else {
                                    if (isPersian) "فعال کردن نقشه حرارتی" else "Show Rent Heatmap"
                                },
                                color = WarmIvoryText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BeveledLacquerCtaButton(
                            onClick = {
                                haptics.cardTap()
                                onDismiss()
                            },
                            modifier = Modifier.widthIn(min = 120.dp),
                        ) {
                            Text(
                                text = MonopolyStrings.close(isPersian),
                                color = WarmIvoryText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendSwatch(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color),
        )
        Text(
            text = label,
            color = WarmSepiaSubtext,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
