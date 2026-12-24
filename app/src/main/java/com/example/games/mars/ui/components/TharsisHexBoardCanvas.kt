package com.example.games.mars.ui.components

import com.example.core.theme.MarsPalette
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import com.example.core.ui.rememberAsyncDrawableBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LocalIsDarkTheme
import com.example.games.mars.engine.TharsisAtlas
import com.example.games.mars.model.HexBonus
import com.example.games.mars.model.MarsHexSpace
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.theme.MarsTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure camera & hit-test geometry helpers for the Terraforming Mars Tharsis board viewport.
 * Ensures the globe fits comfortably inside SPLIT/PEEK/wide viewports at default zoom, supports
 * focal pinch-zoom around gesture centroid, and strictly clamps pan within the active viewport.
 */
object TharsisMapViewportMath {
    const val DEFAULT_ZOOM = 1.0f
    const val MIN_ZOOM = 0.85f
    const val MAX_ZOOM = 2.75f
    const val BASE_RADIUS_DIVISOR = 18.6f
    const val PLANET_RADIUS_FACTOR = 8.85f

    private val SQRT_3 = sqrt(3.0f)

    fun baseHexRadius(viewportWidth: Float, viewportHeight: Float, zoom: Float): Float {
        val minDim = minOf(viewportWidth, viewportHeight).coerceAtLeast(0f)
        return (minDim / BASE_RADIUS_DIVISOR) * zoom
    }

    fun planetRadius(viewportWidth: Float, viewportHeight: Float, zoom: Float): Float =
        baseHexRadius(viewportWidth, viewportHeight, zoom) * PLANET_RADIUS_FACTOR

    fun clampPan(
        pan: Offset,
        zoom: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): Offset {
        if (viewportWidth <= 0f || viewportHeight <= 0f) return Offset.Zero
        val minDim = minOf(viewportWidth, viewportHeight)
        val pRadius = planetRadius(viewportWidth, viewportHeight, zoom)
        val maxPanX = (pRadius - viewportWidth * 0.28f).coerceAtLeast(0f) + minDim * 0.10f
        val maxPanY = (pRadius - viewportHeight * 0.28f).coerceAtLeast(0f) + minDim * 0.10f
        return Offset(
            x = pan.x.coerceIn(-maxPanX, maxPanX),
            y = pan.y.coerceIn(-maxPanY, maxPanY),
        )
    }

    fun applyFocalZoomAndPan(
        currentZoom: Float,
        currentPan: Offset,
        zoomChange: Float,
        panChange: Offset,
        centroid: Offset,
        viewportWidth: Float,
        viewportHeight: Float,
    ): Pair<Float, Offset> {
        val nextZoom = (currentZoom * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val zoomFactor = if (currentZoom > 0f) nextZoom / currentZoom else 1f
        val focusFromCenter = centroid - Offset(viewportWidth * 0.5f, viewportHeight * 0.5f)
        val rawPan = (currentPan - focusFromCenter) * zoomFactor + focusFromCenter + panChange
        return nextZoom to clampPan(rawPan, nextZoom, viewportWidth, viewportHeight)
    }

    fun hexCenter(hex: MarsHexSpace, baseRadius: Float, origin: Offset): Offset {
        val dq = hex.q.toFloat()
        val dr = (hex.r - 4).toFloat()
        val x = baseRadius * SQRT_3 * (dq + dr * 0.5f)
        val y = baseRadius * 1.5f * dr
        return Offset(origin.x + x, origin.y + y)
    }
}

/**
 * Authentic Tabletop Terraforming Mars 61-Hex Tharsis Planetary Atlas + Orbital Colony Docks.
 *
 * Overlays the 61 translucent official Tharsis hexes directly onto the photorealistic satellite
 * Mars Tharsis globe (`R.drawable.img_mars_tharsis_planet`) over the deep-space cosmos tabletop
 * (`R.drawable.img_mars_space_backdrop`), moving in lockstep on pinch/pan/zoom.
 * Displays authentic square placement-bonus cubes, physical tile artwork, and acrylic player cubes.
 */
@Composable
fun TharsisHexBoardCanvas(
    hexes: List<MarsHexSpace>,
    players: List<MarsPlayerState>,
    validHighlightHexIds: Set<String>,
    selectedHexId: String?,
    isPersian: Boolean = false,
    onHexTapped: (MarsHexSpace) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    var zoom by remember { mutableFloatStateOf(TharsisMapViewportMath.DEFAULT_ZOOM) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var showLegend by remember { mutableStateOf(false) }

    val marsGlobeBitmap = rememberAsyncDrawableBitmap(
        resId = R.drawable.img_mars_tharsis_planet,
        reqWidthPx = 1024,
        reqHeightPx = 1024,
    )

    val pulseTransition = rememberInfiniteTransition(label = "hex_beacon")
    val beaconPulse by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(780), RepeatMode.Reverse),
        label = "beacon_alpha",
    )
    val orbitSpin by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing)),
        label = "orbital_dock_spin",
    )

    val playerColorById = remember(players) {
        players.associate { it.id to Color(it.colorHex) } + ("neutral" to MarsPalette.Stone_FFB5BDC9)
    }
    val onMarsHexes = remember(hexes) { hexes.filterNot { it.isOffBoard } }
    val latestOnMarsHexes by rememberUpdatedState(onMarsHexes)
    val latestOnHexTapped by rememberUpdatedState(onHexTapped)
    val phobosHex = remember(hexes) { hexes.firstOrNull { it.id == TharsisAtlas.PHOBOS_HEX_ID } }
    val ganymedeHex = remember(hexes) { hexes.firstOrNull { it.id == TharsisAtlas.GANYMEDE_HEX_ID } }
    val stanfordHex = remember(hexes) { hexes.firstOrNull { it.id == TharsisAtlas.STANFORD_HEX_ID } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { newSize ->
                canvasSize = newSize
                if (newSize.width > 0 && newSize.height > 0) {
                    pan = TharsisMapViewportMath.clampPan(
                        pan = pan,
                        zoom = zoom,
                        viewportWidth = newSize.width.toFloat(),
                        viewportHeight = newSize.height.toFloat(),
                    )
                }
            }
            .testTag("mars_tharsis_board"),
    ) {
        // 1. Authentic Deep-Space Cosmos Starfield Backdrop
        MarsSpaceTabletopBackdrop(scrimAlpha = 0.20f)

        // 2. Photorealistic Mars Tharsis Globe + 61 Translucent Hex Grid Clipped Strictly to Viewport
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, panChange, zoomChange, _ ->
                        val w = canvasSize.width.toFloat()
                        val h = canvasSize.height.toFloat()
                        if (w <= 0f || h <= 0f) return@detectTransformGestures
                        val (nextZoom, nextPan) = TharsisMapViewportMath.applyFocalZoomAndPan(
                            currentZoom = zoom,
                            currentPan = pan,
                            zoomChange = zoomChange,
                            panChange = panChange,
                            centroid = centroid,
                            viewportWidth = w,
                            viewportHeight = h,
                        )
                        zoom = nextZoom
                        pan = nextPan
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { tapOffset ->
                            val w = canvasSize.width.toFloat()
                            val h = canvasSize.height.toFloat()
                            if (w <= 0f || h <= 0f) return@detectTapGestures
                            if (zoom > 1.45f) {
                                zoom = TharsisMapViewportMath.DEFAULT_ZOOM
                                pan = Offset.Zero
                            } else {
                                val (nextZoom, nextPan) = TharsisMapViewportMath.applyFocalZoomAndPan(
                                    currentZoom = zoom,
                                    currentPan = pan,
                                    zoomChange = if (zoom > 0f) 2.0f / zoom else 2.0f,
                                    panChange = Offset.Zero,
                                    centroid = tapOffset,
                                    viewportWidth = w,
                                    viewportHeight = h,
                                )
                                zoom = nextZoom
                                pan = nextPan
                            }
                        },
                        onTap = { tapOffset ->
                            if (showLegend) showLegend = false
                            val w = canvasSize.width.toFloat()
                            val h = canvasSize.height.toFloat()
                            if (w <= 0f || h <= 0f) return@detectTapGestures
                            val baseRadius = TharsisMapViewportMath.baseHexRadius(w, h, zoom)
                            val origin = Offset(w * 0.5f + pan.x, h * 0.5f + pan.y)
                            val hexesNow = latestOnMarsHexes
                            val hit = hexesNow.minByOrNull { hSpace ->
                                val c = TharsisMapViewportMath.hexCenter(hSpace, baseRadius, origin)
                                hypot(tapOffset.x - c.x, tapOffset.y - c.y)
                            }
                            if (hit != null) {
                                val c = TharsisMapViewportMath.hexCenter(hit, baseRadius, origin)
                                if (hypot(tapOffset.x - c.x, tapOffset.y - c.y) <= baseRadius * 1.06f) {
                                    latestOnHexTapped(hit)
                                }
                            }
                        },
                    )
                },
        ) {
            clipRect {
                val baseRadius = TharsisMapViewportMath.baseHexRadius(size.width, size.height, zoom)
                val origin = Offset(size.width * 0.5f + pan.x, size.height * 0.5f + pan.y)
                val planetRadius = TharsisMapViewportMath.planetRadius(size.width, size.height, zoom)

                // Atmospheric Copper Rim Glow behind Mars
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MarsPalette.Amber_FFE06D38.copy(alpha = 0.55f),
                            MarsPalette.Crimson_FF943318.copy(alpha = 0.28f),
                            MarsPalette.Cobalt_FF28588A.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        center = origin,
                        radius = planetRadius * 1.24f,
                    ),
                    radius = planetRadius * 1.24f,
                    center = origin,
                )

                // Circular-Clipped Photorealistic Tharsis Mars Planet Photo
                val planetClip = Path().apply {
                    addOval(
                        Rect(
                            left = origin.x - planetRadius,
                            top = origin.y - planetRadius,
                            right = origin.x + planetRadius,
                            bottom = origin.y + planetRadius,
                        ),
                    )
                }
                clipPath(planetClip) {
                    val imgScale = planetRadius * 1.14f
                    val dstLeft = (origin.x - imgScale).roundToInt()
                    val dstTop = (origin.y - imgScale).roundToInt()
                    val dstDim = (imgScale * 2f).roundToInt().coerceAtLeast(1)
                    if (marsGlobeBitmap != null) {
                        drawImage(
                            image = marsGlobeBitmap,
                            dstOffset = IntOffset(dstLeft, dstTop),
                            dstSize = IntSize(dstDim, dstDim),
                        )
                    }
                    // Gentle radial limb shading so hex grid reads crisply everywhere on Mars
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                MarsPalette.Mahogany_FF1A0804.copy(alpha = 0.22f),
                                MarsPalette.Mahogany_FF0E0503.copy(alpha = 0.55f),
                            ),
                            center = Offset(origin.x - planetRadius * 0.14f, origin.y - planetRadius * 0.14f),
                            radius = planetRadius * 1.05f,
                        ),
                        radius = planetRadius,
                        center = origin,
                    )
                }

                // Brushed Copper Planetary Orbital Rim Rings
                drawCircle(
                    color = MarsTokens.CopperPrimary.copy(alpha = 0.55f),
                    radius = planetRadius * 1.008f,
                    center = origin,
                    style = Stroke(width = 1.6.dp.toPx()),
                )
                drawCircle(
                    color = MarsTokens.CopperBright.copy(alpha = 0.22f),
                    radius = planetRadius * 1.06f,
                    center = origin,
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                    ),
                )

                // Render all 61 Official Tharsis Axial Hexes directly atop Mars
                for (hex in onMarsHexes) {
                    val center = TharsisMapViewportMath.hexCenter(hex, baseRadius, origin)
                    val isHighlighted = hex.id in validHighlightHexIds
                    val isSelected = hex.id == selectedHexId
                    val ownerColor = hex.ownerId?.let { playerColorById[it] }
                    drawTharsisHex(
                        hex = hex,
                        center = center,
                        radius = baseRadius * 0.96f,
                        ownerColor = ownerColor,
                        isHighlighted = isHighlighted,
                        isSelected = isSelected,
                        beaconPulse = beaconPulse,
                    )
                }
            }
        }

        // 3. Orbital Colony Docks — Phobos & Ganymede mission-patch medallions beside the globe
        OrbitalMoonDock(
            phobosHex = phobosHex,
            ganymedeHex = ganymedeHex,
            stanfordHex = stanfordHex,
            players = players,
            validHighlightHexIds = validHighlightHexIds,
            selectedHexId = selectedHexId,
            isPersian = isPersian,
            beaconPulse = beaconPulse,
            orbitSpin = orbitSpin,
            onHexTapped = { hex ->
                haptics.cardTap()
                onHexTapped(hex)
            },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .zIndex(2f),
        )

        // 4. Map Key Toggle Button — Top-Right
        Surface(
            onClick = {
                haptics.cardTap()
                showLegend = !showLegend
            },
            shape = RoundedCornerShape(999.dp),
            color = if (showLegend) MarsTokens.CopperPrimary else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            border = BorderStroke(1.2.dp, if (showLegend) MarsTokens.CopperBright else MarsTokens.CopperPrimary.copy(alpha = 0.7f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .zIndex(2f)
                .testTag("mars_map_legend_btn"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = if (showLegend) Icons.Default.Close else Icons.AutoMirrored.Filled.HelpOutline,
                    contentDescription = if (isPersian) "راهنمای نقشه" else "Map Key",
                    tint = if (showLegend) IvoryCardSurface else MarsTokens.uiAccentGold,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (isPersian) "راهنما" else "Key",
                    fontFamily = MarsTokens.monoFont(isPersian),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (showLegend) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        // Toggleable Board Game Map Key Overlay (with Official Board Game Icons!)
        AnimatedVisibility(
            visible = showLegend,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 42.dp, end = 8.dp)
                .zIndex(3f),
        ) {
            MapKeyOverlayCard(isPersian = isPersian)
        }

        // 5. Compact Map Zoom & Recenter Controls — Bottom-Right
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .zIndex(2f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            MapToolCircleButton(
                icon = Icons.Default.ZoomIn,
                contentDesc = if (isPersian) "بزرگ‌نمایی" else "Zoom in",
                modifier = Modifier.testTag("mars_map_zoom_in"),
                onClick = {
                    haptics.cardTap()
                    val nextZoom = (zoom * 1.25f).coerceAtMost(TharsisMapViewportMath.MAX_ZOOM)
                    zoom = nextZoom
                    pan = TharsisMapViewportMath.clampPan(
                        pan = pan,
                        zoom = nextZoom,
                        viewportWidth = canvasSize.width.toFloat(),
                        viewportHeight = canvasSize.height.toFloat(),
                    )
                },
            )
            MapToolCircleButton(
                icon = Icons.Default.ZoomOut,
                contentDesc = if (isPersian) "کوچک‌نمایی" else "Zoom out",
                modifier = Modifier.testTag("mars_map_zoom_out"),
                onClick = {
                    haptics.cardTap()
                    val nextZoom = (zoom / 1.25f).coerceAtLeast(TharsisMapViewportMath.MIN_ZOOM)
                    zoom = nextZoom
                    pan = TharsisMapViewportMath.clampPan(
                        pan = pan,
                        zoom = nextZoom,
                        viewportWidth = canvasSize.width.toFloat(),
                        viewportHeight = canvasSize.height.toFloat(),
                    )
                },
            )
            MapToolCircleButton(
                icon = Icons.Default.CenterFocusStrong,
                contentDesc = if (isPersian) "نمای مرکزی" else "Recenter",
                modifier = Modifier.testTag("mars_map_recenter"),
                onClick = {
                    haptics.cardTap()
                    zoom = TharsisMapViewportMath.DEFAULT_ZOOM
                    pan = Offset.Zero
                },
            )
        }
    }
}

@Composable
private fun MapKeyOverlayCard(isPersian: Boolean) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.2.dp, MarsTokens.CopperPrimary),
        shadowElevation = 6.dp,
        modifier = Modifier
            .widthIn(max = 228.dp)
            .heightIn(max = 176.dp),
    ) {
        Column(
            modifier = Modifier
                .padding(10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = if (isPersian) "راهنمای نقشه تارسیس" else "THARSIS BOARD KEY",
                fontFamily = MarsTokens.monoFont(isPersian),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = MarsTokens.uiAccentGold,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                MarsMiniHexTileIcon(tileType = MarsTileType.OCEAN, size = 16.dp)
                Text(if (isPersian) "اقیانوس (+۲ M€ به همسایه)" else "Ocean (+2 M€ adjacent)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                MarsOfficialResourceCube(type = MarsResourceType.PLANTS, size = 15.dp)
                Text(if (isPersian) "پاداش گیاه" else "Plant placement bonus", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                MarsOfficialResourceCube(type = MarsResourceType.STEEL, size = 15.dp)
                Text(if (isPersian) "پاداش فولاد" else "Steel placement bonus", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                MarsOfficialResourceCube(type = MarsResourceType.TITANIUM, size = 15.dp)
                Text(if (isPersian) "پاداش تیتانیوم" else "Titanium placement bonus", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MarsTokens.CopperPrimary, RoundedCornerShape(3.dp)),
                )
                Text(if (isPersian) "پاداش کشیدن کارت" else "Draw Card bonus", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                MarsMiniHexTileIcon(tileType = MarsTileType.CITY, size = 16.dp)
                Text(if (isPersian) "رزرو شهر نوکتیس" else "Noctis City reserved", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

/**
 * Clean, human-readable Hex Inspector Card displayed when tapping any hex on Mars.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarsHexInspectorCard(
    hex: MarsHexSpace,
    players: List<MarsPlayerState>,
    isPersian: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val owner = hex.ownerId?.let { id -> players.firstOrNull { it.id == id } }
    val tileTitle = when (hex.tileType) {
        MarsTileType.OCEAN -> if (isPersian) "اقیانوس (+۲ M€ به همسایه‌ها)" else "Ocean (+2 M€ adjacent rebate)"
        MarsTileType.GREENERY -> if (isPersian) "فضای سبز (+۱ امتیاز به شهر همسایه)" else "Greenery (+1 VP to adjacent cities)"
        MarsTileType.CITY -> if (isPersian) "شهر (+۱ امتیاز به ازای هر فضای سبز همسایه)" else "City (+1 VP per adjacent Greenery)"
        MarsTileType.CAPITAL -> if (isPersian) "پایتخت (شهر + امتیاز اقیانوس)" else "Capital City (+1 VP per adjacent Ocean)"
        MarsTileType.NUCLEAR_ZONE -> if (isPersian) "منطقه هسته‌ای" else "Nuclear Zone"
        MarsTileType.LAVA_FLOWS -> if (isPersian) "جریان گدازه" else "Lava Flows"
        MarsTileType.MINING_AREA, MarsTileType.MINING_RIGHTS -> if (isPersian) "معدن ویژه" else "Mining Site"
        MarsTileType.NATURAL_PRESERVE -> if (isPersian) "ذخیره‌گاه طبیعی" else "Natural Preserve"
        MarsTileType.COMMERCIAL_DISTRICT -> if (isPersian) "منطقه تجاری" else "Commercial District"
        MarsTileType.INDUSTRIAL_CENTER -> if (isPersian) "مرکز صنعتی" else "Industrial Center"
        MarsTileType.ECOLOGICAL_ZONE -> if (isPersian) "منطقه اکولوژیک" else "Ecological Zone"
        MarsTileType.MOHOLE_AREA -> if (isPersian) "حفره زمین‌گرمایی" else "Mohole Area"
        MarsTileType.RESTRICTED_AREA -> if (isPersian) "منطقه پژوهشی" else "Restricted Area"
        null -> when {
            hex.isOffBoard -> if (isPersian) "اسکله کلونی مداری" else "Orbital Colony Dock"
            hex.isOceanReserved -> if (isPersian) "فضای رزرو اقیانوس" else "Ocean Reserved Space"
            hex.isNoctisReserved -> if (isPersian) "رزرو انحصاری شهر نوکتیس" else "Reserved for Noctis City"
            hex.isVolcanic -> if (isPersian) "منطقه آتشفشانی (مناسب گدازه)" else "Volcanic Landmark"
            else -> if (isPersian) "زمین خالی مریخ" else "Open Martian Regolith"
        }
    }

    Surface(
        onClick = onDismiss,
        shape = RoundedCornerShape(14.dp),
        color = androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.3.dp, com.example.core.theme.BurnishedGold),
        shadowElevation = 6.dp,
        modifier = modifier.widthIn(max = 264.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (owner != null) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(owner.colorHex))
                            .border(0.8.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(2.dp)),
                    )
                }
                Text(
                    text = hex.name.ifBlank { if (isPersian) "بخش تارسیس" else "Tharsis Sector" },
                    fontFamily = MarsTokens.displayFont(isPersian),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MarsTokens.uiAccentGold,
                )
            }
            Text(
                text = if (owner != null) "$tileTitle · ${owner.name}" else tileTitle,
                fontFamily = MarsTokens.bodyFont(isPersian),
                fontSize = 11.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
            )
            if (hex.isOffBoard) {
                Text(
                    text = when (hex.id) {
                        TharsisAtlas.PHOBOS_HEX_ID -> if (isPersian) "پناهگاه فضایی · مریخ ۱" else "SPACE HAVEN · MARS I"
                        TharsisAtlas.GANYMEDE_HEX_ID -> if (isPersian) "کلونی مشتری · مشتری ۳" else "JOVIAN COLONY · JUPITER III"
                        else -> ""
                    },
                    fontFamily = MarsTokens.monoFont(isPersian),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (isPersian) 0.sp else 0.5.sp,
                    color = MarsTokens.uiAccentGold,
                )
                Text(
                    text = when {
                        hex.tileType != null -> if (isPersian) "شهر مداری فعال است." else "Orbital city active."
                        hex.id == TharsisAtlas.PHOBOS_HEX_ID -> if (isPersian) {
                            "برای ساخت شهر، پروژه «پناهگاه فضایی فوبوس» را بازی کنید."
                        } else {
                            "Play “Phobos Space Haven” to place a city here."
                        }
                        hex.id == TharsisAtlas.GANYMEDE_HEX_ID -> if (isPersian) {
                            "برای ساخت شهر، پروژه «کلونی گانیمد» را بازی کنید."
                        } else {
                            "Play “Ganymede Colony” to place a city here."
                        }
                        else -> ""
                    },
                    fontFamily = MarsTokens.bodyFont(isPersian),
                    fontSize = 10.sp,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (hex.bonuses.isNotEmpty() && hex.tileType == null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    hex.bonuses.groupingBy { it }.eachCount().forEach { (bonus, count) ->
                        val (resType, label, col) = when (bonus) {
                            HexBonus.STEEL -> Triple(MarsResourceType.STEEL, if (isPersian) "+$count فولاد" else "+$count Steel", MarsTokens.ResSteel)
                            HexBonus.TITANIUM -> Triple(MarsResourceType.TITANIUM, if (isPersian) "+$count تیتانیوم" else "+$count Titanium", MarsTokens.ResTitanium)
                            HexBonus.PLANT -> Triple(MarsResourceType.PLANTS, if (isPersian) "+$count گیاه" else "+$count Plant", MarsTokens.ResPlants)
                            HexBonus.CARD -> Triple(null, if (isPersian) "+$count کارت" else "+$count Card", androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = col.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, col.copy(alpha = 0.7f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                if (resType != null) {
                                    MarsOfficialResourceCube(type = resType, size = 13.dp)
                                }
                                Text(
                                    text = label,
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = col,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class OrbitalMoonStyle { PHOBOS, GANYMEDE }

private val ORBITAL_STAR_FIELD = listOf(
    0.10f to 0.22f,
    0.18f to 0.72f,
    0.27f to 0.38f,
    0.34f to 0.86f,
    0.44f to 0.16f,
    0.52f to 0.62f,
    0.61f to 0.30f,
    0.68f to 0.80f,
    0.76f to 0.14f,
    0.83f to 0.52f,
    0.90f to 0.28f,
    0.94f to 0.74f,
)

/**
 * Circular orbital-colony mission patches docked beside the Tharsis globe.
 * Each medallion carries hand-drawn moon artwork (Phobos' cratered regolith and
 * Ganymede's grooved ice with a Jovian crescent), an engraved nameplate, an
 * acrylic owner ring, and a pulsing target ring whenever a city can deploy.
 */
@Composable
private fun OrbitalMoonDock(
    phobosHex: MarsHexSpace?,
    ganymedeHex: MarsHexSpace?,
    stanfordHex: MarsHexSpace? = null,
    players: List<MarsPlayerState>,
    validHighlightHexIds: Set<String>,
    selectedHexId: String?,
    isPersian: Boolean,
    beaconPulse: Float,
    orbitSpin: Float,
    onHexTapped: (MarsHexSpace) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (phobosHex == null && ganymedeHex == null && stanfordHex == null) return

    BoxWithConstraints(modifier = modifier) {
        val shortBoard = maxHeight < 240.dp
        val moonSize: Dp = when {
            maxWidth < 340.dp -> 34.dp
            maxWidth < 380.dp -> 38.dp
            shortBoard -> 38.dp
            maxWidth < 560.dp -> 42.dp
            else -> 50.dp
        }
        val touchSize = if (moonSize < 48.dp) 48.dp else moonSize
        val gap = if (maxWidth < 380.dp) 4.dp else 6.dp
        val dockWidth = touchSize * 2 + gap

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OrbitalDockHeader(isPersian = isPersian, width = dockWidth, compact = moonSize < 50.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                phobosHex?.let { phobos ->
                    OrbitalMoonMedallion(
                        style = OrbitalMoonStyle.PHOBOS,
                        hex = phobos,
                        name = if (isPersian) "فوبوس" else "PHOBOS",
                        role = if (isPersian) "پناهگاه فضایی" else "SPACE HAVEN",
                        designation = if (isPersian) "مریخ ۱" else "MARS I",
                        ownerPlayer = phobos.ownerId?.let { id -> players.firstOrNull { it.id == id } },
                        highlighted = phobos.id in validHighlightHexIds,
                        selected = phobos.id == selectedHexId,
                        isPersian = isPersian,
                        beaconPulse = beaconPulse,
                        orbitSpin = orbitSpin,
                        moonSize = moonSize,
                        onClickLabel = if (isPersian) "پناهگاه فضایی فوبوس" else "Phobos Space Haven",
                        onClick = { onHexTapped(phobos) },
                        modifier = Modifier.testTag("mars_orbital_moon_phobos"),
                    )
                }
                ganymedeHex?.let { ganymede ->
                    OrbitalMoonMedallion(
                        style = OrbitalMoonStyle.GANYMEDE,
                        hex = ganymede,
                        name = if (isPersian) "گانیمد" else "GANYMEDE",
                        role = if (isPersian) "کلونی مشتری" else "JOVIAN COLONY",
                        designation = if (isPersian) "مشتری ۳" else "JUPITER III",
                        ownerPlayer = ganymede.ownerId?.let { id -> players.firstOrNull { it.id == id } },
                        highlighted = ganymede.id in validHighlightHexIds,
                        selected = ganymede.id == selectedHexId,
                        isPersian = isPersian,
                        beaconPulse = beaconPulse,
                        orbitSpin = orbitSpin,
                        moonSize = moonSize,
                        onClickLabel = if (isPersian) "کلونی گانیمد" else "Ganymede Colony",
                        onClick = { onHexTapped(ganymede) },
                        modifier = Modifier.testTag("mars_orbital_moon_ganymede"),
                    )
                }
            }
            // Stanford remains a docked orbital platform rather than a moon medallion.
            stanfordHex?.let { stanford ->
                OrbitalPlatformChip(
                    label = if (isPersian) "استنفورد" else "STANFORD",
                    ownerColor = stanford.ownerId
                        ?.let { id -> players.firstOrNull { it.id == id } }
                        ?.let { Color(it.colorHex) },
                    highlighted = stanford.id in validHighlightHexIds,
                    selected = stanford.id == selectedHexId,
                    onClick = { onHexTapped(stanford) },
                    modifier = Modifier
                        .width(dockWidth)
                        .testTag("mars_orbital_chip_stanford"),
                )
            }
        }
    }
}

@Composable
private fun OrbitalDockHeader(
    isPersian: Boolean,
    width: Dp,
    compact: Boolean,
) {
    Column(
        modifier = Modifier.width(width),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Canvas(modifier = Modifier.size(if (compact) 8.dp else 10.dp)) {
                val c = center
                val orbitR = size.minDimension * 0.42f
                drawCircle(
                    color = MarsTokens.CopperBright.copy(alpha = 0.72f),
                    radius = orbitR,
                    center = c,
                    style = Stroke(width = 0.7.dp.toPx()),
                )
                drawCircle(
                    color = MarsTokens.SolarCoronaAmber,
                    radius = (size.minDimension * 0.09f).coerceAtLeast(0.5f),
                    center = Offset(c.x + orbitR * 0.74f, c.y - orbitR * 0.58f),
                )
                drawCircle(
                    color = MarsTokens.CopperPrimary.copy(alpha = 0.75f),
                    radius = (size.minDimension * 0.12f).coerceAtLeast(0.5f),
                    center = c,
                )
            }
            Text(
                text = if (isPersian) "اسکله‌های مداری" else "ORBITAL DOCKS",
                fontFamily = MarsTokens.monoFont(isPersian),
                fontSize = when {
                    isPersian && compact -> 6.8.sp
                    isPersian -> 7.8.sp
                    compact -> 5.6.sp
                    else -> 6.5.sp
                },
                letterSpacing = if (isPersian) 0.sp else 1.1.sp,
                fontWeight = FontWeight.Bold,
                color = MarsTokens.CopperBright.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Canvas(
            modifier = Modifier
                .width(width)
                .height(1.dp),
        ) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = if (isPersian) {
                        listOf(Color.Transparent, MarsTokens.CopperPrimary.copy(alpha = 0.18f), MarsTokens.CopperBright.copy(alpha = 0.55f))
                    } else {
                        listOf(MarsTokens.CopperBright.copy(alpha = 0.55f), MarsTokens.CopperPrimary.copy(alpha = 0.18f), Color.Transparent)
                    },
                ),
            )
        }
    }
}

/**
 * Compact owner-tinted chip for orbital platforms that have no moon artwork (Stanford).
 */
@Composable
private fun OrbitalPlatformChip(
    label: String,
    ownerColor: Color?,
    highlighted: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = when {
            ownerColor != null -> ownerColor.copy(alpha = if (isDark) 0.34f else 0.22f)
            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        },
        border = BorderStroke(
            width = if (highlighted || selected) 2.dp else 1.1.dp,
            color = when {
                highlighted || selected -> MarsTokens.CopperBright
                ownerColor != null -> ownerColor
                else -> MarsTokens.CopperPrimary.copy(alpha = 0.7f)
            },
        ),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(ownerColor ?: MarsTokens.DustMuted.copy(alpha = 0.45f))
                    .border(0.7.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(2.dp)),
            )
            Text(
                text = label,
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OrbitalMoonMedallion(
    style: OrbitalMoonStyle,
    hex: MarsHexSpace,
    name: String,
    role: String,
    designation: String,
    ownerPlayer: MarsPlayerState?,
    highlighted: Boolean,
    selected: Boolean,
    isPersian: Boolean,
    beaconPulse: Float,
    orbitSpin: Float,
    moonSize: Dp,
    onClickLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ownerColor = ownerPlayer?.let { Color(it.colorHex) }
    val accent = when (style) {
        OrbitalMoonStyle.PHOBOS -> MarsPalette.OrbitalPhobosAccent
        OrbitalMoonStyle.GANYMEDE -> MarsPalette.OrbitalGanymedeAccent
    }
    val hasColony = hex.tileType != null
    val ownerInitial = ownerPlayer?.name?.trim()?.firstOrNull()?.uppercaseChar()?.toString()
    val touchSize = if (moonSize < 48.dp) 48.dp else moonSize

    Box(
        modifier = modifier
            .size(touchSize)
            .clickable(role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)
            .semantics {
                contentDescription = buildString {
                    append(if (isPersian) "$name، $role، $designation." else "$name, $role, $designation.")
                    when {
                        ownerPlayer != null -> append(
                            if (isPersian) " مالک: ${ownerPlayer.name}." else " Owned by ${ownerPlayer.name}.",
                        )
                        highlighted -> append(
                            if (isPersian) " برای استقرار شهر ضربه بزنید." else " Tap to deploy a city.",
                        )
                        else -> append(
                            if (isPersian) " برای بررسی ضربه بزنید." else " Tap to inspect.",
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.size(moonSize)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val medallionRadius = size.minDimension * 0.5f
                val medallionCenter = center

                drawOrbitalMoonBezel(
                    center = medallionCenter,
                    radius = medallionRadius,
                    accent = accent,
                    ownerColor = ownerColor,
                    highlighted = highlighted,
                    selected = selected,
                    pulse = beaconPulse,
                    spin = orbitSpin,
                )

                val windowRadius = medallionRadius * 0.795f
                val windowClip = Path().apply {
                    addOval(
                        Rect(
                            left = medallionCenter.x - windowRadius,
                            top = medallionCenter.y - windowRadius,
                            right = medallionCenter.x + windowRadius,
                            bottom = medallionCenter.y + windowRadius,
                        ),
                    )
                }
                clipPath(windowClip) {
                    drawOrbitalMoonBackdrop(
                        center = medallionCenter,
                        radius = windowRadius,
                        accent = accent,
                    )
                    when (style) {
                        OrbitalMoonStyle.PHOBOS -> drawPhobosArtwork(
                            center = medallionCenter,
                            windowRadius = windowRadius,
                            hasColony = hasColony,
                            ownerColor = ownerColor,
                            glow = beaconPulse,
                        )
                        OrbitalMoonStyle.GANYMEDE -> drawGanymedeArtwork(
                            center = medallionCenter,
                            windowRadius = windowRadius,
                            hasColony = hasColony,
                            ownerColor = ownerColor,
                            glow = beaconPulse,
                        )
                    }
                }
            }

            if (ownerColor != null || highlighted) {
                val badgeSize = (moonSize.value * 0.30f).coerceIn(13f, 18f).dp
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 1.dp, y = 2.dp)
                        .size(badgeSize),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val badgeRadius = size.minDimension * 0.5f
                        val badgeCenter = center
                        val badgeFill = ownerColor ?: MarsTokens.CopperPrimary
                        drawCircle(color = MarsPalette.OrbitalBadgeBg, radius = badgeRadius, center = badgeCenter)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(badgeFill.copy(alpha = 0.96f), badgeFill.copy(alpha = 0.70f)),
                                center = badgeCenter,
                                radius = badgeRadius * 1.1f,
                            ),
                            radius = badgeRadius,
                            center = badgeCenter,
                        )
                        drawCircle(
                            color = MarsPalette.OrbitalBadgeRim.copy(alpha = 0.82f),
                            radius = badgeRadius,
                            center = badgeCenter,
                            style = Stroke(width = 0.9.dp.toPx()),
                        )
                        if (ownerColor == null) {
                            drawCircle(
                                color = MarsTokens.CopperBright.copy(alpha = 0.30f + 0.45f * beaconPulse),
                                radius = badgeRadius * 1.32f,
                                center = badgeCenter,
                                style = Stroke(width = 1.1.dp.toPx()),
                            )
                        }
                    }
                    Text(
                        text = ownerInitial ?: "+",
                        fontFamily = MarsTokens.monoFont(isPersian),
                        fontSize = (badgeSize.value * 0.50f).sp,
                        fontWeight = FontWeight.Black,
                        color = MarsPalette.OrbitalBadgeInk,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawOrbitalMoonBezel(
    center: Offset,
    radius: Float,
    accent: Color,
    ownerColor: Color?,
    highlighted: Boolean,
    selected: Boolean,
    pulse: Float,
    spin: Float,
) {
    val glowColor = ownerColor ?: accent
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                glowColor.copy(alpha = if (highlighted) 0.30f + 0.24f * pulse else 0.20f),
                Color.Transparent,
            ),
            center = center,
            radius = radius * 1.12f,
        ),
        radius = radius,
        center = center,
    )
    drawCircle(color = MarsPalette.OrbitalBezelShadow.copy(alpha = 0.96f), radius = radius * 0.995f, center = center)
    drawCircle(color = MarsPalette.OrbitalBezelRimDark, radius = radius * 0.952f, center = center)

    val bezelRadius = radius * 0.905f
    val bezelWidth = radius * 0.155f
    drawCircle(
        color = MarsPalette.OrbitalBezelTrack,
        radius = bezelRadius,
        center = center,
        style = Stroke(width = bezelWidth),
    )
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                MarsPalette.OrbitalBezelBronzeDark,
                MarsTokens.CopperBright,
                MarsPalette.OrbitalBezelBronzeMid,
                MarsPalette.OrbitalBezelGoldHighlight,
                MarsPalette.OrbitalBezelBronzeDeep,
                MarsTokens.CopperBright,
                MarsPalette.OrbitalBezelBronzeDark,
            ),
            center = center,
        ),
        radius = bezelRadius,
        center = center,
        style = Stroke(width = bezelWidth * 0.55f, cap = StrokeCap.Round),
    )
    rotate(spin, pivot = center) {
        drawArc(
            color = MarsPalette.OrbitalBezelSheen.copy(alpha = 0.44f),
            startAngle = -16f,
            sweepAngle = 54f,
            useCenter = false,
            topLeft = Offset(center.x - bezelRadius, center.y - bezelRadius),
            size = Size(bezelRadius * 2f, bezelRadius * 2f),
            style = Stroke(width = bezelWidth * 0.24f, cap = StrokeCap.Round),
        )
    }

    for (i in 0 until 12) {
        val angle = Math.toRadians((i * 30 - 90).toDouble())
        val outer = radius * 0.975f
        val inner = if (i % 3 == 0) radius * 0.885f else radius * 0.925f
        drawLine(
            color = if (i % 3 == 0) accent.copy(alpha = 0.80f) else MarsTokens.CopperBright.copy(alpha = 0.32f),
            start = Offset(center.x + cos(angle).toFloat() * inner, center.y + sin(angle).toFloat() * inner),
            end = Offset(center.x + cos(angle).toFloat() * outer, center.y + sin(angle).toFloat() * outer),
            strokeWidth = if (i % 3 == 0) (radius * 0.028f).coerceAtLeast(0.55f) else (radius * 0.018f).coerceAtLeast(0.35f),
            cap = StrokeCap.Round,
        )
    }

    drawCircle(color = MarsPalette.OrbitalViewportVoid.copy(alpha = 0.95f), radius = radius * 0.80f, center = center)
    drawCircle(
        color = accent.copy(alpha = 0.38f),
        radius = radius * 0.795f,
        center = center,
        style = Stroke(width = (radius * 0.02f).coerceAtLeast(0.5f)),
    )

    for (i in 0 until 4) {
        val angle = Math.toRadians((45.0 + i * 90.0))
        drawCircle(
            color = MarsPalette.OrbitalRivetGold.copy(alpha = 0.55f),
            radius = (radius * 0.022f).coerceAtLeast(0.45f),
            center = Offset(center.x + cos(angle).toFloat() * bezelRadius, center.y + sin(angle).toFloat() * bezelRadius),
        )
    }

    drawArc(
        color = accent.copy(alpha = 0.82f),
        startAngle = 56f,
        sweepAngle = 68f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.90f, center.y - radius * 0.90f),
        size = Size(radius * 1.80f, radius * 1.80f),
        style = Stroke(width = (radius * 0.055f).coerceAtLeast(0.8f), cap = StrokeCap.Round),
    )

    if (ownerColor != null) {
        drawCircle(
            color = ownerColor.copy(alpha = 0.24f),
            radius = radius * 0.855f,
            center = center,
            style = Stroke(width = radius * 0.12f),
        )
        drawCircle(
            color = ownerColor,
            radius = radius * 0.855f,
            center = center,
            style = Stroke(width = (radius * 0.045f).coerceAtLeast(1.2f)),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.30f),
            radius = radius * 0.855f,
            center = center,
            style = Stroke(width = 0.5.dp.toPx()),
        )
    }

    if (highlighted) {
        drawCircle(
            color = MarsTokens.CopperBright.copy(alpha = 0.30f + 0.45f * pulse),
            radius = radius * 0.975f,
            center = center,
            style = Stroke(width = (radius * 0.06f).coerceAtLeast(1.5f)),
        )
        drawCircle(
            color = MarsTokens.SolarCoronaAmber.copy(alpha = 0.25f + 0.40f * pulse),
            radius = radius * 0.862f,
            center = center,
            style = Stroke(width = 0.8.dp.toPx()),
        )
    }

    if (selected) {
        drawCircle(
            color = MarsPalette.OrbitalBadgeRim,
            radius = radius * 0.965f,
            center = center,
            style = Stroke(width = 1.6.dp.toPx()),
        )
    }
}

private fun DrawScope.drawOrbitalMoonBackdrop(
    center: Offset,
    radius: Float,
    accent: Color,
) {
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(MarsPalette.OrbitalSpaceTop, MarsPalette.OrbitalSpaceMid, MarsPalette.OrbitalSpaceEdge),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.34f),
            radius = radius * 1.55f,
        ),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(center.x + radius * 0.48f, center.y + radius * 0.52f),
            radius = radius * 1.15f,
        ),
        radius = radius,
        center = center,
    )
    ORBITAL_STAR_FIELD.forEach { (fx, fy) ->
        drawCircle(
            color = MarsPalette.OrbitalStarTint.copy(alpha = 0.30f + fy * 0.45f),
            radius = (radius * if (fy > 0.62f) 0.024f else 0.016f).coerceAtLeast(0.3f),
            center = Offset(
                center.x + (fx - 0.5f) * radius * 1.72f,
                center.y + (fy - 0.5f) * radius * 1.72f,
            ),
        )
    }
}

private fun DrawScope.drawPhobosArtwork(
    center: Offset,
    windowRadius: Float,
    hasColony: Boolean,
    ownerColor: Color?,
    glow: Float,
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(MarsPalette.PhobosHaloRust.copy(alpha = 0.30f), Color.Transparent),
            center = center,
            radius = windowRadius * 1.12f,
        ),
        radius = windowRadius * 1.12f,
        center = center,
    )

    val bodyCenter = Offset(center.x - windowRadius * 0.02f, center.y + windowRadius * 0.04f)
    val bodyRadius = windowRadius * 0.60f

    val lumpyLimb = Path()
    val limbPoints = 72
    for (i in 0 until limbPoints) {
        val angle = (2.0 * PI * i / limbPoints).toFloat()
        val wobble = 1f +
            0.075f * sin(3.0 * angle + 0.8).toFloat() +
            0.045f * cos(5.0 * angle + 2.1).toFloat() +
            0.028f * sin(8.0 * angle + 4.0).toFloat()
        val pointRadius = bodyRadius * wobble
        val x = bodyCenter.x + cos(angle) * pointRadius
        val y = bodyCenter.y + sin(angle) * pointRadius
        if (i == 0) lumpyLimb.moveTo(x, y) else lumpyLimb.lineTo(x, y)
    }
    lumpyLimb.close()

    drawPath(
        path = lumpyLimb,
        brush = Brush.radialGradient(
            colors = listOf(
                MarsPalette.PhobosRegolithLight,
                MarsPalette.PhobosRegolithMid,
                MarsPalette.PhobosRegolithDark,
                MarsPalette.PhobosRegolithShadow,
            ),
            center = Offset(bodyCenter.x - bodyRadius * 0.42f, bodyCenter.y - bodyRadius * 0.46f),
            radius = bodyRadius * 1.95f,
        ),
    )

    clipPath(lumpyLimb) {
        drawCircle(
            color = MarsPalette.PhobosHighlightDust.copy(alpha = 0.12f),
            radius = bodyRadius * 0.56f,
            center = Offset(bodyCenter.x - bodyRadius * 0.44f, bodyCenter.y - bodyRadius * 0.32f),
        )
        drawCircle(
            color = MarsPalette.PhobosShadowCrater.copy(alpha = 0.30f),
            radius = bodyRadius * 0.62f,
            center = Offset(bodyCenter.x + bodyRadius * 0.46f, bodyCenter.y + bodyRadius * 0.34f),
        )
        drawOval(
            color = MarsPalette.PhobosMareDust.copy(alpha = 0.26f),
            topLeft = Offset(bodyCenter.x - bodyRadius * 0.8f, bodyCenter.y + bodyRadius * 0.16f),
            size = Size(bodyRadius * 1.1f, bodyRadius * 0.5f),
        )

        val craters = listOf(
            Triple(0.34f, -0.06f, 0.34f),
            Triple(-0.30f, -0.34f, 0.16f),
            Triple(0.02f, -0.52f, 0.11f),
            Triple(0.55f, -0.34f, 0.10f),
            Triple(-0.12f, 0.18f, 0.14f),
            Triple(-0.48f, 0.20f, 0.09f),
            Triple(0.22f, 0.44f, 0.08f),
            Triple(-0.22f, 0.52f, 0.07f),
            Triple(0.58f, 0.16f, 0.06f),
        )
        craters.forEachIndexed { index, (fx, fy, fr) ->
            drawMoonCrater(
                center = Offset(
                    bodyCenter.x + fx * bodyRadius,
                    bodyCenter.y + fy * bodyRadius,
                ),
                radius = fr * bodyRadius,
                rimColor = MarsPalette.PhobosCraterRim,
                rimAlpha = (0.56f - index * 0.02f).coerceAtLeast(0.28f),
            )
        }

        val stickneyCenter = Offset(
            bodyCenter.x + bodyRadius * 0.34f,
            bodyCenter.y - bodyRadius * 0.06f,
        )
        val grooves = Path()
        for (i in 0 until 9) {
            val angle = -1.35f + i * 0.34f
            val start = Offset(
                stickneyCenter.x + cos(angle) * bodyRadius * 0.30f,
                stickneyCenter.y + sin(angle) * bodyRadius * 0.30f,
            )
            val end = Offset(
                stickneyCenter.x + cos(angle) * bodyRadius * 1.05f,
                stickneyCenter.y + sin(angle) * bodyRadius * 1.05f,
            )
            val bend = Offset(
                (start.x + end.x) * 0.5f + cos(angle + 1.57f) * bodyRadius * 0.08f,
                (start.y + end.y) * 0.5f + sin(angle + 1.57f) * bodyRadius * 0.08f,
            )
            grooves.moveTo(start.x, start.y)
            grooves.quadraticTo(bend.x, bend.y, end.x, end.y)
        }
        drawPath(
            path = grooves,
            color = MarsPalette.PhobosGrooveInk.copy(alpha = 0.34f),
            style = Stroke(width = (bodyRadius * 0.035f).coerceAtLeast(0.5f), cap = StrokeCap.Round),
        )

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    MarsPalette.PhobosTerminatorShadow.copy(alpha = 0.10f),
                    MarsPalette.PhobosTerminatorShadow.copy(alpha = 0.82f),
                ),
                start = Offset(bodyCenter.x - bodyRadius, bodyCenter.y - bodyRadius),
                end = Offset(bodyCenter.x + bodyRadius * 1.18f, bodyCenter.y + bodyRadius * 1.18f),
            ),
            topLeft = Offset(bodyCenter.x - bodyRadius * 1.3f, bodyCenter.y - bodyRadius * 1.3f),
            size = Size(bodyRadius * 2.6f, bodyRadius * 2.6f),
        )

        if (hasColony) {
            drawMoonColony(
                center = Offset(bodyCenter.x + bodyRadius * 0.16f, bodyCenter.y - bodyRadius * 0.28f),
                bodyRadius = bodyRadius,
                ownerColor = ownerColor ?: MarsPalette.Amber_FFE8A954,
                glow = glow,
            )
        }
    }

    drawPath(
        path = lumpyLimb,
        color = MarsPalette.PhobosLimbGlow.copy(alpha = 0.20f),
        style = Stroke(width = (windowRadius * 0.025f).coerceAtLeast(0.7f)),
    )
}

private fun DrawScope.drawGanymedeArtwork(
    center: Offset,
    windowRadius: Float,
    hasColony: Boolean,
    ownerColor: Color?,
    glow: Float,
) {
    // A warm Jovian crescent behind the icy moon anchors Ganymede in the Jupiter system.
    val jupiterCenter = Offset(center.x + windowRadius * 0.86f, center.y - windowRadius * 0.78f)
    val jupiterRadius = windowRadius * 0.92f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                MarsPalette.JupiterCream,
                MarsPalette.JupiterOchre,
                MarsPalette.JupiterUmber,
                MarsPalette.JupiterShadow,
            ),
            center = Offset(jupiterCenter.x - jupiterRadius * 0.30f, jupiterCenter.y - jupiterRadius * 0.34f),
            radius = jupiterRadius * 1.75f,
        ),
        radius = jupiterRadius,
        center = jupiterCenter,
    )
    val jupiterClip = Path().apply {
        addOval(
            Rect(
                left = jupiterCenter.x - jupiterRadius,
                top = jupiterCenter.y - jupiterRadius,
                right = jupiterCenter.x + jupiterRadius,
                bottom = jupiterCenter.y + jupiterRadius,
            ),
        )
    }
    clipPath(jupiterClip) {
        for (i in 0 until 5) {
            val bandTop = jupiterCenter.y - jupiterRadius * 0.82f + i * jupiterRadius * 0.34f
            drawRect(
                color = if (i % 2 == 0) {
                    MarsPalette.JupiterBandLight.copy(alpha = 0.40f)
                } else {
                    MarsPalette.JupiterBandDark.copy(alpha = 0.38f)
                },
                topLeft = Offset(jupiterCenter.x - jupiterRadius, bandTop),
                size = Size(jupiterRadius * 2f, jupiterRadius * (0.10f + i * 0.018f)),
            )
        }
        // Great Red Spot hint in the visible Jovian crescent
        drawOval(
            color = MarsPalette.JupiterRedSpot.copy(alpha = 0.52f),
            topLeft = Offset(
                jupiterCenter.x - jupiterRadius * 0.10f,
                jupiterCenter.y + jupiterRadius * 0.16f,
            ),
            size = Size(jupiterRadius * 0.52f, jupiterRadius * 0.24f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, MarsPalette.JupiterTerminator.copy(alpha = 0.55f)),
                center = Offset(jupiterCenter.x + jupiterRadius * 0.38f, jupiterCenter.y + jupiterRadius * 0.46f),
                radius = jupiterRadius * 1.25f,
            ),
            radius = jupiterRadius,
            center = jupiterCenter,
        )
    }
    drawCircle(
        color = MarsPalette.JupiterRimGlow.copy(alpha = 0.30f),
        radius = jupiterRadius,
        center = jupiterCenter,
        style = Stroke(width = 0.8.dp.toPx()),
    )

    val bodyCenter = Offset(center.x - windowRadius * 0.06f, center.y + windowRadius * 0.07f)
    val bodyRadius = windowRadius * 0.60f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(MarsPalette.GanymedeHaloIce.copy(alpha = 0.22f), Color.Transparent),
            center = bodyCenter,
            radius = bodyRadius * 1.55f,
        ),
        radius = bodyRadius * 1.55f,
        center = bodyCenter,
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                MarsPalette.GanymedeIceBright,
                MarsPalette.GanymedeIceMid,
                MarsPalette.GanymedeIceSlate,
                MarsPalette.GanymedeIceDeep,
            ),
            center = Offset(bodyCenter.x - bodyRadius * 0.38f, bodyCenter.y - bodyRadius * 0.42f),
            radius = bodyRadius * 1.85f,
        ),
        radius = bodyRadius,
        center = bodyCenter,
    )

    val bodyClip = Path().apply {
        addOval(
            Rect(
                left = bodyCenter.x - bodyRadius,
                top = bodyCenter.y - bodyRadius,
                right = bodyCenter.x + bodyRadius,
                bottom = bodyCenter.y + bodyRadius,
            ),
        )
    }
    clipPath(bodyClip) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.62f), Color.Transparent),
                center = Offset(bodyCenter.x - bodyRadius * 0.38f, bodyCenter.y - bodyRadius * 0.52f),
                radius = bodyRadius * 0.86f,
            ),
            radius = bodyRadius,
            center = bodyCenter,
        )

        val darkPatch = Path().apply {
            moveTo(bodyCenter.x - bodyRadius * 0.78f, bodyCenter.y - bodyRadius * 0.10f)
            lineTo(bodyCenter.x - bodyRadius * 0.30f, bodyCenter.y - bodyRadius * 0.42f)
            lineTo(bodyCenter.x + bodyRadius * 0.16f, bodyCenter.y - bodyRadius * 0.20f)
            lineTo(bodyCenter.x - bodyRadius * 0.06f, bodyCenter.y + bodyRadius * 0.22f)
            lineTo(bodyCenter.x - bodyRadius * 0.52f, bodyCenter.y + bodyRadius * 0.30f)
            close()
        }
        drawPath(darkPatch, color = MarsPalette.GanymedeDarkTerrain.copy(alpha = 0.30f))
        val brightPatch = Path().apply {
            moveTo(bodyCenter.x + bodyRadius * 0.05f, bodyCenter.y + bodyRadius * 0.52f)
            lineTo(bodyCenter.x + bodyRadius * 0.58f, bodyCenter.y + bodyRadius * 0.14f)
            lineTo(bodyCenter.x + bodyRadius * 0.82f, bodyCenter.y + bodyRadius * 0.42f)
            lineTo(bodyCenter.x + bodyRadius * 0.34f, bodyCenter.y + bodyRadius * 0.78f)
            close()
        }
        drawPath(brightPatch, color = MarsPalette.GanymedeBrightTerrain.copy(alpha = 0.30f))

        rotate(-18f, pivot = bodyCenter) {
            for (i in -5..5) {
                val lineY = bodyCenter.y + i * bodyRadius * 0.135f
                drawLine(
                    color = MarsPalette.GanymedeGrooveDark.copy(alpha = 0.34f),
                    start = Offset(bodyCenter.x - bodyRadius * 1.2f, lineY),
                    end = Offset(bodyCenter.x + bodyRadius * 1.2f, lineY + bodyRadius * 0.05f),
                    strokeWidth = (bodyRadius * 0.024f).coerceAtLeast(0.35f),
                )
                drawLine(
                    color = MarsPalette.GanymedeGrooveLight.copy(alpha = 0.34f),
                    start = Offset(bodyCenter.x - bodyRadius * 1.16f, lineY + bodyRadius * 0.038f),
                    end = Offset(bodyCenter.x + bodyRadius * 1.16f, lineY + bodyRadius * 0.088f),
                    strokeWidth = (bodyRadius * 0.012f).coerceAtLeast(0.25f),
                )
            }
        }

        val craters = listOf(
            Triple(-0.34f, -0.26f, 0.13f),
            Triple(0.10f, -0.42f, 0.08f),
            Triple(0.42f, 0.10f, 0.10f),
            Triple(-0.16f, 0.38f, 0.07f),
        )
        craters.forEach { (fx, fy, fr) ->
            drawMoonCrater(
                center = Offset(
                    bodyCenter.x + fx * bodyRadius,
                    bodyCenter.y + fy * bodyRadius,
                ),
                radius = fr * bodyRadius,
                rimColor = MarsPalette.GanymedeCraterRim,
                rimAlpha = 0.50f,
            )
        }

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    MarsPalette.GanymedeTerminator.copy(alpha = 0.10f),
                    MarsPalette.GanymedeTerminator.copy(alpha = 0.78f),
                ),
                start = Offset(bodyCenter.x - bodyRadius, bodyCenter.y - bodyRadius),
                end = Offset(bodyCenter.x + bodyRadius * 1.18f, bodyCenter.y + bodyRadius * 1.18f),
            ),
            topLeft = Offset(bodyCenter.x - bodyRadius * 1.3f, bodyCenter.y - bodyRadius * 1.3f),
            size = Size(bodyRadius * 2.6f, bodyRadius * 2.6f),
        )

        if (hasColony) {
            drawMoonColony(
                center = Offset(bodyCenter.x - bodyRadius * 0.18f, bodyCenter.y - bodyRadius * 0.34f),
                bodyRadius = bodyRadius,
                ownerColor = ownerColor ?: MarsPalette.OrbitalGanymedeAccent,
                glow = glow,
            )
        }
    }

    drawCircle(
        color = MarsPalette.GanymedeLimbIce.copy(alpha = 0.34f),
        radius = bodyRadius,
        center = bodyCenter,
        style = Stroke(width = (bodyRadius * 0.04f).coerceAtLeast(0.6f)),
    )
}

private fun DrawScope.drawMoonCrater(
    center: Offset,
    radius: Float,
    rimColor: Color,
    rimAlpha: Float,
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                MarsPalette.MoonCraterPitDark.copy(alpha = 0.74f),
                MarsPalette.MoonCraterPitMid.copy(alpha = 0.24f),
            ),
            center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f),
            radius = radius * 1.25f,
        ),
        radius = radius,
        center = center,
    )
    drawArc(
        color = rimColor.copy(alpha = rimAlpha),
        startAngle = 160f,
        sweepAngle = 128f,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = (radius * 0.20f).coerceAtLeast(0.45f), cap = StrokeCap.Round),
    )
    drawArc(
        color = MarsPalette.MoonCraterShadow.copy(alpha = 0.46f),
        startAngle = -20f,
        sweepAngle = 108f,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = (radius * 0.16f).coerceAtLeast(0.4f), cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawMoonColony(
    center: Offset,
    bodyRadius: Float,
    ownerColor: Color,
    glow: Float,
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                ownerColor.copy(alpha = 0.30f + 0.30f * glow),
                Color.Transparent,
            ),
            center = center,
            radius = bodyRadius * 0.46f,
        ),
        radius = bodyRadius * 0.46f,
        center = center,
    )

    val domeRadius = (bodyRadius * 0.16f).coerceAtLeast(1.1f)
    drawArc(
        color = MarsPalette.MoonColonyDome,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(center.x - domeRadius, center.y - domeRadius),
        size = Size(domeRadius * 2f, domeRadius * 2f),
    )
    drawLine(
        color = MarsPalette.OrbitalBezelTrack,
        start = Offset(center.x - domeRadius, center.y),
        end = Offset(center.x + domeRadius, center.y),
        strokeWidth = (bodyRadius * 0.05f).coerceAtLeast(0.5f),
    )
    drawLine(
        color = MarsPalette.MoonColonyDome,
        start = Offset(center.x, center.y - domeRadius),
        end = Offset(center.x, center.y - domeRadius * 2.05f),
        strokeWidth = (bodyRadius * 0.042f).coerceAtLeast(0.45f),
    )
    drawCircle(
        color = MarsPalette.MoonColonyBeaconGold.copy(alpha = 0.65f + 0.35f * glow),
        radius = (bodyRadius * 0.06f).coerceAtLeast(0.6f),
        center = Offset(center.x, center.y - domeRadius * 2.25f),
    )
    drawCircle(
        color = ownerColor,
        radius = (bodyRadius * 0.045f).coerceAtLeast(0.5f),
        center = Offset(center.x - domeRadius * 0.34f, center.y - domeRadius * 0.34f),
    )
    drawCircle(
        color = ownerColor,
        radius = (bodyRadius * 0.045f).coerceAtLeast(0.5f),
        center = Offset(center.x + domeRadius * 0.34f, center.y - domeRadius * 0.34f),
    )
}

@Composable
private fun MapToolCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MarsTokens.CopperPrimary.copy(alpha = 0.7f)),
        shadowElevation = 3.dp,
        modifier = modifier.size(48.dp),
    ) {
        IconButton(onClick = onClick, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = MarsTokens.uiAccentGold,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun DrawScope.drawTharsisHex(
    hex: MarsHexSpace,
    center: Offset,
    radius: Float,
    ownerColor: Color?,
    isHighlighted: Boolean,
    isSelected: Boolean,
    beaconPulse: Float,
) {
    val hexPath = buildPointyHexPath(center, radius)

    // 1. Authentic Board Game Hex Fill:
    //    - Placed Tiles: Rich tactile cardboard tile artwork
    //    - Unoccupied Land: Translucent so the real Mars satellite terrain shows right through!
    //    - Ocean Reserved: Translucent cerulean water hex overlay
    val baseFill = when {
        hex.isOceanTile -> Brush.radialGradient(
            colors = listOf(MarsPalette.Teal_FF56C9FF, MarsTokens.OceanCerulean, MarsPalette.Cobalt_FF0E4473),
            center = Offset(center.x - radius * 0.15f, center.y - radius * 0.15f),
            radius = radius * 1.2f,
        )
        hex.isGreeneryTile -> Brush.radialGradient(
            colors = listOf(MarsPalette.Emerald_FF6AE896, MarsPalette.Emerald_FF289652, MarsPalette.Jade_FF14522D),
            center = Offset(center.x - radius * 0.12f, center.y - radius * 0.12f),
            radius = radius * 1.2f,
        )
        hex.isCityTile -> Brush.radialGradient(
            colors = listOf(MarsPalette.Ivory_FFE3EAF4, MarsPalette.Cobalt_FF7B8B9E, MarsPalette.Navy_FF2E3A48),
            center = center,
            radius = radius * 1.2f,
        )
        hex.tileType != null -> Brush.radialGradient(
            colors = listOf(MarsPalette.Amber_FFE8A954, MarsPalette.Amber_FF9C5427, MarsPalette.Amber_FF42200E),
            center = center,
            radius = radius * 1.2f,
        )
        hex.isOceanReserved -> Brush.radialGradient(
            colors = listOf(MarsPalette.Cobalt_FF2494E0.copy(alpha = 0.56f), MarsPalette.Cobalt_FF0E4A7A.copy(alpha = 0.62f)),
            center = center,
            radius = radius * 1.15f,
        )
        hex.isNoctisReserved -> Brush.radialGradient(
            colors = listOf(MarsPalette.Rose_FF8C3D64.copy(alpha = 0.54f), MarsPalette.Rose_FF3E182B.copy(alpha = 0.58f)),
            center = center,
            radius = radius * 1.15f,
        )
        hex.isVolcanic -> Brush.radialGradient(
            colors = listOf(MarsPalette.Crimson_FFD94B24.copy(alpha = 0.28f), MarsPalette.Mahogany_FF5C180B.copy(alpha = 0.30f)),
            center = center,
            radius = radius * 1.15f,
        )
        else -> Brush.radialGradient(
            colors = listOf(MarsPalette.Mahogany_FF4F1D0E.copy(alpha = 0.12f), MarsPalette.Mahogany_FF2A0D06.copy(alpha = 0.20f)),
            center = center,
            radius = radius * 1.15f,
        )
    }

    drawPath(path = hexPath, brush = baseFill)

    // 2. Tile-Specific Board Game Artwork
    when (hex.tileType) {
        MarsTileType.OCEAN -> {
            val w = radius * 0.46f
            val strokeW = (radius * 0.10f).coerceAtLeast(1.5f)
            drawLine(
                color = Color.White.copy(alpha = 0.78f),
                start = Offset(center.x - w, center.y - radius * 0.22f),
                end = Offset(center.x + w, center.y - radius * 0.22f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color.White.copy(alpha = 0.60f),
                start = Offset(center.x - w * 0.78f, center.y + radius * 0.04f),
                end = Offset(center.x + w * 0.78f, center.y + radius * 0.04f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color.White.copy(alpha = 0.44f),
                start = Offset(center.x - w * 0.48f, center.y + radius * 0.28f),
                end = Offset(center.x + w * 0.48f, center.y + radius * 0.28f),
                strokeWidth = strokeW * 0.85f,
                cap = StrokeCap.Round,
            )
        }
        MarsTileType.GREENERY -> {
            drawCircle(
                color = MarsPalette.Emerald_FFC8FFDC.copy(alpha = 0.30f),
                radius = radius * 0.54f,
                center = center,
            )
            drawCircle(
                color = MarsPalette.Jade_FF155C30,
                radius = radius * 0.25f,
                center = Offset(center.x - radius * 0.20f, center.y + radius * 0.10f),
            )
            drawCircle(
                color = MarsPalette.Emerald_FF217A42,
                radius = radius * 0.26f,
                center = Offset(center.x + radius * 0.18f, center.y + radius * 0.08f),
            )
            drawCircle(
                color = MarsPalette.Emerald_FF4AD97C,
                radius = radius * 0.25f,
                center = Offset(center.x, center.y - radius * 0.16f),
            )
        }
        MarsTileType.CITY, MarsTileType.CAPITAL -> {
            val isCap = hex.tileType == MarsTileType.CAPITAL
            val domeColor = if (isCap) MarsTokens.CopperBright else MarsPalette.Ivory_FFF0F5FB
            drawCircle(color = MarsPalette.Navy_FF1E2733, radius = radius * 0.48f, center = center)
            drawCircle(color = domeColor, radius = radius * 0.37f, center = center)
            drawCircle(
                color = MarsPalette.Navy_FF243140,
                radius = radius * 0.20f,
                center = center,
                style = Stroke(width = (radius * 0.08f).coerceAtLeast(1.2f)),
            )
            if (isCap) {
                drawCircle(color = MarsTokens.TrAmber, radius = radius * 0.14f, center = center)
            }
        }
        MarsTileType.NUCLEAR_ZONE -> {
            drawCircle(color = MarsPalette.Gold_FFFFD54F, radius = radius * 0.40f, center = center)
            drawCircle(color = MarsPalette.Amber_FF1A120E, radius = radius * 0.17f, center = center)
        }
        MarsTileType.LAVA_FLOWS -> {
            drawCircle(color = MarsPalette.Crimson_FFFF5722, radius = radius * 0.44f, center = center)
            drawCircle(color = MarsPalette.Gold_FFFFCA28, radius = radius * 0.22f, center = center)
        }
        null -> {
            if (hex.isOceanReserved) {
                val w = radius * 0.36f
                drawLine(
                    color = MarsPalette.Teal_FFA2E2FF.copy(alpha = 0.85f),
                    start = Offset(center.x - w, center.y + radius * 0.35f),
                    end = Offset(center.x + w, center.y + radius * 0.35f),
                    strokeWidth = (radius * 0.08f).coerceAtLeast(1.2f),
                    cap = StrokeCap.Round,
                )
            }
            if (hex.isVolcanic) {
                drawCircle(
                    color = MarsTokens.TempCoral.copy(alpha = 0.72f),
                    radius = radius * 0.48f,
                    center = center,
                    style = Stroke(
                        width = (radius * 0.08f).coerceAtLeast(1.2f),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f),
                    ),
                )
            }
            if (hex.isNoctisReserved) {
                drawCircle(
                    color = MarsTokens.CopperBright.copy(alpha = 0.88f),
                    radius = radius * 0.44f,
                    center = center,
                    style = Stroke(width = (radius * 0.10f).coerceAtLeast(1.4f)),
                )
            }
            drawOfficialHexBonusCubes(hex.bonuses, center, radius)
        }
        else -> {
            val d = radius * 0.36f
            val diamond = Path().apply {
                moveTo(center.x, center.y - d)
                lineTo(center.x + d, center.y)
                lineTo(center.x, center.y + d)
                lineTo(center.x - d, center.y)
                close()
            }
            drawPath(diamond, color = MarsTokens.CopperBright.copy(alpha = 0.94f))
        }
    }

    // 3. Physical Board-Game Acrylic Player-Color Ownership Cube + Inner Ring
    if (ownerColor != null) {
        val innerHex = buildPointyHexPath(center, radius * 0.82f)
        drawPath(
            path = innerHex,
            color = ownerColor,
            style = Stroke(width = (radius * 0.14f).coerceAtLeast(2.0f)),
        )
        // Acrylic square marker cube (bottom-right of tile just like physical player cubes)
        val cubeSize = (radius * 0.42f).coerceAtLeast(5.5f)
        val cubeTopLeft = Offset(center.x + radius * 0.16f, center.y + radius * 0.16f)
        drawRoundRect(
            color = MarsPalette.Sepia_FF0E0A08,
            topLeft = Offset(cubeTopLeft.x - 1.2f, cubeTopLeft.y - 1.2f),
            size = Size(cubeSize + 2.4f, cubeSize + 2.4f),
            cornerRadius = CornerRadius(2.5f, 2.5f),
        )
        drawRoundRect(
            color = ownerColor,
            topLeft = cubeTopLeft,
            size = Size(cubeSize, cubeSize),
            cornerRadius = CornerRadius(2f, 2f),
        )
        // Gloss highlight on top edge of acrylic cube
        drawRect(
            color = Color.White.copy(alpha = 0.45f),
            topLeft = Offset(cubeTopLeft.x + 1.2f, cubeTopLeft.y + 1.2f),
            size = Size(cubeSize - 2.4f, cubeSize * 0.26f),
        )
    }

    // 4. Crisp Board-Game Hex Outline & Pulsing Valid Target Beacon
    val strokeColor = when {
        isSelected -> Color.White
        isHighlighted -> MarsTokens.CopperBright.copy(alpha = beaconPulse)
        hex.isOceanReserved && hex.isEmpty -> MarsPalette.Cobalt_FF7FD3FF.copy(alpha = 0.92f)
        hex.isNoctisReserved && hex.isEmpty -> MarsTokens.CopperBright.copy(alpha = 0.92f)
        hex.tileType != null -> MarsPalette.Amber_FF1A100B.copy(alpha = 0.95f)
        else -> MarsPalette.Sepia_FFF7E4CE.copy(alpha = 0.48f)
    }
    val strokeWidth = when {
        isSelected -> 2.8.dp.toPx()
        isHighlighted -> 2.6.dp.toPx()
        hex.isOceanReserved && hex.isEmpty -> 1.5.dp.toPx()
        hex.tileType != null -> 1.4.dp.toPx()
        else -> 0.95.dp.toPx()
    }
    drawPath(path = hexPath, color = strokeColor, style = Stroke(width = strokeWidth))

    if (isHighlighted) {
        drawPath(
            path = hexPath,
            color = MarsTokens.CopperBright.copy(alpha = 0.30f * beaconPulse),
        )
    }
}

/**
 * Authentic physical Terraforming Mars placement bonus icons directly on empty board hexes:
 * - STEEL: Brown beveled square with dark hammer
 * - TITANIUM: Pitch-black beveled square with gold 8-point star
 * - PLANT: Lush green beveled square with dark leaf
 * - CARD: Crisp ivory project card with copper header bar
 */
private fun DrawScope.drawOfficialHexBonusCubes(
    bonuses: List<HexBonus>,
    center: Offset,
    radius: Float,
) {
    if (bonuses.isEmpty()) return
    val cube = (radius * 0.42f).coerceAtLeast(5.4f)
    val spacing = cube * 1.14f
    val startX = center.x - ((bonuses.size - 1) * spacing) / 2f

    bonuses.forEachIndexed { idx, bonus ->
        val c = Offset(startX + idx * spacing, center.y)
        val half = cube / 2f
        when (bonus) {
            HexBonus.STEEL -> {
                drawRoundRect(
                    color = MarsPalette.Amber_FF1E1007,
                    topLeft = Offset(c.x - half - 1f, c.y - half - 1f),
                    size = Size(cube + 2f, cube + 2f),
                    cornerRadius = CornerRadius(2.5f, 2.5f),
                )
                drawRoundRect(
                    color = MarsPalette.Amber_FF9E5D30,
                    topLeft = Offset(c.x - half, c.y - half),
                    size = Size(cube, cube),
                    cornerRadius = CornerRadius(2f, 2f),
                )
                // Mini hammer
                drawRect(
                    color = MarsPalette.Amber_FF281307,
                    topLeft = Offset(c.x - half * 0.56f, c.y - half * 0.50f),
                    size = Size(cube * 0.56f, cube * 0.22f),
                )
                drawRect(
                    color = MarsPalette.Amber_FF281307,
                    topLeft = Offset(c.x - half * 0.16f, c.y - half * 0.28f),
                    size = Size(cube * 0.16f, cube * 0.48f),
                )
            }
            HexBonus.TITANIUM -> {
                drawRoundRect(
                    color = MarsPalette.Navy_FF4A4E59,
                    topLeft = Offset(c.x - half - 1f, c.y - half - 1f),
                    size = Size(cube + 2f, cube + 2f),
                    cornerRadius = CornerRadius(2.5f, 2.5f),
                )
                drawRoundRect(
                    color = MarsPalette.Navy_FF10131A,
                    topLeft = Offset(c.x - half, c.y - half),
                    size = Size(cube, cube),
                    cornerRadius = CornerRadius(2f, 2f),
                )
                // Bright gold 8-point star
                val star = Path()
                for (i in 0 until 16) {
                    val r = if (i % 2 == 0) half * 0.72f else half * 0.28f
                    val a = (PI / 8.0) * i - PI / 2.0
                    val px = c.x + r * cos(a).toFloat()
                    val py = c.y + r * sin(a).toFloat()
                    if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                }
                star.close()
                drawPath(star, color = MarsPalette.Gold_FFFAD048)
            }
            HexBonus.PLANT -> {
                drawRoundRect(
                    color = MarsPalette.Jade_FF0D2E15,
                    topLeft = Offset(c.x - half - 1f, c.y - half - 1f),
                    size = Size(cube + 2f, cube + 2f),
                    cornerRadius = CornerRadius(2.5f, 2.5f),
                )
                drawRoundRect(
                    color = MarsPalette.Emerald_FF39B858,
                    topLeft = Offset(c.x - half, c.y - half),
                    size = Size(cube, cube),
                    cornerRadius = CornerRadius(2f, 2f),
                )
                val leaf = Path().apply {
                    moveTo(c.x, c.y - half * 0.56f)
                    quadraticTo(c.x + half * 0.54f, c.y - half * 0.08f, c.x, c.y + half * 0.50f)
                    quadraticTo(c.x - half * 0.54f, c.y - half * 0.08f, c.x, c.y - half * 0.56f)
                    close()
                }
                drawPath(leaf, color = MarsPalette.Jade_FF0D3816)
            }
            HexBonus.CARD -> {
                val cw = cube * 0.86f
                val ch = cube * 1.10f
                drawRoundRect(
                    color = MarsPalette.Navy_FF141820,
                    topLeft = Offset(c.x - cw / 2f - 1f, c.y - ch / 2f - 1f),
                    size = Size(cw + 2f, ch + 2f),
                    cornerRadius = CornerRadius(2.5f, 2.5f),
                )
                drawRoundRect(
                    color = MarsPalette.Ivory_FFF0ECE3,
                    topLeft = Offset(c.x - cw / 2f, c.y - ch / 2f),
                    size = Size(cw, ch),
                    cornerRadius = CornerRadius(2f, 2f),
                )
                drawRect(
                    color = MarsTokens.CopperPrimary,
                    topLeft = Offset(c.x - cw / 2f, c.y - ch / 2f),
                    size = Size(cw, ch * 0.28f),
                )
            }
        }
    }
}

private fun buildPointyHexPath(center: Offset, radius: Float): Path {
    val path = Path()
    for (i in 0..5) {
        val angleRad = PI / 180.0 * (60.0 * i - 30.0)
        val x = center.x + radius * cos(angleRad).toFloat()
        val y = center.y + radius * sin(angleRad).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
