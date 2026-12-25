package com.example.games.chinatown.ui.components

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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.ZoomInMap
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.semantics.Role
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.core.ui.rememberAsyncDrawableBitmap
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BoardWoodFrame
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ChinatownPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.StreetCenterlineYellow
import com.example.core.theme.clanColor
import com.example.games.chinatown.engine.ChinatownBoardLayout
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.engine.ChinatownMapVisionState
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.viewmodel.TradeDraft
import kotlin.math.roundToInt

/**
 * Full-bleed horizontal landscape 1965 Manhattan Chinatown street map with rich on-map game-state vision:
 * - Illustrated vintage 1965 Manhattan Chinatown street backdrop (Columbus Park, Chatham Square, Canal/Mott/Bayard/Bowery)
 * - Direct single-tap interaction on all 85 plots even from full-map overview (no mandatory 2-step zoom gate)
 * - Glowing chain connectors & live chain payout/progress pills ("3/3 · $50K") directly on the board
 * - Phase-aware build expansion halos + projected income delta badges ("+$30K") on legal vacant lots
 * - Dealt-lot adjacency sparks, rival synergy beacons, and glowing street-spanning trade arcs during negotiation
 * - Ambient cruising yellow cabs, rising street steam vents, and gently flickering red/gold paper lanterns
 * - Auto-tucking bottom-right zoom pill & floating contextual Lot Quick-Inspector Bar
 */
@Composable
fun ChinatownLandscapeMapCanvas(
    gameState: GameState,
    viewingPlayerId: String?,
    focusedBlockId: Int?,
    selectedKeepLots: Set<Int>,
    selectedShopToBuild: String?,
    inspectedLotId: Int?,
    tradeDraft: TradeDraft,
    isTradePanelActive: Boolean,
    vision: ChinatownMapVisionState,
    onFocusBlock: (Int?) -> Unit,
    onLotTapped: (Int) -> Unit,
    onDismissInspectedLot: () -> Unit,
    onQuickTradeWithLot: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val haptics = rememberBoardHaptics()
    val boardMapBitmap = rememberAsyncDrawableBitmap(
        resId = R.drawable.img_chinatown_landscape_map,
        reqWidthPx = 1408,
        reqHeightPx = 800,
    )

    val persianTypeface: Typeface? = remember(context) {
        try {
            ResourcesCompat.getFont(context, R.font.baloo_bhaijaan_2)
        } catch (_: Exception) {
            null
        }
    }

    var manualScaleDelta by remember { mutableFloatStateOf(1f) }
    var manualPanDelta by remember { mutableStateOf(Offset.Zero) }

    val lotRectsCache = remember { mutableMapOf<Int, Rect>() }
    val blockBoundsCache = remember { mutableMapOf<Int, Rect>() }
    val blockBadgeRectsCache = remember { mutableMapOf<Int, Rect>() }
    var lastCanvasSize by remember { mutableStateOf(Size.Zero) }

    LaunchedEffect(focusedBlockId) {
        manualScaleDelta = 1f
        manualPanDelta = Offset.Zero
    }

    val targetCamera = remember(focusedBlockId, lastCanvasSize, blockBoundsCache.size) {
        val w = lastCanvasSize.width
        val h = lastCanvasSize.height
        val bounds = focusedBlockId?.let { blockBoundsCache[it] }
        if (bounds == null || w <= 1f || h <= 1f) {
            Triple(1f, 0f, 0f)
        } else {
            val padFactor = 1.28f
            val scaleX = w / (bounds.width * padFactor)
            val scaleY = h / (bounds.height * padFactor)
            val desiredScale = minOf(scaleX, scaleY).coerceIn(1.70f, 2.70f)
            val offsetX = (w / 2f - bounds.center.x) * desiredScale
            val offsetY = (h / 2f - bounds.center.y) * desiredScale
            Triple(desiredScale, offsetX, offsetY)
        }
    }

    val animScale by animateFloatAsState(
        targetValue = (targetCamera.first * manualScaleDelta).coerceIn(1f, 3.2f),
        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
        label = "chinatownCamScale",
    )
    val animOffsetX by animateFloatAsState(
        targetValue = targetCamera.second + manualPanDelta.x,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
        label = "chinatownCamX",
    )
    val animOffsetY by animateFloatAsState(
        targetValue = targetCamera.third + manualPanDelta.y,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
        label = "chinatownCamY",
    )

    val pulseTransition = rememberInfiniteTransition(label = "chinatownVisionPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(760),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )
    val ambient = rememberBoardAmbientState()

    val playerColorMap = remember(gameState.players) {
        gameState.players.associate { it.id to clanColor(it.colorIndex) }
    }
    val viewingPlayer = remember(gameState.players, viewingPlayerId) {
        gameState.players.firstOrNull { it.id == viewingPlayerId }
    }
    val phase = gameState.phaseEnum()

    val dealtLotSet = remember(viewingPlayer, phase) {
        if (phase == GamePhase.DEAL_LOTS && viewingPlayer != null && !viewingPlayer.lotSelectionDone) {
            viewingPlayer.dealtLotIds.toSet()
        } else {
            emptySet()
        }
    }
    val myPendingKeptSet = remember(viewingPlayer, phase) {
        if (phase == GamePhase.DEAL_LOTS && viewingPlayer != null && viewingPlayer.lotSelectionDone) {
            viewingPlayer.pendingKeptLotIds.toSet()
        } else {
            emptySet()
        }
    }
    val stagedBuildLotIds = remember(gameState.stagedBuilds, viewingPlayerId, phase, viewingPlayer?.doneBuilding) {
        if (phase == GamePhase.BUILD && viewingPlayerId != null && viewingPlayer?.doneBuilding == false) {
            gameState.buildingPlacementStateFor(viewingPlayerId).recentActions.map { it.lotId }.toSet()
        } else {
            emptySet()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BoardWoodFrame)
            .testTag("chinatown_board_canvas"),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(focusedBlockId) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextManualScale = (manualScaleDelta * zoom).coerceIn(0.65f, 2.4f)
                        val effectiveScale = targetCamera.first * nextManualScale
                        if (focusedBlockId != null && effectiveScale < 1.22f) {
                            haptics.blockZoomOut()
                            onFocusBlock(null)
                        } else {
                            manualScaleDelta = nextManualScale
                            if (effectiveScale <= 1.04f) {
                                manualPanDelta = Offset.Zero
                            } else {
                                val maxPanX = size.width * 0.65f
                                val maxPanY = size.height * 0.65f
                                manualPanDelta = Offset(
                                    x = (manualPanDelta.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                    y = (manualPanDelta.y + pan.y).coerceIn(-maxPanY, maxPanY),
                                )
                            }
                        }
                    }
                }
                .pointerInput(focusedBlockId, gameState.revision, viewingPlayerId, selectedShopToBuild, isTradePanelActive, tradeDraft) {
                    detectTapGestures { tapPos ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val worldPos = Offset(
                            x = (tapPos.x - cx - animOffsetX) / animScale + cx,
                            y = (tapPos.y - cy - animOffsetY) / animScale + cy,
                        )
                        // 1. Tapping a block header medallion smoothly zooms into that block
                        val tappedBadgeBlock = blockBadgeRectsCache.entries.firstOrNull { (_, r) -> r.contains(worldPos) }?.key
                        if (tappedBadgeBlock != null) {
                            haptics.blockZoomIn()
                            onFocusBlock(if (focusedBlockId == tappedBadgeBlock) null else tappedBadgeBlock)
                            return@detectTapGestures
                        }

                        // 2. Direct single-tap on ANY of the 85 lots works immediately at full-city overview OR zoomed!
                        val tappedLot = lotRectsCache.entries.firstOrNull { (_, r) -> r.contains(worldPos) }?.key
                        if (tappedLot != null) {
                            val lotState = gameState.lot(tappedLot)
                            val isShopPlacement = phase == GamePhase.BUILD &&
                                selectedShopToBuild != null &&
                                lotState.ownerId == viewingPlayerId &&
                                lotState.businessType == null
                            if (isShopPlacement) haptics.tilePlace() else haptics.cardTap()
                            onLotTapped(tappedLot)
                            return@detectTapGestures
                        }

                        // 3. Tapping empty avenue clears quick lot inspector
                        if (inspectedLotId != null) {
                            onDismissInspectedLot()
                        }
                    }
                },
        ) {
            lastCanvasSize = size
            val canvasW = size.width
            val canvasH = size.height

            // Generous horizontal grid sizing framed cleanly over the central district of the 16:9 illustration
            val rimPadX = canvasW * 0.082f
            val rimPadY = canvasH * 0.072f
            val avenueGap = minOf(canvasW, canvasH) * 0.064f

            val usableW = canvasW - rimPadX * 2f - avenueGap * 2f
            val usableH = canvasH - rimPadY * 2f - avenueGap
            val cellSize = minOf(usableW / 12f, usableH / 8f).coerceAtLeast(10f)
            val totalGridW = cellSize * 12f + avenueGap * 2f
            val totalGridH = cellSize * 8f + avenueGap
            val originX = (canvasW - totalGridW) / 2f
            val originY = (canvasH - totalGridH) / 2f

            fun cellLeft(col: Int): Float = originX + col * cellSize + when {
                col >= 8 -> avenueGap * 2f
                col >= 4 -> avenueGap
                else -> 0f
            }

            fun cellTop(row: Int): Float = originY + row * cellSize + if (row >= 4) avenueGap else 0f

            // Precompute exact world-space lot rects & block bounds
            lotRectsCache.clear()
            blockBoundsCache.clear()
            blockBadgeRectsCache.clear()
            val tileInset = cellSize * 0.05f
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

            // 1. Bespoke 16:9 Vintage 1965 Illustrated Manhattan Chinatown Street Map
            if (boardMapBitmap != null) {
                drawImage(
                    image = boardMapBitmap,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(canvasW.roundToInt().coerceAtLeast(1), canvasH.roundToInt().coerceAtLeast(1)),
                )
            }
            // Subtle warm museum-varnish vignette to tie perimeter tenements into the interactive blocks
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ChinatownPalette.Alpha14Sepia_14FFF5DF,
                        ChinatownPalette.Alpha22Amber_22261810,
                    ),
                    center = Offset(cx, cy),
                    radius = maxOf(canvasW, canvasH) * 0.72f,
                ),
                topLeft = Offset.Zero,
                size = size,
            )

            // 2. Cohesive Interior Chinatown Street Asphalt Bed (keeps illustrated perimeter landmarks 100% visible)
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
                cornerRadius = CornerRadius(cellSize * 0.28f, cellSize * 0.28f),
            )
            drawRoundRect(
                color = BurnishedGold.copy(alpha = 0.55f),
                topLeft = roadRect.topLeft,
                size = roadRect.size,
                cornerRadius = CornerRadius(cellSize * 0.28f, cellSize * 0.28f),
                style = Stroke(width = 2.0f),
            )

            // Dashed Vintage Yellow Centerlines & Intersection Crosswalks
            val mottCenterX = originX + 4f * cellSize + avenueGap * 0.5f
            val elizCenterX = originX + 8f * cellSize + avenueGap * 1.5f
            val bayardCenterY = originY + 4f * cellSize + avenueGap * 0.5f
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(cellSize * 0.24f, cellSize * 0.20f), 0f)

            drawLine(StreetCenterlineYellow.copy(alpha = 0.65f), Offset(mottCenterX, roadRect.top + 6f), Offset(mottCenterX, roadRect.bottom - 6f), 2.1f, pathEffect = dashEffect)
            drawLine(StreetCenterlineYellow.copy(alpha = 0.65f), Offset(elizCenterX, roadRect.top + 6f), Offset(elizCenterX, roadRect.bottom - 6f), 2.1f, pathEffect = dashEffect)
            drawLine(StreetCenterlineYellow.copy(alpha = 0.65f), Offset(roadRect.left + 6f, bayardCenterY), Offset(roadRect.right - 6f, bayardCenterY), 2.1f, pathEffect = dashEffect)

            val zebraColor = IvoryCardSurface.copy(alpha = 0.48f)
            listOf(mottCenterX, elizCenterX).forEach { ix ->
                for (s in -2..2) {
                    val off = s * (avenueGap * 0.13f)
                    drawLine(zebraColor, Offset(ix - avenueGap * 0.45f, bayardCenterY + off), Offset(ix - avenueGap * 0.27f, bayardCenterY + off), 2.0f)
                    drawLine(zebraColor, Offset(ix + avenueGap * 0.27f, bayardCenterY + off), Offset(ix + avenueGap * 0.45f, bayardCenterY + off), 2.0f)
                    drawLine(zebraColor, Offset(ix + off, bayardCenterY - avenueGap * 0.45f), Offset(ix + off, bayardCenterY - avenueGap * 0.27f), 2.0f)
                    drawLine(zebraColor, Offset(ix + off, bayardCenterY + avenueGap * 0.27f), Offset(ix + off, bayardCenterY + avenueGap * 0.45f), 2.0f)
                }
            }

            // Ambient 1965 Yellow Taxis & Street Steam Vents
            drawCruisingMiniTaxi(
                laneStart = Offset(mottCenterX + avenueGap * 0.20f, roadRect.top + cellSize * 0.3f),
                laneEnd = Offset(mottCenterX + avenueGap * 0.20f, roadRect.bottom - cellSize * 0.3f),
                length = cellSize * 0.40f,
                width = avenueGap * 0.26f,
                vertical = true,
                slowProgress = ambient.slowProgress,
                phaseOffset = 0.12f,
                flickerProgress = ambient.flickerProgress,
            )
            drawCruisingMiniTaxi(
                laneStart = Offset(roadRect.left + cellSize * 0.35f, bayardCenterY - avenueGap * 0.19f),
                laneEnd = Offset(roadRect.right - cellSize * 0.35f, bayardCenterY - avenueGap * 0.19f),
                length = cellSize * 0.42f,
                width = avenueGap * 0.26f,
                vertical = false,
                slowProgress = ambient.slowProgress,
                phaseOffset = 0.56f,
                flickerProgress = ambient.flickerProgress,
            )
            val steamRadius = (avenueGap * 0.34f).coerceIn(5f, 14f)
            drawAmbientSteamVent(Offset(mottCenterX - avenueGap * 0.20f, originY + 1.55f * cellSize), steamRadius, ambient.slowProgress, 0.10f)
            drawAmbientSteamVent(Offset(elizCenterX + avenueGap * 0.20f, originY + 3.15f * cellSize), steamRadius, ambient.slowProgress, 0.62f)

            // 3. Raised Sunlit Sandstone Curbs under each of the 6 Organic City Blocks
            val curbPad = cellSize * 0.13f
            val curbCorner = CornerRadius(cellSize * 0.20f, cellSize * 0.20f)
            for (block in ChinatownBoardLayout.blocks) {
                val isFocused = focusedBlockId == block.blockId
                val memberSpecs = block.lotIds.mapNotNull { ChinatownBoardLayout.lotById[it] }
                val blockControl = vision.blockControls[block.blockId]
                val dominantColor = blockControl?.dominantOwnerId?.let { playerColorMap[it] }

                memberSpecs.forEach { spec ->
                    val l = cellLeft(spec.gridCol) - curbPad
                    val t = cellTop(spec.gridRow) - curbPad
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.34f),
                        topLeft = Offset(l + 2.5f, t + 4f),
                        size = Size(cellSize + curbPad * 2f, cellSize + curbPad * 2f),
                        cornerRadius = curbCorner,
                    )
                }
                memberSpecs.forEach { spec ->
                    val l = cellLeft(spec.gridCol) - curbPad
                    val t = cellTop(spec.gridRow) - curbPad
                    val curbEdgeColor = when {
                        isFocused -> BurnishedGoldBright
                        dominantColor != null -> dominantColor.copy(alpha = 0.55f)
                        else -> ChinatownPalette.Sepia_FFC3AE8C
                    }
                    drawRoundRect(
                        color = curbEdgeColor,
                        topLeft = Offset(l, t),
                        size = Size(cellSize + curbPad * 2f, cellSize + curbPad * 2f),
                        cornerRadius = curbCorner,
                    )
                }
                val innerPad = curbPad * 0.62f
                memberSpecs.forEach { spec ->
                    val l = cellLeft(spec.gridCol) - innerPad
                    val t = cellTop(spec.gridRow) - innerPad
                    drawRoundRect(
                        color = if (isFocused) ChinatownPalette.Ivory_FFFFF7E5 else ChinatownPalette.Sepia_FFF2E6CE,
                        topLeft = Offset(l, t),
                        size = Size(cellSize + innerPad * 2f, cellSize + innerPad * 2f),
                        cornerRadius = CornerRadius(cellSize * 0.16f, cellSize * 0.16f),
                    )
                }
            }

            // 4. Festive Swaying Red & Gold Street Lantern Garlands + Enameled Street Plaques
            val garlandR = (avenueGap * 0.11f).coerceIn(2.6f, 6.2f)
            drawFlickeringLanternGarland(
                start = Offset(mottCenterX - avenueGap * 0.55f, originY + 0.55f * cellSize),
                end = Offset(mottCenterX + avenueGap * 0.55f, originY + 1.05f * cellSize),
                lanternRadius = garlandR,
                slowProgress = ambient.slowProgress,
                flickerProgress = ambient.flickerProgress,
                seed = 0.7f,
            )
            drawFlickeringLanternGarland(
                start = Offset(elizCenterX - avenueGap * 0.55f, originY + 4.85f * cellSize + avenueGap),
                end = Offset(elizCenterX + avenueGap * 0.55f, originY + 5.45f * cellSize + avenueGap),
                lanternRadius = garlandR,
                slowProgress = ambient.slowProgress,
                flickerProgress = ambient.flickerProgress,
                seed = 4.1f,
            )

            val streetPaint = Paint().apply {
                color = android.graphics.Color.rgb(255, 249, 236)
                textSize = (avenueGap * 0.34f).coerceIn(7.5f, 13.5f)
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
                isFakeBoldText = true
                if (strings.isPersian && persianTypeface != null) typeface = persianTypeface
            }
            drawLandscapeStreetPlaque(strings.streetCanal, Offset(originX + totalGridW * 0.5f, originY - innerRoadPad * 0.58f), streetPaint)
            drawLandscapeStreetPlaque(strings.streetBayard, Offset(originX + 6f * cellSize + avenueGap, bayardCenterY), streetPaint)
            drawLandscapeStreetPlaque(strings.streetPell, Offset(originX + 5.8f * cellSize + avenueGap, originY + totalGridH + innerRoadPad * 0.62f), streetPaint)
            drawContext.canvas.nativeCanvas.save()
            drawContext.canvas.nativeCanvas.rotate(-90f, mottCenterX, originY + 2.0f * cellSize)
            drawLandscapeStreetPlaque(strings.streetMott, Offset(mottCenterX, originY + 2.0f * cellSize), streetPaint)
            drawContext.canvas.nativeCanvas.restore()
            drawContext.canvas.nativeCanvas.save()
            drawContext.canvas.nativeCanvas.rotate(-90f, elizCenterX, originY + 2.0f * cellSize)
            drawLandscapeStreetPlaque(strings.streetElizabeth, Offset(elizCenterX, originY + 2.0f * cellSize), streetPaint)
            drawContext.canvas.nativeCanvas.restore()

            // 5. Render all 85 Individual Plots (Shop Tiles, Wooden Ownership Discs, Vision Highlights)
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
                val isCompleted = spec.lotId in vision.completedLotIds
                val buildOpp = vision.buildOpportunities[spec.lotId]
                val isDealtSynergy = spec.lotId in vision.dealtSynergyLotIds
                val isRivalSynergy = spec.lotId in vision.rivalSynergyLotIds
                val isTradeGive = spec.lotId in vision.tradeGiveLotIds
                val isTradeReceive = spec.lotId in vision.tradeReceiveLotIds
                val isPendingOfferLot = spec.lotId in vision.pendingIncomingLotIds || spec.lotId in vision.pendingOutgoingLotIds

                if (bizType != null) {
                    val bizColor = Color(bizType.colorHex)
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.34f),
                        topLeft = Offset(rect.left + 1.6f, rect.top + 2.4f),
                        size = rect.size,
                        cornerRadius = tileCorner,
                    )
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
                    val awningH = rect.height * 0.27f
                    drawRoundRect(
                        color = bizColor,
                        topLeft = rect.topLeft,
                        size = Size(rect.width, awningH),
                        cornerRadius = CornerRadius(cellSize * 0.11f, cellSize * 0.11f),
                    )
                    drawLine(
                        color = BurnishedGoldBright.copy(alpha = 0.8f),
                        start = Offset(rect.left + 2f, rect.top + awningH),
                        end = Offset(rect.right - 2f, rect.top + awningH),
                        strokeWidth = 1.1f,
                    )
                    if (ownerColor != null) {
                        drawCircle(IvoryCardSurface, cellSize * 0.11f, Offset(rect.left + cellSize * 0.135f, rect.top + cellSize * 0.135f))
                        drawCircle(ownerColor, cellSize * 0.082f, Offset(rect.left + cellSize * 0.135f, rect.top + cellSize * 0.135f))
                    }
                    drawBusinessEmblem(
                        businessType = bizType,
                        center = Offset(rect.center.x, rect.top + rect.height * 0.56f),
                        radius = rect.width * 0.23f,
                        color = bizColor,
                    )
                    shopLabelPaint.color = android.graphics.Color.rgb(33, 23, 20)
                    shopLabelPaint.textSize = (cellSize * 0.185f).coerceIn(6.5f, 18f)
                    drawContext.canvas.nativeCanvas.drawText(
                        strings.businessShort(bizType),
                        rect.center.x,
                        rect.bottom - rect.height * 0.07f,
                        shopLabelPaint,
                    )
                    if (isCompleted) {
                        drawRoundRect(
                            color = BurnishedGoldBright,
                            topLeft = rect.topLeft,
                            size = rect.size,
                            cornerRadius = tileCorner,
                            style = Stroke(width = cellSize * 0.095f),
                        )
                        drawCircle(BurnishedGoldBright, cellSize * 0.092f, Offset(rect.right - cellSize * 0.12f, rect.top + cellSize * 0.12f))
                        drawCircle(LacquerRed, cellSize * 0.044f, Offset(rect.right - cellSize * 0.12f, rect.top + cellSize * 0.12f))
                    } else if (ownerColor != null) {
                        drawRoundRect(
                            color = ownerColor,
                            topLeft = rect.topLeft,
                            size = rect.size,
                            cornerRadius = tileCorner,
                            style = Stroke(width = cellSize * 0.055f),
                        )
                    }
                    if (spec.lotId in stagedBuildLotIds) {
                        drawRoundRect(
                            color = BurnishedGoldBright.copy(alpha = 0.72f + 0.25f * pulseAlpha),
                            topLeft = Offset(rect.left - 1.5f, rect.top - 1.5f),
                            size = Size(rect.width + 3f, rect.height + 3f),
                            cornerRadius = tileCorner,
                            style = Stroke(
                                width = (cellSize * 0.065f).coerceAtLeast(2.0f),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)),
                            ),
                        )
                    }
                } else {
                    val basePlotColor = when {
                        isSelectedKeep -> BurnishedGoldBright.copy(alpha = 0.50f)
                        isDealt -> LacquerRed.copy(alpha = 0.22f * pulseAlpha)
                        buildOpp != null && (buildOpp.completesChain || buildOpp.connectsExisting) ->
                            BurnishedGoldBright.copy(alpha = 0.34f * pulseAlpha)
                        buildOpp != null -> ImperialJade.copy(alpha = 0.26f * pulseAlpha)
                        else -> ChinatownPalette.Ivory_FFFAF3E3
                    }
                    drawRoundRect(basePlotColor, rect.topLeft, rect.size, tileCorner)
                    drawRoundRect(ChinatownPalette.Sepia_FFA99375, rect.topLeft, rect.size, tileCorner, style = Stroke(width = cellSize * 0.032f))

                    val myPendingColor = if (isMyPendingKept) viewingPlayer?.id?.let { playerColorMap[it] } else null
                    if (ownerColor != null) {
                        val discR = rect.width * 0.39f
                        drawCircle(Color.Black.copy(alpha = 0.28f), discR, Offset(rect.center.x + 1.3f, rect.center.y + 1.8f))
                        drawCircle(ownerColor, discR, rect.center)
                        drawCircle(Color.White.copy(alpha = 0.22f), discR * 0.42f, Offset(rect.center.x - discR * 0.24f, rect.center.y - discR * 0.24f))
                        drawCircle(BurnishedGoldBright.copy(alpha = 0.72f), discR * 0.80f, rect.center, style = Stroke(width = cellSize * 0.032f))
                        numPaint.color = android.graphics.Color.rgb(255, 250, 240)
                    } else if (myPendingColor != null) {
                        val discR = rect.width * 0.39f
                        drawCircle(myPendingColor.copy(alpha = 0.45f), discR, rect.center)
                        drawCircle(
                            BurnishedGoldBright.copy(alpha = 0.85f),
                            discR * 0.88f,
                            rect.center,
                            style = Stroke(width = (cellSize * 0.045f).coerceAtLeast(1.6f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))),
                        )
                        numPaint.color = android.graphics.Color.rgb(66, 40, 20)
                    } else {
                        numPaint.color = if (isSelectedKeep) android.graphics.Color.rgb(125, 17, 17) else android.graphics.Color.rgb(78, 59, 44)
                    }

                    numPaint.textSize = (cellSize * 0.30f).coerceIn(8.5f, 24f)
                    drawContext.canvas.nativeCanvas.drawText(
                        strings.digits(spec.lotId),
                        rect.center.x,
                        rect.center.y + numPaint.textSize * 0.36f,
                        numPaint,
                    )
                }

                // --- VISION OVERLAY RINGS ON EACH PLOT ---
                when {
                    isTradeGive -> drawRoundRect(
                        color = ImperialJade,
                        topLeft = Offset(rect.left - 1.2f, rect.top - 1.2f),
                        size = Size(rect.width + 2.4f, rect.height + 2.4f),
                        cornerRadius = tileCorner,
                        style = Stroke(width = (cellSize * 0.11f).coerceAtLeast(2.6f)),
                    )
                    isTradeReceive -> drawRoundRect(
                        color = LacquerRed,
                        topLeft = Offset(rect.left - 1.2f, rect.top - 1.2f),
                        size = Size(rect.width + 2.4f, rect.height + 2.4f),
                        cornerRadius = tileCorner,
                        style = Stroke(width = (cellSize * 0.11f).coerceAtLeast(2.6f)),
                    )
                    isInspected -> drawRoundRect(
                        color = BurnishedGoldBright,
                        topLeft = Offset(rect.left - 1.2f, rect.top - 1.2f),
                        size = Size(rect.width + 2.4f, rect.height + 2.4f),
                        cornerRadius = tileCorner,
                        style = Stroke(width = (cellSize * 0.10f).coerceAtLeast(2.4f)),
                    )
                    isSelectedKeep -> drawRoundRect(
                        color = LacquerRed,
                        topLeft = rect.topLeft,
                        size = rect.size,
                        cornerRadius = tileCorner,
                        style = Stroke(width = (cellSize * 0.105f).coerceAtLeast(2.4f)),
                    )
                    isDealt -> drawRoundRect(
                        color = BurnishedGoldBright.copy(alpha = pulseAlpha),
                        topLeft = rect.topLeft,
                        size = rect.size,
                        cornerRadius = tileCorner,
                        style = Stroke(width = (cellSize * 0.088f).coerceAtLeast(2.0f)),
                    )
                    buildOpp != null -> drawRoundRect(
                        color = (if (buildOpp.completesChain || buildOpp.connectsExisting) BurnishedGoldBright else ImperialJade).copy(alpha = pulseAlpha),
                        topLeft = rect.topLeft,
                        size = rect.size,
                        cornerRadius = tileCorner,
                        style = Stroke(width = (cellSize * 0.095f).coerceAtLeast(2.2f)),
                    )
                    isPendingOfferLot -> drawRoundRect(
                        color = BurnishedGoldBright.copy(alpha = 0.55f + 0.35f * pulseAlpha),
                        topLeft = rect.topLeft,
                        size = rect.size,
                        cornerRadius = tileCorner,
                        style = Stroke(width = (cellSize * 0.07f).coerceAtLeast(1.8f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))),
                    )
                }

                // Synergy corner sparks (Dealt adjacent synergy OR Rival adjacent buyout synergy)
                if (isDealtSynergy && !isSelectedKeep) {
                    val sparkCenter = Offset(rect.right - cellSize * 0.12f, rect.top + cellSize * 0.12f)
                    drawCircle(ImperialJade, cellSize * 0.11f, sparkCenter)
                    drawCircle(IvoryCardSurface, cellSize * 0.045f, sparkCenter)
                } else if (isRivalSynergy && phase == GamePhase.TRADE && !isTradeReceive) {
                    val sparkCenter = Offset(rect.right - cellSize * 0.12f, rect.bottom - cellSize * 0.12f)
                    drawCircle(BurnishedGoldBright.copy(alpha = 0.65f + 0.3f * pulseAlpha), cellSize * 0.10f, sparkCenter)
                    drawCircle(MahoganyInk, cellSize * 0.04f, sparkCenter)
                }

                // Live Build Payout Delta Pill directly on legal buildable plots ("+$30K" / "★+$60K")
                if (buildOpp != null && buildOpp.incomeDelta > 0) {
                    val deltaTag = if (buildOpp.completesChain) {
                        "★+${strings.formatShortUsd(buildOpp.incomeDelta)}"
                    } else {
                        "+${strings.formatShortUsd(buildOpp.incomeDelta)}"
                    }
                    drawMicroVisionPill(
                        text = deltaTag,
                        center = Offset(rect.center.x, rect.bottom - cellSize * 0.06f),
                        bgColor = if (buildOpp.completesChain) LacquerRed else ImperialJade,
                        borderColor = BurnishedGoldBright,
                        textSizePx = (cellSize * 0.19f).coerceIn(7f, 13f),
                        typeface = if (strings.isPersian) persianTypeface else null,
                    )
                }
            }

            // 6. VISION LAYER A: Glowing Business Chain Connectors + Live Income & Progress Badges
            for (chain in vision.chains) {
                val bridgeColor = if (chain.complete) BurnishedGoldBright else (playerColorMap[chain.summary.ownerId] ?: BurnishedGold)
                for ((aId, bId) in chain.adjacentEdges) {
                    val ra = lotRectsCache[aId] ?: continue
                    val rb = lotRectsCache[bId] ?: continue
                    drawLine(
                        color = bridgeColor.copy(alpha = if (chain.complete) 0.92f else 0.72f),
                        start = ra.center,
                        end = rb.center,
                        strokeWidth = (cellSize * if (chain.complete) 0.13f else 0.09f).coerceAtLeast(2.2f),
                        cap = StrokeCap.Round,
                    )
                }

                // Anchor floating income/progress pill on every completed chain or multi-tile cluster (or any chain when zoomed)
                val showPill = chain.complete || chain.currentSize >= 2 || animScale >= 1.45f || phase == GamePhase.INCOME
                if (showPill) {
                    val anchorRect = lotRectsCache[chain.anchorLotId] ?: continue
                    val payoutStr = strings.formatShortUsd(chain.payout)
                    val label = if (chain.complete) {
                        "★ $payoutStr"
                    } else {
                        "${strings.digits(chain.currentSize)}/${strings.digits(chain.maxSize)} · $payoutStr"
                    }
                    drawMicroVisionPill(
                        text = label,
                        center = Offset(anchorRect.center.x, anchorRect.top + cellSize * 0.05f),
                        bgColor = if (chain.complete) ChinatownPalette.Mahogany_FF5A1111 else MahoganyInk.copy(alpha = 0.92f),
                        borderColor = if (chain.complete) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.8f),
                        textSizePx = (cellSize * 0.185f).coerceIn(7f, 13.5f),
                        typeface = if (strings.isPersian) persianTypeface else null,
                    )
                }
            }

            // 7. VISION LAYER B: Street-Spanning Curved Trade Negotiation Arcs
            for (arc in vision.tradeArcs) {
                val fromRect = lotRectsCache[arc.fromLotId] ?: continue
                val toRect = lotRectsCache[arc.toLotId] ?: continue
                val start = fromRect.center
                val end = toRect.center
                val mid = Offset((start.x + end.x) / 2f, minOf(start.y, end.y) - cellSize * 0.9f)
                val arcPath = Path().apply {
                    moveTo(start.x, start.y)
                    quadraticTo(mid.x, mid.y, end.x, end.y)
                }
                drawPath(
                    path = arcPath,
                    color = (if (arc.isActiveDraft) BurnishedGoldBright else BurnishedGold).copy(
                        alpha = if (arc.isActiveDraft) 0.82f + 0.18f * pulseAlpha else 0.55f,
                    ),
                    style = Stroke(
                        width = (cellSize * if (arc.isActiveDraft) 0.085f else 0.055f).coerceAtLeast(2.2f),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)),
                    ),
                )
                drawCircle(ImperialJade, cellSize * 0.13f, start)
                drawCircle(BurnishedGoldBright, cellSize * 0.06f, start)
                drawCircle(LacquerRed, cellSize * 0.13f, end)
                drawCircle(BurnishedGoldBright, cellSize * 0.06f, end)
            }

            // 8. Ornate Block Medallion Pills (tappable to zoom into any block + shows live block revenue)
            if (focusedBlockId == null && animScale < 1.38f) {
                val badgePaint = Paint().apply {
                    color = android.graphics.Color.rgb(255, 248, 236)
                    textSize = (cellSize * 0.23f).coerceIn(8f, 14f)
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                    isFakeBoldText = true
                    if (strings.isPersian && persianTypeface != null) typeface = persianTypeface
                }
                for (block in ChinatownBoardLayout.blocks) {
                    val bb = blockBoundsCache[block.blockId] ?: continue
                    val rev = vision.blockControls[block.blockId]?.totalBlockRevenue ?: 0
                    val revSuffix = if (rev > 0) " · ${strings.formatShortUsd(rev)}" else ""
                    val label = "${strings.blockLetter(block.blockId)} · ${strings.blockName(block.blockId)}$revSuffix"
                    val textW = badgePaint.measureText(label) + cellSize * 0.36f
                    val pillH = cellSize * 0.42f
                    val pillLeft = bb.center.x - textW / 2f
                    val pillTop = bb.top - pillH * 0.48f
                    blockBadgeRectsCache[block.blockId] = Rect(pillLeft, pillTop, pillLeft + textW, pillTop + pillH)

                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.35f),
                        topLeft = Offset(pillLeft + 1.4f, pillTop + 2f),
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
                        style = Stroke(width = 1.3f),
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        bb.center.x,
                        pillTop + pillH * 0.70f,
                        badgePaint,
                    )
                }
            }

            drawContext.canvas.restore()
        }

        // Top-End Active Block Zoom Return Pill (kept at TopEnd so TopStart stays 100% dedicated to toasts!)
        AnimatedVisibility(
            visible = focusedBlockId != null,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(130)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 34.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                focusedBlockId?.let { bId ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MahoganyInk.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.85f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier.height(34.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        ) {
                            Text(
                                text = "${strings.blockLetter(bId)} · ${strings.blockName(bId)}",
                                style = TextStyle(
                                    fontSize = 10.5.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = BurnishedGoldBright,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button) {
                            haptics.blockZoomOut()
                            onFocusBlock(null)
                        }
                        .testTag("back_to_full_map_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = LacquerRed,
                        border = BorderStroke(1.2.dp, BurnishedGoldBright),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .height(34.dp)
                            .defaultMinSize(minWidth = 44.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Default.ZoomOutMap,
                                contentDescription = strings.fullMapButton,
                                tint = IvoryCardSurface,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = strings.fullMapButton,
                                style = TextStyle(
                                    fontSize = 10.5.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = IvoryCardSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Bottom-End Compact Zoom & Fit Controls Pill (auto-tucks cleanly when Lot Quick-Inspector is open!)
        AnimatedVisibility(
            visible = inspectedLotId == null,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(11.dp),
                color = MahoganyInk.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.72f)),
                shadowElevation = 8.dp,
                modifier = Modifier.testTag("chinatown_map_zoom_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            manualScaleDelta = (manualScaleDelta / 1.25f).coerceIn(1f, 2.4f)
                            if (manualScaleDelta <= 1.02f) manualPanDelta = Offset.Zero
                        },
                    ) {
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = if (strings.isPersian) "کوچک‌نمایی" else "Zoom out",
                            tint = IvoryCardSurface,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(0.8.dp)
                            .height(16.dp)
                            .background(BurnishedGold.copy(alpha = 0.3f)),
                    )
                    IconButton(
                        onClick = {
                            haptics.blockZoomOut()
                            onFocusBlock(null)
                            manualScaleDelta = 1f
                            manualPanDelta = Offset.Zero
                        },
                    ) {
                        Icon(Icons.Default.FitScreen, contentDescription = strings.fullMapButton, tint = BurnishedGoldBright, modifier = Modifier.size(15.dp))
                    }
                    Box(
                        modifier = Modifier
                            .width(0.8.dp)
                            .height(16.dp)
                            .background(BurnishedGold.copy(alpha = 0.3f)),
                    )
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            manualScaleDelta = (manualScaleDelta * 1.25f).coerceIn(1f, 2.4f)
                        },
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = if (strings.isPersian) "بزرگ‌نمایی" else "Zoom in",
                            tint = IvoryCardSurface,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }

        // Bottom-Center Contextual Lot Quick-Inspector Bar
        AnimatedVisibility(
            visible = inspectedLotId != null,
            enter = fadeIn(tween(150)) + slideInVertically(tween(180)) { it / 2 },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(140)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            inspectedLotId?.let { lotId ->
                val spec = ChinatownBoardLayout.lotById[lotId]
                val lot = gameState.lot(lotId)
                val owner = lot.ownerId?.let { gameState.playerById(it) }
                val biz = BusinessType.fromNameSafe(lot.businessType)
                val chainVision = vision.chainByLotId[lotId]
                val buildOpp = vision.buildOpportunities[lotId]
                val canQuickTrade = phase == GamePhase.TRADE && owner != null
                val isOwnLot = owner?.id == viewingPlayerId
                val isInTrade = lotId in tradeDraft.offeredLots || lotId in tradeDraft.requestedLots

                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = MahoganyInk.copy(alpha = 0.96f),
                    border = BorderStroke(1.2.dp, BurnishedGoldBright.copy(alpha = 0.85f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .widthIn(max = 540.dp)
                        .testTag("chinatown_lot_quick_bar"),
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (owner != null) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(clanColor(owner.colorIndex))
                                    .border(1.dp, BurnishedGoldBright.copy(alpha = 0.75f), CircleShape),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${strings.plotNumber(lotId)} · ${spec?.let { "${strings.blockLetter(it.blockId)} ${strings.blockName(it.blockId)}" }.orEmpty()}",
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = BurnishedGoldBright,
                                maxLines = 1,
                            )
                            val detail = when {
                                owner == null -> strings.unclaimedPlot
                                biz == null -> "${strings.ownedVacantBy} ${owner.name}"
                                chainVision != null -> "${owner.name} · ${strings.businessName(biz)} (${strings.digits(chainVision.currentSize)}/${strings.digits(chainVision.maxSize)}) · ${strings.formatUsd(chainVision.payout)}${strings.perYearSuffix}"
                                else -> "${owner.name} · ${strings.businessName(biz)}"
                            }
                            Text(
                                text = detail,
                                style = TextStyle(
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = IvoryCardSurface.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Contextual 1-Tap Action Buttons
                        if (canQuickTrade) {
                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    onQuickTradeWithLot(lotId)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isOwnLot) ImperialJade else LacquerRed,
                                    contentColor = IvoryCardSurface,
                                ),
                                border = BorderStroke(0.9.dp, BurnishedGoldBright.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("chinatown_quick_trade_lot_btn"),
                            ) {
                                Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = when {
                                        isInTrade -> if (strings.isPersian) "حذف از معامله" else "Remove"
                                        isOwnLot -> if (strings.isPersian) "پیشنهاد زمین" else "Offer Lot"
                                        else -> if (strings.isPersian) "درخواست از ${owner?.name}" else "Ask ${owner?.name?.take(8)}"
                                    },
                                    style = TextStyle(
                                        fontSize = 10.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    maxLines = 1,
                                )
                            }
                        } else if (buildOpp != null) {
                            Button(
                                onClick = {
                                    haptics.tilePlace()
                                    onLotTapped(lotId)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ImperialJade,
                                    contentColor = IvoryCardSurface,
                                ),
                                border = BorderStroke(0.9.dp, BurnishedGoldBright.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("chinatown_quick_build_lot_btn"),
                            ) {
                                Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${strings.businessShort(buildOpp.businessType)} +${strings.formatShortUsd(buildOpp.incomeDelta)}",
                                    style = TextStyle(
                                        fontSize = 10.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    maxLines = 1,
                                )
                            }
                        } else if (phase == GamePhase.DEAL_LOTS && lotId in dealtLotSet) {
                            val kept = lotId in selectedKeepLots
                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    onLotTapped(lotId)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (kept) LacquerRed else ImperialJade,
                                    contentColor = IvoryCardSurface,
                                ),
                                border = BorderStroke(0.9.dp, BurnishedGoldBright.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (kept) (if (strings.isPersian) "لغو انتخاب" else "Unselect") else (if (strings.isPersian) "انتخاب زمین" else "Keep Plot"),
                                    style = TextStyle(
                                        fontSize = 10.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }

                        spec?.let { s ->
                            val isZoomedHere = focusedBlockId == s.blockId
                            OutlinedButton(
                                onClick = {
                                    if (isZoomedHere) {
                                        haptics.blockZoomOut()
                                        onFocusBlock(null)
                                    } else {
                                        haptics.blockZoomIn()
                                        onFocusBlock(s.blockId)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("chinatown_quick_zoom_block_btn"),
                            ) {
                                Icon(
                                    imageVector = if (isZoomedHere) Icons.Default.ZoomOutMap else Icons.Default.ZoomInMap,
                                    contentDescription = null,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = if (isZoomedHere) strings.fullMapButton else "${strings.blockPrefix} ${strings.blockLetter(s.blockId)}",
                                    style = TextStyle(
                                        fontSize = 10.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismissInspectedLot,
                            modifier = Modifier.testTag("chinatown_inspected_lot_close_btn"),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ChinatownPalette.Mahogany_FF2A1D19,
                                border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.4f)),
                                modifier = Modifier.size(30.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = strings.closeLabel,
                                        tint = IvoryCardSurface.copy(alpha = 0.82f),
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawLandscapeStreetPlaque(
    label: String,
    center: Offset,
    textPaint: Paint,
) {
    val textW = textPaint.measureText(label)
    val padX = textPaint.textSize * 0.52f
    val padY = textPaint.textSize * 0.26f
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

private fun DrawScope.drawMicroVisionPill(
    text: String,
    center: Offset,
    bgColor: Color,
    borderColor: Color,
    textSizePx: Float,
    typeface: Typeface?,
) {
    val paint = Paint().apply {
        color = android.graphics.Color.rgb(255, 250, 238)
        textSize = textSizePx
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
        isFakeBoldText = true
        if (typeface != null) this.typeface = typeface
    }
    val textW = paint.measureText(text)
    val padX = textSizePx * 0.45f
    val padY = textSizePx * 0.24f
    val boxW = textW + padX * 2f
    val boxH = textSizePx + padY * 2f
    val topLeft = Offset(center.x - boxW / 2f, center.y - boxH / 2f)

    drawRoundRect(
        color = Color.Black.copy(alpha = 0.42f),
        topLeft = Offset(topLeft.x + 1f, topLeft.y + 1.5f),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(boxH * 0.5f, boxH * 0.5f),
    )
    drawRoundRect(
        color = bgColor,
        topLeft = topLeft,
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(boxH * 0.5f, boxH * 0.5f),
    )
    drawRoundRect(
        color = borderColor,
        topLeft = topLeft,
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(boxH * 0.5f, boxH * 0.5f),
        style = Stroke(width = 1.1f),
    )
    drawContext.canvas.nativeCanvas.drawText(
        text,
        center.x,
        center.y + textSizePx * 0.34f,
        paint,
    )
}
