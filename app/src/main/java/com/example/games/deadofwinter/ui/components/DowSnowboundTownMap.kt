package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.ui.AsyncDrawableImage
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowColonyPhaseSequence
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.viewmodel.DowActionFocus
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Full-height, pinch-zoomable, illustrated Snowbound Town Map canvas for Dead of Winter's
 * unified landscape workspace. Combines:
 * 1. Async subsampled 16:9 illustrated winter town backdrop (`img_dow_snowbound_town_map`)
 * 2. Canvas tactical vision layer (frosted highways, glowing legal travel sightlines, overrun halos, ambient snow)
 * 3. Normalized interactive Colony Compound (with 6 gates) + Outer Landmark Nodes + Survivor Standee Chips
 * 4. Smooth auto-camera focus director for bot turns & Colony Phase chapters (yielding immediately to touch)
 * 5. Contextual Quick-Action Bar & bottom-left Map Controls pill (`+`, `-`, `Fit`, `Auto-Cam`, `Legend`)
 */
@Composable
fun DowSnowboundTownMap(
    state: DowGameState,
    viewer: DowPlayerState?,
    selectedSurvivor: DowSurvivorState?,
    selectedDieValue: Int?,
    isMyTurn: Boolean,
    animationsEnabled: Boolean,
    actionFocus: DowActionFocus?,
    colonyPhaseSequence: DowColonyPhaseSequence?,
    highlightedLocationIds: Set<String>,
    focusedLocationId: String?,
    focusedGateIndex: Int?,
    boardFxEvent: DowBoardFxEvent?,
    strings: DowStrings,
    onTapLocation: (String) -> Unit,
    onTapColonyGate: (Int) -> Unit,
    onDismissFocus: () -> Unit,
    onSelectSurvivor: (String) -> Unit,
    onInspectSurvivor: (String) -> Unit = {},
    onMoveHere: (String, String?) -> Unit,
    onSearchHere: () -> Unit,
    onAttackZombie: () -> Unit,
    onBarricade: (Int) -> Unit,
    onCleanWaste: () -> Unit,
    onContainRaxxon: () -> Unit,
    onInspectLocation: (String) -> Unit,
    onBoardFxFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val vision = remember(state, viewer?.id, selectedSurvivor?.instanceId, isMyTurn) {
        DowSnowboundMapAtlas.evaluateVision(
            state = state,
            viewer = viewer,
            selectedSurvivor = selectedSurvivor,
            isMyTurn = isMyTurn,
        )
    }

    var autoCamEnabled by rememberSaveable { mutableStateOf(true) }
    var showLegend by rememberSaveable { mutableStateOf(false) }

    val zoomAnim = remember { Animatable(DowBoardCameraMath.MIN_SCALE) }
    val panXAnim = remember { Animatable(0f) }
    val panYAnim = remember { Animatable(0f) }

    // Ambient snowfall particles (deterministic seeds, zero per-frame allocations)
    val snowFlakes = remember {
        val rng = Random(20261214)
        List(34) {
            MapSnowFlakeSeed(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                radius = 1.4f + rng.nextFloat() * 2.2f,
                speed = 0.55f + rng.nextFloat() * 0.75f,
                drift = (rng.nextFloat() - 0.5f) * 0.08f,
                alpha = 0.16f + rng.nextFloat() * 0.28f,
            )
        }
    }
    val snowTransition = rememberInfiniteTransition(label = "dow_map_snow_cycle")
    val snowPhase by snowTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(11_000, easing = LinearEasing), RepeatMode.Restart),
        label = "dow_map_snow_phase",
    )
    val routeDashPhase by snowTransition.animateFloat(
        initialValue = 0f,
        targetValue = 36f,
        animationSpec = infiniteRepeatable(tween(1_800, easing = LinearEasing), RepeatMode.Restart),
        label = "dow_map_route_dash",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(p.FrostTableNight)
            .clipToBounds()
            .testTag("dow_snowbound_town_map"),
    ) {
        val viewportW = with(density) { maxWidth.toPx() }
        val viewportH = with(density) { maxHeight.toPx() }
        val fitted = remember(viewportW, viewportH) {
            // Maximize landscape real-estate with only a hairline breathing margin
            val usableW = viewportW * 0.995f
            val usableH = viewportH * 0.995f
            val w = kotlin.math.min(usableW, usableH * DowSnowboundMapAtlas.MAP_ASPECT)
            androidx.compose.ui.geometry.Size(w, w / DowSnowboundMapAtlas.MAP_ASPECT)
        }
        val fitScale = if (fitted.width > 0f) fitted.width / DowSnowboundMapAtlas.MAP_WIDTH else 1f
        val contentW = fitted.width
        val contentH = fitted.height

        fun animateCameraTo(targetZoom: Float, targetPan: Offset, durationMs: Int = 340) {
            val clampedZoom = targetZoom.coerceIn(DowBoardCameraMath.MIN_SCALE, 5.0f)
            val clampedPan = DowBoardCameraMath.clampPan(
                rawPan = targetPan,
                scale = clampedZoom,
                contentWidth = contentW,
                contentHeight = contentH,
                viewportWidth = viewportW,
                viewportHeight = viewportH,
            )
            scope.launch {
                if (!animationsEnabled) {
                    zoomAnim.snapTo(clampedZoom)
                } else {
                    zoomAnim.animateTo(clampedZoom, tween(durationMs, easing = FastOutSlowInEasing))
                }
            }
            scope.launch {
                if (!animationsEnabled) {
                    panXAnim.snapTo(clampedPan.x)
                } else {
                    panXAnim.animateTo(clampedPan.x, tween(durationMs, easing = FastOutSlowInEasing))
                }
            }
            scope.launch {
                if (!animationsEnabled) {
                    panYAnim.snapTo(clampedPan.y)
                } else {
                    panYAnim.animateTo(clampedPan.y, tween(durationMs, easing = FastOutSlowInEasing))
                }
            }
        }

        fun focusLocationOnCamera(
            locationId: String,
            zoomCap: Float = 1.85f,
            fill: Float = 0.65f,
            inflate: Float = 110f,
        ) {
            val placement = vision.placementById[locationId] ?: return
            val cam = DowBoardCameraMath.focusOnRect(
                rect = placement.rect.inflate(inflate),
                mapWidth = DowSnowboundMapAtlas.MAP_WIDTH,
                mapHeight = DowSnowboundMapAtlas.MAP_HEIGHT,
                fitScale = fitScale,
                viewportWidth = viewportW,
                viewportHeight = viewportH,
                fill = fill,
                maxZoom = zoomCap,
            )
            animateCameraTo(cam.zoom, cam.pan, durationMs = 420)
        }

        // Tapping a location focuses its medallion: gently zoom in so its circular survivor and
        // zombie tokens can be read at a comfortable size, while still allowing pinch zoom.
        LaunchedEffect(focusedLocationId, animationsEnabled) {
            val focused = focusedLocationId ?: return@LaunchedEffect
            if (animationsEnabled) {
                focusLocationOnCamera(focused, zoomCap = 3.05f, fill = 0.92f, inflate = 28f)
            }
        }

        // Auto-Camera Director: smoothly tracks bot actions & Colony Phase chapters
        val directorTargetId = when {
            colonyPhaseSequence != null -> DowBoard.COLONY_ID
            actionFocus != null && !actionFocus.ownAction -> actionFocus.locationId
            highlightedLocationIds.isNotEmpty() -> highlightedLocationIds.first()
            else -> null
        }
        LaunchedEffect(directorTargetId, colonyPhaseSequence?.step, autoCamEnabled, animationsEnabled) {
            if (!autoCamEnabled || !animationsEnabled) return@LaunchedEffect
            if (directorTargetId != null) {
                focusLocationOnCamera(directorTargetId, zoomCap = if (colonyPhaseSequence != null) 1.65f else 1.75f)
            } else if (zoomAnim.value > DowBoardCameraMath.MIN_SCALE + 0.05f && focusedLocationId == null) {
                animateCameraTo(DowBoardCameraMath.MIN_SCALE, Offset.Zero, durationMs = 380)
            }
        }

        // Interactive Camera Viewport
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(contentW, contentH, viewportW, viewportH) {
                    detectBoardCameraGestures(
                        onTransform = { centroid, panDelta, zoomFactor ->
                            val (nextScale, nextPan) = DowBoardCameraMath.applyFocalZoomAndPan(
                                currentScale = zoomAnim.value,
                                currentPan = Offset(panXAnim.value, panYAnim.value),
                                zoomFactor = zoomFactor,
                                panDelta = panDelta,
                                centroid = centroid,
                                contentWidth = contentW,
                                contentHeight = contentH,
                                viewportWidth = viewportW,
                                viewportHeight = viewportH,
                            )
                            val capped = nextScale.coerceAtMost(5.0f)
                            scope.launch { zoomAnim.snapTo(capped) }
                            scope.launch { panXAnim.snapTo(nextPan.x) }
                            scope.launch { panYAnim.snapTo(nextPan.y) }
                        },
                        onTap = {
                            // Tapping empty snow dismisses quick-action bar / legend
                            if (showLegend) showLegend = false
                            if (focusedLocationId != null) onDismissFocus()
                        },
                        onDoubleTap = { anchor ->
                            val targetScale = if (zoomAnim.value < 1.55f) 1.95f else DowBoardCameraMath.MIN_SCALE
                            val targetPan = if (targetScale <= DowBoardCameraMath.MIN_SCALE + 0.01f) {
                                Offset.Zero
                            } else {
                                DowBoardCameraMath.panToAnchor(
                                    anchor = anchor,
                                    currentScale = zoomAnim.value,
                                    currentPan = Offset(panXAnim.value, panYAnim.value),
                                    targetScale = targetScale,
                                    contentWidth = contentW,
                                    contentHeight = contentH,
                                    viewportWidth = viewportW,
                                    viewportHeight = viewportH,
                                )
                            }
                            animateCameraTo(targetScale, targetPan, durationMs = 280)
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            val contentWDp = with(density) { contentW.toDp() }
            val contentHDp = with(density) { contentH.toDp() }

            // Zoomable & Pannable 16:9 Town Board Surface
            Box(
                modifier = Modifier
                    .size(width = contentWDp, height = contentHDp)
                    .graphicsLayer {
                        scaleX = zoomAnim.value
                        scaleY = zoomAnim.value
                        translationX = panXAnim.value
                        translationY = panYAnim.value
                    },
            ) {
                // Layer 1: Illustrated Snowbound Frontier Town Map (decoded off main thread)
                AsyncDrawableImage(
                    resId = R.drawable.img_dow_snowbound_town_map,
                    contentDescription = strings.t("Snowbound town map", "نقشه شهر برفی"),
                    contentScale = ContentScale.Crop,
                    targetWidthDp = contentWDp.coerceAtLeast(640.dp),
                    targetHeightDp = contentHDp.coerceAtLeast(360.dp),
                    modifier = Modifier.fillMaxSize(),
                )

                // Subtle vignette so peripheral map edges feel framed into the dark frost table
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                0.0f to Color.Transparent,
                                0.78f to Color.Transparent,
                                1.0f to p.FrostTableNight.copy(alpha = 0.48f),
                            ),
                        ),
                )

                // Layer 2: Canvas Tactical Vision Layer (Snowy Roads, Travel Sightlines, Overrun Halos, Snowfall)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sx = size.width / DowSnowboundMapAtlas.MAP_WIDTH
                    val sy = size.height / DowSnowboundMapAtlas.MAP_HEIGHT

                    // 2a. Subtle frosted road network connecting town landmarks
                    vision.roads.forEach { link ->
                        val a = vision.placementById[link.fromId] ?: return@forEach
                        val b = vision.placementById[link.toId] ?: return@forEach
                        val roadPath = Path().apply {
                            moveTo(a.centerX * sx, a.centerY * sy)
                            quadraticTo(
                                link.controlX * sx,
                                link.controlY * sy,
                                b.centerX * sx,
                                b.centerY * sy,
                            )
                        }
                        drawPath(
                            path = roadPath,
                            color = p.FrostTableNight.copy(alpha = 0.40f),
                            style = Stroke(width = 4.5f * sx, cap = StrokeCap.Round),
                        )
                        drawPath(
                            path = roadPath,
                            color = p.GlacierIce.copy(alpha = 0.28f),
                            style = Stroke(
                                width = 2.0f * sx,
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * sx, 8f * sx), 0f),
                            ),
                        )
                    }

                    // 2b. Glowing Tactical Travel Sightlines from Selected Survivor to Legal Move Targets
                    val originId = vision.selectedSurvivorLocationId
                    val originNode = originId?.let { vision.placementById[it] }
                    if (vision.canSelectedSurvivorMove && originNode != null) {
                        val originPt = Offset(originNode.centerX * sx, originNode.centerY * sy)
                        val dashOffset = if (animationsEnabled) -routeDashPhase * sx else 0f
                        vision.legalMoveTargetIds.forEach { targetId ->
                            val targetNode = vision.placementById[targetId] ?: return@forEach
                            val targetVision = vision.locationVisions[targetId]
                            val isSafeRoute = targetVision?.hasFuelSafeMove == true ||
                                targetVision?.hasSafeAbilityMove == true
                            val routeColor = if (isSafeRoute) p.MoraleSafeJade else p.GlacierIce
                            val targetPt = Offset(targetNode.centerX * sx, targetNode.centerY * sy)
                            val midX = (originPt.x + targetPt.x) * 0.5f
                            val midY = (originPt.y + targetPt.y) * 0.5f - 26f * sy
                            val sightline = Path().apply {
                                moveTo(originPt.x, originPt.y)
                                quadraticTo(midX, midY, targetPt.x, targetPt.y)
                            }
                            drawPath(
                                path = sightline,
                                color = routeColor.copy(alpha = 0.22f),
                                style = Stroke(width = 7f * sx, cap = StrokeCap.Round),
                            )
                            drawPath(
                                path = sightline,
                                color = routeColor.copy(alpha = 0.85f),
                                style = Stroke(
                                    width = 2.6f * sx,
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(
                                        floatArrayOf(14f * sx, 10f * sx),
                                        dashOffset,
                                    ),
                                ),
                            )
                        }
                    }

                    // 2c. Crimson Overrun Danger Halos behind maxed-out zombie nodes
                    vision.placements.forEach { node ->
                        val nodeVision = vision.locationVisions[node.locationId] ?: return@forEach
                        if (nodeVision.severity == DowSnowboundMapAtlas.ThreatSeverity.OVERRUN_RISK) {
                            val cx = node.centerX * sx
                            val cy = node.centerY * sy
                            val radius = kotlin.math.max(node.width * sx, node.height * sy) * 0.64f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        p.BiohazardCrimson.copy(alpha = 0.42f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(cx, cy),
                                    radius = radius,
                                ),
                                radius = radius,
                                center = Offset(cx, cy),
                            )
                        }
                    }

                    // 2d. Ambient Winter Snowfall (respecting animationsEnabled)
                    if (animationsEnabled) {
                        snowFlakes.forEach { flake ->
                            val yNorm = (flake.y + snowPhase * flake.speed) % 1f
                            val xNorm = (flake.x + snowPhase * flake.drift + 1f) % 1f
                            drawCircle(
                                color = p.SnowdriftPaper.copy(alpha = flake.alpha),
                                radius = flake.radius * sx.coerceIn(0.6f, 1.4f),
                                center = Offset(xNorm * size.width, yNorm * size.height),
                            )
                        }
                    }
                }

                // Layer 3: Normalized Interactive Colony Compound & Outer Landmark Nodes
                vision.placements.forEach { placement ->
                    val nodeLeftPx = (placement.left * fitScale).roundToInt()
                    val nodeTopPx = (placement.top * fitScale).roundToInt()
                    val nodeWDp = with(density) { (placement.width * fitScale).toDp() }
                    val nodeHDp = with(density) { (placement.height * fitScale).toDp() }

                    val nodeModifier = Modifier
                        .offset { IntOffset(nodeLeftPx, nodeTopPx) }
                        .size(width = nodeWDp, height = nodeHDp)

                    if (placement.isColony) {
                        DowMapColonyCompoundNode(
                            state = state,
                            vision = vision,
                            selectedSurvivorId = selectedSurvivor?.instanceId,
                            focusedLocationId = focusedLocationId,
                            focusedGateIndex = focusedGateIndex,
                            animationsEnabled = animationsEnabled,
                            strings = strings,
                            onTapColony = { onTapLocation(DowBoard.COLONY_ID) },
                            onTapGate = onTapColonyGate,
                            onSelectSurvivor = onSelectSurvivor,
                            onInspectSurvivor = onInspectSurvivor,
                            modifier = nodeModifier,
                        )
                    } else {
                        val def = DowBoard.locationById(placement.locationId)
                        val locVision = vision.locationVisions[placement.locationId]
                        if (def != null && locVision != null) {
                            DowMapLandmarkNode(
                                def = def,
                                state = state,
                                locationVision = locVision,
                                selectedSurvivorId = selectedSurvivor?.instanceId,
                                isFocused = focusedLocationId == def.id,
                                isBotTarget = def.id in highlightedLocationIds || actionFocus?.locationId == def.id,
                                animationsEnabled = animationsEnabled,
                                strings = strings,
                                onTapLocation = { onTapLocation(def.id) },
                                onSelectSurvivor = onSelectSurvivor,
                                onInspectSurvivor = onInspectSurvivor,
                                onInspectLocation = { onInspectLocation(def.id) },
                                modifier = nodeModifier,
                            )
                        }
                    }
                }
            }
        }

        // Layer 4: On-Map Event FX Pill & Ability Flash & Colony Phase Chapter Rail
        DowBoardEventFxLayer(
            event = boardFxEvent,
            strings = strings,
            animationsEnabled = animationsEnabled,
            onFinished = onBoardFxFinished,
            modifier = Modifier.fillMaxSize(),
        )

        val activeAbilityFocus = actionFocus?.takeIf { it.actionType == "ABILITY" }
        val abilitySurvivor = activeAbilityFocus?.survivorId?.let { id ->
            state.allSurvivors().firstOrNull { it.second.instanceId == id }?.second
        }
        val abilityDef = abilitySurvivor?.let { state.survivorCard(it.cardId) }
        DowAbilityFlashOverlay(
            sequence = activeAbilityFocus?.sequence,
            abilityKind = abilityDef?.abilityKind,
            survivorName = abilityDef?.let { if (strings.isPersian) it.nameFa else it.name },
            animationsEnabled = animationsEnabled,
            strings = strings,
            modifier = Modifier.fillMaxSize(),
        )

        if (colonyPhaseSequence != null) {
            DowBoardColonyChapter(
                sequence = colonyPhaseSequence,
                strings = strings,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
            )
        }

        // Layer 5: Contextual Floating Quick-Action Bar (when a landmark or Colony gate is focused)
        AnimatedVisibility(
            visible = focusedLocationId != null && colonyPhaseSequence == null,
            enter = fadeIn(tween(150)) + slideInVertically(tween(180)) { it / 2 },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(140)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            val activeLoc = focusedLocationId
            if (activeLoc != null) {
                DowMapQuickActionBar(
                    locationId = activeLoc,
                    focusedGateIndex = focusedGateIndex,
                    state = state,
                    vision = vision,
                    viewer = viewer,
                    selectedSurvivor = selectedSurvivor,
                    selectedDieValue = selectedDieValue,
                    isMyTurn = isMyTurn,
                    strings = strings,
                    onMoveHere = onMoveHere,
                    onSearchHere = onSearchHere,
                    onAttackZombie = onAttackZombie,
                    onBarricade = onBarricade,
                    onCleanWaste = onCleanWaste,
                    onContainRaxxon = onContainRaxxon,
                    onInspectLocation = onInspectLocation,
                    onDismiss = onDismissFocus,
                )
            }
        }

        // Layer 6: Bottom-Left Map Camera & Vision Controls Pill (auto-tucks while bottom quick-action bar is open)
        AnimatedVisibility(
            visible = focusedLocationId == null && colonyPhaseSequence == null,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(110)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = 8.dp),
        ) {
            Surface(
                modifier = Modifier.testTag("dow_map_controls_pill"),
                shape = RoundedCornerShape(14.dp),
                color = p.FrostTableNight.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                shadowElevation = 6.dp,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    IconButton(
                        onClick = { animateCameraTo((zoomAnim.value * 1.28f), Offset(panXAnim.value, panYAnim.value), 220) },
                        modifier = Modifier.size(36.dp).testTag("dow_map_zoom_in_btn"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = strings.t("Zoom in", "بزرگ‌نمایی"), tint = p.SnowdriftPaper, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = { animateCameraTo((zoomAnim.value / 1.28f), Offset(panXAnim.value, panYAnim.value), 220) },
                        modifier = Modifier.size(36.dp).testTag("dow_map_zoom_out_btn"),
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = strings.t("Zoom out", "کوچک‌نمایی"), tint = p.SnowdriftPaper, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = { animateCameraTo(DowBoardCameraMath.MIN_SCALE, Offset.Zero, 260) },
                        modifier = Modifier.size(36.dp).testTag("dow_map_fit_btn"),
                    ) {
                        Icon(Icons.Default.CenterFocusStrong, contentDescription = strings.t("Fit town", "نمای کل شهر"), tint = BurnishedGoldBright, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = { autoCamEnabled = !autoCamEnabled },
                        modifier = Modifier.size(36.dp).testTag("dow_map_autocam_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = strings.t("Toggle auto camera", "تغییر دوربین خودکار"),
                            tint = if (autoCamEnabled) p.MoraleSafeJade else p.GlacierIce.copy(alpha = 0.45f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = { showLegend = !showLegend },
                        modifier = Modifier.size(36.dp).testTag("dow_map_legend_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = strings.t("Map legend", "راهنمای نقشه"),
                            tint = if (showLegend) BurnishedGoldBright else p.GlacierIce,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showLegend && focusedLocationId == null,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = 52.dp),
        ) {
            DowMapLegendCard(
                strings = strings,
                onDismiss = { showLegend = false },
            )
        }
    }
}

private data class MapSnowFlakeSeed(
    val x: Float,
    val y: Float,
    val radius: Float,
    val speed: Float,
    val drift: Float,
    val alpha: Float,
)
