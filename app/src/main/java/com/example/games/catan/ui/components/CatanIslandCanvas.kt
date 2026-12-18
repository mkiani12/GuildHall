package com.example.games.catan.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.games.catan.model.CatanDevCardType
import com.example.games.catan.model.CatanPhase
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.CatanPalette
import com.example.games.catan.engine.CatanBoardTopology
import com.example.games.catan.engine.CatanEngine
import com.example.games.catan.model.CatanBuildingKind
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.model.CatanHarbor
import com.example.games.catan.model.CatanHarborType
import com.example.games.catan.model.CatanHexTile
import com.example.games.catan.model.CatanResource
import com.example.games.catan.model.CatanTerrain
import com.example.games.catan.ui.CatanStrings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Heirloom Vintage Gilded Nautical Cartography canvas for the 19-hex Catan island.
 * Features multi-layered coastal shoals & wave arcs, 16-point gilded brass compass rose,
 * 3D-beveled biome-illustrated hexes, embossed parchment chits, wooden plank harbor piers
 * with resource crests, shaded 3D settlements/citadels/roads, and smooth zoom/pan controls.
 */
@Composable
fun CatanIslandCanvas(
    state: CatanGameState,
    legalVertices: Set<Int>,
    legalEdges: Set<Int>,
    legalRobberHexes: Set<Int>,
    onVertexTapped: (Int) -> Unit,
    onEdgeTapped: (Int) -> Unit,
    onHexTapped: (Int) -> Unit,
    viewingPlayerId: String? = null,
    onHarborTapped: (CatanHarbor) -> Unit = {},
    isPersian: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val pulseTransition = rememberInfiniteTransition(label = "catan_pulse")
    val highlightPulse by pulseTransition.animateFloat(
        initialValue = 0.62f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 880, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "highlight_pulse",
    )
    val shipBobPhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ship_bob_phase",
    )

    val robberSpec = CatanBoardTopology.hexSpecs[state.robberHexId.coerceIn(0, CatanBoardTopology.hexSpecs.lastIndex)]
    val animatedRobberWorld by animateOffsetAsState(
        targetValue = Offset(robberSpec.centerX, robberSpec.centerY),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 240f),
        label = "robber_pos",
    )

    // Animated crimson shockwave burst whenever the Robber moves or a 7 raid hits
    val raidShockwave = remember { Animatable(1f) }
    var lastRaidTriggerKey by remember { mutableStateOf(-1) }
    val raidTriggerKey = state.robberHexId * 1000 + (if (state.lastHarvest?.diceTotal == 7) state.lastHarvest.seq else 0)
    LaunchedEffect(raidTriggerKey) {
        if (lastRaidTriggerKey == -1) {
            lastRaidTriggerKey = raidTriggerKey
            return@LaunchedEffect
        }
        if (raidTriggerKey != lastRaidTriggerKey) {
            lastRaidTriggerKey = raidTriggerKey
            raidShockwave.snapTo(0f)
            raidShockwave.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            )
        }
    }

    // Animated gilded Knight Charge shockwave when a Knight dev card is played
    val knightShockwave = remember { Animatable(1f) }
    var lastKnightSeq by remember { mutableStateOf(-1) }
    val knightRevealSeq = if (state.lastDevCardReveal?.cardType == CatanDevCardType.KNIGHT && !state.lastDevCardReveal.isPurchase) {
        state.lastDevCardReveal.seq
    } else {
        -1
    }
    LaunchedEffect(knightRevealSeq) {
        if (knightRevealSeq <= 0) return@LaunchedEffect
        if (lastKnightSeq == -1) {
            lastKnightSeq = knightRevealSeq
            return@LaunchedEffect
        }
        if (knightRevealSeq != lastKnightSeq) {
            lastKnightSeq = knightRevealSeq
            knightShockwave.snapTo(0f)
            knightShockwave.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
            )
        }
    }

    val producedHexIds = remember(state.lastHarvest) {
        state.lastHarvest?.producingHexIds?.toSet().orEmpty()
    }

    val playerColorById = remember(state.players) {
        state.players.associate { it.id to it.colorIndex }
    }

    // World-to-screen transform helper derived purely from live canvas size
    fun computeBoardTransform(width: Float, height: Float): Triple<Float, Float, Float> {
        val worldW = (CatanBoardTopology.maxX - CatanBoardTopology.minX).coerceAtLeast(1f)
        val worldH = (CatanBoardTopology.maxY - CatanBoardTopology.minY).coerceAtLeast(1f)
        val baseScale = minOf((width * 0.92f) / worldW, (height * 0.86f) / worldH).coerceAtLeast(10f)
        val worldCenterX = (CatanBoardTopology.minX + CatanBoardTopology.maxX) / 2f
        val worldCenterY = (CatanBoardTopology.minY + CatanBoardTopology.maxY) / 2f
        val scale = baseScale * zoom
        // Slight upward bias leaves generous breathing room for the bottom Resource Hand Strip
        val originX = width / 2f - worldCenterX * scale + pan.x
        val originY = height * 0.475f - worldCenterY * scale + pan.y
        return Triple(scale, originX, originY)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("catan_island_canvas")
            .onSizeChanged { canvasSize = it },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, panDelta, zoomDelta, _ ->
                        val nextZoom = (zoom * zoomDelta).coerceIn(0.90f, 2.5f)
                        zoom = nextZoom
                        val maxOffsetX = size.width * 0.50f * (nextZoom - 0.85f).coerceAtLeast(0.15f)
                        val maxOffsetY = size.height * 0.50f * (nextZoom - 0.85f).coerceAtLeast(0.15f)
                        pan = Offset(
                            x = (pan.x + panDelta.x).coerceIn(-maxOffsetX, maxOffsetX),
                            y = (pan.y + panDelta.y).coerceIn(-maxOffsetY, maxOffsetY),
                        )
                    }
                }
                .pointerInput(legalVertices, legalEdges, legalRobberHexes, state.harbors, zoom, pan, canvasSize) {
                    detectTapGestures(
                        onDoubleTap = { tapPos ->
                            if (zoom > 1.15f) {
                                haptics.blockZoomOut()
                                zoom = 1f
                                pan = Offset.Zero
                            } else {
                                haptics.blockZoomIn()
                                val targetZoom = 1.65f
                                zoom = targetZoom
                                if (canvasSize.width > 0 && canvasSize.height > 0) {
                                    val dx = (canvasSize.width / 2f - tapPos.x) * (targetZoom - 1f)
                                    val dy = (canvasSize.height / 2f - tapPos.y) * (targetZoom - 1f)
                                    val maxOffsetX = canvasSize.width * 0.50f * (targetZoom - 0.85f)
                                    val maxOffsetY = canvasSize.height * 0.50f * (targetZoom - 0.85f)
                                    pan = Offset(
                                        x = dx.coerceIn(-maxOffsetX, maxOffsetX),
                                        y = dy.coerceIn(-maxOffsetY, maxOffsetY),
                                    )
                                }
                            }
                        },
                        onTap = { tapPos ->
                            if (canvasSize.width <= 0 || canvasSize.height <= 0) return@detectTapGestures
                            val (scale, originX, originY) = computeBoardTransform(
                                canvasSize.width.toFloat(),
                                canvasSize.height.toFloat(),
                            )
                            val worldX = (tapPos.x - originX) / scale
                            val worldY = (tapPos.y - originY) / scale

                            if (legalRobberHexes.isNotEmpty()) {
                                val hitHex = legalRobberHexes
                                    .map { hid ->
                                        val h = CatanBoardTopology.hexSpecs[hid]
                                        hid to hypot(worldX - h.centerX, worldY - h.centerY)
                                    }
                                    .filter { it.second <= 0.92f }
                                    .minByOrNull { it.second }
                                if (hitHex != null) {
                                    haptics.tilePlace()
                                    onHexTapped(hitHex.first)
                                    return@detectTapGestures
                                }
                            }

                            if (legalVertices.isNotEmpty()) {
                                val hitVertex = legalVertices
                                    .map { vid ->
                                        val v = CatanBoardTopology.vertexSpecs[vid]
                                        vid to hypot(worldX - v.x, worldY - v.y)
                                    }
                                    .filter { it.second <= 0.45f }
                                    .minByOrNull { it.second }
                                if (hitVertex != null) {
                                    haptics.tilePlace()
                                    onVertexTapped(hitVertex.first)
                                    return@detectTapGestures
                                }
                            }

                            if (legalEdges.isNotEmpty()) {
                                val hitEdge = legalEdges
                                    .map { eid ->
                                        val e = CatanBoardTopology.edgeSpecs[eid]
                                        eid to hypot(worldX - e.midX, worldY - e.midY)
                                    }
                                    .filter { it.second <= 0.43f }
                                    .minByOrNull { it.second }
                                if (hitEdge != null) {
                                    haptics.tilePlace()
                                    onEdgeTapped(hitEdge.first)
                                    return@detectTapGestures
                                }
                            }

                            // Direct tap on a coastal trade ship opens Maritime Harbor Trade
                            val hitHarbor = state.harbors
                                .map { harbor ->
                                    harbor to hypot(worldX - harbor.anchorX, worldY - harbor.anchorY)
                                }
                                .filter { it.second <= 0.56f }
                                .minByOrNull { it.second }
                            if (hitHarbor != null) {
                                haptics.cardTap()
                                onHarborTapped(hitHarbor.first)
                                return@detectTapGestures
                            }
                        },
                    )
                },
        ) {
            val (scale, originX, originY) = computeBoardTransform(size.width, size.height)
            fun toScreen(wx: Float, wy: Float) = Offset(originX + wx * scale, originY + wy * scale)

            // 1. Deep sapphire nautical ocean backdrop + cartography rings, sea waves & 16-pt compass rose
            drawNauticalOceanBackdrop(center = Offset(originX, originY), scale = scale)

            // 2. Layered coastal shoal & turquoise reef halo beneath the 19-hex archipelago
            state.hexes.forEach { hex ->
                val spec = CatanBoardTopology.hexSpecs[hex.hexId]
                val c = toScreen(spec.centerX, spec.centerY)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CatanPalette.OceanCoastalFoam.copy(alpha = 0.28f),
                            CatanPalette.OceanCurrentLine.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        center = c,
                        radius = scale * 1.56f,
                    ),
                    radius = scale * 1.56f,
                    center = c,
                )
            }

            // 3. Coastal Harbors (twin plank piers + animated gilded trade ships & ownership pennants)
            state.harbors.forEach { harbor ->
                val owners = CatanEngine.harborOwners(state, harbor)
                val readyForViewer = viewingPlayerId != null &&
                    CatanEngine.canTradeAtHarbor(state, viewingPlayerId, harbor)
                drawHarborTradeShip(
                    harbor = harbor,
                    ownerColorIndices = owners.map { it.colorIndex },
                    isReadyToTrade = readyForViewer,
                    bobPhase = shipBobPhase + harbor.harborId * 0.85f,
                    pulse = highlightPulse,
                    toScreen = ::toScreen,
                    scale = scale,
                )
            }

            // 4. Elevated drop-shadow base under the entire archipelago for physical tabletop depth
            state.hexes.forEach { hex ->
                val spec = CatanBoardTopology.hexSpecs[hex.hexId]
                val shadowPath = Path().apply {
                    spec.vertexIds.forEachIndexed { idx, vid ->
                        val v = CatanBoardTopology.vertexSpecs[vid]
                        val pt = toScreen(v.x, v.y)
                        val sx = pt.x + scale * 0.04f
                        val sy = pt.y + scale * 0.08f
                        if (idx == 0) moveTo(sx, sy) else lineTo(sx, sy)
                    }
                    close()
                }
                drawPath(shadowPath, color = CatanPalette.HexInnerShadow.copy(alpha = 0.42f))
            }

            // 5. All 19 Beveled Painted Terrain Hexes + Rich Biome Art + Harvest Halos + Number Chits
            state.hexes.forEach { hex ->
                val spec = CatanBoardTopology.hexSpecs[hex.hexId]
                val center = toScreen(spec.centerX, spec.centerY)
                val corners = spec.vertexIds.map { vid ->
                    val v = CatanBoardTopology.vertexSpecs[vid]
                    toScreen(v.x, v.y)
                }
                drawTerrainHex(
                    hex = hex,
                    center = center,
                    corners = corners,
                    scale = scale,
                    isRolledHighlight = hex.hexId in producedHexIds,
                    isLegalRobberTarget = hex.hexId in legalRobberHexes,
                    pulse = highlightPulse,
                )
            }

            // 6. Legal Road Edge Highlights (glowing golden build paths)
            legalEdges.forEach { eid ->
                val e = CatanBoardTopology.edgeSpecs[eid]
                val vA = CatanBoardTopology.vertexSpecs[e.vertexA]
                val vB = CatanBoardTopology.vertexSpecs[e.vertexB]
                val pA = toScreen(vA.x, vA.y)
                val pB = toScreen(vB.x, vB.y)
                drawLine(
                    color = CatanPalette.LegalBuildGlow.copy(alpha = 0.42f * highlightPulse),
                    start = pA,
                    end = pB,
                    strokeWidth = scale * 0.27f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = CatanPalette.LegalBuildGlow.copy(alpha = 0.95f),
                    start = pA,
                    end = pB,
                    strokeWidth = scale * 0.11f,
                    cap = StrokeCap.Round,
                )
            }

            // 7. Built Player Roads (cast shadow + dark casing + painted body + top bevel glint)
            state.roads.values.forEach { road ->
                val e = CatanBoardTopology.edgeSpecs[road.edgeId]
                val vA = CatanBoardTopology.vertexSpecs[e.vertexA]
                val vB = CatanBoardTopology.vertexSpecs[e.vertexB]
                val pA = toScreen(vA.x, vA.y)
                val pB = toScreen(vB.x, vB.y)
                val colorIdx = playerColorById[road.ownerId] ?: 0
                val pieceColor = CatanPalette.playerPieceColor(colorIdx)
                val borderColor = CatanPalette.playerPieceBorder(colorIdx)
                val shadowOffset = Offset(0f, scale * 0.04f)
                drawLine(
                    color = CatanPalette.HexInnerShadow.copy(alpha = 0.45f),
                    start = pA + shadowOffset,
                    end = pB + shadowOffset,
                    strokeWidth = scale * 0.22f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = borderColor,
                    start = pA,
                    end = pB,
                    strokeWidth = scale * 0.20f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = pieceColor,
                    start = pA,
                    end = pB,
                    strokeWidth = scale * 0.13f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = CatanPalette.HexTopSpecular.copy(alpha = 0.34f),
                    start = pA,
                    end = pB,
                    strokeWidth = scale * 0.04f,
                    cap = StrokeCap.Round,
                )
            }

            // 8. Legal Settlement / City Vertex Highlights (pulsing gilded beacons)
            legalVertices.forEach { vid ->
                val v = CatanBoardTopology.vertexSpecs[vid]
                val pos = toScreen(v.x, v.y)
                val isUpgrade = vid in state.buildings
                drawCircle(
                    color = CatanPalette.LegalBuildGlow.copy(alpha = 0.40f * highlightPulse),
                    radius = scale * (if (isUpgrade) 0.38f else 0.29f) * (0.90f + 0.14f * highlightPulse),
                    center = pos,
                )
                drawCircle(
                    color = CatanPalette.LegalBuildFill.copy(alpha = 0.88f),
                    radius = scale * 0.17f,
                    center = pos,
                )
                drawCircle(
                    color = CatanPalette.LegalBuildGlow,
                    radius = scale * 0.17f,
                    center = pos,
                    style = Stroke(width = scale * 0.05f),
                )
                // Inner brass jewel center
                drawCircle(
                    color = CatanPalette.LegalBuildGlow.copy(alpha = 0.9f),
                    radius = scale * 0.055f,
                    center = pos,
                )
            }

            // 9. Built Player Settlements & Cities (with 3D shading & golden citadel finials)
            state.buildings.values.forEach { building ->
                val v = CatanBoardTopology.vertexSpecs[building.vertexId]
                val pos = toScreen(v.x, v.y)
                val colorIdx = playerColorById[building.ownerId] ?: 0
                val fill = CatanPalette.playerPieceColor(colorIdx)
                val border = CatanPalette.playerPieceBorder(colorIdx)
                if (building.kind == CatanBuildingKind.CITY) {
                    drawCityPiece(pos, scale, fill, border)
                } else {
                    drawSettlementPiece(pos, scale, fill, border)
                }
            }

            // 10. Animated Robber Obsidian Figurine + Robber Raid & Knight Charge Shockwaves
            val robberPos = toScreen(animatedRobberWorld.x, animatedRobberWorld.y)
            val raidT = raidShockwave.value
            if (raidT in 0.01f..0.99f) {
                val fade = (1f - raidT).coerceIn(0f, 1f)
                drawCircle(
                    color = CatanPalette.RaidShockwaveCrimson.copy(alpha = 0.30f * fade),
                    radius = scale * (0.45f + raidT * 2.15f),
                    center = robberPos,
                )
                drawCircle(
                    color = CatanPalette.RaidShockwaveCrimson.copy(alpha = 0.88f * fade),
                    radius = scale * (0.55f + raidT * 2.60f),
                    center = robberPos,
                    style = Stroke(width = scale * (0.12f * fade).coerceAtLeast(1.5f)),
                )
                drawCircle(
                    color = CatanPalette.CompassGold.copy(alpha = 0.55f * fade),
                    radius = scale * (0.35f + raidT * 1.55f),
                    center = robberPos,
                    style = Stroke(width = scale * (0.07f * fade).coerceAtLeast(1f)),
                )
            }
            val knightT = knightShockwave.value
            if (knightT in 0.01f..0.99f) {
                val fade = (1f - knightT).coerceIn(0f, 1f)
                drawCircle(
                    color = CatanPalette.KnightLanceGold.copy(alpha = 0.34f * fade),
                    radius = scale * (0.50f + knightT * 2.80f),
                    center = robberPos,
                )
                drawCircle(
                    color = CatanPalette.KnightLanceGold.copy(alpha = 0.92f * fade),
                    radius = scale * (0.60f + knightT * 3.20f),
                    center = robberPos,
                    style = Stroke(width = scale * (0.14f * fade).coerceAtLeast(1.8f)),
                )
            }
            if (state.phase == CatanPhase.MOVE_ROBBER || state.phase == CatanPhase.DISCARD_SEVEN) {
                drawCircle(
                    color = CatanPalette.RaidShockwaveCrimson.copy(alpha = 0.22f * highlightPulse),
                    radius = scale * (0.88f + 0.14f * highlightPulse),
                    center = robberPos,
                    style = Stroke(width = scale * 0.08f),
                )
            }
            drawRobberFigurine(
                center = Offset(robberPos.x + scale * 0.34f, robberPos.y - scale * 0.24f),
                scale = scale,
                pulse = highlightPulse,
            )

            // 11. Subtle brass inner sea-chart border around viewport
            drawRect(
                color = CatanPalette.CompassGoldMuted.copy(alpha = 0.24f),
                topLeft = Offset(6.dp.toPx(), 6.dp.toPx()),
                size = Size(
                    (size.width - 12.dp.toPx()).coerceAtLeast(1f),
                    (size.height - 12.dp.toPx()).coerceAtLeast(1f),
                ),
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        // Floating Harvest Summary Toast (top-left of map) when resources were just harvested
        val harvest = state.lastHarvest
        val harvestSummary = remember(harvest, state.players, isPersian) {
            if (harvest == null || harvest.gainsByPlayer.isEmpty()) null
            else {
                harvest.gainsByPlayer.entries.take(2).joinToString(" · ") { (pid, map) ->
                    val name = state.playerById(pid)?.name?.take(8) ?: pid
                    val items = map.entries.joinToString(" ") { (res, qty) ->
                        "+$qty${catanResourceGlyph(res)}"
                    }
                    "$name $items"
                }
            }
        }
        AnimatedVisibility(
            visible = !harvestSummary.isNullOrBlank() && state.activeTrade == null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CatanPalette.RailSurface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, CatanPalette.CompassGold.copy(alpha = 0.65f)),
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = if (isPersian) "برداشت" else "Harvest",
                        color = CatanPalette.CompassGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        text = harvestSummary.orEmpty(),
                        color = CatanPalette.WarmIvory,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Tactile Nautical Zoom & Recenter Pill (top-end of map stage)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CatanPalette.RailSurface.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, CatanPalette.CompassGoldMuted.copy(alpha = 0.6f)),
            shadowElevation = 5.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        haptics.blockZoomIn()
                        zoom = (zoom + 0.28f).coerceAtMost(2.5f)
                    },
                    modifier = Modifier.testTag("catan_zoom_in_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = if (isPersian) "بزرگ‌نمایی" else "Zoom In",
                        tint = CatanPalette.CompassGold,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (zoom != 1f) {
                    Text(
                        text = "${String.format(Locale.US, "%.1f", zoom)}×",
                        color = CatanPalette.WarmIvory,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.testTag("catan_zoom_scale_label"),
                    )
                }
                IconButton(
                    onClick = {
                        haptics.blockZoomOut()
                        val next = (zoom - 0.28f).coerceAtLeast(0.90f)
                        zoom = next
                        if (next <= 1.02f) pan = Offset.Zero
                    },
                    modifier = Modifier.testTag("catan_zoom_out_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = if (isPersian) "کوچک‌نمایی" else "Zoom Out",
                        tint = CatanPalette.CompassGold,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (zoom != 1f || pan != Offset.Zero) {
                    IconButton(
                        onClick = {
                            haptics.blockZoomOut()
                            zoom = 1f
                            pan = Offset.Zero
                        },
                        modifier = Modifier.testTag("catan_recenter_map_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = if (isPersian) "مرکز نقشه" else "Recenter Island",
                            tint = CatanPalette.WarmIvory,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawNauticalOceanBackdrop(center: Offset, scale: Float) {
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                CatanPalette.OceanShallow,
                CatanPalette.OceanMid,
                CatanPalette.OceanDeep,
            ),
            center = center,
            radius = maxOf(size.width, size.height) * 0.74f,
        ),
    )

    // Subtle cartography rhumb lines & concentric navigation rings
    val ringColor = CatanPalette.CompassGold.copy(alpha = 0.12f)
    for (ring in listOf(3.8f, 5.0f, 6.2f, 7.6f)) {
        drawCircle(
            color = ringColor,
            radius = scale * ring,
            center = center,
            style = Stroke(width = 1.15f),
        )
    }
    for (deg in 0 until 360 step 22) {
        val rad = deg * PI / 180.0
        val inner = scale * 3.85f
        val outer = maxOf(size.width, size.height)
        drawLine(
            color = ringColor.copy(alpha = if (deg % 45 == 0) 0.14f else 0.07f),
            start = Offset(center.x + (cos(rad) * inner).toFloat(), center.y + (sin(rad) * inner).toFloat()),
            end = Offset(center.x + (cos(rad) * outer).toFloat(), center.y + (sin(rad) * outer).toFloat()),
            strokeWidth = 1f,
        )
    }

    // Hand-engraved nautical ocean wave chevrons in outer sea corners
    val waveSpots = listOf(
        Offset(size.width * 0.14f, size.height * 0.20f),
        Offset(size.width * 0.84f, size.height * 0.24f),
        Offset(size.width * 0.86f, size.height * 0.74f),
        Offset(size.width * 0.20f, size.height * 0.52f),
        Offset(size.width * 0.80f, size.height * 0.50f),
    )
    waveSpots.forEach { spot ->
        val w = scale * 0.42f
        val h = scale * 0.08f
        val wave = Path().apply {
            moveTo(spot.x - w, spot.y)
            quadraticTo(spot.x - w * 0.5f, spot.y - h, spot.x, spot.y)
            quadraticTo(spot.x + w * 0.5f, spot.y + h, spot.x + w, spot.y)
        }
        drawPath(
            path = wave,
            color = CatanPalette.OceanWaveGlint.copy(alpha = 0.22f),
            style = Stroke(width = 1.6f, cap = StrokeCap.Round),
        )
    }

    // Ornate Brass 16-Point Compass Rose in bottom-left sea corner
    val roseCenter = Offset(size.width * 0.085f, size.height * 0.80f)
    val roseR = minOf(size.width, size.height) * 0.082f
    drawCircle(
        color = CatanPalette.CompassGold.copy(alpha = 0.32f),
        radius = roseR,
        center = roseCenter,
        style = Stroke(width = 1.8f),
    )
    drawCircle(
        color = CatanPalette.CompassGold.copy(alpha = 0.20f),
        radius = roseR * 0.72f,
        center = roseCenter,
        style = Stroke(width = 1.0f),
    )
    for (i in 0 until 8) {
        val a = (i * 45.0) * PI / 180.0
        val tipLen = if (i % 2 == 0) roseR * 1.18f else roseR * 0.76f
        val sideA = a + PI / 8.0
        val sideB = a - PI / 8.0
        val sideR = roseR * 0.22f
        val star = Path().apply {
            moveTo(roseCenter.x, roseCenter.y)
            lineTo(roseCenter.x + (cos(sideA) * sideR).toFloat(), roseCenter.y + (sin(sideA) * sideR).toFloat())
            lineTo(roseCenter.x + (cos(a) * tipLen).toFloat(), roseCenter.y + (sin(a) * tipLen).toFloat())
            lineTo(roseCenter.x + (cos(sideB) * sideR).toFloat(), roseCenter.y + (sin(sideB) * sideR).toFloat())
            close()
        }
        drawPath(
            path = star,
            color = if (i % 2 == 0) CatanPalette.CompassGold.copy(alpha = 0.52f)
            else CatanPalette.CompassGoldMuted.copy(alpha = 0.34f),
        )
    }
    drawCircle(color = CatanPalette.CompassGold.copy(alpha = 0.72f), radius = roseR * 0.14f, center = roseCenter)
    drawIntoCanvas { canvas ->
        val p = Paint().apply {
            isAntiAlias = true
            color = CatanPalette.CompassGold.copy(alpha = 0.58f).toArgb()
            textAlign = Paint.Align.CENTER
            textSize = (roseR * 0.34f).coerceAtLeast(10f)
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.nativeCanvas.drawText("N", roseCenter.x, roseCenter.y - roseR * 1.28f, p)
    }

    // Soft outer vignette for focused museum-parlor lighting
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, CatanPalette.HexInnerShadow.copy(alpha = 0.42f)),
            center = Offset(size.width / 2f, size.height / 2f),
            radius = maxOf(size.width, size.height) * 0.72f,
        ),
    )
}

private fun DrawScope.drawHarborTradeShip(
    harbor: CatanHarbor,
    ownerColorIndices: List<Int>,
    isReadyToTrade: Boolean,
    bobPhase: Float,
    pulse: Float,
    toScreen: (Float, Float) -> Offset,
    scale: Float,
) {
    val vA = CatanBoardTopology.vertexSpecs[harbor.vertexA]
    val vB = CatanBoardTopology.vertexSpecs[harbor.vertexB]
    val pA = toScreen(vA.x, vA.y)
    val pB = toScreen(vB.x, vB.y)
    val baseDock = toScreen(harbor.anchorX, harbor.anchorY)
    val bobY = sin(bobPhase) * scale * 0.026f
    val dock = Offset(baseDock.x, baseDock.y + bobY)

    val accentColor = when (harbor.type) {
        CatanHarborType.GENERIC_3_1 -> CatanPalette.CompassGold
        CatanHarborType.LUMBER_2_1 -> CatanPalette.ResLumber
        CatanHarborType.BRICK_2_1 -> CatanPalette.ResBrick
        CatanHarborType.WOOL_2_1 -> CatanPalette.ResWool
        CatanHarborType.GRAIN_2_1 -> CatanPalette.ResGrain
        CatanHarborType.ORE_2_1 -> CatanPalette.ResOre
    }
    val primaryOwnerColor = ownerColorIndices.firstOrNull()?.let { CatanPalette.playerPieceColor(it) }

    // 1. Twin timber jetties + cross planks + coastal mooring bollards at both harbor vertices
    val shadowOff = Offset(0f, scale * 0.032f)
    listOf(pA, pB).forEach { pierEnd ->
        drawLine(
            color = CatanPalette.HexInnerShadow.copy(alpha = 0.42f),
            start = baseDock + shadowOff,
            end = pierEnd + shadowOff,
            strokeWidth = scale * 0.105f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = CatanPalette.HarborDockWood,
            start = baseDock,
            end = pierEnd,
            strokeWidth = scale * 0.082f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = CatanPalette.SandCoastBorder.copy(alpha = 0.48f),
            start = baseDock,
            end = pierEnd,
            strokeWidth = scale * 0.022f,
            cap = StrokeCap.Round,
        )
        // Mooring bollard ring on the coastal dock vertex
        drawCircle(
            color = primaryOwnerColor ?: accentColor,
            radius = scale * 0.095f,
            center = pierEnd,
            style = Stroke(width = scale * 0.028f),
        )
    }

    // 2. Active trade readiness lantern aura (when viewer owns this port & can trade right now)
    if (isReadyToTrade) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CatanPalette.HarborActiveAura.copy(alpha = 0.48f * pulse),
                    accentColor.copy(alpha = 0.18f * pulse),
                    Color.Transparent,
                ),
                center = dock,
                radius = scale * 0.62f,
            ),
            radius = scale * 0.62f,
            center = dock,
        )
        drawCircle(
            color = CatanPalette.HarborActiveAura.copy(alpha = 0.85f * pulse),
            radius = scale * 0.47f,
            center = dock,
            style = Stroke(
                width = scale * 0.03f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(scale * 0.10f, scale * 0.07f)),
            ),
        )
    } else if (primaryOwnerColor != null) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryOwnerColor.copy(alpha = 0.28f), Color.Transparent),
                center = dock,
                radius = scale * 0.54f,
            ),
            radius = scale * 0.54f,
            center = dock,
        )
    }

    // 3. Subtle sea wake foam arcs beneath the trade ship keel
    val wakeY = dock.y + scale * 0.30f
    drawArc(
        color = CatanPalette.ShipWakeFoam.copy(alpha = 0.45f),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(dock.x - scale * 0.36f, wakeY - scale * 0.08f),
        size = Size(scale * 0.72f, scale * 0.16f),
        style = Stroke(width = scale * 0.028f, cap = StrokeCap.Round),
    )

    // 4. Timber Caravel Hull with raised stern, bowsprit & brass/player stripe
    val hullTopY = dock.y + scale * 0.13f
    val hullBottomY = dock.y + scale * 0.30f
    val hullHalfW = scale * 0.34f
    val hullPath = Path().apply {
        moveTo(dock.x - hullHalfW * 1.12f, hullTopY - scale * 0.05f) // Stern castle
        lineTo(dock.x - hullHalfW * 0.55f, hullTopY)
        lineTo(dock.x + hullHalfW * 0.72f, hullTopY)
        lineTo(dock.x + hullHalfW * 1.24f, hullTopY - scale * 0.07f) // Curved bowsprit prow
        quadraticTo(dock.x + hullHalfW * 0.88f, hullBottomY, dock.x + hullHalfW * 0.52f, hullBottomY)
        lineTo(dock.x - hullHalfW * 0.58f, hullBottomY)
        quadraticTo(dock.x - hullHalfW * 0.96f, hullBottomY, dock.x - hullHalfW * 1.12f, hullTopY - scale * 0.05f)
        close()
    }
    // Cast hull water shadow
    drawPath(
        path = hullPath,
        color = CatanPalette.HexInnerShadow.copy(alpha = 0.48f),
    )
    drawPath(
        path = hullPath,
        brush = Brush.verticalGradient(
            colors = listOf(CatanPalette.HarborDockWood, CatanPalette.ShipHullDark),
            startY = hullTopY - scale * 0.06f,
            endY = hullBottomY,
        ),
    )
    drawPath(
        path = hullPath,
        color = CatanPalette.BrassFrameOuter,
        style = Stroke(width = scale * 0.025f, join = StrokeJoin.Round),
    )
    // Hull trim stripe (uses owning player color if claimed, else burnished brass)
    drawLine(
        color = primaryOwnerColor ?: CatanPalette.ShipHullTrim,
        start = Offset(dock.x - hullHalfW * 0.82f, (hullTopY + hullBottomY) * 0.48f),
        end = Offset(dock.x + hullHalfW * 0.84f, (hullTopY + hullBottomY) * 0.48f),
        strokeWidth = scale * 0.045f,
        cap = StrokeCap.Round,
    )

    // 5. Timber Mast & Yardarm
    val mastTopY = dock.y - scale * 0.42f
    drawLine(
        color = CatanPalette.WoodTrunk,
        start = Offset(dock.x, hullTopY + scale * 0.02f),
        end = Offset(dock.x, mastTopY),
        strokeWidth = scale * 0.045f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = CatanPalette.HarborDockWood,
        start = Offset(dock.x - scale * 0.30f, dock.y - scale * 0.28f),
        end = Offset(dock.x + scale * 0.30f, dock.y - scale * 0.28f),
        strokeWidth = scale * 0.032f,
        cap = StrokeCap.Round,
    )

    // 6. Billowing Cream Sail painted with 2:1 / 3:1 ratio + specialty resource crest
    val sailTopY = dock.y - scale * 0.27f
    val sailBotY = hullTopY - scale * 0.03f
    val sailHalfW = scale * 0.30f
    val sailPath = Path().apply {
        moveTo(dock.x - sailHalfW, sailTopY)
        quadraticTo(dock.x, sailTopY - scale * 0.04f, dock.x + sailHalfW, sailTopY)
        quadraticTo(dock.x + sailHalfW * 1.24f, (sailTopY + sailBotY) * 0.5f, dock.x + sailHalfW * 0.96f, sailBotY)
        quadraticTo(dock.x, sailBotY - scale * 0.03f, dock.x - sailHalfW * 0.96f, sailBotY)
        quadraticTo(dock.x - sailHalfW * 0.72f, (sailTopY + sailBotY) * 0.5f, dock.x - sailHalfW, sailTopY)
        close()
    }
    drawPath(
        path = sailPath,
        brush = Brush.linearGradient(
            colors = listOf(CatanPalette.HarborSailIvory, CatanPalette.ShipSailShade),
            start = Offset(dock.x - sailHalfW, sailTopY),
            end = Offset(dock.x + sailHalfW, sailBotY),
        ),
    )
    // Colored top cargo stripe across the sail matching the harbor resource
    drawLine(
        color = accentColor,
        start = Offset(dock.x - sailHalfW * 0.88f, sailTopY + scale * 0.035f),
        end = Offset(dock.x + sailHalfW * 0.88f, sailTopY + scale * 0.035f),
        strokeWidth = scale * 0.055f,
        cap = StrokeCap.Round,
    )
    drawPath(
        path = sailPath,
        color = accentColor,
        style = Stroke(width = scale * 0.032f, join = StrokeJoin.Round),
    )

    // 7. Flowing Masthead Pennant Flag (shows controlling settler color or gilded neutral pennant)
    val pennantColor = primaryOwnerColor ?: accentColor
    val pennantPath = Path().apply {
        moveTo(dock.x, mastTopY)
        lineTo(dock.x + scale * 0.24f, mastTopY + scale * 0.055f)
        lineTo(dock.x, mastTopY + scale * 0.115f)
        close()
    }
    drawPath(path = pennantPath, color = pennantColor)
    drawPath(
        path = pennantPath,
        color = CatanPalette.BrassFrameOuter.copy(alpha = 0.75f),
        style = Stroke(width = scale * 0.018f, join = StrokeJoin.Round),
    )
    // Secondary pennant if a second rival also shares the other pier vertex
    if (ownerColorIndices.size >= 2) {
        val secondColor = CatanPalette.playerPieceColor(ownerColorIndices[1])
        val secondPennant = Path().apply {
            moveTo(dock.x, mastTopY + scale * 0.02f)
            lineTo(dock.x - scale * 0.20f, mastTopY + scale * 0.065f)
            lineTo(dock.x, mastTopY + scale * 0.11f)
            close()
        }
        drawPath(path = secondPennant, color = secondColor)
    }

    // 8. Ratio & Resource Glyph stamped onto the billowing sail
    val ratioText = if (harbor.type == CatanHarborType.GENERIC_3_1) "3:1" else "2:1"
    val glyph = when (harbor.type) {
        CatanHarborType.GENERIC_3_1 -> "⚓"
        CatanHarborType.LUMBER_2_1 -> "🌲"
        CatanHarborType.BRICK_2_1 -> "🧱"
        CatanHarborType.WOOL_2_1 -> "🐑"
        CatanHarborType.GRAIN_2_1 -> "🌾"
        CatanHarborType.ORE_2_1 -> "⛰"
    }
    val sailCenterY = (sailTopY + sailBotY) * 0.54f
    drawIntoCanvas { canvas ->
        val pRatio = Paint().apply {
            isAntiAlias = true
            color = CatanPalette.ChitInk.toArgb()
            textAlign = Paint.Align.CENTER
            textSize = scale * 0.19f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val pGlyph = Paint().apply {
            isAntiAlias = true
            color = accentColor.toArgb()
            textAlign = Paint.Align.CENTER
            textSize = scale * 0.155f
        }
        canvas.nativeCanvas.drawText(ratioText, dock.x + scale * 0.02f, sailCenterY - scale * 0.01f, pRatio)
        canvas.nativeCanvas.drawText(glyph, dock.x + scale * 0.02f, sailCenterY + scale * 0.155f, pGlyph)
    }
}

private fun DrawScope.drawTerrainHex(
    hex: CatanHexTile,
    center: Offset,
    corners: List<Offset>,
    scale: Float,
    isRolledHighlight: Boolean,
    isLegalRobberTarget: Boolean,
    pulse: Float,
) {
    val hexPath = Path().apply {
        corners.forEachIndexed { idx, pt ->
            if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
        }
        close()
    }

    val (fill, highlight, detail) = when (hex.terrain) {
        CatanTerrain.FOREST -> Triple(CatanPalette.ForestFill, CatanPalette.ForestHighlight, CatanPalette.ForestCanopy)
        CatanTerrain.HILLS -> Triple(CatanPalette.HillsFill, CatanPalette.HillsHighlight, CatanPalette.HillsDetail)
        CatanTerrain.PASTURE -> Triple(CatanPalette.PastureFill, CatanPalette.PastureHighlight, CatanPalette.PastureDetail)
        CatanTerrain.FIELDS -> Triple(CatanPalette.FieldsFill, CatanPalette.FieldsHighlight, CatanPalette.FieldsDetail)
        CatanTerrain.MOUNTAINS -> Triple(CatanPalette.MountainsFill, CatanPalette.MountainsHighlight, CatanPalette.MountainsSnow)
        CatanTerrain.DESERT -> Triple(CatanPalette.DesertFill, CatanPalette.DesertHighlight, CatanPalette.DesertDetail)
    }

    // 1. Painted sunlit radial terrain pigment
    drawPath(
        path = hexPath,
        brush = Brush.radialGradient(
            colors = listOf(highlight, fill),
            center = Offset(center.x - scale * 0.22f, center.y - scale * 0.26f),
            radius = scale * 1.18f,
        ),
    )

    // 2. Hand-crafted multi-layer biome artwork inside each hex
    drawBiomeIllustration(hex.terrain, center, scale, detail)

    // 3. Subtle 3D tabletop bevel (top specular + bottom shadow)
    if (corners.size == 6) {
        drawLine(
            color = CatanPalette.HexTopSpecular.copy(alpha = 0.22f),
            start = corners[4],
            end = corners[5],
            strokeWidth = scale * 0.032f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = CatanPalette.HexInnerShadow.copy(alpha = 0.22f),
            start = corners[1],
            end = corners[2],
            strokeWidth = scale * 0.032f,
            cap = StrokeCap.Round,
        )
    }

    // 4. Warm parchment/gilded hex seam frame
    drawPath(
        path = hexPath,
        color = CatanPalette.SandCoastBorder.copy(alpha = 0.88f),
        style = Stroke(width = scale * 0.052f, join = StrokeJoin.Round),
    )

    // 5. Rolled harvest golden glow halo
    if (isRolledHighlight) {
        drawPath(
            path = hexPath,
            color = CatanPalette.RolledHexHalo.copy(alpha = 0.30f * pulse),
        )
        drawPath(
            path = hexPath,
            color = CatanPalette.RolledHexHalo.copy(alpha = 0.92f),
            style = Stroke(width = scale * 0.075f, join = StrokeJoin.Round),
        )
    }

    // 6. Legal Robber target crimson beacon
    if (isLegalRobberTarget) {
        drawPath(
            path = hexPath,
            color = CatanPalette.RobberGlow.copy(alpha = 0.24f * pulse),
        )
        drawPath(
            path = hexPath,
            color = CatanPalette.RobberGlow.copy(alpha = 0.90f),
            style = Stroke(width = scale * 0.065f, join = StrokeJoin.Round),
        )
    }

    // 7. Embossed Parchment Number Chit (non-desert)
    val token = hex.numberToken
    if (token != null) {
        val chitR = scale * 0.35f
        val isHot = token == 6 || token == 8
        // Coin drop shadow
        drawCircle(
            color = CatanPalette.HexInnerShadow.copy(alpha = 0.52f),
            radius = chitR * 1.11f,
            center = Offset(center.x, center.y + scale * 0.04f),
        )
        // Parchment face with subtle warm gradient
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(CatanPalette.HarborSailIvory, CatanPalette.ChitParchment),
                center = Offset(center.x - chitR * 0.2f, center.y - chitR * 0.2f),
                radius = chitR * 1.25f,
            ),
            radius = chitR,
            center = center,
        )
        drawCircle(
            color = if (isHot) CatanPalette.ChitHotRed.copy(alpha = 0.72f) else CatanPalette.ChitBorder,
            radius = chitR,
            center = center,
            style = Stroke(width = scale * 0.042f),
        )
        drawCircle(
            color = CatanPalette.CompassGold.copy(alpha = 0.38f),
            radius = chitR * 0.84f,
            center = center,
            style = Stroke(width = scale * 0.016f),
        )
        val inkColor = if (isHot) CatanPalette.ChitHotRed else CatanPalette.ChitInk
        drawIntoCanvas { canvas ->
            val paint = Paint().apply {
                isAntiAlias = true
                color = inkColor.toArgb()
                textAlign = Paint.Align.CENTER
                textSize = scale * (if (isHot) 0.35f else 0.31f)
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            canvas.nativeCanvas.drawText(token.toString(), center.x, center.y + scale * 0.07f, paint)
        }
        // Probability pips under number
        val pips = CatanBoardTopology.pipWeight(token)
        val pipR = scale * 0.029f
        val spacing = scale * 0.086f
        val startX = center.x - ((pips - 1) * spacing) / 2f
        val pipY = center.y + scale * 0.205f
        for (i in 0 until pips) {
            drawCircle(color = inkColor, radius = pipR, center = Offset(startX + i * spacing, pipY))
        }
    }
}

private fun DrawScope.drawBiomeIllustration(
    terrain: CatanTerrain,
    center: Offset,
    scale: Float,
    detail: Color,
) {
    when (terrain) {
        CatanTerrain.FOREST -> {
            val offsets = listOf(
                Offset(-0.42f, -0.26f),
                Offset(0.41f, -0.24f),
                Offset(-0.36f, 0.36f),
                Offset(0.38f, 0.34f),
                Offset(0.0f, -0.52f),
            )
            offsets.forEach { rel ->
                val cx = center.x + rel.x * scale
                val cy = center.y + rel.y * scale
                // Tiny wood trunk
                drawLine(
                    color = CatanPalette.WoodTrunk.copy(alpha = 0.72f),
                    start = Offset(cx, cy + scale * 0.05f),
                    end = Offset(cx, cy + scale * 0.16f),
                    strokeWidth = scale * 0.045f,
                    cap = StrokeCap.Round,
                )
                // Lower canopy tier
                val lower = Path().apply {
                    moveTo(cx, cy - scale * 0.12f)
                    lineTo(cx - scale * 0.15f, cy + scale * 0.11f)
                    lineTo(cx + scale * 0.15f, cy + scale * 0.11f)
                    close()
                }
                drawPath(lower, color = detail.copy(alpha = 0.75f))
                // Upper sunlit crown tier
                val upper = Path().apply {
                    moveTo(cx, cy - scale * 0.23f)
                    lineTo(cx - scale * 0.11f, cy - scale * 0.01f)
                    lineTo(cx + scale * 0.11f, cy - scale * 0.01f)
                    close()
                }
                drawPath(upper, color = CatanPalette.ForestHighlight.copy(alpha = 0.65f))
            }
        }
        CatanTerrain.MOUNTAINS -> {
            val peaks = listOf(Offset(-0.34f, -0.14f), Offset(0.35f, -0.10f), Offset(0.0f, -0.46f))
            peaks.forEach { rel ->
                val cx = center.x + rel.x * scale
                val cy = center.y + rel.y * scale
                val peak = Path().apply {
                    moveTo(cx, cy - scale * 0.26f)
                    lineTo(cx - scale * 0.24f, cy + scale * 0.18f)
                    lineTo(cx + scale * 0.24f, cy + scale * 0.18f)
                    close()
                }
                drawPath(peak, color = CatanPalette.BrassFrameOuter.copy(alpha = 0.40f))
                // Shaded right facet
                val shadowFacet = Path().apply {
                    moveTo(cx, cy - scale * 0.26f)
                    lineTo(cx + scale * 0.24f, cy + scale * 0.18f)
                    lineTo(cx + scale * 0.02f, cy + scale * 0.18f)
                    close()
                }
                drawPath(shadowFacet, color = CatanPalette.HexInnerShadow.copy(alpha = 0.22f))
                // Bright snowcap
                val snow = Path().apply {
                    moveTo(cx, cy - scale * 0.26f)
                    lineTo(cx - scale * 0.10f, cy - scale * 0.06f)
                    lineTo(cx, cy - scale * 0.10f)
                    lineTo(cx + scale * 0.10f, cy - scale * 0.06f)
                    close()
                }
                drawPath(snow, color = detail.copy(alpha = 0.85f))
            }
        }
        CatanTerrain.FIELDS -> {
            for (row in listOf(-0.50f, -0.37f, 0.40f, 0.52f)) {
                drawLine(
                    color = detail.copy(alpha = 0.45f),
                    start = Offset(center.x - scale * 0.46f, center.y + scale * row),
                    end = Offset(center.x + scale * 0.46f, center.y + scale * row),
                    strokeWidth = scale * 0.032f,
                    cap = StrokeCap.Round,
                )
            }
            // Golden wheat stalk accents on sides
            for (side in listOf(-0.46f, 0.46f)) {
                val sx = center.x + side * scale
                drawLine(
                    color = CatanPalette.HexTopSpecular.copy(alpha = 0.48f),
                    start = Offset(sx, center.y + scale * 0.14f),
                    end = Offset(sx + side * 0.08f * scale, center.y - scale * 0.16f),
                    strokeWidth = scale * 0.035f,
                    cap = StrokeCap.Round,
                )
            }
        }
        CatanTerrain.HILLS -> {
            val mounds = listOf(Offset(-0.36f, -0.32f), Offset(0.36f, 0.34f), Offset(0.34f, -0.34f), Offset(-0.34f, 0.36f))
            mounds.forEach { rel ->
                val p = Offset(center.x + rel.x * scale, center.y + rel.y * scale)
                drawCircle(color = detail.copy(alpha = 0.44f), radius = scale * 0.16f, center = p)
                drawCircle(
                    color = CatanPalette.HillsHighlight.copy(alpha = 0.42f),
                    radius = scale * 0.09f,
                    center = Offset(p.x - scale * 0.03f, p.y - scale * 0.03f),
                )
            }
        }
        CatanTerrain.PASTURE -> {
            val tufts = listOf(Offset(-0.42f, -0.26f), Offset(0.40f, -0.22f), Offset(-0.30f, 0.42f), Offset(0.34f, 0.38f))
            tufts.forEach { rel ->
                val p = Offset(center.x + rel.x * scale, center.y + rel.y * scale)
                drawCircle(color = CatanPalette.HarborSailIvory.copy(alpha = 0.85f), radius = scale * 0.072f, center = p)
                drawCircle(
                    color = CatanPalette.HarborSailIvory.copy(alpha = 0.78f),
                    radius = scale * 0.056f,
                    center = Offset(p.x + scale * 0.07f, p.y + scale * 0.02f),
                )
                drawCircle(
                    color = CatanPalette.ChitInk.copy(alpha = 0.65f),
                    radius = scale * 0.028f,
                    center = Offset(p.x - scale * 0.06f, p.y + scale * 0.01f),
                )
            }
        }
        CatanTerrain.DESERT -> {
            val dune1 = Path().apply {
                moveTo(center.x - scale * 0.58f, center.y + scale * 0.24f)
                quadraticTo(center.x - scale * 0.10f, center.y - scale * 0.20f, center.x + scale * 0.56f, center.y + scale * 0.20f)
            }
            val dune2 = Path().apply {
                moveTo(center.x - scale * 0.44f, center.y - scale * 0.24f)
                quadraticTo(center.x + scale * 0.05f, center.y - scale * 0.48f, center.x + scale * 0.46f, center.y - scale * 0.16f)
            }
            drawPath(dune1, color = detail.copy(alpha = 0.55f), style = Stroke(width = scale * 0.055f, cap = StrokeCap.Round))
            drawPath(dune2, color = detail.copy(alpha = 0.42f), style = Stroke(width = scale * 0.042f, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawSettlementPiece(
    pos: Offset,
    scale: Float,
    fill: Color,
    border: Color,
) {
    val w = scale * 0.21f
    val h = scale * 0.19f
    val house = Path().apply {
        moveTo(pos.x, pos.y - h * 1.18f)
        lineTo(pos.x + w, pos.y - h * 0.20f)
        lineTo(pos.x + w * 0.86f, pos.y + h)
        lineTo(pos.x - w * 0.86f, pos.y + h)
        lineTo(pos.x - w, pos.y - h * 0.20f)
        close()
    }
    val roofHighlight = Path().apply {
        moveTo(pos.x, pos.y - h * 1.18f)
        lineTo(pos.x - w, pos.y - h * 0.20f)
        lineTo(pos.x, pos.y - h * 0.20f)
        close()
    }
    drawCircle(
        color = CatanPalette.HexInnerShadow.copy(alpha = 0.52f),
        radius = scale * 0.24f,
        center = Offset(pos.x, pos.y + scale * 0.05f),
    )
    drawPath(house, color = fill)
    drawPath(roofHighlight, color = CatanPalette.HexTopSpecular.copy(alpha = 0.24f))
    drawPath(house, color = border, style = Stroke(width = scale * 0.048f, join = StrokeJoin.Round))
}

private fun DrawScope.drawCityPiece(
    pos: Offset,
    scale: Float,
    fill: Color,
    border: Color,
) {
    val w = scale * 0.26f
    val h = scale * 0.23f
    val citadel = Path().apply {
        moveTo(pos.x - w * 0.95f, pos.y + h)
        lineTo(pos.x - w * 0.95f, pos.y - h * 0.95f)
        lineTo(pos.x - w * 0.20f, pos.y - h * 1.38f)
        lineTo(pos.x + w * 0.20f, pos.y - h * 0.95f)
        lineTo(pos.x + w * 0.20f, pos.y - h * 0.20f)
        lineTo(pos.x + w * 0.95f, pos.y - h * 0.20f)
        lineTo(pos.x + w * 0.95f, pos.y + h)
        close()
    }
    drawCircle(
        color = CatanPalette.CompassGold.copy(alpha = 0.45f),
        radius = scale * 0.31f,
        center = pos,
    )
    drawCircle(
        color = CatanPalette.HexInnerShadow.copy(alpha = 0.45f),
        radius = scale * 0.26f,
        center = Offset(pos.x, pos.y + scale * 0.06f),
    )
    drawPath(citadel, color = fill)
    drawPath(citadel, color = border, style = Stroke(width = scale * 0.052f, join = StrokeJoin.Round))
    // Golden spire finial
    drawCircle(
        color = CatanPalette.CompassGold,
        radius = scale * 0.062f,
        center = Offset(pos.x - w * 0.20f, pos.y - h * 1.38f),
    )
}

private fun DrawScope.drawRobberFigurine(center: Offset, scale: Float, pulse: Float) {
    drawCircle(
        color = CatanPalette.RobberGlow.copy(alpha = 0.28f * pulse),
        radius = scale * 0.33f,
        center = center,
    )
    drawCircle(
        color = CatanPalette.HexInnerShadow.copy(alpha = 0.55f),
        radius = scale * 0.20f,
        center = Offset(center.x, center.y + scale * 0.20f),
    )
    val cloak = Path().apply {
        moveTo(center.x, center.y - scale * 0.14f)
        lineTo(center.x + scale * 0.17f, center.y + scale * 0.23f)
        lineTo(center.x - scale * 0.17f, center.y + scale * 0.23f)
        close()
    }
    drawPath(cloak, color = CatanPalette.RobberBody)
    drawPath(cloak, color = CatanPalette.RobberRim, style = Stroke(width = scale * 0.032f, join = StrokeJoin.Round))
    drawCircle(
        color = CatanPalette.RobberBody,
        radius = scale * 0.115f,
        center = Offset(center.x, center.y - scale * 0.18f),
    )
    drawCircle(
        color = CatanPalette.RobberRim,
        radius = scale * 0.115f,
        center = Offset(center.x, center.y - scale * 0.18f),
        style = Stroke(width = scale * 0.032f),
    )
}

fun catanResourceGlyph(res: CatanResource): String = when (res) {
    CatanResource.LUMBER -> "🌲"
    CatanResource.BRICK -> "🧱"
    CatanResource.WOOL -> "🐑"
    CatanResource.GRAIN -> "🌾"
    CatanResource.ORE -> "⛰"
}
