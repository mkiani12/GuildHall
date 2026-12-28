package com.example.games.deadofwinter.ui.components

import com.example.core.theme.DeadOfWinterArtPalette

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLocationDef
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Exact hit-testing registry for the tiny controls inside a map location medallion.
 * Compose expands every pointerInput/clickable node to the 48dp minimum touch target, so token
 * and gate nodes end up with large invisible hit boxes that steal taps meant for the parent
 * location or for the neighboring gate. Instead, tiny map controls register their live layout
 * coordinates here, while the large parent node owns one pointerInput and dispatches taps by
 * exact visual bounds. Coordinates are resolved lazily so zoom/pan transforms stay accurate.
 */
private class MapTapZoneRegistry {
    private data class Zone(val coords: LayoutCoordinates, val action: () -> Unit)
    private val zones = linkedMapOf<String, Zone>()

    fun report(key: String, coords: LayoutCoordinates, action: () -> Unit) {
        zones[key] = Zone(coords, action)
    }

    fun remove(key: String) {
        zones.remove(key)
    }

    fun hit(rootPoint: Offset): (() -> Unit)? {
        for ((_, zone) in zones.entries.toList().asReversed()) {
            val coords = zone.coords
            if (coords.isAttached && coords.boundsInRoot().contains(rootPoint)) return zone.action
        }
        return null
    }
}

@Composable
private fun mapTapZone(
    registry: MapTapZoneRegistry,
    zoneKey: String,
    action: () -> Unit,
): Modifier {
    val latestAction by rememberUpdatedState(action)
    DisposableEffect(registry, zoneKey) {
        onDispose { registry.remove(zoneKey) }
    }
    return Modifier
        .onGloballyPositioned { coords ->
            registry.report(zoneKey, coords) { latestAction() }
        }
        .semantics(mergeDescendants = true) {
            onClick(label = null) {
                latestAction()
                true
            }
        }
}

@Composable
private fun rememberMapTapDispatcher(
    registry: MapTapZoneRegistry,
    onBackgroundTap: () -> Unit,
): Modifier {
    val latestBackground by rememberUpdatedState(onBackgroundTap)
    val parentCoords = remember { mutableStateOf<LayoutCoordinates?>(null) }
    return Modifier
        .onGloballyPositioned { parentCoords.value = it }
        .pointerInput(registry) {
            detectTapGestures { pos ->
                val coords = parentCoords.value
                val rootPoint = if (coords != null && coords.isAttached) coords.localToRoot(pos) else pos
                val zoneAction = registry.hit(rootPoint)
                if (zoneAction != null) zoneAction() else latestBackground()
            }
        }
        .semantics(mergeDescendants = true) {
            onClick(label = null) {
                latestBackground()
                true
            }
        }
}

/**
 * Rotated vertical Colony title that frees header width for the Food, Waste, and blue In-Care
 * counters on small landscape nodes. The layout box is swapped to the rotated dimensions so the
 * label occupies a narrow vertical strip instead of pushing counters off the node.
 */
@Composable
private fun RotatedColonyTitle(
    text: String,
    fontSize: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        fontSize = fontSize,
        lineHeight = fontSize,
        fontWeight = FontWeight.Black,
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .graphicsLayer { rotationZ = -90f }
            .layout { measurable, constraints ->
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = 0,
                        minHeight = 0,
                        maxWidth = Constraints.Infinity,
                        maxHeight = Constraints.Infinity,
                    ),
                )
                layout(placeable.height, placeable.width) {
                    placeable.place(
                        (placeable.height - placeable.width) / 2,
                        (placeable.width - placeable.height) / 2,
                    )
                }
            },
    )
}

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
    onInspectSurvivor: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    val zoneRegistry = remember { MapTapZoneRegistry() }
    val tapDispatcher = rememberMapTapDispatcher(zoneRegistry, onTapColony)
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
        isMoveTarget && colonyVision?.hasFuelSafeMove == true -> p.MoraleSafeJade
        isMoveTarget -> p.GlacierIce
        colonyVision?.hasSelectedSurvivor == true -> BurnishedGold
        else -> BurnishedGold.copy(alpha = 0.72f)
    }

    BoxWithConstraints(modifier = modifier) {
        val colonyScale = minOf(maxWidth.value / 160f, maxHeight.value / 130f).coerceIn(0.55f, 1f)
        val compactColony = colonyScale < 0.8f
        val shape = RoundedCornerShape((8f + 16f * colonyScale).dp)
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .shadow(if (isFocused || hasOverrun) 12.dp else 6.dp, shape)
                .clip(shape)
                .then(tapDispatcher)
                .testTag("dow_map_node_${DowBoard.COLONY_ID}"),
            shape = shape,
            color = p.FrostTableNight.copy(alpha = 0.86f),
            border = BorderStroke(
                width = (if (isFocused || hasOverrun || isMoveTarget) 2.0f else 1.2f).dp,
                color = borderColor,
            ),
        ) {
        val horizontalPad = (6f * colonyScale).coerceAtLeast(2.5f).dp
        val titleFont = (11f * colonyScale).coerceAtLeast(6.8f)
        val titleStrip = (titleFont + 2.5f).dp
        Box(modifier = Modifier.fillMaxSize()) {
        RotatedColonyTitle(
            text = if (compactColony) strings.t("Colony", "کلنی") else strings.colony,
            fontSize = titleFont.sp,
            color = p.SnowdriftPaper,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = (horizontalPad.value * 0.55f).coerceAtLeast(1f).dp),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            BurnishedGold.copy(alpha = 0.12f),
                            p.FrostTableNight.copy(alpha = 0.80f),
                            p.FrostTableNight.copy(alpha = 0.94f),
                        ),
                    ),
                )
                .padding(
                    start = horizontalPad + titleStrip,
                    end = horizontalPad,
                    top = (4f * colonyScale).coerceAtLeast(1.5f).dp,
                    bottom = (4f * colonyScale).coerceAtLeast(1.5f).dp,
                ),
            verticalArrangement = Arrangement.spacedBy((3f * colonyScale).coerceAtLeast(1.2f).dp),
        ) {
            // Header row: Colony title + live vitals.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (hasOverrun && !compactColony) {
                    Surface(shape = RoundedCornerShape(999.dp), color = p.BiohazardCrimson) {
                        Text(
                            text = strings.overrun.uppercase(),
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.Black,
                            color = IvoryCardSurface,
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(
                        (2f * colonyScale).coerceAtLeast(0.5f).dp,
                        Alignment.End,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DowMapMicroStat(
                        icon = Icons.Default.Restaurant,
                        text = "${strings.digit(state.colony.food)}/${strings.digit(foodNeeded)}",
                        tint = if (starvingRisk) p.StarvationRust else p.SymbolFood,
                        highlighted = starvingRisk,
                        scale = colonyScale,
                    )
                    DowMapMicroStat(
                        icon = Icons.Default.DeleteOutline,
                        text = "${strings.digit(state.colony.waste.size)}/10",
                        tint = if (wasteDanger) p.BiohazardCrimson else p.WasteMoss,
                        highlighted = wasteDanger,
                        scale = colonyScale,
                    )
                    DowMapMicroStat(
                        icon = Icons.Default.People,
                        text = strings.digit(state.colony.inCareCount()),
                        tint = p.GlacierIce,
                        scale = colonyScale,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy((5f * colonyScale).coerceAtLeast(2f).dp),
            ) {
                // LEFT SIDE: all six perimeter doors in a 2 x 3 grid.
                Column(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy((3f * colonyScale).coerceAtLeast(1.2f).dp),
                ) {
                    for (row in 0..2) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy((3f * colonyScale).coerceAtLeast(1.2f).dp),
                        ) {
                            for (col in 0..1) {
                                val gateIdx = row * 2 + col
                                val gate = vision.colonyGates.getOrNull(gateIdx) ?: continue
                                DowColonyGateChip(
                                    gate = gate,
                                    selected = focusedLocationId == DowBoard.COLONY_ID && focusedGateIndex == gateIdx,
                                    pulseAlpha = effectivePulse,
                                    sessionSeed = state.sessionId.hashCode(),
                                    strings = strings,
                                    onClick = { onTapGate(gateIdx) },
                                    scale = colonyScale,
                                    zoneRegistry = zoneRegistry,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                        }
                    }
                }

                // RIGHT SIDE: every Colony survivor as a circular token grid.
                Column(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy((2f * colonyScale).coerceAtLeast(0.8f).dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (compactColony) "${strings.digit(occupants.size)}" else "${strings.survivors} ${strings.digit(occupants.size)}",
                            fontSize = (7.5f * colonyScale).coerceAtLeast(5f).sp,
                            fontWeight = FontWeight.Black,
                            color = p.GlacierIce,
                            maxLines = 1,
                        )
                        val completedImpr = state.colony.improvements.count { it.completed }
                        if (completedImpr > 0 || state.colony.starvation > 0) {
                            Text(
                                text = buildString {
                                    if (state.colony.starvation > 0) append("S${strings.digit(state.colony.starvation)} ")
                                    if (completedImpr > 0) append("★${strings.digit(completedImpr)}")
                                }.trim(),
                                fontSize = (7f * colonyScale).coerceAtLeast(4.8f).sp,
                                fontWeight = FontWeight.Black,
                                color = if (state.colony.starvation > 0) p.BiohazardCrimson else BurnishedGoldBright,
                                maxLines = 1,
                            )
                        }
                    }
                    DowMapColonySurvivorGrid(
                        state = state,
                        occupants = occupants,
                        selectedSurvivorId = selectedSurvivorId,
                        strings = strings,
                        onSelectSurvivor = onSelectSurvivor,
                        onInspectSurvivor = onInspectSurvivor,
                        scale = colonyScale,
                        zoneRegistry = zoneRegistry,
                        modifier = Modifier.fillMaxWidth().weight(1f),
                    )
                }
            }
        }
        }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DowMapColonySurvivorGrid(
    state: DowGameState,
    occupants: List<Pair<DowPlayerState, DowSurvivorState>>,
    selectedSurvivorId: String?,
    strings: DowStrings,
    onSelectSurvivor: (String) -> Unit,
    onInspectSurvivor: (String) -> Unit,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
    zoneRegistry: MapTapZoneRegistry? = null,
) {
    val p = DeadOfWinterPalette
    if (occupants.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = if (scale < 0.8f) "—" else strings.t("No survivors at the Colony", "بازمانده‌ای در کلنی نیست"),
                fontSize = (8f * scale).coerceAtLeast(5f).sp,
                color = p.GlacierIce.copy(alpha = 0.55f),
                maxLines = 2,
            )
        }
        return
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy((2f * scale).coerceAtLeast(0.8f).dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy((1f * scale).coerceAtLeast(0.5f).dp, Alignment.CenterVertically),
            maxItemsInEachRow = if (scale < 0.8f) 3 else 4,
        ) {
            occupants.take(8).forEach { (owner, surv) ->
                val def = state.survivorCard(surv.cardId)
                val name = def?.let { if (strings.isPersian) it.nameFa else it.name } ?: surv.cardId
                DowMapSurvivorChip(
                    survivor = surv,
                    displayName = name,
                    playerColorIndex = owner.colorIndex,
                    selected = surv.instanceId == selectedSurvivorId,
                    activeTurnOwner = state.activePlayer()?.id == owner.id,
                    compact = true,
                    scale = (0.88f * scale).coerceAtLeast(0.45f),
                    zoneRegistry = zoneRegistry,
                    onClick = {
                        onSelectSurvivor(surv.instanceId)
                        onInspectSurvivor(surv.instanceId)
                    },
                )
            }
            if (occupants.size > 8) {
                Surface(
                    shape = CircleShape,
                    color = p.FrostTableSlate,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                    modifier = Modifier.size((16f * scale).coerceAtLeast(8f).dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "+${strings.digit(occupants.size - 8)}",
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Black,
                            color = BurnishedGoldBright,
                        )
                    }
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
    sessionSeed: Int,
    strings: DowStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
    zoneRegistry: MapTapZoneRegistry? = null,
) {
    val p = DeadOfWinterPalette
    val gateTapModifier = if (zoneRegistry != null) {
        mapTapZone(zoneRegistry, "gate_${gate.gateIndex}", onClick)
    } else Modifier
    val borderColor = when {
        selected -> BurnishedGoldBright
        gate.isOverrunRisk -> p.BiohazardCrimson.copy(alpha = pulseAlpha)
        gate.severity == DowSnowboundMapAtlas.ThreatSeverity.PRESSURED -> p.NoiseAmber
        gate.barricades > 0 -> p.BarricadeTimber
        else -> BurnishedGold.copy(alpha = 0.78f)
    }
    // A fortified wooden perimeter door: arched top, plank face, iron straps and three round
    // zombie/barricade/open sockets fully contained inside the frame.
    val doorShape = RoundedCornerShape(
        topStart = (10f * scale).coerceAtLeast(3f).dp,
        topEnd = (10f * scale).coerceAtLeast(3f).dp,
        bottomStart = (2.5f * scale).coerceAtLeast(0.8f).dp,
        bottomEnd = (2.5f * scale).coerceAtLeast(0.8f).dp,
    )

    Surface(
        modifier = modifier
            .clip(doorShape)
            .then(gateTapModifier)
            .testTag("dow_map_colony_gate_${gate.gateIndex}")
            .semantics {
                contentDescription = "${strings.doorLabel(gate.gateIndex)}: ${gate.zombies} ${strings.zombies}, ${gate.barricades} ${strings.barricade}"
            },
        shape = doorShape,
        color = p.FrostTableSlate,
        border = BorderStroke(if (selected || gate.isOverrunRisk) (1.5f * scale).coerceAtLeast(0.7f).dp else (1f * scale).coerceAtLeast(0.5f).dp, borderColor),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (gate.isOverrunRisk) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(DeadOfWinterArtPalette.C_FF5D1B22, DeadOfWinterArtPalette.C_FF2D1116),
                        ),
                    )
                } else {
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(DeadOfWinterArtPalette.C_FF6C4A2A, DeadOfWinterArtPalette.C_FF4A3220, DeadOfWinterArtPalette.C_FF2F2116),
                        ),
                    )
                    // Vertical plank seams.
                    val seam = p.FrostTableNight.copy(alpha = 0.42f)
                    for (i in 1..2) {
                        val x = w * i / 3f
                        drawLine(
                            color = seam,
                            start = androidx.compose.ui.geometry.Offset(x, h * 0.18f),
                            end = androidx.compose.ui.geometry.Offset(x, h),
                            strokeWidth = maxOf(1f, w * 0.014f),
                        )
                    }
                    // Iron strap across the door face.
                    val strapY = h * 0.56f
                    drawLine(
                        color = DeadOfWinterArtPalette.C_FF23262C.copy(alpha = 0.62f),
                        start = androidx.compose.ui.geometry.Offset(w * 0.08f, strapY),
                        end = androidx.compose.ui.geometry.Offset(w * 0.92f, strapY),
                        strokeWidth = maxOf(1.2f, h * 0.075f),
                    )
                    // Arch highlight following the rounded top.
                    drawArc(
                        color = BurnishedGold.copy(alpha = if (selected) 0.78f else 0.34f),
                        startAngle = 190f,
                        sweepAngle = 160f,
                        useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(w * 0.07f, h * 0.06f),
                        size = androidx.compose.ui.geometry.Size(w * 0.86f, h * 0.86f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = maxOf(1f, w * 0.022f)),
                    )
                }
                if (selected) {
                    drawRect(color = BurnishedGold.copy(alpha = 0.18f))
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = (2f * scale).coerceAtLeast(0.4f).dp, vertical = (1.5f * scale).coerceAtLeast(0.3f).dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = strings.doorCode(gate.gateIndex),
                    fontSize = (6.5f * scale).coerceAtLeast(4.2f).sp,
                    lineHeight = (7f * scale).coerceAtLeast(4.4f).sp,
                    fontWeight = FontWeight.Black,
                    color = if (gate.isOverrunRisk) IvoryCardSurface else BurnishedGoldBright,
                    maxLines = 1,
                    softWrap = false,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy((0.5f * scale).coerceAtLeast(0.2f).dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val zShown = gate.zombies.coerceAtMost(DowSnowboundMapAtlas.COLONY_GATE_CAPACITY)
                    val bShown = gate.barricades.coerceAtMost((DowSnowboundMapAtlas.COLONY_GATE_CAPACITY - zShown).coerceAtLeast(0))
                    val openShown = (DowSnowboundMapAtlas.COLONY_GATE_CAPACITY - zShown - bShown).coerceAtLeast(0)
                    repeat(zShown) { slot ->
                        DowZombieTokenArt(
                            variant = zombieArtVariantFor(
                                sessionSeed = sessionSeed,
                                locationId = "colony_gate_${gate.gateIndex}",
                                slotIndex = slot,
                            ),
                            size = (7.5f * scale).coerceAtLeast(3.5f).dp,
                        )
                    }
                    repeat(bShown) {
                        DowBarricadeTokenArt(size = (7.5f * scale).coerceAtLeast(3.5f).dp)
                    }
                    repeat(openShown) {
                        Box(
                            modifier = Modifier
                                .size((6f * scale).coerceAtLeast(3f).dp)
                                .clip(CircleShape)
                                .background(p.FrostTableNight.copy(alpha = 0.45f))
                                .border(0.6.dp, p.FrostTableBorder, CircleShape),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive Outer Landmark Medallion positioned over a snowy clearing on the illustrated town map.
 * The circular glass medallion lets the winter clearing show through, shows the complete localized
 * name (wrapping up to two lines instead of truncating), renders readable zombie/barricade tokens,
 * a physical depth-stacked search deck, status pills, and docked player survivor standees.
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
    onInspectSurvivor: (String) -> Unit = {},
    onInspectLocation: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    val zoneRegistry = remember { MapTapZoneRegistry() }
    val tapDispatcher = rememberMapTapDispatcher(zoneRegistry, onTapLocation)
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
        else -> BurnishedGold.copy(alpha = 0.72f)
    }

    val density = LocalDensity.current
    var titleLineCount by remember(title) { mutableIntStateOf(1) }

    BoxWithConstraints(
        modifier = modifier
            .then(tapDispatcher)
            .testTag("dow_map_node_${def.id}"),
    ) {
        val scale = (maxWidth.value / 100f).coerceIn(0.45f, 1.25f)
        val rowLift = (6f * scale).coerceIn(2.5f, 6f).dp
        val titleScale = scale.coerceIn(0.60f, 1.12f)
        val titleFontSize = (9.5f * titleScale).coerceAtLeast(5.8f).sp
        val titleLineHeight = (10f * titleScale).coerceAtLeast(6.1f).sp
        val plaqueHeight = with(density) {
            (10f * titleScale * titleLineCount).sp.toDp()
        } + if (scale < 0.7f) 3.dp else 4.dp

        // Circular frosted-ink medallion: clipped so the illustrated snow clearing frames it.
        Box(
            modifier = Modifier
                .matchParentSize()
                .shadow(if (isFocused || isBotTarget || isOverrun) 11.dp else 5.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to p.FrostTableNight.copy(alpha = 0.76f),
                            0.64f to p.FrostTableSlate.copy(alpha = 0.70f),
                            0.86f to p.FrostTableNight.copy(alpha = 0.86f),
                            1.0f to p.FrostTableNight.copy(alpha = 0.95f),
                        ),
                    ),
                )
                .border(
                    width = if (isFocused || isBotTarget || isOverrun || locationVision.hasSelectedSurvivor) 2.2.dp else 1.3.dp,
                    color = borderColor,
                    shape = CircleShape,
                ),
        )
        // Inner brass hairline keeps the clearing art visible in the outer ring and frames the site.
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(3.dp)
                .border(0.8.dp, BurnishedGold.copy(alpha = 0.38f), CircleShape),
        )

        val contentHorizontalPad = when {
            scale < 0.7f -> 3.dp
            scale < 0.9f -> 5.dp
            else -> 6.dp
        }
        val badges = buildList {
            if (isOverrun) {
                add(Triple(Icons.Default.Warning, "!", p.BiohazardCrimson) to "overrun")
            }
            if (locationVision.bandits > 0) {
                add(Triple(Icons.Default.Gavel, strings.digit(locationVision.bandits), p.StarvationRust) to "bandits")
            }
            if (locationVision.specialZombies > 0) {
                add(Triple(Icons.Default.Science, strings.digit(locationVision.specialZombies), p.ExilePurple) to "special")
            }
            if (locationVision.noise > 0) {
                add(Triple(Icons.AutoMirrored.Filled.VolumeUp, strings.digit(locationVision.noise), p.NoiseAmber) to "noise")
            }
        }
        val shownBadges = badges.take(2)
        val showUtilityRow = shownBadges.isNotEmpty() || def.searchable

        Column(
            modifier = Modifier
                .matchParentSize()
                .clip(CircleShape)
                .padding(
                    start = contentHorizontalPad,
                    end = contentHorizontalPad,
                    top = plaqueHeight + if (scale < 0.7f) 1.dp else 2.dp,
                    bottom = when {
                        scale < 0.7f -> 3.dp
                        scale < 0.9f -> 5.dp
                        else -> 8.dp
                    },
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
        ) {
            // Fixed utility strip: status badges always top-left; search deck always top-right.
            if (showUtilityRow) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((24f * scale).dp),
                ) {
                    if (shownBadges.isNotEmpty()) {
                        Row(
                            modifier = Modifier.align(Alignment.CenterStart),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            shownBadges.forEach { (badge, kind) ->
                                val (icon, text, tint) = badge
                                DowMapStatusBadge(
                                    icon = icon,
                                    text = text,
                                    tint = tint,
                                    solid = kind != "noise",
                                    modifier = Modifier.testTag("dow_map_status_${kind}_${def.id}"),
                                )
                            }
                        }
                    }
                    if (def.searchable) {
                        DowMapDeckStack(
                            count = locationVision.deckCount,
                            strings = strings,
                            scale = scale,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .testTag("dow_map_deck_${def.id}"),
                        )
                    }
                }
            }

            if (showUtilityRow) {
                Spacer(Modifier.weight(1f))
            } else {
                Spacer(Modifier.height(2.dp))
            }

            // Circular zombie / barricade / open-socket placeholders, tappable for the inspector.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = -rowLift),
                contentAlignment = Alignment.Center,
            ) {
                DowMapThreatSockets(
                    zombies = locationVision.zombies,
                    capacity = locationVision.zombieCapacity,
                    barricades = locationVision.barricades,
                    zombieVariants = List(locationVision.zombies) { slot ->
                        zombieArtVariantFor(
                            sessionSeed = state.sessionId.hashCode(),
                            locationId = def.id,
                            slotIndex = slot,
                        )
                    },
                    strings = strings,
                    scale = scale,
                    locationTag = def.id,
                    onClick = onInspectLocation,
                    zoneRegistry = zoneRegistry,
                )
            }

            Spacer(Modifier.height((3f * scale).dp))

            // Circular survivor tokens, tappable to open that survivor's live status & gear.
            DowMapSurvivorStrip(
                state = state,
                occupants = occupants,
                selectedSurvivorId = selectedSurvivorId,
                maxVisible = 4,
                compact = true,
                scale = scale,
                strings = strings,
                onSelectSurvivor = onSelectSurvivor,
                onInspectSurvivor = onInspectSurvivor,
                capacity = locationVision.survivorCapacity,
                locationTag = def.id,
                zoneRegistry = zoneRegistry,
                modifier = Modifier.offset(y = -rowLift),
            )
        }

        // Unclipped brass nameplate: guarantees the full site name stays legible (no ellipsis).
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            shape = RoundedCornerShape(6.dp),
            color = p.FrostTableNight.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.80f)),
            shadowElevation = 2.dp,
        ) {
            Text(
                text = title,
                fontSize = titleFontSize,
                lineHeight = titleLineHeight,
                fontWeight = FontWeight.Black,
                color = p.SnowdriftPaper,
                textAlign = TextAlign.Center,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Clip,
                onTextLayout = { result ->
                    titleLineCount = result.lineCount.coerceIn(1, 2)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (scale < 0.7f) 2.dp else 4.dp,
                        vertical = if (scale < 0.7f) 1.dp else 2.dp,
                    )
                    .testTag("dow_map_node_title_${def.id}"),
            )
        }
    }
}

@Composable
private fun DowMapStatusBadge(
    icon: ImageVector,
    text: String,
    tint: Color,
    solid: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.defaultMinSize(minWidth = 20.dp, minHeight = 16.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (solid) tint.copy(alpha = 0.92f) else tint.copy(alpha = 0.24f),
        border = BorderStroke(1.dp, tint),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (solid) IvoryCardSurface else tint,
                modifier = Modifier.size(9.dp),
            )
            Spacer(Modifier.width(1.5.dp))
            Text(
                text = text,
                fontSize = 7.5.sp,
                lineHeight = 8.5.sp,
                fontWeight = FontWeight.Black,
                color = if (solid) IvoryCardSurface else tint,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun DowMapThreatSockets(
    zombies: Int,
    capacity: Int,
    barricades: Int,
    zombieVariants: List<DowZombieArtVariant>,
    strings: DowStrings,
    scale: Float = 1f,
    locationTag: String = "",
    onClick: (() -> Unit)? = null,
    zoneRegistry: MapTapZoneRegistry? = null,
) {
    val p = DeadOfWinterPalette
    val cap = capacity.coerceIn(0, 5)
    val zShown = zombies.coerceAtMost(cap)
    val bShown = barricades.coerceAtMost((cap - zShown).coerceAtLeast(0))
    val openShown = (cap - zShown - bShown).coerceAtLeast(0)
    val tokenDp = (18f * scale).coerceAtLeast(if (scale < 0.7f) 7f else 12f).dp
    val socketDp = (15f * scale).coerceAtLeast(if (scale < 0.7f) 6f else 10f).dp
    val gapDp = (2.5f * scale).coerceAtLeast(if (scale < 0.7f) 1f else 2f).dp
    Row(
        horizontalArrangement = Arrangement.spacedBy(gapDp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics {
            contentDescription = "$zombies ${strings.zombies}, $barricades ${strings.barricade}"
        },
    ) {
        repeat(zShown) { slot ->
            val zombieTap = if (onClick != null && zoneRegistry != null) {
                mapTapZone(zoneRegistry, "zombie_${locationTag}_$slot", onClick)
            } else Modifier
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .then(zombieTap)
                    .testTag("dow_map_zombie_${locationTag}_$slot"),
            ) {
                DowZombieTokenArt(
                    variant = zombieVariants.getOrElse(slot) {
                        zombieArtVariantFor(sessionSeed = 0, locationId = locationTag, slotIndex = slot)
                    },
                    size = tokenDp,
                )
            }
        }
        repeat(bShown) { slot ->
            val barricadeTap = if (onClick != null && zoneRegistry != null) {
                mapTapZone(zoneRegistry, "barricade_${locationTag}_$slot", onClick)
            } else Modifier
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .then(barricadeTap)
                    .testTag("dow_map_barricade_${locationTag}_$slot"),
            ) {
                DowBarricadeTokenArt(size = tokenDp)
            }
        }
        repeat(openShown) { slot ->
            // Hazard-marked circular empty zombie socket placeholder.
            Box(
                modifier = Modifier
                    .size(socketDp)
                    .clip(CircleShape)
                    .background(p.BiohazardDark.copy(alpha = 0.55f))
                    .border(1.2.dp, p.BiohazardCrimson.copy(alpha = 0.55f), CircleShape)
                    .testTag("dow_map_socket_${locationTag}_$slot"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = strings.t("Empty zombie space", "جای خالی زامبی"),
                    tint = p.BiohazardCrimson.copy(alpha = 0.78f),
                    modifier = Modifier.size((socketDp.value * 0.62f).dp),
                )
            }
        }
    }
}

/**
 * Physical search deck stack: the visual card depth scales with the number of cards remaining,
 * so a full site reads as a thick deck and a nearly searched site as a thin one.
 */
@Composable
private fun DowMapDeckStack(
    count: Int,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
) {
    val p = DeadOfWinterPalette
    val layers = if (count <= 0) 0 else ((count + 1) / 2).coerceIn(1, 6)
    val label = strings.t("Search deck, ${strings.digit(count)} cards", "دسته جست‌وجو، ${strings.digit(count)} کارت")
    val cardW = (14f * scale).dp
    val cardH = (19f * scale).dp
    val step = 0.95f * scale
    val countSp = (7.5f * scale.coerceAtLeast(0.86f)).sp
    Box(
        modifier = modifier
            .size(width = (24f * scale).dp, height = (24f * scale).dp)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.BottomStart,
    ) {
        if (count <= 0) {
            Box(
                modifier = Modifier
                    .size(width = cardW, height = cardH)
                    .clip(RoundedCornerShape(3.dp))
                    .background(p.FrostTableNight.copy(alpha = 0.55f))
                    .border(0.9.dp, p.FrostTableBorder, RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = strings.digit(0),
                    fontSize = countSp,
                    fontWeight = FontWeight.Black,
                    color = p.GlacierIce.copy(alpha = 0.7f),
                )
            }
        } else {
            for (i in 0 until layers) {
                val shift = (i * step).dp
                val isTop = i == layers - 1
                Box(
                    modifier = Modifier
                        .offset(x = shift, y = -shift)
                        .size(width = cardW, height = cardH)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(if (isTop) p.FrostTableSlate else p.FrostTableNight)
                        .border(
                            width = if (isTop) 0.9.dp else 0.6.dp,
                            color = if (isTop) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(2.5.dp),
                        ),
                ) {
                    if (isTop) {
                        com.example.core.ui.AsyncDrawableImage(
                            resId = R.drawable.img_dow_cardback,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            placeholderColor = p.FrostTableSlate,
                            targetWidthDp = cardW,
                            targetHeightDp = cardH,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(p.FrostTableNight.copy(alpha = 0.42f)),
                        )
                        Text(
                            text = strings.digit(count),
                            fontSize = countSp,
                            fontWeight = FontWeight.Black,
                            color = BurnishedGoldBright,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DowMapMicroStat(
    icon: ImageVector,
    text: String,
    tint: Color,
    highlighted: Boolean = false,
    scale: Float = 1f,
) {
    val p = DeadOfWinterPalette
    Surface(
        shape = RoundedCornerShape((6f * scale).coerceAtLeast(3f).dp),
        color = if (highlighted) tint.copy(alpha = 0.28f) else p.FrostTableSlate.copy(alpha = 0.85f),
        border = BorderStroke(0.8.dp, tint.copy(alpha = if (highlighted) 0.95f else 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = (4f * scale).coerceAtLeast(1.2f).dp,
                vertical = (2f * scale).coerceAtLeast(0.6f).dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((2f * scale).coerceAtLeast(0.5f).dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size((10f * scale).coerceAtLeast(6f).dp),
            )
            Text(
                text = text,
                fontSize = (8.5f * scale).coerceAtLeast(5.8f).sp,
                fontWeight = FontWeight.ExtraBold,
                color = p.SnowdriftPaper,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DowMapSurvivorStrip(
    state: DowGameState,
    occupants: List<Pair<DowPlayerState, DowSurvivorState>>,
    selectedSurvivorId: String?,
    maxVisible: Int,
    strings: DowStrings,
    onSelectSurvivor: (String) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    scale: Float = 1f,
    onInspectSurvivor: ((String) -> Unit)? = null,
    capacity: Int = 0,
    locationTag: String = "",
    zoneRegistry: MapTapZoneRegistry? = null,
) {
    val p = DeadOfWinterPalette
    val slotCapacity = capacity.coerceIn(0, 4)
    if (occupants.isEmpty() && !(compact && slotCapacity > 0)) {
        if (compact) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(0.dp)
                    .semantics { contentDescription = strings.t("No survivors here", "بازمانده‌ای اینجا نیست") },
            )
            return
        }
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
                maxLines = 1,
            )
        }
        return
    }

    val slotSize = ((if (compact) 14.8f else 24f) * scale).coerceAtLeast(if (compact) 5.5f else 24f).dp
    val slotGap = (if (compact) 1f else 4f) * scale
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (compact) (18.5f * scale).coerceAtLeast(7f).dp else 32.dp),
        horizontalArrangement = Arrangement.spacedBy(slotGap.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (compact && slotCapacity > 0) {
            val visibleOccupants = occupants.take(slotCapacity)
            for (slot in 0 until slotCapacity) {
                val entry = visibleOccupants.getOrNull(slot)
                if (entry != null) {
                    val (owner, surv) = entry
                    val def = state.survivorCard(surv.cardId)
                    val name = def?.let { if (strings.isPersian) it.nameFa else it.name } ?: surv.cardId
                    DowMapSurvivorChip(
                        survivor = surv,
                        displayName = name,
                        playerColorIndex = owner.colorIndex,
                        selected = surv.instanceId == selectedSurvivorId,
                        activeTurnOwner = state.activePlayer()?.id == owner.id,
                        compact = true,
                        scale = scale,
                        zoneRegistry = zoneRegistry,
                        onClick = {
                            onSelectSurvivor(surv.instanceId)
                            onInspectSurvivor?.invoke(surv.instanceId)
                        },
                    )
                } else {
                    // Empty circular survivor-capacity placeholder.
                    Box(
                        modifier = Modifier
                            .size(slotSize)
                            .clip(CircleShape)
                            .background(p.FrostTableNight.copy(alpha = 0.38f))
                            .border(1.dp, p.FrostTableBorder.copy(alpha = 0.75f), CircleShape)
                            .testTag("dow_map_survivor_slot_${locationTag}_$slot")
                            .semantics {
                                contentDescription = strings.t("Empty survivor space", "جای خالی بازمانده")
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = p.GlacierIce.copy(alpha = 0.42f),
                            modifier = Modifier.size((slotSize.value * 0.58f).dp),
                        )
                    }
                }
            }
            if (occupants.size > slotCapacity) {
                Surface(
                    shape = CircleShape,
                    color = p.FrostTableSlate,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                    modifier = Modifier.size((if (compact) 16.dp else 24.dp) * scale),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "+${strings.digit(occupants.size - slotCapacity)}",
                            fontSize = if (compact) 7.sp else 8.sp,
                            fontWeight = FontWeight.Black,
                            color = BurnishedGoldBright,
                        )
                    }
                }
            }
            return@Row
        }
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
                compact = compact,
                scale = scale,
                onClick = {
                    onSelectSurvivor(surv.instanceId)
                    onInspectSurvivor?.invoke(surv.instanceId)
                },
            )
        }
        if (overflow > 0) {
            Surface(
                shape = CircleShape,
                color = p.FrostTableSlate,
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                modifier = Modifier.size((if (compact) 16.dp else 24.dp) * scale),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "+${strings.digit(overflow)}",
                        fontSize = if (compact) 7.sp else 8.sp,
                        fontWeight = FontWeight.Black,
                        color = BurnishedGoldBright,
                    )
                }
            }
        }
    }
}

@Composable
private fun DowMapSurvivorChip(
    survivor: DowSurvivorState,
    displayName: String,
    playerColorIndex: Int,
    selected: Boolean,
    activeTurnOwner: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    scale: Float = 1f,
    zoneRegistry: MapTapZoneRegistry? = null,
) {
    val p = DeadOfWinterPalette
    val chipTapModifier = if (zoneRegistry != null) {
        mapTapZone(zoneRegistry, "survivor_${survivor.instanceId}", onClick)
    } else Modifier
    val ringColor = when {
        selected -> BurnishedGoldBright
        activeTurnOwner -> p.GlacierIce
        else -> DeadOfWinterPalette.standeeColor(playerColorIndex)
    }
    val portraitSize = ((if (compact) 16f else 24f) * scale).coerceAtLeast(if (compact) 6.5f else 24f).dp
    val dotSize = ((if (compact) 2.5f else 4f) * scale).coerceAtLeast(if (compact) 1f else 4f).dp

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 7.dp else 10.dp))
            .background(
                if (selected) BurnishedGold.copy(alpha = 0.25f) else Color.Transparent,
            )
            .border(
                width = if (selected) 1.5.dp else 0.dp,
                color = if (selected) ringColor else Color.Transparent,
                shape = RoundedCornerShape(if (compact) 7.dp else 10.dp),
            )
            .then(chipTapModifier)
            .padding(horizontal = if (compact) 0.dp else 2.dp, vertical = if (compact) 0.dp else 1.dp)
            .testTag("dow_map_survivor_${survivor.instanceId}")
            .semantics {
                contentDescription = "$displayName (${survivor.wounds}W ${survivor.frostbite}F)"
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 0.5.dp else 1.dp),
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                DowSurvivorPortraitDisc(
                    cardId = survivor.cardId,
                    displayName = displayName,
                    playerColorIndex = playerColorIndex,
                    size = portraitSize,
                    selected = selected,
                )
                if (survivor.isLeader) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(if (compact) 7.dp else 9.dp),
                    )
                } else if (survivor.isResting) {
                    Icon(
                        imageVector = Icons.Default.NightsStay,
                        contentDescription = null,
                        tint = p.GlacierIce,
                        modifier = Modifier.size(if (compact) 7.dp else 9.dp),
                    )
                }
            }
            // Micro health indicator bar: Red = Wound, Cyan = Frostbite, Violet = Despair
            val totalDmg = survivor.totalWounds()
            if (totalDmg > 0) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 1.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(survivor.wounds.coerceAtMost(3)) {
                        Box(
                            modifier = Modifier
                                .size(dotSize)
                                .clip(CircleShape)
                                .background(p.BiohazardCrimson),
                        )
                    }
                    repeat(survivor.frostbite.coerceAtMost(3)) {
                        Box(
                            modifier = Modifier
                                .size(dotSize)
                                .clip(CircleShape)
                                .background(p.FrostbiteCyan),
                        )
                    }
                    repeat(survivor.despair.coerceAtMost(3)) {
                        Box(
                            modifier = Modifier
                                .size(dotSize)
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
                        Text(
                            text = "${strings.t("Fuel Safe", "سفر امن")} (${strings.digit(vision.fuelSafeMoveCount)})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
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
