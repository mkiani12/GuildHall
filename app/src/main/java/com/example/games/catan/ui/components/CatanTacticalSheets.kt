package com.example.games.catan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.CatanPalette
import com.example.games.catan.engine.CatanBoardTopology
import com.example.games.catan.engine.CatanEngine
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.model.CatanPlayerState
import com.example.games.catan.model.CatanResource
import com.example.games.catan.ui.CatanStrings
import java.util.Locale

/**
 * Landscape-optimized Tactical Analytics Dialog combining:
 * 1) Live Production Forecast (your exact resource yields & pip odds per roll 2..12)
 * 2) Dice Roll Histogram Chart (actual 2..12 frequencies vs expected theoretical bell curve)
 */
@Composable
fun CatanTacticalAnalyticsDialog(
    state: CatanGameState,
    viewingPlayer: CatanPlayerState,
    isPersian: Boolean,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Production Forecast, 1 = Dice Histogram
    val forecast = remember(state.buildings, state.hexes, state.robberHexId, viewingPlayer.id) {
        CatanEngine.computeProductionForecast(state, viewingPlayer.id)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CatanPalette.ParlorParchment,
            border = BorderStroke(2.dp, CatanPalette.ParlorBrassRule),
            shadowElevation = 18.dp,
            modifier = Modifier
                .widthIn(min = 420.dp, max = 660.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("catan_tactical_analytics_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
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
                    ) {
                        Icon(
                            imageVector = if (activeTab == 0) Icons.Default.TrendingUp else Icons.Default.BarChart,
                            contentDescription = null,
                            tint = CatanPalette.ParlorBrassRule,
                        )
                        Column {
                            Text(
                                text = CatanStrings.tacticalLedgerTitle(isPersian),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = CatanPalette.ParlorInk,
                            )
                            Text(
                                text = if (isPersian) {
                                    "${viewingPlayer.name} · قدرت تولید ${forecast.totalPips} نقطه · ${state.diceRollHistory.size} پرتاب تاس"
                                } else {
                                    "${viewingPlayer.name} · ${forecast.totalPips} Total Pips · ${state.diceRollHistory.size} Rolls Logged"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = CatanPalette.ParlorSepiaSubtext,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("catan_tactical_analytics_close_btn"),
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = if (isPersian) "بستن" else "Close",
                            tint = CatanPalette.ParlorInk,
                        )
                    }
                }

                // Segmented Tab Bar (48dp touch targets)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val tabs = listOf(
                        CatanStrings.productionForecastTab(isPersian),
                        CatanStrings.diceHistogramTab(isPersian),
                    )
                    tabs.forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                activeTab = idx
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) CatanPalette.RailSurface else CatanPalette.ParlorParchmentCard,
                            border = BorderStroke(
                                1.2.dp,
                                if (selected) CatanPalette.CompassGold else CatanPalette.ParlorBrassRule.copy(alpha = 0.5f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("catan_analytics_tab_$idx"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) CatanPalette.CompassGold else CatanPalette.ParlorInk,
                                )
                            }
                        }
                    }
                }

                if (activeTab == 0) {
                    // Tab 0: Live Production Forecast
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CatanPalette.ParlorParchmentLight,
                        border = BorderStroke(1.dp, CatanPalette.ParlorBrassRule.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catan_production_forecast_panel"),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (isPersian) "میانگین مورد انتظار در هر پرتاب تاس" else "Expected Yield per Dice Roll",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = CatanPalette.ParlorInk,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                CatanResource.entries.forEach { res ->
                                    val expected = forecast.expectedPerRoll[res] ?: 0f
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = catanResourceColor(res).copy(alpha = if (expected > 0f) 0.90f else 0.30f),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(text = catanResourceGlyph(res), fontSize = 13.sp)
                                            Text(
                                                text = String.format(Locale.US, "%.2f", expected),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Black,
                                                color = CatanPalette.HarborSailIvory,
                                            )
                                            Text(
                                                text = CatanStrings.resourceShort(res, isPersian),
                                                fontSize = 9.sp,
                                                color = CatanPalette.HarborSailIvory.copy(alpha = 0.9f),
                                            )
                                        }
                                    }
                                }
                                if (forecast.expectedGoldPerRoll > 0f || state.rules.goldHexesEnabled) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = CatanPalette.GoldRiverFill.copy(alpha = if (forecast.expectedGoldPerRoll > 0f) 0.95f else 0.30f),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(text = "✦", fontSize = 13.sp, color = CatanPalette.GoldRiverShimmer)
                                            Text(
                                                text = String.format(Locale.US, "%.2f", forecast.expectedGoldPerRoll),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Black,
                                                color = CatanPalette.HarborSailIvory,
                                            )
                                            Text(
                                                text = if (isPersian) "طلا" else "GOLD",
                                                fontSize = 9.sp,
                                                color = CatanPalette.GoldRiverShimmer,
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = CatanPalette.ParlorBrassRule.copy(alpha = 0.35f))

                            // Per-number roll grid (2..6 and 8..12)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                forecast.byRoll.forEach { entry ->
                                    val isHot = entry.rollNumber == 6 || entry.rollNumber == 8
                                    val hasYield = entry.resources.isNotEmpty() || entry.goldPicks > 0
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = when {
                                            entry.blockedByRobber -> CatanPalette.DangerCrimson.copy(alpha = 0.16f)
                                            hasYield -> CatanPalette.ParlorParchmentCard
                                            else -> CatanPalette.ParlorParchmentDeep.copy(alpha = 0.45f)
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                entry.blockedByRobber -> CatanPalette.DangerCrimson
                                                hasYield -> CatanPalette.ParlorBrassRule
                                                else -> CatanPalette.ParlorBrassRule.copy(alpha = 0.25f)
                                            },
                                        ),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = entry.rollNumber.toString(),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Black,
                                                color = if (isHot) CatanPalette.ChitHotRed else CatanPalette.ParlorInk,
                                            )
                                            Text(
                                                text = "${((entry.pips * 100f) / 36f).toInt()}%",
                                                fontSize = 9.sp,
                                                color = CatanPalette.ParlorSepiaSubtext,
                                            )
                                            if (entry.blockedByRobber) {
                                                Text(text = "🏴", fontSize = 11.sp)
                                            }
                                            entry.resources.entries.forEach { (res, amt) ->
                                                Text(
                                                    text = "${amt}${catanResourceGlyph(res)}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = CatanPalette.ParlorInk,
                                                )
                                            }
                                            if (entry.goldPicks > 0) {
                                                Text(
                                                    text = "${entry.goldPicks}✦",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = CatanPalette.GoldRiverFill,
                                                )
                                            }
                                            if (!hasYield && !entry.blockedByRobber) {
                                                Text(
                                                    text = "–",
                                                    fontSize = 10.sp,
                                                    color = CatanPalette.ParlorSepiaSubtext.copy(alpha = 0.5f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Tab 1: Dice Roll Histogram Chart (Actual vs Expected Curve)
                    CatanDiceRollHistogramCard(
                        history = state.diceRollHistory,
                        isPersian = isPersian,
                    )
                }
            }
        }
    }
}

@Composable
private fun CatanDiceRollHistogramCard(
    history: List<Int>,
    isPersian: Boolean,
) {
    val counts = remember(history) {
        (2..12).associateWith { num -> history.count { it == num } }
    }
    val totalRolls = history.size
    val maxCount = remember(counts, totalRolls) {
        val peakActual = counts.values.maxOrNull() ?: 1
        val peakExpected = if (totalRolls > 0) (totalRolls * 6f / 36f) else 1f
        maxOf(peakActual.toFloat(), peakExpected, 2f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CatanPalette.ParlorParchmentLight,
        border = BorderStroke(1.dp, CatanPalette.ParlorBrassRule.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("catan_dice_histogram_chart"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isPersian) "توزیع واقعی تاس در برابر منحنی احتمال" else "Actual Rolls vs Expected Bell Curve",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = CatanPalette.ParlorInk,
                )
                Text(
                    text = if (isPersian) "مجموع: $totalRolls پرتاب" else "Total: $totalRolls rolls",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = CatanPalette.ParlorSepiaSubtext,
                )
            }

            // Bar chart canvas with expected theoretical curve overlay
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
            ) {
                val padX = 8f
                val padTop = 14f
                val padBottom = 8f
                val chartW = (size.width - padX * 2f).coerceAtLeast(10f)
                val chartH = (size.height - padTop - padBottom).coerceAtLeast(10f)
                val slotW = chartW / 11f
                val barW = slotW * 0.62f

                // Baseline
                drawLine(
                    color = CatanPalette.ParlorBrassRule.copy(alpha = 0.5f),
                    start = Offset(padX, padTop + chartH),
                    end = Offset(padX + chartW, padTop + chartH),
                    strokeWidth = 1.5f,
                )

                val curvePoints = mutableListOf<Offset>()
                for (i in 0 until 11) {
                    val roll = i + 2
                    val count = counts[roll] ?: 0
                    val barH = (count.toFloat() / maxCount) * chartH
                    val centerX = padX + slotW * (i + 0.5f)
                    val barColor = when (roll) {
                        7 -> CatanPalette.RaidShockwaveCrimson
                        6, 8 -> CatanPalette.CompassGold
                        else -> CatanPalette.PositiveEmerald
                    }
                    if (barH > 0f) {
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(centerX - barW / 2f, padTop + chartH - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(6f, 6f),
                        )
                    }
                    // Expected curve point
                    val weight = if (roll == 7) 6 else CatanBoardTopology.pipWeight(roll)
                    val expected = (totalRolls.coerceAtLeast(12) * weight) / 36f
                    val expH = ((expected / maxOf(maxCount, totalRolls.coerceAtLeast(12) * 6f / 36f)) * chartH).coerceIn(0f, chartH)
                    curvePoints.add(Offset(centerX, padTop + chartH - expH))
                }

                // Draw smooth expected probability dashed/solid gold-sepia line
                if (curvePoints.size >= 2) {
                    val path = Path().apply {
                        moveTo(curvePoints.first().x, curvePoints.first().y)
                        for (i in 1 until curvePoints.size) {
                            lineTo(curvePoints[i].x, curvePoints[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = CatanPalette.ParlorInk.copy(alpha = 0.58f),
                        style = Stroke(width = 2.4f, cap = StrokeCap.Round),
                    )
                    curvePoints.forEach { pt ->
                        drawCircle(color = CatanPalette.ParlorInk.copy(alpha = 0.72f), radius = 3.5f, center = pt)
                    }
                }
            }

            // Number & count labels row
            Row(modifier = Modifier.fillMaxWidth()) {
                for (roll in 2..12) {
                    val count = counts[roll] ?: 0
                    val isHot = roll == 6 || roll == 8
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = roll.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = when {
                                roll == 7 -> CatanPalette.RaidShockwaveCrimson
                                isHot -> CatanPalette.ChitHotRed
                                else -> CatanPalette.ParlorInk
                            },
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = count.toString(),
                            fontSize = 9.5.sp,
                            color = CatanPalette.ParlorSepiaSubtext,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive Gold River Harvest Picker Dialog: appears when a rolled dice number lands on a
 * Gold River hex adjacent to a human player's Settlement (1 pick) or City (2 picks).
 */
@Composable
fun CatanGoldHarvestDialog(
    state: CatanGameState,
    player: CatanPlayerState,
    requiredPicks: Int,
    isPersian: Boolean,
    onConfirm: (Map<CatanResource, Int>) -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val chosen = remember(player.id, requiredPicks) {
        mutableStateMapOf<CatanResource, Int>().apply {
            CatanResource.entries.forEach { put(it, 0) }
        }
    }
    val selectedTotal = chosen.values.sum()

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CatanPalette.ParlorParchment,
            border = BorderStroke(2.dp, CatanPalette.GoldRiverHighlight),
            shadowElevation = 18.dp,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .widthIn(min = 340.dp, max = 460.dp)
                .testTag("catan_gold_harvest_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .background(CatanPalette.GoldRiverFill, CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = CatanPalette.GoldRiverShimmer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = CatanStrings.goldRiverHarvestTitle(isPersian),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = CatanPalette.ParlorInk,
                        )
                        Text(
                            text = if (isPersian) {
                                "${player.name}: $selectedTotal از $requiredPicks منبع دلخواه برگزینید"
                            } else {
                                "${player.name}: Choose $selectedTotal / $requiredPicks bonus resource(s)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = CatanPalette.ParlorSepiaSubtext,
                        )
                    }
                }

                CatanResource.entries.forEach { res ->
                    val count = chosen[res] ?: 0
                    val bankStock = CatanEngine.bankRemaining(state, res)
                    val canInc = selectedTotal < requiredPicks && count < bankStock
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CatanPalette.ParlorParchmentLight,
                        border = BorderStroke(1.dp, catanResourceColor(res).copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(catanResourceColor(res), CircleShape),
                                ) {
                                    Text(text = catanResourceGlyph(res), fontSize = 13.sp)
                                }
                                Column {
                                    Text(
                                        text = CatanStrings.resourceName(res, isPersian),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = CatanPalette.ParlorInk,
                                    )
                                    Text(
                                        text = CatanStrings.bankStockLabel(isPersian, bankStock),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CatanPalette.ParlorSepiaSubtext,
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        haptics.cardTap()
                                        if (count > 0) chosen[res] = count - 1
                                    },
                                    enabled = count > 0,
                                    modifier = Modifier.testTag("catan_gold_minus_${res.name.lowercase()}"),
                                ) {
                                    Icon(
                                        Icons.Default.Remove,
                                        contentDescription = if (isPersian) "کاهش" else "Decrease",
                                        tint = CatanPalette.ParlorInk,
                                    )
                                }
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CatanPalette.ParlorInk,
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                )
                                IconButton(
                                    onClick = {
                                        haptics.cardTap()
                                        if (canInc) chosen[res] = count + 1
                                    },
                                    enabled = canInc,
                                    modifier = Modifier.testTag("catan_gold_plus_${res.name.lowercase()}"),
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = if (isPersian) "افزایش" else "Increase",
                                        tint = CatanPalette.ParlorInk,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = {
                        haptics.milestoneConfirm()
                        onConfirm(chosen.filterValues { it > 0 })
                    },
                    enabled = selectedTotal == requiredPicks,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CatanPalette.GoldRiverFill,
                        contentColor = CatanPalette.HarborSailIvory,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("catan_gold_confirm_btn"),
                ) {
                    Text(
                        text = if (isPersian) "دریافت طلا و ادامه" else "Claim Gold Harvest",
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}
