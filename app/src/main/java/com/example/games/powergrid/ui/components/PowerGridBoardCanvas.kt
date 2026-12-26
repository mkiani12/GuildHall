package com.example.games.powergrid.ui.components

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.rememberGuildCanvasTypefaces
import com.example.games.powergrid.engine.PowerGridBuildOption
import com.example.games.powergrid.engine.PowerGridMapGraph
import com.example.games.powergrid.model.PowerGridBuildEvent
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.ui.PowerGridStrings
import com.example.games.powergrid.ui.theme.PowerGridTokens
import kotlin.math.hypot
import kotlin.math.min

/**
 * Interactive blueprint map: region hulls, connection costs, energy-flow edges, city slots,
 * house ownership, cheapest-path preview and animated connection highlights.
 */
@Composable
fun PowerGridBoardCanvas(
    state: PowerGridMatchState,
    strings: PowerGridStrings,
    modifier: Modifier = Modifier,
    viewerPlayerId: String? = null,
    selectedCityId: String? = null,
    previewOption: PowerGridBuildOption? = null,
    animationsEnabled: Boolean = true,
    onCityClick: ((String) -> Unit)? = null,
) {
    val graph = remember(state.map) { PowerGridMapGraph.forMap(state.map) }
    val typefaces = rememberGuildCanvasTypefaces(strings.isPersian)
    val inspection = LocalInspectionMode.current
    val hasActiveFlow = animationsEnabled && !inspection && (
        previewOption?.legal == true ||
            state.players.any { it.cities.size >= 2 } ||
            (state.lastBuildEvent?.pathCityIds?.size ?: 0) >= 2
        )
    val flowPhase = if (hasActiveFlow) {
        val transition = rememberInfiniteTransition(label = "powergrid_board_flow")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 1900, easing = LinearEasing)),
            label = "flow_phase",
        ).value
    } else {
        0f
    }
    val boardPaper = PowerGridTokens.boardPaper
    val boardGrid = PowerGridTokens.boardGrid
    val boardEdge = PowerGridTokens.boardEdge
    val boardEdgeActive = PowerGridTokens.boardEdgeActive
    val cityFill = PowerGridTokens.boardCityFill
    val cityStroke = PowerGridTokens.boardCityStroke
    val textPrimary = PowerGridTokens.boardInk
    val textMuted = PowerGridTokens.boardInkMuted
    val accent = PowerGridTokens.boardCopper
    val brass = PowerGridTokens.boardCopper
    val danger = PowerGridTokens.boardRed
    val viewer = remember(viewerPlayerId, state.players) {
        viewerPlayerId?.let { id -> state.players.firstOrNull { it.id == id } }
    }
    val buildProgress = remember(state.matchId) { Animatable(1f) }
    var lastAnimatedBuild by remember(state.matchId) { mutableStateOf<PowerGridBuildEvent?>(null) }
    LaunchedEffect(state.actionCounter, state.lastBuildEvent) {
        val event = state.lastBuildEvent
        if (animationsEnabled && event != null && event != lastAnimatedBuild) {
            lastAnimatedBuild = event
            buildProgress.snapTo(0f)
            buildProgress.animateTo(1f, tween(durationMillis = 650, easing = LinearEasing))
        }
    }

    fun cityOffset(cityX: Float, cityY: Float, width: Float, height: Float): Offset {
        val pad = min(width, height) * 0.062f
        return Offset(
            x = pad + cityX * (width - 2f * pad),
            y = pad + cityY * (height - 2f * pad),
        )
    }

    val gestureModifier = if (onCityClick != null) {
        Modifier.pointerInput(graph, onCityClick) {
            detectTapGestures { tap ->
                val nearest = graph.cities.minByOrNull { city ->
                    val offset = cityOffset(city.x, city.y, size.width.toFloat(), size.height.toFloat())
                    hypot((offset.x - tap.x).toDouble(), (offset.y - tap.y).toDouble())
                } ?: return@detectTapGestures
                val offset = cityOffset(nearest.x, nearest.y, size.width.toFloat(), size.height.toFloat())
                val distance = hypot((offset.x - tap.x).toDouble(), (offset.y - tap.y).toDouble())
                if (distance <= 32.dp.toPx()) onCityClick(nearest.id)
            }
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.02f)
            .testTag("powergrid_board_canvas")
            .semantics { contentDescription = "${state.map.titleEn} grid map, 20 cities, round ${state.round}, step ${state.step}" }
            .then(gestureModifier),
    ) {
        val w = size.width
        val h = size.height
        drawRect(boardPaper)

        // Blueprint grid + faint diagonals
        val gridStep = 26.dp.toPx()
        var gx = 0f
        while (gx <= w) {
            drawLine(boardGrid, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
            gx += gridStep
        }
        var gy = 0f
        while (gy <= h) {
            drawLine(boardGrid, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
            gy += gridStep
        }

        val regionRadius = min(w, h) * 0.15f
        val activeRegions = state.activeRegionIndices
        graph.spec.regions.forEach { region ->
            val isRegionActive = activeRegions.isEmpty() || region.index in activeRegions
            val center = cityOffset(region.x, region.y, w, h)
            val wash = PowerGridTokens.regionWash(region.index)
            drawCircle(wash.copy(alpha = if (isRegionActive) 0.86f else 0.24f), radius = regionRadius, center = center)
            val regionClip = Path().apply {
                addOval(Rect(center.x - regionRadius, center.y - regionRadius, center.x + regionRadius, center.y + regionRadius))
            }
            clipPath(regionClip) {
                val hatchGap = 13.dp.toPx()
                var hatch = -regionRadius * 1.8f
                while (hatch < regionRadius * 1.8f) {
                    drawLine(
                        color = textPrimary.copy(alpha = if (isRegionActive) 0.055f else 0.02f),
                        start = Offset(center.x - regionRadius + hatch, center.y - regionRadius),
                        end = Offset(center.x - regionRadius + hatch + regionRadius * 2f, center.y + regionRadius),
                        strokeWidth = 1.dp.toPx(),
                    )
                    hatch += hatchGap
                }
            }
            drawCircle(boardEdge.copy(alpha = if (isRegionActive) 0.42f else 0.16f), radius = regionRadius, center = center, style = Stroke(width = 1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))))
            val labelPaint = Paint().apply {
                isAntiAlias = true
                color = textMuted.copy(alpha = if (isRegionActive) 0.72f else 0.30f).toArgb()
                textSize = 8.sp.toPx()
                typeface = typefaces.bodyBold
                textAlign = Paint.Align.CENTER
                letterSpacing = if (strings.isPersian) 0f else 0.08f
            }
            drawContext.canvas.nativeCanvas.drawText(
                if (strings.isPersian) region.nameFa else region.nameEn,
                center.x,
                center.y - regionRadius - 3.dp.toPx(),
                labelPaint,
            )
        }

        // Base connection network
        graph.edges.forEach { edge ->
            val a = graph.cityById[edge.a] ?: return@forEach
            val b = graph.cityById[edge.b] ?: return@forEach
            val edgeActive = activeRegions.isEmpty() || (a.regionIndex in activeRegions && b.regionIndex in activeRegions)
            val pa = cityOffset(a.x, a.y, w, h)
            val pb = cityOffset(b.x, b.y, w, h)
            drawLine(boardEdge.copy(alpha = if (edgeActive) 0.32f else 0.08f), pa, pb, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
            drawLine(boardEdge.copy(alpha = if (edgeActive) 1f else 0.22f), pa, pb, strokeWidth = 2.1.dp.toPx(), cap = StrokeCap.Round)
        }

        // Player-owned network edges + animated current flow
        state.players.forEach { player ->
            if (player.cities.size < 2) return@forEach
            val color = PowerGridTokens.playerColor(player.colorHex)
            graph.edges.forEach { edge ->
                if (edge.a !in player.cities || edge.b !in player.cities) return@forEach
                val a = graph.cityById[edge.a] ?: return@forEach
                val b = graph.cityById[edge.b] ?: return@forEach
                val pa = cityOffset(a.x, a.y, w, h)
                val pb = cityOffset(b.x, b.y, w, h)
                drawLine(color.copy(alpha = 0.28f), pa, pb, strokeWidth = 8.dp.toPx(), cap = StrokeCap.Round)
                drawLine(color.copy(alpha = 0.92f), pa, pb, strokeWidth = 3.4.dp.toPx(), cap = StrokeCap.Round)
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = pa,
                    end = pb,
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(
                        intervals = floatArrayOf(7.dp.toPx(), 10.dp.toPx()),
                        phase = flowPhase * 17.dp.toPx(),
                    ),
                )
            }
        }

        // Connection cost labels
        val costPaint = Paint().apply {
            isAntiAlias = true
            color = textMuted.toArgb()
            textSize = 7.5.sp.toPx()
            typeface = typefaces.monoBold
            textAlign = Paint.Align.CENTER
        }
        graph.edges.forEach { edge ->
            val a = graph.cityById[edge.a] ?: return@forEach
            val b = graph.cityById[edge.b] ?: return@forEach
            val pa = cityOffset(a.x, a.y, w, h)
            val pb = cityOffset(b.x, b.y, w, h)
            val mid = Offset((pa.x + pb.x) / 2f, (pa.y + pb.y) / 2f)
            val label = edge.baseCost.toString()
            val textWidth = costPaint.measureText(label)
            val pillWidth = textWidth + 7.dp.toPx()
            val pillHeight = 12.dp.toPx()
            drawRoundRect(
                color = boardPaper.copy(alpha = 0.82f),
                topLeft = Offset(mid.x - pillWidth / 2f, mid.y - pillHeight / 2f),
                size = Size(pillWidth, pillHeight),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            )
            drawContext.canvas.nativeCanvas.drawText(label, mid.x, mid.y + 2.8.dp.toPx(), costPaint)
        }

        // Cheapest-path preview
        if (previewOption != null && previewOption.legal) {
            val pathPoints = previewOption.pathCityIds.mapNotNull { id ->
                graph.cityById[id]?.let { cityOffset(it.x, it.y, w, h) }
            }
            if (pathPoints.size >= 2) {
                val path = Path().apply {
                    moveTo(pathPoints.first().x, pathPoints.first().y)
                    pathPoints.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(path, color = accent.copy(alpha = 0.3f), style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round))
                drawPath(path, color = boardEdgeActive, style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round))
                drawPath(
                    path,
                    color = Color.White.copy(alpha = 0.7f),
                    style = Stroke(
                        width = 1.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(6.dp.toPx(), 8.dp.toPx()),
                            phase = flowPhase * 20.dp.toPx(),
                        ),
                    ),
                )
            }
        }

        // Animated newly-built connection path (draws outward from the previous network)
        val buildEvent = state.lastBuildEvent
        if (buildEvent != null && buildEvent.pathCityIds.size >= 2) {
            val points = buildEvent.pathCityIds.mapNotNull { id ->
                graph.cityById[id]?.let { cityOffset(it.x, it.y, w, h) }
            }
            if (points.size >= 2) {
                val progress = buildProgress.value.coerceIn(0f, 1f)
                val segmentLengths = points.zipWithNext().map { (a, b) ->
                    hypot((b.x - a.x).toDouble(), (b.y - a.y).toDouble()).toFloat()
                }
                val totalLength = segmentLengths.sum().coerceAtLeast(1f)
                var remaining = totalLength * progress
                val playerColor = state.playerById(buildEvent.playerId)?.let { PowerGridTokens.playerColor(it.colorHex) } ?: accent
                val builtPath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val (a, b) = points[i] to points[i + 1]
                        val len = segmentLengths[i]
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
                drawPath(builtPath, color = playerColor.copy(alpha = 0.30f), style = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round))
                drawPath(builtPath, color = playerColor, style = Stroke(width = 4.8.dp.toPx(), cap = StrokeCap.Round))
                drawPath(
                    builtPath,
                    color = Color.White.copy(alpha = 0.85f),
                    style = Stroke(
                        width = 1.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 8.dp.toPx()), phase = flowPhase * 18.dp.toPx()),
                    ),
                )
                val target = points.last()
                drawCircle(playerColor.copy(alpha = 0.26f * (1f - progress) + 0.1f), radius = 24.dp.toPx() * (1f - progress * 0.6f), center = target)
            }
        }

        // City nodes
        val namePaint = Paint().apply {
            isAntiAlias = true
            color = textPrimary.toArgb()
            textSize = 9.sp.toPx()
            typeface = typefaces.bodyBold
            textAlign = Paint.Align.CENTER
        }
        val badgePaint = Paint().apply {
            isAntiAlias = true
            color = Color.White.toArgb()
            textSize = 7.sp.toPx()
            typeface = typefaces.monoBold
            textAlign = Paint.Align.CENTER
        }
        val radius = min(w, h) * 0.031f
        graph.cities.forEach { city ->
            val center = cityOffset(city.x, city.y, w, h)
            val cityActive = activeRegions.isEmpty() || city.regionIndex in activeRegions
            val houseCount = state.cityHouseCount(city.id)
            val owners = state.players.filter { city.id in it.cities }
            val isSelected = city.id == selectedCityId
            val inPreview = previewOption?.pathCityIds?.contains(city.id) == true
            val isViewerCity = viewer?.cities?.contains(city.id) == true
            val slotFull = houseCount >= state.step || houseCount >= 3

            if (isSelected || inPreview) {
                drawCircle(accent.copy(alpha = 0.28f), radius = radius * 2.1f, center = center)
            }
            if (isViewerCity) {
                drawCircle(PowerGridTokens.playerColor(viewer!!.colorHex).copy(alpha = 0.35f), radius = radius * 1.65f, center = center)
            }
            drawCircle(cityFill.copy(alpha = if (cityActive) 1f else 0.35f), radius = radius, center = center)
            drawCircle(
                color = when {
                    !cityActive -> cityStroke.copy(alpha = 0.28f)
                    isSelected -> accent
                    inPreview -> boardEdgeActive
                    isViewerCity -> PowerGridTokens.playerColor(viewer!!.colorHex)
                    city.external && state.step < graph.spec.rules.externalCitiesFromStep -> danger.copy(alpha = 0.8f)
                    else -> cityStroke
                },
                radius = radius,
                center = center,
                style = Stroke(
                    width = if (isSelected || inPreview) 3.dp.toPx() else 1.8.dp.toPx(),
                    pathEffect = if (!cityActive || (city.external && state.step < graph.spec.rules.externalCitiesFromStep)) {
                        PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
                    } else {
                        null
                    },
                ),
            )
            // Tiny pylon glyph inside each city node
            drawLine(cityStroke.copy(alpha = 0.65f), Offset(center.x, center.y - radius * 0.55f), Offset(center.x - radius * 0.38f, center.y + radius * 0.5f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
            drawLine(cityStroke.copy(alpha = 0.65f), Offset(center.x, center.y - radius * 0.55f), Offset(center.x + radius * 0.38f, center.y + radius * 0.5f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
            drawLine(cityStroke.copy(alpha = 0.65f), Offset(center.x - radius * 0.4f, center.y - radius * 0.1f), Offset(center.x + radius * 0.4f, center.y - radius * 0.1f), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)

            // House markers (up to 3 owners)
            owners.take(3).forEachIndexed { idx, owner ->
                val angle = Math.toRadians((-90 + (idx - (owners.size - 1) / 2f) * 48).toDouble())
                val hx = center.x + (radius * 1.45f * kotlin.math.cos(angle)).toFloat()
                val hy = center.y + (radius * 1.45f * kotlin.math.sin(angle)).toFloat()
                val ownerColor = PowerGridTokens.playerColor(owner.colorHex)
                drawCircle(PowerGridTokens.Obsidian.copy(alpha = 0.75f), radius = radius * 0.42f, center = Offset(hx, hy))
                drawCircle(ownerColor, radius = radius * 0.34f, center = Offset(hx, hy))
                drawCircle(Color.White.copy(alpha = 0.75f), radius = radius * 0.34f, center = Offset(hx, hy), style = Stroke(width = 1.dp.toPx()))
            }

            // City name label pill: top-row labels sit above the node, bottom-row below.
            val displayName = if (city.name.length > 14) city.name.take(13) + "…" else city.name
            val textWidth = namePaint.measureText(displayName)
            val pillWidth = textWidth + 8.dp.toPx()
            val pillHeight = 13.dp.toPx()
            val regionCities = graph.cities.filter { it.regionIndex == city.regionIndex }
            val slotInRegion = regionCities.indexOfFirst { it.id == city.id }.coerceAtLeast(0) % 4
            val topRow = slotInRegion < 2
            val labelY = if (topRow) {
                center.y - radius - 5.dp.toPx()
            } else {
                center.y + radius + 9.dp.toPx()
            }
            drawRoundRect(
                color = cityFill.copy(alpha = 0.88f),
                topLeft = Offset(center.x - pillWidth / 2f, labelY - pillHeight + 3.dp.toPx()),
                size = Size(pillWidth, pillHeight),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            )
            drawContext.canvas.nativeCanvas.drawText(displayName, center.x, labelY, namePaint)

            if (slotFull) {
                drawCircle(danger.copy(alpha = 0.9f), radius = radius * 0.28f, center = Offset(center.x + radius * 0.75f, center.y - radius * 0.75f))
            }
            if (houseCount > 0) {
                drawContext.canvas.nativeCanvas.drawText(
                    houseCount.toString(),
                    center.x,
                    center.y + 2.5.dp.toPx(),
                    badgePaint,
                )
            }
        }

        // Preview cost callout
        if (previewOption != null && previewOption.legal) {
            val target = graph.cityById[previewOption.cityId]
            if (target != null) {
                val center = cityOffset(target.x, target.y, w, h)
                val bubbleText = strings.money(previewOption.cost)
                val bubblePaint = Paint().apply {
                    isAntiAlias = true
                    color = PowerGridTokens.Obsidian.toArgb()
                    textSize = 9.sp.toPx()
                    typeface = typefaces.monoBold
                    textAlign = Paint.Align.CENTER
                }
                val bw = bubblePaint.measureText(bubbleText) + 12.dp.toPx()
                val bh = 18.dp.toPx()
                val bx = (center.x - bw / 2f).coerceIn(4.dp.toPx(), w - bw - 4.dp.toPx())
                val by = (center.y - radius - bh - 12.dp.toPx()).coerceAtLeast(4.dp.toPx())
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(bx, by),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                )
                drawContext.canvas.nativeCanvas.drawText(bubbleText, bx + bw / 2f, by + bh * 0.7f, bubblePaint)
            }
        }

        // Frame border
        drawRoundRect(
            color = brass.copy(alpha = 0.5f),
            topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
            size = Size(w - 4.dp.toPx(), h - 4.dp.toPx()),
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx()),
        )
    }
}
