package com.example.games.deadofwinter.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLocationState
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowAbilityFlashOverlay
import com.example.games.deadofwinter.ui.components.DowBoardAnimZone
import com.example.games.deadofwinter.ui.components.DowBoardCameraMath
import com.example.games.deadofwinter.ui.components.DowBoardColonyChapter
import com.example.games.deadofwinter.ui.components.DowBoardEventFxLayer
import com.example.games.deadofwinter.ui.components.DowBoardFxEvent
import com.example.games.deadofwinter.ui.components.DowBoardFxKind
import com.example.games.deadofwinter.ui.components.DowBoardGlyphKind
import com.example.games.deadofwinter.ui.components.DowBoardInteractionMap
import com.example.games.deadofwinter.ui.components.DowColonyPhaseDriver
import com.example.games.deadofwinter.ui.components.drawBoardGlyph
import com.example.games.deadofwinter.ui.components.DowColonyBoardCard
import com.example.games.deadofwinter.ui.components.DowCommandDeckPanel
import com.example.games.deadofwinter.ui.components.DowDossierZoneBounds
import com.example.games.deadofwinter.ui.components.DowLocationDossierCard
import com.example.games.deadofwinter.ui.components.DowTrayRest
import com.example.games.deadofwinter.ui.components.detectBoardCameraGestures
import com.example.games.deadofwinter.viewmodel.DowActionFocus
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * The standalone Dead of Winter board table.
 *
 * The whole board — every outskirts dossier and the colony board, with its doors, morale rail,
 * waste, objective and crisis slot — is on one zoomable camera, fullscreen in landscape. The
 * command deck (hand, survivors, dice, every action, End Turn) is embedded at the bottom edge,
 * and every accepted action publishes a [DowActionFocus] that the board camera follows: it
 * zooms to the affected location or colony instrument, holds briefly, and glides back — with
 * user gestures always winning over the director.
 */
@Composable
fun DowTabletopBoardScreen(
    state: DowGameState,
    viewer: DowPlayerState?,
    uiState: DowUiState,
    isMyTurn: Boolean,
    canHostKick: Boolean,
    selectedSurvivorId: String?,
    selectedLocationId: String?,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    onInspectLocation: (String) -> Unit,
    onSelectSurvivor: (String) -> Unit,
    onOpenColony: () -> Unit,
    onOpenCrisis: () -> Unit,
    onOpenObjective: () -> Unit,
    onCleanWaste: () -> Unit,
    onBarricadeDoor: (Int) -> Unit,
    onAttackColony: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    val locations = remember(state.settings) { DowBoard.locationsFor(state.settings) }
    var doorSheetIndex by remember { mutableStateOf<Int?>(null) }
    val zoneBounds = remember { DowDossierZoneBounds() }
    var cameraRootOrigin by remember { mutableStateOf(Offset.Zero) }
    val context = LocalContext.current
    val animationsEnabled = uiState.animationsEnabled

    // The board is a wide table: lock the screen to landscape while it is open, restore on exit.
    DisposableEffect(context) {
        val activity = context.findActivity()
        val previousOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose { activity?.requestedOrientation = previousOrientation }
    }

    // --- Logical map geometry: two-row dossier shelf, colony board on the east side ------
    val cols = min(5, (locations.size + 1) / 2).coerceAtLeast(1)
    val rows = (locations.size + cols - 1) / cols
    val cellW = 440f
    val cellH = 616f
    val gap = 40f
    val margin = 80f
    val gridW = cols * cellW + (cols - 1) * gap
    val gridH = rows * cellH + (rows - 1) * gap
    val colonyW = 640f
    val colonyH = 896f
    val colonyGap = 70f
    val contentH = max(gridH, colonyH)
    val mapW = margin * 2 + gridW + colonyGap + colonyW
    val mapH = margin * 2 + contentH
    val gridLeft = margin
    val gridTop = margin + (contentH - gridH) / 2f
    val colonyX = margin + gridW + colonyGap
    val colonyY = margin + (contentH - colonyH) / 2f

    val selectedSurvivor = viewer?.survivorById(selectedSurvivorId) ?: viewer?.livingSurvivors()?.firstOrNull()
    val focus = uiState.actionFocus

    // --- Event FX: every colony gauge change gets a screen-space stamp -----------------------
    var fxEvent by remember { mutableStateOf<DowBoardFxEvent?>(null) }
    var fxCounter by remember { mutableLongStateOf(0L) }
    var prevGauges by remember { mutableStateOf<IntArray?>(null) }
    var prevVerdictTarget by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.revision) {
        // During the colony phase the chapter rail + camera own the narration.
        val phaseActive = uiState.colonyPhaseSequence != null
        val verdictTarget = uiState.lastExileVerdict?.targetPlayerName
        if (verdictTarget != null && verdictTarget != prevVerdictTarget && !phaseActive) {
            fxCounter += 1
            fxEvent = DowBoardFxEvent(
                id = fxCounter,
                kind = DowBoardFxKind.VERDICT,
                labelEn = "Exile verdict",
                labelFa = "رأی تبعید",
            )
        }
        prevVerdictTarget = verdictTarget
        val gauges = intArrayOf(
            state.colony.morale,
            state.colony.food,
            state.colony.waste.size,
            state.crisisContributions.size,
            state.colony.entranceZombies.sum() + state.locations.values.sumOf { it.zombies },
        )
        val prev = prevGauges
        if (prev != null && !phaseActive) {
            val deltaEvent = when {
                gauges[0] != prev[0] -> DowBoardFxEvent(
                    id = fxCounter + 1, kind = DowBoardFxKind.MORALE,
                    labelEn = "Morale", labelFa = "روحیه", delta = gauges[0] - prev[0],
                )
                gauges[3] != prev[3] -> DowBoardFxEvent(
                    id = fxCounter + 1, kind = DowBoardFxKind.CRISIS,
                    labelEn = "Crisis shares", labelFa = "سهام بحران", delta = gauges[3] - prev[3],
                )
                gauges[1] != prev[1] -> DowBoardFxEvent(
                    id = fxCounter + 1, kind = DowBoardFxKind.FOOD,
                    labelEn = "Food", labelFa = "غذا", delta = gauges[1] - prev[1],
                )
                gauges[2] != prev[2] -> DowBoardFxEvent(
                    id = fxCounter + 1, kind = DowBoardFxKind.WASTE,
                    labelEn = "Waste", labelFa = "زباله", delta = gauges[2] - prev[2],
                )
                gauges[4] != prev[4] -> DowBoardFxEvent(
                    id = fxCounter + 1, kind = DowBoardFxKind.ZOMBIES,
                    labelEn = "Zombies", labelFa = "زامبی‌ها", delta = gauges[4] - prev[4],
                )
                else -> null
            }
            if (deltaEvent != null) {
                fxCounter += 1
                fxEvent = deltaEvent
            }
        }
        prevGauges = gauges
    }

    // Board mode owns bot narration: the portrait ticker that normally drains these notices is
    // not composed here, and the bot loop waits until they are read. Drain the front notice at
    // its own beat, without touching the camera focus (the director consumes that after its hold).
    LaunchedEffect(uiState.botActionNotices.firstOrNull(), uiState.botActionNoticeBeatsMs.firstOrNull()) {
        if (uiState.botActionNotices.isNotEmpty()) {
            val beat = uiState.botActionNoticeBeatsMs.firstOrNull()
                ?: com.example.games.deadofwinter.viewmodel.DowBotPacing.BASE_BEAT_MS
            delay(beat)
            viewModel.consumeBotActionNotice()
        }
    }

    // The colony report / starvation dialogs are suppressed in board mode (the table animates
    // the phase instead), but the bot gate still waits on them — acknowledge them here.
    LaunchedEffect(uiState.colonyReport, uiState.starvationPenaltyReport, uiState.colonyPhaseSequence) {
        if (uiState.colonyPhaseSequence != null) return@LaunchedEffect
        when {
            uiState.starvationPenaltyReport != null -> {
                delay(1600)
                viewModel.dismissStarvationPenalty()
            }
            uiState.colonyReport != null -> {
                delay(1400)
                viewModel.dismissColonyReport()
            }
        }
    }
    val focusSurvivor = focus?.survivorId?.let { survivorId ->
        state.allSurvivors().firstOrNull { it.second.instanceId == survivorId }?.second
    }
    val focusSurvivorDef = focusSurvivor?.let { state.survivorCard(it.cardId) }
    val focusSurvivorName = focusSurvivorDef?.let { if (strings.isPersian) it.nameFa else it.name }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.FrostTableNight)
            .testTag("dow_board_mode_screen"),
    ) {
        // --- Top status bar: round/turn, morale, food, waste, crisis, exit, zoom ---------
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 8.dp)
                .testTag("dow_board_status_bar"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                modifier = Modifier
                    .size(44.dp)
                    .clickable(onClick = onExit)
                    .testTag("dow_board_exit"),
                shape = RoundedCornerShape(10.dp),
                color = p.FrostTableSlate.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.8f)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, contentDescription = strings.close, tint = p.SnowdriftPaper, modifier = Modifier.size(20.dp))
                }
            }
            BoardStatusChip(
                label = "${strings.t("Round", "دور")} ${strings.ratio(state.round, state.maxRounds)}",
                value = state.activePlayer()?.let { player ->
                    if (player.isBot) strings.t("Bot", "ربات") else player.name
                } ?: "",
                tint = BurnishedGold,
                glyph = DowBoardGlyphKind.HOURGLASS,
            )
            BoardStatusChip(
                label = strings.morale,
                value = strings.digit(state.colony.morale),
                tint = p.MoraleHeart,
                glyph = DowBoardGlyphKind.HEART,
            )
            BoardStatusChip(
                label = strings.food,
                value = strings.digit(state.colony.food),
                tint = p.SymbolFood,
                glyph = DowBoardGlyphKind.TIN,
            )
            BoardStatusChip(
                label = strings.waste,
                value = strings.digit(state.colony.waste.size),
                tint = p.WasteMoss,
                glyph = DowBoardGlyphKind.TRASH,
            )
            BoardStatusChip(
                label = strings.crisis,
                value = strings.ratio(state.crisisContributions.size, com.example.games.deadofwinter.engine.DowEngine.crisisNeeded(state)),
                tint = p.BiohazardCrimson,
                glyph = DowBoardGlyphKind.RADIO,
            )
            Spacer(Modifier.weight(1f))
        }

        // --- Camera viewport (between status bar and the collapsed deck bar) ------------
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 50.dp, bottom = 84.dp),
        ) {
            val density = LocalDensity.current
            val viewportPx = with(density) { IntSize(maxWidth.roundToPx(), maxHeight.roundToPx()) }
            val mapWpx = with(density) { mapW.dp.toPx() }
            val mapHpx = with(density) { mapH.dp.toPx() }
            val fitScale = min(
                viewportPx.width.toFloat() * 0.94f / mapWpx.coerceAtLeast(1f),
                viewportPx.height.toFloat() * 0.94f / mapHpx.coerceAtLeast(1f),
            ).coerceAtLeast(0.01f)
            val fitContentW = mapWpx * fitScale
            val fitContentH = mapHpx * fitScale

            val zoomAnim = remember { Animatable(DowBoardCameraMath.MIN_SCALE) }
            val panXAnim = remember { Animatable(0f) }
            val panYAnim = remember { Animatable(0f) }
            val scope = rememberCoroutineScope()
            var userTouchedAt by remember { mutableLongStateOf(0L) }
            var focusJob by remember { mutableStateOf<Job?>(null) }
            var returnZoom by remember { mutableStateOf(DowBoardCameraMath.MIN_SCALE) }
            var returnPan by remember { mutableStateOf(Offset.Zero) }

            fun animateCameraTo(targetZoom: Float, targetPan: Offset, durationMs: Int = 300) {
                scope.launch { zoomAnim.animateTo(targetZoom, tween(durationMs, easing = FastOutSlowInEasing)) }
                scope.launch { panXAnim.animateTo(targetPan.x, tween(durationMs, easing = FastOutSlowInEasing)) }
                scope.launch { panYAnim.animateTo(targetPan.y, tween(durationMs, easing = FastOutSlowInEasing)) }
            }

            fun locationCellRect(id: String): Rect? {
                if (id == DowBoard.COLONY_ID) {
                    return Rect(colonyX, colonyY, colonyX + colonyW, colonyY + colonyH)
                }
                val index = locations.indexOfFirst { it.id == id }
                if (index < 0) return null
                val row = index / cols
                val col = index % cols
                val left = gridLeft + col * (cellW + gap)
                val top = gridTop + row * (cellH + gap)
                return Rect(left, top, left + cellW, top + cellH)
            }

            /**
             * Colony zones in card-local dp, matching DowColonyBoardCard's layout
             * (640x896: occupants band, floor plan, 106dp instrument band, round track).
             */
            fun zone(zone: Rect): Rect = Rect(
                colonyX + zone.left,
                colonyY + zone.top,
                colonyX + zone.right,
                colonyY + zone.bottom,
            )
            val zoneOccupants = Rect(9f, 33f, 568f, 157f)
            val zonePantry = Rect(573f, 33f, 631f, 157f)
            val zoneMorale = Rect(586f, 162f, 631f, 747f)
            val zoneWaste = Rect(78f, 758f, 352f, 808f)
            val zoneObjective = Rect(357f, 758f, 631f, 808f)
            val zoneCrisisSlot = Rect(357f, 813f, 631f, 863f)
            val zoneRound = Rect(9f, 869f, 631f, 887f)
            val zoneFloor = Rect(9f, 162f, 631f, 753f)

            /** Map a mapped animation zone to its card-local rect (colony card 640x896). */
            fun animZoneRect(animZone: DowBoardAnimZone): Rect? = when (animZone) {
                DowBoardAnimZone.COLONY_FLOOR, DowBoardAnimZone.COLONY_DOORS -> zone(zoneFloor)
                DowBoardAnimZone.COLONY_OCCUPANTS -> zone(zoneOccupants)
                DowBoardAnimZone.PANTRY -> zone(zonePantry)
                DowBoardAnimZone.WASTE -> zone(zoneWaste)
                DowBoardAnimZone.CRISIS_SLOT -> zone(zoneCrisisSlot)
                DowBoardAnimZone.MORALE_RAIL -> zone(zoneMorale)
                DowBoardAnimZone.ROUND_TRACK -> zone(zoneRound)
                DowBoardAnimZone.OBJECTIVE -> zone(zoneObjective)
                DowBoardAnimZone.LOCATION -> zone(zoneFloor)
                DowBoardAnimZone.NONE -> null
            }

            fun focusRectFor(f: DowActionFocus): Rect? {
                // Single source of truth: every action type maps to a zone + hold + emphasis.
                val plan = DowBoardInteractionMap.planFor(f.actionType)
                if (plan.zone == DowBoardAnimZone.NONE) return null
                val locationRect = f.locationId?.let(::locationCellRect)
                val onColony = f.locationId == null || f.locationId == DowBoard.COLONY_ID
                // Colony instruments win over the actor's site; so does an actor standing at the
                // colony itself (ability/rest/hand-off read best on the occupant rail).
                if (DowBoardInteractionMap.isColonyInstrument(f.actionType)) {
                    return animZoneRect(plan.zone)
                }
                if (onColony && locationRect != null) {
                    val colonyZone = when (f.actionType) {
                        DowActionTypes.USE_ABILITY, DowActionTypes.TOGGLE_REST,
                        DowActionTypes.HAND_OFF, DowActionTypes.REQUEST_CARD,
                        DowActionTypes.RESPOND_CARD_REQUEST -> zone(zoneOccupants)
                        else -> animZoneRect(plan.zone) ?: locationRect
                    }
                    return colonyZone
                }
                return locationRect ?: animZoneRect(plan.zone)
            }

            // --- The action-focus director: zoom to the event, hold, glide back ----------
            LaunchedEffect(focus?.sequence, animationsEnabled) {
                val f = focus ?: return@LaunchedEffect
                // Director off: consume the focus after a quiet beat so captions/flashes cannot
                // stick around forever when cinematic mode or animations are disabled.
                if (!state.settings.actionFocusEnabled || !animationsEnabled) {
                    delay(900)
                    viewModel.dismissActionFocus(f.sequence)
                    return@LaunchedEffect
                }
                if (state.isOver() || uiState.privacyCurtainForPlayerId != null) {
                    // Never leave a focus behind: the bot gate treats it as unread narration.
                    delay(400)
                    viewModel.dismissActionFocus(f.sequence)
                    return@LaunchedEffect
                }
                // The colony phase owns the camera while its step sequence is running.
                if (uiState.colonyPhaseSequence != null) {
                    viewModel.dismissActionFocus(f.sequence)
                    return@LaunchedEffect
                }
                // A player who is actively navigating owns the camera; the action still has to
                // be consumed so the bot/phase loop keeps moving.
                if (System.currentTimeMillis() - userTouchedAt < 2200L) {
                    delay(250)
                    viewModel.dismissActionFocus(f.sequence)
                    return@LaunchedEffect
                }
                val rect = focusRectFor(f)
                if (rect == null) {
                    viewModel.dismissActionFocus(f.sequence)
                    return@LaunchedEffect
                }
                val mappedHold = DowBoardInteractionMap.planFor(f.actionType).holdMs.coerceIn(800L, 1_700L)
                // Small instruments (pantry, crisis slot, a door) tolerate much deeper zoom than
                // a whole location cell; adaptive caps keep every focus readable, never empty.
                val smallestSide = min(rect.width, rect.height)
                val focusCap = when {
                    smallestSide < 90f -> 7.5f
                    smallestSide < 200f -> 5.5f
                    else -> 3.4f
                }
                val target = DowBoardCameraMath.focusOnRect(
                    rect = rect,
                    mapWidth = mapW,
                    mapHeight = mapH,
                    fitScale = fitScale,
                    viewportWidth = viewportPx.width.toFloat(),
                    viewportHeight = viewportPx.height.toFloat(),
                    fill = 0.82f,
                    maxZoom = focusCap,
                )
                focusJob?.cancel()
                // Remember where the player was looking so the camera glides back there instead
                // of always resetting to the overview.
                if (zoomAnim.value > DowBoardCameraMath.MIN_SCALE + 0.01f) {
                    returnZoom = zoomAnim.value
                    returnPan = Offset(panXAnim.value, panYAnim.value)
                } else {
                    returnZoom = DowBoardCameraMath.MIN_SCALE
                    returnPan = Offset.Zero
                }
                focusJob = scope.launch {
                    coroutineScope {
                        launch { zoomAnim.animateTo(target.zoom, tween(380, easing = FastOutSlowInEasing)) }
                        launch { panXAnim.animateTo(target.pan.x, tween(380, easing = FastOutSlowInEasing)) }
                        launch { panYAnim.animateTo(target.pan.y, tween(380, easing = FastOutSlowInEasing)) }
                    }
                    delay(mappedHold)
                    coroutineScope {
                        launch { zoomAnim.animateTo(returnZoom, tween(500, easing = FastOutSlowInEasing)) }
                        launch { panXAnim.animateTo(returnPan.x, tween(500, easing = FastOutSlowInEasing)) }
                        launch { panYAnim.animateTo(returnPan.y, tween(500, easing = FastOutSlowInEasing)) }
                    }
                    // The caption and any one-shot cinematic end with the hold; the board
                    // dismisses its own focus because the portrait focus pulse never renders here.
                    viewModel.dismissActionFocus(f.sequence)
                }
            }

            // --- Colony phase, step by step on the table ---------------------------------
            // No dialog and no Next button in board mode: each beat zooms to its instrument,
            // holds while the cue plays, glides back, then advances the sequence.
            val colonySequence = uiState.colonyPhaseSequence
            LaunchedEffect(colonySequence?.id, colonySequence?.step) {
                val seq = colonySequence ?: return@LaunchedEffect
                if (uiState.privacyCurtainForPlayerId != null || state.isOver()) return@LaunchedEffect
                val stepPlan = DowBoardInteractionMap.planForColonyStep(seq.step)
                val stepCue = DowColonyPhaseDriver.cueFor(seq, animationsEnabled)
                val stepRect = animZoneRect(stepPlan.zone) ?: zone(zoneFloor)
                val smallest = min(stepRect.width, stepRect.height)
                val cap = when {
                    smallest < 90f -> 7.5f
                    smallest < 200f -> 5.5f
                    else -> 3.4f
                }
                val target = DowBoardCameraMath.focusOnRect(
                    rect = stepRect,
                    mapWidth = mapW,
                    mapHeight = mapH,
                    fitScale = fitScale,
                    viewportWidth = viewportPx.width.toFloat(),
                    viewportHeight = viewportPx.height.toFloat(),
                    fill = 0.82f,
                    maxZoom = cap,
                )
                focusJob?.cancel()
                focusJob = scope.launch {
                    coroutineScope {
                        launch { zoomAnim.animateTo(target.zoom, tween(380, easing = FastOutSlowInEasing)) }
                        launch { panXAnim.animateTo(target.pan.x, tween(380, easing = FastOutSlowInEasing)) }
                        launch { panYAnim.animateTo(target.pan.y, tween(380, easing = FastOutSlowInEasing)) }
                    }
                    delay(stepCue.holdMs)
                    coroutineScope {
                        launch { zoomAnim.animateTo(returnZoom, tween(420, easing = FastOutSlowInEasing)) }
                        launch { panXAnim.animateTo(returnPan.x, tween(420, easing = FastOutSlowInEasing)) }
                        launch { panYAnim.animateTo(returnPan.y, tween(420, easing = FastOutSlowInEasing)) }
                    }
                    viewModel.advanceColonyPhaseStep()
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .testTag("dow_board_camera")
                    .onGloballyPositioned { cameraRootOrigin = it.boundsInRoot().topLeft }
                    .pointerInput(viewportPx, fitContentW, fitContentH) {
                        val w = viewportPx.width.toFloat()
                        val h = viewportPx.height.toFloat()
                        if (w <= 0f || h <= 0f) return@pointerInput
                        detectBoardCameraGestures(
                            onTransform = { centroid, pan, zoom ->
                                userTouchedAt = System.currentTimeMillis()
                                focusJob?.cancel()
                                val (nextZoom, nextPan) = DowBoardCameraMath.applyFocalZoomAndPan(
                                    currentScale = zoomAnim.value,
                                    currentPan = Offset(panXAnim.value, panYAnim.value),
                                    zoomFactor = zoom,
                                    panDelta = pan,
                                    centroid = centroid,
                                    contentWidth = fitContentW,
                                    contentHeight = fitContentH,
                                    viewportWidth = w,
                                    viewportHeight = h,
                                )
                                scope.launch {
                                    zoomAnim.snapTo(nextZoom)
                                    panXAnim.snapTo(nextPan.x)
                                    panYAnim.snapTo(nextPan.y)
                                }
                            },
                            onTap = { pos ->
                                val zone = zoneBounds.zoneAt(cameraRootOrigin + pos)
                                    ?: return@detectBoardCameraGestures
                                when {
                                    zone.startsWith("standee:") -> onSelectSurvivor(zone.removePrefix("standee:"))
                                    zone.startsWith("occupant:") -> onSelectSurvivor(zone.removePrefix("occupant:"))
                                    zone.startsWith("socket:") -> onInspectLocation(zone.split(":").getOrElse(1) { "" })
                                    zone.startsWith("photo:") || zone.startsWith("hazard:") ||
                                        zone.startsWith("search:") -> onInspectLocation(zone.substringAfter(":"))
                                    zone.startsWith("door:") -> doorSheetIndex = zone.removePrefix("door:").toIntOrNull()
                                    zone == "crisis" -> onOpenCrisis()
                                    zone == "objective" -> onOpenObjective()
                                    zone == "waste" -> onCleanWaste()
                                    else -> onOpenColony()
                                }
                            },
                            onDoubleTap = { anchor ->
                                userTouchedAt = System.currentTimeMillis()
                                focusJob?.cancel()
                                if (zoomAnim.value > 1.4f) {
                                    animateCameraTo(DowBoardCameraMath.MIN_SCALE, Offset.Zero)
                                } else {
                                    val target = 3.2f
                                    val pan = DowBoardCameraMath.panToAnchor(
                                        anchor = anchor,
                                        currentScale = zoomAnim.value,
                                        currentPan = Offset(panXAnim.value, panYAnim.value),
                                        targetScale = target,
                                        contentWidth = fitContentW,
                                        contentHeight = fitContentH,
                                        viewportWidth = w,
                                        viewportHeight = h,
                                    )
                                    animateCameraTo(target, pan)
                                }
                            },
                        )
                    },
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .requiredSize(mapW.dp, mapH.dp)
                            .graphicsLayer {
                                val s = fitScale * zoomAnim.value
                                scaleX = s
                                scaleY = s
                                translationX = panXAnim.value
                                translationY = panYAnim.value
                            },
                    ) {
                        // Table + printed sheet beneath the cards
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(p.FrostTableSlate, p.FrostTableNight),
                                    center = center,
                                    radius = size.maxDimension * 0.7f,
                                ),
                            )
                            val rng = Random(1954L)
                            repeat(40) {
                                val y = rng.nextFloat() * size.height
                                drawLine(
                                    color = p.FrostTableBorder.copy(alpha = 0.12f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y + (rng.nextFloat() - 0.5f) * 30f),
                                    strokeWidth = 1f + rng.nextFloat() * 2f,
                                )
                            }
                            val sheetInset = mapW.dp.toPx() * 0.025f
                            drawRoundRect(
                                color = p.SnowdriftPaper.copy(alpha = 0.05f),
                                topLeft = Offset(sheetInset, sheetInset),
                                size = androidx.compose.ui.geometry.Size(size.width - sheetInset * 2f, size.height - sheetInset * 2f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(mapW.dp.toPx() * 0.02f, mapW.dp.toPx() * 0.02f),
                            )
                            repeat(60) {
                                drawCircle(
                                    color = p.SnowdriftPaper.copy(alpha = 0.05f + rng.nextFloat() * 0.08f),
                                    radius = 1f + rng.nextFloat() * 3f,
                                    center = Offset(rng.nextFloat() * size.width, rng.nextFloat() * size.height),
                                )
                            }
                        }

                        // Every outskirts dossier, always visible.
                        locations.forEachIndexed { index, def ->
                            val row = index / cols
                            val col = index % cols
                            val locState = state.locations[def.id] ?: DowLocationState(id = def.id)
                            Box(
                                modifier = Modifier
                                    .offset(
                                        x = (gridLeft + col * (cellW + gap)).dp,
                                        y = (gridTop + row * (cellH + gap)).dp,
                                    )
                                    .size(cellW.dp, cellH.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                DowLocationDossierCard(
                                    def = def,
                                    locState = locState,
                                    state = state,
                                    locationNumber = index + 1,
                                    selectedSurvivorId = selectedSurvivorId,
                                    isFocused = selectedLocationId == def.id,
                                    strings = strings,
                                    animationsEnabled = animationsEnabled,
                                    zoneBounds = zoneBounds,
                                )
                            }
                        }

                        // The colony board, with its crisis slot, on the east side of the shelf.
                        Box(
                            modifier = Modifier
                                .offset(x = colonyX.dp, y = colonyY.dp)
                                .size(colonyW.dp, colonyH.dp),
                        ) {
                            DowColonyBoardCard(
                                state = state,
                                strings = strings,
                                selectedSurvivorId = selectedSurvivorId,
                                zoneBounds = zoneBounds,
                            )
                        }
                    }
                }

                // Action banner: always visible for bot and player actions while the director
                // holds, so every turn reads as a deliberate beat even on a busy table.
                AnimatedVisibility(
                    visible = focus != null && animationsEnabled,
                    enter = fadeIn(tween(160, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it / 2 },
                    exit = fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                        slideOutVertically(tween(160, easing = FastOutSlowInEasing)) { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .testTag("dow_board_focus_banner"),
                ) {
                    val f = focus
                    if (f != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = p.FrostTableNight.copy(alpha = 0.9f),
                            border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.75f)),
                            shadowElevation = 8.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val actorName = focusSurvivorName ?: state.activePlayer()?.name
                                if (actorName != null) {
                                    Text(
                                        text = actorName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = p.GlacierIce,
                                        maxLines = 1,
                                    )
                                    Text(text = "·", fontSize = 11.sp, color = p.GlacierIce)
                                }
                                Text(
                                    text = if (strings.isPersian) f.labelFa else f.labelEn,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = BurnishedGoldBright,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // Live zoom readout (screen-space, above the table).
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                    shape = RoundedCornerShape(7.dp),
                    color = p.FrostTableNight.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, p.FrostTableBorder),
                ) {
                    Text(
                        text = "${strings.digit(String.format(java.util.Locale.US, "%.1f", zoomAnim.value))}×",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BurnishedGoldBright,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                // Zoom controls, bottom-left so the colony board on the east side stays clear.
                Column(
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DowBoardZoomButton(
                        icon = { Icon(Icons.Default.Add, contentDescription = strings.t("Zoom in", "بزرگ‌نمایی"), modifier = Modifier.size(20.dp)) },
                        enabled = zoomAnim.value < DowBoardCameraMath.MAX_SCALE - 0.01f,
                        testTag = "dow_board_zoom_in",
                    ) {
                        userTouchedAt = System.currentTimeMillis()
                        // Bigger steps while far out, finer steps near the inspection range.
                        val step = if (zoomAnim.value < 2.2f) 1.7f else 1.45f
                        val target = (zoomAnim.value * step).coerceAtMost(DowBoardCameraMath.MAX_SCALE)
                        val pan = DowBoardCameraMath.clampPan(
                            rawPan = Offset(panXAnim.value, panYAnim.value),
                            scale = target,
                            contentWidth = fitContentW,
                            contentHeight = fitContentH,
                            viewportWidth = viewportPx.width.toFloat(),
                            viewportHeight = viewportPx.height.toFloat(),
                        )
                        animateCameraTo(target, pan)
                    }
                    DowBoardZoomButton(
                        icon = { Icon(Icons.Default.Remove, contentDescription = strings.t("Zoom out", "کوچک‌نمایی"), modifier = Modifier.size(20.dp)) },
                        enabled = zoomAnim.value > DowBoardCameraMath.MIN_SCALE + 0.01f,
                        testTag = "dow_board_zoom_out",
                    ) {
                        userTouchedAt = System.currentTimeMillis()
                        val step = if (zoomAnim.value > 3.2f) 1.45f else 1.7f
                        val target = (zoomAnim.value / step).coerceAtLeast(DowBoardCameraMath.MIN_SCALE)
                        val pan = DowBoardCameraMath.clampPan(
                            rawPan = Offset(panXAnim.value, panYAnim.value),
                            scale = target,
                            contentWidth = fitContentW,
                            contentHeight = fitContentH,
                            viewportWidth = viewportPx.width.toFloat(),
                            viewportHeight = viewportPx.height.toFloat(),
                        )
                        animateCameraTo(target, pan)
                    }
                    DowBoardZoomButton(
                        icon = { Icon(Icons.Default.CenterFocusStrong, contentDescription = strings.overview, modifier = Modifier.size(20.dp)) },
                        enabled = true,
                        testTag = "dow_board_zoom_fit",
                    ) {
                        userTouchedAt = System.currentTimeMillis()
                        focusJob?.cancel()
                        animateCameraTo(DowBoardCameraMath.MIN_SCALE, Offset.Zero)
                    }
                }

                // Colony phase chapter rail: five pips and the localized cue copy, bottom-center.
                DowBoardColonyChapter(
                    sequence = uiState.colonyPhaseSequence,
                    strings = strings,
                    modifier = Modifier,
                )

                // Ability cinematic: family glyph + caption, keyed to the focus sequence.
                DowAbilityFlashOverlay(
                    sequence = focus?.sequence?.takeIf { it > 0 && focus.actionType == DowActionTypes.USE_ABILITY },
                    abilityKind = focusSurvivorDef?.abilityKind,
                    survivorName = focusSurvivorName,
                    animationsEnabled = animationsEnabled,
                    strings = strings,
                    modifier = Modifier,
                )

                // Door action sheet (colony board): honest per-door barricade + colony attack.
                val openDoor = doorSheetIndex
                if (openDoor != null) {
                    val doorZombies = state.colony.entranceZombies.getOrElse(openDoor) { 0 }
                    val doorBarricades = state.colony.entranceBarricades.getOrElse(openDoor) { 0 }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(8.dp)
                            .fillMaxWidth(0.94f)
                            .testTag("dow_board_door_sheet"),
                        shape = RoundedCornerShape(12.dp),
                        color = p.FrostTableSlate,
                        border = BorderStroke(1.4.dp, BurnishedGold.copy(alpha = 0.7f)),
                        shadowElevation = 8.dp,
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${strings.doorLabel(openDoor)} · ${strings.zombies} ${strings.digit(doorZombies)} · ${strings.barricade} ${strings.digit(doorBarricades)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = p.SnowdriftPaper,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable {
                                            onBarricadeDoor(openDoor)
                                            doorSheetIndex = null
                                        }
                                        .testTag("dow_board_door_barricade"),
                                    shape = RoundedCornerShape(9.dp),
                                    color = p.BarricadeTimber.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, p.BarricadeTimber),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = strings.barricadeDoorLabel(openDoor),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = p.SnowdriftPaper,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable {
                                            onAttackColony()
                                            doorSheetIndex = null
                                        }
                                        .testTag("dow_board_door_attack"),
                                    shape = RoundedCornerShape(9.dp),
                                    color = p.BiohazardCrimson.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, p.BiohazardCrimson),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = strings.t("Attack fullest door", "حمله به پرترین در"),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = p.SnowdriftPaper,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clickable { doorSheetIndex = null }
                                        .testTag("dow_board_door_close"),
                                    shape = RoundedCornerShape(9.dp),
                                    color = p.FrostTableNight,
                                    border = BorderStroke(1.dp, p.FrostTableBorder),
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                        Text(text = strings.close, fontSize = 11.sp, color = p.SnowdriftPaper)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Screen-space state stamp: morale/food/waste/crisis/zombie/verdict beats.
        DowBoardEventFxLayer(
            event = fxEvent,
            strings = strings,
            animationsEnabled = animationsEnabled,
            onFinished = { fxEvent = null },
            modifier = Modifier.fillMaxSize(),
        )

        // --- Embedded command deck: hand, survivors, dice, every action, End Turn --------
        // The whole standalone board session runs from here; the sheet starts collapsed so the
        // table stays visible and can be pulled up for cards and survivors.
        Box(modifier = Modifier.fillMaxSize()) {
            DowCommandDeckPanel(
                state = state,
                viewer = viewer,
                isMyTurn = isMyTurn,
                selectedSurvivorId = selectedSurvivorId,
                selectedDieIndex = uiState.selectedDieIndex,
                selectedCardIds = uiState.selectedCardIds,
                canHostKick = canHostKick,
                strings = strings,
                onSelectDie = viewModel::selectDie,
                onSelectSurvivor = onSelectSurvivor,
                onToggleCard = viewModel::toggleCardSelection,
                onAttackZombie = viewModel::attackZombie,
                onSearch = { noise -> viewModel.search(noise) },
                onBarricade = { viewModel.barricade() },
                onCleanWaste = viewModel::cleanWaste,
                onUseAbility = viewModel::useAbility,
                onPlayItem = { itemId, targetSurvivorId ->
                    viewModel.playItem(itemId = itemId, targetSurvivorId = targetSurvivorId, locationId = selectedSurvivor?.locationId)
                },
                onAddSelectedToCrisis = viewModel::addSelectedCardsToCrisis,
                onSpendFood = viewModel::spendFood,
                onBuildImprovement = viewModel::buildImprovement,
                onContainRaxxon = viewModel::containRaxxon,
                onVoteToExile = { playerId -> viewModel.voteToExile(playerId) },
                onKickPlayer = viewModel::kickPlayerAndReplaceWithBot,
                onEndTurn = viewModel::endTurn,
                onResolveColonyPhase = viewModel::resolveColonyPhase,
                swipeResizable = true,
                initialRest = DowTrayRest.COLLAPSED,
                onOpenCrisisOverlay = onOpenCrisis,
                onOpenBetrayerPanel = {},
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Compact instrument chip for the board's top bar — icon first, then label and value. */
@Composable
private fun BoardStatusChip(
    label: String,
    value: String,
    tint: androidx.compose.ui.graphics.Color,
    glyph: DowBoardGlyphKind,
) {
    val p = DeadOfWinterPalette
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = p.FrostTableNight.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Canvas(modifier = Modifier.size(13.dp)) { drawBoardGlyph(glyph, tint) }
            Text(text = label, fontSize = 10.sp, color = p.SnowdriftPaper.copy(alpha = 0.75f), maxLines = 1)
            if (value.isNotEmpty()) {
                Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Black, color = tint, maxLines = 1)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun DowBoardZoomButton(
    icon: @Composable () -> Unit,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val p = DeadOfWinterPalette
    Surface(
        modifier = Modifier.size(48.dp).clickable(enabled = enabled, onClick = onClick).testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) p.FrostTableSlate else p.FrostTableNight.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, if (enabled) BurnishedGold.copy(alpha = 0.7f) else p.FrostTableBorder),
    ) {
        Box(contentAlignment = Alignment.Center) { icon() }
    }
}