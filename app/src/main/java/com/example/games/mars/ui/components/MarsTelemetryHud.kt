package com.example.games.mars.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens

/**
 * Authentic Deep-Space Cosmos Tabletop Background shared across the board, drafting phase,
 * corporation setup, and endgame ceremony so the entire app feels like the real board game.
 */
@Composable
fun MarsSpaceTabletopBackdrop(
    scrimAlpha: Float = 0.42f,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_mars_space_backdrop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070B12).copy(alpha = scrimAlpha)),
        )
    }
}

/**
 * Dedicated Tactile Martian Telemetry HUD Component.
 *
 * Displays:
 * 1. Top Command Header: Back button, embossed Generation plate, Active Faction/Phase plate, and Rivals/Log/Rules actions.
 * 2. Global Terraforming Copper Progress Trackers:
 *    - Temperature (-30°C → +8°C) with official thermometer icon & milestone ticks (-24°C, -20°C, 0°C Ocean).
 *    - Oxygen (0% → 14%) with official O₂ badge & 8% (+Temp) milestone tick.
 *    - Oceans (0/9) with official Ocean hex icon & 9 discrete copper-bezeled ocean pips.
 * 3. Individual Progress Telemetry Strip:
 *    - Personal Terraforming Rating (TR globe), Net M€ Income/Gen (TR + M€ Prod),
 *      Owned Tiles / Played Projects count, and overall Terraforming completion % copper gauge.
 */
@Composable
fun MarsTelemetryHud(
    state: MarsMatchState,
    viewingPlayer: MarsPlayerState,
    strings: MarsStringBundle,
    onBack: () -> Unit,
    onOpenOpponents: () -> Unit,
    onOpenLog: () -> Unit,
    onOpenRules: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val copperBezelBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                MarsTokens.CopperDeep,
                MarsTokens.CopperPrimary,
                MarsTokens.CopperBright,
                MarsTokens.CopperPrimary,
                MarsTokens.CopperDeep,
            ),
        )
    }

    val tempProgress = ((state.temperature - MarsRulesEngine.MIN_TEMP).toFloat() / 38f).coerceIn(0f, 1f)
    val o2Progress = (state.oxygen.toFloat() / MarsRulesEngine.MAX_OXYGEN.toFloat()).coerceIn(0f, 1f)
    val oceanProgress = (state.oceansPlaced.toFloat() / MarsRulesEngine.MAX_OCEANS.toFloat()).coerceIn(0f, 1f)
    val overallGlobalPct = (((tempProgress + o2Progress + oceanProgress) / 3f) * 100f).toInt().coerceIn(0, 100)

    val viewingCorp = remember(viewingPlayer.corporationId) { MarsCorpCatalog.get(viewingPlayer.corporationId) }
    val ownedTileCount = remember(state.hexes, viewingPlayer.id) {
        state.hexes.count { it.ownerId == viewingPlayer.id && it.tileType != null }
    }
    val mcIncomePerGen = viewingPlayer.tr + viewingPlayer.production.mc

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF15100E),
                        Color(0xFF0E1420),
                    ),
                ),
            )
            .testTag("mars_telemetry_hud"),
    ) {
        // Top Brushed Copper Trim Line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(copperBezelBrush),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // 1. Header Row: Back · Generation Plate · Active Turn Pill · Rivals / Log / Rules
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("mars_hud_back_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MarsTokens.CopperBright,
                        modifier = Modifier.size(19.dp),
                    )
                }

                // Embossed Copper Generation Plate
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF241710),
                    border = BorderStroke(1.2.dp, MarsTokens.CopperPrimary),
                ) {
                    val genText = if (state.mode == MarsPlayMode.SOLO_14_GEN) {
                        "${strings.genShort} ${state.generation}/${state.maxSoloGenerations}"
                    } else {
                        "${strings.genShort} ${state.generation}"
                    }
                    Text(
                        text = genText,
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = MarsTokens.CopperBright,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                // Active Turn & Phase Status Pill
                val active = state.activePlayer
                if (active != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(active.colorHex).copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, Color(active.colorHex).copy(alpha = 0.85f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // Player Acrylic Cube Indicator
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(active.colorHex))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(2.dp)),
                            )
                            Text(
                                text = "${active.name} · ${strings.phaseLabel(state.phase)}",
                                fontFamily = MarsTokens.bodyFont(strings.isPersian),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MarsTokens.ParchmentIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }

                HudActionIconButton(
                    icon = Icons.Default.Groups,
                    contentDesc = strings.rivalsTitle,
                    tint = MarsTokens.ParchmentIvory,
                    onClick = onOpenOpponents,
                )
                HudActionIconButton(
                    icon = Icons.Default.History,
                    contentDesc = strings.logTitle,
                    tint = MarsTokens.ParchmentIvory,
                    onClick = onOpenLog,
                )
                HudActionIconButton(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    contentDesc = strings.rulesTitle,
                    tint = MarsTokens.CopperBright,
                    onClick = onOpenRules,
                )
            }

            // 2. Global Terraforming Copper Progress Trackers (Temperature | Oxygen | Oceans)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mars_global_trackers_row"),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CopperTemperatureTracker(
                    temperature = state.temperature,
                    progress = tempProgress,
                    isMaxed = state.temperature >= MarsRulesEngine.MAX_TEMP,
                    modifier = Modifier.weight(1.08f),
                )
                CopperOxygenTracker(
                    oxygen = state.oxygen,
                    progress = o2Progress,
                    isMaxed = state.oxygen >= MarsRulesEngine.MAX_OXYGEN,
                    modifier = Modifier.weight(1.0f),
                )
                CopperOceanTracker(
                    oceansPlaced = state.oceansPlaced,
                    isMaxed = state.oceansPlaced >= MarsRulesEngine.MAX_OCEANS,
                    modifier = Modifier.weight(1.08f),
                )
            }

            // 3. Individual Progress & Planetary Completion Strip (Copper Telemetry Plate)
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = Color(0xFF171419),
                border = BorderStroke(1.dp, MarsTokens.CopperDeep.copy(alpha = 0.9f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mars_individual_telemetry_strip"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    // Personal TR Globe + Rating
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MarsTrGlobeIcon(size = 18.dp)
                        Text(
                            text = "${viewingPlayer.tr}",
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = MarsTokens.TrAmber,
                        )
                    }

                    HudVerticalDivider()

                    // Personal Net Income / Gen (TR + M€ Prod)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MarsOfficialResourceCube(type = MarsResourceType.MC, size = 16.dp)
                        Text(
                            text = "${if (mcIncomePerGen >= 0) "+" else ""}$mcIncomePerGen/${if (strings.isPersian) "نسل" else "g"}",
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MarsTokens.ResMc,
                            maxLines = 1,
                        )
                    }

                    HudVerticalDivider()

                    // Corporation & Personal Tableau Footprint
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = viewingCorp.name(strings.isPersian),
                            fontFamily = MarsTokens.displayFont(strings.isPersian),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MarsTokens.ParchmentIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (strings.isPersian) {
                                "$ownedTileCount کاشی · ${viewingPlayer.playedCardIds.size} پروژه"
                            } else {
                                "$ownedTileCount tiles · ${viewingPlayer.playedCardIds.size} projects"
                            },
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 8.5.sp,
                            color = MarsTokens.DustMuted,
                            maxLines = 1,
                        )
                    }

                    // Global Terraforming Completion Copper Badge
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MarsTokens.CopperDeep.copy(alpha = 0.55f),
                        border = BorderStroke(0.9.dp, MarsTokens.CopperPrimary),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = if (strings.isPersian) "مریخ" else "TERRA",
                                fontFamily = MarsTokens.TelemetryMono,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = MarsTokens.CopperBright,
                            )
                            Text(
                                text = "$overallGlobalPct%",
                                fontFamily = MarsTokens.TelemetryMono,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = if (overallGlobalPct == 100) MarsTokens.OxygenEmerald else MarsTokens.ParchmentIvory,
                            )
                        }
                    }
                }
            }
        }

        // Bottom Brushed Copper Trim Line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(copperBezelBrush),
        )
    }
}

@Composable
fun CopperTemperatureTracker(
    temperature: Int,
    progress: Float,
    isMaxed: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = Color(0xFF191316),
        border = BorderStroke(
            width = if (isMaxed) 1.4.dp else 1.dp,
            color = if (isMaxed) MarsTokens.CopperBright else MarsTokens.CopperPrimary.copy(alpha = 0.65f),
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    MarsThermometerIcon(size = 15.dp)
                    Text(
                        text = "${temperature}°C",
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isMaxed) MarsTokens.CopperBright else MarsTokens.ParchmentIvory,
                        maxLines = 1,
                    )
                }
                if (isMaxed) {
                    Icon(Icons.Default.Check, contentDescription = "Max Temp", tint = MarsTokens.OxygenEmerald, modifier = Modifier.size(12.dp))
                } else {
                    Text(
                        text = "+8°",
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 8.5.sp,
                        color = MarsTokens.DustMuted,
                    )
                }
            }
            // Copper-Framed Thermometer Bar with Bonus Milestone Ticks (-24°C, -20°C, 0°C)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
            ) {
                val r = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(color = Color(0xFF2A1D19), cornerRadius = r)
                val fillW = (size.width * progress).coerceAtLeast(if (progress > 0f) size.height else 0f)
                if (fillW > 0f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(MarsTokens.TempFrost, MarsTokens.CopperPrimary, MarsTokens.TempCoral),
                        ),
                        size = Size(fillW, size.height),
                        cornerRadius = r,
                    )
                }
                // Official board game bonus ticks: -24° (6/38), -20° (10/38), 0° Ocean (30/38)
                listOf(6f / 38f to MarsTokens.ResHeat, 10f / 38f to MarsTokens.ResHeat, 30f / 38f to MarsTokens.OceanCerulean).forEach { (frac, col) ->
                    val tx = size.width * frac
                    drawCircle(
                        color = col,
                        radius = size.height * 0.28f,
                        center = Offset(tx, size.height / 2f),
                    )
                }
                drawRoundRect(
                    color = MarsTokens.CopperPrimary.copy(alpha = 0.7f),
                    cornerRadius = r,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
    }
}

@Composable
fun CopperOxygenTracker(
    oxygen: Int,
    progress: Float,
    isMaxed: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = Color(0xFF131A19),
        border = BorderStroke(
            width = if (isMaxed) 1.4.dp else 1.dp,
            color = if (isMaxed) MarsTokens.OxygenEmerald else MarsTokens.CopperPrimary.copy(alpha = 0.65f),
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    MarsOxygenBadgeIcon(size = 15.dp)
                    Text(
                        text = "$oxygen%",
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isMaxed) MarsTokens.OxygenEmerald else MarsTokens.ParchmentIvory,
                        maxLines = 1,
                    )
                }
                if (isMaxed) {
                    Icon(Icons.Default.Check, contentDescription = "Max O2", tint = MarsTokens.OxygenEmerald, modifier = Modifier.size(12.dp))
                } else {
                    Text(
                        text = "14%",
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 8.5.sp,
                        color = MarsTokens.DustMuted,
                    )
                }
            }
            // Copper-Framed Oxygen Bar with 8% (+Temp) Milestone Tick
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
            ) {
                val r = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(color = Color(0xFF1D2421), cornerRadius = r)
                val fillW = (size.width * progress).coerceAtLeast(if (progress > 0f) size.height else 0f)
                if (fillW > 0f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFF28A866), MarsTokens.OxygenEmerald),
                        ),
                        size = Size(fillW, size.height),
                        cornerRadius = r,
                    )
                }
                // Official 8% Oxygen (+1 Temp) bonus marker
                val tickX = size.width * (8f / 14f)
                drawCircle(
                    color = MarsTokens.TempCoral,
                    radius = size.height * 0.28f,
                    center = Offset(tickX, size.height / 2f),
                )
                drawRoundRect(
                    color = MarsTokens.CopperPrimary.copy(alpha = 0.7f),
                    cornerRadius = r,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
    }
}

@Composable
fun CopperOceanTracker(
    oceansPlaced: Int,
    isMaxed: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = Color(0xFF121822),
        border = BorderStroke(
            width = if (isMaxed) 1.4.dp else 1.dp,
            color = if (isMaxed) MarsTokens.OceanCerulean else MarsTokens.CopperPrimary.copy(alpha = 0.65f),
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    MarsMiniHexTileIcon(tileType = MarsTileType.OCEAN, size = 15.dp)
                    Text(
                        text = "$oceansPlaced/9",
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isMaxed) MarsTokens.OceanCerulean else MarsTokens.ParchmentIvory,
                        maxLines = 1,
                    )
                }
                if (isMaxed) {
                    Icon(Icons.Default.Check, contentDescription = "Max Oceans", tint = MarsTokens.OxygenEmerald, modifier = Modifier.size(12.dp))
                }
            }
            // 9 Discrete Copper-Framed Ocean Tile Pips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF1B2330))
                    .border(0.9.dp, MarsTokens.CopperPrimary.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 2.dp, vertical = 1.5.dp),
                horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (i in 1..MarsRulesEngine.MAX_OCEANS) {
                    val filled = i <= oceansPlaced
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(
                                if (filled) MarsTokens.OceanCerulean else Color(0xFF2E3B4E),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun HudVerticalDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(18.dp)
            .background(MarsTokens.CopperDeep.copy(alpha = 0.8f)),
    )
}

@Composable
private fun HudActionIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = Color(0xFF1B2230),
        border = BorderStroke(0.9.dp, MarsTokens.CopperDeep),
        modifier = Modifier.size(30.dp),
    ) {
        IconButton(onClick = onClick, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
