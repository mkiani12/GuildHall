package com.example.games.powergrid.ui.components

import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.PowerGridPalette
import com.example.core.theme.rememberGuildCanvasTypefaces
import com.example.core.ui.rememberAsyncDrawableBitmap
import com.example.games.powergrid.engine.PowerGridBuildOption
import com.example.games.powergrid.engine.PowerGridMapGraph
import com.example.games.powergrid.model.PowerGridBuildEvent
import com.example.games.powergrid.model.PowerGridCity
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.ui.PowerGridStrings
import com.example.games.powergrid.ui.theme.PowerGridTokens
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

import com.example.games.powergrid.model.PowerGridMap

private const val SHEET_W = 1000f
private const val SHEET_H = 700f
private const val MAP_LEFT = 40f
private const val MAP_TOP = 40f
private const val MAP_W = 920f
private const val MAP_H = 620f
private const val NODE_RADIUS = 15.5f
private const val MIN_ZOOM = 1f
private const val MAX_ZOOM = 3f

private data class LabelBox(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    fun overlaps(other: LabelBox): Boolean =
        left < other.right && right > other.left && top < other.bottom && bottom > other.top

    fun overlapsCircle(center: Offset, radius: Float): Boolean {
        val cx = center.x.coerceIn(left, right)
        val cy = center.y.coerceIn(top, bottom)
        return hypot((center.x - cx).toDouble(), (center.y - cy).toDouble()) < radius
    }
}

private fun reservedRectsForMap(map: PowerGridMap): List<LabelBox> = when (map) {
    PowerGridMap.USA -> listOf(
        LabelBox(692f, 14f, 984f, 98f), // Top-right title cartouche over Atlantic/Canada margin
        LabelBox(18f, 578f, 146f, 686f), // Bottom-left compass rose over Pacific Ocean
    )
    else -> listOf(
        LabelBox(18f, 16f, 304f, 98f), // Top-left title cartouche over North Sea
        LabelBox(856f, 560f, 984f, 684f), // Bottom-right compass rose
    )
}

private val BOARD_RESERVED_RECTS: List<LabelBox> = reservedRectsForMap(PowerGridMap.GERMANY)

private fun cityLogical(city: PowerGridCity): Offset =
    Offset(MAP_LEFT + city.x * MAP_W, MAP_TOP + city.y * MAP_H)

private fun labelWidth(text: String, charWidth: Float = 9.2f, pad: Float = 16f): Float =
    text.length * charWidth + pad

private fun cross(o: Offset, a: Offset, b: Offset): Float =
    (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)

private fun convexHull(points: List<Offset>): List<Offset> {
    if (points.size <= 2) return points
    val sorted = points.sortedWith(compareBy<Offset> { it.x }.thenBy { it.y })
    val lower = mutableListOf<Offset>()
    for (p in sorted) {
        while (lower.size >= 2 && cross(lower[lower.size - 2], lower.last(), p) <= 0f) lower.removeAt(lower.lastIndex)
        lower += p
    }
    val upper = mutableListOf<Offset>()
    for (p in sorted.asReversed()) {
        while (upper.size >= 2 && cross(upper[upper.size - 2], upper.last(), p) <= 0f) upper.removeAt(upper.lastIndex)
        upper += p
    }
    return lower.dropLast(1) + upper.dropLast(1)
}

private fun expandHull(hull: List<Offset>, pad: Float): List<Offset> {
    if (hull.isEmpty()) return hull
    val cx = hull.sumOf { it.x.toDouble() }.toFloat() / hull.size
    val cy = hull.sumOf { it.y.toDouble() }.toFloat() / hull.size
    return hull.map { p ->
        val dx = p.x - cx
        val dy = p.y - cy
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(0.001f)
        Offset(p.x + dx / len * pad, p.y + dy / len * pad)
    }
}

private fun polylinePath(points: List<Offset>): Path = Path().apply {
    if (points.isEmpty()) return@apply
    moveTo(points.first().x, points.first().y)
    points.drop(1).forEach { lineTo(it.x, it.y) }
}

private data class RegionLayout(
    val regionIndex: Int,
    val label: String,
    val rect: LabelBox,
    val hull: List<Offset>,
)

private fun hullToClosedPath(hull: List<Offset>): Path = Path().apply {
    moveTo(hull.first().x, hull.first().y)
    hull.drop(1).forEach { lineTo(it.x, it.y) }
    close()
}

private fun buildInactiveRegionVeilPath(
    regionLayouts: List<RegionLayout>,
    activeRegions: Set<Int>,
): Path? {
    if (activeRegions.isEmpty()) return null
    var inactiveUnion: Path? = null
    var activeUnion: Path? = null
    regionLayouts.forEach { layout ->
        if (layout.hull.size < 3) return@forEach
        val hullPath = hullToClosedPath(layout.hull)
        if (layout.regionIndex in activeRegions) {
            activeUnion = activeUnion?.let { Path.combine(PathOperation.Union, it, hullPath) } ?: hullPath
        } else {
            inactiveUnion = inactiveUnion?.let { Path.combine(PathOperation.Union, it, hullPath) } ?: hullPath
        }
    }
    val rawInactive = inactiveUnion ?: return null
    return activeUnion?.let { active ->
        Path.combine(PathOperation.Difference, rawInactive, active)
    } ?: rawInactive
}

internal fun buildInactiveRegionVeilPathForMap(
    graph: PowerGridMapGraph,
    activeRegions: Set<Int>,
): Path? {
    val layouts = computeRegionLayouts(graph, PowerGridStrings(false), BOARD_RESERVED_RECTS)
    return buildInactiveRegionVeilPath(layouts, activeRegions)
}

private fun computeRegionLayouts(
    graph: PowerGridMapGraph,
    strings: PowerGridStrings,
    reserved: List<LabelBox>,
): List<RegionLayout> {
    val nodes = graph.cities.associate { it.id to cityLogical(it) }
    val occupied = reserved.toMutableList()
    val result = mutableListOf<RegionLayout>()
    graph.spec.regions.forEach { region ->
        val points = graph.cities.filter { it.regionIndex == region.index }.map { cityLogical(it) }
        if (points.isEmpty()) return@forEach
        val hull = expandHull(convexHull(points), 42f)
        val label = if (strings.isPersian) region.nameFa else region.nameEn
        val w = labelWidth(label, 10.4f, 22f)
        val h = 27f
        val centroid = Offset(
            points.sumOf { it.x.toDouble() }.toFloat() / points.size,
            points.sumOf { it.y.toDouble() }.toFloat() / points.size,
        )
        val top = hull.minByOrNull { it.y } ?: centroid
        val candidates = listOf(
            Offset(top.x, top.y - h / 2f - 10f),
            Offset(top.x + w / 2f + 26f, top.y + 4f),
            Offset(top.x - w / 2f - 26f, top.y + 4f),
            Offset(centroid.x, centroid.y - 70f),
            Offset(centroid.x, centroid.y + 70f),
            Offset(hull.maxByOrNull { it.x }?.x ?: centroid.x, centroid.y),
            Offset(hull.minByOrNull { it.x }?.x ?: centroid.x, centroid.y),
        )
        var best = candidates.first()
        var bestScore = Int.MAX_VALUE
        for (center in candidates) {
            val rect = LabelBox(center.x - w / 2f, center.y - h / 2f, center.x + w / 2f, center.y + h / 2f)
            var score = 0
            if (rect.left < 8f || rect.right > SHEET_W - 8f || rect.top < 8f || rect.bottom > SHEET_H - 8f) score += 50
            for (o in occupied) if (rect.overlaps(o)) score += 40
            for ((_, node) in nodes) if (rect.overlapsCircle(node, NODE_RADIUS + 10f)) score += 18
            if (score < bestScore) {
                bestScore = score
                best = center
            }
            if (score == 0) break
        }
        val rect = LabelBox(best.x - w / 2f, best.y - h / 2f, best.x + w / 2f, best.y + h / 2f)
        occupied += rect
        result += RegionLayout(region.index, label, rect, hull)
    }
    return result
}

private fun computeCityLabelCenters(
    graph: PowerGridMapGraph,
    regionLayouts: List<RegionLayout>,
    reserved: List<LabelBox>,
): Map<String, Offset> {
    val nodes = graph.cities.associate { it.id to cityLogical(it) }
    val costMidpoints = graph.edges.mapNotNull { edge ->
        val a = graph.cityById[edge.a] ?: return@mapNotNull null
        val b = graph.cityById[edge.b] ?: return@mapNotNull null
        val pa = cityLogical(a)
        val pb = cityLogical(b)
        Offset((pa.x + pb.x) / 2f, (pa.y + pb.y) / 2f)
    }
    val occupied = (reserved + regionLayouts.map { it.rect }).toMutableList()
    val placed = mutableMapOf<String, Offset>()
    val order = graph.cities.sortedWith(compareBy<PowerGridCity> { it.y }.thenBy { it.x })
    for (city in order) {
        val node = nodes.getValue(city.id)
        val w = labelWidth(city.name)
        val h = 21f
        val halfW = w / 2f
        val halfH = h / 2f
        val rings = listOf(22f, 40f, 62f, 90f, 124f, 164f)
        val angles = (0 until 16).map { Math.toRadians((it * 22.5).toDouble()) }
        var best = node + Offset(NODE_RADIUS + 8f + halfW, 0f)
        var bestScore = Int.MAX_VALUE
        for (ring in rings) {
            for (angle in angles) {
                val cx = cos(angle).toFloat()
                val cy = sin(angle).toFloat()
                val center = Offset(
                    node.x + cx * (ring + halfW),
                    node.y + cy * (ring + halfH),
                )
                val rect = LabelBox(center.x - halfW, center.y - halfH, center.x + halfW, center.y + halfH)
                var score = 0
                if (rect.left < 8f || rect.right > SHEET_W - 8f || rect.top < 8f || rect.bottom > SHEET_H - 8f) score += 220
                for (other in occupied) if (rect.overlaps(other)) score += 70
                for ((_, otherNode) in nodes) {
                    if (otherNode == node) continue
                    if (rect.overlapsCircle(otherNode, NODE_RADIUS + 8f)) score += 26
                }
                for (mid in costMidpoints) if (rect.overlapsCircle(mid, 14f)) score += 14
                score += (ring / 38f).toInt()
                if (score < bestScore) {
                    bestScore = score
                    best = center
                }
            }
        }
        placed[city.id] = best
        occupied += LabelBox(best.x - halfW, best.y - halfH, best.x + halfW, best.y + halfH)
    }
    return placed
}

/**
 * Illustrated, zoomable Germany board: high-resolution cartographic map asset (paper, terrain,
 * rivers, region washes, Germany outline, compass) plus crisp Compose overlays for copper busbars,
 * cost plaques, 3-socket city lugs, networks, cheapest-path preview, labels, title and camera controls.
 */
@Composable
fun PowerGridGermanyBoardCanvas(
    state: PowerGridMatchState,
    strings: PowerGridStrings,
    modifier: Modifier = Modifier,
    viewerPlayerId: String? = null,
    selectedCityId: String? = null,
    previewOption: PowerGridBuildOption? = null,
    animationsEnabled: Boolean = true,
    onCityClick: ((String) -> Unit)? = null,
    onBoardBottomContent: (@Composable () -> Unit)? = null,
) {
    val graph = remember(state.map) { PowerGridMapGraph.forMap(state.map) }
    val typefaces = rememberGuildCanvasTypefaces(strings.isPersian)
    val mapResId = remember(state.map) {
        when (state.map) {
            PowerGridMap.USA -> R.drawable.img_powergrid_usa_map
            else -> R.drawable.img_powergrid_germany_map
        }
    }
    val mapBitmap = rememberAsyncDrawableBitmap(
        resId = mapResId,
        reqWidthPx = 1400,
        reqHeightPx = 980,
    )
    val haptics = rememberBoardHaptics()
    val inspection = LocalInspectionMode.current
    val density = LocalDensity.current
    val hasActiveFlow = animationsEnabled && !inspection && (
        previewOption?.legal == true ||
            state.players.any { it.cities.size >= 2 } ||
            (state.lastBuildEvent?.pathCityIds?.size ?: 0) >= 2
        )
    val flowPhase = if (hasActiveFlow) {
        val transition = rememberInfiniteTransition(label = "powergrid_germany_flow")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 2100, easing = LinearEasing)),
            label = "germany_flow_phase",
        ).value
    } else {
        0f
    }
    var zoom by remember(state.matchId) { mutableStateOf(1f) }
    var pan by remember(state.matchId) { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val viewer = remember(viewerPlayerId, state.players) {
        viewerPlayerId?.let { id -> state.players.firstOrNull { it.id == id } }
    }
    val buildProgress = remember(state.matchId) { Animatable(1f) }
    var lastAnimatedBuild by remember(state.matchId) { mutableStateOf<PowerGridBuildEvent?>(null) }
    LaunchedEffect(state.actionCounter, state.lastBuildEvent, animationsEnabled) {
        val event = state.lastBuildEvent
        if (event == null) return@LaunchedEffect
        if (!animationsEnabled || inspection) {
            lastAnimatedBuild = event
            buildProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (event != lastAnimatedBuild) {
            lastAnimatedBuild = event
            buildProgress.snapTo(0f)
            buildProgress.animateTo(1f, tween(durationMillis = 700, easing = LinearEasing))
        }
    }

    val reservedRects = remember(state.map) { reservedRectsForMap(state.map) }
    val regionLayouts = remember(graph, strings.isPersian, reservedRects) {
        computeRegionLayouts(graph, strings, reservedRects)
    }
    val inactiveVeilPath = remember(regionLayouts, state.activeRegionIndices) {
        buildInactiveRegionVeilPath(regionLayouts, state.activeRegionIndices)
    }
    val cityLabels = remember(graph, regionLayouts, reservedRects) {
        computeCityLabelCenters(graph, regionLayouts, reservedRects)
    }

    fun baseScale(width: Float, height: Float): Float = min(width / SHEET_W, height / SHEET_H)

    fun contentOffset(width: Float, height: Float, z: Float, p: Offset): Offset {
        val scale = baseScale(width, height) * z
        return Offset((width - SHEET_W * scale) / 2f + p.x, (height - SHEET_H * scale) / 2f + p.y)
    }

    fun clampPan(candidate: Offset, z: Float, width: Float, height: Float): Offset {
        val scale = baseScale(width, height) * z
        val maxX = max(0f, (SHEET_W * scale - width) / 2f)
        val maxY = max(0f, (SHEET_H * scale - height) / 2f)
        return Offset(candidate.x.coerceIn(-maxX, maxX), candidate.y.coerceIn(-maxY, maxY))
    }

    fun zoomBy(factor: Float) {
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()
        if (w <= 0f || h <= 0f) return
        val next = (zoom * factor).coerceIn(MIN_ZOOM, MAX_ZOOM)
        if (next > zoom) haptics.blockZoomIn() else if (next < zoom) haptics.blockZoomOut()
        pan = if (next <= MIN_ZOOM + 0.001f) Offset.Zero else clampPan(pan, next, w, h)
        zoom = next
    }

    val gestureModifier = Modifier
        .pointerInput(state.matchId, canvasSize) {
            detectTransformGestures { centroid, panChange, zoomChange, _ ->
                val w = size.width.toFloat()
                val h = size.height.toFloat()
                if (w <= 0f || h <= 0f) return@detectTransformGestures
                val oldZoom = zoom
                val newZoom = (oldZoom * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
                val oldScale = baseScale(w, h) * oldZoom
                val newScale = baseScale(w, h) * newZoom
                val oldOffset = contentOffset(w, h, oldZoom, pan)
                val logicalFocus = Offset((centroid.x - oldOffset.x) / oldScale, (centroid.y - oldOffset.y) / oldScale)
                val newBase = Offset((w - SHEET_W * newScale) / 2f, (h - SHEET_H * newScale) / 2f)
                val newOffset = Offset(
                    centroid.x - logicalFocus.x * newScale + panChange.x,
                    centroid.y - logicalFocus.y * newScale + panChange.y,
                )
                pan = if (newZoom <= MIN_ZOOM + 0.001f) Offset.Zero else clampPan(newOffset - newBase, newZoom, w, h)
                zoom = newZoom
            }
        }
        .then(
            if (onCityClick != null) {
                Modifier.pointerInput(graph, state.matchId, onCityClick) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (zoom > MIN_ZOOM + 0.001f || pan != Offset.Zero) haptics.blockZoomOut()
                            zoom = MIN_ZOOM
                            pan = Offset.Zero
                        },
                        onTap = { tap ->
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            if (w <= 0f || h <= 0f) return@detectTapGestures
                            val scale = baseScale(w, h) * zoom
                            val offset = contentOffset(w, h, zoom, pan)
                            val logical = Offset((tap.x - offset.x) / scale, (tap.y - offset.y) / scale)
                            val hitRadius = with(density) { 26.dp.toPx() } / scale
                            val nearest = graph.cities.minByOrNull { city ->
                                val p = cityLogical(city)
                                hypot((p.x - logical.x).toDouble(), (p.y - logical.y).toDouble())
                            } ?: return@detectTapGestures
                            val p = cityLogical(nearest)
                            if (hypot((p.x - logical.x).toDouble(), (p.y - logical.y).toDouble()) <= hitRadius) {
                                onCityClick(nearest.id)
                            }
                        },
                    )
                }
            } else {
                Modifier
            },
        )

    val paper = PowerGridPalette.MapPaper
    val ink = PowerGridPalette.MapInk
    val inkMuted = PowerGridPalette.MapInkMuted
    val brass = PowerGridPalette.BezelBrass
    val copper = PowerGridPalette.BusbarCopper
    val copperDeep = PowerGridPalette.BusbarCopperDeep
    val copperGlow = PowerGridPalette.BusbarCopperGlow
    val porcelain = PowerGridPalette.Porcelain
    val porcelainShadow = PowerGridPalette.PorcelainShadow
    val red = PowerGridPalette.SignalRedDeep
    val jade = PowerGridPalette.SignalJade
    val outerSurface = PowerGridTokens.uiSurface
    val mapDescription = remember(strings.isPersian, state.map, graph.cities.size, state.round, state.step) {
        if (strings.isPersian) {
            "نقشه ${strings.map(state.map)}، ${strings.digits(graph.cities.size)} شهر، دور ${strings.digits(state.round)}، مرحله ${strings.digits(state.step)}"
        } else {
            "${strings.map(state.map)} board map, ${graph.cities.size} cities, round ${state.round}, step ${state.step}"
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("powergrid_germany_board"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(SHEET_W / SHEET_H)
                .clipToBounds()
                .testTag("powergrid_board_canvas")
                .semantics { contentDescription = mapDescription },
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .then(gestureModifier),
            ) {
                val w = size.width
                val h = size.height
                val scale = baseScale(w, h) * zoom
                val offset = contentOffset(w, h, zoom, pan)
                drawRect(outerSurface)

                val native = drawContext.canvas.nativeCanvas
                native.save()
                native.translate(offset.x, offset.y)
                native.scale(scale, scale)

                // Illustrated map sheet asset (paper, Germany outline, terrain, rivers, region washes, compass)
                if (mapBitmap != null) {
                    val bitmapPaint = Paint().apply {
                        isAntiAlias = true
                        isFilterBitmap = true
                        isDither = true
                    }
                    native.drawBitmap(
                        mapBitmap.asAndroidBitmap(),
                        null,
                        RectF(0f, 0f, SHEET_W, SHEET_H),
                        bitmapPaint,
                    )
                } else {
                    drawRect(paper, Offset.Zero, Size(SHEET_W, SHEET_H))
                }

                val activeRegions = state.activeRegionIndices
                // Mute inactive region territories in a single boolean-merged pass (inactive union
                // minus active union) so adjacent inactive hulls never double-compound alpha and
                // expanded padding cannot spill over active territories.
                if (inactiveVeilPath != null) {
                    drawPath(
                        path = inactiveVeilPath,
                        color = paper.copy(alpha = 0.62f),
                    )
                    drawPath(
                        path = inactiveVeilPath,
                        color = paper.copy(alpha = 0.82f),
                        style = Stroke(width = 2.4f, join = StrokeJoin.Round),
                    )
                }
                // Base connection busbars
                graph.edges.forEach { edge ->
                    val a = graph.cityById[edge.a] ?: return@forEach
                    val b = graph.cityById[edge.b] ?: return@forEach
                    val edgeActive = activeRegions.isEmpty() || (a.regionIndex in activeRegions && b.regionIndex in activeRegions)
                    val pa = cityLogical(a)
                    val pb = cityLogical(b)
                    drawLine(copperDeep.copy(alpha = if (edgeActive) 0.22f else 0.06f), pa, pb, strokeWidth = 6.4f, cap = StrokeCap.Round)
                    drawLine(copper.copy(alpha = if (edgeActive) 1f else 0.22f), pa, pb, strokeWidth = 3.4f, cap = StrokeCap.Round)
                    if (edgeActive) {
                        drawLine(copperGlow.copy(alpha = 0.6f), pa, pb, strokeWidth = 1.1f, cap = StrokeCap.Round)
                    }
                }

                // Printed cost plaques
                val costPaint = Paint().apply {
                    isAntiAlias = true
                    color = ink.toArgb()
                    textSize = 12.5f
                    typeface = typefaces.monoBold
                    textAlign = Paint.Align.CENTER
                }
                graph.edges.forEach { edge ->
                    val a = graph.cityById[edge.a] ?: return@forEach
                    val b = graph.cityById[edge.b] ?: return@forEach
                    val edgeActive = activeRegions.isEmpty() || (a.regionIndex in activeRegions && b.regionIndex in activeRegions)
                    val pa = cityLogical(a)
                    val pb = cityLogical(b)
                    val mid = Offset((pa.x + pb.x) / 2f, (pa.y + pb.y) / 2f)
                    val radius = 10.5f
                    drawCircle(porcelain.copy(alpha = if (edgeActive) 1f else 0.35f), radius = radius, center = mid)
                    drawCircle(brass.copy(alpha = if (edgeActive) 0.95f else 0.28f), radius = radius, center = mid, style = Stroke(width = 1.7f))
                    costPaint.alpha = if (edgeActive) 255 else 90
                    native.drawText(strings.digits(edge.baseCost), mid.x, mid.y + 4.2f, costPaint)
                }

                // Region name plates (localized, above busbars; labels reserve these rects)
                val regionPaint = Paint().apply {
                    isAntiAlias = true
                    color = ink.toArgb()
                    textSize = 18f
                    typeface = typefaces.bodyBold
                    textAlign = Paint.Align.CENTER
                }
                regionLayouts.forEach { region ->
                    val regionActive = activeRegions.isEmpty() || region.regionIndex in activeRegions
                    val rect = region.rect
                    drawRoundRect(
                        color = porcelain.copy(alpha = if (regionActive) 0.97f else 0.42f),
                        topLeft = Offset(rect.left, rect.top),
                        size = Size(rect.right - rect.left, rect.bottom - rect.top),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                    drawRoundRect(
                        color = PowerGridTokens.regionWash(region.regionIndex).copy(alpha = if (regionActive) 0.95f else 0.30f),
                        topLeft = Offset(rect.left, rect.top),
                        size = Size(rect.right - rect.left, rect.bottom - rect.top),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(width = 1.8f),
                    )
                    regionPaint.alpha = if (regionActive) 255 else 105
                    native.drawText(region.label, (rect.left + rect.right) / 2f, rect.bottom - 8.2f, regionPaint)
                }

                // Player-owned networks with animated current flow
                state.players.forEach { player ->
                    if (player.cities.size < 2) return@forEach
                    val color = PowerGridTokens.playerColor(player.colorHex)
                    graph.edges.forEach { edge ->
                        if (edge.a !in player.cities || edge.b !in player.cities) return@forEach
                        val a = graph.cityById[edge.a] ?: return@forEach
                        val b = graph.cityById[edge.b] ?: return@forEach
                        val pa = cityLogical(a)
                        val pb = cityLogical(b)
                        drawLine(color.copy(alpha = 0.28f), pa, pb, strokeWidth = 10.5f, cap = StrokeCap.Round)
                        drawLine(color.copy(alpha = 0.95f), pa, pb, strokeWidth = 4.8f, cap = StrokeCap.Round)
                        drawLine(
                            color = Color.White.copy(alpha = 0.6f),
                            start = pa,
                            end = pb,
                            strokeWidth = 1.9f,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 12f), phase = flowPhase * 20f),
                        )
                    }
                }

                // Cheapest-path preview
                if (previewOption != null && previewOption.legal) {
                    val points = previewOption.pathCityIds.mapNotNull { id -> graph.cityById[id]?.let { cityLogical(it) } }
                    if (points.size >= 2) {
                        val path = polylinePath(points)
                        drawPath(path, color = copperGlow.copy(alpha = 0.3f), style = Stroke(width = 16f, cap = StrokeCap.Round))
                        drawPath(path, color = copperDeep, style = Stroke(width = 6f, cap = StrokeCap.Round))
                        drawPath(
                            path,
                            color = Color.White.copy(alpha = 0.8f),
                            style = Stroke(
                                width = 2.1f,
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 9f), phase = flowPhase * 22f),
                            ),
                        )
                    }
                }

                // Newly built path draw-in animation
                val buildEvent = state.lastBuildEvent
                if (buildEvent != null && buildEvent.pathCityIds.size >= 2) {
                    val points = buildEvent.pathCityIds.mapNotNull { id -> graph.cityById[id]?.let { cityLogical(it) } }
                    if (points.size >= 2) {
                        val progress = buildProgress.value.coerceIn(0f, 1f)
                        val lengths = points.zipWithNext().map { (a, b) -> hypot((b.x - a.x).toDouble(), (b.y - a.y).toDouble()).toFloat() }
                        var remaining = lengths.sum() * progress
                        val color = state.playerById(buildEvent.playerId)?.let { PowerGridTokens.playerColor(it.colorHex) } ?: copper
                        val built = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 0 until points.lastIndex) {
                                val a = points[i]
                                val b = points[i + 1]
                                val len = lengths[i]
                                if (remaining >= len) {
                                    lineTo(b.x, b.y)
                                    remaining -= len
                                } else if (remaining > 0f) {
                                    val t = remaining / len
                                    lineTo(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
                                    break
                                } else {
                                    break
                                }
                            }
                        }
                        drawPath(built, color = color.copy(alpha = 0.32f), style = Stroke(width = 16f, cap = StrokeCap.Round))
                        drawPath(built, color = color, style = Stroke(width = 5.8f, cap = StrokeCap.Round))
                        drawPath(
                            built,
                            color = Color.White.copy(alpha = 0.85f),
                            style = Stroke(
                                width = 2f,
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), phase = flowPhase * 20f),
                            ),
                        )
                    }
                }

                // City lugs with 3 sockets
                val namePaint = Paint().apply {
                    isAntiAlias = true
                    color = ink.toArgb()
                    textSize = 17f
                    typeface = typefaces.bodyBold
                    textAlign = Paint.Align.CENTER
                }
                val viewportWidthDp = if (density.density > 0f) canvasSize.width / density.density else 0f
                // On phone-width fit views 42 labels would render as illegible micro-text, so show
                // only owned/selected/preview labels until the user zooms in; wider boards (tablets,
                // landscape) show every label at fit immediately.
                val showAllLabels = zoom >= 1.45f || viewportWidthDp >= 600f
                // A large late-game empire would crowd the phone fit view with 17 label pills;
                // keep owned-city labels visible automatically while the network is still compact.
                val showOwnedLabels = showAllLabels || zoom >= 1.2f || (viewer?.cities?.size ?: 0) <= 6
                graph.cities.forEach { city ->
                    val center = cityLogical(city)
                    val owners = state.players.filter { city.id in it.cities }
                    val isSelected = city.id == selectedCityId
                    val inPreview = previewOption?.pathCityIds?.contains(city.id) == true
                    val isViewerCity = viewer?.cities?.contains(city.id) == true
                    val houseCount = state.cityHouseCount(city.id)
                    val full = houseCount >= state.step || houseCount >= 3

                    val cityActive = activeRegions.isEmpty() || city.regionIndex in activeRegions
                    val nodeAlpha = if (cityActive) 1f else 0.34f
                    if (isSelected || inPreview) drawCircle(copperGlow.copy(alpha = 0.34f * nodeAlpha), radius = NODE_RADIUS * 2.1f, center = center)
                    if (isViewerCity) drawCircle(PowerGridTokens.playerColor(viewer!!.colorHex).copy(alpha = 0.26f * nodeAlpha), radius = NODE_RADIUS * 1.8f, center = center)
                    drawCircle(porcelain.copy(alpha = nodeAlpha), radius = NODE_RADIUS, center = center)
                    drawCircle(
                        color = when {
                            isSelected -> copperDeep
                            inPreview -> copper
                            isViewerCity -> PowerGridTokens.playerColor(viewer!!.colorHex)
                            else -> brass
                        }.copy(alpha = nodeAlpha),
                        radius = NODE_RADIUS,
                        center = center,
                        style = Stroke(width = if (isSelected || inPreview) 3.6f else 2.4f),
                    )
                    // 3 sockets (10 / 15 / 20) with miniature shaded wooden houses for occupied slots
                    for (slot in 0 until 3) {
                        val angle = Math.toRadians((-90 + slot * 120).toDouble())
                        val sx = center.x + (NODE_RADIUS * 0.55f * cos(angle)).toFloat()
                        val sy = center.y + (NODE_RADIUS * 0.55f * sin(angle)).toFloat()
                        val owner = owners.getOrNull(slot)
                        if (owner != null) {
                            val houseColor = PowerGridTokens.playerColor(owner.colorHex).copy(alpha = nodeAlpha)
                            val houseShadow = Color.Black.copy(alpha = 0.28f * nodeAlpha)
                            val hw = 5.4f
                            val hh = 5.2f
                            val roofY = sy - hh * 0.85f
                            val eaveY = sy - hh * 0.10f
                            val baseY = sy + hh * 0.75f
                            val shadowPath = Path().apply {
                                moveTo(sx + 1f, roofY + 1f)
                                lineTo(sx + hw + 1f, eaveY + 1f)
                                lineTo(sx + hw * 0.82f + 1f, baseY + 1f)
                                lineTo(sx - hw * 0.82f + 1f, baseY + 1f)
                                lineTo(sx - hw + 1f, eaveY + 1f)
                                close()
                            }
                            drawPath(shadowPath, color = houseShadow)
                            val housePath = Path().apply {
                                moveTo(sx, roofY)
                                lineTo(sx + hw, eaveY)
                                lineTo(sx + hw * 0.82f, baseY)
                                lineTo(sx - hw * 0.82f, baseY)
                                lineTo(sx - hw, eaveY)
                                close()
                            }
                            drawPath(housePath, color = houseColor)
                            drawPath(housePath, color = ink.copy(alpha = 0.65f * nodeAlpha), style = Stroke(width = 0.9f))
                            drawLine(
                                color = Color.White.copy(alpha = 0.55f * nodeAlpha),
                                start = Offset(sx - hw * 0.45f, eaveY),
                                end = Offset(sx, roofY + 0.8f),
                                strokeWidth = 1.0f,
                                cap = StrokeCap.Round,
                            )
                        } else {
                            drawCircle(porcelainShadow.copy(alpha = nodeAlpha), radius = 4.3f, center = Offset(sx, sy))
                            drawCircle(
                                color = if (slot < state.step) brass.copy(alpha = 0.95f * nodeAlpha) else inkMuted.copy(alpha = 0.42f * nodeAlpha),
                                radius = 4.3f,
                                center = Offset(sx, sy),
                                style = Stroke(width = if (slot < state.step) 1.3f else 0.9f),
                            )
                        }
                    }
                    if (full) drawCircle(red.copy(alpha = nodeAlpha), radius = 3.8f, center = Offset(center.x + NODE_RADIUS * 0.78f, center.y - NODE_RADIUS * 0.78f))

                    // Collision-aware city label pill. Narrow fit views show contextual labels to stay
                    // readable; zooming in or widening the board reveals all 42 labels.
                    val labelVisible = showAllLabels || isSelected || inPreview || (isViewerCity && showOwnedLabels)
                    if (labelVisible) {
                        val labelCenter = cityLabels[city.id] ?: (center + Offset(0f, NODE_RADIUS + 18f))
                        val labelDistance = (labelCenter - center).getDistance()
                        if (labelDistance > NODE_RADIUS + 34f) {
                            val dir = (labelCenter - center) / labelDistance
                            drawLine(
                                color = copperDeep.copy(alpha = 0.42f * nodeAlpha),
                                start = center + dir * (NODE_RADIUS + 1.5f),
                                end = labelCenter - dir * 9f,
                                strokeWidth = 1.2f,
                                cap = StrokeCap.Round,
                            )
                        }
                        val width = labelWidth(city.name)
                        val height = 22f
                        drawRoundRect(
                            color = porcelain.copy(alpha = 0.96f * nodeAlpha),
                            topLeft = Offset(labelCenter.x - width / 2f, labelCenter.y - height / 2f),
                            size = Size(width, height),
                            cornerRadius = CornerRadius(8f, 8f),
                        )
                        drawRoundRect(
                            color = when {
                                isSelected -> copperDeep
                                isViewerCity -> PowerGridTokens.playerColor(viewer!!.colorHex).copy(alpha = 0.85f)
                                else -> brass.copy(alpha = 0.7f)
                            }.copy(alpha = nodeAlpha),
                            topLeft = Offset(labelCenter.x - width / 2f, labelCenter.y - height / 2f),
                            size = Size(width, height),
                            cornerRadius = CornerRadius(8f, 8f),
                            style = Stroke(width = if (isSelected || isViewerCity) 2.1f else 1.5f),
                        )
                        namePaint.alpha = (255 * nodeAlpha).toInt().coerceIn(0, 255)
                        native.drawText(city.name, labelCenter.x, labelCenter.y + 5.7f, namePaint)
                    }
                }

                // Preview cost callout
                if (previewOption != null && previewOption.legal) {
                    val target = graph.cityById[previewOption.cityId]
                    if (target != null) {
                        val center = cityLogical(target)
                        val text = strings.money(previewOption.cost)
                        val bubblePaint = Paint().apply {
                            isAntiAlias = true
                            color = ink.toArgb()
                            textSize = 15.5f
                            typeface = typefaces.monoBold
                            textAlign = Paint.Align.CENTER
                        }
                        val bw = text.length * 10.5f + 24f
                        val bh = 28f
                        val bx = (center.x - bw / 2f).coerceIn(12f, SHEET_W - bw - 12f)
                        val by = (center.y - NODE_RADIUS - bh - 14f).coerceAtLeast(12f)
                        drawRoundRect(
                            color = copperGlow,
                            topLeft = Offset(bx, by),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(12f, 12f),
                        )
                        drawRoundRect(
                            color = copperDeep,
                            topLeft = Offset(bx, by),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = Stroke(width = 2f),
                        )
                        native.drawText(text, bx + bw / 2f, by + 19.2f, bubblePaint)
                    }
                }

                // Decorative title cartouche (localized, positioned in open water/margin per map)
                val cartX = if (state.map == PowerGridMap.USA) 696f else 18f
                val cartY = 16f
                val cartW = 286f
                val cartH = 78f
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.18f),
                    topLeft = Offset(cartX + 3f, cartY + 4f),
                    size = Size(cartW, cartH),
                    cornerRadius = CornerRadius(14f, 14f),
                )
                drawRoundRect(
                    color = porcelain.copy(alpha = 0.98f),
                    topLeft = Offset(cartX, cartY),
                    size = Size(cartW, cartH),
                    cornerRadius = CornerRadius(14f, 14f),
                )
                drawRoundRect(
                    color = copperDeep.copy(alpha = 0.85f),
                    topLeft = Offset(cartX, cartY),
                    size = Size(cartW, cartH),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 2.4f),
                )
                drawRoundRect(
                    color = brass.copy(alpha = 0.55f),
                    topLeft = Offset(cartX + 5f, cartY + 5f),
                    size = Size(cartW - 10f, cartH - 10f),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = 1f),
                )
                // Lightning emblem
                val bolt = Path().apply {
                    moveTo(cartX + 26f, cartY + 14f)
                    lineTo(cartX + 14f, cartY + 38f)
                    lineTo(cartX + 24f, cartY + 38f)
                    lineTo(cartX + 17f, cartY + 62f)
                    lineTo(cartX + 37f, cartY + 34f)
                    lineTo(cartX + 26f, cartY + 34f)
                    close()
                }
                drawPath(bolt, color = copper)
                val titleSmallPaint = Paint().apply {
                    isAntiAlias = true
                    color = copperDeep.toArgb()
                    textSize = 10.5f
                    typeface = typefaces.monoBold
                    textAlign = Paint.Align.LEFT
                    letterSpacing = if (strings.isPersian) 0f else 0.12f
                }
                val titleBigPaint = Paint().apply {
                    isAntiAlias = true
                    color = ink.toArgb()
                    textSize = 29f
                    typeface = typefaces.display
                    textAlign = Paint.Align.LEFT
                }
                val titleSubPaint = Paint().apply {
                    isAntiAlias = true
                    color = inkMuted.toArgb()
                    textSize = 9.2f
                    typeface = typefaces.bodyBold
                    textAlign = Paint.Align.LEFT
                }
                val subtitleLine = when (state.map) {
                    PowerGridMap.USA -> strings.t(
                        "42 CITIES · ABUNDANT COAL (+4 SLOTS)",
                        "۴۲ شهر · زغال فراوان (+۴ جایگاه)",
                    )
                    PowerGridMap.GERMANY -> if (state.step >= 3) {
                        strings.t(
                            "42 CITIES · NUCLEAR PHASE-OUT ACTIVE",
                            "۴۲ شهر · خروج هسته‌ای فعال",
                        )
                    } else {
                        strings.t(
                            "42 CITIES · STEP 3 NUCLEAR PHASE-OUT",
                            "۴۲ شهر · خروج هسته‌ای در مرحله ۳",
                        )
                    }
                    else -> strings.t("42 CITIES · 6 REGIONS · BASE GAME", "۴۲ شهر · ۶ منطقه · بازی پایه")
                }
                native.drawText(strings.appTitle.uppercase(), cartX + 50f, cartY + 20f, titleSmallPaint)
                native.drawText(strings.map(state.map), cartX + 50f, cartY + 50f, titleBigPaint)
                native.drawText(subtitleLine, cartX + 50f, cartY + 67f, titleSubPaint)

                native.restore()
            }
        }

        // Integrated on-board Resource Market track embedded directly inside the board container
        if (onBoardBottomContent != null) {
            Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                onBoardBottomContent()
            }
        }

        // Zoom / fit rail below the map sheet (48dp controls, never cover the map)
        Surface(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            shape = RoundedCornerShape(14.dp),
            color = PowerGridTokens.uiSurface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.zoomHintLabel,
                        color = PowerGridTokens.uiTextMuted,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                    )
                }
                MapZoomButton(
                    icon = Icons.Default.Remove,
                    contentDescription = strings.zoomOutLabel,
                    testTag = "powergrid_board_zoom_out",
                    onClick = { zoomBy(0.8f) },
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = PowerGridTokens.uiSurfaceAlt,
                    border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                ) {
                    Text(
                        text = "${(zoom * 100).toInt()}%",
                        color = PowerGridTokens.uiTextPrimary,
                        fontFamily = PowerGridTokens.monoFont(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                            .testTag("powergrid_board_zoom_level"),
                    )
                }
                MapZoomButton(
                    icon = Icons.Default.Add,
                    contentDescription = strings.zoomInLabel,
                    testTag = "powergrid_board_zoom_in",
                    onClick = { zoomBy(1.25f) },
                )
                MapZoomButton(
                    icon = Icons.Default.CenterFocusStrong,
                    contentDescription = strings.fitMapLabel,
                    testTag = "powergrid_board_fit",
                    onClick = {
                        if (zoom > MIN_ZOOM + 0.001f || pan != Offset.Zero) haptics.blockZoomOut()
                        zoom = MIN_ZOOM
                        pan = Offset.Zero
                    },
                )
            }
        }
    }
}

@Composable
private fun MapZoomButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = PowerGridTokens.uiSurface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, PowerGridTokens.Brass.copy(alpha = 0.7f)),
        modifier = Modifier
            .size(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        androidx.compose.foundation.layout.Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = PowerGridTokens.accentGold,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
