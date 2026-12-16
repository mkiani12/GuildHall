package com.example.games.risk.ui.components

import com.example.core.theme.RiskPalette
import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.theme.rememberGuildCanvasTypefaces
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.MapPoint
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.riskFactionColor
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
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
        var bestDist = 42f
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

    private const val WORLD_EDGE_MARGIN_X = 120f
    private const val WORLD_EDGE_POLYGON_X = 52f
    const val ATTACK_AUTO_ZOOM_MIN_SCALE = 1.25f
    const val ATTACK_AUTO_ZOOM_MAX_SCALE = 2.35f

    data class AttackAutoZoomTarget(
        val scale: Float,
        val pan: Offset,
    )

    /**
     * Returns true when [territoryId] lies along the far-west ("start") or far-east ("end")
     * edge of the 2D world map (e.g. Alaska on the edge of North America, or Japan, Kamchatka,
     * New Guinea, and Eastern Australia on the eastern edge).
     */
    fun isWorldEdgeTerritory(territoryId: String): Boolean {
        val def = RiskWorldAtlas.byId[territoryId] ?: return false
        if (def.center.x <= WORLD_EDGE_MARGIN_X || def.center.x >= RiskWorldAtlas.MAP_WIDTH - WORLD_EDGE_MARGIN_X) {
            return true
        }
        val minPolyX = def.polygon.minOfOrNull { it.x } ?: def.center.x
        val maxPolyX = def.polygon.maxOfOrNull { it.x } ?: def.center.x
        return minPolyX <= WORLD_EDGE_POLYGON_X || maxPolyX >= RiskWorldAtlas.MAP_WIDTH - WORLD_EDGE_POLYGON_X
    }

    /**
     * Computes a smooth camera target framing [originId] together with all [validTargetIds]
     * during Attack selection.
     *
     * Returns null (no auto-zoom) when:
     * - [validTargetIds] is empty or viewport dimensions are not laid out yet
     * - [originId] lies on the start/end edges of the world map (e.g. Alaska, Japan, Kamchatka,
     *   New Guinea, Eastern Australia)
     * - Any valid attack crosses the Pacific wrap-around sea lane (Alaska <-> Kamchatka)
     * - Framing origin + targets spans more than 55% of the world map width
     */
    fun computeAttackAutoZoom(
        originId: String,
        validTargetIds: Set<String>,
        viewportWidth: Float,
        viewportHeight: Float,
    ): AttackAutoZoomTarget? {
        if (validTargetIds.isEmpty() || viewportWidth <= 0f || viewportHeight <= 0f) return null
        val originDef = RiskWorldAtlas.byId[originId] ?: return null
        if (isWorldEdgeTerritory(originId)) return null

        val hasWrapAroundTarget = validTargetIds.any { targetId ->
            (originId == "alaska" && targetId == "kamchatka") ||
                (originId == "kamchatka" && targetId == "alaska")
        }
        if (hasWrapAroundTarget) return null

        val involvedDefs = buildList {
            add(originDef)
            validTargetIds.forEach { tid -> RiskWorldAtlas.byId[tid]?.let(::add) }
        }
        if (involvedDefs.size < 2) return null

        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE

        for (def in involvedDefs) {
            if (def.center.x < minX) minX = def.center.x
            if (def.center.x > maxX) maxX = def.center.x
            if (def.center.y < minY) minY = def.center.y
            if (def.center.y > maxY) maxY = def.center.y
            for (pt in def.polygon) {
                if (pt.x < minX) minX = pt.x
                if (pt.x > maxX) maxX = pt.x
                if (pt.y < minY) minY = pt.y
                if (pt.y > maxY) maxY = pt.y
            }
        }

        if (maxX - minX > RiskWorldAtlas.MAP_WIDTH * 0.55f) return null

        val padX = 56f
        val padY = 54f
        val paddedMinX = (minX - padX).coerceAtLeast(0f)
        val paddedMaxX = (maxX + padX).coerceAtMost(RiskWorldAtlas.MAP_WIDTH)
        val paddedMinY = (minY - padY).coerceAtLeast(0f)
        val paddedMaxY = (maxY + padY).coerceAtMost(RiskWorldAtlas.MAP_HEIGHT)

        val boxW = (paddedMaxX - paddedMinX).coerceAtLeast(140f)
        val boxH = (paddedMaxY - paddedMinY).coerceAtLeast(110f)
        val focusCenter = MapPoint(
            x = (paddedMinX + paddedMaxX) * 0.5f,
            y = (paddedMinY + paddedMaxY) * 0.5f,
        )

        val base = computeBaseTransform(viewportWidth, viewportHeight)
        if (base.baseScale <= 0f) return null

        val scaleX = (viewportWidth * 0.82f) / (boxW * base.baseScale)
        val scaleY = (viewportHeight * 0.74f) / (boxH * base.baseScale)
        val targetScale = min(scaleX, scaleY)
            .coerceIn(ATTACK_AUTO_ZOOM_MIN_SCALE, ATTACK_AUTO_ZOOM_MAX_SCALE)

        val targetPan = panToCenterMapPoint(
            mapTarget = focusCenter,
            targetScale = targetScale,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
        )
        return AttackAutoZoomTarget(scale = targetScale, pan = targetPan)
    }
}

/**
 * Pure, mathematically guaranteed zero-overlap satellite layout for territory badges
 * (Army Medallion at center, Capital Crown at 12:00, +N Deployment at 9:30, City Citadel at 7:30,
 * Airfield at 4:30, Owner Flag Pennant at 2:30).
 */
object RiskMapBadgeLayout {
    data class BadgeCircle(
        val center: Offset,
        val radius: Float,
    )

    fun medallionRadius(effectiveScale: Float, isSelected: Boolean): Float {
        val base = (11.6f * effectiveScale).coerceIn(10.5f, 22f)
        return if (isSelected) base * 1.18f else base
    }

    /** 12:00 (-90 deg) — Home Capital Crown directly above the army medallion. */
    fun capitalCrownBadge(center: Offset, medallionRadius: Float): BadgeCircle {
        val r = (medallionRadius * 0.56f).coerceIn(6.5f, 12.0f)
        val dist = medallionRadius + r + 2.8f
        return BadgeCircle(center = center + Offset(0f, -dist), radius = r)
    }

    /** 9:30 (-160 deg) — Staged +N troop deployment badge cleanly clear of medallion, crown, and city. */
    fun stagedReinforceBadge(center: Offset, medallionRadius: Float): BadgeCircle {
        val r = (medallionRadius * 0.56f).coerceIn(7.2f, 12.2f)
        val dist = medallionRadius + r + 2.6f
        return BadgeCircle(
            center = center + Offset(-dist * 0.9397f, -dist * 0.3420f),
            radius = r,
        )
    }

    /** 7:30 (+140 deg) — Revised City Citadel emblem (mutually exclusive with Capital). */
    fun cityCitadelBadge(center: Offset, medallionRadius: Float): BadgeCircle {
        val r = (medallionRadius * 0.52f).coerceIn(6.0f, 11.0f)
        val dist = medallionRadius + r + 2.4f
        return BadgeCircle(
            center = center + Offset(-dist * 0.7660f, dist * 0.6428f),
            radius = r,
        )
    }

    /** 4:30 (+40 deg) — Revised Airfield emblem. */
    fun airfieldBadge(center: Offset, medallionRadius: Float): BadgeCircle {
        val r = (medallionRadius * 0.52f).coerceIn(6.0f, 11.0f)
        val dist = medallionRadius + r + 2.4f
        return BadgeCircle(
            center = center + Offset(dist * 0.7660f, dist * 0.6428f),
            radius = r,
        )
    }

    /** 2:30 — Owner faction pennant flagpole base cleanly right of the medallion and crown. */
    fun ownerFlagAnchor(center: Offset, medallionRadius: Float): Offset =
        center + Offset(medallionRadius + 2.2f, -medallionRadius * 0.10f)
}

/**
 * Guards the on-map attack/defense salvo (cannonball arcs, shield sparks, casualty pills).
 *
 * The rendered event is the authority while the 1280 ms choreography is in flight: the transient
 * state-driven `activeBattleAnimation` is cleared by the ViewModel as soon as the center dice
 * overlay hands off (or when the app is foregrounded), so gating the salvo on that event would
 * make the on-map half of the two-stage attack animation disappear. Rendering only depends on the
 * rendered snapshot and its progress, and tears down exactly once progress completes.
 */
object RiskBattleFxDetector {
    const val COMPLETE_PROGRESS = 0.995f

    fun isBattleFxRenderable(
        renderedEvent: RiskBattleAnimationEvent?,
        progress: Float,
    ): Boolean =
        renderedEvent != null &&
            progress >= 0f &&
            progress < COMPLETE_PROGRESS
}

private val ContinentFocusCenters = mapOf(
    RiskContinent.NORTH_AMERICA to MapPoint(195f, 170f),
    RiskContinent.SOUTH_AMERICA to MapPoint(260f, 410f),
    RiskContinent.EUROPE to MapPoint(485f, 165f),
    RiskContinent.AFRICA to MapPoint(530f, 365f),
    RiskContinent.ASIA to MapPoint(755f, 195f),
    RiskContinent.AUSTRALIA to MapPoint(865f, 445f),
)

/**
 * Classic Vintage Risk Parchment Tabletop World Map in Jetpack Compose.
 * Features:
 * - Authentic multi-vertex real-world 42-territory coastlines with shallow-water bathymetry,
 *   aged parchment sea-chart aesthetics, 16-point compass rose, rhumb lines, and tabletop brass frame
 * - Focal-point pinch-to-zoom (1.0x–3.5x), smooth pan, double-tap focus, and Continent Quick-Jump bar
 * - Live On-Map Attack & Defense Animations (curved cannonball salvo arcs, muzzle flash, defender
 *   cobalt shield deflection ripple, impact shockwave, rising -N casualty markers, conquest starburst)
 * - Native bundled Persian (Changa/Baloo Bhaijaan 2) and English typography on Canvas
 * - Zero-overlap top & bottom corner overlays with 48.dp accessible controls.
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
    activeBattleAnimation: RiskBattleAnimationEvent? = null,
    activeTerritoryCharge: RiskTerritoryChargeEvent? = null,
    activeEnemyTurnCharges: Map<String, Int> = emptyMap(),
    autoZoomEnabled: Boolean = true,
    onToggleAutoZoom: (() -> Unit)? = null,
    showOtherPlayersDiceRolls: Boolean = true,
    onToggleOtherPlayersDiceRolls: (() -> Unit)? = null,
    highlightPlayerId: String? = null,
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberBoardHaptics()
    val scope = rememberCoroutineScope()
    val canvasTypefaces = rememberGuildCanvasTypefaces(strings.isPersian)

    val scaleAnim = remember { Animatable(1f) }
    val panXAnim = remember { Animatable(0f) }
    val panYAnim = remember { Animatable(0f) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    // Choreographed on-map combat FX progress (0f -> 1f over 1280ms whenever a battle fires)
    val battleFxProgress = remember { Animatable(1f) }
    var renderedBattleEvent by remember { mutableStateOf<RiskBattleAnimationEvent?>(null) }

    LaunchedEffect(activeBattleAnimation?.eventId) {
        val event = activeBattleAnimation
        if (event == null) {
            // Never abort an in-flight salvo when the transient state-driven event is cleared
            // (dice handoff, foreground dismissal, preparation transition). The rendered snapshot
            // owns the FX until its 1280 ms progress completes.
            if (!RiskBattleFxDetector.isBattleFxRenderable(renderedBattleEvent, battleFxProgress.value)) {
                renderedBattleEvent = null
            }
            return@LaunchedEffect
        }
        renderedBattleEvent = event
        try {
            battleFxProgress.snapTo(0f)
            battleFxProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1280, easing = LinearEasing),
            )
        } finally {
            if (renderedBattleEvent?.eventId == event.eventId) {
                renderedBattleEvent = null
                withContext(NonCancellable) {
                    battleFxProgress.snapTo(1f)
                }
            }
        }
    }

    // Choreographed enemy territory charge/fortify surge FX progress (0f -> 1f over 1050ms)
    val chargeFxProgress = remember { Animatable(1f) }
    var renderedChargeEvent by remember { mutableStateOf<RiskTerritoryChargeEvent?>(null) }

    LaunchedEffect(activeTerritoryCharge?.eventId) {
        val event = activeTerritoryCharge
        if (event == null) {
            renderedChargeEvent = null
            chargeFxProgress.snapTo(1f)
            return@LaunchedEffect
        }
        renderedChargeEvent = event
        try {
            chargeFxProgress.snapTo(0f)
            chargeFxProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1050, easing = LinearEasing),
            )
        } finally {
            if (renderedChargeEvent?.eventId == event.eventId) {
                renderedChargeEvent = null
                withContext(NonCancellable) {
                    chargeFxProgress.snapTo(1f)
                }
            }
        }
    }

    val scale = scaleAnim.value
    val panOffset = Offset(panXAnim.value, panYAnim.value)
    val latestOnTerritoryTapped by rememberUpdatedState(onTerritoryTapped)

    val activePlayer = state.activePlayer()
    val phase = state.phaseEnum()
    val effectiveOriginId = selectedOriginId ?: state.activeAttackOriginId?.takeIf { phase == RiskPhase.ATTACK }
    val effectiveTargetId = selectedTargetId ?: state.activeAttackTargetId?.takeIf { phase == RiskPhase.ATTACK }

    var localAutoZoomEnabled by rememberSaveable { mutableStateOf(autoZoomEnabled) }
    val isAutoZoomOn = if (onToggleAutoZoom != null) autoZoomEnabled else localAutoZoomEnabled
    var localShowRivalDice by rememberSaveable { mutableStateOf(showOtherPlayersDiceRolls) }
    val isRivalDiceOn = if (onToggleOtherPlayersDiceRolls != null) showOtherPlayersDiceRolls else localShowRivalDice
    var isMapOptionsOpen by rememberSaveable { mutableStateOf(false) }

    val validAttackTargets = remember(state.revision, effectiveOriginId, phase, activePlayer?.id) {
        if (phase == RiskPhase.ATTACK && effectiveOriginId != null && activePlayer != null) {
            RiskEngine.validAttackTargets(state, activePlayer.id, effectiveOriginId).toSet()
        } else emptySet()
    }

    val validFortifyTargets = remember(state.revision, selectedOriginId, phase, activePlayer?.id) {
        if ((phase == RiskPhase.FORTIFY || phase == RiskPhase.STARTING_MANEUVER) && selectedOriginId != null && activePlayer != null) {
            RiskEngine.reachableFortifyTargets(state, activePlayer.id, selectedOriginId)
        } else emptySet()
    }

    val validCapitalTargets = remember(state.revision, phase, activePlayer?.id) {
        if (phase == RiskPhase.SETUP_CAPITALS && activePlayer != null && !activePlayer.isBot) {
            val owned = state.territories.values.filter { it.ownerId == activePlayer.id && !state.isAnyCapital(it.territoryId) }
            val nonCity = owned.filter { !state.isCityTerritory(it.territoryId) }
            (nonCity.ifEmpty { owned }).map { it.territoryId }.toSet()
        } else emptySet()
    }

    val validAirfieldTargets = remember(state.revision, phase, activePlayer?.id) {
        if (phase == RiskPhase.PLACE_AIRFIELD && activePlayer != null && !activePlayer.isBot) {
            state.territories.values.filter { it.ownerId == activePlayer.id }.map { it.territoryId }.toSet()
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
        validCapitalTargets.isNotEmpty() ||
        validAirfieldTargets.isNotEmpty() ||
        activeEnemyTurnCharges.isNotEmpty() ||
        lastConqueredTerritoryId != null ||
        phase == RiskPhase.SETUP_CLAIM

    val pulseState = if (needsPulse) {
        val infiniteTransition = rememberInfiniteTransition(label = "risk_map_pulse")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulse_alpha",
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }

    val armyCountPaint = remember(canvasTypefaces) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = canvasTypefaces.monoBold
            color = android.graphics.Color.WHITE
        }
    }
    val territoryLabelPaint = remember(canvasTypefaces) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = canvasTypefaces.bodyBold
        }
    }
    val continentBannerPaint = remember(canvasTypefaces) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = canvasTypefaces.display
        }
    }
    val fxBadgePaint = remember(canvasTypefaces) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = canvasTypefaces.monoBold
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

    // Smart Attack Auto-Zoom & Remote Follow-Camera: smoothly frame the active attacking origin
    // (whether clicked locally or by a remote commander) together with its valid enemy targets,
    // while honoring the Auto-Zoom toggle and skipping world-map edge territories (e.g. Alaska, Japan).
    var lastAutoZoomSelection by remember { mutableStateOf<Pair<RiskPhase, String?>?>(null) }
    val hasValidCanvasSize = canvasSize.width > 0 && canvasSize.height > 0
    LaunchedEffect(isAutoZoomOn, phase, effectiveOriginId, hasValidCanvasSize) {
        val key = phase to effectiveOriginId
        if (!hasValidCanvasSize) return@LaunchedEffect
        if (!isAutoZoomOn || phase != RiskPhase.ATTACK || effectiveOriginId == null) {
            lastAutoZoomSelection = key
            return@LaunchedEffect
        }
        if (lastAutoZoomSelection == key) return@LaunchedEffect
        lastAutoZoomSelection = key

        val autoTarget = RiskMapViewportMath.computeAttackAutoZoom(
            originId = effectiveOriginId,
            validTargetIds = validAttackTargets,
            viewportWidth = canvasSize.width.toFloat(),
            viewportHeight = canvasSize.height.toFloat(),
        )
        if (autoTarget != null) {
            animateCameraTo(autoTarget.scale, autoTarget.pan)
        }
    }

    LaunchedEffect(isAutoZoomOn, activeBattleAnimation?.eventId, hasValidCanvasSize) {
        if (!isAutoZoomOn || !hasValidCanvasSize || activeBattleAnimation == null) return@LaunchedEffect
        val autoTarget = RiskMapViewportMath.computeAttackAutoZoom(
            originId = activeBattleAnimation.report.fromTerritoryId,
            validTargetIds = setOf(activeBattleAnimation.report.toTerritoryId),
            viewportWidth = canvasSize.width.toFloat(),
            viewportHeight = canvasSize.height.toFloat(),
        )
        if (autoTarget != null) {
            animateCameraTo(autoTarget.scale, autoTarget.pan)
        }
    }

    // If zoomed in and an enemy charges an off-screen territory, smoothly bring it into view
    LaunchedEffect(isAutoZoomOn, activeTerritoryCharge?.eventId, hasValidCanvasSize) {
        if (!isAutoZoomOn || !hasValidCanvasSize || activeTerritoryCharge == null) return@LaunchedEffect
        val curScale = scaleAnim.value
        if (curScale <= 1.15f) return@LaunchedEffect
        val targetDef = RiskWorldAtlas.byId[activeTerritoryCharge.territoryId] ?: return@LaunchedEffect
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()
        val projected = RiskMapViewportMath.mapToScreen(
            pt = targetDef.center,
            scale = curScale,
            panOffset = Offset(panXAnim.value, panYAnim.value),
            viewportWidth = w,
            viewportHeight = h,
        )
        if (projected.x !in 48f..(w - 48f) || projected.y !in 48f..(h - 48f)) {
            focusOnMapPoint(targetDef.center, curScale)
        }
    }

    // Classic Vintage Risk Parchment Tabletop Palette (Light antique vellum & Dark candlelit atlas)
    val oceanInner = if (isDark) RiskPalette.Sepia_FF282019 else RiskPalette.Sepia_FFEEE2C8
    val oceanMid = if (isDark) RiskPalette.Sepia_FF1D1712 else RiskPalette.Sepia_FFE0CCA8
    val oceanOuter = if (isDark) RiskPalette.Sepia_FF120D0A else RiskPalette.Sepia_FFCBB184
    val graticuleColor = if (isDark) RiskPalette.Alpha28Amber_28D4AF6A else RiskPalette.Alpha36Amber_366B4F32
    val rhumbLineColor = if (isDark) RiskPalette.Alpha1AAmber_1AC89B3C else RiskPalette.Alpha22Amber_227B5E3B
    val bathymetryOuter = if (isDark) RiskPalette.Alpha22Teal_224E727C else RiskPalette.Alpha36Teal_368FB0B4
    val bathymetryInner = if (isDark) RiskPalette.Alpha32Teal_32658C96 else RiskPalette.Alpha52Teal_527DA2A8
    val seaLaneColor = if (isDark) RiskPalette.AlphaB8Amber_B8E0B454 else RiskPalette.AlphaCCAmber_CC7B4A21
    val neutralLandFill = if (isDark) RiskPalette.Sepia_FF473C30 else RiskPalette.Sepia_FFE9DBBF
    val borderInk = if (isDark) RiskPalette.Amber_FF1A120D else RiskPalette.Amber_FF3A281A
    val coastShadow = if (isDark) RiskPalette.Alpha66Charcoal_66000000 else RiskPalette.Alpha3DAmber_3D46301B
    val frameGold = if (isDark) RiskPalette.AlphaB0Amber_B0C89B3C else RiskPalette.AlphaCCAmber_CC6D4C26

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(
                Brush.radialGradient(
                    colors = listOf(oceanInner, oceanMid, oceanOuter),
                )
            )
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

            // 1. Vintage Risk Tabletop Double-Ruled Cartographic Frame & Degree Ticks
            val boardTL = toScreen(MapPoint(4f, 6f))
            val boardBR = toScreen(MapPoint(RiskWorldAtlas.MAP_WIDTH - 4f, RiskWorldAtlas.MAP_HEIGHT - 6f))
            val boardSize = Size(
                width = (boardBR.x - boardTL.x).coerceAtLeast(1f),
                height = (boardBR.y - boardTL.y).coerceAtLeast(1f),
            )
            drawRect(
                color = frameGold.copy(alpha = 0.72f),
                topLeft = boardTL,
                size = boardSize,
                style = Stroke(width = (2.4f * scale.coerceAtMost(1.6f))),
            )
            val inset = 5f * effectiveScale
            if (boardSize.width > inset * 4f && boardSize.height > inset * 4f) {
                drawRect(
                    color = frameGold.copy(alpha = 0.42f),
                    topLeft = boardTL + Offset(inset, inset),
                    size = Size(boardSize.width - inset * 2f, boardSize.height - inset * 2f),
                    style = Stroke(width = 1.1f),
                )
            }

            // 2. Cartographic Latitude / Longitude Graticule & Equator Dash
            val equatorDash = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f)
            for (gx in 1..9) {
                val xMap = gx * 100f
                drawLine(
                    color = graticuleColor,
                    start = toScreen(MapPoint(xMap, 6f)),
                    end = toScreen(MapPoint(xMap, RiskWorldAtlas.MAP_HEIGHT - 6f)),
                    strokeWidth = 1f,
                )
            }
            for (gy in 1..5) {
                val yMap = gy * 90f
                val isEquator = gy == 4 // ~360f aligns with Amazon/Congo/Indonesia
                drawLine(
                    color = if (isEquator) graticuleColor.copy(alpha = 0.55f) else graticuleColor,
                    start = toScreen(MapPoint(4f, yMap)),
                    end = toScreen(MapPoint(RiskWorldAtlas.MAP_WIDTH - 4f, yMap)),
                    strokeWidth = if (isEquator) 1.5f else 1f,
                    pathEffect = if (isEquator) equatorDash else null,
                )
            }

            // 3. Radiating Rhumb Lines & 16-Point Antique Compass Rose in South Atlantic
            val compassCenter = toScreen(MapPoint(362f, 452f))
            val compassRadius = 34f * effectiveScale
            for (i in 0 until 16) {
                val rad = i * (PI / 8.0)
                val farLen = 280f * effectiveScale
                drawLine(
                    color = rhumbLineColor,
                    start = compassCenter,
                    end = Offset(
                        compassCenter.x + (cos(rad) * farLen).toFloat(),
                        compassCenter.y + (sin(rad) * farLen).toFloat(),
                    ),
                    strokeWidth = 0.8f,
                )
            }
            drawVintageCompassRose(
                center = compassCenter,
                radius = compassRadius,
                primaryColor = if (isDark) BurnishedGoldBright.copy(alpha = 0.42f) else RiskPalette.Alpha99Amber_996B4922,
                accentColor = if (isDark) LacquerRed.copy(alpha = 0.55f) else RiskPalette.Alpha99Crimson_999C2A24,
            )

            // Build all 42 territory screen paths once per frame for crisp multi-pass parchment rendering
            val territoryPaths = RiskWorldAtlas.territories.map { def ->
                val path = Path().apply {
                    def.polygon.forEachIndexed { idx, pt ->
                        val s = toScreen(pt)
                        if (idx == 0) moveTo(s.x, s.y) else lineTo(s.x, s.y)
                    }
                    close()
                }
                def to path
            }

            // 5A. Pass 1 — Coastal Shallow-Water Bathymetry Ripples (outer & inner halo around continents)
            val outerRippleW = (11f * effectiveScale).coerceIn(5f, 18f)
            val innerRippleW = (5.2f * effectiveScale).coerceIn(2.5f, 9f)
            for ((_, path) in territoryPaths) {
                drawPath(
                    path = path,
                    color = bathymetryOuter,
                    style = Stroke(width = outerRippleW, join = StrokeJoin.Round, cap = StrokeCap.Round),
                )
            }
            for ((_, path) in territoryPaths) {
                drawPath(
                    path = path,
                    color = bathymetryInner,
                    style = Stroke(width = innerRippleW, join = StrokeJoin.Round, cap = StrokeCap.Round),
                )
            }

            // 5B. Pass 2 — Subtle Vintage Relief Drop Shadow under landmasses
            val shadowOffset = (2.8f * effectiveScale).coerceIn(1.5f, 5f)
            for ((def, _) in territoryPaths) {
                val shadowPath = Path().apply {
                    def.polygon.forEachIndexed { idx, pt ->
                        val s = toScreen(pt) + Offset(shadowOffset * 0.7f, shadowOffset)
                        if (idx == 0) moveTo(s.x, s.y) else lineTo(s.x, s.y)
                    }
                    close()
                }
                drawPath(path = shadowPath, color = coastShadow)
            }

            // 5C. Pass 3 — Distinct 6-Continent Vintage Parchment Fills (Europe cool blue vs Asia emerald vs Africa ochre)
            //     with crisp inter-continental frontier separation + faction rings & heraldic flags for ownership.
            val activeFx = renderedBattleEvent?.takeIf {
                RiskBattleFxDetector.isBattleFxRenderable(
                    renderedEvent = it,
                    progress = battleFxProgress.value,
                )
            }
            val fxProgress = battleFxProgress.value
            val activeChargeFx = renderedChargeEvent?.takeIf {
                RiskTerritoryChargeDetector.isChargeFxRenderable(
                    activeEvent = activeTerritoryCharge,
                    renderedEvent = it,
                    progress = chargeFxProgress.value,
                )
            }
            val chargeProgress = chargeFxProgress.value
            val activeChargeColor = activeChargeFx?.let { riskFactionColor(it.playerColorIndex) }

            // Pre-draw subtle per-continent outer tint aura so each continent reads as one cohesive geopolitical region
            val continentOuterAuraW = (5.0f * effectiveScale).coerceIn(2.6f, 8.5f)
            for ((def, path) in territoryPaths) {
                val continentEdge = riskContinentFrontierAccent(def.continent, isDark)
                drawPath(
                    path = path,
                    color = continentEdge.copy(alpha = if (isDark) 0.55f else 0.45f),
                    style = Stroke(width = continentOuterAuraW, join = StrokeJoin.Round, cap = StrokeCap.Round),
                )
            }

            for ((def, path) in territoryPaths) {
                val tState = state.territories[def.id]
                val ownerColor = tState?.ownerId?.let { playerColorMap[it] }
                val continentFill = riskContinentLandFill(def.continent, isDark)
                val continentAccent = riskContinentFrontierAccent(def.continent, isDark)
                val enemyTurnAdded = activeEnemyTurnCharges[def.id] ?: 0
                val isActivelyCharging = activeChargeFx != null && def.id == activeChargeFx.territoryId

                val fillColor = when {
                    ownerColor != null -> {
                        // Keep ~85% pure continent terrain fill so Europe, Asia, Africa, Americas, and Australia
                        // remain unmistakably distinct, with only a subtle 15% faction wash.
                        val subtleFactionWash = lerpColor(continentFill, ownerColor, if (isDark) 0.16f else 0.14f)
                        when {
                            isActivelyCharging && activeChargeColor != null -> {
                                val surgeT = sin(chargeProgress * PI).toFloat()
                                lerpColor(subtleFactionWash, lerpColor(activeChargeColor, BurnishedGoldBright, 0.45f), 0.36f * surgeT)
                            }
                            enemyTurnAdded > 0 ->
                                lerpColor(subtleFactionWash, lerpColor(ownerColor, BurnishedGoldBright, 0.35f), 0.18f)
                            def.id == effectiveOriginId || def.id == effectiveTargetId ->
                                lerpColor(subtleFactionWash, BurnishedGoldBright, 0.14f)
                            else -> subtleFactionWash
                        }
                    }
                    else -> lerpColor(neutralLandFill, continentFill, 0.65f)
                }

                drawPath(path = path, color = fillColor)

                // Crisp inner continent tint contour to reinforce regional identity
                drawPath(
                    path = path,
                    color = continentAccent.copy(alpha = if (isDark) 0.48f else 0.52f),
                    style = Stroke(width = (2.6f * effectiveScale).coerceIn(1.5f, 4.2f), join = StrokeJoin.Round),
                )

                // Bold enemy territory charge illumination + pulsing perimeter aura
                if (isActivelyCharging && activeChargeColor != null) {
                    val surgeT = sin(chargeProgress * PI).toFloat()
                    drawPath(
                        path = path,
                        color = BurnishedGoldBright.copy(alpha = 0.28f * surgeT),
                    )
                    drawPath(
                        path = path,
                        color = activeChargeColor.copy(alpha = 0.85f * surgeT),
                        style = Stroke(
                            width = (7.2f * effectiveScale.coerceIn(0.8f, 1.5f)),
                            join = StrokeJoin.Round,
                        ),
                    )
                    drawPath(
                        path = path,
                        color = BurnishedGoldBright.copy(alpha = 0.95f * surgeT),
                        style = Stroke(
                            width = (3.6f * effectiveScale.coerceIn(0.8f, 1.5f)),
                            join = StrokeJoin.Round,
                        ),
                    )
                }

                // Live defender hit / conquest territory flash right on the landmass
                if (activeFx != null && def.id == activeFx.report.toTerritoryId && fxProgress in 0.36f..0.88f) {
                    val flashT = sin(((fxProgress - 0.36f) / 0.52f).coerceIn(0f, 1f) * PI).toFloat()
                    val flashColor = when {
                        activeFx.report.conquered -> BurnishedGoldBright.copy(alpha = 0.48f * flashT)
                        activeFx.report.defenderLosses > 0 -> RiskPalette.Crimson_FFFF5252.copy(alpha = 0.42f * flashT)
                        else -> RiskPalette.Cobalt_FF448AFF.copy(alpha = 0.38f * flashT)
                    }
                    drawPath(path = path, color = flashColor)
                }

                val isOrigin = def.id == effectiveOriginId
                val isTarget = def.id == effectiveTargetId
                val isAttackable = def.id in validAttackTargets
                val isFortifiable = def.id in validFortifyTargets
                val isCapitalPick = def.id in validCapitalTargets
                val isAirfieldPick = def.id in validAirfieldTargets
                val isJustConquered = def.id == lastConqueredTerritoryId
                val isClaimable = phase == RiskPhase.SETUP_CLAIM && tState?.ownerId == null
                val isReinforceable = (phase == RiskPhase.REINFORCE || phase == RiskPhase.SETUP_REINFORCE) &&
                    tState?.ownerId == activePlayer?.id && activePlayer?.isBot == false

                val pulseVal = if (isAttackable || isFortifiable || isCapitalPick || isAirfieldPick || isJustConquered || isClaimable || enemyTurnAdded > 0) {
                    pulseState.value
                } else 0.5f

                val strokeColor = when {
                    isOrigin -> BurnishedGoldBright
                    isTarget -> RiskPalette.Crimson_FFE53935
                    isAttackable -> RiskPalette.Crimson_FFE53935.copy(alpha = 0.65f + 0.35f * pulseVal)
                    isFortifiable -> RiskPalette.Teal_FF1E9B72.copy(alpha = 0.70f + 0.30f * pulseVal)
                    isCapitalPick -> BurnishedGoldBright.copy(alpha = 0.65f + 0.35f * pulseVal)
                    isAirfieldPick -> RiskPalette.Teal_FF29B6F6.copy(alpha = 0.65f + 0.35f * pulseVal)
                    isJustConquered -> BurnishedGoldBright.copy(alpha = 0.75f + 0.25f * pulseVal)
                    enemyTurnAdded > 0 -> lerpColor(ownerColor ?: BurnishedGold, BurnishedGoldBright, 0.35f + 0.55f * pulseVal)
                    isClaimable -> BurnishedGold.copy(alpha = 0.55f + 0.35f * pulseVal)
                    isReinforceable -> BurnishedGold.copy(alpha = 0.62f)
                    else -> borderInk
                }
                val strokeWidth = when {
                    isOrigin || isTarget -> 3.6f * scale.coerceAtMost(1.8f)
                    isAttackable || isFortifiable || isCapitalPick || isAirfieldPick || isJustConquered || enemyTurnAdded > 0 -> 3.0f
                    else -> 1.35f
                }

                drawPath(
                    path = path,
                    color = strokeColor,
                    style = Stroke(width = strokeWidth, join = StrokeJoin.Round),
                )
            }

            // 5D. Pass 4 — Bold Inter-Continental Frontier Dividers (e.g. Europe–Asia Ural/Caucasus & Europe–Africa)
            // Detects polygon edges shared by two territories belonging to different continents and strokes a
            // bold dark-mahogany + gold double-frontier line so continents never visually merge.
            val interContinentalInk = if (isDark) RiskPalette.Gold_FFF3D99B else RiskPalette.Amber_FF2B180D
            val interContinentalGlow = if (isDark) RiskPalette.AlphaCCSepia_CC0C0907 else RiskPalette.AlphaB8Sepia_B8F8EED8
            val frontierW = (3.4f * effectiveScale).coerceIn(2.2f, 5.5f)
            for (edge in RiskInterContinentalEdges) {
                val p1 = toScreen(edge.first)
                val p2 = toScreen(edge.second)
                drawLine(
                    color = interContinentalGlow,
                    start = p1,
                    end = p2,
                    strokeWidth = frontierW + 2.0f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = interContinentalInk,
                    start = p1,
                    end = p2,
                    strokeWidth = frontierW,
                    cap = StrokeCap.Round,
                )
            }

            // 5E. Sea-Lane & Strait Connection Bridges (drawn ABOVE coastlines & bathymetry so narrow
            //     crossings like Egypt <-> Middle East, East Africa <-> Middle East, Baltic, and
            //     Okhotsk are never hidden beneath shallow-water halos or landmass drop shadows).
            val seaDash = PathEffect.dashPathEffect(floatArrayOf(6.5f, 4.5f), 0f)
            val seaLaneHalo = if (isDark) RiskPalette.AlphaCCSepia_CC120D0A else RiskPalette.AlphaDDIvory_DDFBF4E2
            val portDotRadius = (2.6f * effectiveScale).coerceIn(1.8f, 4.2f)
            for (route in RiskSeaLaneRoutes) {
                if (route.isWrapAround) {
                    val leftFrom = toScreen(route.start)
                    val leftEdge = toScreen(MapPoint(8f, route.start.y))
                    drawLine(seaLaneHalo, leftFrom, leftEdge, strokeWidth = 4.6f, cap = StrokeCap.Round)
                    drawLine(seaLaneColor, leftFrom, leftEdge, strokeWidth = 2.4f, pathEffect = seaDash, cap = StrokeCap.Round)
                    drawArrowChevron(leftEdge, Offset(-1f, 0f), 6.5f * effectiveScale, seaLaneColor)

                    val rightTo = toScreen(route.end)
                    val rightEdge = toScreen(MapPoint(RiskWorldAtlas.MAP_WIDTH - 8f, route.end.y))
                    drawLine(seaLaneHalo, rightTo, rightEdge, strokeWidth = 4.6f, cap = StrokeCap.Round)
                    drawLine(seaLaneColor, rightTo, rightEdge, strokeWidth = 2.4f, pathEffect = seaDash, cap = StrokeCap.Round)
                    drawArrowChevron(rightEdge, Offset(1f, 0f), 6.5f * effectiveScale, seaLaneColor)
                } else {
                    val pFrom = toScreen(route.start)
                    val pTo = toScreen(route.end)
                    val routePath = Path().apply {
                        moveTo(pFrom.x, pFrom.y)
                        val ctrl = route.control
                        if (ctrl != null) {
                            val pCtrl = toScreen(ctrl)
                            quadraticTo(pCtrl.x, pCtrl.y, pTo.x, pTo.y)
                        } else {
                            lineTo(pTo.x, pTo.y)
                        }
                    }
                    drawPath(
                        path = routePath,
                        color = seaLaneHalo,
                        style = Stroke(width = 4.2f, cap = StrokeCap.Round),
                    )
                    drawPath(
                        path = routePath,
                        color = seaLaneColor,
                        style = Stroke(width = 2.2f, cap = StrokeCap.Round, pathEffect = seaDash),
                    )
                    // Coastal port anchor pins at both shores so every crossing reads unmistakably
                    drawCircle(color = seaLaneHalo, radius = portDotRadius + 1.0f, center = pFrom)
                    drawCircle(color = seaLaneColor, radius = portDotRadius, center = pFrom)
                    drawCircle(color = seaLaneHalo, radius = portDotRadius + 1.0f, center = pTo)
                    drawCircle(color = seaLaneColor, radius = portDotRadius, center = pTo)
                }
            }

            // 6. Tactical Aiming Vectors (Selected Attack & Fortify Arrows)
            if (effectiveOriginId != null) {
                val originDef = RiskWorldAtlas.byId[effectiveOriginId]
                if (originDef != null) {
                    val pFrom = toScreen(originDef.center)
                    if (phase == RiskPhase.ATTACK) {
                        val targetsToDraw = if (effectiveTargetId != null) listOf(effectiveTargetId) else validAttackTargets.toList()
                        for (tId in targetsToDraw) {
                            val tDef = RiskWorldAtlas.byId[tId] ?: continue
                            val isWrap = (effectiveOriginId == "alaska" && tId == "kamchatka") ||
                                (effectiveOriginId == "kamchatka" && tId == "alaska")
                            if (!isWrap) {
                                val pTo = toScreen(tDef.center)
                                val isChosen = tId == effectiveTargetId
                                drawCurvedTacticalArrow(
                                    start = pFrom,
                                    end = pTo,
                                    color = if (isChosen) RiskPalette.Crimson_FFD32F2F else RiskPalette.AlphaBBCrimson_BBE53935,
                                    strokeWidth = if (isChosen) 4.2f else 2.4f,
                                    dashed = !isChosen,
                                    arrowSize = (if (isChosen) 10f else 7f) * effectiveScale.coerceIn(0.75f, 1.5f),
                                )
                            }
                        }
                    } else if ((phase == RiskPhase.FORTIFY || phase == RiskPhase.STARTING_MANEUVER) && selectedTargetId != null) {
                        val tDef = RiskWorldAtlas.byId[selectedTargetId]
                        if (tDef != null) {
                            drawCurvedTacticalArrow(
                                start = pFrom,
                                end = toScreen(tDef.center),
                                color = RiskPalette.Teal_FF1E9B72,
                                strokeWidth = 3.8f,
                                dashed = true,
                                arrowSize = 9f * effectiveScale.coerceIn(0.75f, 1.5f),
                            )
                        }
                    }
                }
            }

            // 7. Antique Continent Cartouche Banners with color-coded regional plaques
            continentBannerPaint.textSize = (11.2f * effectiveScale).coerceIn(10f, 21f)
            val continentAnchors = listOf(
                Triple(RiskContinent.NORTH_AMERICA, MapPoint(195f, 44f), if (strings.isPersian) "آمریکای شمالی +۵" else "NORTH AMERICA +5"),
                Triple(RiskContinent.SOUTH_AMERICA, MapPoint(272f, 526f), if (strings.isPersian) "آمریکای جنوبی +۲" else "SOUTH AMERICA +2"),
                Triple(RiskContinent.EUROPE, MapPoint(480f, 48f), if (strings.isPersian) "اروپا +۵" else "EUROPE +5"),
                Triple(RiskContinent.AFRICA, MapPoint(528f, 528f), if (strings.isPersian) "آفریقا +۳" else "AFRICA +3"),
                Triple(RiskContinent.ASIA, MapPoint(768f, 40f), if (strings.isPersian) "آسیا +۷" else "ASIA +7"),
                Triple(RiskContinent.AUSTRALIA, MapPoint(878f, 532f), if (strings.isPersian) "استرالیا +۲" else "AUSTRALIA +2"),
            )
            val bannerHalo = if (isDark) RiskPalette.AlphaCCAmber_CC120C08 else RiskPalette.AlphaDDIvory_DDF7EFE0
            for ((cont, pt, label) in continentAnchors) {
                val sp = toScreen(pt)
                val accent = riskContinentFrontierAccent(cont, isDark)
                val textWidth = continentBannerPaint.measureText(label)
                val pillH = continentBannerPaint.textSize * 1.48f
                val pillW = textWidth + 16f * effectiveScale.coerceIn(0.8f, 1.4f)
                val pillTopLeft = Offset(sp.x - pillW / 2f, sp.y - pillH * 0.72f)
                drawRoundRect(
                    color = if (isDark) RiskPalette.AlphaCCSepia_CC1A130F else RiskPalette.AlphaDDIvory_DDF9F2E2,
                    topLeft = pillTopLeft,
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
                )
                drawRoundRect(
                    color = accent.copy(alpha = 0.85f),
                    topLeft = pillTopLeft,
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
                    style = Stroke(width = 1.4f),
                )
                continentBannerPaint.color = if (isDark) lerpColor(accent, IvoryCardSurface, 0.55f).toArgb() else lerpColor(accent, MahoganyInk, 0.55f).toArgb()
                continentBannerPaint.setShadowLayer(2.0f, 0f, 1f, bannerHalo.toArgb())
                drawContext.canvas.nativeCanvas.drawText(
                    label,
                    sp.x,
                    sp.y,
                    continentBannerPaint,
                )
            }

            // 8. Visual Data Layer: High-Visibility Faction Halo Rings, Embossed Army Medallions & Heraldic Pennants
            val badgeRadius = (11.6f * effectiveScale).coerceIn(10.5f, 22f)
            armyCountPaint.textSize = (badgeRadius * 1.14f).coerceIn(10.5f, 23f)
            territoryLabelPaint.textSize = (8.8f * effectiveScale).coerceIn(9.5f, 16f)
            territoryLabelPaint.color = if (isDark) IvoryCardSurface.toArgb() else RiskPalette.Amber_FF1F140C.toArgb()
            val labelHaloArgb = if (isDark) android.graphics.Color.BLACK else RiskPalette.AlphaE6Gold_E6F6ECD4.toArgb()

            for (def in RiskWorldAtlas.territories) {
                val tState = state.territories[def.id]
                val armies = tState?.armies ?: 0
                val owner = tState?.ownerId?.let { playerByIdMap[it] }
                val ownerColor = owner?.let { playerColorMap[it.id] } ?: RiskPalette.Sepia_FF6B5D4D
                val center = toScreen(def.center)

                val isSelected = def.id == effectiveOriginId || def.id == effectiveTargetId
                val stagedAdded = stagedReinforceTotals[def.id] ?: 0
                val enemyTurnAdded = activeEnemyTurnCharges[def.id] ?: 0
                val isChargingTarget = activeChargeFx?.territoryId == def.id
                val popScale = if (isChargingTarget && chargeProgress < 0.72f) {
                    val popT = (chargeProgress / 0.72f).coerceIn(0f, 1f)
                    1f + 0.36f * sin(popT * PI).toFloat()
                } else 1f
                val baseR = RiskMapBadgeLayout.medallionRadius(effectiveScale, isSelected)
                val r = baseR * popScale

                // Distinct Faction Ownership Beacon Ring surrounding the army medallion so player control pops
                // cleanly over every continent fill without muddying continent borders.
                if (owner != null) {
                    drawCircle(
                        color = ownerColor.copy(alpha = if (isDark) 0.34f else 0.28f),
                        radius = r * 1.46f,
                        center = center,
                    )
                    drawCircle(
                        color = ownerColor.copy(alpha = 0.85f),
                        radius = r * 1.34f,
                        center = center,
                        style = Stroke(width = (1.9f * effectiveScale).coerceIn(1.3f, 3.0f)),
                    )
                }

                // Bright golden energy beacon halo when an enemy is actively charging this territory
                if (isChargingTarget && chargeProgress in 0.001f..0.995f) {
                    val glowAlpha = sin(chargeProgress * PI).toFloat()
                    if (glowAlpha > 0.01f) {
                        drawCircle(
                            color = BurnishedGoldBright.copy(alpha = 0.55f * glowAlpha),
                            radius = r * 1.62f,
                            center = center,
                        )
                    }
                }

                // Owner Flag Pennant anchored cleanly at 2:30 right of the troop medallion (zero overlap with 12:00 Crown)
                if (showOwnerFlagsLayer && owner != null) {
                    drawOwnerFlagPennant(
                        anchor = RiskMapBadgeLayout.ownerFlagAnchor(center, r),
                        scale = (effectiveScale * 0.94f).coerceIn(0.68f, 1.50f),
                        factionColor = ownerColor,
                        colorIndex = owner.colorIndex,
                        highlighted = isSelected || stagedAdded > 0 || isChargingTarget || enemyTurnAdded > 0,
                    )
                }

                // Embossed Medallion Drop Shadow & Rim
                drawCircle(
                    color = Color.Black.copy(alpha = 0.45f),
                    radius = r + 1.8f,
                    center = center + Offset(0f, 2.0f),
                )
                drawCircle(
                    color = ownerColor,
                    radius = r,
                    center = center,
                )
                // Inner brass sheen ring
                drawCircle(
                    color = Color.White.copy(alpha = 0.18f),
                    radius = r * 0.76f,
                    center = center - Offset(r * 0.1f, r * 0.12f),
                )
                drawCircle(
                    color = when {
                        isChargingTarget || isSelected || enemyTurnAdded > 0 -> BurnishedGoldBright
                        stagedAdded > 0 -> RiskPalette.Emerald_FF58F0B6
                        else -> RiskPalette.Ivory_FFFFF8E8
                    },
                    radius = r,
                    center = center,
                    style = Stroke(width = if (isChargingTarget || isSelected || stagedAdded > 0 || enemyTurnAdded > 0) 3.0f else 2.0f),
                )

                val countText = if (armies > 0) strings.digits(armies) else "·"
                val textY = center.y - (armyCountPaint.descent() + armyCountPaint.ascent()) / 2f
                drawContext.canvas.nativeCanvas.drawText(countText, center.x, textY, armyCountPaint)

                // Revised Edition (2008) Landmarks: Capital Crown (12:00), City Citadel (7:30), Airfield (4:30)
                if (state.isRevisedMode()) {
                    val capitalOriginalOwnerId = state.capitalOriginalOwnerOf(def.id)
                    if (capitalOriginalOwnerId != null) {
                        val capOwner = playerByIdMap[capitalOriginalOwnerId]
                        val capFactionColor = capOwner?.let { playerColorMap[it.id] } ?: BurnishedGold
                        val isCaptured = tState?.ownerId != capitalOriginalOwnerId
                        val capBadge = RiskMapBadgeLayout.capitalCrownBadge(center, r)
                        drawRevisedCapitalCrownBadge(
                            anchor = capBadge.center,
                            bgR = capBadge.radius,
                            factionColor = capFactionColor,
                            isCaptured = isCaptured,
                        )
                    }
                    if (state.isCityTerritory(def.id)) {
                        val cityBadge = RiskMapBadgeLayout.cityCitadelBadge(center, r)
                        drawRevisedCityCitadelBadge(
                            anchor = cityBadge.center,
                            bgR = cityBadge.radius,
                        )
                    }

                    val airfield = state.airfieldAt(def.id)
                    if (airfield != null) {
                        val airBadge = RiskMapBadgeLayout.airfieldBadge(center, r)
                        drawRevisedAirfieldBadge(
                            anchor = airBadge.center,
                            bgR = airBadge.radius,
                            isMajor = airfield.isMajorCommandAirfield,
                        )
                    }
                }

                // Staged reinforcement or enemy turn charge delta badge (+N) at 9:30
                val displayAdded = if (stagedAdded > 0) stagedAdded else enemyTurnAdded
                if (displayAdded > 0) {
                    drawReinforceCountPillBadge(
                        deltaBadge = RiskMapBadgeLayout.stagedReinforceBadge(center, r),
                        label = "+${strings.digits(displayAdded)}",
                        bgColor = if (stagedAdded > 0) ImperialJade else ownerColor,
                        borderColor = BurnishedGoldBright,
                        paint = fxBadgePaint,
                    )
                }

                if (scale >= 1.32f || isSelected || isChargingTarget) {
                    val label = def.name(strings.isPersian)
                    val labelY = center.y + r + territoryLabelPaint.textSize * 1.18f
                    territoryLabelPaint.setShadowLayer(3.5f, 0f, 1f, labelHaloArgb)
                    drawContext.canvas.nativeCanvas.drawText(label, center.x, labelY, territoryLabelPaint)
                }
            }

            // 9A. LIVE ON-MAP ATTACK & DEFENSE ANIMATIONS (Cannonball Arcs, Defender Shield Flash,
            //     Shockwave Ripples, Rising Casualty Badges, & Conquest Gold Starburst)
            if (activeFx != null) {
                val fromDef = RiskWorldAtlas.byId[activeFx.report.fromTerritoryId]
                val toDef = RiskWorldAtlas.byId[activeFx.report.toTerritoryId]
                if (fromDef != null && toDef != null) {
                    drawOnMapCombatAnimation(
                        fromScreen = toScreen(fromDef.center),
                        toScreen = toScreen(toDef.center),
                        isWrapAround = (fromDef.id == "alaska" && toDef.id == "kamchatka") ||
                            (fromDef.id == "kamchatka" && toDef.id == "alaska"),
                        leftEdgeX = toScreen(MapPoint(6f, fromDef.center.y)).x,
                        rightEdgeX = toScreen(MapPoint(RiskWorldAtlas.MAP_WIDTH - 6f, toDef.center.y)).x,
                        event = activeFx,
                        progress = fxProgress,
                        effectiveScale = effectiveScale,
                        strings = strings,
                        badgePaint = fxBadgePaint,
                    )
                }
            }

            // 9B. BOLD ON-MAP ENEMY TERRITORY CHARGE / FORTIFY SURGE FX
            if (activeChargeFx != null && activeFx == null) {
                val targetDef = RiskWorldAtlas.byId[activeChargeFx.territoryId]
                val fromDef = activeChargeFx.fromTerritoryId?.let { RiskWorldAtlas.byId[it] }
                if (targetDef != null) {
                    drawOnMapTerritoryChargeAnimation(
                        toScreen = toScreen(targetDef.center),
                        fromScreen = fromDef?.let { toScreen(it.center) },
                        isWrapAround = fromDef != null && (
                            (fromDef.id == "alaska" && targetDef.id == "kamchatka") ||
                                (fromDef.id == "kamchatka" && targetDef.id == "alaska")
                            ),
                        event = activeChargeFx,
                        factionColor = riskFactionColor(activeChargeFx.playerColorIndex),
                        progress = chargeProgress,
                        effectiveScale = effectiveScale,
                        strings = strings,
                        badgePaint = fxBadgePaint,
                    )
                }
            }
        }

        // TOP UNIFIED OVERLAY ROW (Mathematically zero-overlap between Continent Chips and Flags Toggle!)
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Horizontally scrollable Continent Quick-Jump Chips
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .testTag("risk_continent_jump_bar"),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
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
                                ContinentFocusCenters[continent]?.let { focusOnMapPoint(it, targetScale = 2.1f) }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = MahoganyInk.copy(alpha = 0.84f),
                            border = BorderStroke(1.dp, Color(continent.tintHex).copy(alpha = 0.9f)),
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
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Bold Enemy Territory Charge / Fortify Callout Strip
            val isBattleFxRunning = activeBattleAnimation != null &&
                renderedBattleEvent?.eventId == activeBattleAnimation.eventId &&
                battleFxProgress.value < 0.995f
            if (activeTerritoryCharge != null && !isBattleFxRunning) {
                val targetDef = RiskWorldAtlas.byId[activeTerritoryCharge.territoryId]
                val fromDef = activeTerritoryCharge.fromTerritoryId?.let { RiskWorldAtlas.byId[it] }
                val factionColor = riskFactionColor(activeTerritoryCharge.playerColorIndex)
                val targetName = targetDef?.name(strings.isPersian) ?: activeTerritoryCharge.territoryId
                val fromName = fromDef?.name(strings.isPersian)
                val isFortify = fromName != null
                val summaryLine = if (isFortify) {
                    strings.enemyFortifyingBanner(
                        playerName = activeTerritoryCharge.playerName,
                        fromName = fromName,
                        toName = targetName,
                        moved = activeTerritoryCharge.addedArmies,
                    )
                } else {
                    strings.enemyChargingBanner(
                        playerName = activeTerritoryCharge.playerName,
                        territoryName = targetName,
                        added = activeTerritoryCharge.addedArmies,
                        totalArmies = activeTerritoryCharge.resultingArmies,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MahoganyInk.copy(alpha = 0.94f),
                    border = BorderStroke(1.8.dp, BurnishedGoldBright),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .semantics(mergeDescendants = true) {}
                        .testTag("risk_enemy_charge_callout"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(factionColor, CircleShape),
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = factionColor,
                            border = BorderStroke(0.8.dp, BurnishedGoldBright),
                        ) {
                            Text(
                                text = if (isFortify) strings.enemyFortifyingTag else strings.enemyChargingTag,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Black),
                                color = IvoryCardSurface,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = summaryLine,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = BurnishedGoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Inspected / Focused Territory Pill (placed safely below the unified top bar)
            val focusId = effectiveTargetId ?: effectiveOriginId ?: lastConqueredTerritoryId
            if (focusId != null) {
                val def = RiskWorldAtlas.byId[focusId]
                val tState = state.territories[focusId]
                val owner = state.playerById(tState?.ownerId)
                if (def != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MahoganyInk.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, BurnishedGold),
                        modifier = Modifier.widthIn(max = 260.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .background(
                                        color = owner?.let { riskFactionColor(it.colorIndex) } ?: BurnishedGold,
                                        shape = CircleShape,
                                    )
                            )
                            Column {
                                val landmarkSuffix = if (state.isRevisedMode()) {
                                    buildList {
                                        if (state.isAnyCapital(focusId)) add("👑 ${strings.capitalBadgeLabel}")
                                        if (state.isCityTerritory(focusId)) add("🏛 ${strings.cityBadgeLabel}")
                                        state.airfieldAt(focusId)?.let { af ->
                                            add(if (af.isMajorCommandAirfield) "✈ ${strings.majorAirfieldBadgeLabel}" else "✈ ${strings.minorAirfieldBadgeLabel}")
                                        }
                                    }.joinToString(" · ")
                                } else ""
                                Text(
                                    text = def.name(strings.isPersian),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${def.continent.title(strings.isPersian)} (+${strings.digits(def.continent.bonusArmies)}) · ${strings.digits(tState?.armies ?: 0)} ${strings.armiesLabel}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = BurnishedGoldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (landmarkSuffix.isNotEmpty()) {
                                    Text(
                                        text = landmarkSuffix,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                        color = RiskPalette.Teal_FF90E0EF,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tap-outside scrim to close the Map Options popover smoothly when open
        if (isMapOptionsOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { isMapOptionsOpen = false },
                    ),
            )
        }

        // Bottom-Start: Floating Map Layers Button anchored cleanly beside Mini-Map / Legend (Zero Overlap)
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .displayCutoutPadding()
                .navigationBarsPadding()
                .padding(start = 8.dp, bottom = 8.dp, end = 64.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val activeOptionsCount = listOf(isAutoZoomOn, showOwnerFlagsLayer, isRivalDiceOn).count { it }
            Box {
                Surface(
                    onClick = {
                        haptics.cardTap()
                        isMapOptionsOpen = !isMapOptionsOpen
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isMapOptionsOpen) ImperialJade else MahoganyInk.copy(alpha = 0.92f),
                    border = BorderStroke(
                        width = if (isMapOptionsOpen) 1.6.dp else 1.2.dp,
                        color = if (isMapOptionsOpen) BurnishedGoldBright else BurnishedGold,
                    ),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("risk_map_options_fab"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isMapOptionsOpen) Icons.Default.Close else Icons.Default.Layers,
                            contentDescription = strings.mapOptionsBtnDesc,
                            tint = if (isMapOptionsOpen) IvoryCardSurface else BurnishedGoldBright,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                // Subtle active-toggles count badge on top-end of the Layers button
                if (!isMapOptionsOpen && activeOptionsCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = ImperialJade,
                        border = BorderStroke(1.dp, BurnishedGoldBright),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(17.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = strings.digits(activeOptionsCount),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = IvoryCardSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Live Interactive Mini-Map Radar when zoomed (> 1.15x) OR Faction Force Legend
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
                    modifier = Modifier.testTag("risk_minimap_indicator"),
                )
            } else if (showOwnerFlagsLayer) {
                RiskFactionForceLegend(
                    state = state,
                    strings = strings,
                    highlightPlayerId = highlightPlayerId,
                    modifier = Modifier.testTag("risk_map_faction_legend"),
                )
            }
        }

        // Anchored Popover opening directly above the Bottom-Start Layers button without shifting the bottom bar
        AnimatedVisibility(
            visible = isMapOptionsOpen,
            enter = fadeIn(tween(150)) + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut(tween(120)) + shrinkVertically(shrinkTowards = Alignment.Bottom),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = 60.dp, top = 6.dp, end = 64.dp),
        ) {
            val isViewTransformed = scale > 1.02f || panOffset != Offset.Zero
            val currentZoomPct = (scale * 100f).roundToInt()
            RiskMapOptionsPopover(
                strings = strings,
                isAutoZoomOn = isAutoZoomOn,
                showOwnerFlagsLayer = showOwnerFlagsLayer,
                isRivalDiceOn = isRivalDiceOn,
                isViewTransformed = isViewTransformed,
                currentZoomPct = currentZoomPct,
                onToggleAutoZoom = {
                    haptics.cardTap()
                    if (onToggleAutoZoom != null) {
                        onToggleAutoZoom()
                    } else {
                        localAutoZoomEnabled = !localAutoZoomEnabled
                    }
                },
                onToggleFlags = {
                    haptics.cardTap()
                    showOwnerFlagsLayer = !showOwnerFlagsLayer
                },
                onToggleRivalDice = {
                    haptics.cardTap()
                    if (onToggleOtherPlayersDiceRolls != null) {
                        onToggleOtherPlayersDiceRolls()
                    } else {
                        localShowRivalDice = !localShowRivalDice
                    }
                },
                onResetView = {
                    haptics.cardTap()
                    animateCameraTo(1f, Offset.Zero)
                    isMapOptionsOpen = false
                },
                onClose = { isMapOptionsOpen = false },
            )
        }

        // Bottom-End: Accessible 48.dp Zoom In / Zoom Out / Reset Fit Controls + Zoom Level Pill
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .displayCutoutPadding()
                .navigationBarsPadding()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MahoganyInk.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.75f)),
            ) {
                val pct = (scale * 100f).roundToInt()
                Text(
                    text = "${strings.digits(pct)}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = BurnishedGoldBright,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
            MapZoomButton(
                icon = Icons.Default.Add,
                contentDescription = strings.zoomInDesc,
                testTag = "risk_map_zoom_in",
                onClick = {
                    haptics.cardTap()
                    val next = (scale + 0.55f).coerceIn(RiskMapViewportMath.MIN_SCALE, RiskMapViewportMath.MAX_SCALE)
                    animateCameraTo(next, panOffset)
                },
            )
            MapZoomButton(
                icon = Icons.Default.Remove,
                contentDescription = strings.zoomOutDesc,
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

/**
 * Renders the choreographed 3-stage on-map Attack & Defense animation:
 * 1) 0.00..0.46: Fiery attacker muzzle burst + parabolic cannonball salvo arc with glowing embers
 * 2) 0.36..0.84: Defender Admiral Cobalt shield flash & deflection crest + concentric shockwave rings
 * 3) 0.48..1.00: Rising -N casualty pills over attacker/defender + golden conquest starburst
 */
private fun DrawScope.drawOnMapCombatAnimation(
    fromScreen: Offset,
    toScreen: Offset,
    isWrapAround: Boolean,
    leftEdgeX: Float,
    rightEdgeX: Float,
    event: RiskBattleAnimationEvent,
    progress: Float,
    effectiveScale: Float,
    strings: RiskStringBundle,
    badgePaint: Paint,
) {
    val report = event.report
    val s = effectiveScale.coerceIn(0.7f, 1.8f)

    // Stage 1: Attacker Muzzle Flash & Parabolic Cannonball Salvo Arc (0.00 -> 0.46)
    val arcT = (progress / 0.46f).coerceIn(0f, 1f)
    if (progress <= 0.58f) {
        val fadeArc = if (progress <= 0.46f) 1f else (1f - (progress - 0.46f) / 0.12f).coerceIn(0f, 1f)

        // Muzzle flash burst at attacker origin
        if (progress <= 0.30f) {
            val muzzleT = (progress / 0.30f).coerceIn(0f, 1f)
            val muzzleR = (10f + 22f * muzzleT) * s
            drawCircle(
                color = RiskPalette.Gold_FFFFB300.copy(alpha = (1f - muzzleT) * 0.72f),
                radius = muzzleR,
                center = fromScreen,
            )
            drawCircle(
                color = RiskPalette.Crimson_FFFF3D00.copy(alpha = (1f - muzzleT) * 0.85f),
                radius = muzzleR * 0.65f,
                center = fromScreen,
                style = Stroke(width = 3f * s),
            )
        }

        if (!isWrapAround) {
            val mid = Offset((fromScreen.x + toScreen.x) / 2f, (fromScreen.y + toScreen.y) / 2f)
            val dist = hypot(toScreen.x - fromScreen.x, toScreen.y - fromScreen.y)
            val arcLift = (dist * 0.28f).coerceIn(24f * s, 90f * s)
            val control = Offset(mid.x, mid.y - arcLift)

            fun quadPt(t: Float): Offset {
                val u = 1f - t
                return Offset(
                    x = u * u * fromScreen.x + 2f * u * t * control.x + t * t * toScreen.x,
                    y = u * u * fromScreen.y + 2f * u * t * control.y + t * t * toScreen.y,
                )
            }

            // Glowing dashed arc trail up to current projectile position
            val trailPath = Path()
            val steps = 20
            val maxStep = (steps * arcT).roundToInt().coerceAtLeast(1)
            for (i in 0..maxStep) {
                val pt = quadPt(i.toFloat() / steps)
                if (i == 0) trailPath.moveTo(pt.x, pt.y) else trailPath.lineTo(pt.x, pt.y)
            }
            drawPath(
                path = trailPath,
                color = RiskPalette.Amber_FFFF6D00.copy(alpha = 0.55f * fadeArc),
                style = Stroke(width = 5.5f * s, cap = StrokeCap.Round),
            )
            drawPath(
                path = trailPath,
                color = RiskPalette.Gold_FFFFD54F.copy(alpha = 0.92f * fadeArc),
                style = Stroke(width = 2.4f * s, cap = StrokeCap.Round),
            )

            // Flying cannonball comet + trailing embers
            if (progress <= 0.48f) {
                val head = quadPt(arcT)
                // Trailing sparks
                for (k in 1..3) {
                    val sparkT = (arcT - k * 0.055f).coerceAtLeast(0f)
                    val sp = quadPt(sparkT)
                    drawCircle(
                        color = RiskPalette.Amber_FFFFAB00.copy(alpha = (0.75f - k * 0.2f)),
                        radius = (5.2f - k * 1.1f) * s,
                        center = sp,
                    )
                }
                // Core fiery projectile
                drawCircle(
                    color = RiskPalette.Crimson_FFFF3D00.copy(alpha = 0.6f),
                    radius = 10.5f * s,
                    center = head,
                )
                drawCircle(
                    color = RiskPalette.Gold_FFFFF176,
                    radius = 5.2f * s,
                    center = head,
                )
                drawCircle(
                    color = MahoganyInk,
                    radius = 2.8f * s,
                    center = head,
                )
            }
        } else {
            // Pacific wrap-around salvo: fire off nearest edge in first half, arrive from opposite edge
            val goingWest = fromScreen.x < toScreen.x
            if (arcT < 0.5f) {
                val subT = arcT * 2f
                val edgeTarget = Offset(if (goingWest) leftEdgeX else rightEdgeX, fromScreen.y)
                val head = Offset(
                    fromScreen.x + (edgeTarget.x - fromScreen.x) * subT,
                    fromScreen.y - sin(subT * PI).toFloat() * 16f * s,
                )
                drawLine(RiskPalette.Amber_FFFFAB00.copy(alpha = 0.85f * fadeArc), fromScreen, head, strokeWidth = 3.2f * s, cap = StrokeCap.Round)
                drawCircle(RiskPalette.Crimson_FFFF3D00, radius = 8f * s, center = head)
                drawCircle(RiskPalette.Gold_FFFFF176, radius = 4f * s, center = head)
            } else {
                val subT = (arcT - 0.5f) * 2f
                val edgeStart = Offset(if (goingWest) rightEdgeX else leftEdgeX, toScreen.y)
                val head = Offset(
                    edgeStart.x + (toScreen.x - edgeStart.x) * subT,
                    toScreen.y - sin(subT * PI).toFloat() * 16f * s,
                )
                drawLine(RiskPalette.Amber_FFFFAB00.copy(alpha = 0.85f * fadeArc), edgeStart, head, strokeWidth = 3.2f * s, cap = StrokeCap.Round)
                drawCircle(RiskPalette.Crimson_FFFF3D00, radius = 8f * s, center = head)
                drawCircle(RiskPalette.Gold_FFFFF176, radius = 4f * s, center = head)
            }
        }
    }

    // Stage 2: Defender Shield Flash & Concentric Shockwave Impact (0.36 -> 0.86)
    if (progress in 0.36f..0.88f) {
        val impactT = ((progress - 0.36f) / 0.52f).coerceIn(0f, 1f)
        val fadeImpact = (1f - impactT).coerceIn(0f, 1f)

        // Concentric shockwave ring around defender
        val ringR1 = (14f + 36f * impactT) * s
        val ringR2 = (8f + 24f * impactT) * s
        val ringColor = if (report.conquered) BurnishedGoldBright else RiskPalette.Crimson_FFFF5252
        drawCircle(
            color = ringColor.copy(alpha = fadeImpact * 0.85f),
            radius = ringR1,
            center = toScreen,
            style = Stroke(width = (3.4f * fadeImpact + 1f) * s),
        )
        drawCircle(
            color = RiskPalette.Gold_FFFFD54F.copy(alpha = fadeImpact * 0.72f),
            radius = ringR2,
            center = toScreen,
            style = Stroke(width = 2.2f * s),
        )

        // Defender Heraldic Cobalt Shield Pulse (brightest when defending/holding ground!)
        val shieldAlpha = sin(impactT * PI).toFloat() * if (report.conquered) 0.55f else 0.94f
        val shieldRadius = (19f + 4f * sin(impactT * PI).toFloat()) * s
        drawDefenderShieldCrest(
            center = toScreen,
            radius = shieldRadius,
            alpha = shieldAlpha,
            breached = report.conquered,
        )

        // Counter-hit recoil ring on Attacker if Attacker suffered losses
        if (report.attackerLosses > 0) {
            val recoilR = (12f + 24f * impactT) * s
            drawCircle(
                color = RiskPalette.Cobalt_FF42A5F5.copy(alpha = fadeImpact * 0.82f),
                radius = recoilR,
                center = fromScreen,
                style = Stroke(width = 2.8f * s),
            )
        }
    }

    // Stage 3: Conquest Golden Starburst (0.50 -> 1.00)
    if (report.conquered && progress >= 0.48f) {
        val burstT = ((progress - 0.48f) / 0.52f).coerceIn(0f, 1f)
        val burstAlpha = (1f - burstT).coerceIn(0f, 1f)
        val rayLen = (14f + 34f * burstT) * s
        for (i in 0 until 8) {
            val angle = i * (PI / 4.0) + burstT * 0.35
            val startPt = Offset(
                toScreen.x + (cos(angle) * rayLen * 0.38f).toFloat(),
                toScreen.y + (sin(angle) * rayLen * 0.38f).toFloat(),
            )
            val endPt = Offset(
                toScreen.x + (cos(angle) * rayLen).toFloat(),
                toScreen.y + (sin(angle) * rayLen).toFloat(),
            )
            drawLine(
                color = BurnishedGoldBright.copy(alpha = burstAlpha),
                start = startPt,
                end = endPt,
                strokeWidth = 3f * s,
                cap = StrokeCap.Round,
            )
        }
        drawCircle(
            color = ImperialJade.copy(alpha = burstAlpha * 0.65f),
            radius = (16f + 26f * burstT) * s,
            center = toScreen,
            style = Stroke(width = 3.2f * s),
        )
    }

    // Stage 3B: Rising Floating Casualty Pills (-N) over Defender & Attacker (0.44 -> 1.00)
    if (progress >= 0.44f) {
        val riseT = ((progress - 0.44f) / 0.56f).coerceIn(0f, 1f)
        val alpha = if (riseT < 0.72f) 1f else ((1f - riseT) / 0.28f).coerceIn(0f, 1f)
        val riseY = (14f + 28f * riseT) * s

        if (report.defenderLosses > 0) {
            drawFloatingCasualtyPill(
                center = Offset(toScreen.x, toScreen.y - riseY),
                label = "-${strings.digits(report.defenderLosses)}",
                bgColor = RiskPalette.Crimson_FFD32F2F.copy(alpha = alpha * 0.95f),
                borderColor = BurnishedGoldBright.copy(alpha = alpha),
                textColor = IvoryCardSurface.copy(alpha = alpha),
                scale = s,
                paint = badgePaint,
            )
        } else if (!report.conquered) {
            drawFloatingCasualtyPill(
                center = Offset(toScreen.x, toScreen.y - riseY),
                label = if (strings.isPersian) "دفاع موفق" else "HELD!",
                bgColor = RiskPalette.Cobalt_FF1D4E89.copy(alpha = alpha * 0.95f),
                borderColor = RiskPalette.Cobalt_FF90CAF9.copy(alpha = alpha),
                textColor = IvoryCardSurface.copy(alpha = alpha),
                scale = s,
                paint = badgePaint,
            )
        }

        if (report.attackerLosses > 0) {
            drawFloatingCasualtyPill(
                center = Offset(fromScreen.x, fromScreen.y - riseY),
                label = "-${strings.digits(report.attackerLosses)}",
                bgColor = RiskPalette.Crimson_FF8E1B1B.copy(alpha = alpha * 0.95f),
                borderColor = RiskPalette.Crimson_FFFFAB91.copy(alpha = alpha),
                textColor = IvoryCardSurface.copy(alpha = alpha),
                scale = s,
                paint = badgePaint,
            )
        }
    }
}

private fun DrawScope.drawReinforceCountPillBadge(
    deltaBadge: RiskMapBadgeLayout.BadgeCircle,
    label: String,
    bgColor: Color,
    borderColor: Color,
    paint: Paint,
) {
    val deltaR = deltaBadge.radius
    paint.textSize = (deltaR * 1.08f).coerceIn(8.2f, 13f)
    paint.color = IvoryCardSurface.toArgb()
    val textW = paint.measureText(label)
    val textBaselineY = deltaBadge.center.y - (paint.descent() + paint.ascent()) / 2f

    if (textW + 6f <= deltaR * 2f) {
        drawCircle(
            color = Color.Black.copy(alpha = 0.45f),
            radius = deltaR + 1.1f,
            center = deltaBadge.center + Offset(0f, 1.0f),
        )
        drawCircle(color = bgColor, radius = deltaR, center = deltaBadge.center)
        drawCircle(color = borderColor, radius = deltaR, center = deltaBadge.center, style = Stroke(width = 1.4f))
        drawContext.canvas.nativeCanvas.drawText(label, deltaBadge.center.x, textBaselineY, paint)
    } else {
        // Expand pill leftward only so right edge never creeps toward the medallion or Capital Crown
        val pillH = deltaR * 2f
        val pillW = (textW + 8f).coerceAtLeast(pillH)
        val rightEdge = deltaBadge.center.x + deltaR
        val pillTopLeft = Offset(rightEdge - pillW, deltaBadge.center.y - deltaR)
        val corner = CornerRadius(deltaR, deltaR)
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.45f),
            topLeft = pillTopLeft + Offset(0f, 1.0f),
            size = Size(pillW, pillH),
            cornerRadius = corner,
        )
        drawRoundRect(color = bgColor, topLeft = pillTopLeft, size = Size(pillW, pillH), cornerRadius = corner)
        drawRoundRect(
            color = borderColor,
            topLeft = pillTopLeft,
            size = Size(pillW, pillH),
            cornerRadius = corner,
            style = Stroke(width = 1.4f),
        )
        drawContext.canvas.nativeCanvas.drawText(label, rightEdge - pillW * 0.5f, textBaselineY, paint)
    }
}

/**
 * Renders bold concentric shockwaves, rising golden sparks/chevrons, optional Fortify troop-march
 * trail, and a large floating `+N` badge when an enemy reinforces or fortifies a territory.
 */
private fun DrawScope.drawOnMapTerritoryChargeAnimation(
    toScreen: Offset,
    fromScreen: Offset?,
    isWrapAround: Boolean,
    event: RiskTerritoryChargeEvent,
    factionColor: Color,
    progress: Float,
    effectiveScale: Float,
    strings: RiskStringBundle,
    badgePaint: Paint,
) {
    val s = effectiveScale.coerceIn(0.75f, 1.8f)

    // 1. Fortify Troop-March Animated Arc when moving troops between owned territories
    if (fromScreen != null && !isWrapAround && progress <= 0.78f) {
        val marchT = (progress / 0.55f).coerceIn(0f, 1f)
        val fadeMarch = if (progress <= 0.55f) 1f else (1f - (progress - 0.55f) / 0.23f).coerceIn(0f, 1f)
        val mid = Offset((fromScreen.x + toScreen.x) / 2f, (fromScreen.y + toScreen.y) / 2f)
        val dist = hypot(toScreen.x - fromScreen.x, toScreen.y - fromScreen.y).coerceAtLeast(1f)
        val ctrl = Offset(mid.x, mid.y - (dist * 0.20f).coerceIn(16f * s, 56f * s))

        fun marchPt(t: Float): Offset {
            val u = 1f - t
            return Offset(
                x = u * u * fromScreen.x + 2f * u * t * ctrl.x + t * t * toScreen.x,
                y = u * u * fromScreen.y + 2f * u * t * ctrl.y + t * t * toScreen.y,
            )
        }

        val marchPath = Path()
        val steps = 18
        val maxStep = (steps * marchT).roundToInt().coerceAtLeast(1)
        for (i in 0..maxStep) {
            val pt = marchPt(i.toFloat() / steps)
            if (i == 0) marchPath.moveTo(pt.x, pt.y) else marchPath.lineTo(pt.x, pt.y)
        }
        drawPath(
            path = marchPath,
            color = factionColor.copy(alpha = 0.65f * fadeMarch),
            style = Stroke(width = 6.2f * s, cap = StrokeCap.Round),
        )
        drawPath(
            path = marchPath,
            color = BurnishedGoldBright.copy(alpha = 0.95f * fadeMarch),
            style = Stroke(
                width = 2.8f * s,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f * s, 6f * s), -progress * 40f),
            ),
        )
        val leadPt = marchPt(marchT)
        drawCircle(color = BurnishedGoldBright.copy(alpha = fadeMarch), radius = 6.5f * s, center = leadPt)
    }

    // 2. Three staggered concentric energy shockwave rings expanding cleanly from the charged center
    for (ringIdx in 0..2) {
        val delayOffset = ringIdx * 0.14f
        val ringT = ((progress - delayOffset) / (1f - delayOffset)).coerceIn(0f, 1f)
        if (ringT > 0f && ringT < 1f) {
            val fadeRing = (1f - ringT).coerceIn(0f, 1f)
            if (fadeRing > 0.01f) {
                val radius = (14f + (50f + ringIdx * 10f) * ringT) * s
                val ringColor = when (ringIdx) {
                    0 -> RiskPalette.Ivory_FFFFF8E1
                    1 -> BurnishedGoldBright
                    else -> factionColor
                }
                drawCircle(
                    color = ringColor.copy(alpha = fadeRing * 0.90f),
                    radius = radius,
                    center = toScreen,
                    style = Stroke(width = (3.8f * fadeRing + 1.2f) * s),
                )
            }
        }
    }

    // 3. Radial ascending golden sparks around the charging medallion
    if (progress in 0.05f..0.90f) {
        val sparkT = ((progress - 0.05f) / 0.85f).coerceIn(0f, 1f)
        val sparkAlpha = sin(sparkT * PI).toFloat()
        if (sparkAlpha > 0.01f) {
            for (i in 0 until 8) {
                val angle = i * (PI / 4.0) - PI / 8.0
                val radialDist = (16f + 28f * sparkT) * s
                val liftY = -14f * sparkT * s
                val sp = Offset(
                    x = toScreen.x + (cos(angle) * radialDist).toFloat(),
                    y = toScreen.y + (sin(angle) * radialDist * 0.78f).toFloat() + liftY,
                )
                drawCircle(
                    color = if (i % 2 == 0) BurnishedGoldBright.copy(alpha = 0.92f * sparkAlpha) else IvoryCardSurface.copy(alpha = 0.85f * sparkAlpha),
                    radius = (3.6f * (1f - sparkT * 0.4f)) * s,
                    center = sp,
                )
            }
        }
    }

    // 4. Bold Rising "+N" Charge Pill cleanly above the medallion
    val riseAlpha = when {
        progress < 0.12f -> (progress / 0.12f).coerceIn(0f, 1f)
        progress < 0.74f -> 1f
        else -> ((1f - progress) / 0.26f).coerceIn(0f, 1f)
    }
    if (riseAlpha > 0.01f) {
        val riseOffsetY = (18f + 30f * progress) * s
        val pillLabel = if (event.totalAddedThisTurnOnTerritory > event.addedArmies) {
            "+${strings.digits(event.addedArmies)} (▲${strings.digits(event.totalAddedThisTurnOnTerritory)})"
        } else {
            "+${strings.digits(event.addedArmies)}"
        }
        drawFloatingCasualtyPill(
            center = Offset(toScreen.x, toScreen.y - riseOffsetY),
            label = pillLabel,
            bgColor = factionColor.copy(alpha = 0.96f * riseAlpha),
            borderColor = BurnishedGoldBright.copy(alpha = riseAlpha),
            textColor = IvoryCardSurface.copy(alpha = riseAlpha),
            scale = s * 1.18f,
            paint = badgePaint,
        )
    }
}

private fun DrawScope.drawDefenderShieldCrest(
    center: Offset,
    radius: Float,
    alpha: Float,
    breached: Boolean,
) {
    val shieldPath = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.82f, center.y - radius * 0.55f)
        lineTo(center.x + radius * 0.74f, center.y + radius * 0.25f)
        quadraticTo(center.x + radius * 0.45f, center.y + radius * 0.78f, center.x, center.y + radius)
        quadraticTo(center.x - radius * 0.45f, center.y + radius * 0.78f, center.x - radius * 0.74f, center.y + radius * 0.25f)
        lineTo(center.x - radius * 0.82f, center.y - radius * 0.55f)
        close()
    }
    val fill = if (breached) RiskPalette.Cobalt_FF1E88E5.copy(alpha = alpha * 0.26f) else RiskPalette.Cobalt_FF1976D2.copy(alpha = alpha * 0.40f)
    val rim = if (breached) RiskPalette.Amber_FFFFB74D.copy(alpha = alpha) else RiskPalette.Cobalt_FF82B1FF.copy(alpha = alpha)
    drawPath(path = shieldPath, color = fill)
    drawPath(path = shieldPath, color = rim, style = Stroke(width = (radius * 0.14f).coerceIn(2f, 4.5f), join = StrokeJoin.Round))
}

private fun DrawScope.drawFloatingCasualtyPill(
    center: Offset,
    label: String,
    bgColor: Color,
    borderColor: Color,
    textColor: Color,
    scale: Float,
    paint: Paint,
) {
    paint.textSize = (11.5f * scale).coerceIn(11f, 18f)
    paint.color = textColor.toArgb()
    val textW = paint.measureText(label)
    val pillW = textW + 14f * scale
    val pillH = 19f * scale
    val topLeft = Offset(center.x - pillW / 2f, center.y - pillH / 2f)
    val corner = CornerRadius(pillH / 2f, pillH / 2f)
    drawRoundRect(color = bgColor, topLeft = topLeft, size = Size(pillW, pillH), cornerRadius = corner)
    drawRoundRect(color = borderColor, topLeft = topLeft, size = Size(pillW, pillH), cornerRadius = corner, style = Stroke(width = 1.4f))
    val textY = center.y - (paint.descent() + paint.ascent()) / 2f
    drawContext.canvas.nativeCanvas.drawText(label, center.x, textY, paint)
}

private fun DrawScope.drawCurvedTacticalArrow(
    start: Offset,
    end: Offset,
    color: Color,
    strokeWidth: Float,
    dashed: Boolean,
    arrowSize: Float,
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    val mid = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
    val lift = (dist * 0.14f).coerceIn(8f, 32f)
    val ctrl = Offset(mid.x - (dy / dist) * lift * 0.35f, mid.y - lift)

    val path = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f) else null,
        ),
    )
    // Tangent near end for crisp arrowhead
    val tx = end.x - ctrl.x
    val ty = end.y - ctrl.y
    val tLen = hypot(tx, ty).coerceAtLeast(1f)
    val dir = Offset(tx / tLen, ty / tLen)
    drawArrowChevron(end - dir * (arrowSize * 0.9f), dir, arrowSize, color)
}

private fun DrawScope.drawArrowChevron(
    tip: Offset,
    dir: Offset,
    size: Float,
    color: Color,
) {
    val perp = Offset(-dir.y, dir.x)
    val back = tip - dir * size
    val p1 = back + perp * (size * 0.55f)
    val p2 = back - perp * (size * 0.55f)
    val arrowPath = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        close()
    }
    drawPath(path = arrowPath, color = color)
}

private fun DrawScope.drawVintageCompassRose(
    center: Offset,
    radius: Float,
    primaryColor: Color,
    accentColor: Color,
) {
    drawCircle(color = primaryColor, radius = radius, center = center, style = Stroke(width = 1.6f))
    drawCircle(color = primaryColor.copy(alpha = primaryColor.alpha * 0.6f), radius = radius * 0.78f, center = center, style = Stroke(width = 1f))
    drawCircle(color = primaryColor.copy(alpha = primaryColor.alpha * 0.5f), radius = radius * 0.16f, center = center)

    // 4 intercardinal minor points
    for (i in 0 until 4) {
        val angle = (i * 90.0 + 45.0) * PI / 180.0
        val tip = Offset(center.x + (cos(angle) * radius * 0.72f).toFloat(), center.y + (sin(angle) * radius * 0.72f).toFloat())
        val leftAngle = angle - 0.28
        val rightAngle = angle + 0.28
        val sideR = radius * 0.20f
        val p = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(center.x + (cos(leftAngle) * sideR).toFloat(), center.y + (sin(leftAngle) * sideR).toFloat())
            lineTo(center.x, center.y)
            lineTo(center.x + (cos(rightAngle) * sideR).toFloat(), center.y + (sin(rightAngle) * sideR).toFloat())
            close()
        }
        drawPath(p, color = primaryColor.copy(alpha = primaryColor.alpha * 0.65f))
    }

    // 4 cardinal points (North tipped in lacquer red)
    for (i in 0 until 4) {
        val angle = (i * 90.0 - 90.0) * PI / 180.0
        val tip = Offset(center.x + (cos(angle) * radius * 1.06f).toFloat(), center.y + (sin(angle) * radius * 1.06f).toFloat())
        val leftAngle = angle - 0.34
        val rightAngle = angle + 0.34
        val sideR = radius * 0.24f
        val leftHalf = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(center.x + (cos(leftAngle) * sideR).toFloat(), center.y + (sin(leftAngle) * sideR).toFloat())
            lineTo(center.x, center.y)
            close()
        }
        val rightHalf = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(center.x + (cos(rightAngle) * sideR).toFloat(), center.y + (sin(rightAngle) * sideR).toFloat())
            lineTo(center.x, center.y)
            close()
        }
        drawPath(leftHalf, color = if (i == 0) accentColor else primaryColor)
        drawPath(rightHalf, color = primaryColor.copy(alpha = primaryColor.alpha * 0.55f))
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
        val mx = (localPos.x / miniSize.width.toFloat()).coerceIn(0f, 1f) * RiskWorldAtlas.MAP_WIDTH
        val my = (localPos.y / miniSize.height.toFloat()).coerceIn(0f, 1f) * RiskWorldAtlas.MAP_HEIGHT
        latestNavigate(MapPoint(mx, my))
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MahoganyInk.copy(alpha = 0.88f),
        border = BorderStroke(1.2.dp, BurnishedGold),
        shadowElevation = 6.dp,
        modifier = modifier.size(width = 116.dp, height = 64.dp),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { miniSize = it }
                .pointerInput(Unit) {
                    detectTapGestures { pos -> jumpFromLocalOffset(pos) }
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
            if (mw <= 0f || mh <= 0f) return@Canvas

            val sx = mw / RiskWorldAtlas.MAP_WIDTH
            val sy = mh / RiskWorldAtlas.MAP_HEIGHT

            // Miniature territory dots colored by owner
            for (def in RiskWorldAtlas.territories) {
                val ownerId = state.territories[def.id]?.ownerId
                val dotColor = ownerId?.let { playerColorMap[it] } ?: RiskPalette.Sepia_FF7D705F
                drawCircle(
                    color = dotColor,
                    radius = 2.2f,
                    center = Offset(def.center.x * sx, def.center.y * sy),
                )
            }

            // Visible viewport rectangle projected back into map coordinates
            val topLeftMap = RiskMapViewportMath.screenToMap(
                screenPt = Offset.Zero,
                scale = scale,
                panOffset = panOffset,
                viewportWidth = viewportSize.width.toFloat(),
                viewportHeight = viewportSize.height.toFloat(),
            )
            val bottomRightMap = RiskMapViewportMath.screenToMap(
                screenPt = Offset(viewportSize.width.toFloat(), viewportSize.height.toFloat()),
                scale = scale,
                panOffset = panOffset,
                viewportWidth = viewportSize.width.toFloat(),
                viewportHeight = viewportSize.height.toFloat(),
            )
            if (topLeftMap != null && bottomRightMap != null) {
                val rx = (topLeftMap.x * sx).coerceIn(0f, mw)
                val ry = (topLeftMap.y * sy).coerceIn(0f, mh)
                val rw = ((bottomRightMap.x - topLeftMap.x) * sx).coerceIn(10f, mw - rx)
                val rh = ((bottomRightMap.y - topLeftMap.y) * sy).coerceIn(8f, mh - ry)
                drawRoundRect(
                    color = BurnishedGoldBright.copy(alpha = 0.22f),
                    topLeft = Offset(rx, ry),
                    size = Size(rw, rh),
                    cornerRadius = CornerRadius(3f, 3f),
                )
                drawRoundRect(
                    color = BurnishedGoldBright,
                    topLeft = Offset(rx, ry),
                    size = Size(rw, rh),
                    cornerRadius = CornerRadius(3f, 3f),
                    style = Stroke(width = 1.6f),
                )
            }
        }
    }
}

@Composable
private fun RiskFactionForceLegend(
    state: RiskGameState,
    strings: RiskStringBundle,
    highlightPlayerId: String? = null,
    modifier: Modifier = Modifier,
) {
    val activePlayers = remember(state.players, state.territories) {
        // Always keep footer order identical to state.players (first player to last player).
        state.players
            .filter { !it.isEliminated }
            .map { p ->
                Triple(
                    p,
                    RiskEngine.territoryCountFor(state, p.id),
                    RiskEngine.totalArmiesFor(state, p.id),
                )
            }
    }
    if (activePlayers.isEmpty()) return

    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        activePlayers.forEach { (player, territories, armies) ->
            val factionColor = riskFactionColor(player.colorIndex)
            val isActive = state.activePlayer()?.id == player.id
            val isSelf = highlightPlayerId != null && player.id == highlightPlayerId
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MahoganyInk.copy(alpha = if (isActive || isSelf) 0.94f else 0.78f),
                border = BorderStroke(
                    width = if (isActive || isSelf) 1.5.dp else 1.dp,
                    color = when {
                        isActive -> BurnishedGoldBright
                        isSelf -> IvoryCardSurface
                        else -> factionColor.copy(alpha = 0.85f)
                    },
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(factionColor, CircleShape)
                    )
                    Text(
                        text = player.name.take(9),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (isActive || isSelf) FontWeight.ExtraBold else FontWeight.SemiBold,
                        ),
                        color = IvoryCardSurface,
                        maxLines = 1,
                    )
                    if (isSelf) {
                        Text(
                            text = if (strings.isPersian) "شما" else "You",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                            ),
                            color = BurnishedGoldBright,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = "${strings.digits(territories)}·${strings.digits(armies)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = BurnishedGoldBright,
                        maxLines = 1,
                    )
                }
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
        color = MahoganyInk.copy(alpha = 0.88f),
        border = BorderStroke(1.2.dp, BurnishedGold),
        shadowElevation = 4.dp,
        modifier = Modifier.size(48.dp),
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .testTag(testTag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = IvoryCardSurface,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * Draws a crisp owner faction pennant flag planted right beside the territory's troop medallion
 * with distinct heraldic stripes per faction for effortless colorblind-friendly board scanning.
 */
private fun DrawScope.drawOwnerFlagPennant(
    anchor: Offset,
    scale: Float,
    factionColor: Color,
    colorIndex: Int,
    highlighted: Boolean,
) {
    val poleH = (16f * scale).coerceIn(11f, 24f)
    val flagW = (13f * scale).coerceIn(9f, 20f)
    val flagH = (8.5f * scale).coerceIn(6.5f, 13.5f)
    val poleTop = anchor + Offset(0f, -poleH)

    // Brass flagpole
    drawLine(
        color = if (highlighted) BurnishedGoldBright else RiskPalette.Sepia_FFE7CFA0,
        start = anchor + Offset(0f, 1.5f),
        end = poleTop,
        strokeWidth = (1.7f * scale).coerceIn(1.3f, 2.8f),
        cap = StrokeCap.Round,
    )
    drawCircle(
        color = BurnishedGoldBright,
        radius = (1.7f * scale).coerceIn(1.2f, 2.6f),
        center = poleTop,
    )

    // Swallowtail pennant cloth
    val flagPath = Path().apply {
        moveTo(poleTop.x, poleTop.y + 0.8f)
        lineTo(poleTop.x + flagW, poleTop.y + 1.4f)
        lineTo(poleTop.x + flagW * 0.74f, poleTop.y + flagH * 0.54f)
        lineTo(poleTop.x + flagW, poleTop.y + flagH)
        lineTo(poleTop.x, poleTop.y + flagH)
        close()
    }
    drawPath(path = flagPath, color = factionColor)
    drawPath(
        path = flagPath,
        color = if (highlighted) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.85f),
        style = Stroke(width = 0.9f, join = StrokeJoin.Round),
    )

    // Subtle heraldic chevron/dot accent by faction index for colorblind legibility
    val accent = IvoryCardSurface.copy(alpha = 0.88f)
    when (colorIndex % 3) {
        0 -> drawLine(
            color = accent,
            start = Offset(poleTop.x + flagW * 0.16f, poleTop.y + flagH * 0.54f),
            end = Offset(poleTop.x + flagW * 0.62f, poleTop.y + flagH * 0.54f),
            strokeWidth = 1.2f,
            cap = StrokeCap.Round,
        )
        1 -> drawCircle(
            color = accent,
            radius = (flagH * 0.22f).coerceIn(1.4f, 2.8f),
            center = Offset(poleTop.x + flagW * 0.38f, poleTop.y + flagH * 0.54f),
        )
        else -> drawLine(
            color = accent,
            start = Offset(poleTop.x + flagW * 0.36f, poleTop.y + flagH * 0.22f),
            end = Offset(poleTop.x + flagW * 0.36f, poleTop.y + flagH * 0.84f),
            strokeWidth = 1.2f,
            cap = StrokeCap.Round,
        )
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val clamped = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * clamped,
        green = a.green + (b.green - a.green) * clamped,
        blue = a.blue + (b.blue - a.blue) * clamped,
        alpha = a.alpha + (b.alpha - a.alpha) * clamped,
    )
}

/**
 * Distinct high-contrast vintage parchment-pastel terrain fills for each of the 6 continents.
 * Designed so Europe (cool cerulean-slate), Asia (vibrant sage-emerald), Africa (warm ochre-sandstone),
 * North America (golden amber), South America (coral-terracotta), and Australia (soft amethyst)
 * separate instantaneously at a glance in both Light and Dark themes.
 */
private fun riskContinentLandFill(continent: RiskContinent, isDark: Boolean): Color = when (continent) {
    RiskContinent.NORTH_AMERICA -> if (isDark) RiskPalette.Amber_FF6B5524 else RiskPalette.Gold_FFE7C574
    RiskContinent.SOUTH_AMERICA -> if (isDark) RiskPalette.Mahogany_FF6D3829 else RiskPalette.Crimson_FFE39C81
    RiskContinent.EUROPE -> if (isDark) RiskPalette.Cobalt_FF284D72 else RiskPalette.Cobalt_FF93BCE0
    RiskContinent.AFRICA -> if (isDark) RiskPalette.Amber_FF644324 else RiskPalette.Amber_FFD9AE73
    RiskContinent.ASIA -> if (isDark) RiskPalette.Jade_FF245742 else RiskPalette.Emerald_FF8CC9A2
    RiskContinent.AUSTRALIA -> if (isDark) RiskPalette.Plum_FF56325C else RiskPalette.Plum_FFCDA0CC
}

private fun riskContinentFrontierAccent(continent: RiskContinent, isDark: Boolean): Color = when (continent) {
    RiskContinent.NORTH_AMERICA -> if (isDark) RiskPalette.Amber_FFE2B04B else RiskPalette.Amber_FFB57C14
    RiskContinent.SOUTH_AMERICA -> if (isDark) RiskPalette.Crimson_FFE57C58 else RiskPalette.Crimson_FFB84222
    RiskContinent.EUROPE -> if (isDark) RiskPalette.Cobalt_FF6BB0F0 else RiskPalette.Cobalt_FF225C9C
    RiskContinent.AFRICA -> if (isDark) RiskPalette.Amber_FFD9984A else RiskPalette.Amber_FF8D521B
    RiskContinent.ASIA -> if (isDark) RiskPalette.Emerald_FF54C796 else RiskPalette.Emerald_FF1A7A53
    RiskContinent.AUSTRALIA -> if (isDark) RiskPalette.Plum_FFC87CE0 else RiskPalette.Plum_FF7D3478
}

private fun pointToSegmentDist(p: MapPoint, a: MapPoint, b: MapPoint): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lenSq = dx * dx + dy * dy
    if (lenSq <= 0.0001f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
    val projX = a.x + t * dx
    val projY = a.y + t * dy
    return hypot(p.x - projX, p.y - projY)
}

/**
 * Precomputed list of polygon edge segments that lie directly along land frontiers separating
 * two different continents (e.g., Europe–Asia along Ukraine/Ural/Afghanistan/Middle East,
 * Africa–Asia along Egypt/Middle East, and North–South America along Central America/Venezuela).
 */
private val RiskInterContinentalEdges: List<Pair<MapPoint, MapPoint>> by lazy {
    val seaLanePairs = RiskWorldAtlas.seaLanes.flatMap { lane ->
        listOf(lane.fromId to lane.toId, lane.toId to lane.fromId)
    }.toSet()

    val edges = mutableListOf<Pair<MapPoint, MapPoint>>()
    val seenPairs = mutableSetOf<String>()

    for (a in RiskWorldAtlas.territories) {
        for (nId in a.neighbors) {
            val b = RiskWorldAtlas.byId[nId] ?: continue
            if (a.continent == b.continent) continue
            if ((a.id to b.id) in seaLanePairs) continue
            val pairKey = if (a.id < b.id) "${a.id}|${b.id}" else "${b.id}|${a.id}"
            if (!seenPairs.add(pairKey)) continue

            val polyA = a.polygon
            val polyB = b.polygon
            for (i in polyA.indices) {
                val p1 = polyA[i]
                val p2 = polyA[(i + 1) % polyA.size]
                val mid = MapPoint((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f)
                var minDistToB = Float.MAX_VALUE
                for (j in polyB.indices) {
                    val q1 = polyB[j]
                    val q2 = polyB[(j + 1) % polyB.size]
                    val d = pointToSegmentDist(mid, q1, q2)
                    if (d < minDistToB) minDistToB = d
                }
                if (minDistToB <= 11f) {
                    edges.add(p1 to p2)
                }
            }
        }
    }
    edges
}

private data class RiskSeaLaneRoute(
    val fromId: String,
    val toId: String,
    val start: MapPoint,
    val end: MapPoint,
    val control: MapPoint? = null,
    val isWrapAround: Boolean = false,
)

private fun closestPointOnSegment(p: MapPoint, a: MapPoint, b: MapPoint): Pair<Float, MapPoint> {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lenSq = dx * dx + dy * dy
    if (lenSq <= 0.0001f) return hypot(p.x - a.x, p.y - a.y) to a
    val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
    val proj = MapPoint(a.x + t * dx, a.y + t * dy)
    return hypot(p.x - proj.x, p.y - proj.y) to proj
}

private fun closestShorePoints(polyA: List<MapPoint>, polyB: List<MapPoint>): Pair<MapPoint, MapPoint> {
    var bestDist = Float.MAX_VALUE
    var bestA = polyA.first()
    var bestB = polyB.first()
    for (i in polyA.indices) {
        val a1 = polyA[i]
        val a2 = polyA[(i + 1) % polyA.size]
        for (step in 0..4) {
            val f = step / 4f
            val pt = MapPoint(a1.x + (a2.x - a1.x) * f, a1.y + (a2.y - a1.y) * f)
            for (j in polyB.indices) {
                val b1 = polyB[j]
                val b2 = polyB[(j + 1) % polyB.size]
                val (d, q) = closestPointOnSegment(pt, b1, b2)
                if (d < bestDist) {
                    bestDist = d
                    bestA = pt
                    bestB = q
                }
            }
        }
    }
    return bestA to bestB
}

/**
 * Precomputed shore-to-shore maritime bridge paths for all sea-lane & strait connections in
 * [RiskWorldAtlas.seaLanes], including open-water curves through Hudson Bay and the Sea of Okhotsk.
 */
private val RiskSeaLaneRoutes: List<RiskSeaLaneRoute> by lazy {
    RiskWorldAtlas.seaLanes.mapNotNull { lane ->
        val fromDef = RiskWorldAtlas.byId[lane.fromId] ?: return@mapNotNull null
        val toDef = RiskWorldAtlas.byId[lane.toId] ?: return@mapNotNull null
        val pair = setOf(lane.fromId, lane.toId)
        when {
            lane.isWrapAround -> RiskSeaLaneRoute(
                fromId = lane.fromId,
                toId = lane.toId,
                start = fromDef.center,
                end = toDef.center,
                isWrapAround = true,
            )
            pair == setOf("greenland", "ontario") -> RiskSeaLaneRoute(
                fromId = lane.fromId,
                toId = lane.toId,
                start = MapPoint(278f, 88f),
                end = MapPoint(238f, 136f),
                control = MapPoint(254f, 108f),
            )
            pair == setOf("kamchatka", "mongolia") -> RiskSeaLaneRoute(
                fromId = lane.fromId,
                toId = lane.toId,
                start = MapPoint(906f, 138f),
                end = MapPoint(884f, 194f),
                control = MapPoint(908f, 174f),
            )
            else -> {
                val (pFrom, pTo) = closestShorePoints(fromDef.polygon, toDef.polygon)
                RiskSeaLaneRoute(
                    fromId = lane.fromId,
                    toId = lane.toId,
                    start = pFrom,
                    end = pTo,
                )
            }
        }
    }
}

/**
 * Draws a crisp golden Home Capital Crown emblem above a territory's army medallion.
 * If the Capital has been captured by an enemy, adds a pulsing crimson alert halo.
 */
private fun DrawScope.drawRevisedCapitalCrownBadge(
    anchor: Offset,
    bgR: Float,
    factionColor: Color,
    isCaptured: Boolean,
) {
    val badgeScale = bgR / 9.5f
    val w = 16f * badgeScale
    val h = 11f * badgeScale

    // Dark backing plate for crisp legibility over any continent
    drawCircle(
        color = Color.Black.copy(alpha = 0.55f),
        radius = bgR + 1.2f,
        center = anchor + Offset(0f, 1.1f),
    )
    drawCircle(
        color = if (isCaptured) LacquerRed else MahoganyInk,
        radius = bgR,
        center = anchor,
    )
    drawCircle(
        color = if (isCaptured) RiskPalette.Crimson_FFFF8A80 else BurnishedGoldBright,
        radius = bgR,
        center = anchor,
        style = Stroke(width = (1.5f * badgeScale).coerceIn(1.1f, 2.0f)),
    )

    // 3-point royal crown silhouette
    val crown = Path().apply {
        moveTo(anchor.x - w * 0.44f, anchor.y + h * 0.34f)
        lineTo(anchor.x - w * 0.48f, anchor.y - h * 0.24f)
        lineTo(anchor.x - w * 0.20f, anchor.y + h * 0.04f)
        lineTo(anchor.x, anchor.y - h * 0.42f)
        lineTo(anchor.x + w * 0.20f, anchor.y + h * 0.04f)
        lineTo(anchor.x + w * 0.48f, anchor.y - h * 0.24f)
        lineTo(anchor.x + w * 0.44f, anchor.y + h * 0.34f)
        close()
    }
    drawPath(path = crown, color = BurnishedGoldBright)
    drawPath(
        path = crown,
        color = factionColor,
        style = Stroke(width = (0.9f * badgeScale).coerceAtLeast(0.65f), join = StrokeJoin.Round),
    )
}

/**
 * Draws an architectural 3-tower City Citadel emblem on the 12 Revised Edition Cities.
 */
private fun DrawScope.drawRevisedCityCitadelBadge(
    anchor: Offset,
    bgR: Float,
) {
    val badgeScale = bgR / 7.4f
    drawCircle(
        color = Color.Black.copy(alpha = 0.48f),
        radius = bgR + 1.0f,
        center = anchor + Offset(0f, 0.9f),
    )
    drawCircle(
        color = RiskPalette.Sepia_FF2B221C,
        radius = bgR,
        center = anchor,
    )
    drawCircle(
        color = BurnishedGold,
        radius = bgR,
        center = anchor,
        style = Stroke(width = 1.25f),
    )
    // 3 mini towers skyline
    val towerW = 2.5f * badgeScale
    val baseY = anchor.y + 3.2f * badgeScale
    drawRect(
        color = IvoryCardSurface,
        topLeft = Offset(anchor.x - towerW * 1.6f, baseY - 5.2f * badgeScale),
        size = Size(towerW, 5.2f * badgeScale),
    )
    drawRect(
        color = BurnishedGoldBright,
        topLeft = Offset(anchor.x - towerW * 0.5f, baseY - 7.4f * badgeScale),
        size = Size(towerW, 7.4f * badgeScale),
    )
    drawRect(
        color = IvoryCardSurface,
        topLeft = Offset(anchor.x + towerW * 0.6f, baseY - 4.6f * badgeScale),
        size = Size(towerW, 4.6f * badgeScale),
    )
}

/**
 * Draws a winged Airfield emblem (Gold/Crimson for Major Command Airfield; Cobalt/Sky for Minor Defense Airfield).
 */
private fun DrawScope.drawRevisedAirfieldBadge(
    anchor: Offset,
    bgR: Float,
    isMajor: Boolean,
) {
    val badgeScale = bgR / 7.8f
    val fillBg = if (isMajor) LacquerRed else RiskPalette.Cobalt_FF1A5276
    val rimColor = if (isMajor) BurnishedGoldBright else RiskPalette.Teal_FF81D4FA

    drawCircle(
        color = Color.Black.copy(alpha = 0.50f),
        radius = bgR + 1.1f,
        center = anchor + Offset(0f, 0.9f),
    )
    drawCircle(color = fillBg, radius = bgR, center = anchor)
    drawCircle(color = rimColor, radius = bgR, center = anchor, style = Stroke(width = 1.35f))

    // Sleek delta aircraft wings icon
    val wing = Path().apply {
        moveTo(anchor.x, anchor.y - 4.6f * badgeScale)
        lineTo(anchor.x + 4.8f * badgeScale, anchor.y + 2.2f * badgeScale)
        lineTo(anchor.x + 1.2f * badgeScale, anchor.y + 1.4f * badgeScale)
        lineTo(anchor.x + 1.2f * badgeScale, anchor.y + 4.2f * badgeScale)
        lineTo(anchor.x - 1.2f * badgeScale, anchor.y + 4.2f * badgeScale)
        lineTo(anchor.x - 1.2f * badgeScale, anchor.y + 1.4f * badgeScale)
        lineTo(anchor.x - 4.8f * badgeScale, anchor.y + 2.2f * badgeScale)
        close()
    }
    drawPath(path = wing, color = IvoryCardSurface)
}

/**
 * Compact anchored Map Options popover patterned after modern tactical strategy map layers menus
 * (Google Maps / Civilization / Risk: Global Domination).
 * Groups Auto-Zoom, Territory Flags, Rival Dice Rolls, and Reset Map View in one accessible card
 * with >= 48.dp touch targets and Material 3 Switches, keeping the map edge completely uncluttered.
 */
@Composable
private fun RiskMapOptionsPopover(
    strings: RiskStringBundle,
    isAutoZoomOn: Boolean,
    showOwnerFlagsLayer: Boolean,
    isRivalDiceOn: Boolean,
    isViewTransformed: Boolean,
    currentZoomPct: Int,
    onToggleAutoZoom: () -> Unit,
    onToggleFlags: () -> Unit,
    onToggleRivalDice: () -> Unit,
    onResetView: () -> Unit,
    onClose: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MahoganyInk.copy(alpha = 0.96f),
        border = BorderStroke(1.4.dp, BurnishedGoldBright),
        shadowElevation = 10.dp,
        modifier = Modifier
            .widthIn(min = 248.dp, max = 286.dp)
            .testTag("risk_map_options_popover"),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = strings.mapOptionsTitle,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        ),
                        color = IvoryCardSurface,
                        maxLines = 1,
                    )
                }
                Surface(
                    onClick = onClose,
                    shape = CircleShape,
                    color = IvoryCardSurface.copy(alpha = 0.10f),
                    modifier = Modifier.size(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.cancelBtn,
                            tint = IvoryCardSurface.copy(alpha = 0.85f),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = BurnishedGold.copy(alpha = 0.30f),
            )

            // 1. Auto-Zoom
            MapOptionToggleRow(
                icon = if (isAutoZoomOn) Icons.Default.CenterFocusStrong else Icons.Default.CenterFocusWeak,
                iconContentDescription = if (isAutoZoomOn) strings.autoZoomOnContentDesc else strings.autoZoomOffContentDesc,
                title = strings.autoZoomTitle,
                subtitle = strings.autoZoomSubtitle,
                checked = isAutoZoomOn,
                onToggle = onToggleAutoZoom,
                testTag = "risk_map_auto_zoom_toggle",
            )

            // 2. Territory Flags
            MapOptionToggleRow(
                icon = Icons.Default.Flag,
                iconContentDescription = strings.dataLayerFlagsLabel,
                title = strings.territoryFlagsTitle,
                subtitle = strings.territoryFlagsSubtitle,
                checked = showOwnerFlagsLayer,
                onToggle = onToggleFlags,
                testTag = "risk_map_data_layer_toggle",
            )

            // 3. Rival Dice Rolls
            MapOptionToggleRow(
                icon = Icons.Default.Casino,
                iconContentDescription = if (isRivalDiceOn) strings.rivalDiceOnDesc else strings.rivalDiceOffDesc,
                title = strings.rivalDiceTitle,
                subtitle = strings.rivalDiceSubtitle,
                checked = isRivalDiceOn,
                onToggle = onToggleRivalDice,
                testTag = "risk_hud_rival_dice_toggle",
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                thickness = 1.dp,
                color = BurnishedGold.copy(alpha = 0.30f),
            )

            // 4. Reset Map View Action Row
            Surface(
                onClick = onResetView,
                enabled = isViewTransformed,
                shape = RoundedCornerShape(10.dp),
                color = if (isViewTransformed) ImperialJade.copy(alpha = 0.85f) else IvoryCardSurface.copy(alpha = 0.06f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isViewTransformed) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.25f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("risk_map_reset_view_btn"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = strings.zoomResetLabel,
                            tint = if (isViewTransformed) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.45f),
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = strings.resetMapViewBtn,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isViewTransformed) IvoryCardSurface else IvoryCardSurface.copy(alpha = 0.50f),
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = if (isViewTransformed) "${strings.digits(currentZoomPct)}% → ${strings.digits(100)}%" else strings.mapAtFullViewLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (isViewTransformed) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.45f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun MapOptionToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconContentDescription: String,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onToggle)
            .padding(vertical = 1.dp, horizontal = 2.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = if (checked) ImperialJade.copy(alpha = 0.80f) else IvoryCardSurface.copy(alpha = 0.08f),
            border = BorderStroke(
                width = 1.dp,
                color = if (checked) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.25f),
            ),
            modifier = Modifier.size(32.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = iconContentDescription,
                    tint = if (checked) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.65f),
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                ),
                color = IvoryCardSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = IvoryCardSurface.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(4.dp))
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = IvoryCardSurface,
                checkedTrackColor = ImperialJade,
                checkedBorderColor = BurnishedGoldBright,
                uncheckedThumbColor = IvoryCardSurface.copy(alpha = 0.75f),
                uncheckedTrackColor = IvoryCardSurface.copy(alpha = 0.14f),
                uncheckedBorderColor = BurnishedGold.copy(alpha = 0.45f),
            ),
        )
    }
}
