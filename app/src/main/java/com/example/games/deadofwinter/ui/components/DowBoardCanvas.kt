package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowMainObjectiveEvaluation
import com.example.games.deadofwinter.model.DowObjectiveDef
import com.example.games.deadofwinter.model.DowLocationDef
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.math.max
import kotlin.math.min

private const val BOARD_W = 1600f
private const val BOARD_H = 1000f

private data class Slot(val x: Float, val y: Float, val w: Float, val h: Float) {
    val centerX: Float get() = x + w / 2f
    val centerY: Float get() = y + h / 2f
}

private val locationSlots: Map<String, Slot> = mapOf(
    DowBoard.GROCERY to Slot(56f, 64f, 304f, 224f),
    DowBoard.SCHOOL to Slot(648f, 64f, 304f, 224f),
    DowBoard.GAS to Slot(1240f, 64f, 304f, 224f),
    DowBoard.POLICE to Slot(56f, 712f, 304f, 224f),
    DowBoard.HOSPITAL to Slot(648f, 712f, 304f, 224f),
    DowBoard.LIBRARY to Slot(1240f, 712f, 304f, 224f),
    DowBoard.RAXXON to Slot(56f, 344f, 304f, 156f),
    DowBoard.BANDIT_HIDEOUT to Slot(1240f, 344f, 304f, 156f),
    DowBoard.GRAVEYARD to Slot(56f, 516f, 304f, 156f),
    DowBoard.LONE_WOLF_DEN to Slot(1240f, 516f, 304f, 156f),
)

private val colonySlot = Slot(496f, 296f, 608f, 400f)

// Short landscape phones get a two-column town plan; all six locations and the colony
// are kept inside a safe vertical band so the board can fill the screen without losing them.
private val wideLocationSlots: Map<String, Slot> = mapOf(
    DowBoard.GROCERY to Slot(40f, 238f, 300f, 154f),
    DowBoard.SCHOOL to Slot(40f, 400f, 300f, 154f),
    DowBoard.GAS to Slot(40f, 562f, 300f, 154f),
    DowBoard.POLICE to Slot(1260f, 238f, 300f, 154f),
    DowBoard.HOSPITAL to Slot(1260f, 400f, 300f, 154f),
    DowBoard.LIBRARY to Slot(1260f, 562f, 300f, 154f),
)

private val wideColonySlot = Slot(520f, 294f, 560f, 388f)
private val wideModuleRail = Slot(520f, 694f, 560f, 54f)

@Composable
fun DowBoardCanvas(
    state: DowGameState,
    strings: DowStrings,
    selectedSurvivorId: String?,
    selectedLocationId: String?,
    onLocationTap: (String) -> Unit,
    onSurvivorTap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier.fillMaxSize().clipToBounds().testTag("dead_of_winter_board"),
    ) {
        val pxW = constraints.maxWidth.toFloat()
        val pxH = constraints.maxHeight.toFloat()
        val density = LocalDensity.current.density
        val boardPxW = BOARD_W * density
        val boardPxH = BOARD_H * density
        val baseScale = remember(constraints.maxWidth, constraints.maxHeight, density) {
            (min(pxW / boardPxW, pxH / boardPxH) * 0.985f).coerceIn(0.12f, 0.92f)
        }
        val wideLayout = pxW / pxH > 2.0f
        val slots = if (wideLayout) wideLocationSlots else locationSlots
        val activeColonySlot = if (wideLayout) wideColonySlot else colonySlot
        val initialZoom = remember(constraints.maxWidth, constraints.maxHeight, baseScale) {
            if (pxW <= 1f || pxH <= 1f) {
                1f
            } else {
                if (wideLayout) {
                    val cover = max(pxW / (boardPxW * baseScale), pxH / (boardPxH * baseScale))
                    val contentFit = pxH / (580f * density * baseScale)
                    min(cover, contentFit).coerceAtMost(3.2f)
                } else if (pxH <= pxW) {
                    1f
                } else {
                    val cover = max(pxW / (boardPxW * baseScale), pxH / (boardPxH * baseScale))
                    val colonyFit = pxW / ((colonySlot.w + 36f) * density * baseScale)
                    val framed = min(cover, colonyFit).coerceAtMost(3.2f)
                    if (framed > 1.45f) framed else 1f
                }
            }
        }
        var zoomFactor by remember(constraints.maxWidth, constraints.maxHeight) { mutableFloatStateOf(initialZoom) }
        var pan by remember(constraints.maxWidth, constraints.maxHeight) { mutableStateOf(Offset.Zero) }

        fun clampPan(candidate: Offset, zoom: Float = zoomFactor): Offset {
            if (pxW <= 1f || pxH <= 1f) return candidate
            val renderedW = boardPxW * baseScale * zoom
            val renderedH = boardPxH * baseScale * zoom
            val maxX = max(0f, (renderedW - pxW) * 0.5f) + 24f
            val maxY = max(0f, (renderedH - pxH) * 0.5f) + 24f
            return Offset(candidate.x.coerceIn(-maxX, maxX), candidate.y.coerceIn(-maxY, maxY))
        }

        fun focus(locationId: String) {
            val slot = slots[locationId] ?: if (locationId == DowBoard.COLONY_ID) activeColonySlot else return
            val targetZoom = max(zoomFactor, if (wideLayout) 2.45f else 1.7f).coerceAtMost(3.2f)
            val effectiveScale = baseScale * targetZoom
            val center = Offset(
                (slot.centerX / BOARD_W - 0.5f) * boardPxW * effectiveScale,
                (slot.centerY / BOARD_H - 0.5f) * boardPxH * effectiveScale,
            )
            val targetPan = clampPan(Offset(-center.x, -center.y), targetZoom)
            scope.launch {
                zoomFactor = targetZoom
                val start = pan
                repeat(12) { index ->
                    val t = (index + 1f) / 12f
                    pan = Offset(
                        start.x + (targetPan.x - start.x) * t,
                        start.y + (targetPan.y - start.y) * t,
                    )
                    delay(14)
                }
                pan = targetPan
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, panChange, zoomChange, _ ->
                        val old = zoomFactor
                        zoomFactor = (zoomFactor * zoomChange).coerceIn(1f, 3.4f)
                        val effective = zoomFactor / old
                        val center = Offset(size.width / 2f, size.height / 2f)
                        pan = clampPan((pan - (centroid - center)) * effective + (centroid - center) + panChange)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = {
                        zoomFactor = 1f
                        pan = Offset.Zero
                    })
                },
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .requiredSize(BOARD_W.dp, BOARD_H.dp)
                    .graphicsLayer {
                        val scale = baseScale * zoomFactor
                        scaleX = scale
                        scaleY = scale
                        translationX = pan.x
                        translationY = pan.y
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    },
            ) {
                FrozenTownTable()
                state.locations.keys
                    .filter { it in slots }
                    .forEach { locationId ->
                        val slot = slots.getValue(locationId)
                        val location = DowContent.locationById(locationId) ?: return@forEach
                        val survivors = state.survivorsAt(locationId)
                        LocationPaperCard(
                            state = state,
                            location = location,
                            survivors = survivors,
                            selected = selectedLocationId == locationId,
                            selectedSurvivorId = selectedSurvivorId,
                            strings = strings,
                            onClick = {
                                focus(locationId)
                                onLocationTap(locationId)
                            },
                            onSurvivorTap = onSurvivorTap,
                            modifier = Modifier.offset(slot.x.dp, slot.y.dp).size(slot.w.dp, slot.h.dp),
                            compactCard = wideLayout,
                        )
                    }
                ColonyBlueprint(
                    state = state,
                    strings = strings,
                    selected = selectedLocationId == DowBoard.COLONY_ID,
                    selectedSurvivorId = selectedSurvivorId,
                    onClick = {
                        focus(DowBoard.COLONY_ID)
                        onLocationTap(DowBoard.COLONY_ID)
                    },
                    onSurvivorTap = onSurvivorTap,
                    modifier = Modifier.offset(activeColonySlot.x.dp, activeColonySlot.y.dp).size(activeColonySlot.w.dp, activeColonySlot.h.dp),
                )
                if (wideLayout) {
                    WideModuleRail(
                        state = state,
                        strings = strings,
                        selectedLocationId = selectedLocationId,
                        onClick = onLocationTap,
                        modifier = Modifier.offset(wideModuleRail.x.dp, wideModuleRail.y.dp).size(wideModuleRail.w.dp, wideModuleRail.h.dp),
                    )
                }
            }

            Column(
                modifier = if (wideLayout) {
                    Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)
                } else {
                    Modifier.align(Alignment.BottomEnd).padding(10.dp)
                },
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                BoardZoomButton("+") { zoomFactor = (zoomFactor * 1.25f).coerceAtMost(3.4f) }
                BoardZoomButton("−") {
                    zoomFactor = (zoomFactor / 1.25f).coerceAtLeast(1f)
                    pan = clampPan(pan)
                }
                BoardZoomButton(strings.t("FIT", "کامل")) {
                    zoomFactor = 1f
                    pan = Offset.Zero
                }
            }
            if (!wideLayout) {
                Text(
                    strings.t(
                        "Tap a place to focus · pinch to zoom · double-tap to reset",
                        "برای تمرکز روی یک مکان ضربه بزنید · برای بزرگ‌نمایی دور انگشت را باز کنید · دوبار ضربه برای بازنشانی",
                    ),
                    color = DowTokens.Bone.copy(alpha = 0.55f),
                    fontSize = 9.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .background(DowTokens.Table.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun BoardZoomButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .shadow(3.dp, CircleShape)
            .clip(CircleShape)
            .background(DowTokens.ParchmentWarm.copy(alpha = 0.9f))
            .border(1.dp, DowTokens.Ink.copy(alpha = 0.6f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = DowTokens.Ink, fontWeight = FontWeight.Black, fontSize = 9.sp)
    }
}

@Composable
private fun FrozenTownTable() {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val rnd = Random(1954)

        // ——— Dark table beneath the map sheet ———
        drawRect(Color(0xFF0C0A08))
        for (i in 0..13) {
            val y = h * i / 13f
            drawLine(Color(0xFF17110D), Offset(0f, y), Offset(w, y), 9f)
            drawLine(Color(0xFF2B1F17).copy(alpha = 0.5f), Offset(0f, y + 3f), Offset(w, y + 3f), 2f)
        }
        repeat(120) { i ->
            val x = ((i * 199 + 37) % 1000) / 1000f * w
            val y = ((i * 83 + 11) % 1000) / 1000f * h
            drawLine(Color(0xFF2B1E16).copy(alpha = 0.45f), Offset(x, y), Offset(x + 8f + (i % 6) * 10f, y + (i % 3) - 1f), 1.2f)
        }

        // ——— Deckled map sheet ———
        val left = 26f
        val top = 22f
        val right = w - 26f
        val bottom = h - 24f
        val paperPath = Path().apply {
            val steps = 28
            moveTo(left, top)
            for (i in 1..steps) lineTo(left + (right - left) * i / steps, top + (rnd.nextFloat() - 0.5f) * 7f)
            for (i in 1..steps) lineTo(right + (rnd.nextFloat() - 0.5f) * 7f, top + (bottom - top) * i / steps)
            for (i in 1..steps) lineTo(right - (right - left) * i / steps, bottom + (rnd.nextFloat() - 0.5f) * 7f)
            for (i in 1..steps) lineTo(left + (rnd.nextFloat() - 0.5f) * 7f, bottom - (bottom - top) * i / steps)
            close()
        }
        drawPath(
            paperPath,
            Brush.linearGradient(
                0f to Color(0xFF899691),
                0.45f to Color(0xFF7A8884),
                1f to Color(0xFF697773),
                start = Offset(left, top),
                end = Offset(right, bottom),
            ),
        )
        repeat(260) { i ->
            val x = left + (((i * 97 + 31) % 997) / 997f) * (right - left)
            val y = top + (((i * 53 + 17) % 991) / 991f) * (bottom - top)
            drawCircle(Color.White.copy(alpha = 0.045f), 0.7f + (i % 3) * 0.7f, Offset(x, y))
            if (i % 19 == 0) drawCircle(Color(0xFF465450).copy(alpha = 0.05f), 7f + (i % 4) * 6f, Offset(x, y))
        }
        // Fold lines and a worn printed border.
        drawLine(Color(0xFF3E4C4A).copy(alpha = 0.12f), Offset(w * 0.5f, top), Offset(w * 0.5f, bottom), 2.2f)
        drawLine(Color(0xFF3E4C4A).copy(alpha = 0.10f), Offset(left, h * 0.5f), Offset(right, h * 0.5f), 2.2f)
        drawPath(paperPath, Color(0xFF27332F).copy(alpha = 0.72f), style = Stroke(3f))

        // ——— Quiet printed street grid ———
        val majorX = listOf(0.135f, 0.31f, 0.5f, 0.69f, 0.865f).map { left + it * (right - left) }
        val majorY = listOf(0.17f, 0.345f, 0.52f, 0.695f, 0.865f).map { top + it * (bottom - top) }
        fun road(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, alpha: Float) {
            drawLine(Color(0xFF44514E).copy(alpha = alpha * 0.7f), Offset(x1, y1), Offset(x2, y2), width + 4f)
            drawLine(Color(0xFFB3BFB8).copy(alpha = alpha), Offset(x1, y1), Offset(x2, y2), width)
        }
        majorX.forEach { x -> road(x, top, x, bottom, 15f, 0.22f) }
        majorY.forEach { y -> road(left, y, right, y, 15f, 0.22f) }
        (1..8).forEach { i ->
            val x = left + i * (right - left) / 9f
            road(x, top, x, bottom, 4f, 0.08f)
        }
        (1..6).forEach { i ->
            val y = top + i * (bottom - top) / 7f
            road(left, y, right, y, 4f, 0.08f)
        }

        // Sparse, low-contrast rooftops between the vignettes.
        val roofColors = listOf(Color(0xFF5C665F), Color(0xFF6A6557), Color(0xFF525D59), Color(0xFF716B5D))
        for (gx in 0 until 10) {
            for (gy in 0 until 8) {
                val cx = left + (gx + 0.5f) * (right - left) / 10f
                val cy = top + (gy + 0.5f) * (bottom - top) / 8f
                if (cx in 360f..1250f && (cy < 310f || cy > 690f)) continue
                if (cx in 360f..500f || cx in 1100f..1250f) continue
                if (rnd.nextFloat() < 0.35f) continue
                val bw = 20f + rnd.nextFloat() * 26f
                val bh = 14f + rnd.nextFloat() * 18f
                drawRect(Color(0xFF34413D).copy(alpha = 0.16f), Offset(cx - bw / 2f + 2f, cy - bh / 2f + 3f), Size(bw, bh))
                drawRect(roofColors[rnd.nextInt(roofColors.size)].copy(alpha = 0.55f), Offset(cx - bw / 2f, cy - bh / 2f), Size(bw, bh))
                drawLine(Color(0xFFD5DDD5).copy(alpha = 0.16f), Offset(cx - bw / 2f, cy - bh / 2f + 1.5f), Offset(cx + bw / 2f, cy - bh / 2f + 1.5f), 1f)
            }
        }

        // ——— Vignette helpers ———
        fun pine(x: Float, y: Float, scale: Float) {
            val green = Color(0xFF46564E).copy(alpha = 0.72f)
            repeat(3) { layer ->
                val ly = y - layer * 7f * scale
                val half = (10f - layer * 2.4f) * scale
                drawPath(
                    Path().apply {
                        moveTo(x, ly - 15f * scale)
                        lineTo(x - half, ly)
                        lineTo(x + half, ly)
                        close()
                    },
                    green,
                )
            }
            drawRect(Color(0xFF3A423C).copy(alpha = 0.9f), Offset(x - 1.5f * scale, y - 1f), Size(3f * scale, 6f * scale))
        }
        fun house(x: Float, y: Float, s: Float) {
            val bw = 58f * s
            val bh = 42f * s
            drawRect(Color(0xFF3D4A45).copy(alpha = 0.22f), Offset(x + 3f, y + 4f), Size(bw, bh))
            drawRect(Color(0xFF6F6654), Offset(x, y), Size(bw, bh))
            drawPath(
                Path().apply {
                    moveTo(x - 6f, y)
                    lineTo(x + bw / 2f, y - 31f * s)
                    lineTo(x + bw + 6f, y)
                    close()
                },
                Color(0xFF495550),
            )
            drawLine(Color(0xFFD9E1D9).copy(alpha = 0.5f), Offset(x - 5f, y - 1f), Offset(x + bw / 2f, y - 30f * s), 2.4f)
            drawLine(Color(0xFFD9E1D9).copy(alpha = 0.42f), Offset(x + bw + 5f, y - 1f), Offset(x + bw / 2f, y - 30f * s), 2.4f)
            drawRect(Color(0xFFC9A34A).copy(alpha = 0.7f), Offset(x + bw * 0.17f, y + bh * 0.38f), Size(10f * s, 12f * s))
            drawRect(Color(0xFFC9A34A).copy(alpha = 0.55f), Offset(x + bw * 0.58f, y + bh * 0.38f), Size(10f * s, 12f * s))
            drawRect(Color(0xFF47413A).copy(alpha = 0.85f), Offset(x + bw * 0.42f, y + bh * 0.42f), Size(10f * s, bh * 0.58f))
        }
        fun cross(x: Float, y: Float, s: Float) {
            drawRect(Color(0xFF4A5450).copy(alpha = 0.72f), Offset(x - 1.4f * s, y - 12f * s), Size(2.8f * s, 17f * s))
            drawRect(Color(0xFF4A5450).copy(alpha = 0.72f), Offset(x - 5f * s, y - 7f * s), Size(10f * s, 2.6f * s))
        }

        // ——— Top-left: frozen pond park ———
        drawOval(Color(0xFFB9C4BC).copy(alpha = 0.42f), Offset(366f, 82f), Size(270f, 190f))
        drawOval(Color(0xFF6F8D94).copy(alpha = 0.58f), Offset(412f, 130f), Size(170f, 86f))
        drawOval(Color(0xFFD7E4E1).copy(alpha = 0.30f), Offset(430f, 140f), Size(132f, 58f))
        drawLine(Color(0xFFE4EDE8).copy(alpha = 0.35f), Offset(456f, 166f), Offset(512f, 184f), 1.6f)
        drawLine(Color(0xFFE4EDE8).copy(alpha = 0.28f), Offset(512f, 184f), Offset(548f, 170f), 1.6f)
        listOf(380f to 104f, 410f to 92f, 616f to 108f, 632f to 154f, 390f to 240f, 430f to 258f, 610f to 246f, 574f to 88f).forEach { (x, y) -> pine(x, y, 0.8f + ((x + y) % 5) / 12f) }
        drawPath(
            Path().apply {
                moveTo(392f, 262f)
                cubicTo(450f, 238f, 470f, 216f, 510f, 216f)
                cubicTo(556f, 216f, 584f, 246f, 636f, 222f)
            },
            Color(0xFFD3DCD4).copy(alpha = 0.35f),
            style = Stroke(9f),
        )

        // ——— Top-right: rail depot and water tower ———
        drawRect(Color(0xFFAEB9B0).copy(alpha = 0.30f), Offset(956f, 78f), Size(292f, 196f))
        drawLine(Color(0xFF3F4A47).copy(alpha = 0.55f), Offset(956f, 248f), Offset(1248f, 124f), 4f)
        drawLine(Color(0xFF3F4A47).copy(alpha = 0.55f), Offset(956f, 258f), Offset(1248f, 134f), 4f)
        repeat(18) { i ->
            val t = i / 17f
            val x = 962f + 276f * t
            val y = 248f - 118f * t
            drawLine(Color(0xFF394440).copy(alpha = 0.5f), Offset(x, y - 6f), Offset(x + 11f, y + 5f), 2f)
        }
        drawRect(Color(0xFF4C4840), Offset(1024f, 106f), Size(96f, 54f))
        drawPath(Path().apply { moveTo(1016f, 108f); lineTo(1072f, 76f); lineTo(1128f, 108f); close() }, Color(0xFF3A4642))
        drawLine(Color(0xFFE0E8DF).copy(alpha = 0.45f), Offset(1018f, 106f), Offset(1072f, 78f), 2f)
        drawRect(Color(0xFFC9A34A).copy(alpha = 0.6f), Offset(1038f, 124f), Size(13f, 16f))
        drawRect(Color(0xFFC9A34A).copy(alpha = 0.5f), Offset(1090f, 124f), Size(13f, 16f))
        // Water tower.
        drawLine(Color(0xFF3E4A46), Offset(1182f, 232f), Offset(1174f, 178f), 3f)
        drawLine(Color(0xFF3E4A46), Offset(1208f, 232f), Offset(1216f, 178f), 3f)
        drawCircle(Color(0xFF66746C), 25f, Offset(1195f, 164f))
        drawCircle(Color(0xFFD7E1DA).copy(alpha = 0.25f), 25f, Offset(1195f, 164f), style = Stroke(2f))
        drawPath(Path().apply { moveTo(1168f, 158f); lineTo(1195f, 136f); lineTo(1222f, 158f); close() }, Color(0xFF3C4844))
        repeat(4) { i ->
            drawRect(Color(0xFF6B6352), Offset(1166f + i * 19f, 248f + (i % 2) * 6f), Size(17f, 14f))
        }

        // ——— Bottom-left: row houses and yards ———
        drawRect(Color(0xFFAAB5AC).copy(alpha = 0.30f), Offset(362f, 718f), Size(286f, 210f))
        house(380f, 804f, 1f)
        house(452f, 814f, 0.92f)
        house(520f, 798f, 1.05f)
        drawLine(Color(0xFF5B6660).copy(alpha = 0.6f), Offset(370f, 878f), Offset(638f, 866f), 2f)
        repeat(9) { i -> drawLine(Color(0xFF5B6660).copy(alpha = 0.55f), Offset(376f + i * 29f, 872f), Offset(376f + i * 29f, 888f), 1.6f) }
        pine(368f, 752f, 0.8f)
        pine(624f, 748f, 1f)
        pine(636f, 902f, 0.7f)
        drawLine(Color(0xFF6D7871).copy(alpha = 0.55f), Offset(430f, 336f), Offset(430f, 690f), 8f)
        drawLine(Color(0xFFD1DAD2).copy(alpha = 0.28f), Offset(427f, 336f), Offset(427f, 690f), 2f)

        // ——— Bottom-right: church and graveyard ———
        drawRect(Color(0xFFAAB5AC).copy(alpha = 0.28f), Offset(952f, 718f), Size(292f, 210f))
        drawRect(Color(0xFF6C6353), Offset(1022f, 800f), Size(96f, 74f))
        drawPath(
            Path().apply {
                moveTo(1014f, 800f)
                lineTo(1070f, 764f)
                lineTo(1126f, 800f)
                close()
            },
            Color(0xFF46524E),
        )
        drawRect(Color(0xFF6C6353), Offset(1056f, 760f), Size(28f, 48f))
        drawPath(
            Path().apply {
                moveTo(1050f, 760f)
                lineTo(1070f, 730f)
                lineTo(1090f, 760f)
                close()
            },
            Color(0xFF3E4A46),
        )
        drawRect(Color(0xFFE1E8DF).copy(alpha = 0.55f), Offset(1068f, 734f), Size(4f, 22f))
        drawRect(Color(0xFFE1E8DF).copy(alpha = 0.55f), Offset(1060f, 741f), Size(20f, 4f))
        drawRect(Color(0xFFC9A34A).copy(alpha = 0.64f), Offset(1040f, 826f), Size(11f, 17f))
        drawRect(Color(0xFFC9A34A).copy(alpha = 0.52f), Offset(1088f, 826f), Size(11f, 17f))
        repeat(5) { row ->
            repeat(4) { col ->
                cross(1154f + col * 22f, 806f + row * 22f + (col % 2) * 4f, 0.8f)
            }
        }
        pine(970f, 892f, 0.9f)
        pine(1226f, 910f, 0.8f)
        pine(1218f, 752f, 0.65f)

        // ——— Falls, drifts and weathering ———
        repeat(480) { i ->
            val x = left + rnd.nextFloat() * (right - left)
            val y = top + rnd.nextFloat() * (bottom - top)
            drawCircle(Color.White.copy(alpha = 0.08f + rnd.nextFloat() * 0.16f), 0.6f + rnd.nextFloat() * 1.7f, Offset(x, y))
        }
        repeat(26) { i ->
            val x = left + rnd.nextFloat() * (right - left)
            val y = top + rnd.nextFloat() * (bottom - top)
            drawCircle(Color(0xFF8C3A30).copy(alpha = 0.14f), 1.5f + rnd.nextFloat() * 3f, Offset(x, y))
        }
        repeat(16) { i ->
            val x = left + (i + 0.4f) * (right - left) / 16f + rnd.nextFloat() * 16f
            drawOval(
                Color.White.copy(alpha = 0.11f),
                topLeft = Offset(x, if (i % 2 == 0) top + 2f else bottom - 13f),
                size = Size(36f + rnd.nextFloat() * 50f, 8f + rnd.nextFloat() * 7f),
            )
        }

        // Cold wash + vignette; cards stay the brightest objects.
        drawRect(Color(0xFF16232A).copy(alpha = 0.17f))
        drawRect(
            Brush.radialGradient(
                listOf(Color.Transparent, Color.Black.copy(alpha = 0.46f)),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = w * 0.62f,
            ),
        )
    }
}

@Composable
private fun LocationPaperCard(
    state: DowGameState,
    location: DowLocationDef,
    survivors: List<Pair<DowPlayerState, DowSurvivorState>>,
    selected: Boolean,
    selectedSurvivorId: String?,
    strings: DowStrings,
    onClick: () -> Unit,
    onSurvivorTap: (String) -> Unit,
    modifier: Modifier,
    compactCard: Boolean = false,
) {
    val locationState = state.locations[location.id]
    val photo = locationPhotoRes(location.id)
    val compact = compactCard || location.id == DowBoard.RAXXON || location.id == DowBoard.BANDIT_HIDEOUT ||
        location.id == DowBoard.GRAVEYARD || location.id == DowBoard.LONE_WOLF_DEN
    val accent = Color(location.accent)
    val loot = remember(locationState?.itemDeck) {
        locationState?.itemDeck.orEmpty()
            .mapNotNull { DowContent.itemById(it)?.kind }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
    }
    CompositionLocalProvider(LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        DowPaper(
            modifier = modifier,
            elevation = if (selected) 11.dp else 5.dp,
            selected = selected,
            borderColor = DowTokens.Ink.copy(alpha = 0.72f),
            onClick = onClick,
        ) {
            Column(Modifier.fillMaxSize()) {
                // ——— Photographic dossier header ———
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 62.dp else 100.dp)
                        .background(DowTokens.Ink),
                ) {
                    if (photo != 0) {
                        Image(
                            painter = painterResource(photo),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Canvas(Modifier.fillMaxSize()) {
                            drawRect(Brush.linearGradient(listOf(accent.copy(alpha = 0.55f), DowTokens.Ink)))
                            repeat(34) { i ->
                                val x = ((i * 47 + 11) % 200) / 200f * size.width
                                val y = ((i * 31 + 7) % 100) / 100f * size.height
                                drawCircle(Color.White.copy(alpha = 0.05f), 1f + (i % 2), Offset(x, y))
                            }
                        }
                    }
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(accent.copy(alpha = 0.55f), blendMode = BlendMode.Softlight)
                        drawRect(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.Transparent,
                                    DowTokens.Ink.copy(alpha = 0.9f),
                                ),
                            ),
                        )
                    }
                    Box(Modifier.fillMaxSize().border(3.dp, Color.Black.copy(alpha = 0.42f)))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(6.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            Modifier
                                .background(DowTokens.Ink.copy(alpha = 0.72f), RoundedCornerShape(2.dp))
                                .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(2.dp))
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Text(
                                locationMarker(location.id),
                                color = accent,
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp,
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Box(
                            Modifier
                                .background(DowTokens.Ink.copy(alpha = 0.68f), RoundedCornerShape(2.dp))
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Text(
                                "${strings.digit(locationState?.itemDeck?.size ?: 0)} ${strings.deck}",
                                color = DowTokens.Bone.copy(alpha = 0.82f),
                                fontSize = 6.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 9.dp, vertical = 5.dp)) {
                        Text(
                            if (strings.isPersian) location.nameFa else location.nameEn,
                            color = DowTokens.Bone,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Black,
                            fontSize = if (compact) 18.sp else 22.sp,
                            letterSpacing = 0.2.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            if (strings.isPersian) location.subtitleFa else location.subtitleEn,
                            color = DowTokens.Parchment.copy(alpha = 0.8f),
                            fontSize = if (compact) 7.5.sp else 8.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().height(3.dp).background(accent))

                // ——— Printed card body ———
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxWidth()) {
                        Text(
                            (if (strings.isPersian) location.nameFa else location.nameEn).take(1).uppercase(),
                            color = DowTokens.Ink.copy(alpha = 0.05f),
                            fontFamily = FontFamily.Serif,
                            fontSize = if (compact) 38.sp else 56.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.align(Alignment.TopEnd).padding(end = 12.dp),
                        )
                        Column(Modifier.padding(start = 9.dp, top = 6.dp, end = 9.dp, bottom = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                DowZombieCluster(locationState?.zombies ?: 0)
                                if ((locationState?.specialZombies ?: 0) > 0) {
                                    Spacer(Modifier.width(4.dp))
                                    DowZombieCluster(locationState?.specialZombies ?: 0, max = 3)
                                }
                                if ((locationState?.barricades ?: 0) > 0) {
                                    Spacer(Modifier.width(5.dp))
                                    DowBarricadeCluster(locationState?.barricades ?: 0)
                                }
                                if ((locationState?.noise ?: 0) > 0 && locationState != null) {
                                    Spacer(Modifier.width(5.dp))
                                    Icon(Icons.Outlined.Hearing, null, tint = DowTokens.Hazard, modifier = Modifier.size(16.dp))
                                    Text(strings.digit(locationState.noise), color = DowTokens.Ink, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                }
                                if ((locationState?.bandits ?: 0) > 0 && locationState != null) {
                                    Spacer(Modifier.width(5.dp))
                                    Icon(Icons.Outlined.Warning, null, tint = DowTokens.Oxblood, modifier = Modifier.size(15.dp))
                                    Text(strings.digit(locationState.bandits), color = DowTokens.Oxblood, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                }
                                val quiet = (locationState?.zombies ?: 0) == 0 &&
                                    (locationState?.specialZombies ?: 0) == 0 &&
                                    (locationState?.barricades ?: 0) == 0
                                if (quiet) {
                                    Text(
                                        strings.t("QUIET", "آرام"),
                                        color = DowTokens.Ink.copy(alpha = 0.32f),
                                        fontSize = 6.5.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.sp,
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (strings.isPersian) location.descriptionFa else location.descriptionEn,
                                color = DowTokens.Ink.copy(alpha = 0.8f),
                                fontSize = if (compact) 8.5.sp else 10.5.sp,
                                lineHeight = if (compact) 11.sp else 13.sp,
                                maxLines = if (compact) 1 else 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    // A dark letterpress-style strip keeps the card from reading as empty paper.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(DowTokens.Ink)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            Row(
                                modifier = Modifier.align(Alignment.CenterStart),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                val shown = if (survivors.size > 5) 4 else survivors.size
                                survivors.take(shown).forEach { (player, survivor) ->
                                    val def = DowContent.survivorById(survivor.cardId)
                                    DowStandee(
                                        playerColor = DowTokens.playerColor(player.colorIndex),
                                        label = def?.name ?: "?",
                                        avatarId = player.avatarId,
                                        selected = selectedSurvivorId == survivor.instanceId,
                                        wounds = survivor.totalWounds(),
                                        frostbite = survivor.frostbite > 0,
                                        modifier = Modifier.size(if (compact) 26.dp else 35.dp),
                                        onClick = { onSurvivorTap(survivor.instanceId) },
                                    )
                                }
                                if (survivors.size > 5) {
                                    Text("+${survivors.size - 4}", color = DowTokens.Parchment, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                }
                            }
                            if (survivors.isEmpty()) {
                                Box(
                                    Modifier
                                        .align(Alignment.Center)
                                        .graphicsLayer { rotationZ = -1.6f }
                                        .border(1.dp, DowTokens.Crimson.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        strings.t("NO SURVIVORS", "بدون بازمانده"),
                                        color = DowTokens.Crimson,
                                        fontSize = 7.5.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.1.sp,
                                    )
                                }
                            }
                        }
                        Box(Modifier.width(1.dp).fillMaxHeight(0.72f).background(DowTokens.Parchment.copy(alpha = 0.18f)))
                        Column(
                            modifier = Modifier
                                .width(if (compact) 64.dp else 96.dp)
                                .fillMaxHeight()
                                .padding(start = 7.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.Start,
                        ) {
                            Text(
                                strings.t("SEARCH DECK", "دسته جست‌وجو"),
                                color = DowTokens.Parchment.copy(alpha = 0.55f),
                                fontSize = 6.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.7.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                loot.forEach { (kind, count) ->
                                    Icon(kindIcon(kind), null, tint = DowTokens.Parchment.copy(alpha = 0.82f), modifier = Modifier.size(13.dp))
                                    Text(strings.digit(count), color = DowTokens.Hazard, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                }
                                if (loot.isEmpty()) {
                                    Text(
                                        strings.t("EMPTY", "خالی"),
                                        color = DowTokens.Crimson,
                                        fontSize = 6.sp,
                                        fontWeight = FontWeight.Black,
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

private fun locationMarker(locationId: String): String = when (locationId) {
    DowBoard.GROCERY -> "01"
    DowBoard.SCHOOL -> "02"
    DowBoard.GAS -> "03"
    DowBoard.POLICE -> "04"
    DowBoard.HOSPITAL -> "05"
    DowBoard.LIBRARY -> "06"
    DowBoard.RAXXON -> "RX"
    DowBoard.BANDIT_HIDEOUT -> "BH"
    DowBoard.GRAVEYARD -> "GY"
    DowBoard.LONE_WOLF_DEN -> "LW"
    else -> "—"
}

@Composable
private fun ColonyBlueprint(
    state: DowGameState,
    strings: DowStrings,
    selected: Boolean,
    selectedSurvivorId: String?,
    onClick: () -> Unit,
    onSurvivorTap: (String) -> Unit,
    modifier: Modifier,
) {
    val survivors = state.survivorsAt(DowBoard.COLONY_ID)
    val objective = state.mainObjective()
    val goal = if (state.settings.isHardcore() || state.settings.isCoop()) objective.hardcoreGoal else objective.goal
    val eval = DowEngine.evaluateMainObjective(state)
    val crisis = state.currentCrisis()
    val contribution = state.crisisContributions.sumOf { it.itemIds.size }
    CompositionLocalProvider(LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .shadow(if (selected) 14.dp else 9.dp, RoundedCornerShape(9.dp))
                .clip(RoundedCornerShape(9.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF26333F), Color(0xFF151E27))))
                .border(
                    if (selected) 3.dp else 2.dp,
                    if (selected) DowTokens.Gold else Color(0xFF0B0D10),
                    RoundedCornerShape(9.dp),
                )
                .clickable(onClick = onClick),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(Color(0xFF1F2B36))
                repeat(13) { i ->
                    drawLine(Color(0xFFA8BEC9).copy(alpha = 0.075f), Offset(w * i / 12f, 0f), Offset(w * i / 12f, h), 1f)
                    drawLine(Color(0xFFA8BEC9).copy(alpha = 0.06f), Offset(0f, h * i / 12f), Offset(w, h * i / 12f), 1f)
                }
                drawCircle(Color(0xFF0B0F13).copy(alpha = 0.30f), w * 0.23f, Offset(w * 0.84f, h * 0.16f))
                drawCircle(Color(0xFF0B0F13).copy(alpha = 0.20f), w * 0.18f, Offset(w * 0.08f, h * 0.88f))
                repeat(80) { i ->
                    val x = ((i * 73 + 19) % 400) / 400f * w
                    val y = ((i * 37 + 11) % 200) / 200f * h
                    drawCircle(Color.White.copy(alpha = 0.022f), 1f + (i % 2), Offset(x, y))
                }
                drawRect(
                    DowTokens.Hazard.copy(alpha = 0.08f),
                    Offset(0f, h * 0.885f),
                    Size(w, h * 0.003f),
                )
            }
            Column(Modifier.fillMaxSize().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            strings.t("THE COLONY", "کلنی"),
                            color = DowTokens.Bone,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Black,
                            fontSize = 27.sp,
                            letterSpacing = 3.sp,
                        )
                        Text(
                            strings.t("SHELTER · WORKSHOP · LAST STAND", "پناهگاه · کارگاه · آخرین سنگر"),
                            color = DowTokens.Parchment.copy(alpha = 0.5f),
                            fontSize = 7.2.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                        )
                    }
                    RoundBadge(state.round, state.maxRounds, strings)
                }
                Spacer(Modifier.height(9.dp))
                Row(Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.width(156.dp).fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        ResourceTile(strings.food, state.colony.food, DowTokens.Moss)
                        ResourceTile(strings.waste, state.colony.waste.size, DowTokens.Rust)
                        ResourceTile(strings.helpless, state.colony.helpless, DowTokens.Frost)
                        MoraleTile(state.colony.morale, strings)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f).fillMaxSize()) {
                        ObjectivePanel(objective, goal, eval, strings)
                        Spacer(Modifier.height(7.dp))
                        EntrancesPanel(state, strings, Modifier.weight(1f))
                        Spacer(Modifier.height(6.dp))
                        CrisisPanel(crisis, contribution, strings)
                    }
                }
                Spacer(Modifier.height(7.dp))
                ColonyRoster(survivors, selectedSurvivorId, strings, onSurvivorTap)
            }
        }
    }
}

@Composable
private fun RoundBadge(round: Int, maxRounds: Int, strings: DowStrings) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(DowTokens.Table.copy(alpha = 0.5f))
            .border(1.dp, DowTokens.Hazard.copy(alpha = 0.58f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                strings.digit(round),
                color = DowTokens.Hazard,
                fontFamily = FontFamily.Serif,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 20.sp,
            )
            Text(
                "/${strings.digit(maxRounds)}",
                color = DowTokens.Parchment.copy(alpha = 0.55f),
                fontSize = 6.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun ResourceTile(label: String, value: Int, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(color.copy(alpha = 0.11f), RoundedCornerShape(3.dp))
            .border(1.dp, color.copy(alpha = 0.26f), RoundedCornerShape(3.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight(0.7f).background(color, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(7.dp))
        Text(
            label.uppercase(),
            color = DowTokens.Parchment.copy(alpha = 0.76f),
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.9.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            value.toString(),
            color = DowTokens.Bone,
            fontFamily = FontFamily.Serif,
            fontSize = 26.sp,
            fontWeight = FontWeight.Black,
            lineHeight = 26.sp,
        )
    }
}

@Composable
private fun MoraleTile(morale: Int, strings: DowStrings) {
    val color = if (morale <= 2) DowTokens.Crimson else DowTokens.Hazard
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color.copy(alpha = 0.10f), RoundedCornerShape(3.dp))
            .border(1.dp, color.copy(alpha = 0.30f), RoundedCornerShape(3.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                strings.morale.uppercase(),
                color = DowTokens.Parchment.copy(alpha = 0.76f),
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.9.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                morale.toString(),
                color = color,
                fontFamily = FontFamily.Serif,
                fontSize = 21.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 19.sp,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(10) { index ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(if (index < morale) color else DowTokens.Table.copy(alpha = 0.55f)),
                )
            }
        }
    }
}

@Composable
private fun ObjectivePanel(
    objective: DowObjectiveDef,
    goal: com.example.games.deadofwinter.model.DowGoalDef,
    eval: DowMainObjectiveEvaluation,
    strings: DowStrings,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DowTokens.Table.copy(alpha = 0.34f), RoundedCornerShape(4.dp))
            .border(1.dp, DowTokens.Hazard.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                strings.t("COLONY OBJECTIVE", "هدف کلنی"),
                color = DowTokens.Hazard.copy(alpha = 0.9f),
                fontSize = 6.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${strings.digit(eval.progress)}/${strings.digit(goal.target)}",
                color = if (eval.complete) DowTokens.Moss else DowTokens.Parchment.copy(alpha = 0.7f),
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Black,
            )
        }
        Text(
            if (strings.isPersian) objective.titleFa else objective.titleEn,
            color = DowTokens.Bone,
            fontFamily = FontFamily.Serif,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            if (strings.isPersian) goal.descriptionFa else goal.descriptionEn,
            color = DowTokens.Parchment.copy(alpha = 0.7f),
            fontSize = 8.5.sp,
            lineHeight = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(DowTokens.Table.copy(alpha = 0.66f)),
        ) {
            val fraction = if (goal.target <= 0) 0f else (eval.progress.toFloat() / goal.target).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth(fraction).height(4.dp).background(if (eval.complete) DowTokens.Moss else DowTokens.Crimson))
        }
    }
}

@Composable
private fun EntrancesPanel(state: DowGameState, strings: DowStrings, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                strings.t("ENTRANCES", "ورودی‌ها"),
                color = DowTokens.Parchment.copy(alpha = 0.54f),
                fontSize = 7.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.weight(1f))
            Text(
                strings.t("ZOMBIES  /  BARRICADES", "زامبی  /  سنگر"),
                color = DowTokens.Parchment.copy(alpha = 0.34f),
                fontSize = 6.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
            )
        }
        Spacer(Modifier.height(3.dp))
        (0 until 6).chunked(3).forEachIndexed { rowIndex, row ->
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                row.forEach { index ->
                    ColonyEntrance(
                        strings = strings,
                        index = index,
                        zombies = state.colony.entranceZombies.getOrElse(index) { 0 },
                        barricades = state.colony.entranceBarricades.getOrElse(index) { 0 },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
            if (rowIndex == 0) Spacer(Modifier.height(5.dp))
        }
    }
}

@Composable
private fun ColonyEntrance(strings: DowStrings, index: Int, zombies: Int, barricades: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(DowTokens.Table.copy(alpha = 0.38f))
            .border(1.dp, DowTokens.Parchment.copy(alpha = 0.13f), RoundedCornerShape(3.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            (index + 1).toString().padStart(2, '0'),
            color = DowTokens.Hazard.copy(alpha = 0.82f),
            fontFamily = FontFamily.Serif,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
        )
        Spacer(Modifier.width(7.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (zombies == 0 && barricades == 0) {
                Text(
                    strings.t("CLEAR", "امن"),
                    color = DowTokens.Parchment.copy(alpha = 0.38f),
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                )
            } else {
                DowZombieCluster(zombies, max = 3, bodyColor = DowTokens.ParchmentLight)
                if (barricades > 0) DowBarricadeCluster(barricades)
            }
        }
    }
}

@Composable
private fun CrisisPanel(
    crisis: com.example.games.deadofwinter.model.DowCrisisDef?,
    contribution: Int,
    strings: DowStrings,
) {
    if (crisis == null) {
        Text(
            strings.t("NO ACTIVE CRISIS", "بحران فعالی نیست"),
            color = DowTokens.Parchment.copy(alpha = 0.35f),
            fontSize = 7.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp,
            modifier = Modifier.fillMaxWidth().background(DowTokens.Table.copy(alpha = 0.22f), RoundedCornerShape(3.dp)).padding(8.dp),
        )
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DowTokens.Oxblood.copy(alpha = 0.30f), RoundedCornerShape(3.dp))
            .border(1.dp, DowTokens.Oxblood.copy(alpha = 0.46f), RoundedCornerShape(3.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "${strings.crisis.uppercase()} · " + (if (strings.isPersian) crisis.titleFa else crisis.titleEn),
                color = DowTokens.ParchmentLight,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    strings.t("PREVENT", "جلوگیری"),
                    color = DowTokens.Hazard.copy(alpha = 0.85f),
                    fontSize = 6.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.7.sp,
                )
                Spacer(Modifier.width(4.dp))
                crisis.preventSymbols.forEach { symbol ->
                    Text(symbolLabel(symbol, strings), color = DowTokens.Parchment.copy(alpha = 0.76f), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(3.dp))
                }
            }
        }
        Text(
            strings.digit(contribution),
            color = DowTokens.Hazard,
            fontFamily = FontFamily.Serif,
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
        )
    }
}

@Composable
private fun ColonyRoster(
    survivors: List<Pair<DowPlayerState, DowSurvivorState>>,
    selectedSurvivorId: String?,
    strings: DowStrings,
    onSurvivorTap: (String) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            strings.t("IN THE COLONY", "در کلنی"),
            color = DowTokens.Parchment.copy(alpha = 0.5f),
            fontSize = 6.8.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.2.sp,
            modifier = Modifier.width(70.dp),
        )
        Spacer(Modifier.width(4.dp))
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            survivors.take(10).forEach { (player, survivor) ->
                val def = DowContent.survivorById(survivor.cardId)
                DowStandee(
                    playerColor = DowTokens.playerColor(player.colorIndex),
                    label = def?.name ?: "?",
                    avatarId = player.avatarId,
                    selected = selectedSurvivorId == survivor.instanceId,
                    wounds = survivor.totalWounds(),
                    frostbite = survivor.frostbite > 0,
                    modifier = Modifier.size(32.dp),
                    onClick = { onSurvivorTap(survivor.instanceId) },
                )
            }
            if (survivors.size > 10) {
                Text("+${survivors.size - 10}", color = DowTokens.Bone, fontSize = 8.sp, fontWeight = FontWeight.Black)
            }
            if (survivors.isEmpty()) {
                Text(
                    strings.t("THE COLONY IS EMPTY", "کلنی خالی است"),
                    color = DowTokens.Oxblood.copy(alpha = 0.8f),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                )
            }
        }
    }
}

@Composable
private fun WideModuleRail(
    state: DowGameState,
    strings: DowStrings,
    selectedLocationId: String?,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val moduleIds = listOf(DowBoard.RAXXON, DowBoard.BANDIT_HIDEOUT, DowBoard.GRAVEYARD, DowBoard.LONE_WOLF_DEN)
        .filter { it in state.locations }
    if (moduleIds.isEmpty()) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        moduleIds.forEach { id ->
            val location = DowContent.locationById(id) ?: return@forEach
            val locationState = state.locations[id]
            val survivors = state.survivorsAt(id)
            val accent = Color(location.accent)
            val selected = selectedLocationId == id
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(DowTokens.Table.copy(alpha = 0.58f))
                    .border(
                        if (selected) 2.dp else 1.dp,
                        if (selected) DowTokens.Gold else accent.copy(alpha = 0.5f),
                        RoundedCornerShape(3.dp),
                    )
                    .clickable { onClick(id) }
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    if (strings.isPersian) location.nameFa else location.nameEn,
                    color = DowTokens.Bone,
                    fontFamily = FontFamily.Serif,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    DowZombieCluster(locationState?.zombies ?: 0, max = 2, bodyColor = DowTokens.ParchmentLight)
                    if ((locationState?.barricades ?: 0) > 0) DowBarricadeCluster(locationState?.barricades ?: 0)
                    Spacer(Modifier.weight(1f))
                    Text(
                        strings.digit(survivors.size),
                        color = DowTokens.Frost,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Box(Modifier.size(5.dp).clip(CircleShape).background(DowTokens.Frost))
                }
            }
        }
    }
}

private fun locationPhotoRes(locationId: String): Int = when (locationId) {
    DowBoard.GROCERY -> R.drawable.img_dow_loc_grocery
    DowBoard.SCHOOL -> R.drawable.img_dow_loc_school
    DowBoard.GAS -> R.drawable.img_dow_loc_gas
    DowBoard.POLICE -> R.drawable.img_dow_loc_police
    DowBoard.HOSPITAL -> R.drawable.img_dow_loc_hospital
    DowBoard.LIBRARY -> R.drawable.img_dow_loc_library
    else -> 0
}
