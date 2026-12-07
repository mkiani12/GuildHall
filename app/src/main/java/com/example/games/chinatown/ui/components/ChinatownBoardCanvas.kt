package com.example.games.chinatown.ui.components

import com.example.core.theme.ChinatownPalette
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ZoomInMap
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlin.math.roundToInt
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BoardWoodFrame
import com.example.core.theme.BoardWoodHighlight
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ChathamPlazaStone
import com.example.core.theme.ColumbusParkFoliage
import com.example.core.theme.ColumbusParkGrass
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.SidewalkBevelShadow
import com.example.core.theme.SidewalkSandstone
import com.example.core.theme.StreetAsphalt
import com.example.core.theme.StreetCenterlineYellow
import com.example.core.theme.clanColor
import com.example.games.chinatown.engine.ChinatownBoardLayout
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState

/**
 * Physical Tabletop 85-Lot / 6-Block Chinatown City Board with:
 * - Mahogany wooden rail & printed Year 1–6 lantern calendar track
 * - Aged asphalt streets, dashed centerlines, crosswalks, Columbus Park & Chatham Square
 * - 6 organic irregular city blocks with raised sandstone curbs
 * - Click-a-block smooth spring animated camera zoom + floating "Back to Full Map" pill
 * - 3D wooden clan ownership discs, die-cut illustrated shop tiles, and gold-foil completion seals
 * - Full English & Persian (Baloo Bhaijaan 2 + Persian numerals) rendering
 */
@Composable
fun ChinatownBoardCanvas(
    gameState: GameState,
    viewingPlayerId: String?,
    focusedBlockId: Int?,
    selectedKeepLots: Set<Int>,
    selectedShopToBuild: String?,
    inspectedLotId: Int?,
    onFocusBlock: (Int?) -> Unit,
    onLotTapped: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val haptics = rememberBoardHaptics()
    val boardMapBitmap = ImageBitmap.imageResource(id = R.drawable.img_chinatown_board_map_1795888097495)

    val persianTypeface: Typeface? = remember(context) {
        try {
            ResourcesCompat.getFont(context, R.font.baloo_bhaijaan_2)
        } catch (_: Exception) {
            null
        }
    }

    // Gesture adjustments layered cleanly over target block camera
    var manualScaleDelta by remember { mutableFloatStateOf(1f) }
    var manualPanDelta by remember { mutableStateOf(Offset.Zero) }

    // Remember block bounding rectangles & lot rectangles in world space for hit-testing & camera math
    val lotRectsCache = remember { mutableMapOf<Int, Rect>() }
    val blockBoundsCache = remember { mutableMapOf<Int, Rect>() }
    var lastCanvasSize by remember { mutableStateOf(Size.Zero) }

    // Reset manual gesture adjustments whenever focused block switches
    LaunchedEffect(focusedBlockId) {
        manualScaleDelta = 1f
        manualPanDelta = Offset.Zero
    }

    // Compute spring-animated camera target based on focusedBlockId
    val targetCamera = remember(focusedBlockId, lastCanvasSize, blockBoundsCache.size) {
        val w = lastCanvasSize.width
        val h = lastCanvasSize.height
        val bounds = focusedBlockId?.let { blockBoundsCache[it] }
        if (bounds == null || w <= 1f || h <= 1f) {
            Triple(1f, 0f, 0f)
        } else {
            val padFactor = 1.24f
            val scaleX = w / (bounds.width * padFactor)
            val scaleY = h / (bounds.height * padFactor)
            val desiredScale = minOf(scaleX, scaleY).coerceIn(1.85f, 2.9f)
            val canvasCenterX = w / 2f
            val canvasCenterY = h / 2f
            val offsetX = (canvasCenterX - bounds.center.x) * desiredScale
            val offsetY = (canvasCenterY - bounds.center.y) * desiredScale + h * 0.04f
            Triple(desiredScale, offsetX, offsetY)
        }
    }

    val animScale by animateFloatAsState(
        targetValue = (targetCamera.first * manualScaleDelta).coerceIn(1f, 3.4f),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow * 1.45f),
        label = "boardCamScale",
    )
    val animOffsetX by animateFloatAsState(
        targetValue = targetCamera.second + manualPanDelta.x,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow * 1.45f),
        label = "boardCamX",
    )
    val animOffsetY by animateFloatAsState(
        targetValue = targetCamera.third + manualPanDelta.y,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow * 1.45f),
        label = "boardCamY",
    )

    val pulseTransition = rememberInfiniteTransition(label = "lotPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(720),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )
    val ambient = rememberBoardAmbientState()

    val chains = remember(gameState.boardLots) {
        ChinatownEngine.computeAllBusinessChains(gameState.boardLots)
    }
    val completedLotIds = remember(chains) {
        chains.filter { it.complete }.flatMap { it.lotIds }.toSet()
    }
    val playerColorMap = remember(gameState.players) {
        gameState.players.associate { it.id to clanColor(it.colorIndex) }
    }
    val viewingPlayer = remember(gameState.players, viewingPlayerId) {
        gameState.players.firstOrNull { it.id == viewingPlayerId }
    }
    val dealtLotSet = remember(viewingPlayer) {
        if (viewingPlayer != null && !viewingPlayer.lotSelectionDone) viewingPlayer.dealtLotIds.toSet()
        else emptySet()
    }
    val myPendingKeptSet = remember(viewingPlayer, gameState.phase) {
        if (gameState.phaseEnum() == GamePhase.DEAL_LOTS && viewingPlayer != null && viewingPlayer.lotSelectionDone) {
            viewingPlayer.pendingKeptLotIds.toSet()
        } else {
            emptySet()
        }
    }
    val stagedBuildLotIds = remember(gameState.stagedBuilds, viewingPlayerId, gameState.phase) {
        if (gameState.phaseEnum() == GamePhase.BUILD && viewingPlayerId != null && viewingPlayer?.doneBuilding == false) {
            gameState.buildingPlacementStateFor(viewingPlayerId).recentActions.map { it.lotId }.toSet()
        } else {
            emptySet()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(listOf(BoardWoodFrame, BoardWoodHighlight, BoardWoodFrame))
            )
            .border(2.dp, BurnishedGold.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
            .testTag("chinatown_board_canvas")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(focusedBlockId) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextManualScale = (manualScaleDelta * zoom).coerceIn(0.6f, 2.2f)
                        val effectiveScale = targetCamera.first * nextManualScale
                        if (focusedBlockId != null && effectiveScale < 1.25f) {
                            haptics.blockZoomOut()
                            onFocusBlock(null)
                        } else {
                            manualScaleDelta = nextManualScale
                            if (effectiveScale <= 1.05f) {
                                manualPanDelta = Offset.Zero
                            } else {
                                val maxPanX = size.width * 0.75f
                                val maxPanY = size.height * 0.75f
                                manualPanDelta = Offset(
                                    x = (manualPanDelta.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                    y = (manualPanDelta.y + pan.y).coerceIn(-maxPanY, maxPanY),
                                )
                            }
                        }
                    }
                }
                .pointerInput(focusedBlockId, gameState.revision, viewingPlayerId, selectedShopToBuild) {
                    detectTapGestures { tapPos ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val worldPos = Offset(
                            x = (tapPos.x - cx - animOffsetX) / animScale + cx,
                            y = (tapPos.y - cy - animOffsetY) / animScale + cy,
                        )
                        val tappedLot = lotRectsCache.entries.firstOrNull { (_, r) -> r.contains(worldPos) }?.key
                        val tappedBlockFromBounds = blockBoundsCache.entries.firstOrNull { (_, r) -> r.contains(worldPos) }?.key
                        val resolvedBlockId = tappedLot?.let { ChinatownBoardLayout.lotById[it]?.blockId } ?: tappedBlockFromBounds

                        if (focusedBlockId == null) {
                            // City Overview: clicking any block smoothly zooms into it!
                            if (resolvedBlockId != null) {
                                haptics.blockZoomIn()
                                onFocusBlock(resolvedBlockId)
                            }
                        } else {
                            // Already zoomed into a block
                            if (tappedLot != null) {
                                val lotBlock = ChinatownBoardLayout.lotById[tappedLot]?.blockId
                                if (lotBlock != null && lotBlock != focusedBlockId) {
                                    haptics.blockZoomIn()
                                    onFocusBlock(lotBlock)
                                } else {
                                    val lotState = gameState.lot(tappedLot)
                                    val isShopPlacement = gameState.phaseEnum() == GamePhase.BUILD &&
                                        selectedShopToBuild != null &&
                                        lotState.ownerId == viewingPlayerId &&
                                        lotState.businessType == null
                                    if (isShopPlacement) {
                                        haptics.tilePlace()
                                    } else {
                                        haptics.cardTap()
                                    }
                                    onLotTapped(tappedLot)
                                }
                            } else if (resolvedBlockId != null && resolvedBlockId != focusedBlockId) {
                                haptics.blockZoomIn()
                                onFocusBlock(resolvedBlockId)
                            }
                        }
                    }
                }
        ) {
            lastCanvasSize = size
            val canvasW = size.width
            val canvasH = size.height

            // Top mahogany rail reserves space for the printed physical Year 1–6 Lantern Track
            val frameInset = (minOf(canvasW, canvasH) * 0.022f).coerceIn(5f, 12f)
            val yearTrackH = (canvasH * 0.12f).coerceIn(30f, 50f)
            val mapTop = frameInset + yearTrackH + 4f
            val mapLeft = frameInset
            val mapW = canvasW - frameInset * 2f
            val mapH = canvasH - mapTop - frameInset

            // Generous perimeter framing lets the hand-painted Chinatown storefronts,
            // red street lanterns, yellow taxis, Columbus Park & Chatham Square shine all around!
            val rimPadX = mapW * 0.095f
            val rimPadY = mapH * 0.105f
            val avenueGap = minOf(mapW, mapH) * 0.064f

            // 12 columns split into 3 districts (2 vertical avenues: Mott St & Elizabeth St)
            // 8 rows split into 2 tiers (1 horizontal avenue: Bayard St)
            val usableW = mapW - rimPadX * 2f - avenueGap * 2f
            val usableH = mapH - rimPadY * 2f - avenueGap
            val cellSize = minOf(usableW / 12f, usableH / 8f)
            val totalGridW = cellSize * 12f + avenueGap * 2f
            val totalGridH = cellSize * 8f + avenueGap
            val originX = mapLeft + (mapW - totalGridW) / 2f
            val originY = mapTop + (mapH - totalGridH) / 2f

            fun cellLeft(col: Int): Float = originX + col * cellSize + when {
                col >= 8 -> avenueGap * 2f
                col >= 4 -> avenueGap
                else -> 0f
            }

            fun cellTop(row: Int): Float = originY + row * cellSize + if (row >= 4) avenueGap else 0f

            // Precompute exact world-space lot rects & block bounds
            lotRectsCache.clear()
            blockBoundsCache.clear()
            val tileInset = cellSize * 0.055f
            val tileW = cellSize - tileInset * 2f
            for (spec in ChinatownBoardLayout.lots) {
                val l = cellLeft(spec.gridCol) + tileInset
                val t = cellTop(spec.gridRow) + tileInset
                lotRectsCache[spec.lotId] = Rect(l, t, l + tileW, t + tileW)
            }
            for (block in ChinatownBoardLayout.blocks) {
                val bLeft = cellLeft(block.minCol) - cellSize * 0.14f
                val bTop = cellTop(block.minRow) - cellSize * 0.14f
                val bRight = cellLeft(block.maxCol) + cellSize + cellSize * 0.14f
                val bBottom = cellTop(block.maxRow) + cellSize + cellSize * 0.14f
                blockBoundsCache[block.blockId] = Rect(bLeft, bTop, bRight, bBottom)
            }

            val cx = canvasW / 2f
            val cy = canvasH / 2f

            drawContext.canvas.save()
            drawContext.canvas.translate(cx + animOffsetX, cy + animOffsetY)
            drawContext.canvas.scale(animScale, animScale)
            drawContext.canvas.translate(-cx, -cy)

            // 1. Hand-Painted Vintage 1960s NYC Chinatown Map Illustration Background
            val boardClipPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = mapLeft,
                        top = mapTop,
                        right = mapLeft + mapW,
                        bottom = mapTop + mapH,
                        cornerRadius = CornerRadius(12f, 12f),
                    )
                )
            }
            clipPath(boardClipPath) {
                drawImage(
                    image = boardMapBitmap,
                    dstOffset = IntOffset(mapLeft.roundToInt(), mapTop.roundToInt()),
                    dstSize = IntSize(mapW.roundToInt().coerceAtLeast(1), mapH.roundToInt().coerceAtLeast(1)),
                )
                // Soft warm antique varnish glaze to unify artwork with interactive streets
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ChinatownPalette.Alpha14Sepia_14FFF5DF,
                            ChinatownPalette.Alpha22Amber_22261810,
                        ),
                        center = Offset(mapLeft + mapW * 0.5f, mapTop + mapH * 0.5f),
                        radius = maxOf(mapW, mapH) * 0.72f,
                    ),
                    topLeft = Offset(mapLeft, mapTop),
                    size = Size(mapW, mapH),
                )

                // 2. Cohesive Interior Chinatown Street Asphalt Bed (leaves outer perimeter art 100% visible!)
                val innerRoadPad = cellSize * 0.28f
                val roadRect = Rect(
                    left = originX - innerRoadPad,
                    top = originY - innerRoadPad,
                    right = originX + totalGridW + innerRoadPad,
                    bottom = originY + totalGridH + innerRoadPad,
                )
                drawRoundRect(
                    color = ChinatownPalette.AlphaE0Navy_E04E5459,
                    topLeft = roadRect.topLeft,
                    size = roadRect.size,
                    cornerRadius = CornerRadius(cellSize * 0.30f, cellSize * 0.30f),
                )
                // Subtle warm weathered stone rim around the inner avenue ring
                drawRoundRect(
                    color = ChinatownPalette.Alpha88Sepia_88D9C5A3,
                    topLeft = roadRect.topLeft,
                    size = roadRect.size,
                    cornerRadius = CornerRadius(cellSize * 0.30f, cellSize * 0.30f),
                    style = Stroke(width = 2.2f),
                )

                // Road Centerlines (dashed vintage gold-yellow) & Intersection Crosswalks
                val mottCenterX = originX + 4f * cellSize + avenueGap * 0.5f
                val elizCenterX = originX + 8f * cellSize + avenueGap * 1.5f
                val bayardCenterY = originY + 4f * cellSize + avenueGap * 0.5f
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(cellSize * 0.24f, cellSize * 0.20f), 0f)

                drawLine(
                    color = StreetCenterlineYellow.copy(alpha = 0.65f),
                    start = Offset(mottCenterX, roadRect.top + 6f),
                    end = Offset(mottCenterX, roadRect.bottom - 6f),
                    strokeWidth = 2.2f,
                    pathEffect = dashEffect,
                )
                drawLine(
                    color = StreetCenterlineYellow.copy(alpha = 0.65f),
                    start = Offset(elizCenterX, roadRect.top + 6f),
                    end = Offset(elizCenterX, roadRect.bottom - 6f),
                    strokeWidth = 2.2f,
                    pathEffect = dashEffect,
                )
                drawLine(
                    color = StreetCenterlineYellow.copy(alpha = 0.65f),
                    start = Offset(roadRect.left + 6f, bayardCenterY),
                    end = Offset(roadRect.right - 6f, bayardCenterY),
                    strokeWidth = 2.2f,
                    pathEffect = dashEffect,
                )

                // Crisp 4-way Zebra Crosswalks at Mott/Bayard and Elizabeth/Bayard intersections
                val zebraColor = IvoryCardSurface.copy(alpha = 0.48f)
                listOf(mottCenterX, elizCenterX).forEach { ix ->
                    for (s in -2..2) {
                        val off = s * (avenueGap * 0.13f)
                        // West & East crosswalks
                        drawLine(zebraColor, Offset(ix - avenueGap * 0.46f, bayardCenterY + off), Offset(ix - avenueGap * 0.28f, bayardCenterY + off), 2.2f)
                        drawLine(zebraColor, Offset(ix + avenueGap * 0.28f, bayardCenterY + off), Offset(ix + avenueGap * 0.46f, bayardCenterY + off), 2.2f)
                        // North & South crosswalks
                        drawLine(zebraColor, Offset(ix + off, bayardCenterY - avenueGap * 0.46f), Offset(ix + off, bayardCenterY - avenueGap * 0.28f), 2.2f)
                        drawLine(zebraColor, Offset(ix + off, bayardCenterY + avenueGap * 0.28f), Offset(ix + off, bayardCenterY + avenueGap * 0.46f), 2.2f)
                    }
                }

                // Miniature painted 1960s NYC Yellow Checkered Taxis gently cruising Mott, Bayard & Elizabeth Sts
                drawCruisingMiniTaxi(
                    laneStart = Offset(mottCenterX + avenueGap * 0.21f, roadRect.top + cellSize * 0.35f),
                    laneEnd = Offset(mottCenterX + avenueGap * 0.21f, roadRect.bottom - cellSize * 0.35f),
                    length = cellSize * 0.42f,
                    width = avenueGap * 0.27f,
                    vertical = true,
                    slowProgress = ambient.slowProgress,
                    phaseOffset = 0.14f,
                    flickerProgress = ambient.flickerProgress,
                )
                drawCruisingMiniTaxi(
                    laneStart = Offset(roadRect.left + cellSize * 0.4f, bayardCenterY - avenueGap * 0.20f),
                    laneEnd = Offset(roadRect.right - cellSize * 0.4f, bayardCenterY - avenueGap * 0.20f),
                    length = cellSize * 0.44f,
                    width = avenueGap * 0.27f,
                    vertical = false,
                    slowProgress = ambient.slowProgress,
                    phaseOffset = 0.52f,
                    flickerProgress = ambient.flickerProgress,
                )
                drawCruisingMiniTaxi(
                    laneStart = Offset(elizCenterX - avenueGap * 0.21f, roadRect.bottom - cellSize * 0.35f),
                    laneEnd = Offset(elizCenterX - avenueGap * 0.21f, roadRect.top + cellSize * 0.35f),
                    length = cellSize * 0.42f,
                    width = avenueGap * 0.27f,
                    vertical = true,
                    slowProgress = ambient.slowProgress,
                    phaseOffset = 0.78f,
                    flickerProgress = ambient.flickerProgress,
                )

                // Subtle 1960s Manhattan cast-iron street vents emitting faint drifting steam plumes
                val steamRadius = (avenueGap * 0.36f).coerceIn(5.5f, 16f)
                drawAmbientSteamVent(
                    ventCenter = Offset(mottCenterX - avenueGap * 0.22f, originY + 1.55f * cellSize),
                    baseRadius = steamRadius,
                    slowProgress = ambient.slowProgress,
                    seedOffset = 0.08f,
                )
                drawAmbientSteamVent(
                    ventCenter = Offset(originX + 2.35f * cellSize, bayardCenterY + avenueGap * 0.22f),
                    baseRadius = steamRadius,
                    slowProgress = ambient.slowProgress,
                    seedOffset = 0.37f,
                )
                drawAmbientSteamVent(
                    ventCenter = Offset(elizCenterX + avenueGap * 0.22f, originY + 3.15f * cellSize),
                    baseRadius = steamRadius,
                    slowProgress = ambient.slowProgress,
                    seedOffset = 0.64f,
                )
                drawAmbientSteamVent(
                    ventCenter = Offset(mottCenterX + avenueGap * 0.20f, originY + 6.25f * cellSize + avenueGap),
                    baseRadius = steamRadius,
                    slowProgress = ambient.slowProgress,
                    seedOffset = 0.88f,
                )

                // 3. Hand-Crafted Landmarks aligned with the organic block cutouts
                // Columbus Park (NW corner cells (0,0)-(0,1))
                val parkRect = Rect(
                    left = cellLeft(0) - cellSize * 0.12f,
                    top = cellTop(0) - cellSize * 0.12f,
                    right = cellLeft(0) + cellSize * 0.96f,
                    bottom = cellTop(1) + cellSize * 0.96f,
                )
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.25f),
                    topLeft = Offset(parkRect.left + 2f, parkRect.top + 3f),
                    size = parkRect.size,
                    cornerRadius = CornerRadius(cellSize * 0.24f, cellSize * 0.24f),
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(ChinatownPalette.Emerald_FF83B178, ColumbusParkGrass, ChinatownPalette.Emerald_FF6B9762)
                    ),
                    topLeft = parkRect.topLeft,
                    size = parkRect.size,
                    cornerRadius = CornerRadius(cellSize * 0.24f, cellSize * 0.24f),
                )
                drawRoundRect(
                    color = ChinatownPalette.Sepia_FFE7D7BA,
                    topLeft = parkRect.topLeft,
                    size = parkRect.size,
                    cornerRadius = CornerRadius(cellSize * 0.24f, cellSize * 0.24f),
                    style = Stroke(width = cellSize * 0.06f),
                )
                // Winding cream garden path + layered lush tree canopies + tiny crimson pavilion
                val parkPath = Path().apply {
                    moveTo(parkRect.center.x, parkRect.top + cellSize * 0.08f)
                    quadraticTo(
                        parkRect.left + parkRect.width * 0.28f, parkRect.center.y,
                        parkRect.center.x + cellSize * 0.05f, parkRect.bottom - cellSize * 0.08f,
                    )
                }
                drawPath(parkPath, color = ChinatownPalette.Sepia_FFEBDDC3, style = Stroke(width = cellSize * 0.10f))
                val treeCenters = listOf(
                    Triple(parkRect.left + parkRect.width * 0.28f, parkRect.top + parkRect.height * 0.22f, cellSize * 0.22f),
                    Triple(parkRect.left + parkRect.width * 0.72f, parkRect.top + parkRect.height * 0.30f, cellSize * 0.18f),
                    Triple(parkRect.left + parkRect.width * 0.32f, parkRect.top + parkRect.height * 0.74f, cellSize * 0.20f),
                    Triple(parkRect.left + parkRect.width * 0.72f, parkRect.top + parkRect.height * 0.76f, cellSize * 0.17f),
                )
                treeCenters.forEach { (tx, ty, tr) ->
                    drawCircle(Color.Black.copy(alpha = 0.20f), tr, Offset(tx + 2f, ty + 2.5f))
                    drawCircle(ColumbusParkFoliage, tr, Offset(tx, ty))
                    drawCircle(ChinatownPalette.Emerald_FF7CB26F, tr * 0.62f, Offset(tx - tr * 0.18f, ty - tr * 0.18f))
                }
                // Mini park pagoda roof
                drawCircle(LacquerRed, cellSize * 0.13f, Offset(parkRect.center.x, parkRect.center.y))
                drawCircle(BurnishedGoldBright, cellSize * 0.05f, Offset(parkRect.center.x, parkRect.center.y))

                // Chatham Square Fountain Plaza (SE at cols 10..11, row 7)
                val plazaRect = Rect(
                    left = cellLeft(10) + cellSize * 0.04f,
                    top = cellTop(7) + cellSize * 0.04f,
                    right = cellLeft(11) + cellSize * 1.02f,
                    bottom = cellTop(7) + cellSize * 1.02f,
                )
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.25f),
                    topLeft = Offset(plazaRect.left + 2f, plazaRect.top + 3f),
                    size = plazaRect.size,
                    cornerRadius = CornerRadius(cellSize * 0.22f, cellSize * 0.22f),
                )
                drawRoundRect(
                    brush = Brush.linearGradient(listOf(ChinatownPalette.Sepia_FFE8DAC0, ChathamPlazaStone)),
                    topLeft = plazaRect.topLeft,
                    size = plazaRect.size,
                    cornerRadius = CornerRadius(cellSize * 0.22f, cellSize * 0.22f),
                )
                drawRoundRect(
                    color = BurnishedGold.copy(alpha = 0.75f),
                    topLeft = plazaRect.topLeft,
                    size = plazaRect.size,
                    cornerRadius = CornerRadius(cellSize * 0.22f, cellSize * 0.22f),
                    style = Stroke(width = 1.8f),
                )
                // Central turquoise fountain with subtle water ripples + twin crimson pagoda corners
                drawCircle(ChinatownPalette.Sepia_FFD5C4A1, cellSize * 0.34f, plazaRect.center)
                drawCircle(BurnishedGold, cellSize * 0.34f, plazaRect.center, style = Stroke(width = 1.6f))
                drawCircle(ChinatownPalette.Teal_FF4CA69E, cellSize * 0.23f, plazaRect.center)
                drawFountainRipples(
                    center = plazaRect.center,
                    basinRadius = cellSize * 0.23f,
                    slowProgress = ambient.slowProgress,
                )
                drawCircle(LacquerRed, cellSize * 0.11f, Offset(plazaRect.left + cellSize * 0.25f, plazaRect.top + cellSize * 0.25f))
                drawCircle(BurnishedGoldBright, cellSize * 0.04f, Offset(plazaRect.left + cellSize * 0.25f, plazaRect.top + cellSize * 0.25f))
                drawCircle(LacquerRed, cellSize * 0.11f, Offset(plazaRect.right - cellSize * 0.25f, plazaRect.bottom - cellSize * 0.25f))
                drawCircle(BurnishedGoldBright, cellSize * 0.04f, Offset(plazaRect.right - cellSize * 0.25f, plazaRect.bottom - cellSize * 0.25f))

                // 4. Raised Sunlit Sandstone Sidewalk Curbs under each of the 6 Organic City Blocks
                val curbPad = cellSize * 0.135f
                val curbCorner = CornerRadius(cellSize * 0.22f, cellSize * 0.22f)
                for (block in ChinatownBoardLayout.blocks) {
                    val isFocused = focusedBlockId == block.blockId
                    val memberSpecs = block.lotIds.mapNotNull { ChinatownBoardLayout.lotById[it] }

                    // Ambient sidewalk shadow onto asphalt
                    memberSpecs.forEach { spec ->
                        val l = cellLeft(spec.gridCol) - curbPad
                        val t = cellTop(spec.gridRow) - curbPad
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.34f),
                            topLeft = Offset(l + 3f, t + 4.5f),
                            size = Size(cellSize + curbPad * 2f, cellSize + curbPad * 2f),
                            cornerRadius = curbCorner,
                        )
                    }
                    // Warm beveled stone curb edge
                    memberSpecs.forEach { spec ->
                        val l = cellLeft(spec.gridCol) - curbPad
                        val t = cellTop(spec.gridRow) - curbPad
                        drawRoundRect(
                            color = if (isFocused) BurnishedGold.copy(alpha = 0.85f) else ChinatownPalette.Sepia_FFC3AE8C,
                            topLeft = Offset(l, t),
                            size = Size(cellSize + curbPad * 2f, cellSize + curbPad * 2f),
                            cornerRadius = curbCorner,
                        )
                    }
                    // Sunlit cream parchment sidewalk deck (unions smoothly across contiguous plots)
                    val innerPad = curbPad * 0.65f
                    memberSpecs.forEach { spec ->
                        val l = cellLeft(spec.gridCol) - innerPad
                        val t = cellTop(spec.gridRow) - innerPad
                        drawRoundRect(
                            color = if (isFocused) ChinatownPalette.Ivory_FFFFF7E5 else ChinatownPalette.Sepia_FFF2E6CE,
                            topLeft = Offset(l, t),
                            size = Size(cellSize + innerPad * 2f, cellSize + innerPad * 2f),
                            cornerRadius = CornerRadius(cellSize * 0.18f, cellSize * 0.18f),
                        )
                    }
                    // Golden focus glow frame when block is zoomed
                    if (isFocused) {
                        val bb = blockBoundsCache[block.blockId]
                        if (bb != null) {
                            drawRoundRect(
                                color = BurnishedGoldBright.copy(alpha = 0.80f),
                                topLeft = bb.topLeft,
                                size = bb.size,
                                cornerRadius = CornerRadius(cellSize * 0.26f, cellSize * 0.26f),
                                style = Stroke(width = cellSize * 0.06f),
                            )
                        }
                    }
                }

                // 5. Festive Flickering & Gently Swaying Red & Gold Chinatown Paper Lantern Strings
                val garlandLanternR = (avenueGap * 0.115f).coerceIn(2.8f, 6.8f)
                drawFlickeringLanternGarland(
                    start = Offset(mottCenterX - avenueGap * 0.56f, originY + 0.55f * cellSize),
                    end = Offset(mottCenterX + avenueGap * 0.56f, originY + 1.05f * cellSize),
                    lanternRadius = garlandLanternR,
                    slowProgress = ambient.slowProgress,
                    flickerProgress = ambient.flickerProgress,
                    seed = 0.7f,
                )
                drawFlickeringLanternGarland(
                    start = Offset(mottCenterX + avenueGap * 0.56f, originY + 2.65f * cellSize),
                    end = Offset(mottCenterX - avenueGap * 0.56f, originY + 3.25f * cellSize),
                    lanternRadius = garlandLanternR,
                    slowProgress = ambient.slowProgress,
                    flickerProgress = ambient.flickerProgress,
                    seed = 2.3f,
                )
                drawFlickeringLanternGarland(
                    start = Offset(elizCenterX - avenueGap * 0.56f, originY + 4.85f * cellSize + avenueGap),
                    end = Offset(elizCenterX + avenueGap * 0.56f, originY + 5.45f * cellSize + avenueGap),
                    lanternRadius = garlandLanternR,
                    slowProgress = ambient.slowProgress,
                    flickerProgress = ambient.flickerProgress,
                    seed = 4.1f,
                )
                drawFlickeringLanternGarland(
                    start = Offset(originX + 4.65f * cellSize + avenueGap, bayardCenterY - avenueGap * 0.54f),
                    end = Offset(originX + 5.35f * cellSize + avenueGap, bayardCenterY + avenueGap * 0.54f),
                    lanternRadius = garlandLanternR,
                    slowProgress = ambient.slowProgress,
                    flickerProgress = ambient.flickerProgress,
                    seed = 5.6f,
                )

                // Classic 1960s NYC Forest-Green & Gold Enameled Street Plaques (English / Persian)
                val streetPaint = Paint().apply {
                    color = android.graphics.Color.rgb(255, 249, 236)
                    textSize = (avenueGap * 0.36f).coerceIn(8f, 14.5f)
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                    isFakeBoldText = true
                    if (strings.isPersian && persianTypeface != null) typeface = persianTypeface
                }
                drawStreetPlaque(strings.streetCanal, Offset(originX + totalGridW * 0.5f, originY - innerRoadPad * 0.58f), streetPaint)
                drawStreetPlaque(strings.streetBayard, Offset(originX + 6f * cellSize + avenueGap, bayardCenterY), streetPaint)
                drawStreetPlaque(strings.streetPell, Offset(originX + 5.8f * cellSize + avenueGap, originY + totalGridH + innerRoadPad * 0.62f), streetPaint)
                drawStreetPlaque(strings.streetDoyers, Offset(originX + 9.4f * cellSize + avenueGap * 2f, originY + totalGridH + innerRoadPad * 0.62f), streetPaint)

                // Vertical avenue plaques (Mott St & Elizabeth St)
                drawContext.canvas.nativeCanvas.save()
                drawContext.canvas.nativeCanvas.rotate(-90f, mottCenterX, originY + 2.0f * cellSize)
                drawStreetPlaque(strings.streetMott, Offset(mottCenterX, originY + 2.0f * cellSize), streetPaint)
                drawContext.canvas.nativeCanvas.restore()

                drawContext.canvas.nativeCanvas.save()
                drawContext.canvas.nativeCanvas.rotate(-90f, elizCenterX, originY + 2.0f * cellSize)
                drawStreetPlaque(strings.streetElizabeth, Offset(elizCenterX, originY + 2.0f * cellSize), streetPaint)
                drawContext.canvas.nativeCanvas.restore()

                // 6. Render all 85 Individual Plots (Parchment Deed / Glossy 3D Wooden Disc / Die-Cut Shop Tile)
                val numPaint = Paint().apply {
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                    isFakeBoldText = true
                    if (strings.isPersian && persianTypeface != null) typeface = persianTypeface
                }
                val shopLabelPaint = Paint().apply {
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                    isFakeBoldText = true
                    if (strings.isPersian && persianTypeface != null) typeface = persianTypeface
                }
                val tileCorner = CornerRadius(cellSize * 0.14f, cellSize * 0.14f)

                for (spec in ChinatownBoardLayout.lots) {
                    val rect = lotRectsCache[spec.lotId] ?: continue
                    val lotState = gameState.lot(spec.lotId)
                    val ownerColor = lotState.ownerId?.let { playerColorMap[it] }
                    val bizType = BusinessType.fromNameSafe(lotState.businessType)
                    val isDealt = spec.lotId in dealtLotSet
                    val isSelectedKeep = spec.lotId in selectedKeepLots
                    val isMyPendingKept = spec.lotId in myPendingKeptSet
                    val isInspected = spec.lotId == inspectedLotId
                    val isCompleted = spec.lotId in completedLotIds
                    val isBuildableHighlight = gameState.phaseEnum() == GamePhase.BUILD &&
                        selectedShopToBuild != null &&
                        lotState.ownerId == viewingPlayerId &&
                        lotState.businessType == null

                    if (bizType != null) {
                        // --- DIE-CUT CARDBOARD SHOP TILE ---
                        val bizColor = Color(bizType.colorHex)
                        // Elevated 3D tile drop shadow
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.34f),
                            topLeft = Offset(rect.left + 1.8f, rect.top + 2.6f),
                            size = rect.size,
                            cornerRadius = tileCorner,
                        )
                        // Warm cream linen cardboard tile body
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(IvoryCardSurface, ChinatownPalette.Ivory_FFF6ECDA),
                                startY = rect.top,
                                endY = rect.bottom,
                            ),
                            topLeft = rect.topLeft,
                            size = rect.size,
                            cornerRadius = tileCorner,
                        )
                        // Colored storefront awning along top
                        val awningH = rect.height * 0.28f
                        drawRoundRect(
                            color = bizColor,
                            topLeft = rect.topLeft,
                            size = Size(rect.width, awningH),
                            cornerRadius = CornerRadius(cellSize * 0.12f, cellSize * 0.12f),
                        )
                        // Delicate gold hairline trim under awning
                        drawLine(
                            color = BurnishedGoldBright.copy(alpha = 0.8f),
                            start = Offset(rect.left + 2f, rect.top + awningH),
                            end = Offset(rect.right - 2f, rect.top + awningH),
                            strokeWidth = 1.2f,
                        )
                        // Owner clan pin on top-left corner of awning
                        if (ownerColor != null) {
                            drawCircle(
                                color = IvoryCardSurface,
                                radius = cellSize * 0.11f,
                                center = Offset(rect.left + cellSize * 0.135f, rect.top + cellSize * 0.135f),
                            )
                            drawCircle(
                                color = ownerColor,
                                radius = cellSize * 0.082f,
                                center = Offset(rect.left + cellSize * 0.135f, rect.top + cellSize * 0.135f),
                            )
                        }
                        // Bespoke vector business emblem centered in tile
                        drawBusinessEmblem(
                            businessType = bizType,
                            center = Offset(rect.center.x, rect.top + rect.height * 0.56f),
                            radius = rect.width * 0.24f,
                            color = bizColor,
                        )
                        // Short shop label along bottom
                        shopLabelPaint.color = android.graphics.Color.rgb(33, 23, 20)
                        shopLabelPaint.textSize = (cellSize * 0.19f).coerceIn(7f, 20f)
                        drawContext.canvas.nativeCanvas.drawText(
                            strings.businessShort(bizType),
                            rect.center.x,
                            rect.bottom - rect.height * 0.07f,
                            shopLabelPaint,
                        )
                        // Completed chain gold-foil rim + radiant corner seal
                        if (isCompleted) {
                            drawRoundRect(
                                color = BurnishedGoldBright,
                                topLeft = rect.topLeft,
                                size = rect.size,
                                cornerRadius = tileCorner,
                                style = Stroke(width = cellSize * 0.095f),
                            )
                            drawCircle(
                                color = BurnishedGoldBright,
                                radius = cellSize * 0.095f,
                                center = Offset(rect.right - cellSize * 0.12f, rect.top + cellSize * 0.12f),
                            )
                            drawCircle(
                                color = LacquerRed,
                                radius = cellSize * 0.045f,
                                center = Offset(rect.right - cellSize * 0.12f, rect.top + cellSize * 0.12f),
                            )
                        } else if (ownerColor != null) {
                            drawRoundRect(
                                color = ownerColor,
                                topLeft = rect.topLeft,
                                size = rect.size,
                                cornerRadius = tileCorner,
                                style = Stroke(width = cellSize * 0.055f),
                            )
                        }
                        // Unfinalized staged build indicator (dashed gold halo so players can tap to undo)
                        if (spec.lotId in stagedBuildLotIds) {
                            drawRoundRect(
                                color = BurnishedGoldBright.copy(alpha = 0.72f + 0.25f * pulseAlpha),
                                topLeft = Offset(rect.left - 1.5f, rect.top - 1.5f),
                                size = Size(rect.width + 3f, rect.height + 3f),
                                cornerRadius = tileCorner,
                                style = Stroke(
                                    width = (cellSize * 0.065f).coerceAtLeast(2.2f),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)),
                                ),
                            )
                        }
                    } else {
                        // --- VACANT PARCEL (PRINTED PARCHMENT PLOT OR 3D LACQUERED WOODEN CLAN DISC) ---
                        val basePlotColor = when {
                            isSelectedKeep -> BurnishedGoldBright.copy(alpha = 0.48f)
                            isDealt -> LacquerRed.copy(alpha = 0.22f * pulseAlpha)
                            isBuildableHighlight -> ImperialJade.copy(alpha = 0.24f * pulseAlpha)
                            else -> ChinatownPalette.Ivory_FFFAF3E3
                        }
                        drawRoundRect(
                            color = basePlotColor,
                            topLeft = rect.topLeft,
                            size = rect.size,
                            cornerRadius = tileCorner,
                        )
                        drawRoundRect(
                            color = ChinatownPalette.Sepia_FFA99375,
                            topLeft = rect.topLeft,
                            size = rect.size,
                            cornerRadius = tileCorner,
                            style = Stroke(width = cellSize * 0.032f),
                        )

                        val myPendingColor = if (isMyPendingKept) viewingPlayer?.id?.let { playerColorMap[it] } else null
                        if (ownerColor != null) {
                            // Glossy 3D-shaded Lacquered Wooden Ownership Marker Disc
                            val discRadius = rect.width * 0.39f
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.30f),
                                radius = discRadius,
                                center = Offset(rect.center.x + 1.4f, rect.center.y + 2.0f),
                            )
                            drawCircle(
                                color = ownerColor,
                                radius = discRadius,
                                center = rect.center,
                            )
                            // Top-left lacquer gloss highlight
                            drawCircle(
                                color = Color.White.copy(alpha = 0.22f),
                                radius = discRadius * 0.42f,
                                center = Offset(rect.center.x - discRadius * 0.24f, rect.center.y - discRadius * 0.24f),
                            )
                            // Embossed antique gold ring
                            drawCircle(
                                color = BurnishedGoldBright.copy(alpha = 0.72f),
                                radius = discRadius * 0.80f,
                                center = rect.center,
                                style = Stroke(width = cellSize * 0.032f),
                            )
                            numPaint.color = android.graphics.Color.rgb(255, 250, 240)
                        } else if (myPendingColor != null) {
                            // Viewing player's own finalized selection while others remain secret
                            val discRadius = rect.width * 0.39f
                            drawCircle(
                                color = myPendingColor.copy(alpha = 0.45f),
                                radius = discRadius,
                                center = rect.center,
                            )
                            drawCircle(
                                color = BurnishedGoldBright.copy(alpha = 0.85f),
                                radius = discRadius * 0.88f,
                                center = rect.center,
                                style = Stroke(
                                    width = (cellSize * 0.045f).coerceAtLeast(1.6f),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)),
                                ),
                            )
                            numPaint.color = android.graphics.Color.rgb(66, 40, 20)
                        } else {
                            numPaint.color = if (isSelectedKeep) {
                                android.graphics.Color.rgb(125, 17, 17)
                            } else {
                                android.graphics.Color.rgb(78, 59, 44)
                            }
                        }

                        numPaint.textSize = (cellSize * 0.30f).coerceIn(9f, 26f)
                        drawContext.canvas.nativeCanvas.drawText(
                            strings.digits(spec.lotId),
                            rect.center.x,
                            rect.center.y + numPaint.textSize * 0.36f,
                            numPaint,
                        )
                    }

                    // Active Highlight Ring (Inspected / Selected Keep / Dealt Candidate / Buildable Slot)
                    when {
                        isInspected -> drawRoundRect(
                            color = MahoganyInk,
                            topLeft = rect.topLeft,
                            size = rect.size,
                            cornerRadius = tileCorner,
                            style = Stroke(width = cellSize * 0.095f),
                        )
                        isSelectedKeep -> drawRoundRect(
                            color = LacquerRed,
                            topLeft = rect.topLeft,
                            size = rect.size,
                            cornerRadius = tileCorner,
                            style = Stroke(width = cellSize * 0.10f),
                        )
                        isDealt -> drawRoundRect(
                            color = BurnishedGoldBright.copy(alpha = pulseAlpha),
                            topLeft = rect.topLeft,
                            size = rect.size,
                            cornerRadius = tileCorner,
                            style = Stroke(width = cellSize * 0.085f),
                        )
                        isBuildableHighlight -> drawRoundRect(
                            color = ImperialJade.copy(alpha = pulseAlpha),
                            topLeft = rect.topLeft,
                            size = rect.size,
                            cornerRadius = tileCorner,
                            style = Stroke(width = cellSize * 0.09f),
                        )
                    }
                }

                // 7. Ornate Lacquer & Gold Block Medallion Pills in City Overview
                if (focusedBlockId == null && animScale < 1.35f) {
                    val badgePaint = Paint().apply {
                        color = android.graphics.Color.rgb(255, 248, 236)
                        textSize = (cellSize * 0.25f).coerceIn(8.5f, 15f)
                        textAlign = Paint.Align.CENTER
                        isAntiAlias = true
                        isFakeBoldText = true
                        if (strings.isPersian && persianTypeface != null) typeface = persianTypeface
                    }
                    for (block in ChinatownBoardLayout.blocks) {
                        val bb = blockBoundsCache[block.blockId] ?: continue
                        val label = "${strings.blockLetter(block.blockId)} · ${strings.blockName(block.blockId)}"
                        val textW = badgePaint.measureText(label) + cellSize * 0.40f
                        val pillH = cellSize * 0.46f
                        val pillLeft = bb.center.x - textW / 2f
                        val pillTop = bb.top - pillH * 0.48f
                        // Pill shadow
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.35f),
                            topLeft = Offset(pillLeft + 1.5f, pillTop + 2f),
                            size = Size(textW, pillH),
                            cornerRadius = CornerRadius(pillH * 0.46f, pillH * 0.46f),
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(ChinatownPalette.Mahogany_FF421A17, MahoganyInk),
                                startY = pillTop,
                                endY = pillTop + pillH,
                            ),
                            topLeft = Offset(pillLeft, pillTop),
                            size = Size(textW, pillH),
                            cornerRadius = CornerRadius(pillH * 0.46f, pillH * 0.46f),
                        )
                        drawRoundRect(
                            color = BurnishedGoldBright.copy(alpha = 0.9f),
                            topLeft = Offset(pillLeft, pillTop),
                            size = Size(textW, pillH),
                            cornerRadius = CornerRadius(pillH * 0.46f, pillH * 0.46f),
                            style = Stroke(width = 1.4f),
                        )
                        drawContext.canvas.nativeCanvas.drawText(
                            label,
                            bb.center.x,
                            pillTop + pillH * 0.70f,
                            badgePaint,
                        )
                    }
                }
            }

            // Antique Double Gold-Leaf Frame around the illustrated board surface
            drawRoundRect(
                color = BurnishedGold.copy(alpha = 0.85f),
                topLeft = Offset(mapLeft, mapTop),
                size = Size(mapW, mapH),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 2.4f),
            )

            drawContext.canvas.restore()

            // 8. FIXED TOP MAHOGANY BOARD RAIL: Ornate Lacquer & Gold Year 1–6 Lantern Track
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(ChinatownPalette.Mahogany_FF3E221A, BoardWoodFrame, ChinatownPalette.Mahogany_FF21120E),
                    startY = 0f,
                    endY = mapTop - 1f,
                ),
                topLeft = Offset(0f, 0f),
                size = Size(canvasW, mapTop - 1f),
            )
            // Recessed imperial crimson silk track banner
            val bannerPadX = canvasW * 0.06f
            val bannerPadY = (mapTop - 2f) * 0.14f
            val bannerH = (mapTop - 2f) - bannerPadY * 2f
            drawRoundRect(
                color = ChinatownPalette.Mahogany_FF5A1111,
                topLeft = Offset(bannerPadX, bannerPadY),
                size = Size(canvasW - bannerPadX * 2f, bannerH),
                cornerRadius = CornerRadius(bannerH * 0.5f, bannerH * 0.5f),
            )
            drawRoundRect(
                color = BurnishedGold.copy(alpha = 0.75f),
                topLeft = Offset(bannerPadX, bannerPadY),
                size = Size(canvasW - bannerPadX * 2f, bannerH),
                cornerRadius = CornerRadius(bannerH * 0.5f, bannerH * 0.5f),
                style = Stroke(width = 1.4f),
            )
            // Brass rail rivets
            drawCircle(BurnishedGoldBright, 3.2f, Offset(bannerPadX * 0.5f, (mapTop - 2f) * 0.5f))
            drawCircle(BurnishedGoldBright, 3.2f, Offset(canvasW - bannerPadX * 0.5f, (mapTop - 2f) * 0.5f))
            // Bottom gold trim line
            drawLine(
                color = BurnishedGold.copy(alpha = 0.85f),
                start = Offset(0f, mapTop - 1.5f),
                end = Offset(canvasW, mapTop - 1.5f),
                strokeWidth = 2.2f,
            )

            val trackStartX = canvasW * 0.13f
            val trackEndX = canvasW * 0.87f
            val trackY = (mapTop - 2f) * 0.51f
            drawLine(
                color = BurnishedGoldBright.copy(alpha = 0.55f),
                start = Offset(trackStartX, trackY),
                end = Offset(trackEndX, trackY),
                strokeWidth = 2.4f,
            )
            val yearPaint = Paint().apply {
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
                isFakeBoldText = true
                textSize = (yearTrackH * 0.34f).coerceIn(10f, 16f)
                if (strings.isPersian && persianTypeface != null) typeface = persianTypeface
            }
            for (yr in 1..6) {
                val frac = (yr - 1) / 5f
                val x = trackStartX + (trackEndX - trackStartX) * frac
                val isCurrent = yr == gameState.year
                val isPast = yr < gameState.year
                val r = if (isCurrent) yearTrackH * 0.35f else yearTrackH * 0.25f

                // Flickering golden paper-lantern glow halo on current year
                if (isCurrent) {
                    val yrFlicker = lanternFlickerFactor(ambient.flickerProgress, yr * 1.4f)
                    val haloRadius = r * (1.70f + 0.25f * yrFlicker)
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(BurnishedGoldBright.copy(alpha = 0.68f * yrFlicker), Color.Transparent),
                            center = Offset(x, trackY),
                            radius = haloRadius,
                        ),
                        radius = haloRadius,
                        center = Offset(x, trackY),
                    )
                }
                // Tiny top & bottom gold lantern caps
                val capW = r * 0.72f
                val capH = (r * 0.24f).coerceAtLeast(2.2f)
                drawRect(
                    color = BurnishedGoldBright,
                    topLeft = Offset(x - capW / 2f, trackY - r - capH * 0.55f),
                    size = Size(capW, capH),
                )
                drawRect(
                    color = BurnishedGoldBright,
                    topLeft = Offset(x - capW / 2f, trackY + r - capH * 0.45f),
                    size = Size(capW, capH),
                )
                // Lantern orb body
                drawCircle(
                    color = when {
                        isCurrent -> LacquerRed
                        isPast -> ImperialJade
                        else -> ChinatownPalette.Mahogany_FF3A1A16
                    },
                    radius = r,
                    center = Offset(x, trackY),
                )
                drawCircle(
                    color = if (isCurrent) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.75f),
                    radius = r,
                    center = Offset(x, trackY),
                    style = Stroke(width = if (isCurrent) 2.2f else 1.2f),
                )
                yearPaint.color = if (isCurrent || isPast) {
                    android.graphics.Color.rgb(255, 250, 240)
                } else {
                    android.graphics.Color.argb(200, 232, 212, 182)
                }
                drawContext.canvas.nativeCanvas.drawText(
                    strings.digits(yr),
                    x,
                    trackY + yearPaint.textSize * 0.36f,
                    yearPaint,
                )
            }
        }

        // Floating Overview Hint OR Active Block Zoom Bar (Back to Full Map pill)
        AnimatedVisibility(
            visible = focusedBlockId == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MahoganyInk.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.75f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ZoomInMap,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = strings.tapBlockToZoomHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = IvoryCardSurface,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = focusedBlockId != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 10.dp, top = 46.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = {
                        haptics.blockZoomOut()
                        onFocusBlock(null)
                    },
                    shape = RoundedCornerShape(22.dp),
                    color = LacquerRed,
                    border = BorderStroke(1.5.dp, BurnishedGoldBright),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("back_to_full_map_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ZoomOutMap,
                            contentDescription = strings.fullMapButton,
                            tint = IvoryCardSurface,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = strings.fullMapButton,
                            style = MaterialTheme.typography.labelLarge,
                            color = IvoryCardSurface,
                        )
                    }
                }

                focusedBlockId?.let { bId ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MahoganyInk.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, BurnishedGold),
                    ) {
                        Text(
                            text = "${strings.blockPrefix} ${strings.blockLetter(bId)} · ${strings.blockName(bId)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BurnishedGoldBright,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // Bottom-Start Compact Inspected Plot Card
        inspectedLotId?.let { lotId ->
            val spec = ChinatownBoardLayout.lotById[lotId]
            val lot = gameState.lot(lotId)
            val owner = lot.ownerId?.let { gameState.playerById(it) }
            val biz = BusinessType.fromNameSafe(lot.businessType)
            val clusterSize = if (biz != null) ChinatownEngine.connectedClusterForLot(gameState.boardLots, lotId).size else 0
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
                shape = RoundedCornerShape(12.dp),
                color = MahoganyInk.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                tonalElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (owner != null) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(clanColor(owner.colorIndex))
                        )
                    }
                    Column {
                        Text(
                            text = "${strings.plotNumber(lotId)} · ${spec?.let { strings.blockName(it.blockId) } ?: ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BurnishedGoldBright,
                        )
                        val detail = when {
                            owner == null -> strings.unclaimedPlot
                            biz == null -> "${strings.ownedVacantBy} ${owner.name}"
                            else -> "${owner.name} · ${strings.businessName(biz)} (${strings.digits(clusterSize)}/${strings.digits(biz.maxSize)}) · ${
                                strings.formatUsd(ChinatownEngine.payoutFor(biz, clusterSize))
                            }${strings.perYearSuffix}"
                        }
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryCardSurface,
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawStreetPlaque(
    label: String,
    center: Offset,
    textPaint: Paint,
) {
    val textW = textPaint.measureText(label)
    val padX = textPaint.textSize * 0.55f
    val padY = textPaint.textSize * 0.28f
    val boxW = textW + padX * 2f
    val boxH = textPaint.textSize + padY * 2f
    val topLeft = Offset(center.x - boxW / 2f, center.y - boxH / 2f)
    drawRoundRect(
        color = ChinatownPalette.AlphaE6Jade_E6144232,
        topLeft = topLeft,
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(boxH * 0.32f, boxH * 0.32f),
    )
    drawRoundRect(
        color = BurnishedGold.copy(alpha = 0.85f),
        topLeft = topLeft,
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(boxH * 0.32f, boxH * 0.32f),
        style = Stroke(width = 1.1f),
    )
    drawContext.canvas.nativeCanvas.drawText(
        label,
        center.x,
        center.y + textPaint.textSize * 0.34f,
        textPaint,
    )
}

