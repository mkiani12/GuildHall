package com.example.games.monopoly.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.EspressoText
import com.example.core.theme.MonopolyPalette
import com.example.core.theme.WarmIvoryText
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.model.MonopolyBoardData
import com.example.games.monopoly.model.MonopolyColorGroup
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolySpaceSpec
import com.example.games.monopoly.model.MonopolySpaceType
import com.example.games.monopoly.ui.MonopolyStrings
import com.example.games.monopoly.viewmodel.MonopolyTradeDraft
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

fun monopolyGroupColor(group: MonopolyColorGroup): Color = when (group) {
    MonopolyColorGroup.BROWN -> MonopolyPalette.GroupBrown
    MonopolyColorGroup.LIGHT_BLUE -> MonopolyPalette.GroupLightBlue
    MonopolyColorGroup.PINK -> MonopolyPalette.GroupPink
    MonopolyColorGroup.ORANGE -> MonopolyPalette.GroupOrange
    MonopolyColorGroup.RED -> MonopolyPalette.GroupRed
    MonopolyColorGroup.YELLOW -> MonopolyPalette.GroupYellow
    MonopolyColorGroup.GREEN -> MonopolyPalette.GroupGreen
    MonopolyColorGroup.DARK_BLUE -> MonopolyPalette.GroupDarkBlue
    MonopolyColorGroup.RAILROAD -> MonopolyPalette.RailroadSlate
    MonopolyColorGroup.UTILITY -> MonopolyPalette.UtilityBrass
    MonopolyColorGroup.NONE -> MonopolyPalette.BoardGridInk
}

private data class SpaceRectFrac(
    val spaceIndex: Int,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val side: Int, // 0=bottom, 1=left, 2=top, 3=right, 4=corner
) {
    val centerX: Float get() = left + width / 2f
    val centerY: Float get() = top + height / 2f
}

/**
 * Generates normalized [0..1] board geometry with independent horizontal and vertical corner
 * weights so the board adapts gracefully to wide landscape tabletop proportions while keeping
 * corners visually balanced and side street plaques spacious and readable.
 */
private fun buildBoardLayoutFractions(
    cornerUnitsX: Float = 1.54f,
    cornerUnitsY: Float = 1.66f,
): List<SpaceRectFrac> {
    val totalX = cornerUnitsX * 2f + 9f
    val totalY = cornerUnitsY * 2f + 9f
    val cX = cornerUnitsX / totalX
    val sX = 1f / totalX
    val cY = cornerUnitsY / totalY
    val sY = 1f / totalY
    val result = ArrayList<SpaceRectFrac>(40)

    // 0: Bottom-right corner (GO)
    result.add(SpaceRectFrac(0, 1f - cX, 1f - cY, cX, cY, 4))
    // 1..9: Bottom row right-to-left
    for (i in 1..9) {
        result.add(SpaceRectFrac(i, 1f - cX - i * sX, 1f - cY, sX, cY, 0))
    }
    // 10: Bottom-left corner (JAIL)
    result.add(SpaceRectFrac(10, 0f, 1f - cY, cX, cY, 4))
    // 11..19: Left column bottom-to-top
    for (i in 1..9) {
        result.add(SpaceRectFrac(10 + i, 0f, 1f - cY - i * sY, cX, sY, 1))
    }
    // 20: Top-left corner (FREE PARKING)
    result.add(SpaceRectFrac(20, 0f, 0f, cX, cY, 4))
    // 21..29: Top row left-to-right
    for (i in 1..9) {
        result.add(SpaceRectFrac(20 + i, cX + (i - 1) * sX, 0f, sX, cY, 2))
    }
    // 30: Top-right corner (GO TO JAIL)
    result.add(SpaceRectFrac(30, 1f - cX, 0f, cX, cY, 4))
    // 31..39: Right column top-to-bottom
    for (i in 1..9) {
        result.add(SpaceRectFrac(30 + i, 1f - cX, cY + (i - 1) * sY, cX, sY, 3))
    }
    return result
}

/**
 * Interactive Vintage Gilded Parlor 40-space Atlantic City Monopoly board.
 * Features heirloom walnut & brass framing, emerald velvet felt with angled physical decks,
 * bespoke vector tile art, miniature 3D houses/hotels, pinch-to-zoom & pan, tap-to-inspect
 * deeds, tap-on-board trade selection, metallic tokens, and spring-animated bone-ivory dice.
 */
@Composable
fun MonopolyBoardCanvas(
    state: MonopolyGameState,
    tradeDraft: MonopolyTradeDraft,
    inspectedSpaceIndex: Int?,
    isPersian: Boolean,
    onSpaceTapped: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showRentHeatmap: Boolean = false,
    onToggleRentHeatmap: (() -> Unit)? = null,
    onOpenWealthChart: (() -> Unit)? = null,
) {
    val density = LocalDensity.current
    val haptics = rememberBoardHaptics()

    // Compute which color groups are complete monopolies (for gleaming gold crown pips)
    val completedMonopolies: Set<MonopolyColorGroup> = remember(state.properties) {
        MonopolyColorGroup.entries
            .filter { it.isBuildableStreet() }
            .filter { group ->
                val groupSpaces = MonopolyBoardData.spaces.filter { it.group == group }
                val firstOwner = state.properties[groupSpaces.firstOrNull()?.index]?.ownerId
                firstOwner != null && groupSpaces.all { state.properties[it.index]?.ownerId == firstOwner }
            }
            .toSet()
    }

    // Precompute live rent for owned unmortgaged deeds when Rent Heatmap is active
    val liveRentBySpace: Map<Int, Int> = remember(state.properties, showRentHeatmap) {
        if (!showRentHeatmap) {
            emptyMap()
        } else {
            buildMap {
                for (i in 0 until MonopolyBoardData.BOARD_SIZE) {
                    val prop = state.properties[i] ?: continue
                    if (prop.ownerId != null && !prop.mortgaged) {
                        val rent = MonopolyEngine.calculateRent(state, i, diceTotal = 7)
                        if (rent > 0) put(i, rent)
                    }
                }
            }
        }
    }

    // Subtle pulsing shimmer for active landing tile, trade rings & active player halo
    val pulseTransition = rememberInfiniteTransition(label = "monopoly_board_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    // Smooth hop-by-hop parabolic animation state for the most recently moved player
    val animStep = remember { Animatable(0f) }
    var animatingPlayerId by remember { mutableStateOf<String?>(null) }
    var animPath by remember { mutableStateOf<List<Int>>(emptyList()) }

    LaunchedEffect(state.movementSeq) {
        val movedId = state.movementPlayerId ?: return@LaunchedEffect
        if (state.movementSeq <= 0) return@LaunchedEffect
        val from = state.movementFromSpace
        val to = state.movementToSpace
        if (from == to) return@LaunchedEffect

        val forwardSteps = (to - from).mod(MonopolyBoardData.BOARD_SIZE)
        val path = if (forwardSteps in 1..12) {
            (0..forwardSteps).map { (from + it).mod(MonopolyBoardData.BOARD_SIZE) }
        } else {
            listOf(from, to)
        }
        animatingPlayerId = movedId
        animPath = path
        animStep.snapTo(0f)
        val totalMs = (path.size - 1).coerceAtLeast(1) * 105
        animStep.animateTo(
            targetValue = (path.size - 1).toFloat(),
            animationSpec = tween(durationMillis = totalMs.coerceIn(200, 1080), easing = FastOutSlowInEasing),
        )
        animatingPlayerId = null
        animPath = emptyList()
    }

    // Pinch-to-zoom & pan state
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = modifier.testTag("monopoly_board_canvas"),
        contentAlignment = Alignment.Center,
    ) {
        val availW = (maxWidth - 4.dp).coerceAtLeast(180.dp)
        val availH = (maxHeight - 4.dp).coerceAtLeast(180.dp)
        // Generous wide landscape proportion (~1.24x) so tiles are spacious & readable without wasted void
        val boardH: Dp = availH
        val boardW: Dp = if (availW > availH) {
            minOf(availW, availH * 1.24f)
        } else {
            minOf(availW, availH)
        }
        val aspect = (boardW.value / boardH.value).coerceIn(1f, 1.3f)
        val rects = remember(aspect) {
            buildBoardLayoutFractions(
                cornerUnitsX = if (aspect > 1.08f) 1.50f else 1.64f,
                cornerUnitsY = 1.66f,
            )
        }

        val framePad = 6.dp
        val innerW = (boardW - framePad * 2).coerceAtLeast(120.dp)
        val innerH = (boardH - framePad * 2).coerceAtLeast(120.dp)
        val innerWpx = with(density) { innerW.toPx() }.coerceAtLeast(120f)
        val innerHpx = with(density) { innerH.toPx() }.coerceAtLeast(120f)

        // Heirloom Walnut & Brass Board Frame
        Box(
            modifier = Modifier
                .size(width = boardW, height = boardH)
                .shadow(14.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MonopolyPalette.BoardWoodBevel,
                            MonopolyPalette.BoardWoodMid,
                            MonopolyPalette.BoardWoodOuter,
                        ),
                    ),
                )
                .border(1.8.dp, MonopolyPalette.BrassMid, RoundedCornerShape(14.dp)),
        ) {
            // Ornate Brass Corner Brackets & Rivets on outer walnut frame
            Canvas(modifier = Modifier.fillMaxSize()) {
                with(MonopolyBoardVectorArt) {
                    drawBrassCornerBrackets(
                        width = size.width,
                        height = size.height,
                        armLen = minOf(size.width, size.height) * 0.085f,
                        thickness = 4.5.dp.toPx(),
                    )
                }
            }

            // Inner Board Viewport (clips zoomed/panned content & captures transform + tap gestures)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(framePad)
                    .clip(RoundedCornerShape(8.dp))
                    .clipToBounds()
                    .border(1.dp, MonopolyPalette.BrassDark.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                    .background(MonopolyPalette.BoardCenterFeltDeep)
                    .pointerInput(innerWpx, innerHpx) {
                        detectTransformGestures { _, gesturePan, gestureZoom, _ ->
                            val newZoom = (zoom * gestureZoom).coerceIn(1f, 2.6f)
                            val maxPanX = (innerWpx * (newZoom - 1f)) / 2f
                            val maxPanY = (innerHpx * (newZoom - 1f)) / 2f
                            zoom = newZoom
                            pan = if (newZoom <= 1.01f) {
                                Offset.Zero
                            } else {
                                Offset(
                                    x = (pan.x + gesturePan.x).coerceIn(-maxPanX, maxPanX),
                                    y = (pan.y + gesturePan.y).coerceIn(-maxPanY, maxPanY),
                                )
                            }
                        }
                    }
                    .pointerInput(rects, innerWpx, innerHpx, tradeDraft.open) {
                        detectTapGestures(
                            onDoubleTap = { tapOffset ->
                                if (zoom > 1.08f) {
                                    zoom = 1f
                                    pan = Offset.Zero
                                } else {
                                    val targetZoom = 1.85f
                                    val maxPanX = (innerWpx * (targetZoom - 1f)) / 2f
                                    val maxPanY = (innerHpx * (targetZoom - 1f)) / 2f
                                    val rawPanX = -(tapOffset.x - innerWpx / 2f) * (targetZoom - 1f)
                                    val rawPanY = -(tapOffset.y - innerHpx / 2f) * (targetZoom - 1f)
                                    zoom = targetZoom
                                    pan = Offset(
                                        x = rawPanX.coerceIn(-maxPanX, maxPanX),
                                        y = rawPanY.coerceIn(-maxPanY, maxPanY),
                                    )
                                }
                            },
                            onTap = { tapOffset ->
                                // Accurate inverse transform from viewport tap -> normalized board [0..1]
                                val localX = (tapOffset.x - innerWpx / 2f - pan.x) / zoom + innerWpx / 2f
                                val localY = (tapOffset.y - innerHpx / 2f - pan.y) / zoom + innerHpx / 2f
                                val nx = localX / innerWpx
                                val ny = localY / innerHpx
                                val hit = rects.firstOrNull { r ->
                                    nx >= r.left && nx <= r.left + r.width &&
                                        ny >= r.top && ny <= r.top + r.height
                                }
                                if (hit != null) {
                                    onSpaceTapped(hit.spaceIndex)
                                }
                            },
                        )
                    },
            ) {
                // Zoomable / Pannable Tabletop Layer
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = pan.x
                            translationY = pan.y
                        },
                ) {
                    // 1. Master Canvas Layer: Parlor Felt, Angled Decks, Parchment Tiles, Beveled Bands, 3D Buildings, Vector Art, Ribbons, Glows
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val cFracX = rects[0].width
                        val cFracY = rects[0].height
                        val centerRect = Rect(
                            left = cFracX * w,
                            top = cFracY * h,
                            right = (1f - cFracX) * w,
                            bottom = (1f - cFracY) * h,
                        )

                        with(MonopolyBoardVectorArt) {
                            drawParlorCenterBackdrop(centerRect)

                            for (r in rects) {
                                val x = r.left * w
                                val y = r.top * h
                                val tw = r.width * w
                                val th = r.height * h
                                val tileRect = Rect(x, y, x + tw, y + th)
                                val spec = MonopolyBoardData.space(r.spaceIndex)
                                val prop = state.properties[r.spaceIndex]
                                val owner = state.playerById(prop?.ownerId)
                                val isActiveLanding = state.activePlayer?.position == r.spaceIndex

                                // Warm tactile parchment paper gradient
                                val tileBrush = when {
                                    prop?.mortgaged == true -> Brush.linearGradient(
                                        colors = listOf(
                                            MonopolyPalette.BoardTileMortgaged,
                                            MonopolyPalette.BoardTileParchmentEdge,
                                        ),
                                        start = tileRect.topLeft,
                                        end = tileRect.bottomRight,
                                    )
                                    r.side == 4 -> Brush.linearGradient(
                                        colors = listOf(
                                            MonopolyPalette.BoardTileCornerLight,
                                            MonopolyPalette.BoardTileCorner,
                                        ),
                                        start = tileRect.topLeft,
                                        end = tileRect.bottomRight,
                                    )
                                    else -> Brush.linearGradient(
                                        colors = listOf(
                                            MonopolyPalette.BoardTileParchmentLight,
                                            MonopolyPalette.BoardTileParchment,
                                            MonopolyPalette.BoardTileParchmentEdge,
                                        ),
                                        start = tileRect.topLeft,
                                        end = tileRect.bottomRight,
                                    )
                                }
                                drawRect(brush = tileBrush, topLeft = tileRect.topLeft, size = tileRect.size)

                                // Warm spotlight wash on the active player's current space
                                if (isActiveLanding) {
                                    drawRect(
                                        color = MonopolyPalette.BoardHighlightGlow.copy(alpha = 0.16f + 0.10f * pulseAlpha),
                                        topLeft = tileRect.topLeft,
                                        size = tileRect.size,
                                    )
                                }

                                // Live Rent Heatmap Overlay glow on owned unmortgaged deeds
                                if (showRentHeatmap) {
                                    val heatRent = liveRentBySpace[r.spaceIndex]
                                    if (heatRent != null && heatRent > 0) {
                                        val heatColor = monopolyRentHeatColor(heatRent)
                                        drawRect(
                                            color = heatColor.copy(alpha = 0.34f + 0.12f * pulseAlpha),
                                            topLeft = tileRect.topLeft,
                                            size = tileRect.size,
                                        )
                                        drawRect(
                                            color = heatColor.copy(alpha = 0.90f),
                                            topLeft = Offset(x + 1.2f, y + 1.2f),
                                            size = Size(tw - 2.4f, th - 2.4f),
                                            style = Stroke(width = 2.0f),
                                        )
                                    }
                                }

                                // Subtle inner letterpress paper sheen
                                drawLine(
                                    color = MonopolyPalette.TokenSpecularWhite.copy(alpha = 0.42f),
                                    start = Offset(x + 1f, y + 1f),
                                    end = Offset(x + tw - 1f, y + 1f),
                                    strokeWidth = 0.9f,
                                )

                                // Beveled enamel color band + 3D pitched-roof houses/hotel
                                if (spec.group.isBuildableStreet()) {
                                    val bandColor = monopolyGroupColor(spec.group)
                                    val bandRect = when (r.side) {
                                        0 -> Rect(x, y, x + tw, y + th * 0.27f)
                                        1 -> Rect(x + tw * 0.75f, y, x + tw, y + th)
                                        2 -> Rect(x, y + th * 0.73f, x + tw, y + th)
                                        3 -> Rect(x, y, x + tw * 0.25f, y + th)
                                        else -> Rect(x, y, x + tw, y + th * 0.26f)
                                    }
                                    drawBeveledColorBand(bandRect, bandColor, r.side)
                                    val lvl = prop?.buildingLevel ?: 0
                                    if (lvl > 0) {
                                        drawMiniatureHousesOrHotel(bandRect, lvl, r.side)
                                    }
                                } else {
                                    // Bespoke vector illustration for corners, railroads, utilities, Chance, Chest, taxes
                                    drawSpecialSpaceArt(spec, tileRect, r.side)
                                }

                                // Tapered owner seat pennant ribbon along outer edge + monopoly gold crown pip
                                if (owner != null && r.side != 4) {
                                    val seatCol = MonopolyPalette.seatColor(owner.seatIndex)
                                    val strip = 5.5f
                                    val ribbonRect = when (r.side) {
                                        0 -> Rect(x + 2f, y + th - strip, x + tw - 2f, y + th - 0.8f)
                                        1 -> Rect(x + 0.8f, y + 2f, x + strip, y + th - 2f)
                                        2 -> Rect(x + 2f, y + 0.8f, x + tw - 2f, y + strip)
                                        3 -> Rect(x + tw - strip, y + 2f, x + tw - 0.8f, y + th - 2f)
                                        else -> Rect.Zero
                                    }
                                    drawRoundRect(
                                        color = seatCol,
                                        topLeft = ribbonRect.topLeft,
                                        size = ribbonRect.size,
                                        cornerRadius = CornerRadius(1.8f, 1.8f),
                                    )
                                    if (spec.group in completedMonopolies) {
                                        val pipR = 2.6f
                                        drawCircle(
                                            color = BurnishedGoldBright,
                                            radius = pipR,
                                            center = ribbonRect.center,
                                        )
                                        drawCircle(
                                            color = MonopolyPalette.BoardGridInk,
                                            radius = pipR,
                                            center = ribbonRect.center,
                                            style = Stroke(width = 0.7f),
                                        )
                                    }
                                }

                                // Vintage crimson wax watermark for mortgaged deeds
                                if (prop?.mortgaged == true) {
                                    drawMortgagedWatermark(tileRect)
                                }

                                // Crisp ink tile border
                                drawRect(
                                    color = MonopolyPalette.BoardGridInk.copy(alpha = 0.82f),
                                    topLeft = tileRect.topLeft,
                                    size = tileRect.size,
                                    style = Stroke(width = 1.05f),
                                )

                                // Animated selection / trade / active highlight frame
                                val isOffered = tradeDraft.open && r.spaceIndex in tradeDraft.offerSpaces
                                val isRequested = tradeDraft.open && r.spaceIndex in tradeDraft.requestSpaces
                                val isInspected = inspectedSpaceIndex == r.spaceIndex
                                val ringColor = when {
                                    isOffered -> BurnishedGoldBright.copy(alpha = 0.70f + 0.30f * pulseAlpha)
                                    isRequested -> MonopolyPalette.BoardTradeSelectBlue.copy(alpha = 0.70f + 0.30f * pulseAlpha)
                                    isInspected -> MonopolyPalette.BoardHighlightGlow
                                    isActiveLanding -> MonopolyPalette.BoardFiligreeGold.copy(alpha = 0.65f + 0.35f * pulseAlpha)
                                    else -> null
                                }
                                if (ringColor != null) {
                                    val strokeW = if (isOffered || isRequested || isInspected) 3.2f else 2.2f
                                    drawRect(
                                        color = ringColor,
                                        topLeft = Offset(x + 1.5f, y + 1.5f),
                                        size = Size(tw - 3f, th - 3f),
                                        style = Stroke(width = strokeW),
                                    )
                                }
                            }
                        }
                    }

                    // 2. Crisp Orientation-Aware Typography Overlays (Zero raw emojis)
                    for (r in rects) {
                        val spec = MonopolyBoardData.space(r.spaceIndex)
                        val xDp = innerW * r.left
                        val yDp = innerH * r.top
                        val wDp = innerW * r.width
                        val hDp = innerH * r.height
                        SpaceTileLabel(
                            spec = spec,
                            side = r.side,
                            tileWidthDp = wDp,
                            tileHeightDp = hDp,
                            isOwned = state.properties[r.spaceIndex]?.ownerId != null,
                            doubleGoEnabled = state.config.doubleGoBonusEnabled,
                            isPersian = isPersian,
                            modifier = Modifier
                                .offset(x = xDp, y = yDp)
                                .size(width = wDp, height = hDp),
                        )
                        if (showRentHeatmap) {
                            val heatRent = liveRentBySpace[r.spaceIndex]
                            if (heatRent != null && heatRent > 0) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = xDp, y = yDp)
                                        .size(width = wDp, height = hDp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MonopolyPalette.BoardWoodOuter.copy(alpha = 0.92f),
                                        border = BorderStroke(1.dp, monopolyRentHeatColor(heatRent)),
                                        shadowElevation = 2.dp,
                                    ) {
                                        Text(
                                            text = "$$heatRent",
                                            color = WarmIvoryText,
                                            fontSize = 7.5.sp,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Center Parlor Inlay (Diagonal Lacquer Banner, Jackpot Pill, Spring Dice, Glass Ledger)
                    val cFracX = rects[0].width
                    val cFracY = rects[0].height
                    ParlorCenterInlay(
                        state = state,
                        tradeOpen = tradeDraft.open,
                        isPersian = isPersian,
                        modifier = Modifier
                            .offset(x = innerW * cFracX, y = innerH * cFracY)
                            .size(
                                width = innerW * (1f - cFracX * 2f),
                                height = innerH * (1f - cFracY * 2f),
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    )

                    // 4. Sculpted Metallic Player Tokens (Parabolic Hop + Anti-Overlap Clustering)
                    val activePlayers = state.players.filter { !it.bankrupt }
                    val groupedByPos = activePlayers.groupBy { p ->
                        if (p.id == animatingPlayerId && animPath.isNotEmpty()) -1 else p.position
                    }

                    for (player in activePlayers) {
                        val isAnimating = player.id == animatingPlayerId && animPath.size >= 2
                        val (cxFrac, cyFrac, hopLiftDp) = if (isAnimating) {
                            val stepVal = animStep.value.coerceIn(0f, (animPath.size - 1).toFloat())
                            val seg = stepVal.toInt().coerceAtMost(animPath.size - 2)
                            val frac = stepVal - seg
                            val fromR = rects[animPath[seg]]
                            val toR = rects[animPath[seg + 1]]
                            val ix = fromR.centerX + (toR.centerX - fromR.centerX) * frac
                            val iy = fromR.centerY + (toR.centerY - fromR.centerY) * frac
                            val hop = sin(frac * PI).toFloat() * 9f
                            Triple(ix, iy, hop)
                        } else {
                            val r = rects[player.position.coerceIn(0, 39)]
                            val peers = groupedByPos[player.position].orEmpty()
                            val idxInPeer = peers.indexOfFirst { it.id == player.id }.coerceAtLeast(0)
                            val dx = if (peers.size <= 1) 0f else ((idxInPeer % 2) - 0.5f) * (r.width * 0.34f)
                            val dy = if (peers.size <= 2) 0f else ((idxInPeer / 2) - 0.5f) * (r.height * 0.34f)
                            Triple(r.centerX + dx, r.centerY + dy, 0f)
                        }

                        val tokenSizeDp = (minOf(innerW, innerH) * 0.064f).coerceIn(19.dp, 26.dp)
                        val tokenPx = with(density) { tokenSizeDp.toPx() }
                        val offsetX = (cxFrac * innerWpx - tokenPx / 2f).roundToInt()
                        val offsetY = (cyFrac * innerHpx - tokenPx / 2f - with(density) { hopLiftDp.dp.toPx() }).roundToInt()
                        val isTurn = state.activePlayer?.id == player.id

                        MetallicPlayerToken(
                            seatColor = MonopolyPalette.seatColor(player.seatIndex),
                            symbol = player.tokenEnum().symbol,
                            sizeDp = tokenSizeDp,
                            isActiveTurn = isTurn,
                            isHopping = isAnimating,
                            pulseAlpha = pulseAlpha,
                            modifier = Modifier.offset { IntOffset(offsetX, offsetY) },
                        )
                    }
                }

                // Floating Interactive Board Zoom, Rent Heatmap & Wealth Chart Controls (48dp touch targets)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MonopolyPalette.BoardWoodOuter.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, MonopolyPalette.BrassMid.copy(alpha = 0.78f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = {
                                haptics.blockZoomIn()
                                val next = (zoom + 0.35f).coerceAtMost(2.6f)
                                val maxPanX = (innerWpx * (next - 1f)) / 2f
                                val maxPanY = (innerHpx * (next - 1f)) / 2f
                                zoom = next
                                pan = Offset(
                                    x = pan.x.coerceIn(-maxPanX, maxPanX),
                                    y = pan.y.coerceIn(-maxPanY, maxPanY),
                                )
                            },
                            modifier = Modifier.testTag("monopoly_zoom_in_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = MonopolyStrings.zoomInDesc(isPersian),
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (zoom > 1.04f) {
                            Text(
                                text = "${String.format(Locale.US, "%.1f", zoom)}×",
                                color = WarmIvoryText,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.testTag("monopoly_zoom_scale_label"),
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.blockZoomOut()
                                val next = (zoom - 0.35f).coerceAtLeast(1f)
                                zoom = next
                                if (next <= 1.02f) {
                                    pan = Offset.Zero
                                } else {
                                    val maxPanX = (innerWpx * (next - 1f)) / 2f
                                    val maxPanY = (innerHpx * (next - 1f)) / 2f
                                    pan = Offset(
                                        x = pan.x.coerceIn(-maxPanX, maxPanX),
                                        y = pan.y.coerceIn(-maxPanY, maxPanY),
                                    )
                                }
                            },
                            modifier = Modifier.testTag("monopoly_zoom_out_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = MonopolyStrings.zoomOutDesc(isPersian),
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (zoom > 1.04f || pan != Offset.Zero) {
                            IconButton(
                                onClick = {
                                    haptics.blockZoomOut()
                                    zoom = 1f
                                    pan = Offset.Zero
                                },
                                modifier = Modifier.testTag("monopoly_zoom_reset_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CenterFocusStrong,
                                    contentDescription = MonopolyStrings.zoomResetDesc(isPersian),
                                    tint = WarmIvoryText,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (onToggleRentHeatmap != null) {
                            HorizontalDivider(
                                modifier = Modifier.widthIn(max = 28.dp),
                                color = MonopolyPalette.BrassDark.copy(alpha = 0.55f),
                            )
                            IconButton(
                                onClick = {
                                    haptics.cardTap()
                                    onToggleRentHeatmap()
                                },
                                modifier = Modifier.testTag("monopoly_heatmap_toggle_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Whatshot,
                                    contentDescription = MonopolyStrings.heatmapToggleDesc(isPersian),
                                    tint = if (showRentHeatmap) MonopolyPalette.HeatmapLethal else BurnishedGold,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        if (onOpenWealthChart != null) {
                            IconButton(
                                onClick = {
                                    haptics.cardTap()
                                    onOpenWealthChart()
                                },
                                modifier = Modifier.testTag("monopoly_wealth_chart_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Leaderboard,
                                    contentDescription = MonopolyStrings.wealthChartBtnDesc(isPersian),
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // Compact Rent Heatmap Legend Chip (bottom-end when heatmap is active)
                if (showRentHeatmap) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MonopolyPalette.BoardWoodOuter.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, MonopolyPalette.BrassMid.copy(alpha = 0.72f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .testTag("monopoly_heatmap_legend"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = MonopolyStrings.heatmapLegendTitle(isPersian),
                                color = BurnishedGoldBright,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Text(
                                text = MonopolyStrings.heatmapLowLabel(isPersian),
                                color = WarmIvoryText,
                                fontSize = 8.5.sp,
                            )
                            listOf(
                                MonopolyPalette.HeatmapLow,
                                MonopolyPalette.HeatmapModerate,
                                MonopolyPalette.HeatmapHigh,
                                MonopolyPalette.HeatmapLethal,
                            ).forEach { dotColor ->
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(dotColor),
                                )
                            }
                            Text(
                                text = MonopolyStrings.heatmapHighLabel(isPersian),
                                color = WarmIvoryText,
                                fontSize = 8.5.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

fun monopolyRentHeatColor(rent: Int): Color = when {
    rent >= 500 -> MonopolyPalette.HeatmapLethal
    rent >= 200 -> MonopolyPalette.HeatmapHigh
    rent >= 50 -> MonopolyPalette.HeatmapModerate
    else -> MonopolyPalette.HeatmapLow
}

@Composable
private fun MetallicPlayerToken(
    seatColor: Color,
    symbol: String,
    sizeDp: Dp,
    isActiveTurn: Boolean,
    isHopping: Boolean,
    pulseAlpha: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(sizeDp + 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Active turn animated golden halo ring
        if (isActiveTurn) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = BurnishedGoldBright.copy(alpha = 0.35f + 0.45f * pulseAlpha),
                    radius = size.minDimension * 0.48f,
                    style = Stroke(width = 2.2f),
                )
            }
        }

        // Sculpted metallic medallion body
        Box(
            modifier = Modifier
                .size(sizeDp)
                .shadow(if (isHopping) 8.dp else if (isActiveTurn) 5.dp else 2.5.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MonopolyPalette.TokenSpecularWhite.copy(alpha = 0.36f),
                            seatColor,
                            MonopolyPalette.TokenShadowInk.copy(alpha = 0.38f),
                        ),
                        center = Offset(0f, 0f),
                    ),
                )
                .background(seatColor.copy(alpha = 0.80f))
                .border(
                    width = if (isActiveTurn) 1.8.dp else 1.1.dp,
                    color = if (isActiveTurn) BurnishedGoldBright else MonopolyPalette.BrassHighlight,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Subtle upper specular shine highlight
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawOval(
                    color = MonopolyPalette.TokenSpecularWhite.copy(alpha = 0.28f),
                    topLeft = Offset(size.width * 0.18f, size.height * 0.08f),
                    size = Size(size.width * 0.64f, size.height * 0.32f),
                )
            }
            Text(
                text = symbol,
                fontSize = (sizeDp.value * 0.50f).sp,
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SpaceTileLabel(
    spec: MonopolySpaceSpec,
    side: Int,
    tileWidthDp: Dp,
    tileHeightDp: Dp,
    isOwned: Boolean,
    doubleGoEnabled: Boolean,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    // Special Corner Typography aligned around bespoke vector illustrations
    if (side == 4) {
        CornerSpaceLabel(
            spec = spec,
            tileWidthDp = tileWidthDp,
            doubleGoEnabled = doubleGoEnabled,
            isPersian = isPersian,
            modifier = modifier,
        )
        return
    }

    val isStreet = spec.group.isBuildableStreet()
    val ownerPad = if (isOwned) 3.5.dp else 1.dp

    val padTop = when {
        side == 0 && isStreet -> tileHeightDp * 0.29f
        side == 0 && !isStreet -> tileHeightDp * 0.50f // Vector icon occupies top half
        side == 2 -> ownerPad
        else -> 1.dp
    }
    val padBottom = when {
        side == 2 && isStreet -> tileHeightDp * 0.29f
        side == 2 && !isStreet -> tileHeightDp * 0.50f // Vector icon occupies bottom half
        side == 0 -> ownerPad
        else -> 1.dp
    }
    val padStart = when {
        side == 3 && isStreet -> tileWidthDp * 0.27f
        side == 3 && !isStreet -> tileWidthDp * 0.40f // Vector icon occupies left side
        side == 1 -> ownerPad
        else -> 1.dp
    }
    val padEnd = when {
        side == 1 && isStreet -> tileWidthDp * 0.27f
        side == 1 && !isStreet -> tileWidthDp * 0.40f // Vector icon occupies right side
        side == 3 -> ownerPad
        else -> 1.dp
    }

    val isVerticalTrack = side == 1 || side == 3
    val nameFontSp = if (isVerticalTrack) {
        (tileHeightDp.value * 0.27f).coerceIn(5.6f, 7.6f)
    } else {
        (tileWidthDp.value * 0.205f).coerceIn(5.4f, 7.5f)
    }
    val priceFontSp = (nameFontSp * 0.88f).coerceIn(5.0f, 6.8f)

    val titleColor = when (spec.type) {
        MonopolySpaceType.INCOME_TAX, MonopolySpaceType.LUXURY_TAX -> MonopolyPalette.TaxCrimson
        MonopolySpaceType.CHANCE -> MonopolyPalette.ChanceAmber
        MonopolySpaceType.COMMUNITY_CHEST -> MonopolyPalette.CommunityChestTeal
        else -> EspressoText
    }

    Column(
        modifier = modifier.padding(start = padStart, end = padEnd, top = padTop, bottom = padBottom),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = spec.shortName(isPersian),
            color = titleColor,
            fontSize = nameFontSp.sp,
            lineHeight = (nameFontSp * 1.08f).sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = if (isVerticalTrack) 1 else 2,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
        )
        if (spec.isBuyable) {
            Text(
                text = "$${spec.price}",
                color = EspressoText.copy(alpha = 0.82f),
                fontSize = priceFontSp.sp,
                lineHeight = (priceFontSp * 1.05f).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
            )
        } else if (spec.taxAmount > 0) {
            Text(
                text = "-$${spec.taxAmount}",
                color = MonopolyPalette.TaxCrimson,
                fontSize = priceFontSp.sp,
                lineHeight = (priceFontSp * 1.05f).sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
            )
        }
    }
}

@Composable
private fun CornerSpaceLabel(
    spec: MonopolySpaceSpec,
    tileWidthDp: Dp,
    doubleGoEnabled: Boolean,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    val bigSp = (tileWidthDp.value * 0.21f).coerceIn(7.5f, 11.5f)
    val subSp = (tileWidthDp.value * 0.13f).coerceIn(5.2f, 7.2f)
    val noPad = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))

    when (spec.type) {
        MonopolySpaceType.GO -> {
            Column(
                modifier = modifier.padding(top = 3.dp, bottom = 10.dp, start = 2.dp, end = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top,
            ) {
                Text(
                    text = if (isPersian) "شروع" else "GO",
                    color = MonopolyPalette.GoEmerald,
                    fontSize = (bigSp * 1.15f).sp,
                    fontWeight = FontWeight.Black,
                    style = noPad,
                    maxLines = 1,
                )
                Text(
                    text = if (doubleGoEnabled) "+$200/$400" else "+$200",
                    color = EspressoText.copy(alpha = 0.85f),
                    fontSize = subSp.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = noPad,
                    maxLines = 1,
                )
            }
        }
        MonopolySpaceType.JAIL -> {
            // Keep the top-right copper jail cell completely clear; place "VISITING" along bottom edge
            Box(
                modifier = modifier.padding(horizontal = 2.dp, vertical = 2.dp),
            ) {
                Text(
                    text = if (isPersian) "ملاقات" else "VISITING",
                    color = MonopolyPalette.JailIron,
                    fontSize = subSp.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = noPad,
                    maxLines = 1,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
        MonopolySpaceType.FREE_PARKING -> {
            // Vintage roadster art occupies top half; crisp label sits cleanly at bottom
            Column(
                modifier = modifier.padding(bottom = 3.dp, start = 2.dp, end = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = if (isPersian) "پارکینگ\nآزاد" else "FREE\nPARKING",
                    color = EspressoText,
                    fontSize = subSp.sp,
                    lineHeight = (subSp * 1.12f).sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    style = noPad,
                    maxLines = 2,
                )
            }
        }
        MonopolySpaceType.GO_TO_JAIL -> {
            // Constable shield occupies top half; crisp label sits cleanly at bottom
            Column(
                modifier = modifier.padding(bottom = 3.dp, start = 2.dp, end = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = if (isPersian) "برو به\nزندان" else "GO TO\nJAIL",
                    color = MonopolyPalette.TaxCrimson,
                    fontSize = subSp.sp,
                    lineHeight = (subSp * 1.12f).sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    style = noPad,
                    maxLines = 2,
                )
            }
        }
        else -> Unit
    }
}

@Composable
private fun ParlorCenterInlay(
    state: MonopolyGameState,
    tradeOpen: Boolean,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    // Spring tumble animation whenever dice are rolled
    val rollAnim = remember { Animatable(0f) }
    LaunchedEffect(state.lastRollSeq) {
        if (state.lastRollSeq > 0) {
            rollAnim.snapTo(1f)
            rollAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    Box(modifier = modifier) {
        // Top-right: Free Parking Jackpot badge (leaves top-left clear for physical Community Chest deck)
        if (state.config.freeParkingJackpotEnabled) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MonopolyPalette.BoardWoodOuter.copy(alpha = 0.82f),
                border = BorderStroke(1.2.dp, BurnishedGoldBright),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .testTag("monopoly_board_jackpot_pill"),
            ) {
                Text(
                    text = MonopolyStrings.freeParkingPot(isPersian, state.freeParkingPot),
                    color = BurnishedGoldBright,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp),
                )
            }
        }

        // Centerpiece: Iconic Crimson & Gold Lacquer Diagonal Ribbon + Animated 3D Dice
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Iconic Crimson Lacquer MONOPOLY Crest Banner
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MonopolyPalette.BannerLacquerStart,
                border = BorderStroke(1.6.dp, MonopolyPalette.BrassHighlight),
                shadowElevation = 6.dp,
                modifier = Modifier.rotate(if (isPersian) 0f else -6f),
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MonopolyPalette.BannerLacquerEnd,
                                    MonopolyPalette.BannerLacquerStart,
                                    MonopolyPalette.BannerLacquerEnd,
                                ),
                            ),
                        )
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (isPersian) "مونوپولی کلاسیک" else "MONOPOLY",
                        color = WarmIvoryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (isPersian) 0.sp else 2.2.sp,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text = if (tradeOpen) {
                    MonopolyStrings.tradeHint(isPersian)
                } else {
                    MonopolyStrings.subtitle(isPersian)
                },
                color = if (tradeOpen) BurnishedGoldBright else MonopolyPalette.BrassHighlight.copy(alpha = 0.85f),
                fontSize = 7.8.sp,
                fontWeight = if (tradeOpen) FontWeight.Bold else FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 185.dp),
            )

            Spacer(Modifier.height(6.dp))

            // Animated Bone-Ivory Dice Pair
            val tumble = rollAnim.value
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GildedDieFace(
                    value = state.lastDie1,
                    sizeDp = 30.dp,
                    modifier = Modifier.graphicsLayer {
                        rotationZ = -8f + tumble * 145f
                        val s = 1f + tumble * 0.24f
                        scaleX = s
                        scaleY = s
                        translationY = -tumble * 10f
                    },
                )
                GildedDieFace(
                    value = state.lastDie2,
                    sizeDp = 30.dp,
                    modifier = Modifier.graphicsLayer {
                        rotationZ = 7f - tumble * 165f
                        val s = 1f + tumble * 0.24f
                        scaleX = s
                        scaleY = s
                        translationY = -tumble * 12f
                    },
                )
            }
        }

        // Bottom-left: Subtle Frosted Velvet Event Ticker (leaves bottom-right clear for physical Chance deck)
        val lastLog = state.logs.lastOrNull()?.text(isPersian).orEmpty()
        if (lastLog.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MonopolyPalette.BoardFeltVignette.copy(alpha = 0.72f),
                border = BorderStroke(0.8.dp, MonopolyPalette.BoardFiligreeGold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp)
                    .fillMaxWidth(0.64f),
            ) {
                Text(
                    text = lastLog,
                    color = WarmIvoryText.copy(alpha = 0.90f),
                    fontSize = 7.8.sp,
                    lineHeight = 9.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp),
                )
            }
        }
    }
}

@Composable
fun GildedDieFace(
    value: Int,
    sizeDp: Dp = 32.dp,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = MonopolyPalette.DiceIvory,
        border = BorderStroke(1.3.dp, BurnishedGold),
        shadowElevation = 5.dp,
        modifier = modifier.size(sizeDp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Soft 3D bone-ivory gradient & recessed bevel
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(MonopolyPalette.DiceIvory, MonopolyPalette.DiceIvoryShade),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
            val pad = size.minDimension * 0.14f
            val inner = size.minDimension - pad * 2f
            val pipR = inner * (if (value == 1) 0.17f else 0.125f)
            val lo = pad + inner * 0.22f
            val mid = pad + inner * 0.5f
            val hi = pad + inner * 0.78f
            val pips = when (value.coerceIn(1, 6)) {
                1 -> listOf(Offset(mid, mid))
                2 -> listOf(Offset(lo, lo), Offset(hi, hi))
                3 -> listOf(Offset(lo, lo), Offset(mid, mid), Offset(hi, hi))
                4 -> listOf(Offset(lo, lo), Offset(hi, lo), Offset(lo, hi), Offset(hi, hi))
                5 -> listOf(Offset(lo, lo), Offset(hi, lo), Offset(mid, mid), Offset(lo, hi), Offset(hi, hi))
                else -> listOf(
                    Offset(lo, lo), Offset(hi, lo),
                    Offset(lo, mid), Offset(hi, mid),
                    Offset(lo, hi), Offset(hi, hi),
                )
            }
            val pipColor = if (value == 1) MonopolyPalette.DiceAceCrimson else MonopolyPalette.DicePipInk
            for (pt in pips) {
                drawCircle(color = pipColor, radius = pipR, center = pt)
                drawCircle(
                    color = MonopolyPalette.TokenSpecularWhite.copy(alpha = 0.24f),
                    radius = pipR * 0.34f,
                    center = Offset(pt.x - pipR * 0.25f, pt.y - pipR * 0.25f),
                )
            }
        }
    }
}
