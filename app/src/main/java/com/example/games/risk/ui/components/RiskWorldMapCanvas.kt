package com.example.games.risk.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.MapPoint
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.riskFactionColor
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure, testable pan/zoom/projection math for the 1000x540 classic 42-territory Risk world map.
 */
object RiskMapViewportMath {
    const val MIN_SCALE = 1.0f
    const val MAX_SCALE = 3.5f

    data class BaseTransform(
        val baseScale: Float,
        val baseOffsetX: Float,
        val baseOffsetY: Float,
    )

    fun computeBaseTransform(viewportWidth: Float, viewportHeight: Float): BaseTransform {
        if (viewportWidth <= 0f || viewportHeight <= 0f) {
            return BaseTransform(1f, 0f, 0f)
        }
        val baseScale = min(
            viewportWidth / RiskWorldAtlas.MAP_WIDTH,
            viewportHeight / RiskWorldAtlas.MAP_HEIGHT,
        ) * 0.96f
        val baseOffsetX = (viewportWidth - RiskWorldAtlas.MAP_WIDTH * baseScale) / 2f
        val baseOffsetY = (viewportHeight - RiskWorldAtlas.MAP_HEIGHT * baseScale) / 2f
        return BaseTransform(baseScale, baseOffsetX, baseOffsetY)
    }

    fun clampPan(
        rawPan: Offset,
        scale: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): Offset {
        if (viewportWidth <= 0f || viewportHeight <= 0f) return Offset.Zero
        val base = computeBaseTransform(viewportWidth, viewportHeight)
        val renderedW = RiskWorldAtlas.MAP_WIDTH * base.baseScale * scale
        val renderedH = RiskWorldAtlas.MAP_HEIGHT * base.baseScale * scale
        val maxPanX = max(0f, (renderedW - viewportWidth) * 0.5f) + 48f * scale.coerceAtMost(2f)
        val maxPanY = max(0f, (renderedH - viewportHeight) * 0.5f) + 36f * scale.coerceAtMost(2f)
        return Offset(
            x = rawPan.x.coerceIn(-maxPanX, maxPanX),
            y = rawPan.y.coerceIn(-maxPanY, maxPanY),
        )
    }

    /**
     * Applies focal-point pinch zoom + drag pan so the map point under [centroid] stays anchored
     * beneath the user's fingers while zooming in or out.
     */
    fun applyFocalZoomAndPan(
        currentScale: Float,
        currentPan: Offset,
        zoomFactor: Float,
        panDelta: Offset,
        centroid: Offset,
        viewportWidth: Float,
        viewportHeight: Float,
    ): Pair<Float, Offset> {
        val nextScale = (currentScale * zoomFactor).coerceIn(MIN_SCALE, MAX_SCALE)
        val effectiveZoom = if (currentScale > 0f) nextScale / currentScale else 1f
        val cx = viewportWidth / 2f
        val cy = viewportHeight / 2f
        val focusFromCenter = Offset(centroid.x - cx, centroid.y - cy)
        val scaledPan = (currentPan - focusFromCenter) * effectiveZoom + focusFromCenter + panDelta
        val clamped = clampPan(scaledPan, nextScale, viewportWidth, viewportHeight)
        return nextScale to clamped
    }

    fun mapToScreen(
        pt: MapPoint,
        scale: Float,
        panOffset: Offset,
        viewportWidth: Float,
        viewportHeight: Float,
    ): Offset {
        val base = computeBaseTransform(viewportWidth, viewportHeight)
        val cx = viewportWidth / 2f
        val cy = viewportHeight / 2f
        val bx = base.baseOffsetX + pt.x * base.baseScale
        val by = base.baseOffsetY + pt.y * base.baseScale
        val sx = (bx - cx) * scale + cx + panOffset.x
        val sy = (by - cy) * scale + cy + panOffset.y
        return Offset(sx, sy)
    }

    fun screenToMap(
        screenPt: Offset,
        scale: Float,
        panOffset: Offset,
        viewportWidth: Float,
        viewportHeight: Float,
    ): MapPoint? {
        if (viewportWidth <= 0f || viewportHeight <= 0f || scale <= 0f) return null
        val base = computeBaseTransform(viewportWidth, viewportHeight)
        val cx = viewportWidth / 2f
        val cy = viewportHeight / 2f
        val unscaledX = (screenPt.x - cx - panOffset.x) / scale + cx
        val unscaledY = (screenPt.y - cy - panOffset.y) / scale + cy
        val mapX = (unscaledX - base.baseOffsetX) / base.baseScale
        val mapY = (unscaledY - base.baseOffsetY) / base.baseScale
        return MapPoint(mapX, mapY)
    }

    /**
     * Computes the target pan offset that centers [mapTarget] on screen at [targetScale].
     */
    fun panToCenterMapPoint(
        mapTarget: MapPoint,
        targetScale: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): Offset {
        val base = computeBaseTransform(viewportWidth, viewportHeight)
        val cx = viewportWidth / 2f
        val cy = viewportHeight / 2f
        val bx = base.baseOffsetX + mapTarget.x * base.baseScale
        val by = base.baseOffsetY + mapTarget.y * base.baseScale
        val desiredPan = Offset(
            x = -(bx - cx) * targetScale,
            y = -(by - cy) * targetScale,
        )
        return clampPan(desiredPan, targetScale, viewportWidth, viewportHeight)
    }

    /**
     * Ray-casting point-in-polygon hit-test across all 42 territories with generous
     * centroid fallback so smaller islands (Iceland, Great Britain, Japan, Indonesia,
     * Madagascar) remain effortless to tap at any zoom level.
     */
    fun hitTestTerritory(pt: MapPoint): String? {
        for (def in RiskWorldAtlas.territories) {
            if (pointInPolygon(pt, def.polygon)) {
                return def.id
            }
        }
        var closestId: String? = null
        var bestDist = 44f
        for (def in RiskWorldAtlas.territories) {
            val d = hypot(pt.x - def.center.x, pt.y - def.center.y)
            if (d < bestDist) {
                bestDist = d
                closestId = def.id
            }
        }
        return closestId
    }

    private fun pointInPolygon(p: MapPoint, poly: List<MapPoint>): Boolean {
        if (poly.size < 3) return false
        var inside = false
        var j = poly.lastIndex
        for (i in poly.indices) {
            val xi = poly[i].x
            val yi = poly[i].y
            val xj = poly[j].x
            val yj = poly[j].y
            val intersect = ((yi > p.y) != (yj > p.y)) &&
                (p.x < (xj - xi) * (p.y - yi) / ((yj - yi).takeIf { it != 0f } ?: 0.0001f) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }
}

private val ContinentFocusCenters = mapOf(
    RiskContinent.NORTH_AMERICA to MapPoint(195f, 170f),
    RiskContinent.SOUTH_AMERICA to MapPoint(260f, 410f),
    RiskContinent.EUROPE to MapPoint(485f, 165f),
    RiskContinent.AFRICA to MapPoint(530f, 365f),
    RiskContinent.ASIA to MapPoint(755f, 195f),
    RiskContinent.AUSTRALIA to MapPoint(865f, 435f),
)

/**
 * Scrollable & Zoomable Classic 42-Territory Risk World Map Component in Jetpack Compose.
 * Features:
 * - Focal-point pinch-to-zoom (1.0x–3.5x) & smooth 2D scroll/pan gestures
 * - Double-tap to smoothly zoom into a theater (or reset to full globe)
 * - Quick Continent Focus ribbon (NA, SA, EU, AF, AS, AU) for effortless navigation
 * - Live Mini-Map viewport radar when zoomed in
 * - Accessible 48.dp Zoom In / Zoom Out / Reset Fit controls with zoom badge
 * - All 42 territories with continent tints, sea-lanes (including Alaska <-> Kamchatka wrap-around),
 *   phase-aware borders, animated attack vectors, fortify supply paths, and army medallions.
 */
@Composable
fun RiskWorldMapCanvas(
    state: RiskGameState,
    strings: RiskStringBundle,
    selectedOriginId: String?,
    selectedTargetId: String?,
    lastConqueredTerritoryId: String?,
    onTerritoryTapped: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberBoardHaptics()
    val scope = rememberCoroutineScope()

    val scaleAnim = remember { Animatable(1f) }
    val panXAnim = remember { Animatable(0f) }
    val panYAnim = remember { Animatable(0f) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val scale = scaleAnim.value
    val panOffset = Offset(panXAnim.value, panYAnim.value)
    val latestOnTerritoryTapped by rememberUpdatedState(onTerritoryTapped)

    val activePlayer = state.activePlayer()
    val phase = state.phaseEnum()

    val validAttackTargets = remember(state.revision, selectedOriginId, phase, activePlayer?.id) {
        if (phase == RiskPhase.ATTACK && selectedOriginId != null && activePlayer != null) {
            RiskEngine.validAttackTargets(state, activePlayer.id, selectedOriginId).toSet()
        } else emptySet()
    }

    val validFortifyTargets = remember(state.revision, selectedOriginId, phase, activePlayer?.id) {
        if (phase == RiskPhase.FORTIFY && selectedOriginId != null && activePlayer != null) {
            RiskEngine.reachableFortifyTargets(state, activePlayer.id, selectedOriginId)
        } else emptySet()
    }

    val playerColorMap = remember(state.players) {
        state.players.associate { it.id to riskFactionColor(it.colorIndex) }
    }
    val playerByIdMap = remember(state.players) {
        state.players.associateBy { it.id }
    }
    val stagedReinforceTotals = remember(state.turnReinforcements) {
        state.turnReinforcements.groupBy { it.territoryId }.mapValues { (_, list) -> list.sumOf { it.count } }
    }
    var showOwnerFlagsLayer by rememberSaveable { mutableStateOf(true) }

    val needsPulse = validAttackTargets.isNotEmpty() ||
        validFortifyTargets.isNotEmpty() ||
        lastConqueredTerritoryId != null ||
        phase == RiskPhase.SETUP_CLAIM

    val pulseState = if (needsPulse) {
        val infiniteTransition = rememberInfiniteTransition(label = "risk_map_pulse")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulse_alpha",
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }

    val armyCountPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = android.graphics.Color.WHITE
        }
    }
    val territoryLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val continentWatermarkPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
    }

    fun animateCameraTo(targetScale: Float, targetPan: Offset) {
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()
        val clampedScale = targetScale.coerceIn(RiskMapViewportMath.MIN_SCALE, RiskMapViewportMath.MAX_SCALE)
        val clampedPan = RiskMapViewportMath.clampPan(targetPan, clampedScale, w, h)
        val spec = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
        scope.launch { scaleAnim.animateTo(clampedScale, spec) }
        scope.launch { panXAnim.animateTo(clampedPan.x, spec) }
        scope.launch { panYAnim.animateTo(clampedPan.y, spec) }
    }

    fun focusOnMapPoint(mapPoint: MapPoint, targetScale: Float = 2.15f) {
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()
        if (w <= 0f || h <= 0f) return
        val clampedScale = targetScale.coerceIn(RiskMapViewportMath.MIN_SCALE, RiskMapViewportMath.MAX_SCALE)
        val targetPan = RiskMapViewportMath.panToCenterMapPoint(mapPoint, clampedScale, w, h)
        animateCameraTo(clampedScale, targetPan)
    }

    val oceanTop = if (isDark) Color(0xFF0E1D27) else Color(0xFF1E3E4F)
    val oceanBottom = if (isDark) Color(0xFF08121A) else Color(0xFF142B39)
    val graticuleColor = if (isDark) Color(0x20D9B45A) else Color(0x26E7D6B0)
    val seaLaneColor = if (isDark) Color(0x88E7B842) else Color(0x99F3D58A)
    val neutralLandFill = if (isDark) Color(0xFF3E352B) else Color(0xFFD8C9AE)
    val borderInk = if (isDark) Color(0xFF15100D) else Color(0xFF281D16)

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(Brush.verticalGradient(listOf(oceanTop, oceanBottom)))
            .onSizeChanged { canvasSize = it }
            .testTag("risk_world_map_canvas")
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val w = canvasSize.width.toFloat()
                    val h = canvasSize.height.toFloat()
                    if (w <= 0f || h <= 0f) return@detectTransformGestures
                    val (nextScale, nextPan) = RiskMapViewportMath.applyFocalZoomAndPan(
                        currentScale = scaleAnim.value,
                        currentPan = Offset(panXAnim.value, panYAnim.value),
                        zoomFactor = zoom,
                        panDelta = pan,
                        centroid = centroid,
                        viewportWidth = w,
                        viewportHeight = h,
                    )
                    scope.launch {
                        scaleAnim.snapTo(nextScale)
                        panXAnim.snapTo(nextPan.x)
                        panYAnim.snapTo(nextPan.y)
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        val w = canvasSize.width.toFloat()
                        val h = canvasSize.height.toFloat()
                        if (scaleAnim.value > 1.45f) {
                            animateCameraTo(1f, Offset.Zero)
                        } else {
                            val mapPt = RiskMapViewportMath.screenToMap(
                                screenPt = tapOffset,
                                scale = scaleAnim.value,
                                panOffset = Offset(panXAnim.value, panYAnim.value),
                                viewportWidth = w,
                                viewportHeight = h,
                            )
                            if (mapPt != null) {
                                focusOnMapPoint(mapPt, targetScale = 2.25f)
                            }
                        }
                    },
                    onTap = { tapOffset ->
                        val w = canvasSize.width.toFloat()
                        val h = canvasSize.height.toFloat()
                        val mapPt = RiskMapViewportMath.screenToMap(
                            screenPt = tapOffset,
                            scale = scaleAnim.value,
                            panOffset = Offset(panXAnim.value, panYAnim.value),
                            viewportWidth = w,
                            viewportHeight = h,
                        ) ?: return@detectTapGestures
                        val hitId = RiskMapViewportMath.hitTestTerritory(mapPt)
                        if (hitId != null) {
                            latestOnTerritoryTapped(hitId)
                        }
                    },
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val base = RiskMapViewportMath.computeBaseTransform(w, h)
            val effectiveScale = base.baseScale * scale

            fun toScreen(pt: MapPoint): Offset =
                RiskMapViewportMath.mapToScreen(pt, scale, panOffset, w, h)

            // 1. Cartographic Graticule Grid (latitude & longitude hairlines)
            for (gx in 1..9) {
                val xMap = gx * 100f
                drawLine(
                    graticuleColor,
                    toScreen(MapPoint(xMap, 0f)),
                    toScreen(MapPoint(xMap, RiskWorldAtlas.MAP_HEIGHT)),
                    strokeWidth = 1f,
                )
            }
            for (gy in 1..4) {
                val yMap = gy * 108f
                drawLine(
                    graticuleColor,
                    toScreen(MapPoint(0f, yMap)),
                    toScreen(MapPoint(RiskWorldAtlas.MAP_WIDTH, yMap)),
                    strokeWidth = 1f,
                )
            }

            // 2. Vintage Compass Rose Watermark in South Atlantic
            drawCompassWatermark(
                center = toScreen(MapPoint(365f, 445f)),
                radius = 30f * effectiveScale,
                color = BurnishedGoldBright.copy(alpha = 0.24f),
            )

            // 3. Sea-Lane Dashed Routes (including Alaska <-> Kamchatka Pacific wrap-around)
            val seaDash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            for (lane in RiskWorldAtlas.seaLanes) {
                val fromDef = RiskWorldAtlas.byId[lane.fromId] ?: continue
                val toDef = RiskWorldAtlas.byId[lane.toId] ?: continue
                if (lane.isWrapAround) {
                    val leftFrom = toScreen(fromDef.center)
                    val leftEdge = toScreen(MapPoint(6f, fromDef.center.y))
                    drawLine(seaLaneColor, leftFrom, leftEdge, strokeWidth = 2.2f, pathEffect = seaDash)

                    val rightTo = toScreen(toDef.center)
                    val rightEdge = toScreen(MapPoint(RiskWorldAtlas.MAP_WIDTH - 6f, toDef.center.y))
                    drawLine(seaLaneColor, rightTo, rightEdge, strokeWidth = 2.2f, pathEffect = seaDash)
                } else {
                    drawLine(seaLaneColor, toScreen(fromDef.center), toScreen(toDef.center), strokeWidth = 2f, pathEffect = seaDash)
                }
            }

            // 4. Draw all 42 Classic Territory Polygons (with subtle coastal shadow + faction fill)
            for (def in RiskWorldAtlas.territories) {
                val tState = state.territories[def.id]
                val ownerColor = tState?.ownerId?.let { playerColorMap[it] }
                val continentTint = Color(def.continent.tintHex)

                val fillColor = when {
                    ownerColor != null -> lerpColor(ownerColor, continentTint, 0.16f).copy(
                        alpha = if (def.id == selectedOriginId || def.id == selectedTargetId) 0.96f else 0.85f
                    )
                    else -> lerpColor(neutralLandFill, continentTint, 0.22f)
                }

                val path = Path().apply {
                    def.polygon.forEachIndexed { idx, pt ->
                        val s = toScreen(pt)
                        if (idx == 0) moveTo(s.x, s.y) else lineTo(s.x, s.y)
                    }
                    close()
                }

                drawPath(path = path, color = fillColor)

                val isOrigin = def.id == selectedOriginId
                val isTarget = def.id == selectedTargetId
                val isAttackable = def.id in validAttackTargets
                val isFortifiable = def.id in validFortifyTargets
                val isJustConquered = def.id == lastConqueredTerritoryId
                val isClaimable = phase == RiskPhase.SETUP_CLAIM && tState?.ownerId == null
                val isReinforceable = (phase == RiskPhase.REINFORCE || phase == RiskPhase.SETUP_REINFORCE) &&
                    tState?.ownerId == activePlayer?.id && activePlayer?.isBot == false

                val pulseVal = if (isAttackable || isFortifiable || isJustConquered || isClaimable) {
                    pulseState.value
                } else 0.5f
                val strokeColor = when {
                    isOrigin -> BurnishedGoldBright
                    isTarget -> Color(0xFFFF4F4F)
                    isAttackable -> Color(0xFFFF6B57).copy(alpha = 0.65f + 0.35f * pulseVal)
                    isFortifiable -> Color(0xFF4BE0AE).copy(alpha = 0.65f + 0.35f * pulseVal)
                    isJustConquered -> BurnishedGoldBright.copy(alpha = 0.7f + 0.3f * pulseVal)
                    isClaimable -> BurnishedGoldBright.copy(alpha = 0.5f + 0.35f * pulseVal)
                    isReinforceable -> BurnishedGold.copy(alpha = 0.55f)
                    else -> borderInk
                }
                val strokeWidth = when {
                    isOrigin || isTarget -> 3.6f * scale.coerceAtMost(1.8f)
                    isAttackable || isFortifiable || isJustConquered -> 2.8f
                    else -> 1.35f
                }

                drawPath(
                    path = path,
                    color = strokeColor,
                    style = Stroke(width = strokeWidth, join = StrokeJoin.Round),
                )
            }

            // 5. Attack & Fortify Tactical Vectors
            if (selectedOriginId != null) {
                val originDef = RiskWorldAtlas.byId[selectedOriginId]
                if (originDef != null) {
                    val pFrom = toScreen(originDef.center)
                    if (phase == RiskPhase.ATTACK) {
                        val targetsToDraw = if (selectedTargetId != null) listOf(selectedTargetId) else validAttackTargets.toList()
                        for (tId in targetsToDraw) {
                            val tDef = RiskWorldAtlas.byId[tId] ?: continue
                            val isWrap = (selectedOriginId == "alaska" && tId == "kamchatka") ||
                                (selectedOriginId == "kamchatka" && tId == "alaska")
                            if (!isWrap) {
                                val pTo = toScreen(tDef.center)
                                val isChosen = tId == selectedTargetId
                                drawLine(
                                    color = if (isChosen) Color(0xFFFF4D4D) else Color(0xCCFF6B57),
                                    start = pFrom,
                                    end = pTo,
                                    strokeWidth = if (isChosen) 4.5f else 2.5f,
                                    cap = StrokeCap.Round,
                                    pathEffect = if (isChosen) null else PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f),
                                )
                            }
                        }
                    } else if (phase == RiskPhase.FORTIFY && selectedTargetId != null) {
                        val tDef = RiskWorldAtlas.byId[selectedTargetId]
                        if (tDef != null) {
                            drawLine(
                                color = Color(0xFF4BE0AE),
                                start = pFrom,
                                end = toScreen(tDef.center),
                                strokeWidth = 4f,
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f),
                            )
                        }
                    }
                }
            }

            // 6. Continent Bonus Watermarks
            continentWatermarkPaint.textSize = (11.5f * effectiveScale).coerceIn(10f, 22f)
            continentWatermarkPaint.color = BurnishedGoldBright.copy(alpha = 0.65f).toArgb()
            val continentAnchors = listOf(
                Triple(MapPoint(195f, 56f), "NA +5", "آمریکای شمالی +۵"),
                Triple(MapPoint(275f, 495f), "SA +2", "آمریکای جنوبی +۲"),
                Triple(MapPoint(475f, 68f), "EU +5", "اروپا +۵"),
                Triple(MapPoint(525f, 470f), "AF +3", "آفریقا +۳"),
                Triple(MapPoint(745f, 52f), "AS +7", "آسیا +۷"),
                Triple(MapPoint(855f, 498f), "AU +2", "استرالیا +۲"),
            )
            for ((pt, en, fa) in continentAnchors) {
                val sp = toScreen(pt)
                drawContext.canvas.nativeCanvas.drawText(
                    if (strings.isPersian) fa else en,
                    sp.x,
                    sp.y,
                    continentWatermarkPaint,
                )
            }

            // 7. Visual Data Layer: Owner Flag Pennants + Troop Count Medallions + Staged +N Badges + Labels
            val badgeRadius = (11.5f * effectiveScale).coerceIn(10.5f, 22f)
            armyCountPaint.textSize = (badgeRadius * 1.18f).coerceIn(11f, 24f)
            territoryLabelPaint.textSize = (8.8f * effectiveScale).coerceIn(9.5f, 16.5f)
            territoryLabelPaint.color = IvoryCardSurface.toArgb()

            for (def in RiskWorldAtlas.territories) {
                val tState = state.territories[def.id]
                val armies = tState?.armies ?: 0
                val owner = tState?.ownerId?.let { playerByIdMap[it] }
                val ownerColor = owner?.let { playerColorMap[it.id] } ?: Color(0xFF5D5348)
                val center = toScreen(def.center)

                val isSelected = def.id == selectedOriginId || def.id == selectedTargetId
                val stagedAdded = stagedReinforceTotals[def.id] ?: 0
                val r = if (isSelected) badgeRadius * 1.18f else badgeRadius

                // Owner Flag Pennant anchored at top-right of the troop medallion
                if (showOwnerFlagsLayer && owner != null) {
                    drawOwnerFlagPennant(
                        anchor = center + Offset(r * 0.72f, -r * 0.12f),
                        scale = (effectiveScale * 0.92f).coerceIn(0.68f, 1.55f),
                        factionColor = ownerColor,
                        colorIndex = owner.colorIndex,
                        highlighted = isSelected || stagedAdded > 0,
                    )
                }

                // Medallion drop shadow & core disc
                drawCircle(
                    color = Color.Black.copy(alpha = 0.45f),
                    radius = r + 1.6f,
                    center = center + Offset(0f, 1.8f),
                )
                drawCircle(
                    color = ownerColor,
                    radius = r,
                    center = center,
                )
                drawCircle(
                    color = when {
                        isSelected -> BurnishedGoldBright
                        stagedAdded > 0 -> Color(0xFF58F0B6)
                        else -> IvoryCardSurface.copy(alpha = 0.92f)
                    },
                    radius = r,
                    center = center,
                    style = Stroke(width = if (isSelected || stagedAdded > 0) 2.6f else 1.5f),
                )

                val countText = if (armies > 0) strings.digits(armies) else "·"
                val textY = center.y - (armyCountPaint.descent() + armyCountPaint.ascent()) / 2f
                drawContext.canvas.nativeCanvas.drawText(countText, center.x, textY, armyCountPaint)

                // Staged reinforcement delta badge (+N) in Imperial Jade during Reinforce phase
                if (stagedAdded > 0) {
                    val deltaCenter = center + Offset(-r * 0.92f, -r * 0.88f)
                    val deltaR = (r * 0.62f).coerceIn(7.5f, 13f)
                    drawCircle(color = ImperialJade, radius = deltaR, center = deltaCenter)
                    drawCircle(color = BurnishedGoldBright, radius = deltaR, center = deltaCenter, style = Stroke(width = 1.2f))
                    territoryLabelPaint.textSize = (deltaR * 1.1f).coerceIn(8f, 13f)
                    territoryLabelPaint.color = IvoryCardSurface.toArgb()
                    val deltaY = deltaCenter.y - (territoryLabelPaint.descent() + territoryLabelPaint.ascent()) / 2f
                    drawContext.canvas.nativeCanvas.drawText("+${strings.digits(stagedAdded)}", deltaCenter.x, deltaY, territoryLabelPaint)
                    territoryLabelPaint.textSize = (8.8f * effectiveScale).coerceIn(9.5f, 16.5f)
                }

                if (scale >= 1.32f || isSelected) {
                    val label = def.name(strings.isPersian)
                    val labelY = center.y + r + territoryLabelPaint.textSize * 0.95f
                    territoryLabelPaint.setShadowLayer(3f, 0f, 1f, android.graphics.Color.BLACK)
                    drawContext.canvas.nativeCanvas.drawText(label, center.x, labelY, territoryLabelPaint)
                }
            }
        }

        // Top-Start: Inspected Territory Pill OR Quick Continent Focus Ribbon
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Quick Continent Jump Chips for effortless scroll & zoom navigation on phones
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .testTag("risk_continent_jump_bar"),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                RiskContinent.entries.forEach { continent ->
                    val shortCode = when (continent) {
                        RiskContinent.NORTH_AMERICA -> if (strings.isPersian) "ش.آمریکا" else "NA"
                        RiskContinent.SOUTH_AMERICA -> if (strings.isPersian) "ج.آمریکا" else "SA"
                        RiskContinent.EUROPE -> if (strings.isPersian) "اروپا" else "EU"
                        RiskContinent.AFRICA -> if (strings.isPersian) "آفریقا" else "AF"
                        RiskContinent.ASIA -> if (strings.isPersian) "آسیا" else "AS"
                        RiskContinent.AUSTRALIA -> if (strings.isPersian) "استرالیا" else "AU"
                    }
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            ContinentFocusCenters[continent]?.let { focusOnMapPoint(it, targetScale = 2.15f) }
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = MahoganyInk.copy(alpha = 0.80f),
                        border = BorderStroke(1.dp, Color(continent.tintHex).copy(alpha = 0.85f)),
                        modifier = Modifier.testTag("risk_jump_${continent.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(Color(continent.tintHex), CircleShape),
                            )
                            Text(
                                text = "$shortCode +${strings.digits(continent.bonusArmies)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = IvoryCardSurface,
                            )
                        }
                    }
                }
            }

            // Inspected / Focused Territory Pill
            val focusId = selectedTargetId ?: selectedOriginId ?: lastConqueredTerritoryId
            if (focusId != null) {
                val def = RiskWorldAtlas.byId[focusId]
                val tState = state.territories[focusId]
                val owner = state.playerById(tState?.ownerId)
                if (def != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MahoganyInk.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, BurnishedGold),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(
                                        color = owner?.let { riskFactionColor(it.colorIndex) } ?: BurnishedGold,
                                        shape = CircleShape,
                                    )
                            )
                            Column {
                                Text(
                                    text = def.name(strings.isPersian),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryCardSurface,
                                )
                                Text(
                                    text = "${def.continent.title(strings.isPersian)} (+${strings.digits(def.continent.bonusArmies)}) · ${strings.digits(tState?.armies ?: 0)} ${strings.armiesLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BurnishedGoldBright,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top-End: Visual Data Layer Toggle Chip (Owner Flags + Troop Counts)
        Surface(
            onClick = {
                haptics.cardTap()
                showOwnerFlagsLayer = !showOwnerFlagsLayer
            },
            shape = RoundedCornerShape(999.dp),
            color = if (showOwnerFlagsLayer) MahoganyInk.copy(alpha = 0.88f) else MahoganyInk.copy(alpha = 0.62f),
            border = BorderStroke(
                1.dp,
                if (showOwnerFlagsLayer) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.45f),
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 42.dp, end = 10.dp)
                .testTag("risk_map_data_layer_toggle"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = strings.dataLayerFlagsLabel,
                    tint = if (showOwnerFlagsLayer) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.7f),
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = if (showOwnerFlagsLayer) strings.dataLayerFlagsLabel else strings.dataLayerCompactLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = IvoryCardSurface,
                )
            }
        }

        // Bottom-Start: Interactive Live Mini-Map Viewport Radar when zoomed in (> 1.15x)
        // OR Glanceable Faction Force Legend when at overview zoom (<= 1.15x)
        if (scale > 1.15f && canvasSize.width > 0 && canvasSize.height > 0) {
            RiskMiniMapIndicator(
                state = state,
                playerColorMap = playerColorMap,
                scale = scale,
                panOffset = panOffset,
                viewportSize = canvasSize,
                onNavigateToMapPoint = { targetMapPt ->
                    val w = canvasSize.width.toFloat()
                    val h = canvasSize.height.toFloat()
                    val nextPan = RiskMapViewportMath.panToCenterMapPoint(
                        mapTarget = targetMapPt,
                        targetScale = scaleAnim.value,
                        viewportWidth = w,
                        viewportHeight = h,
                    )
                    scope.launch {
                        panXAnim.snapTo(nextPan.x)
                        panYAnim.snapTo(nextPan.y)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .testTag("risk_minimap_indicator"),
            )
        } else if (showOwnerFlagsLayer) {
            RiskFactionForceLegend(
                state = state,
                strings = strings,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 8.dp, bottom = 8.dp, end = 66.dp)
                    .testTag("risk_map_faction_legend"),
            )
        }

        // Bottom-End: Accessible 48.dp Zoom In / Zoom Out / Reset Fit Controls + Zoom Level Pill
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MahoganyInk.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
            ) {
                val pct = (scale * 100f).roundToInt()
                Text(
                    text = "${strings.digits(pct)}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = BurnishedGoldBright,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            MapZoomButton(
                icon = Icons.Default.Add,
                contentDescription = "Zoom In",
                testTag = "risk_map_zoom_in",
                onClick = {
                    haptics.cardTap()
                    val next = (scale + 0.55f).coerceIn(RiskMapViewportMath.MIN_SCALE, RiskMapViewportMath.MAX_SCALE)
                    animateCameraTo(next, panOffset)
                },
            )
            MapZoomButton(
                icon = Icons.Default.Remove,
                contentDescription = "Zoom Out",
                testTag = "risk_map_zoom_out",
                onClick = {
                    haptics.cardTap()
                    val next = (scale - 0.55f).coerceIn(RiskMapViewportMath.MIN_SCALE, RiskMapViewportMath.MAX_SCALE)
                    animateCameraTo(next, if (next <= 1.05f) Offset.Zero else panOffset)
                },
            )
            if (scale > 1.02f || panOffset != Offset.Zero) {
                MapZoomButton(
                    icon = Icons.Default.CenterFocusStrong,
                    contentDescription = strings.zoomResetLabel,
                    testTag = "risk_map_zoom_reset",
                    onClick = {
                        haptics.cardTap()
                        animateCameraTo(1f, Offset.Zero)
                    },
                )
            }
        }
    }
}

@Composable
private fun RiskMiniMapIndicator(
    state: RiskGameState,
    playerColorMap: Map<String, Color>,
    scale: Float,
    panOffset: Offset,
    viewportSize: IntSize,
    onNavigateToMapPoint: (MapPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestNavigate by rememberUpdatedState(onNavigateToMapPoint)
    var miniSize by remember { mutableStateOf(IntSize.Zero) }

    fun jumpFromLocalOffset(localPos: Offset) {
        if (miniSize.width <= 0 || miniSize.height <= 0) return
        val nx = (localPos.x / miniSize.width.toFloat()).coerceIn(0f, 1f)
        val ny = (localPos.y / miniSize.height.toFloat()).coerceIn(0f, 1f)
        latestNavigate(
            MapPoint(
                x = nx * RiskWorldAtlas.MAP_WIDTH,
                y = ny * RiskWorldAtlas.MAP_HEIGHT,
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MahoganyInk.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, BurnishedGold),
        modifier = modifier.size(width = 104.dp, height = 58.dp),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .onSizeChanged { miniSize = it }
                .pointerInput(Unit) {
                    detectTapGestures { offset -> jumpFromLocalOffset(offset) }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        jumpFromLocalOffset(change.position)
                    }
                }
        ) {
            val mw = size.width
            val mh = size.height
            // Draw all 42 territory dots colored by owner faction (or continent tint if unclaimed)
            for (def in RiskWorldAtlas.territories) {
                val x = (def.center.x / RiskWorldAtlas.MAP_WIDTH) * mw
                val y = (def.center.y / RiskWorldAtlas.MAP_HEIGHT) * mh
                val ownerColor = state.territories[def.id]?.ownerId?.let { playerColorMap[it] }
                drawCircle(
                    color = ownerColor ?: Color(def.continent.tintHex).copy(alpha = 0.78f),
                    radius = 1.9f,
                    center = Offset(x, y),
                )
            }
            // Project visible viewport rectangle into map space
            val w = viewportSize.width.toFloat()
            val h = viewportSize.height.toFloat()
            val topLeft = RiskMapViewportMath.screenToMap(Offset.Zero, scale, panOffset, w, h) ?: return@Canvas
            val bottomRight = RiskMapViewportMath.screenToMap(Offset(w, h), scale, panOffset, w, h) ?: return@Canvas
            val rx1 = ((topLeft.x / RiskWorldAtlas.MAP_WIDTH).coerceIn(0f, 1f)) * mw
            val ry1 = ((topLeft.y / RiskWorldAtlas.MAP_HEIGHT).coerceIn(0f, 1f)) * mh
            val rx2 = ((bottomRight.x / RiskWorldAtlas.MAP_WIDTH).coerceIn(0f, 1f)) * mw
            val ry2 = ((bottomRight.y / RiskWorldAtlas.MAP_HEIGHT).coerceIn(0f, 1f)) * mh
            drawRoundRect(
                color = BurnishedGoldBright,
                topLeft = Offset(rx1, ry1),
                size = Size((rx2 - rx1).coerceAtLeast(8f), (ry2 - ry1).coerceAtLeast(6f)),
                cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(width = 1.5f),
            )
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
        color = MahoganyInk.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, BurnishedGold),
        modifier = Modifier.size(48.dp),
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .testTag(testTag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = BurnishedGoldBright,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

private fun DrawScope.drawOwnerFlagPennant(
    anchor: Offset,
    scale: Float,
    factionColor: Color,
    colorIndex: Int,
    highlighted: Boolean,
) {
    val poleHeight = 16.5f * scale
    val flagW = 14.5f * scale
    val flagH = 8.8f * scale
    val poleTop = Offset(anchor.x, anchor.y - poleHeight)

    // Brass flagpole shadow & shaft
    drawLine(
        color = Color.Black.copy(alpha = 0.45f),
        start = anchor + Offset(1f, 0.8f),
        end = poleTop + Offset(1f, 0.8f),
        strokeWidth = 2.0f * scale.coerceAtMost(1.25f),
        cap = StrokeCap.Round,
    )
    drawLine(
        color = if (highlighted) BurnishedGoldBright else BurnishedGold,
        start = anchor,
        end = poleTop,
        strokeWidth = 1.6f * scale.coerceAtMost(1.25f),
        cap = StrokeCap.Round,
    )

    // Swallowtail heraldic flag banner
    val pennant = Path().apply {
        moveTo(poleTop.x, poleTop.y + 1f * scale)
        lineTo(poleTop.x + flagW, poleTop.y + 1.6f * scale)
        lineTo(poleTop.x + flagW * 0.78f, poleTop.y + 1f * scale + flagH * 0.5f)
        lineTo(poleTop.x + flagW, poleTop.y + 1f * scale + flagH)
        lineTo(poleTop.x, poleTop.y + 1f * scale + flagH)
        close()
    }
    drawPath(path = pennant, color = factionColor)
    drawPath(
        path = pennant,
        color = if (highlighted) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.88f),
        style = Stroke(width = 1.0f * scale.coerceAtMost(1.2f), join = StrokeJoin.Round),
    )

    // Distinct heraldic geometric emblem inside each faction flag for instant recognition
    val emblemCenter = Offset(poleTop.x + flagW * 0.38f, poleTop.y + 1f * scale + flagH * 0.5f)
    val er = (flagH * 0.24f).coerceAtLeast(1.4f)
    when (colorIndex.coerceIn(0, 5)) {
        0 -> { // Crimson: Diamond star
            val diamond = Path().apply {
                moveTo(emblemCenter.x, emblemCenter.y - er)
                lineTo(emblemCenter.x + er, emblemCenter.y)
                lineTo(emblemCenter.x, emblemCenter.y + er)
                lineTo(emblemCenter.x - er, emblemCenter.y)
                close()
            }
            drawPath(diamond, IvoryCardSurface)
        }
        1 -> { // Jade: Chevron
            drawLine(IvoryCardSurface, Offset(emblemCenter.x - er, emblemCenter.y + er * 0.5f), Offset(emblemCenter.x, emblemCenter.y - er * 0.7f), strokeWidth = 1.3f)
            drawLine(IvoryCardSurface, Offset(emblemCenter.x, emblemCenter.y - er * 0.7f), Offset(emblemCenter.x + er, emblemCenter.y + er * 0.5f), strokeWidth = 1.3f)
        }
        2 -> { // Cobalt: Cross
            drawLine(IvoryCardSurface, Offset(emblemCenter.x - er, emblemCenter.y), Offset(emblemCenter.x + er, emblemCenter.y), strokeWidth = 1.2f)
            drawLine(IvoryCardSurface, Offset(emblemCenter.x, emblemCenter.y - er), Offset(emblemCenter.x, emblemCenter.y + er), strokeWidth = 1.2f)
        }
        3 -> { // Amber: Sun disc
            drawCircle(IvoryCardSurface, radius = er * 0.85f, center = emblemCenter)
        }
        4 -> { // Plum: Horizontal royal bar
            drawLine(BurnishedGoldBright, Offset(poleTop.x + 1.5f * scale, emblemCenter.y), Offset(poleTop.x + flagW * 0.72f, emblemCenter.y), strokeWidth = 1.6f)
        }
        else -> { // Copper: Diagonal sash
            drawLine(IvoryCardSurface, Offset(emblemCenter.x - er, emblemCenter.y + er), Offset(emblemCenter.x + er, emblemCenter.y - er), strokeWidth = 1.4f)
        }
    }

    // Gold finial knob at flagpole tip
    drawCircle(
        color = BurnishedGoldBright,
        radius = 1.6f * scale.coerceAtMost(1.3f),
        center = poleTop,
    )
}

@Composable
private fun RiskFactionForceLegend(
    state: RiskGameState,
    strings: RiskStringBundle,
    modifier: Modifier = Modifier,
) {
    val living = remember(state.players, state.territories) {
        state.players.filter { !it.isEliminated }.map { p ->
            Triple(
                p,
                RiskEngine.territoryCountFor(state, p.id),
                RiskEngine.totalArmiesFor(state, p.id),
            )
        }
    }
    if (living.isEmpty()) return

    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        living.forEach { (player, territories, armies) ->
            val factionColor = riskFactionColor(player.colorIndex)
            val isTurn = state.activePlayer()?.id == player.id
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MahoganyInk.copy(alpha = if (isTurn) 0.90f else 0.76f),
                border = BorderStroke(
                    width = if (isTurn) 1.3.dp else 1.dp,
                    color = if (isTurn) BurnishedGoldBright else factionColor.copy(alpha = 0.85f),
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Flag,
                        contentDescription = null,
                        tint = factionColor,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = "${strings.digits(territories)}·${strings.digits(armies)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (isTurn) FontWeight.ExtraBold else FontWeight.SemiBold,
                        ),
                        color = IvoryCardSurface,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawCompassWatermark(center: Offset, radius: Float, color: Color) {
    drawCircle(color = color, radius = radius, center = center, style = Stroke(width = 1.4f))
    drawCircle(color = color, radius = radius * 0.65f, center = center, style = Stroke(width = 0.9f))
    for (angleDeg in listOf(0, 45, 90, 135, 180, 225, 270, 315)) {
        val rad = Math.toRadians(angleDeg.toDouble())
        val len = if (angleDeg % 90 == 0) radius * 1.15f else radius * 0.72f
        val end = Offset(
            center.x + (cos(rad) * len).toFloat(),
            center.y + (sin(rad) * len).toFloat(),
        )
        drawLine(color = color, start = center, end = end, strokeWidth = if (angleDeg % 90 == 0) 1.8f else 1f)
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f,
    )
}
