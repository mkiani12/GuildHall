package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.AsyncDrawableImage
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLocationDef
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Central fortified Colony compound rendered over the illustrated campfire palisade.
 * Shows all 6 perimeter entrance gates with live zombie/barricade slots, Colony vitals
 * (Food vs Upkeep, Waste, Helpless, Starvation, Improvements), and docked survivor standees.
 */
@Composable
fun DowMapColonyCompoundNode(
    state: DowGameState,
    vision: DowSnowboundMapAtlas.MapVisionSnapshot,
    selectedSurvivorId: String?,
    focusedLocationId: String?,
    focusedGateIndex: Int?,
    animationsEnabled: Boolean,
    strings: DowStrings,
    onTapColony: () -> Unit,
    onTapGate: (Int) -> Unit,
    onSelectSurvivor: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    val colonyVision = vision.locationVisions[DowBoard.COLONY_ID]
    val occupants = state.survivorsAt(DowBoard.COLONY_ID)
    val foodNeeded = DowEngine.requiredFood(state)
    val starvingRisk = state.colony.food < foodNeeded
    val wasteDanger = state.colony.waste.size >= 8
    val isFocused = focusedLocationId == DowBoard.COLONY_ID
    val isMoveTarget = colonyVision?.isLegalMoveTarget == true
    val hasOverrun = vision.colonyOverrunGateCount > 0

    val pulseTransition = rememberInfiniteTransition(label = "dow_colony_overrun_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dow_colony_pulse_alpha",
    )
    val effectivePulse = if (animationsEnabled) pulseAlpha else 1f

    val borderColor = when {
        isFocused -> BurnishedGoldBright
        hasOverrun -> p.BiohazardCrimson.copy(alpha = effectivePulse)
        isMoveTarget && colonyVision.hasFuelSafeMove -> p.MoraleSafeJade
        isMoveTarget -> p.GlacierIce
        colonyVision?.hasSelectedSurvivor == true -> BurnishedGold
        else -> BurnishedGold.copy(alpha = 0.72f)
    }

    Surface(
        modifier = modifier
            .shadow(if (isFocused || hasOverrun) 12.dp else 6.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onTapColony)
            .testTag("dow_map_node_${DowBoard.COLONY_ID}"),
        shape = RoundedCornerShape(18.dp),
        color = p.FrostTableNight.copy(alpha = 0.92f),
        border = BorderStroke(
            width = if (isFocused || hasOverrun || isMoveTarget) 2.2.dp else 1.4.dp,
            color = borderColor,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            BurnishedGold.copy(alpha = 0.16f),
                            p.FrostTableNight.copy(alpha = 0.94f),
                        ),
                    ),
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top 3 Perimeter Gates (Doors 01, 02, 03)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (gateIdx in 0..2) {
                    val gate = vision.colonyGates[gateIdx]
                    DowColonyGateChip(
                        gate = gate,
                        selected = focusedLocationId == DowBoard.COLONY_ID && focusedGateIndex == gateIdx,
                        pulseAlpha = effectivePulse,
                        strings = strings,
                        onClick = { onTapGate(gateIdx) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Center Colony Heart: Title + Live Vitals + Survivors
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = strings.colony,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = p.SnowdriftPaper,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (isMoveTarget) {
                        DowMapMoveBadge(
                            isSafe = colonyVision.hasFuelSafeMove || colonyVision.hasSafeAbilityMove,
                            strings = strings,
                        )
                    } else if (hasOverrun) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = p.BiohazardCrimson,
                        ) {
                            Text(
                                text = strings.overrun.uppercase(),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                color = IvoryCardSurface,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }

                // Live Colony Gauges Row: Food/Upkeep, Waste, Helpless, Starvation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DowMapMicroStat(
                        icon = Icons.Default.Restaurant,
                        text = "${strings.digit(state.colony.food)}/${strings.digit(foodNeeded)}",
                        tint = if (starvingRisk) p.StarvationRust else p.SymbolFood,
                        highlighted = starvingRisk,
                    )
                    DowMapMicroStat(
                        icon = Icons.Default.DeleteOutline,
                        text = "${strings.digit(state.colony.waste.size)}/10",
                        tint = if (wasteDanger) p.BiohazardCrimson else p.WasteMoss,
                        highlighted = wasteDanger,
                    )
                    DowMapMicroStat(
                        icon = Icons.Default.People,
                        text = strings.digit(state.colony.inCareCount()),
                        tint = p.GlacierIce,
                    )
                    if (state.colony.starvation > 0) {
                        DowMapMicroStat(
                            icon = Icons.Default.Warning,
                            text = "S${strings.digit(state.colony.starvation)}",
                            tint = p.BiohazardCrimson,
                            highlighted = true,
                        )
                    }
                    val completedImpr = state.colony.improvements.count { it.completed }
                    if (completedImpr > 0) {
                        DowMapMicroStat(
                            icon = Icons.Default.Build,
                            text = strings.digit(completedImpr),
                            tint = BurnishedGoldBright,
                        )
                    }
                }

                // Docked Colony Survivor Standees
                DowMapSurvivorStrip(
                    state = state,
                    occupants = occupants,
                    selectedSurvivorId = selectedSurvivorId,
                    maxVisible = 6,
                    strings = strings,
                    onSelectSurvivor = onSelectSurvivor,
                )
            }

            // Bottom 3 Perimeter Gates (Doors 04, 05, 06)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (gateIdx in 3..5) {
                    val gate = vision.colonyGates[gateIdx]
                    DowColonyGateChip(
                        gate = gate,
                        selected = focusedLocationId == DowBoard.COLONY_ID && focusedGateIndex == gateIdx,
                        pulseAlpha = effectivePulse,
                        strings = strings,
                        onClick = { onTapGate(gateIdx) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DowColonyGateChip(
    gate: DowSnowboundMapAtlas.ColonyGateVision,
    selected: Boolean,
    pulseAlpha: Float,
    strings: DowStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    val borderColor = when {
        selected -> BurnishedGoldBright
        gate.isOverrunRisk -> p.BiohazardCrimson.copy(alpha = pulseAlpha)
        gate.severity == DowSnowboundMapAtlas.ThreatSeverity.PRESSURED -> p.NoiseAmber
        gate.barricades > 0 -> p.BarricadeTimber
        else -> p.FrostTableBorder
    }
    val bgColor = when {
        gate.isOverrunRisk -> p.BiohazardDark.copy(alpha = 0.85f)
        selected -> BurnishedGold.copy(alpha = 0.24f)
        else -> p.FrostTableSlate.copy(alpha = 0.92f)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag("dow_map_colony_gate_${gate.gateIndex}")
            .semantics {
                contentDescription = "${strings.doorLabel(gate.gateIndex)}: ${gate.zombies} ${strings.zombies}, ${gate.barricades} ${strings.barricade}"
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp),
            shape = RoundedCornerShape(7.dp),
            color = bgColor,
            border = BorderStroke(if (selected || gate.isOverrunRisk) 1.4.dp else 0.9.dp, borderColor),
        ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = strings.doorCode(gate.gateIndex),
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                color = if (gate.isOverrunRisk) IvoryCardSurface else p.GlacierIce,
            )
            // 3 physical slots: zombies (crimson circles), barricades (timber bars), open (slate outline)
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val zShown = gate.zombies.coerceAtMost(DowSnowboundMapAtlas.COLONY_GATE_CAPACITY)
                val bShown = gate.barricades.coerceAtMost((DowSnowboundMapAtlas.COLONY_GATE_CAPACITY - zShown).coerceAtLeast(0))
                val openShown = (DowSnowboundMapAtlas.COLONY_GATE_CAPACITY - zShown - bShown).coerceAtLeast(0)
                repeat(zShown) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(p.BiohazardCrimson)
                            .border(0.6.dp, IvoryCardSurface.copy(alpha = 0.65f), CircleShape),
                    )
                }
                repeat(bShown) {
                    Box(
                        modifier = Modifier
                            .width(7.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(p.BarricadeTimber)
                            .border(0.6.dp, BurnishedGoldBright.copy(alpha = 0.7f), RoundedCornerShape(2.dp)),
                    )
                }
                repeat(openShown) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .border(0.8.dp, p.FrostTableBorder, CircleShape),
                    )
                    }
                }
            }
        }
    }
}

/**
 * Interactive Outer Landmark Node positioned over a snowy clearing on the illustrated town map.
 * Displays artwork header, deck count, zombie/barricade threat slots, noise pips, special threats,
 * move safety beacon, and docked player survivor standees with live wound/frostbite/despair pips.
 */
@Composable
fun DowMapLandmarkNode(
    def: DowLocationDef,
    state: DowGameState,
    locationVision: DowSnowboundMapAtlas.LocationVision,
    selectedSurvivorId: String?,
    isFocused: Boolean,
    isBotTarget: Boolean,
    animationsEnabled: Boolean,
    strings: DowStrings,
    onTapLocation: () -> Unit,
    onSelectSurvivor: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    val occupants = state.survivorsAt(def.id)
    val title = if (strings.isPersian) def.nameFa else def.nameEn
    val isOverrun = locationVision.severity == DowSnowboundMapAtlas.ThreatSeverity.OVERRUN_RISK
    val isPressured = locationVision.severity == DowSnowboundMapAtlas.ThreatSeverity.PRESSURED

    val pulseTransition = rememberInfiniteTransition(label = "dow_node_pulse_${def.id}")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(680, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dow_node_pulse_alpha_${def.id}",
    )
    val effectivePulse = if (animationsEnabled) pulseAlpha else 1f

    val borderColor = when {
        isBotTarget -> BurnishedGoldBright.copy(alpha = effectivePulse)
        isFocused -> BurnishedGoldBright
        isOverrun -> p.BiohazardCrimson.copy(alpha = effectivePulse)
        locationVision.hasSelectedSurvivor -> BurnishedGold
        locationVision.isLegalMoveTarget && (locationVision.hasFuelSafeMove || locationVision.hasSafeAbilityMove) -> p.MoraleSafeJade
        locationVision.isLegalMoveTarget -> p.GlacierIce
        isPressured -> p.NoiseAmber
        else -> p.FrostTableBorder
    }

    Surface(
        modifier = modifier
            .shadow(if (isFocused || isBotTarget || isOverrun) 11.dp else 5.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onTapLocation)
            .testTag("dow_map_node_${def.id}"),
        shape = RoundedCornerShape(14.dp),
        color = p.FrostTableNight.copy(alpha = 0.92f),
        border = BorderStroke(
            width = if (isFocused || isBotTarget || isOverrun || locationVision.hasSelectedSurvivor) 2.dp else 1.2.dp,
            color = borderColor,
        ),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Illustrated Site Header Banner with localized title + Deck counter
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
            ) {
                AsyncDrawableImage(
                    resId = dowLocationArtworkRes(def.id),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    targetWidthDp = 180.dp,
                    targetHeightDp = 64.dp,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to p.FrostTableNight.copy(alpha = 0.28f),
                                1f to p.FrostTableNight.copy(alpha = 0.90f),
                            ),
                        ),
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = p.SnowdriftPaper,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (def.searchable) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = p.FrostTableNight.copy(alpha = 0.85f),
                            border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.6f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = strings.searchDeck,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(9.dp),
                                )
                                Text(
                                    text = strings.digit(locationVision.deckCount),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = p.SnowdriftPaper,
                                )
                            }
                        }
                    }
                }
            }

            // Body: Threat Slots + Noise + Special Badges + Survivor Standees
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Zombie Pressure, Barricades, Noise & Overrun/Move Indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Zombie + Barricade sockets
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val cap = locationVision.zombieCapacity.coerceAtLeast(0)
                        val zShown = locationVision.zombies.coerceAtMost(cap)
                        val bShown = locationVision.barricades.coerceAtMost((cap - zShown).coerceAtLeast(0))
                        val openShown = (cap - zShown - bShown).coerceAtLeast(0)
                        repeat(zShown) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(p.BiohazardCrimson)
                                    .border(0.8.dp, IvoryCardSurface.copy(alpha = 0.7f), CircleShape),
                            )
                        }
                        repeat(bShown) {
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(p.BarricadeTimber)
                                    .border(0.8.dp, BurnishedGoldBright.copy(alpha = 0.75f), RoundedCornerShape(2.dp)),
                            )
                        }
                        repeat(openShown) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, p.FrostTableBorder, CircleShape),
                            )
                        }
                        if (locationVision.specialZombies > 0) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = p.ExilePurple,
                            ) {
                                Text(
                                    text = "X${strings.digit(locationVision.specialZombies)}",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = IvoryCardSurface,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp),
                                )
                            }
                        }
                        if (locationVision.bandits > 0) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = p.StarvationRust,
                            ) {
                                Text(
                                    text = "B${strings.digit(locationVision.bandits)}",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = IvoryCardSurface,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp),
                                )
                            }
                        }
                    }

                    // Right status badge: Noise pips + Overrun or Move hint
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (locationVision.noise > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = p.NoiseAmber.copy(alpha = 0.22f),
                                border = BorderStroke(0.8.dp, p.NoiseAmber),
                            ) {
                                Text(
                                    text = "♪${strings.digit(locationVision.noise)}",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = p.NoiseAmber,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp),
                                )
                            }
                        }
                        if (isOverrun) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = p.BiohazardCrimson,
                            ) {
                                Text(
                                    text = "!",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = IvoryCardSurface,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp),
                                )
                            }
                        } else if (locationVision.isLegalMoveTarget) {
                            DowMapMoveBadge(
                                isSafe = locationVision.hasFuelSafeMove || locationVision.hasSafeAbilityMove,
                                strings = strings,
                            )
                        }
                    }
                }

                // Survivor Standee Tokens Row
                DowMapSurvivorStrip(
                    state = state,
                    occupants = occupants,
                    selectedSurvivorId = selectedSurvivorId,
                    maxVisible = 4,
                    strings = strings,
                    onSelectSurvivor = onSelectSurvivor,
                )
            }
        }
    }
}

@Composable
private fun DowMapMoveBadge(
    isSafe: Boolean,
    strings: DowStrings,
) {
    val p = DeadOfWinterPalette
    val tint = if (isSafe) p.MoraleSafeJade else p.GlacierIce
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.24f),
        border = BorderStroke(0.9.dp, tint),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = if (isSafe) Icons.Default.LocalGasStation else Icons.AutoMirrored.Filled.DirectionsWalk,
                contentDescription = strings.move,
                tint = tint,
                modifier = Modifier.size(9.dp),
            )
            Text(
                text = if (isSafe) strings.t("SAFE", "امن") else strings.t("GO", "برو"),
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Black,
                color = p.SnowdriftPaper,
            )
        }
    }
}

@Composable
private fun DowMapMicroStat(
    icon: ImageVector,
    text: String,
    tint: Color,
    highlighted: Boolean = false,
) {
    val p = DeadOfWinterPalette
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (highlighted) tint.copy(alpha = 0.28f) else p.FrostTableSlate.copy(alpha = 0.85f),
        border = BorderStroke(0.8.dp, tint.copy(alpha = if (highlighted) 0.95f else 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(10.dp),
            )
            Text(
                text = text,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = p.SnowdriftPaper,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun DowMapSurvivorStrip(
    state: DowGameState,
    occupants: List<Pair<DowPlayerState, DowSurvivorState>>,
    selectedSurvivorId: String?,
    maxVisible: Int,
    strings: DowStrings,
    onSelectSurvivor: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    if (occupants.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(30.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = strings.t("Unoccupied", "خالی"),
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                color = p.GlacierIce.copy(alpha = 0.45f),
            )
        }
        return
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val visible = occupants.take(maxVisible)
        val overflow = (occupants.size - visible.size).coerceAtLeast(0)
        visible.forEach { (owner, surv) ->
            val def = state.survivorCard(surv.cardId)
            val name = def?.let { if (strings.isPersian) it.nameFa else it.name } ?: surv.cardId
            val isSelected = surv.instanceId == selectedSurvivorId
            val isActiveOwners = state.activePlayer()?.id == owner.id
            DowMapSurvivorChip(
                survivor = surv,
                displayName = name,
                playerColorIndex = owner.colorIndex,
                selected = isSelected,
                activeTurnOwner = isActiveOwners,
                onClick = { onSelectSurvivor(surv.instanceId) },
            )
        }
        if (overflow > 0) {
            Surface(
                shape = CircleShape,
                color = p.FrostTableSlate,
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                modifier = Modifier.size(24.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "+${strings.digit(overflow)}",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        color = BurnishedGoldBright,
                    )
                }
            }
        }
    }
}

@Composable
fun DowMapSurvivorChip(
    survivor: DowSurvivorState,
    displayName: String,
    playerColorIndex: Int,
    selected: Boolean,
    activeTurnOwner: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    val ringColor = when {
        selected -> BurnishedGoldBright
        activeTurnOwner -> p.GlacierIce
        else -> DeadOfWinterPalette.standeeColor(playerColorIndex)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) BurnishedGold.copy(alpha = 0.25f) else Color.Transparent,
            )
            .border(
                width = if (selected) 1.5.dp else 0.dp,
                color = if (selected) ringColor else Color.Transparent,
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 1.dp)
            .testTag("dow_map_survivor_${survivor.instanceId}")
            .semantics {
                contentDescription = "$displayName (${survivor.wounds}W ${survivor.frostbite}F)"
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                DowSurvivorPortraitDisc(
                    cardId = survivor.cardId,
                    displayName = displayName,
                    playerColorIndex = playerColorIndex,
                    size = 24.dp,
                    selected = selected,
                )
                if (survivor.isLeader) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(9.dp),
                    )
                } else if (survivor.isResting) {
                    Icon(
                        imageVector = Icons.Default.NightsStay,
                        contentDescription = null,
                        tint = p.GlacierIce,
                        modifier = Modifier.size(9.dp),
                    )
                }
            }
            // Micro health indicator bar: Red = Wound, Cyan = Frostbite, Violet = Despair
            val totalDmg = survivor.totalWounds()
            if (totalDmg > 0) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(survivor.wounds.coerceAtMost(3)) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(p.BiohazardCrimson),
                        )
                    }
                    repeat(survivor.frostbite.coerceAtMost(3)) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(p.FrostbiteCyan),
                        )
                    }
                    repeat(survivor.despair.coerceAtMost(3)) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(p.DespairViolet),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Floating contextual Quick-Action Bar anchored at the bottom-center of the snowbound town map
 * when the user taps any landmark or Colony gate. Enables 1-tap Move, Safe Fuel Move, Search,
 * Attack, Barricade, Clean Waste, Contain Raxxon, or full Location Inspector without leaving the map.
 */
@Composable
fun DowMapQuickActionBar(
    locationId: String,
    focusedGateIndex: Int?,
    state: DowGameState,
    vision: DowSnowboundMapAtlas.MapVisionSnapshot,
    viewer: DowPlayerState?,
    selectedSurvivor: DowSurvivorState?,
    selectedDieValue: Int?,
    isMyTurn: Boolean,
    strings: DowStrings,
    onMoveHere: (String, String?) -> Unit,
    onSearchHere: () -> Unit,
    onAttackZombie: () -> Unit,
    onBarricade: (Int) -> Unit,
    onCleanWaste: () -> Unit,
    onContainRaxxon: () -> Unit,
    onInspectLocation: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    val locVision = vision.locationVisions[locationId] ?: return
    val locName = DowBoard.nameFor(locationId, strings.isPersian)
    val isColony = locationId == DowBoard.COLONY_ID
    val gateSuffix = if (isColony && focusedGateIndex != null) " · ${strings.doorLabel(focusedGateIndex)}" else ""
    val hasSelectedHere = locVision.hasSelectedSurvivor
    val survDef = selectedSurvivor?.let { state.survivorCard(it.cardId) }

    val canAttackHere = isMyTurn && hasSelectedHere && selectedDieValue != null &&
        survDef != null && selectedDieValue >= survDef.attack &&
        (locVision.zombies > 0 || locVision.specialZombies > 0)
    val canSearchHere = isMyTurn && hasSelectedHere && !isColony &&
        DowBoard.locationById(locationId)?.searchable == true &&
        locVision.deckCount > 0 && selectedDieValue != null &&
        survDef != null && selectedDieValue >= survDef.search
    val canBarricadeHere = isMyTurn && hasSelectedHere && selectedDieValue != null &&
        (isColony || locVision.zombies + locVision.barricades < locVision.zombieCapacity)
    val canCleanWasteHere = isMyTurn && hasSelectedHere && isColony &&
        selectedDieValue != null && state.colony.waste.isNotEmpty()
    val canContainRaxxon = isMyTurn && hasSelectedHere && locationId == DowBoard.RAXXON &&
        state.settings.hasModule(DowModule.RAXXON) && selectedDieValue != null &&
        state.raxxon?.currentExperimentId != null

    Surface(
        modifier = modifier
            .widthIn(max = 560.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp))
            .testTag("dow_map_quick_action_bar"),
        shape = RoundedCornerShape(16.dp),
        color = p.FrostTableNight.copy(alpha = 0.96f),
        border = BorderStroke(1.4.dp, BurnishedGold.copy(alpha = 0.85f)),
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(
                modifier = Modifier.widthIn(min = 84.dp, max = 148.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = "$locName$gateSuffix",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = p.SnowdriftPaper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isColony) {
                        "${strings.digit(locVision.zombies)}Z · ${strings.digit(locVision.barricades)}B · ${strings.digit(locVision.occupantCount)} ${strings.survivors}"
                    } else {
                        "${strings.digit(locVision.zombies)}/${strings.digit(locVision.zombieCapacity)}Z · ${strings.digit(locVision.barricades)}B · ${strings.digit(locVision.deckCount)} ${strings.deck}"
                    },
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.GlacierIce,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            OutlinedButton(
                onClick = { onInspectLocation(locationId) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .testTag("dow_map_quick_inspect_btn"),
            ) {
                Icon(Icons.Default.Visibility, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.t("Inspect", "جزئیات"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.SnowdriftPaper)
            }

            if (locVision.isLegalMoveTarget) {
                Button(
                    onClick = { onMoveHere(locationId, null) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.GlacierIceDeep),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("dow_map_quick_move_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.move, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                val fuelId = vision.viewerFuelItemId
                if (fuelId != null) {
                    Button(
                        onClick = { onMoveHere(locationId, fuelId) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("dow_map_quick_fuel_move_btn"),
                    ) {
                        Icon(Icons.Default.LocalGasStation, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.t("Fuel Safe", "سفر امن"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (canAttackHere) {
                Button(
                    onClick = onAttackZombie,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.BiohazardCrimson),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("dow_map_quick_attack_btn"),
                ) {
                    Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.attack, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (canSearchHere) {
                Button(
                    onClick = onSearchHere,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("dow_map_quick_search_btn"),
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = p.WeatheredInk, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.search, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.WeatheredInk)
                }
            }

            if (canBarricadeHere) {
                Button(
                    onClick = { onBarricade(if (isColony) (focusedGateIndex ?: 0) else -1) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.BarricadeTimber),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("dow_map_quick_barricade_btn"),
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.barricade, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (canCleanWasteHere) {
                Button(
                    onClick = onCleanWaste,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.WasteMoss),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("dow_map_quick_waste_btn"),
                ) {
                    Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.cleanWaste, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (canContainRaxxon) {
                Button(
                    onClick = onContainRaxxon,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.ExilePurple),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("dow_map_quick_raxxon_btn"),
                ) {
                    Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.containRaxxon, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dow_map_quick_close_btn"),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = strings.close,
                    tint = p.GlacierIce,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * Compact tactical map vision legend toggled from the bottom-left map controls pill.
 */
@Composable
fun DowMapLegendCard(
    strings: DowStrings,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    Surface(
        modifier = modifier
            .widthIn(max = 264.dp)
            .shadow(10.dp, RoundedCornerShape(14.dp))
            .testTag("dow_map_legend_card"),
        shape = RoundedCornerShape(14.dp),
        color = p.FrostTableNight.copy(alpha = 0.95f),
        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.75f)),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = strings.t("Map Vision Key", "راهنمای نقشه"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = BurnishedGoldBright,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = strings.close, tint = p.GlacierIce, modifier = Modifier.size(14.dp))
                }
            }
            DowLegendRow(p.BiohazardCrimson, strings.t("Red pip / pulse: Zombie & Overrun alert", "دایره قرمز: زامبی و خطر هجوم"))
            DowLegendRow(p.BarricadeTimber, strings.t("Timber bar: Barricade fortification", "تیر چوبی: سنگر دفاعی"))
            DowLegendRow(p.NoiseAmber, strings.t("Amber ♪: Noise attracting zombies", "کهربایی ♪: سر و صدای جذب زامبی"))
            DowLegendRow(p.GlacierIce, strings.t("Cyan route: Move (Exposure Die roll)", "مسیر آبی: حرکت با تاس خطر"))
            DowLegendRow(p.MoraleSafeJade, strings.t("Green route: Safe Move (Fuel / Ability)", "مسیر سبز: حرکت امن (سوخت/توانایی)"))
            DowLegendRow(p.FrostbiteCyan, strings.t("Portrait dots: Wound / Frostbite / Despair", "نقطه‌های پرتره: زخم / سرمازدگی / ناامیدی"))
        }
    }
}

@Composable
private fun DowLegendRow(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            fontSize = 9.5.sp,
            color = DeadOfWinterPalette.SnowdriftPaper,
            maxLines = 2,
        )
    }
}
