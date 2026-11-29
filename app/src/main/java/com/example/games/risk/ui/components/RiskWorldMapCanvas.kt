package com.example.games.risk.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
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
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.MapPoint
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.riskFactionColor
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Interactive Pan-and-Zoom Classic 42-Territory Risk World Map Canvas.
 * Supports pinch zoom (1.0x..2.8x), drag pan, floating zoom controls,
 * sea-lanes including Alaska<->Kamchatka wrap-around, phase highlights,
 * animated attack vectors, fortify supply routes, and crisp army medallions.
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
    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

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

    // Animated pulse for active selection & attack targets
    val infiniteTransition = rememberInfiniteTransition(label = "risk_map_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    // Reusable Paints for army count badges & zoomed territory labels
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

    fun clampPan(rawPan: Offset, currentScale: Float, size: IntSize): Offset {
        if (size.width == 0 || size.height == 0) return Offset.Zero
        val maxX = ((size.width * (currentScale - 1f)) * 0.55f) + 60f
        val maxY = ((size.height * (currentScale - 1f)) * 0.55f) + 40f
        return Offset(
            x = rawPan.x.coerceIn(-maxX, maxX),
            y = rawPan.y.coerceIn(-maxY, maxY),
        )
    }

    fun computeBaseTransform(w: Float, h: Float): Triple<Float, Float, Float> {
        val baseScale = min(w / RiskWorldAtlas.MAP_WIDTH, h / RiskWorldAtlas.MAP_HEIGHT) * 0.96f
        val baseOffsetX = (w - RiskWorldAtlas.MAP_WIDTH * baseScale) / 2f
        val baseOffsetY = (h - RiskWorldAtlas.MAP_HEIGHT * baseScale) / 2f
        return Triple(baseScale, baseOffsetX, baseOffsetY)
    }

    fun screenToMap(screenPt: Offset): MapPoint? {
        if (canvasSize.width == 0 || canvasSize.height == 0) return null
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()
        val (baseScale, baseOffX, baseOffY) = computeBaseTransform(w, h)
        val cx = w / 2f
        val cy = h / 2f
        val unscaledX = (screenPt.x - cx - panOffset.x) / scale + cx
        val unscaledY = (screenPt.y - cy - panOffset.y) / scale + cy
        val mapX = (unscaledX - baseOffX) / baseScale
        val mapY = (unscaledY - baseOffY) / baseScale
        return MapPoint(mapX, mapY)
    }

    fun mapToScreen(pt: MapPoint, w: Float, h: Float): Offset {
        val (baseScale, baseOffX, baseOffY) = computeBaseTransform(w, h)
        val cx = w / 2f
        val cy = h / 2f
        val bx = baseOffX + pt.x * baseScale
        val by = baseOffY + pt.y * baseScale
        val sx = (bx - cx) * scale + cx + panOffset.x
        val sy = (by - cy) * scale + cy + panOffset.y
        return Offset(sx, sy)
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
                detectTransformGestures { _, pan, zoom, _ ->
                    val nextScale = (scale * zoom).coerceIn(1f, 2.8f)
                    val nextPan = clampPan(panOffset + pan, nextScale, canvasSize)
                    scale = nextScale
                    panOffset = nextPan
                }
            }
            .pointerInput(state.revision, selectedOriginId, selectedTargetId) {
                detectTapGestures { tapOffset ->
                    val mapPt = screenToMap(tapOffset) ?: return@detectTapGestures
                    val hitId = hitTestTerritory(mapPt)
                    if (hitId != null) {
                        onTerritoryTapped(hitId)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val (baseScale, _, _) = computeBaseTransform(w, h)
            val effectiveScale = baseScale * scale

            // 1. Cartographic Graticule Grid (latitude & longitude hairlines)
            for (gx in 1..9) {
                val xMap = gx * 100f
                val p1 = mapToScreen(MapPoint(xMap, 0f), w, h)
                val p2 = mapToScreen(MapPoint(xMap, RiskWorldAtlas.MAP_HEIGHT), w, h)
                drawLine(graticuleColor, p1, p2, strokeWidth = 1f)
            }
            for (gy in 1..4) {
                val yMap = gy * 108f
                val p1 = mapToScreen(MapPoint(0f, yMap), w, h)
                val p2 = mapToScreen(MapPoint(RiskWorldAtlas.MAP_WIDTH, yMap), w, h)
                drawLine(graticuleColor, p1, p2, strokeWidth = 1f)
            }

            // 2. Vintage Compass Rose Watermark in South Atlantic
            drawCompassWatermark(
                center = mapToScreen(MapPoint(365f, 445f), w, h),
                radius = 30f * effectiveScale,
                color = BurnishedGoldBright.copy(alpha = 0.24f),
            )

            // 3. Sea-Lane Dashed Routes (including Alaska <-> Kamchatka wrap-around)
            val seaDash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            for (lane in RiskWorldAtlas.seaLanes) {
                val fromDef = RiskWorldAtlas.byId[lane.fromId] ?: continue
                val toDef = RiskWorldAtlas.byId[lane.toId] ?: continue
                if (lane.isWrapAround) {
                    val leftFrom = mapToScreen(fromDef.center, w, h)
                    val leftEdge = mapToScreen(MapPoint(6f, fromDef.center.y), w, h)
                    drawLine(seaLaneColor, leftFrom, leftEdge, strokeWidth = 2.2f, pathEffect = seaDash)

                    val rightTo = mapToScreen(toDef.center, w, h)
                    val rightEdge = mapToScreen(MapPoint(RiskWorldAtlas.MAP_WIDTH - 6f, toDef.center.y), w, h)
                    drawLine(seaLaneColor, rightTo, rightEdge, strokeWidth = 2.2f, pathEffect = seaDash)
                } else {
                    val pA = mapToScreen(fromDef.center, w, h)
                    val pB = mapToScreen(toDef.center, w, h)
                    drawLine(seaLaneColor, pA, pB, strokeWidth = 2f, pathEffect = seaDash)
                }
            }

            // 4. Draw all 42 Territory Polygons
            for (def in RiskWorldAtlas.territories) {
                val tState = state.territories[def.id]
                val ownerColor = tState?.ownerId?.let { playerColorMap[it] }
                val continentTint = Color(def.continent.tintHex)

                val fillColor = when {
                    ownerColor != null -> lerpColor(ownerColor, continentTint, 0.16f).copy(
                        alpha = if (def.id == selectedOriginId || def.id == selectedTargetId) 0.96f else 0.84f
                    )
                    else -> lerpColor(neutralLandFill, continentTint, 0.22f)
                }

                val path = Path().apply {
                    def.polygon.forEachIndexed { idx, pt ->
                        val s = mapToScreen(pt, w, h)
                        if (idx == 0) moveTo(s.x, s.y) else lineTo(s.x, s.y)
                    }
                    close()
                }

                drawPath(path = path, color = fillColor)

                // Phase-aware highlighting border
                val isOrigin = def.id == selectedOriginId
                val isTarget = def.id == selectedTargetId
                val isAttackable = def.id in validAttackTargets
                val isFortifiable = def.id in validFortifyTargets
                val isJustConquered = def.id == lastConqueredTerritoryId
                val isClaimable = phase == RiskPhase.SETUP_CLAIM && tState?.ownerId == null
                val isReinforceable = (phase == RiskPhase.REINFORCE || phase == RiskPhase.SETUP_REINFORCE) &&
                    tState?.ownerId == activePlayer?.id && activePlayer?.isBot == false

                val strokeColor = when {
                    isOrigin -> BurnishedGoldBright
                    isTarget -> Color(0xFFFF4F4F)
                    isAttackable -> Color(0xFFFF6B57).copy(alpha = 0.65f + 0.35f * pulse)
                    isFortifiable -> Color(0xFF4BE0AE).copy(alpha = 0.65f + 0.35f * pulse)
                    isJustConquered -> BurnishedGoldBright.copy(alpha = 0.7f + 0.3f * pulse)
                    isClaimable -> BurnishedGoldBright.copy(alpha = 0.5f + 0.35f * pulse)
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
                    val pFrom = mapToScreen(originDef.center, w, h)
                    if (phase == RiskPhase.ATTACK) {
                        val targetsToDraw = if (selectedTargetId != null) listOf(selectedTargetId) else validAttackTargets.toList()
                        for (tId in targetsToDraw) {
                            val tDef = RiskWorldAtlas.byId[tId] ?: continue
                            val isWrap = (selectedOriginId == "alaska" && tId == "kamchatka") ||
                                (selectedOriginId == "kamchatka" && tId == "alaska")
                            if (!isWrap) {
                                val pTo = mapToScreen(tDef.center, w, h)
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
                            val pTo = mapToScreen(tDef.center, w, h)
                            drawLine(
                                color = Color(0xFF4BE0AE),
                                start = pFrom,
                                end = pTo,
                                strokeWidth = 4f,
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f),
                            )
                        }
                    }
                }
            }

            // 6. Continent Bonus Watermarks (subtle gilded labels)
            continentWatermarkPaint.textSize = (11.5f * effectiveScale).coerceIn(10f, 22f)
            continentWatermarkPaint.color = BurnishedGoldBright.copy(alpha = 0.62f).toArgb()
            val continentAnchors = listOf(
                Triple(MapPoint(195f, 62f), "NA +5", "آمریکای شمالی +۵"),
                Triple(MapPoint(275f, 495f), "SA +2", "آمریکای جنوبی +۲"),
                Triple(MapPoint(475f, 68f), "EU +5", "اروپا +۵"),
                Triple(MapPoint(525f, 470f), "AF +3", "آفریقا +۳"),
                Triple(MapPoint(745f, 52f), "AS +7", "آسیا +۷"),
                Triple(MapPoint(855f, 498f), "AU +2", "استرالیا +۲"),
            )
            for ((pt, en, fa) in continentAnchors) {
                val sp = mapToScreen(pt, w, h)
                drawContext.canvas.nativeCanvas.drawText(
                    if (strings.isPersian) fa else en,
                    sp.x,
                    sp.y,
                    continentWatermarkPaint,
                )
            }

            // 7. Army Count Medallions + Zoomed Territory Name Tags
            val badgeRadius = (11.5f * effectiveScale).coerceIn(10.5f, 21f)
            armyCountPaint.textSize = (badgeRadius * 1.18f).coerceIn(11f, 23f)
            territoryLabelPaint.textSize = (8.8f * effectiveScale).coerceIn(9.5f, 16f)
            territoryLabelPaint.color = IvoryCardSurface.toArgb()

            for (def in RiskWorldAtlas.territories) {
                val tState = state.territories[def.id]
                val armies = tState?.armies ?: 0
                val ownerColor = tState?.ownerId?.let { playerColorMap[it] } ?: Color(0xFF5D5348)
                val center = mapToScreen(def.center, w, h)

                val isSelected = def.id == selectedOriginId || def.id == selectedTargetId
                val r = if (isSelected) badgeRadius * 1.18f else badgeRadius

                // Drop shadow
                drawCircle(
                    color = Color.Black.copy(alpha = 0.42f),
                    radius = r + 1.5f,
                    center = center + Offset(0f, 1.8f),
                )
                // Faction medallion body
                drawCircle(
                    color = ownerColor,
                    radius = r,
                    center = center,
                )
                // Brass / Ivory outer ring
                drawCircle(
                    color = if (isSelected) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.92f),
                    radius = r,
                    center = center,
                    style = Stroke(width = if (isSelected) 2.6f else 1.5f),
                )

                val countText = if (armies > 0) strings.digits(armies) else "·"
                val textY = center.y - (armyCountPaint.descent() + armyCountPaint.ascent()) / 2f
                drawContext.canvas.nativeCanvas.drawText(countText, center.x, textY, armyCountPaint)

                // Show territory name when zoomed in OR selected
                if (scale >= 1.38f || isSelected) {
                    val label = def.name(strings.isPersian)
                    val labelY = center.y + r + territoryLabelPaint.textSize * 0.95f
                    territoryLabelPaint.setShadowLayer(3f, 0f, 1f, android.graphics.Color.BLACK)
                    drawContext.canvas.nativeCanvas.drawText(label, center.x, labelY, territoryLabelPaint)
                }
            }
        }

        // Floating Inspected Territory Pill (Top-Start)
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
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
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

        // Floating Pan & Zoom Controls (Bottom-End, 48.dp touch targets)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MapZoomButton(
                icon = Icons.Default.Add,
                contentDescription = "Zoom In",
                testTag = "risk_map_zoom_in",
                onClick = {
                    val next = (scale + 0.45f).coerceIn(1f, 2.8f)
                    scale = next
                    panOffset = clampPan(panOffset, next, canvasSize)
                },
            )
            MapZoomButton(
                icon = Icons.Default.Remove,
                contentDescription = "Zoom Out",
                testTag = "risk_map_zoom_out",
                onClick = {
                    val next = (scale - 0.45f).coerceIn(1f, 2.8f)
                    scale = next
                    panOffset = clampPan(panOffset, next, canvasSize)
                },
            )
            if (scale > 1.02f || panOffset != Offset.Zero) {
                MapZoomButton(
                    icon = Icons.Default.CenterFocusStrong,
                    contentDescription = strings.zoomResetLabel,
                    testTag = "risk_map_zoom_reset",
                    onClick = {
                        scale = 1f
                        panOffset = Offset.Zero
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
        color = MahoganyInk.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, BurnishedGold),
        modifier = Modifier.size(44.dp),
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = BurnishedGoldBright,
                modifier = Modifier.size(20.dp),
            )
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

/**
 * Ray-casting point-in-polygon hit-test with generous centroid fallback for small islands.
 */
private fun hitTestTerritory(pt: MapPoint): String? {
    for (def in RiskWorldAtlas.territories) {
        if (pointInPolygon(pt, def.polygon)) {
            return def.id
        }
    }
    var closestId: String? = null
    var bestDist = 42f // generous hit radius in 1000x540 map units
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
