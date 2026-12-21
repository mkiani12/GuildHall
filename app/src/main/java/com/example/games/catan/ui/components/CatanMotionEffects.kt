package com.example.games.catan.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.CatanPalette
import com.example.games.catan.engine.CatanBoardTopology
import com.example.games.catan.engine.CatanEngine
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.model.CatanPhase
import com.example.games.catan.model.CatanResource
import com.example.games.catan.model.CatanTerrain
import com.example.games.catan.ui.CatanStrings
import com.example.games.catan.viewmodel.CatanBoardPin
import com.example.games.catan.viewmodel.CatanBuildTool
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Shared board viewport transform so overlays (harvest flights, popups) align accurately
 * with the island canvas hex centers.
 */
data class CatanBoardTransform(
    val scale: Float = 1f,
    val originX: Float = 0f,
    val originY: Float = 0f,
) {
    fun toScreen(wx: Float, wy: Float): Offset = Offset(originX + wx * scale, originY + wy * scale)
}

/**
 * Animated dual tactile Dice Roll overlay that tumbles two ivory/crimson dice whenever a new
 * roll occurs, then settles briefly with a gilded sum badge (crimson burst on 7!).
 */
@Composable
fun CatanDiceRollOverlay(
    state: CatanGameState,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    val harvestSeq = state.lastHarvest?.seq ?: 0
    val dice = state.lastDice
    var lastSeenSeq by remember { mutableIntStateOf(harvestSeq) }
    var visible by remember { mutableStateOf(false) }
    var settledDice by remember { mutableStateOf(1 to 1) }
    var rollingFaceA by remember { mutableIntStateOf(1) }
    var rollingFaceB by remember { mutableIntStateOf(1) }

    val progress = remember { Animatable(0f) }

    LaunchedEffect(harvestSeq, dice) {
        if (dice == null || harvestSeq <= lastSeenSeq) return@LaunchedEffect
        lastSeenSeq = harvestSeq
        settledDice = dice
        visible = true
        progress.snapTo(0f)

        val animJob = launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
            )
        }
        // Cycle tumbling pips rapidly before landing on the true dice faces
        for (step in 0 until 6) {
            rollingFaceA = ((dice.first + step * 2) % 6) + 1
            rollingFaceB = ((dice.second + step * 3) % 6) + 1
            delay(75L)
        }
        rollingFaceA = dice.first
        rollingFaceB = dice.second
        animJob.join()
        delay(680L)
        visible = false
    }

    val total = settledDice.first + settledDice.second
    val isSeven = total == 7
    val isHot = total == 6 || total == 8

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.72f, animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f)),
            exit = fadeOut(tween(240)) + scaleOut(targetScale = 0.85f),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CatanPalette.RailSurface.copy(alpha = 0.92f),
                border = BorderStroke(
                    width = 1.6.dp,
                    color = if (isSeven) CatanPalette.RaidShockwaveCrimson else CatanPalette.CompassGold,
                ),
                shadowElevation = 14.dp,
                modifier = Modifier.testTag("catan_dice_roll_overlay"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CatanTumblingDieFace(
                        value = rollingFaceA,
                        progress = progress,
                        spinDirection = 1f,
                        isCrimsonDie = false,
                    )
                    CatanTumblingDieFace(
                        value = rollingFaceB,
                        progress = progress,
                        spinDirection = -1f,
                        isCrimsonDie = isSeven,
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = total.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = when {
                                isSeven -> CatanPalette.RaidShockwaveCrimson
                                isHot -> CatanPalette.CompassGold
                                else -> CatanPalette.WarmIvory
                            },
                        )
                        Text(
                            text = if (isSeven) {
                                if (isPersian) "راهزن!" else "ROBBER!"
                            } else {
                                "${settledDice.first} + ${settledDice.second}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CatanPalette.WarmSubtext,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CatanTumblingDieFace(
    value: Int,
    progress: Animatable<Float, *>,
    spinDirection: Float,
    isCrimsonDie: Boolean,
) {
    val dieSize = 46.dp
    Canvas(
        modifier = Modifier
            .size(dieSize)
            .graphicsLayer {
                val t = progress.value
                val arc = sin(t * PI).toFloat()
                translationY = -arc * 18f
                rotationZ = (1f - t) * 360f * spinDirection
                val bounce = 1f + arc * 0.14f
                scaleX = bounce
                scaleY = bounce
            },
    ) {
        drawDiePipFace(
            value = value,
            bodyColor = if (isCrimsonDie) CatanPalette.DiceCrimson else CatanPalette.DiceIvory,
            edgeColor = if (isCrimsonDie) CatanPalette.WaxSealCrimsonDeep else CatanPalette.DiceIvoryEdge,
            pipColor = if (isCrimsonDie) CatanPalette.DiceIvory else CatanPalette.DicePipInk,
        )
    }
}

private fun DrawScope.drawDiePipFace(
    value: Int,
    bodyColor: Color,
    edgeColor: Color,
    pipColor: Color,
) {
    val corner = CornerRadius(size.width * 0.22f, size.height * 0.22f)
    // Subtle cast bevel shadow
    drawRoundRect(
        color = CatanPalette.HexInnerShadow.copy(alpha = 0.45f),
        topLeft = Offset(2f, 4f),
        size = Size(size.width - 2f, size.height - 2f),
        cornerRadius = corner,
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(bodyColor, edgeColor),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
        size = size,
        cornerRadius = corner,
    )
    drawRoundRect(
        color = CatanPalette.CompassGold.copy(alpha = 0.55f),
        size = size,
        cornerRadius = corner,
        style = Stroke(width = 2.2f),
    )

    val r = size.width * 0.088f
    val c = size.width * 0.5f
    val lo = size.width * 0.26f
    val hi = size.width * 0.74f

    val pips = when (value.coerceIn(1, 6)) {
        1 -> listOf(Offset(c, c))
        2 -> listOf(Offset(lo, lo), Offset(hi, hi))
        3 -> listOf(Offset(lo, lo), Offset(c, c), Offset(hi, hi))
        4 -> listOf(Offset(lo, lo), Offset(hi, lo), Offset(lo, hi), Offset(hi, hi))
        5 -> listOf(Offset(lo, lo), Offset(hi, lo), Offset(c, c), Offset(lo, hi), Offset(hi, hi))
        else -> listOf(Offset(lo, lo), Offset(hi, lo), Offset(lo, c), Offset(hi, c), Offset(lo, hi), Offset(hi, hi))
    }
    pips.forEach { pt ->
        drawCircle(color = pipColor, radius = r, center = pt)
    }
}

private data class HarvestTokenFlight(
    val id: String,
    val resource: CatanResource,
    val start: Offset,
    val end: Offset,
    val staggerMs: Int,
)

/**
 * Zero-recomposition hex-to-hand resource harvest flight layer:
 * whenever the viewing player harvests resources from rolled hexes, miniature color-coded
 * resource medallions launch along curved Bezier arcs from each producing hex to the bottom hand strip.
 */
@Composable
fun CatanHarvestFlightOverlay(
    state: CatanGameState,
    viewingPlayerId: String,
    boardTransform: CatanBoardTransform,
    modifier: Modifier = Modifier,
) {
    val harvest = state.lastHarvest
    var lastFlightSeq by remember { mutableIntStateOf(harvest?.seq ?: 0) }
    var activeFlights by remember { mutableStateOf<List<HarvestTokenFlight>>(emptyList()) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        LaunchedEffect(harvest?.seq, viewingPlayerId) {
            val ev = harvest ?: return@LaunchedEffect
            if (ev.seq <= lastFlightSeq) return@LaunchedEffect
            lastFlightSeq = ev.seq
            val viewerGains = ev.gainsByPlayer[viewingPlayerId].orEmpty()
            if (viewerGains.isEmpty() || boardTransform.scale <= 1f) return@LaunchedEffect

            val graph = CatanBoardTopology.forState(state)
            val destY = (heightPx - with(density) { 36.dp.toPx() }).coerceAtLeast(heightPx * 0.80f)
            val handStartX = widthPx * 0.30f
            val handSpanX = widthPx * 0.40f

            val flights = mutableListOf<HarvestTokenFlight>()
            var stagger = 0
            for (hexId in ev.producingHexIds) {
                val hex = state.hexes.getOrNull(hexId) ?: continue
                val res = hex.terrain.produces() ?: continue
                val spec = graph.hexSpecs.getOrNull(hexId) ?: continue
                val hasViewerBuilding = spec.vertexIds.any { state.buildings[it]?.ownerId == viewingPlayerId }
                if (!hasViewerBuilding) continue
                val start = boardTransform.toScreen(spec.centerX, spec.centerY)
                val resIdx = CatanResource.entries.indexOf(res).coerceAtLeast(0)
                val endX = handStartX + handSpanX * (resIdx / 4f)
                val count = (viewerGains[res] ?: 1).coerceIn(1, 3)
                repeat(count) { copyIdx ->
                    flights.add(
                        HarvestTokenFlight(
                            id = "${ev.seq}_${hexId}_${res.name}_$copyIdx",
                            resource = res,
                            start = Offset(start.x + (copyIdx - 1) * 14f, start.y),
                            end = Offset(endX, destY),
                            staggerMs = stagger,
                        ),
                    )
                    stagger += 75
                }
            }
            if (flights.isNotEmpty()) {
                activeFlights = flights
                delay(1150L + stagger)
                activeFlights = emptyList()
            }
        }

        activeFlights.forEach { flight ->
            CatanFlyingResourceMedallion(flight = flight)
        }
    }
}

@Composable
private fun CatanFlyingResourceMedallion(flight: HarvestTokenFlight) {
    val tAnim = remember(flight.id) { Animatable(0f) }
    LaunchedEffect(flight.id) {
        if (flight.staggerMs > 0) delay(flight.staggerMs.toLong())
        tAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 720, easing = LinearOutSlowInEasing),
        )
    }

    val control = remember(flight.id) {
        val midX = (flight.start.x + flight.end.x) * 0.5f
        val midY = minOf(flight.start.y, flight.end.y) - 96f
        Offset(midX, midY)
    }
    val resColor = catanResourceColor(flight.resource)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(30.dp)
            .graphicsLayer {
                val t = tAnim.value
                val inv = 1f - t
                // Quadratic Bezier arc position
                val x = inv * inv * flight.start.x + 2f * inv * t * control.x + t * t * flight.end.x
                val y = inv * inv * flight.start.y + 2f * inv * t * control.y + t * t * flight.end.y
                translationX = x - size.width * 0.5f
                translationY = y - size.height * 0.5f
                val s = if (t < 0.2f) 0.55f + (t / 0.2f) * 0.65f else 1.20f - ((t - 0.2f) / 0.8f) * 0.45f
                scaleX = s
                scaleY = s
                alpha = if (t > 0.82f) ((1f - t) / 0.18f).coerceIn(0f, 1f) else 1f
            }
            .background(resColor, CircleShape),
    ) {
        Surface(
            shape = CircleShape,
            color = resColor,
            border = BorderStroke(1.5.dp, CatanPalette.CompassGold),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = catanResourceGlyph(flight.resource),
                    fontSize = 13.sp,
                )
            }
        }
    }
}

/**
 * Floating tactile confirmation pill shown when a player taps a legal board vertex/edge/hex,
 * displaying pip yield preview + Confirm & Cancel buttons (all >=48dp touch targets).
 */
@Composable
fun CatanPinConfirmBar(
    state: CatanGameState,
    pendingPin: CatanBoardPin?,
    selectedBuildTool: CatanBuildTool,
    isPersian: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    AnimatedVisibility(
        visible = pendingPin != null,
        enter = fadeIn(tween(140)) + slideInVertically { it / 2 },
        exit = fadeOut(tween(120)) + slideOutVertically { it / 2 },
        modifier = modifier,
    ) {
        val pin = pendingPin ?: return@AnimatedVisibility
        val (title, subtitle) = remember(pin, state.phase, state.buildings, selectedBuildTool, isPersian) {
            when (pin) {
                is CatanBoardPin.Vertex -> {
                    val pipInfo = CatanEngine.computeVertexPipInfo(state, pin.vertexId)
                    val isCity = state.phase == CatanPhase.MAIN_TURN &&
                        (selectedBuildTool == CatanBuildTool.CITY || pin.vertexId in state.buildings)
                    val label = if (isCity) {
                        if (isPersian) "ارتقا به شهر" else "Upgrade City"
                    } else {
                        if (isPersian) "ساخت آبادی" else "Place Settlement"
                    }
                    val harborNote = pipInfo.harborType?.let { " · ⚓ ${CatanStrings.harborLabel(it, isPersian)}" }.orEmpty()
                    val goldNote = if (pipInfo.hasGoldRiver) (if (isPersian) " · ✦ رود طلا" else " · ✦ Gold") else ""
                    val sub = if (isPersian) {
                        "${pipInfo.totalPips} نقطه شانس · ${pipInfo.distinctResourceCount} منبع$harborNote$goldNote"
                    } else {
                        "${pipInfo.totalPips} pips · ${pipInfo.distinctResourceCount} types$harborNote$goldNote"
                    }
                    label to sub
                }
                is CatanBoardPin.Edge -> {
                    val label = if (isPersian) "ساخت جاده" else "Build Road"
                    val sub = if (isPersian) "برای تایید بزنید یا دوباره لمس کنید" else "Tap Confirm or tap path again"
                    label to sub
                }
                is CatanBoardPin.Hex -> {
                    val hex = state.hexes.getOrNull(pin.hexId)
                    val terrainName = hex?.let { CatanStrings.terrainName(it.terrain, isPersian) }.orEmpty()
                    val numNote = hex?.numberToken?.let { " (#$it)" }.orEmpty()
                    val label = if (isPersian) "انتقال راهزن به $terrainName$numNote" else "Move Robber to $terrainName$numNote"
                    val sub = if (isPersian) "مسدودسازی تولید این خانه" else "Blocks harvest on this hex"
                    label to sub
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CatanPalette.RailSurface.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, CatanPalette.PinConfirmBrass),
            shadowElevation = 12.dp,
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("catan_pin_confirm_bar"),
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.PushPin,
                    contentDescription = null,
                    tint = CatanPalette.PinConfirmBrass,
                    modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.padding(vertical = 2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = CatanPalette.WarmIvory,
                        maxLines = 1,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = CatanPalette.CompassGold,
                        maxLines = 1,
                    )
                }
                Surface(
                    onClick = {
                        haptics.milestoneConfirm()
                        onConfirm()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = CatanPalette.PositiveEmerald,
                    border = BorderStroke(1.dp, CatanPalette.CompassGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("catan_pin_confirm_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = if (isPersian) "تایید" else "Confirm",
                            tint = CatanPalette.WarmIvory,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (isPersian) "تایید" else "Confirm",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatanPalette.WarmIvory,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        haptics.cardTap()
                        onCancel()
                    },
                    modifier = Modifier.testTag("catan_pin_cancel_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = CatanStrings.cancel(isPersian),
                        tint = CatanPalette.WarmSubtext,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
