package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalGroceryStore
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocalPolice
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import com.example.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.runtime.CompositionLocalProvider
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLocationDef
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val BOARD_W = 1600f
private const val BOARD_H = 1000f

private data class Slot(val x: Float, val y: Float, val w: Float, val h: Float)

private val locationSlots: Map<String, Slot> = mapOf(
    DowBoard.GROCERY to Slot(30f, 60f, 340f, 190f),
    DowBoard.SCHOOL to Slot(395f, 35f, 340f, 180f),
    DowBoard.GAS to Slot(760f, 60f, 340f, 190f),
    DowBoard.POLICE to Slot(30f, 750f, 340f, 190f),
    DowBoard.HOSPITAL to Slot(395f, 785f, 340f, 180f),
    DowBoard.LIBRARY to Slot(760f, 750f, 340f, 190f),
    DowBoard.RAXXON to Slot(1155f, 125f, 330f, 180f),
    DowBoard.BANDIT_HIDEOUT to Slot(1155f, 410f, 330f, 180f),
    DowBoard.GRAVEYARD to Slot(1155f, 695f, 330f, 180f),
    DowBoard.LONE_WOLF_DEN to Slot(30f, 410f, 340f, 150f),
)

@Composable
fun DowBoardCanvas(
    state: DowGameState,
    strings: DowStrings,
    selectedSurvivorId: String?,
    selectedLocationId: String?,
    onLocationTap: (String) -> Unit,
    onSurvivorTap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var fitScale by remember { mutableFloatStateOf(0.4f) }
    val scale = fitScale * zoom

    fun clampPan(candidate: Offset): Offset {
        val pxW = viewport.width.toFloat()
        val pxH = viewport.height.toFloat()
        if (pxW <= 1f || pxH <= 1f) return candidate
        val renderedW = BOARD_W * fitScale * zoom
        val renderedH = BOARD_H * fitScale * zoom
        val maxX = max(0f, (renderedW - pxW) * 0.5f) + 90f * zoom
        val maxY = max(0f, (renderedH - pxH) * 0.5f) + 90f * zoom
        return Offset(candidate.x.coerceIn(-maxX, maxX), candidate.y.coerceIn(-maxY, maxY))
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("dead_of_winter_board"),
    ) {
        val boardSize = with(androidx.compose.ui.platform.LocalDensity.current) {
            Size(BOARD_W.dp.toPx(), BOARD_H.dp.toPx())
        }
        LaunchedEffect(maxWidth, maxHeight) {
            val w = boardSize.width
            val h = boardSize.height
            if (w > 1f && h > 1f) {
                fitScale = min(maxWidth.value / BOARD_W, maxHeight.value / BOARD_H) * 0.96f
                fitScale = fitScale.coerceIn(0.16f, 0.9f)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { viewport = it }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, panChange, zoomChange, _ ->
                        val oldZoom = zoom
                        zoom = (zoom * zoomChange).coerceIn(1f, 3.2f)
                        val effective = zoom / oldZoom
                        val center = Offset(size.width / 2f, size.height / 2f)
                        pan = clampPan((pan - (centroid - center)) * effective + (centroid - center) + panChange)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = {
                        zoom = 1f
                        pan = Offset.Zero
                    })
                },
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .requiredSize(BOARD_W.dp, BOARD_H.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = pan.x
                        translationY = pan.y
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    },
            ) {
                DowBoardBackground()
                state.locations.keys
                    .filter { it in locationSlots }
                    .forEach { locationId ->
                        val slot = locationSlots.getValue(locationId)
                        val location = DowContent.locationById(locationId) ?: return@forEach
                        val survivors = state.survivorsAt(locationId)
                        LocationCard(
                            state = state,
                            location = location,
                            survivors = survivors,
                            isSelected = selectedLocationId == locationId,
                            selectedSurvivorId = selectedSurvivorId,
                            strings = strings,
                            onClick = { onLocationTap(locationId) },
                            onSurvivorTap = onSurvivorTap,
                            modifier = Modifier
                                .offset(slot.x.dp, slot.y.dp)
                                .size(slot.w.dp, slot.h.dp),
                        )
                    }
                ColonyCard(
                    state = state,
                    strings = strings,
                    isSelected = selectedLocationId == DowBoard.COLONY_ID,
                    selectedSurvivorId = selectedSurvivorId,
                    onSurvivorTap = onSurvivorTap,
                    onClick = { onLocationTap(DowBoard.COLONY_ID) },
                    modifier = Modifier
                        .offset(545.dp, 330.dp)
                        .size(515.dp, 340.dp),
                )
            }

            // Zoom controls are deliberately outside the transformed board so they stay usable.
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ZoomButton("+") {
                    zoom = (zoom * 1.25f).coerceAtMost(3.2f)
                    pan = clampPan(pan)
                }
                ZoomButton("−") {
                    zoom = (zoom / 1.25f).coerceAtLeast(1f)
                    pan = clampPan(pan)
                }
                ZoomButton("1:1") {
                    zoom = 1f
                    pan = Offset.Zero
                }
            }
            Text(
                text = strings.t("Pinch to zoom · drag to pan · double-tap to reset", "برای بزرگ‌نمایی دور انگشت را باز کنید · بکشید · دوبار ضربه بازنشانی"),
                color = DowTokens.ParchmentLight.copy(alpha = 0.62f),
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .background(DowTokens.Ink.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun ZoomButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(DowTokens.Parchment.copy(alpha = 0.94f))
            .border(1.dp, DowTokens.Rust.copy(alpha = 0.8f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = DowTokens.Ink, fontWeight = FontWeight.Black, fontSize = 12.sp)
    }
}

@Composable
private fun DowBoardBackground() {
    val boardArt = ImageBitmap.imageResource(id = R.drawable.img_dead_of_winter_board)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawImage(
            image = boardArt,
            dstSize = androidx.compose.ui.unit.IntSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)),
            filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium,
        )
        // Keep the interactive cards readable while preserving the physical board's tracks/panels.
        drawRect(Color(0xFF0E1419).copy(alpha = 0.54f))
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF1B242C), Color(0xFF12181D), Color(0xFF2A2621)),
            ),
        )
        // Frozen street surface: broad, low-contrast snow drifts.
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color(0xFFCBD5D8).copy(alpha = 0.24f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.52f),
                radius = w * 0.48f,
            ),
            topLeft = Offset(w * 0.04f, h * 0.08f),
            size = Size(w * 0.92f, h * 0.84f),
        )
        // Roads connect every location to the colony courtyard.
        val center = Offset(w * 0.5f, h * 0.5f)
        locationSlots.values.forEach { slot ->
            val target = Offset((slot.x + slot.w / 2f) / BOARD_W * w, (slot.y + slot.h / 2f) / BOARD_H * h)
            drawLine(
                color = Color(0xFFB9B09A).copy(alpha = 0.14f),
                start = center,
                end = target,
                strokeWidth = 26f,
            )
            drawLine(
                color = Color(0xFF10171C).copy(alpha = 0.5f),
                start = center,
                end = target,
                strokeWidth = 4f,
            )
        }
        // Parchment/blueprint colony footprint.
        drawRoundRect(
            color = DowTokens.ParchmentDark.copy(alpha = 0.22f),
            topLeft = Offset(w * 0.315f, h * 0.30f),
            size = Size(w * 0.37f, h * 0.40f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(24f, 24f),
        )
        drawRoundRect(
            color = DowTokens.ColonyNavy.copy(alpha = 0.55f),
            topLeft = Offset(w * 0.325f, h * 0.31f),
            size = Size(w * 0.35f, h * 0.38f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f, 16f),
            style = Stroke(width = 3f),
        )
        // Hazard stripes on the long edges.
        val stripeW = 34f
        var x = 0f
        while (x < w) {
            drawLine(
                color = DowTokens.Hazard.copy(alpha = 0.20f),
                start = Offset(x, h - 10f),
                end = Offset(x + 22f, h),
                strokeWidth = 7f,
            )
            drawLine(
                color = DowTokens.Hazard.copy(alpha = 0.12f),
                start = Offset(x, 0f),
                end = Offset(x + 22f, 10f),
                strokeWidth = 7f,
            )
            x += stripeW
        }
        // Bare trees and telegraph poles in the outskirts.
        repeat(14) { index ->
            val tx = ((index * 173 + 71) % 1000) / 1000f * w
            val ty = if (index % 2 == 0) h * 0.08f else h * 0.88f
            drawLine(
                color = Color(0xFF080B0D).copy(alpha = 0.55f),
                start = Offset(tx, ty + 42f),
                end = Offset(tx, ty),
                strokeWidth = 3f,
            )
            drawLine(Color(0xFF080B0D).copy(alpha = 0.45f), Offset(tx, ty + 16f), Offset(tx - 13f, ty - 5f), strokeWidth = 2f)
            drawLine(Color(0xFF080B0D).copy(alpha = 0.45f), Offset(tx, ty + 24f), Offset(tx + 15f, ty + 2f), strokeWidth = 2f)
        }
        // Deterministic snow.
        repeat(210) { index ->
            val sx = ((index * 97 + 31) % 1600) / 1600f * w
            val sy = ((index * 53 + 17) % 1000) / 1000f * h
            val radius = 0.7f + ((index * 13) % 5) * 0.5f
            drawCircle(Color.White.copy(alpha = 0.10f + (index % 5) * 0.012f), radius, Offset(sx, sy))
        }
        // Vignette.
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.44f)),
                center = center,
                radius = w * 0.62f,
            ),
        )
        // Rust/blood splatter at the table edges.
        repeat(9) { index ->
            val sx = ((index * 211 + 90) % 1600) / 1600f * w
            val sy = if (index % 2 == 0) 14f else h - 14f
            drawCircle(DowTokens.Oxblood.copy(alpha = 0.32f), 5f + (index % 3) * 4f, Offset(sx, sy))
            drawCircle(DowTokens.Rust.copy(alpha = 0.22f), 2f + (index % 2) * 3f, Offset(sx + 15f, sy + 4f))
        }
    }
}

@Composable
private fun LocationCard(
    state: DowGameState,
    location: DowLocationDef,
    survivors: List<Pair<DowPlayerState, DowSurvivorState>>,
    isSelected: Boolean,
    selectedSurvivorId: String?,
    strings: DowStrings,
    onClick: () -> Unit,
    onSurvivorTap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locationState = state.locations[location.id]
    val accent = Color(location.accent)
    val shape = RoundedCornerShape(DowTokens.CardCorner)
    CompositionLocalProvider(
        LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            DowTokens.ParchmentLight,
                            DowTokens.Parchment,
                            DowTokens.ParchmentDark,
                        ),
                    ),
                )
                .border(
                    if (isSelected) 3.dp else 1.dp,
                    if (isSelected) DowTokens.Crimson else DowTokens.Ink.copy(alpha = 0.65f),
                    shape,
                )
                .clickable(onClick = onClick),
        ) {
            // A torn charcoal photo strip gives the card its physical-edition identity.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent.copy(alpha = 0.92f), DowTokens.Charcoal, Color.Black.copy(alpha = 0.92f)),
                        ),
                    ),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    repeat(60) { i ->
                        val x = ((i * 61 + 19) % 340) / 340f * size.width
                        val y = ((i * 37 + 11) % 64) / 64f * size.height
                        drawCircle(Color.White.copy(alpha = 0.07f), (i % 3 + 1).toFloat(), Offset(x, y))
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = locationIcon(location.icon),
                        contentDescription = null,
                        tint = DowTokens.ParchmentLight,
                        modifier = Modifier.size(26.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (strings.isPersian) location.nameFa else location.nameEn,
                            color = DowTokens.ParchmentLight,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = strings.t("Search deck", "دسته جست‌وجو") + " · " + strings.digit(locationState?.itemDeck?.size ?: 0),
                            color = DowTokens.Parchment.copy(alpha = 0.72f),
                            fontSize = 10.sp,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .padding(top = 68.dp, start = 10.dp, end = 10.dp, bottom = 8.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    TokenBadge(Icons.Outlined.BugReport, locationState?.zombies ?: 0, DowTokens.ColonyNavy, strings)
                    TokenBadge(Icons.Outlined.Gavel, locationState?.barricades ?: 0, DowTokens.Rust, strings)
                    TokenBadge(Icons.Outlined.Visibility, locationState?.noise ?: 0, DowTokens.Hazard, strings)
                    if ((locationState?.specialZombies ?: 0) > 0) {
                        TokenBadge(Icons.Outlined.Science, locationState?.specialZombies ?: 0, DowTokens.Green, strings)
                    }
                    if ((locationState?.bandits ?: 0) > 0) {
                        TokenBadge(Icons.Outlined.Warning, locationState?.bandits ?: 0, DowTokens.Oxblood, strings)
                    }
                }
                Spacer(Modifier.weight(1f))
                SurvivorRow(
                    survivors = survivors,
                    selectedSurvivorId = selectedSurvivorId,
                    onSurvivorTap = onSurvivorTap,
                )
            }
        }
    }
}

@Composable
private fun ColonyCard(
    state: DowGameState,
    strings: DowStrings,
    isSelected: Boolean,
    selectedSurvivorId: String?,
    onSurvivorTap: (String) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val survivors = state.survivorsAt(DowBoard.COLONY_ID)
    val objective = state.mainObjective()
    val goal = if (state.settings.isHardcore()) objective.hardcoreGoal else objective.goal
    val progress = com.example.games.deadofwinter.engine.DowEngine.evaluateMainObjective(state)
    CompositionLocalProvider(
        LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(DowTokens.Charcoal, DowTokens.ColonyNavy, Color(0xFF1A2028)),
                    ),
                )
                .border(
                    if (isSelected) 3.dp else 2.dp,
                    if (isSelected) DowTokens.Crimson else DowTokens.ParchmentDark,
                    shape,
                )
                .clickable(onClick = onClick),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                // Blueprint floor plan.
                drawRect(DowTokens.ColonyNavyLight.copy(alpha = 0.45f), size = size.copy(width = size.width * 0.98f, height = size.height * 0.94f), topLeft = Offset(size.width * 0.01f, size.height * 0.03f))
                val line = Color(0xFF9EB0BE).copy(alpha = 0.18f)
                repeat(5) { i ->
                    drawLine(line, Offset(0f, size.height * (0.25f + i * 0.13f)), Offset(size.width, size.height * (0.25f + i * 0.13f)), 1.2f)
                }
                repeat(7) { i ->
                    drawLine(line, Offset(size.width * (0.08f + i * 0.14f), 0f), Offset(size.width * (0.08f + i * 0.14f), size.height), 1.2f)
                }
                // Six entrance slots around the blueprint.
                drawRoundRect(
                    color = DowTokens.Hazard.copy(alpha = 0.10f),
                    topLeft = Offset(size.width * 0.05f, size.height * 0.76f),
                    size = Size(size.width * 0.9f, size.height * 0.17f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f),
                )
            }
            Column(Modifier.fillMaxSize().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Home, null, tint = DowTokens.ParchmentLight, modifier = Modifier.size(26.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = strings.t("THE COLONY", "کلنی"),
                            color = DowTokens.ParchmentLight,
                            fontWeight = FontWeight.Black,
                            fontSize = 26.sp,
                            letterSpacing = 1.2.sp,
                        )
                        Text(
                            text = "${strings.round}: ${strings.digit(state.round)}/${strings.digit(state.maxRounds)} · ${state.players.count { !it.isEliminated }} ${strings.survivors}",
                            color = DowTokens.Parchment.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                        )
                    }
                    MoraleTrack(state.colony.morale, strings)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColonyStat(strings.food, state.colony.food, DowTokens.Moss, strings)
                    ColonyStat(strings.waste, state.colony.waste.size, DowTokens.Rust, strings)
                    ColonyStat(strings.helpless, state.colony.helpless, DowTokens.Frost, strings)
                    if (state.colony.starvation > 0) ColonyStat(strings.starvation, state.colony.starvation, DowTokens.Oxblood, strings)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (strings.isPersian) objective.titleFa else objective.titleEn,
                    color = DowTokens.Hazard,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (strings.isPersian) goal.descriptionFa else goal.descriptionEn,
                    color = DowTokens.Parchment.copy(alpha = 0.82f),
                    fontSize = 10.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                // Objective progress bar.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(DowTokens.Ink.copy(alpha = 0.6f)),
                ) {
                    val fraction = if (goal.target <= 0) 0f else (progress.progress.toFloat() / goal.target).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(6.dp)
                            .background(if (progress.complete) DowTokens.Green else DowTokens.Crimson),
                    )
                }
                Spacer(Modifier.height(8.dp))
                // Entrances.
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    (0 until 6).chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { index ->
                                EntranceSlot(
                                    index = index,
                                    zombies = state.colony.entranceZombies.getOrElse(index) { 0 },
                                    barricades = state.colony.entranceBarricades.getOrElse(index) { 0 },
                                    strings = strings,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                val crisis = state.currentCrisis()
                if (crisis != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(DowTokens.Oxblood.copy(alpha = 0.42f))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Outlined.Warning, null, tint = DowTokens.ParchmentLight, modifier = Modifier.size(14.dp))
                        Text(
                            text = (if (strings.isPersian) crisis.titleFa else crisis.titleEn) +
                                " · " + crisis.preventSymbols.joinToString("/") { it.name.lowercase() },
                            color = DowTokens.ParchmentLight,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                SurvivorRow(
                    survivors = survivors,
                    selectedSurvivorId = selectedSurvivorId,
                    onSurvivorTap = onSurvivorTap,
                )
            }
        }
    }
}

@Composable
private fun ColonyStat(label: String, value: Int, color: Color, strings: DowStrings) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(color.copy(alpha = 0.26f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(strings.digit(value), color = DowTokens.ParchmentLight, fontWeight = FontWeight.Black, fontSize = 16.sp)
        Text(label, color = DowTokens.Parchment.copy(alpha = 0.72f), fontSize = 8.5.sp, maxLines = 1)
    }
}

@Composable
private fun MoraleTrack(morale: Int, strings: DowStrings) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(strings.morale, color = DowTokens.Parchment.copy(alpha = 0.7f), fontSize = 8.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(10) { index ->
                Box(
                    modifier = Modifier
                        .size(if (index < morale) 11.dp else 9.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                index >= morale -> DowTokens.Ink.copy(alpha = 0.6f)
                                morale <= 2 -> DowTokens.Oxblood
                                morale <= 4 -> DowTokens.Hazard
                                else -> DowTokens.Green
                            },
                        ),
                )
            }
        }
        Text(strings.digit(morale), color = DowTokens.ParchmentLight, fontWeight = FontWeight.Black, fontSize = 12.sp)
    }
}

@Composable
private fun EntranceSlot(index: Int, zombies: Int, barricades: Int, strings: DowStrings, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(DowTokens.Ink.copy(alpha = 0.45f))
            .border(1.dp, DowTokens.ParchmentDark.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 5.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("#${index + 1}", color = DowTokens.Hazard, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        repeat(zombies.coerceAtMost(3)) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(DowTokens.Frost))
        }
        repeat(barricades.coerceAtMost(3)) {
            Box(Modifier.size(8.dp).background(DowTokens.Rust))
        }
        if (zombies == 0 && barricades == 0) {
            Text("·", color = DowTokens.Parchment.copy(alpha = 0.4f), fontSize = 10.sp)
        }
    }
}

@Composable
private fun TokenBadge(icon: ImageVector, value: Int, color: Color, strings: DowStrings) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(DowTokens.Ink.copy(alpha = 0.16f))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(15.dp))
        Text(strings.digit(value), color = DowTokens.Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SurvivorRow(
    survivors: List<Pair<DowPlayerState, DowSurvivorState>>,
    selectedSurvivorId: String?,
    onSurvivorTap: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        survivors.take(5).forEach { (player, survivor) ->
            val def = DowContent.survivorById(survivor.cardId)
            val color = DowTokens.playerColor(player.colorIndex)
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        if (selectedSurvivorId == survivor.instanceId) 2.dp else 1.dp,
                        if (selectedSurvivorId == survivor.instanceId) DowTokens.Hazard else DowTokens.ParchmentLight,
                        CircleShape,
                    )
                    .clickable { onSurvivorTap(survivor.instanceId) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = (def?.name?.firstOrNull() ?: '?').uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                )
                val wounds = survivor.totalWounds()
                if (wounds > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(DowTokens.Oxblood),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(wounds.toString(), color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Black)
                    }
                }
                if (survivor.frostbite > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(DowTokens.Frost),
                    )
                }
            }
        }
        if (survivors.size > 5) {
            Text("+${survivors.size - 5}", color = DowTokens.Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun locationIcon(icon: String): ImageVector = when (icon) {
    "GROCERY" -> Icons.Outlined.LocalGroceryStore
    "SCHOOL" -> Icons.Outlined.School
    "GAS" -> Icons.Outlined.LocalGasStation
    "POLICE" -> Icons.Outlined.LocalPolice
    "HOSPITAL" -> Icons.Outlined.LocalHospital
    "LIBRARY" -> Icons.Outlined.MenuBook
    "LAB" -> Icons.Outlined.Science
    "BANDIT" -> Icons.Outlined.Warning
    "GRAVE" -> Icons.Outlined.Park
    "WOLF" -> Icons.Outlined.Park
    else -> Icons.Outlined.Build
}
