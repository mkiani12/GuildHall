package com.example.games.powergrid.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.PowerGridPalette
import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridRules
import com.example.games.powergrid.ui.PowerGridStrings
import com.example.games.powergrid.ui.theme.PowerGridTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PowerGridMapLegendPanel(
    strings: PowerGridStrings,
    modifier: Modifier = Modifier,
) {
    val borderColor = PowerGridTokens.uiBorder
    PowerGridPanelSurface(modifier = modifier, accent = PowerGridTokens.Brass) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PowerGridSectionLabel(text = strings.mapLegendLabel)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LegendEntry(label = strings.legendBusbar) {
                    Canvas(modifier = Modifier.size(width = 26.dp, height = 14.dp)) {
                        drawLine(
                            color = PowerGridTokens.boardCopperDeep,
                            start = Offset(1.dp.toPx(), size.height / 2f),
                            end = Offset(size.width - 1.dp.toPx(), size.height / 2f),
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = PowerGridTokens.boardCopper,
                            start = Offset(1.dp.toPx(), size.height / 2f),
                            end = Offset(size.width - 1.dp.toPx(), size.height / 2f),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
                LegendEntry(label = strings.legendSockets) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        drawCircle(PowerGridPalette.Porcelain, radius = size.minDimension * 0.44f)
                        drawCircle(
                            color = PowerGridTokens.Brass,
                            radius = size.minDimension * 0.44f,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                        drawCircle(PowerGridPalette.PorcelainShadow, radius = size.minDimension * 0.13f, center = Offset(size.width * 0.5f, size.height * 0.26f))
                        drawCircle(PowerGridPalette.PorcelainShadow, radius = size.minDimension * 0.13f, center = Offset(size.width * 0.28f, size.height * 0.66f))
                        drawCircle(PowerGridPalette.PorcelainShadow, radius = size.minDimension * 0.13f, center = Offset(size.width * 0.72f, size.height * 0.66f))
                    }
                }
                LegendEntry(label = strings.legendPlaque) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        drawCircle(PowerGridPalette.Porcelain, radius = size.minDimension * 0.44f)
                        drawCircle(
                            color = PowerGridTokens.Brass,
                            radius = size.minDimension * 0.44f,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                        drawCircle(PowerGridTokens.boardInk, radius = size.minDimension * 0.12f)
                    }
                }
                LegendEntry(label = strings.legendPath) {
                    Canvas(modifier = Modifier.size(width = 26.dp, height = 14.dp)) {
                        drawLine(
                            color = PowerGridTokens.boardCopperGlow,
                            start = Offset(1.dp.toPx(), size.height / 2f),
                            end = Offset(size.width - 1.dp.toPx(), size.height / 2f),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
                        )
                    }
                }
                LegendEntry(label = strings.legendRegion) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        drawRoundRect(
                            color = PowerGridTokens.regionWash(2).copy(alpha = 0.9f),
                            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                            size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                        )
                        drawRoundRect(
                            color = borderColor,
                            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                            size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                }
                LegendEntry(label = strings.legendLeader) {
                    Canvas(modifier = Modifier.size(width = 26.dp, height = 14.dp)) {
                        drawLine(
                            color = PowerGridTokens.boardCopperDeep.copy(alpha = 0.6f),
                            start = Offset(2.dp.toPx(), size.height * 0.75f),
                            end = Offset(size.width - 3.dp.toPx(), size.height * 0.25f),
                            strokeWidth = 1.2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendEntry(
    label: String,
    symbol: @Composable () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        symbol()
        Text(
            text = label,
            color = PowerGridTokens.uiTextMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun PowerGridOperatingNotePanel(
    state: PowerGridMatchState,
    strings: PowerGridStrings,
    modifier: Modifier = Modifier,
) {
    val step2Threshold = PowerGridRules.step2Threshold(state.players.size)
    val fabled = if (PowerGridModule.FABLED in state.modules) {
        PowerGridPlantCatalog.fabledCardById(state.fabledCardId)
    } else {
        null
    }
    PowerGridPanelSurface(modifier = modifier, accent = PowerGridTokens.Copper) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PowerGridSectionLabel(
                text = strings.operatingNoteTitle,
                trailing = strings.map(state.map),
            )
            Text(
                text = strings.mapSubtitle(state.map),
                color = PowerGridTokens.uiTextPrimary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 14.sp,
            )
            Text(
                text = strings.t(
                    "50 E start · slots 10/15/20 · Step 2 at $step2Threshold cities · ${PowerGridRules.END_GAME_CITIES} cities ends the game",
                    "شروع ۵۰ الکترو · جایگاه ۱۰/۱۵/۲۰ · مرحله ۲ با ${strings.digits(step2Threshold)} شهر · پایان با ${strings.digits(PowerGridRules.END_GAME_CITIES)} شهر",
                ),
                color = PowerGridTokens.uiTextMuted,
                fontSize = 9.5.sp,
                lineHeight = 13.sp,
            )
            val mapSpec = com.example.games.powergrid.data.PowerGridMapCatalog.specFor(state.map)
            if (state.activeRegionIndices.isNotEmpty() && state.activeRegionIndices.size < mapSpec.regions.size) {
                val activeNames = mapSpec.regions
                    .filter { it.index in state.activeRegionIndices }
                    .joinToString(" · ") { if (strings.isPersian) it.nameFa else it.nameEn }
                Text(
                    text = strings.t(
                        "Active regions (${state.activeRegionIndices.size}/${mapSpec.regions.size}): $activeNames",
                        "مناطق فعال (${strings.digits(state.activeRegionIndices.size)}/${strings.digits(mapSpec.regions.size)}): $activeNames",
                    ),
                    color = PowerGridTokens.accentGold,
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (state.modules.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = PowerGridTokens.Copper.copy(alpha = 0.12f),
                    border = BorderStroke(0.9.dp, PowerGridTokens.uiBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "${strings.operatingNoteModules}: " +
                            state.modules.map { strings.module(it) }.joinToString(" · "),
                        color = PowerGridTokens.warningText,
                        fontSize = 8.5.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                }
            }
            if (fabled != null) {
                Text(
                    text = "${strings.fabledChapterLabel}: ${strings.fabledCard(fabled)} — ${strings.fabledCardDescription(fabled)}",
                    color = PowerGridTokens.accentGold,
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
