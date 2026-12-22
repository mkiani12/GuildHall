package com.example.games.deadofwinter.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.ui.GameLandscapeImmersiveEffect
import com.example.core.ui.GuildInGameMenuSheet
import com.example.core.ui.GuildMenuActionItem
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.core.ui.LeaveTableConfirmDialog
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.core.multiplayer.model.GameMode
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.debug.DowDebugCategory
import com.example.games.deadofwinter.debug.DowDebug
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowBetrayalEngine
import com.example.games.deadofwinter.engine.DowDiceSystem
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowAbilityCardPickerDialog
import com.example.games.deadofwinter.ui.components.DowAbilityDicePickerDialog
import com.example.games.deadofwinter.ui.components.DowSearchBonusPromptDialog
import com.example.games.deadofwinter.ui.components.DowActionStoryOverlay
import com.example.games.deadofwinter.ui.components.DowActionFocusPulse
import com.example.games.deadofwinter.ui.components.DowArchiveDialog
import com.example.games.deadofwinter.ui.components.DowArchiveTab
import com.example.games.deadofwinter.ui.components.DowBetrayerSecretPanel
import com.example.games.deadofwinter.ui.components.DowBiteSpreadDialog
import com.example.games.deadofwinter.ui.components.DowBiteSpreadNotice
import com.example.games.deadofwinter.ui.components.DowBoardFxEvent
import com.example.games.deadofwinter.ui.components.DowBoardFxKind
import com.example.games.deadofwinter.ui.components.DowBotActionStageBanner
import com.example.games.deadofwinter.ui.components.DowBotActionTicker
import com.example.games.deadofwinter.ui.components.DowCardRequestDialog
import com.example.games.deadofwinter.ui.components.DowCollapsedDockPullTab
import com.example.games.deadofwinter.ui.components.DowColonyPhaseDriver
import com.example.games.deadofwinter.ui.components.DowColonyPhaseReportDialog
import com.example.games.deadofwinter.ui.components.DowCrisisBoardOverlay
import com.example.games.deadofwinter.ui.components.DowCrisisIntelRevealDialog
import com.example.games.deadofwinter.ui.components.DowCrisisResolutionLogSheet
import com.example.games.deadofwinter.ui.components.DowCrossroadsDeckDrawer
import com.example.games.deadofwinter.ui.components.DowDebugPanel
import com.example.games.deadofwinter.ui.components.DowDebugPanelDialog
import com.example.games.deadofwinter.ui.components.DowCrossroadsEventModal
import com.example.games.deadofwinter.ui.components.DowExileVotingOverlay
import com.example.games.deadofwinter.ui.components.DowExpandedDockEdgeHandle
import com.example.games.deadofwinter.ui.components.DowExposureRollStrip
import com.example.games.deadofwinter.ui.components.DowExposureRollEvent
import com.example.games.deadofwinter.ui.components.DowExposureRollOverlay
import com.example.games.deadofwinter.ui.components.DowLandscapeCommandDock
import com.example.games.deadofwinter.ui.components.DowLandscapeTopHud
import com.example.games.deadofwinter.ui.components.DowLocationInspectorDialog
import com.example.games.deadofwinter.ui.components.DowMotionEaseOut
import com.example.games.deadofwinter.ui.components.DowPanicOverlay
import com.example.games.deadofwinter.ui.components.DowPrivacyCurtainDialog
import com.example.games.deadofwinter.ui.components.DowRivalsSheet
import com.example.games.deadofwinter.ui.components.DowScavengerDrawModal
import com.example.games.deadofwinter.ui.components.DowSearchDialog
import com.example.games.deadofwinter.ui.components.DowSnowboundTownMap
import com.example.games.deadofwinter.ui.components.DowStarvationPenaltyOverlay
import com.example.games.deadofwinter.ui.components.DowSurvivorDetailSheet
import com.example.games.deadofwinter.ui.components.DowSnowLogSheet
import com.example.games.deadofwinter.ui.components.DowStoryObjectiveDialog
import com.example.games.deadofwinter.ui.components.DowSecretObjectiveDialog
import com.example.games.deadofwinter.ui.components.DowVictoryOverlay
import com.example.games.deadofwinter.viewmodel.DowActionFeedback
import com.example.games.deadofwinter.viewmodel.DowActionFocus
import com.example.games.deadofwinter.viewmodel.DowBotPacing
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import com.example.hub.RoomChatModalSheet
import kotlinx.coroutines.delay

/**
 * Unified Fullscreen Landscape Dead of Winter Match Workspace (modeled on Risk's benchmark ergonomics):
 * - Auto-locks to immersive fullscreen horizontal landscape (`SCREEN_ORIENTATION_SENSOR_LANDSCAPE`)
 * - Slim single-row Top Telemetry HUD with live Morale, Crisis, Food, Waste, Panic & quick tools
 * - Full-height zoomable Illustrated Snowbound Town Map with always-visible threat/survivor/Colony vision
 * - Collapsible Right Tactical Command Dock (pinned Action Dice + Squad / Actions / Hand + End Turn)
 * - Zero-reflow floating notification, bot stage, exposure roll, and on-map Colony Phase layers
 * - Complete parity for all base, Long Night, Warring Colonies, Pass-and-Play, Nearby, and Online features
 */
@Composable
fun DowMatchWorkspaceScreen(
    uiState: DowUiState,
    nearbyState: NearbyConnectionUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    activeOnlineHostUid: String?,
    currentOnlineUid: String?,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    roomChatState: RoomChatUiState,
    onSendRoomChat: (String) -> Unit,
    onSetRoomChatOpen: (Boolean) -> Unit,
    onClearRoomChatError: () -> Unit,
    onExitToHub: () -> Unit,
    onTerminateMatchAsHost: () -> Unit,
) {
    // Engage immersive sticky fullscreen & lock horizontal landscape matching Risk's war-table UX
    GameLandscapeImmersiveEffect()

    val appStrings = LocalAppStrings.current
    val isDarkTheme = LocalIsDarkTheme.current
    val state = if (uiState.animationsEnabled) {
        uiState.colonyPhaseSequence?.let { seq ->
            seq.report.frames.getOrNull(seq.step.index)
        } ?: uiState.gameState
    } else {
        uiState.gameState
    }

    var isDockExpanded by rememberSaveable { mutableStateOf(true) }
    var focusedLocationId by rememberSaveable { mutableStateOf<String?>(null) }
    var focusedGateIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    var showLeaveConfirm by rememberSaveable { mutableStateOf(false) }
    var showMatchMenu by rememberSaveable { mutableStateOf(false) }
    var showCrisisResolutionLog by rememberSaveable { mutableStateOf(false) }
    var showSnowLog by rememberSaveable { mutableStateOf(false) }
    var showArchive by rememberSaveable { mutableStateOf(false) }
    var showRivalsSheet by rememberSaveable { mutableStateOf(false) }
    var showStoryObjective by rememberSaveable { mutableStateOf(false) }
    var showSecretObjective by rememberSaveable { mutableStateOf(false) }
    var showDebugPanel by rememberSaveable { mutableStateOf(false) }
    var debugInitialTab by rememberSaveable { mutableStateOf("STATE") }
    var showCrossroadsDrawer by rememberSaveable { mutableStateOf(false) }
    var showCrossroadsEvent by rememberSaveable { mutableStateOf(false) }
    var showBetrayerPanel by rememberSaveable { mutableStateOf(false) }
    var manualCrisisOverlayOpen by rememberSaveable { mutableStateOf(false) }
    var manualExileOverlayOpen by rememberSaveable { mutableStateOf(false) }
    var manualPanicOverlayOpen by rememberSaveable { mutableStateOf(false) }
    var inspectedLocationId by rememberSaveable { mutableStateOf<String?>(null) }
    var detailSurvivorId by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = !showLeaveConfirm) {
        when {
            showDebugPanel -> showDebugPanel = false
            showSnowLog -> showSnowLog = false
            showSecretObjective -> showSecretObjective = false
            showMatchMenu -> showMatchMenu = false
            showRivalsSheet -> showRivalsSheet = false
            showStoryObjective -> showStoryObjective = false
            showCrisisResolutionLog -> showCrisisResolutionLog = false
            showBetrayerPanel -> showBetrayerPanel = false
            manualPanicOverlayOpen -> manualPanicOverlayOpen = false
            manualExileOverlayOpen -> {
                manualExileOverlayOpen = false
                viewModel.setManualExileOverlayOpen(false)
            }
            uiState.lastExileVerdict != null -> viewModel.dismissExileVerdict()
            uiState.moraleTargetedExilePrompt != null -> viewModel.dismissMoraleExilePrompt()
            uiState.colonyPhaseSequence != null -> viewModel.skipColonyPhaseSequence()
            manualCrisisOverlayOpen -> manualCrisisOverlayOpen = false
            uiState.crisisBoardOverlayRound != null -> viewModel.dismissCrisisBoardOverlay()
            detailSurvivorId != null -> detailSurvivorId = null
            inspectedLocationId != null -> inspectedLocationId = null
            focusedLocationId != null -> {
                focusedLocationId = null
                focusedGateIndex = null
            }
            showCrossroadsDrawer -> showCrossroadsDrawer = false
            showArchive -> showArchive = false
            else -> showLeaveConfirm = true
        }
    }

    if (state == null) {
        TabletopAtmosphereBackground(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = BurnishedGold)
                    Text(
                        text = strings.t("Preparing the Colony table…", "در حال آماده‌سازی میز کلنی…"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
        return
    }

    val viewer = state.playerById(uiState.viewingPlayerId)
        ?: state.activePlayer()
        ?: state.players.firstOrNull()
    val activePlayer = state.activePlayer()
    val isMyTurn = state.phaseEnum() == DowPhase.PLAYER_TURNS &&
        activePlayer != null &&
        !activePlayer.isBot &&
        activePlayer.id == viewer?.id

    val selectedSurvivor = viewer?.survivorById(uiState.selectedSurvivorId)
        ?: viewer?.livingSurvivors()?.firstOrNull()
    val selectedDieVal = viewer?.unusedDice?.getOrNull(uiState.selectedDieIndex)

    val canAccessBetrayer = remember(state, viewer?.id) {
        DowBetrayalEngine.canAccessBetrayerPanel(state, viewer?.id)
    }

    val debugTabRequest by DowDebug.panelTabRequest.collectAsState()
    LaunchedEffect(debugTabRequest) {
        val requested = debugTabRequest ?: return@LaunchedEffect
        if (DowDebug.isDebugBuild) {
            debugInitialTab = requested
            showDebugPanel = true
            DowDebug.log(DowDebugCategory.UI, "Debug panel opened via request", "tab=$requested")
        }
        DowDebug.clearPanelRequest()
    }

    LaunchedEffect(viewer?.id, canAccessBetrayer) {
        if (!canAccessBetrayer) showBetrayerPanel = false
    }
    LaunchedEffect(uiState.privacyCurtainForPlayerId) {
        if (uiState.privacyCurtainForPlayerId != null) {
            showRivalsSheet = false
            detailSurvivorId = null
            focusedLocationId = null
            focusedGateIndex = null
        }
    }
    LaunchedEffect(state.activeCrossroads?.cardId) {
        if (state.activeCrossroads != null) {
            showCrossroadsDrawer = false
            showCrossroadsEvent = true
        } else {
            showCrossroadsEvent = false
        }
    }
    LaunchedEffect(viewer?.id, state.revision, uiState.selectedSurvivorId) {
        val currentValid = viewer?.survivorById(uiState.selectedSurvivorId)?.isAlive() == true
        if (!currentValid) {
            viewer?.livingSurvivors()?.firstOrNull()?.let { firstAlive ->
                viewModel.selectSurvivor(firstAlive.instanceId)
            }
        }
    }

    // Drive on-map Colony Phase storyboard chapters automatically so every step animates on the board
    val colonySequence = uiState.colonyPhaseSequence
    LaunchedEffect(colonySequence?.step, uiState.animationsEnabled, uiState.privacyCurtainForPlayerId) {
        val seq = colonySequence ?: return@LaunchedEffect
        if (uiState.privacyCurtainForPlayerId != null) return@LaunchedEffect
        val cue = DowColonyPhaseDriver.cueFor(seq, uiState.animationsEnabled)
        delay(cue.holdMs)
        viewModel.advanceColonyPhaseStep()
    }

    // Live On-Map Event FX beats (Morale, Food, Waste, Zombies shifts)
    var fxCounter by remember { mutableLongStateOf(0L) }
    var activeBoardFx by remember { mutableStateOf<DowBoardFxEvent?>(null) }
    var prevMorale by remember(state.sessionId) { mutableIntStateOf(state.colony.morale) }
    var prevFood by remember(state.sessionId) { mutableIntStateOf(state.colony.food) }
    var prevWaste by remember(state.sessionId) { mutableIntStateOf(state.colony.waste.size) }
    var prevZombies by remember(state.sessionId) { mutableIntStateOf(DowActionFeedback.totalZombies(state)) }

    LaunchedEffect(state.revision) {
        val curMorale = state.colony.morale
        val curFood = state.colony.food
        val curWaste = state.colony.waste.size
        val curZombies = DowActionFeedback.totalZombies(state)
        val dm = curMorale - prevMorale
        val df = curFood - prevFood
        val dw = curWaste - prevWaste
        val dz = curZombies - prevZombies
        prevMorale = curMorale
        prevFood = curFood
        prevWaste = curWaste
        prevZombies = curZombies

        val nextFx = when {
            dm != 0 -> DowBoardFxEvent(++fxCounter, DowBoardFxKind.MORALE, "Morale", "روحیه", dm)
            dz != 0 -> DowBoardFxEvent(++fxCounter, DowBoardFxKind.ZOMBIES, "Zombies", "زامبی‌ها", dz)
            df != 0 -> DowBoardFxEvent(++fxCounter, DowBoardFxKind.FOOD, "Food", "غذا", df)
            dw != 0 -> DowBoardFxEvent(++fxCounter, DowBoardFxKind.WASTE, "Waste", "زباله", dw)
            else -> null
        }
        if (nextFx != null) activeBoardFx = nextFx
    }

    val isOnlineMode = state.modeEnum() == GameMode.ONLINE
    val isOnlineHost = isOnlineMode &&
        !activeOnlineHostUid.isNullOrBlank() &&
        activeOnlineHostUid == currentOnlineUid &&
        !state.isOver()
    val isNearbyHost = state.modeEnum() == GameMode.NEARBY_LOCAL &&
        nearbyState.role == NearbyRole.HOST &&
        !state.isOver()

    // Auto-dismiss transient toast messages without ever shifting the map
    LaunchedEffect(uiState.bannerMessage) {
        if (uiState.bannerMessage != null) {
            delay(4_500L)
            viewModel.dismissBanner()
        }
    }
    var lastBannerMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(uiState.bannerMessage) {
        if (uiState.bannerMessage != null) lastBannerMessage = uiState.bannerMessage
    }

    var rollToastVisible by remember { mutableStateOf(false) }
    LaunchedEffect(state.revision, uiState.lastRolls) {
        if (uiState.lastRolls.isNotEmpty()) {
            rollToastVisible = true
            delay(3_200L)
            rollToastVisible = false
        } else {
            rollToastVisible = false
        }
    }
    // The d12 is owned by the story flow: it plays only after its action's 7-second story ends,
    // so it can never roll out of context while bots are acting or another story is queued.
    val activeExposureRoll = uiState.activeExposureRoll
    val exposureRollEvent = activeExposureRoll?.let { event ->
        DowExposureRollEvent(
            id = event.id,
            roll = event.roll,
            contextEn = event.contextEn,
            contextFa = event.contextFa,
        )
    }
    val exposureRollOverlayVisible = exposureRollEvent != null
    val activeActionStory = uiState.actionStories.firstOrNull()
    val storyStageActive = activeActionStory != null || exposureRollEvent != null
    val actionStoryVisible = activeActionStory != null &&
        exposureRollEvent == null &&
        uiState.privacyCurtainForPlayerId == null &&
        !state.isOver()

    val narrationBlockedByModal = state.activeCrossroads != null ||
        state.activePanic != null ||
        state.pendingSearch?.playerId == viewer?.id ||
        state.pendingExile != null ||
        inspectedLocationId != null ||
        manualCrisisOverlayOpen ||
        manualPanicOverlayOpen ||
        manualExileOverlayOpen ||
        showCrossroadsDrawer ||
        showRivalsSheet ||
        detailSurvivorId != null ||
        showBetrayerPanel ||
        uiState.colonyReport != null ||
        uiState.starvationPenaltyReport != null ||
        uiState.crisisBoardOverlayRound != null ||
        uiState.lastExileVerdict != null ||
        uiState.moraleTargetedExilePrompt != null ||
        showMatchMenu || showStoryObjective || showSecretObjective || showArchive || showCrisisResolutionLog ||
        showSnowLog

    LaunchedEffect(narrationBlockedByModal) {
        if (narrationBlockedByModal) viewModel.clearBotActionNotices()
    }
    LaunchedEffect(storyStageActive) {
        if (storyStageActive) activeBoardFx = null
    }
    val inspectionPaused = inspectedLocationId != null || detailSurvivorId != null ||
        exposureRollOverlayVisible || showDebugPanel || manualCrisisOverlayOpen ||
        manualPanicOverlayOpen || manualExileOverlayOpen || showCrossroadsDrawer ||
        showRivalsSheet || showBetrayerPanel || showMatchMenu || showStoryObjective || showSecretObjective ||
        showArchive || showCrisisResolutionLog || showSnowLog || showLeaveConfirm
    DisposableEffect(inspectionPaused) {
        viewModel.setPresentationPaused(inspectionPaused)
        onDispose { viewModel.setPresentationPaused(false) }
    }

    val showWorkspaceOverlays = !narrationBlockedByModal &&
        uiState.privacyCurtainForPlayerId == null &&
        !state.isOver()
    // While the 7s story card or the d12 roll owns the stage, no secondary box may sit under it.
    val showFloatingBoxes = showWorkspaceOverlays && !storyStageActive
    val tickerVisible = uiState.animationsEnabled &&
        uiState.botActionNotices.isNotEmpty() &&
        showFloatingBoxes
    val botStageVisible = showFloatingBoxes &&
        (uiState.activeBotBeat != null || (uiState.isBotThinking && activePlayer?.isBot == true))

    val activeDotColor = when (state.phaseEnum()) {
        DowPhase.PLAYER_TURNS -> activePlayer?.let { DeadOfWinterPalette.standeeColor(it.colorIndex) } ?: BurnishedGold
        DowPhase.COLONY_PHASE -> BurnishedGoldBright
        DowPhase.GAME_OVER -> DeadOfWinterPalette.BiohazardCrimson
    }

    TabletopAtmosphereBackground(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dow_match_workspace"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Slim Single-Row Landscape Telemetry HUD
            DowLandscapeTopHud(
                state = state,
                strings = strings,
                soundEnabled = soundEnabled,
                canAccessBetrayer = canAccessBetrayer,
                showChatButton = isOnlineMode && uiState.activeOnlineRoomCode != null,
                unreadChatCount = roomChatState.unreadCount,
                onBackPressed = { showLeaveConfirm = true },
                onToggleSound = onToggleSound,
                onOpenChat = { onSetRoomChatOpen(true) },
                onOpenCrisis = { manualCrisisOverlayOpen = true },
                onOpenCrisisLog = { showCrisisResolutionLog = true },
                onOpenSnowLog = { showSnowLog = true },
                onOpenPanic = { manualPanicOverlayOpen = true },
                onOpenCrossroads = { showCrossroadsDrawer = true },
                onOpenRivals = { showRivalsSheet = true },
                onOpenBetrayer = { if (canAccessBetrayer) showBetrayerPanel = true },
                onOpenRules = { showArchive = true },
                onOpenMatchMenu = { showMatchMenu = true },
                onOpenStory = {
                    showStoryObjective = true
                    showSecretObjective = false
                    DowDebug.log(DowDebugCategory.UI, "Story chip opened story overlay")
                },
                viewingPlayer = viewer,
                onOpenSecretObjective = {
                    showSecretObjective = !showSecretObjective
                    showStoryObjective = false
                    DowDebug.log(DowDebugCategory.UI, "Secret chip toggled secret overlay", "open=$showSecretObjective")
                },
                showDebugButton = DowDebug.isDebugBuild,
                onOpenDebug = {
                    debugInitialTab = "STATE"
                    showDebugPanel = true
                    DowDebug.log(DowDebugCategory.UI, "Debug HUD button tapped")
                },
            )

            // 2. Main Horizontal Survival War-Table: Full-Height Snowbound Town Map + Collapsible Right Dock
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                val adaptiveDockWidth = when {
                    maxWidth >= 760.dp -> 276.dp
                    maxWidth >= 600.dp -> 236.dp
                    else -> 200.dp
                }
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clipToBounds(),
                    ) {
                    DowSnowboundTownMap(
                        state = state,
                        viewer = viewer,
                        selectedSurvivor = selectedSurvivor,
                        selectedDieValue = selectedDieVal,
                        isMyTurn = isMyTurn,
                        animationsEnabled = uiState.animationsEnabled,
                        actionFocus = uiState.actionFocus,
                        colonyPhaseSequence = colonySequence,
                        highlightedLocationIds = uiState.activeBotBeat?.highlightedLocationIds().orEmpty(),
                        focusedLocationId = focusedLocationId,
                        focusedGateIndex = focusedGateIndex,
                        boardFxEvent = if (showFloatingBoxes) activeBoardFx else null,
                        strings = strings,
                        onTapLocation = { locId ->
                            DowDebug.log(DowDebugCategory.UI, "Map location tapped", "loc=$locId focused=$focusedLocationId gate=$focusedGateIndex")
                            viewModel.selectLocation(locId)
                            if (focusedLocationId == locId && focusedGateIndex == null) {
                                inspectedLocationId = locId
                            } else {
                                focusedLocationId = locId
                                focusedGateIndex = null
                            }
                        },
                        onTapColonyGate = { gateIdx ->
                            viewModel.selectLocation(DowBoard.COLONY_ID)
                            focusedLocationId = DowBoard.COLONY_ID
                            focusedGateIndex = gateIdx
                        },
                        onDismissFocus = {
                            focusedLocationId = null
                            focusedGateIndex = null
                        },
                        onSelectSurvivor = { survId ->
                            viewModel.selectSurvivor(survId)
                            val surv = state.allSurvivors().firstOrNull { it.second.instanceId == survId }?.second
                            if (surv != null) {
                                viewModel.selectLocation(surv.locationId)
                            }
                        },
                        onInspectSurvivor = { survId ->
                            DowDebug.log(DowDebugCategory.UI, "Survivor token inspected", "survivor=$survId")
                            detailSurvivorId = survId
                        },
                        onMoveHere = { destId, fuelId ->
                            viewModel.moveSelected(destId, fuelId)
                            focusedLocationId = destId
                            focusedGateIndex = null
                        },
                        onSearchHere = { viewModel.search(0) },
                        onAttackZombie = viewModel::attackZombie,
                        onBarricade = { gateIdx -> viewModel.barricade(gateIdx) },
                        onCleanWaste = viewModel::cleanWaste,
                        onContainRaxxon = viewModel::containRaxxon,
                        onInspectLocation = { locId ->
                            DowDebug.log(DowDebugCategory.UI, "Location inspector opened", "loc=$locId")
                            focusedLocationId = null
                            focusedGateIndex = null
                            viewModel.selectLocation(locId)
                            inspectedLocationId = locId
                        },
                        onBoardFxFinished = { activeBoardFx = null },
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Compact Skip/Next control when Colony Phase storyboard is playing on the map
                    if (colonySequence != null && uiState.privacyCurtainForPlayerId == null && !state.isOver()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = if (isDockExpanded) 10.dp else 56.dp, bottom = 10.dp)
                                .testTag("dow_colony_phase_skip_pill"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(horizontal = 4.dp),
                            ) {
                                TextButton(onClick = viewModel::advanceColonyPhaseStep) {
                                    Text(
                                        text = strings.next,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = BurnishedGoldBright,
                                    )
                                }
                                TextButton(onClick = viewModel::skipColonyPhaseSequence) {
                                    Text(
                                        text = strings.t("Skip", "رد شدن"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeadOfWinterPalette.GlacierIce,
                                    )
                                }
                            }
                        }
                    }

                    // Edge-Mounted Dock Toggle Handle (sits on the map/dock seam — zero wasted interior space)
                    if (isDockExpanded) {
                        DowExpandedDockEdgeHandle(
                            strings = strings,
                            onCollapse = { isDockExpanded = false },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .zIndex(42f),
                        )
                    } else {
                        DowCollapsedDockPullTab(
                            activePlayerColor = activeDotColor,
                            unusedDiceCount = viewer?.unusedDice?.size ?: 0,
                            isColonyPhase = state.phaseEnum() == DowPhase.COLONY_PHASE,
                            strings = strings,
                            onExpand = { isDockExpanded = true },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .zIndex(42f),
                        )
                    }

                    // Action Focus state tracking (scoped strictly over top-left of the map)
                    val focus = uiState.actionFocus
                    var lastFocus by remember { mutableStateOf<DowActionFocus?>(null) }
                    LaunchedEffect(focus) {
                        if (focus != null) lastFocus = focus
                    }
                    LaunchedEffect(focus?.sequence) {
                        val own = uiState.actionFocus
                        if (own != null && own.ownAction) {
                            delay(1_100L)
                            viewModel.dismissActionFocus(own.sequence)
                        }
                    }

                    // Compact Top-Left Map Toast Layer (strictly inside map bounds — never covers top HUD, dock, or menus)
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .widthIn(max = 300.dp)
                            .padding(start = 10.dp, top = 8.dp, end = 10.dp)
                            .zIndex(45f)
                            .testTag("dow_floating_notification_layer"),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        val activeBite = state.pendingBite
                        if (activeBite != null && showFloatingBoxes) {
                            val biteTargetId = activeBite.waitingForPlayerId ?: activeBite.targetPlayerId
                            if (biteTargetId != viewer?.id) {
                                DowBiteSpreadNotice(
                                    pendingBite = activeBite,
                                    state = state,
                                    strings = strings,
                                    modifier = Modifier.widthIn(max = 300.dp),
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = uiState.bannerMessage != null && !showMatchMenu && !showLeaveConfirm &&
                                !storyStageActive,
                            enter = fadeIn(tween(150, easing = DowMotionEaseOut)) +
                                slideInVertically(tween(180, easing = DowMotionEaseOut)) { -it / 2 },
                            exit = fadeOut(tween(130, easing = DowMotionEaseOut)) +
                                slideOutVertically(tween(150, easing = DowMotionEaseOut)) { -it / 2 },
                        ) {
                            val message = uiState.bannerMessage ?: lastBannerMessage.orEmpty()
                            if (message.isNotBlank()) {
                                Surface(
                                    onClick = viewModel::dismissBanner,
                                    modifier = Modifier
                                        .widthIn(max = 280.dp)
                                        .testTag("dow_banner_bar"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isDarkTheme) {
                                        DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.94f)
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                                    },
                                    border = BorderStroke(1.2.dp, DeadOfWinterPalette.BiohazardCrimson),
                                    shadowElevation = 8.dp,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = DeadOfWinterPalette.BiohazardCrimson,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = message,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isDarkTheme) {
                                                DeadOfWinterPalette.SnowdriftPaper
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        IconButton(
                                            onClick = viewModel::dismissBanner,
                                            modifier = Modifier.testTag("dow_banner_dismiss_btn"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = strings.close,
                                                tint = if (isDarkTheme) {
                                                    DeadOfWinterPalette.GlacierIce
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = botStageVisible,
                            enter = fadeIn(tween(160, easing = DowMotionEaseOut)) +
                                slideInVertically(tween(200, easing = DowMotionEaseOut)) { -it / 3 },
                            exit = fadeOut(tween(140, easing = DowMotionEaseOut)) +
                                slideOutVertically(tween(160, easing = DowMotionEaseOut)) { -it / 3 },
                        ) {
                            DowBotActionStageBanner(
                                beat = uiState.activeBotBeat,
                                isBotThinking = uiState.isBotThinking,
                                activeBot = activePlayer?.takeIf { it.isBot },
                                animationsEnabled = uiState.animationsEnabled,
                                strings = strings,
                                onSkipBeat = viewModel::skipActiveBotBeat,
                                modifier = Modifier.widthIn(max = 280.dp),
                            )
                        }

                        val botNotice = uiState.botActionNotices.firstOrNull()
                        if (botNotice != null && tickerVisible) {
                            DowBotActionTicker(
                                notice = botNotice,
                                queuedCount = (uiState.botActionNotices.size - 1).coerceAtLeast(0),
                                strings = strings,
                                autoAdvanceMs = uiState.botActionNoticeBeatsMs.firstOrNull()
                                    ?: DowBotPacing.BASE_BEAT_MS,
                                onDismiss = viewModel::dismissBotActionNotice,
                                modifier = Modifier.widthIn(max = 280.dp),
                            )
                        }

                        AnimatedVisibility(
                            visible = focus != null && !focus.ownAction && uiState.animationsEnabled &&
                                state.settings.actionFocusEnabled && showFloatingBoxes && !tickerVisible,
                            enter = fadeIn(tween(durationMillis = 160, easing = DowMotionEaseOut)),
                            exit = fadeOut(tween(durationMillis = 120, easing = DowMotionEaseOut)),
                        ) {
                            val shown = focus ?: lastFocus
                            if (shown != null) {
                                val focusOwner = shown.survivorId?.let { survivorId ->
                                    state.players.firstOrNull { player -> player.survivors.any { it.instanceId == survivorId } }
                                }
                                val focusSurvivor = focusOwner?.survivorById(shown.survivorId)
                                DowActionFocusPulse(
                                    sequence = shown.sequence,
                                    actionType = shown.actionType,
                                    labelEn = shown.labelEn,
                                    labelFa = shown.labelFa,
                                    locationId = shown.locationId,
                                    survivorId = shown.survivorId,
                                    owner = focusOwner,
                                    survivor = focusSurvivor,
                                    strings = strings,
                                    onDismiss = { viewModel.dismissActionFocus(shown.sequence) },
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showFloatingBoxes && rollToastVisible && uiState.lastRolls.isNotEmpty(),
                            enter = fadeIn(tween(150, easing = DowMotionEaseOut)) +
                                slideInVertically(tween(180, easing = DowMotionEaseOut)) { -it / 2 },
                            exit = fadeOut(tween(140, easing = DowMotionEaseOut)) +
                                slideOutVertically(tween(150, easing = DowMotionEaseOut)) { -it / 2 },
                        ) {
                            DowExposureRollStrip(
                                rolls = uiState.lastRolls,
                                strings = strings,
                                onDismiss = { rollToastVisible = false },
                                modifier = Modifier.widthIn(max = 280.dp),
                            )
                        }
                    }
                }

                // 3. Collapsible Right Tactical Command Dock
                AnimatedVisibility(
                    visible = isDockExpanded,
                    enter = slideInHorizontally(tween(220)) { it } + expandHorizontally(tween(220)),
                    exit = slideOutHorizontally(tween(180)) { it } + shrinkHorizontally(tween(180)),
                ) {
                    DowLandscapeCommandDock(
                        state = state,
                        viewer = viewer,
                        isMyTurn = isMyTurn,
                        selectedSurvivor = selectedSurvivor,
                        selectedDieIndex = uiState.selectedDieIndex,
                        selectedCardIds = uiState.selectedCardIds,
                        focusedGateIndex = focusedGateIndex,
                        strings = strings,
                        onSelectDie = viewModel::selectDie,
                        onSelectSurvivor = viewModel::selectSurvivor,
                        onInspectSurvivor = { detailSurvivorId = it },
                        onFocusLocation = { locId ->
                            viewModel.selectLocation(locId)
                            focusedLocationId = locId
                            focusedGateIndex = null
                        },
                        onToggleCard = viewModel::toggleCardSelection,
                        onMoveSelected = { destId, fuelId -> viewModel.moveSelected(destId, fuelId) },
                        onAttackZombie = viewModel::attackZombie,
                        onAttackBandit = viewModel::attackBandit,
                        onAttackSurvivor = viewModel::attackSurvivor,
                        onSearch = { noise -> viewModel.search(noise) },
                        onRepeatSearch = { viewModel.repeatSearch(selectedSurvivor?.instanceId) },
                        onDrawScavengerGear = { viewModel.drawScavengerGear(selectedSurvivor?.instanceId) },
                        onBarricade = { gateIdx -> viewModel.barricade(gateIdx) },
                        onCleanWaste = viewModel::cleanWaste,
                        onAttract = viewModel::attract,
                        onSpendFood = viewModel::spendFood,
                        onUseAbility = viewModel::useAbility,
                        onToggleRest = viewModel::toggleSurvivorRest,
                        onPlayItem = { itemId, targetSurvId ->
                            viewModel.playItem(
                                itemId = itemId,
                                targetSurvivorId = targetSurvId,
                                locationId = selectedSurvivor?.locationId,
                            )
                        },
                        onMoveWithFuel = viewModel::moveWithFuel,
                        onAddCardsToCrisis = viewModel::addCardsToCrisis,
                        onAddSelectedToCrisis = viewModel::addSelectedCardsToCrisis,
                        onHandOff = viewModel::handOff,
                        onRequestCard = viewModel::requestCard,
                        onBuildImprovement = viewModel::buildImprovement,
                        onContainRaxxon = viewModel::containRaxxon,
                        onOpenExileCouncil = {
                            manualExileOverlayOpen = true
                            viewModel.setManualExileOverlayOpen(true)
                        },
                        onEndTurn = viewModel::endTurn,
                        onResolveColonyPhase = viewModel::resolveColonyPhase,
                        dockWidth = adaptiveDockWidth,
                    )
                }
            }
        }
        }

        if ((showStoryObjective || showSecretObjective) && uiState.privacyCurtainForPlayerId == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(57f),
                contentAlignment = Alignment.Center,
            ) {
                if (showStoryObjective) {
                    DowStoryObjectiveDialog(
                        state = state,
                        strings = strings,
                        onDismiss = { showStoryObjective = false },
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .widthIn(max = 420.dp),
                    )
                } else if (showSecretObjective) {
                    DowSecretObjectiveDialog(
                        state = state,
                        playerId = viewer?.id,
                        strings = strings,
                        onDismiss = { showSecretObjective = false },
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .widthIn(max = 420.dp),
                    )
                }
            }
        }

        if (uiState.crisisIntelReveal.isNotEmpty() && uiState.privacyCurtainForPlayerId == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(58f),
                contentAlignment = Alignment.Center,
            ) {
                DowCrisisIntelRevealDialog(
                    cardIds = uiState.crisisIntelReveal,
                    strings = strings,
                    onDismiss = viewModel::dismissCrisisIntelReveal,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .widthIn(max = 420.dp),
                )
            }
        }

        DowActionStoryOverlay(
            story = activeActionStory?.takeIf { actionStoryVisible },
            strings = strings,
            animationsEnabled = uiState.animationsEnabled,
            onFinished = { storyId -> viewModel.consumeActionStory(storyId) },
            modifier = Modifier
                .fillMaxSize()
                .zIndex(55f),
        )

        DowExposureRollOverlay(
            event = exposureRollEvent?.takeIf { uiState.privacyCurtainForPlayerId == null },
            strings = strings,
            animationsEnabled = uiState.animationsEnabled,
            onFinished = {
                val finishedId = activeExposureRoll?.id
                if (finishedId != null) viewModel.consumeActiveExposureRoll(finishedId)
            },
            modifier = Modifier
                .fillMaxSize()
                .zIndex(60f),
        )

        // Inline (non-Dialog) debug console: fills the rotating landscape workspace reliably on
        // every window size, including small phones where a separate Dialog window can end up
        // mis-sized during the orientation change.
        if (showDebugPanel && DowDebug.isDebugBuild) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(100f),
            ) {
                DowDebugPanel(
                    uiState = uiState,
                    viewModel = viewModel,
                    strings = strings,
                    initialTab = debugInitialTab,
                    onClose = {
                        showDebugPanel = false
                        DowDebug.log(DowDebugCategory.UI, "Debug panel closed")
                    },
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Complete Tabletop Dialogs, Interrupts & Shared GuildHall Overlays
    // -------------------------------------------------------------------------

    val activeLocId = inspectedLocationId
    if (activeLocId != null && uiState.privacyCurtainForPlayerId == null && !state.isOver()) {
        DowLocationInspectorDialog(
            state = state,
            locationId = activeLocId,
            viewer = viewer,
            selectedSurvivor = selectedSurvivor,
            isMyTurn = isMyTurn,
            selectedDieValue = selectedDieVal,
            strings = strings,
            onSelectSurvivor = viewModel::selectSurvivor,
            onMoveHere = { destId, fuelId -> viewModel.moveSelected(destId, fuelId) },
            onSearchHere = { noise -> viewModel.search(noise) },
            onAttackZombie = viewModel::attackZombie,
            onAttackBandit = viewModel::attackBandit,
            onAttackSurvivor = viewModel::attackSurvivor,
            onBarricadeHere = { doorIdx -> viewModel.barricade(doorIdx) },
            onCleanWaste = viewModel::cleanWaste,
            onAttractFromColony = { viewModel.attract(DowBoard.COLONY_ID) },
            onBuildImprovement = viewModel::buildImprovement,
            onContainRaxxon = viewModel::containRaxxon,
            onHandOff = viewModel::handOff,
            onRequestCard = viewModel::requestCard,
            onDismiss = { inspectedLocationId = null },
            onInspectSurvivor = { detailSurvivorId = it },
        )
    }

    val curtainPlayer = uiState.privacyCurtainForPlayerId?.let { state.playerById(it) }
    if (curtainPlayer != null && !state.isOver()) {
        DowPrivacyCurtainDialog(
            player = curtainPlayer,
            strings = strings,
            onReveal = viewModel::revealPrivacyCurtain,
        )
    }

    val pendingBite = state.pendingBite
    val biteActorId = pendingBite?.let { it.waitingForPlayerId ?: it.targetPlayerId }
    if (pendingBite != null && uiState.privacyCurtainForPlayerId == null &&
        biteActorId == viewer?.id && !storyStageActive && state.activeCrossroads == null
    ) {
        DowBiteSpreadDialog(
            pendingBite = pendingBite,
            state = state,
            strings = strings,
            onChoose = viewModel::chooseBiteSpread,
        )
    }

    if (showCrossroadsDrawer && uiState.privacyCurtainForPlayerId == null && !state.isOver()) {
        val activeId = state.activePlayer()?.id
        val canReadWatchCard = com.example.games.deadofwinter.ui.components.dowCanInspectArmedWatchCard(viewer, activeId)
        DowCrossroadsDeckDrawer(
            state = state,
            selectedSurvivorId = selectedSurvivor?.instanceId,
            canReadWatchCard = canReadWatchCard,
            strings = strings,
            onOpenTriggeredModal = {
                showCrossroadsDrawer = false
                showCrossroadsEvent = true
            },
            onDismiss = { showCrossroadsDrawer = false },
        )
    }

    val activeCrossroads = state.activeCrossroads
    val crossroadsCard = state.activeCrossroadsCard()
    if (activeCrossroads != null && crossroadsCard != null && uiState.privacyCurtainForPlayerId == null &&
        uiState.colonyReport == null && !showCrossroadsDrawer && viewer != null && !viewer.isBot &&
        showCrossroadsEvent && !storyStageActive
    ) {
        val isVoteCard = state.crossroadsIsVote(activeCrossroads)
        val waitingForVote = state.crossroadsWaitingFor(activeCrossroads)
        val viewerHasVoted = activeCrossroads.votes.containsKey(viewer.id)
        val viewerMustAct = if (isVoteCard) viewer.id in waitingForVote else activeCrossroads.playerId == viewer.id
        val viewerCanClick = viewerMustAct && (!isVoteCard || !viewerHasVoted)
        DowCrossroadsEventModal(
            card = crossroadsCard,
            triggeredByAction = activeCrossroads.triggeredByAction,
            strings = strings,
            onChooseOption = viewModel::resolveCrossroads,
            canAct = viewerMustAct,
            isVote = isVoteCard,
            hasVoted = viewerHasVoted,
            viewerVoteOption = activeCrossroads.votes[viewer.id],
            votes = activeCrossroads.votes,
            waitingFor = waitingForVote,
            players = state.players,
            chooserName = state.playerById(activeCrossroads.playerId)?.name,
            onDismiss = if (viewerCanClick) null else {
                { showCrossroadsEvent = false }
            },
        )
    }

    val pendingSearch = state.pendingSearch
    if (pendingSearch != null && uiState.privacyCurtainForPlayerId == null && pendingSearch.playerId == viewer?.id) {
        DowSearchDialog(
            pendingSearch = pendingSearch,
            state = state,
            strings = strings,
            onKeepCard = viewModel::resolveSearch,
            onMakeNoise = viewModel::makeSearchNoise,
        )
    }

    val pendingScavenge = state.pendingScavenge
    if (pendingScavenge != null && uiState.privacyCurtainForPlayerId == null && pendingScavenge.playerId == viewer?.id) {
        DowScavengerDrawModal(
            pendingScavenge = pendingScavenge,
            state = state,
            strings = strings,
            onResolve = { idx, equipNow -> viewModel.resolveScavengerGear(idx, equipNow) },
        )
    }

    val pendingExile = state.pendingExile
    val showExileOverlay = uiState.colonyReport == null && uiState.starvationPenaltyReport == null &&
        !state.isOver() && uiState.privacyCurtainForPlayerId == null && (
        pendingExile != null ||
            uiState.moraleTargetedExilePrompt != null ||
            uiState.lastExileVerdict != null ||
            manualExileOverlayOpen
        )
    if (showExileOverlay) {
        DowExileVotingOverlay(
            state = state,
            viewer = viewer,
            pendingExile = pendingExile,
            moraleAlert = uiState.moraleTargetedExilePrompt,
            verdict = uiState.lastExileVerdict,
            strings = strings,
            onCallExileVote = { targetId, reason ->
                manualExileOverlayOpen = false
                viewModel.setManualExileOverlayOpen(false)
                viewModel.voteToExile(targetId, reason)
            },
            onCastVote = viewModel::castExileVote,
            onDismiss = {
                manualExileOverlayOpen = false
                viewModel.setManualExileOverlayOpen(false)
                if (uiState.moraleTargetedExilePrompt != null) viewModel.dismissMoraleExilePrompt()
                if (uiState.lastExileVerdict != null) viewModel.dismissExileVerdict()
            },
        )
    }

    // Compact Colony Phase fallback dialogs when animations are opted out
    val starvationReport = uiState.starvationPenaltyReport
    if (starvationReport != null && colonySequence == null && !uiState.animationsEnabled &&
        uiState.privacyCurtainForPlayerId == null && !state.isOver()
    ) {
        DowStarvationPenaltyOverlay(
            state = state,
            report = starvationReport,
            strings = strings,
            onAcknowledge = viewModel::dismissStarvationPenalty,
        )
    }

    val colonyReport = uiState.colonyReport
    if (colonyReport != null && colonySequence == null && starvationReport == null &&
        uiState.privacyCurtainForPlayerId == null && !state.isOver()
    ) {
        DowColonyPhaseReportDialog(
            report = colonyReport,
            strings = strings,
            onDismiss = viewModel::dismissColonyReport,
        )
    }

    if (state.settings.hasVariant(DowVariant.PANIC) &&
        (state.activePanic != null || manualPanicOverlayOpen) &&
        colonySequence == null &&
        starvationReport == null && uiState.colonyReport == null &&
        uiState.privacyCurtainForPlayerId == null &&
        !state.isOver()
    ) {
        DowPanicOverlay(
            state = state,
            strings = strings,
            onDrawPanic = viewModel::drawPanicCard,
            onResolvePanic = { optionIdx ->
                viewModel.resolvePanic(optionIdx)
                manualPanicOverlayOpen = false
            },
            onDismiss = { manualPanicOverlayOpen = false },
        )
    }

    val autoCrisisDue = uiState.crisisBoardOverlayRound != null &&
        uiState.colonyPhaseSequence == null &&
        uiState.starvationPenaltyReport == null &&
        uiState.colonyReport == null &&
        state.activeCrossroads == null &&
        state.activePanic == null &&
        !showExileOverlay
    if ((autoCrisisDue || manualCrisisOverlayOpen) &&
        state.currentCrisis() != null &&
        uiState.privacyCurtainForPlayerId == null &&
        !showBetrayerPanel &&
        !state.isOver()
    ) {
        DowCrisisBoardOverlay(
            state = state,
            viewer = viewer,
            isMyTurn = isMyTurn,
            isStartOfRoundBanner = uiState.crisisBoardOverlayRound != null,
            strings = strings,
            onContributeCards = { cardIds -> viewModel.addCardsToCrisis(cardIds) },
            onDismiss = {
                manualCrisisOverlayOpen = false
                if (uiState.crisisBoardOverlayRound != null) {
                    viewModel.dismissCrisisBoardOverlay()
                }
            },
        )
    }

    if (showBetrayerPanel &&
        canAccessBetrayer &&
        uiState.privacyCurtainForPlayerId == null &&
        !state.isOver()
    ) {
        DowBetrayerSecretPanel(
            state = state,
            viewerId = viewer?.id,
            isMyTurn = isMyTurn,
            strings = strings,
            onSabotageCrisis = { cardIds -> viewModel.addCardsToCrisis(cardIds) },
            onOpenCrisisOverlay = { manualCrisisOverlayOpen = true },
            onOpenExileTab = {
                showBetrayerPanel = false
                manualExileOverlayOpen = true
                viewModel.setManualExileOverlayOpen(true)
            },
            onDismiss = { showBetrayerPanel = false },
        )
    }

    if (showMatchMenu) {
        val modeLabel = when (state.modeEnum()) {
            GameMode.PASS_AND_PLAY -> appStrings.modeLabelPassAndPlay
            GameMode.NEARBY_LOCAL -> appStrings.modeLabelNearbyLocal
            GameMode.ONLINE -> appStrings.modeLabelOnline
        }
        val statusLabel = "${strings.roundsLeft(state.round, state.maxRounds)} · ${strings.morale} ${strings.digit(state.colony.morale)}"
        val dowTools = buildList {
            add(
                GuildMenuActionItem(
                    id = "dow_story_objective",
                    title = strings.t("Story & Main Objective", "داستان و هدف اصلی"),
                    subtitle = strings.t("Read the scenario and the shared objective", "خواندن داستان و هدف مشترک میز"),
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    accent = BurnishedGold,
                    testTag = "dow_menu_story_objective_btn",
                    onClick = {
                        showMatchMenu = false
                        showStoryObjective = true
                    },
                ),
            )
            if (state.currentCrisis() != null) {
                add(
                    GuildMenuActionItem(
                        id = "dow_crisis",
                        title = strings.t("Parchment Crisis Board", "تابلو بحران کلنی"),
                        subtitle = strings.t("Inspect crisis requirements & contribute cards", "بررسی شرایط بحران و کمک به کلنی"),
                        icon = Icons.Default.Warning,
                        accent = DeadOfWinterPalette.CrisisHeaderCrimson,
                        onClick = { manualCrisisOverlayOpen = true },
                    ),
                )
            }
            val ledgerEntriesCount = state.crisisHistory.size + state.moraleHistory.size
            add(
                GuildMenuActionItem(
                    id = "dow_crisis_log",
                    title = strings.t("Crisis & Morale Ledger", "دفترچه بحران و روحیه"),
                    subtitle = strings.t("Chronological morale shifts & resolved crises", "گزارش زمانی تغییرات روحیه و بحران‌های حل‌شده"),
                    icon = Icons.Default.History,
                    badgeText = ledgerEntriesCount.takeIf { it > 0 }?.let(strings::digit),
                    accent = BurnishedGold,
                    onClick = { showCrisisResolutionLog = true },
                ),
            )
            add(
                GuildMenuActionItem(
                    id = "dow_snow_log",
                    title = strings.t("Snow Log", "دفتر برف"),
                    subtitle = strings.t("All player actions filtered by category & player", "همه اقدام‌های بازیکنان با فیلتر دسته و بازیکن"),
                    icon = Icons.Default.History,
                    badgeText = state.log.size.takeIf { it > 0 }?.let { strings.digit(it.coerceAtMost(99)) },
                    accent = DeadOfWinterPalette.GlacierIce,
                    onClick = { showSnowLog = true },
                ),
            )
            add(
                GuildMenuActionItem(
                    id = "dow_crossroads",
                    title = strings.crossroads,
                    subtitle = strings.t("Open the wax-sealed Crossroads watch deck", "گشودن دسته کارت‌های دوراهی"),
                    icon = Icons.Default.Explore,
                    badgeText = strings.digit(state.crossroadsDeck.size),
                    accent = DeadOfWinterPalette.CrossroadsHeaderAmber,
                    onClick = { showCrossroadsDrawer = true },
                ),
            )
            if (state.settings.hasVariant(DowVariant.PANIC)) {
                add(
                    GuildMenuActionItem(
                        id = "dow_panic",
                        title = strings.t("Panic Deck", "دسته کارت وحشت"),
                        subtitle = strings.t("View colony noise threshold & panic cards", "مشاهده آستانه سر و صدا و کارت‌های وحشت"),
                        icon = Icons.Default.Warning,
                        accent = DeadOfWinterPalette.NoiseAmber,
                        onClick = { manualPanicOverlayOpen = true },
                    ),
                )
            }
            add(
                GuildMenuActionItem(
                    id = "dow_animations_toggle",
                    title = strings.t("Fast Mode & Animations", "حالت سریع و انیمیشن‌ها"),
                    subtitle = if (uiState.animationsEnabled) {
                        strings.t(
                            "On — 7s story popups, 2s d12 rolls & Colony phase steps play",
                            "فعال — پاپ‌آپ داستان ۷ ثانیه‌ای، تاس d12 دو ثانیه‌ای و مراحل کلنی نمایش داده می‌شوند",
                        )
                    } else {
                        strings.t(
                            "Fast Mode — skip story popups, d12 rolls & bot animations",
                            "حالت سریع — پاپ‌آپ داستان، تاس d12 و انیمیشن ربات‌ها رد می‌شوند",
                        )
                    },
                    icon = Icons.Default.FastForward,
                    accent = BurnishedGold,
                    isToggle = true,
                    checked = uiState.animationsEnabled,
                    testTag = "dow_menu_animations_toggle",
                    onClick = { viewModel.setAnimationsEnabled(!uiState.animationsEnabled) },
                ),
            )
            if (state.isBetrayalEnabled()) {
                add(
                    GuildMenuActionItem(
                        id = "dow_exile",
                        title = strings.t("Exile Council", "شورای تبعید"),
                        subtitle = strings.t("Vote to banish a suspected betrayer", "رأی‌گیری برای تبعید خائن احتمالی"),
                        icon = Icons.Default.Gavel,
                        accent = DeadOfWinterPalette.ExilePurple,
                        onClick = {
                            manualExileOverlayOpen = true
                            viewModel.setManualExileOverlayOpen(true)
                        },
                    ),
                )
            }
            if (canAccessBetrayer) {
                add(
                    GuildMenuActionItem(
                        id = "dow_betrayer_panel",
                        title = strings.t("Secret Betrayer Panel", "پنل مخفی خائن"),
                        subtitle = strings.t("Track hidden sabotage progress", "پیگیری پیشرفت خرابکاری مخفی"),
                        icon = Icons.Default.VisibilityOff,
                        accent = DeadOfWinterPalette.BetrayerCrimson,
                        onClick = { showBetrayerPanel = true },
                    ),
                )
            }
        }
        GuildInGameMenuSheet(
            gameTitle = strings.title,
            statusLabel = statusLabel,
            modeLabel = modeLabel,
            soundEnabled = soundEnabled,
            onToggleSound = onToggleSound,
            onOpenRules = { showArchive = true },
            onLeaveTable = { showLeaveConfirm = true },
            onDismiss = { showMatchMenu = false },
            showRoomChat = isOnlineMode && uiState.activeOnlineRoomCode != null,
            unreadChatCount = roomChatState.unreadCount,
            onOpenRoomChat = { onSetRoomChatOpen(true) },
            gameActions = dowTools,
        )
    }

    if (showCrisisResolutionLog && uiState.privacyCurtainForPlayerId == null) {
        DowCrisisResolutionLogSheet(
            state = state,
            strings = strings,
            onDismiss = { showCrisisResolutionLog = false },
        )
    }

    if (showSnowLog && uiState.privacyCurtainForPlayerId == null) {
        DowSnowLogSheet(
            state = state,
            viewerId = viewer?.id,
            strings = strings,
            onDismiss = { showSnowLog = false },
        )
    }

    val cardPickerSurvivor = uiState.abilityCardPickerSurvivorId?.let { viewer?.survivorById(it) }
    val cardPickerDef = cardPickerSurvivor?.let { DowContent.survivorById(it.cardId) }
    if (cardPickerSurvivor != null && cardPickerDef != null && viewer != null &&
        uiState.privacyCurtainForPlayerId == null
    ) {
        val eligibleCards = viewer.hand.mapNotNull { DowContent.itemById(it) }.filter { item ->
            item.kind != com.example.games.deadofwinter.model.DowItemKind.EXPERIMENT &&
                (cardPickerDef.abilityCardKind == null || item.kind == cardPickerDef.abilityCardKind)
        }
        DowAbilityCardPickerDialog(
            survivorName = if (strings.isPersian) cardPickerDef.nameFa else cardPickerDef.name,
            requiredKind = cardPickerDef.abilityCardKind,
            cards = eligibleCards,
            strings = strings,
            onPick = viewModel::confirmAbilityCard,
            onDismiss = viewModel::dismissAbilityCardPicker,
        )
    }

    val pickerSurvivor = uiState.abilityDicePickerSurvivorId?.let { viewer?.survivorById(it) }
    val pickerDef = pickerSurvivor?.let { DowContent.survivorById(it.cardId) }
    if (pickerSurvivor != null && pickerDef != null && uiState.privacyCurtainForPlayerId == null) {
        val pickerDice = viewer?.let { DowDiceSystem.legacyDice(it) }
            .orEmpty()
            .filter { !it.spent }
            .map { it.rank }
        val isFernanda = pickerDef.id == "fernanda_suarez"
        DowAbilityDicePickerDialog(
            survivorName = if (strings.isPersian) pickerDef.nameFa else pickerDef.name,
            dice = pickerDice,
            selectedIndices = uiState.abilityDicePickerIndices,
            strings = strings,
            onToggleDie = viewModel::toggleAbilityDie,
            onConfirm = viewModel::confirmAbilityDice,
            onDismiss = viewModel::dismissAbilityDicePicker,
            requiredCount = if (isFernanda) 2 else null,
            titleOverride = if (isFernanda) strings.t("Raise morale", "افزایش روحیه") else null,
            instructionOverride = if (isFernanda) {
                strings.t(
                    "Choose exactly 2 unused action dice to raise colony morale by 1. Fernanda can do this once per game.",
                    "دقیقاً ۲ تاس اقدام استفاده‌نشده انتخاب کنید تا روحیه کلنی ۱ بالا برود. فرناندا این کار را یک بار در تمام بازی انجام می‌دهد.",
                )
            } else null,
        )
    }

    val searchPromptSurvivor = uiState.searchBonusPromptSurvivorId?.let { viewer?.survivorById(it) }
    val searchPromptDef = searchPromptSurvivor?.let { DowContent.survivorById(it.cardId) }
    if (searchPromptSurvivor != null && searchPromptDef != null && viewer != null &&
        uiState.privacyCurtainForPlayerId == null
    ) {
        DowSearchBonusPromptDialog(
            survivorName = if (strings.isPersian) searchPromptDef.nameFa else searchPromptDef.name,
            abilityLabel = uiState.searchBonusPromptLabel,
            extraCards = uiState.searchBonusPromptCards,
            strings = strings,
            onUseBonus = { viewModel.confirmSearchBonus(true) },
            onSaveBonus = { viewModel.confirmSearchBonus(false) },
            onDismiss = viewModel::dismissSearchBonusPrompt,
        )
    }

    val pendingCardRequest = state.pendingCardRequest
    val requestTargetPlayer = pendingCardRequest?.let { state.playerById(it.targetPlayerId) }
    if (pendingCardRequest != null && requestTargetPlayer != null &&
        requestTargetPlayer.id == viewer?.id && uiState.privacyCurtainForPlayerId == null
    ) {
        val requester = state.playerById(pendingCardRequest.requesterId)
        DowCardRequestDialog(
            requesterName = requester?.name ?: "A player",
            locationName = DowBoard.nameFor(pendingCardRequest.locationId, strings.isPersian),
            targetPlayer = requestTargetPlayer,
            strings = strings,
            onGive = { itemId, fromSurvivorId -> viewModel.respondCardRequest(itemId, fromSurvivorId) },
            onDecline = { viewModel.respondCardRequest(null) },
        )
    }

    if (showRivalsSheet && uiState.privacyCurtainForPlayerId == null && detailSurvivorId == null) {
        DowRivalsSheet(
            state = state,
            viewingPlayerId = viewer?.id,
            strings = strings,
            onDismiss = { showRivalsSheet = false },
            onInspectSurvivor = { survivorId ->
                // Keep the Players dossier behind the survivor sheet so dismissing it returns
                // to the player list instead of closing both layers.
                detailSurvivorId = survivorId
            },
        )
    }

    val activeDetailSurvivorId = detailSurvivorId
    if (activeDetailSurvivorId != null && uiState.privacyCurtainForPlayerId == null &&
        state.allSurvivors().any { it.second.instanceId == activeDetailSurvivorId }
    ) {
        DowSurvivorDetailSheet(
            state = state,
            survivorId = activeDetailSurvivorId,
            strings = strings,
            onDismiss = { detailSurvivorId = null },
        )
    }

    if (showArchive) {
        DowArchiveDialog(
            strings = strings,
            initialTab = DowArchiveTab.RULES,
            onDismiss = { showArchive = false },
        )
    }

    if (isOnlineMode && roomChatState.isChatOpen && uiState.activeOnlineRoomCode != null) {
        RoomChatModalSheet(
            roomCode = uiState.activeOnlineRoomCode,
            currentUid = currentOnlineUid ?: viewer?.id.orEmpty(),
            chatState = roomChatState,
            onSendMessage = onSendRoomChat,
            onClearError = onClearRoomChatError,
            onDismiss = { onSetRoomChatOpen(false) },
        )
    }

    if (state.isOver() && uiState.colonyReport == null) {
        DowVictoryOverlay(
            state = state,
            strings = strings,
            canRematch = state.modeEnum() == GameMode.PASS_AND_PLAY,
            onRematch = viewModel::restartLocalMatch,
            onExitToHub = onExitToHub,
        )
    }

    if (showLeaveConfirm) {
        when {
            isOnlineHost -> HostLeaveOrTerminateDialog(
                isPersian = appStrings.isPersian,
                isOnline = true,
                isLobby = false,
                onTerminateGame = {
                    showLeaveConfirm = false
                    onTerminateMatchAsHost()
                },
                onLeaveKeepOpen = {
                    showLeaveConfirm = false
                    onExitToHub()
                },
                onStay = { showLeaveConfirm = false },
            )
            isNearbyHost -> HostLeaveOrTerminateDialog(
                isPersian = appStrings.isPersian,
                isOnline = false,
                isLobby = false,
                onTerminateGame = {
                    showLeaveConfirm = false
                    onExitToHub()
                },
                onLeaveKeepOpen = null,
                onStay = { showLeaveConfirm = false },
            )
            else -> {
                val isLocalResumable = state.modeEnum() == GameMode.PASS_AND_PLAY
                LeaveTableConfirmDialog(
                    title = appStrings.leaveTableTitle,
                    body = if (isLocalResumable) {
                        if (appStrings.isPersian) {
                            "پیشرفت فعلی شما به‌صورت خودکار ذخیره می‌شود تا بعداً بتوانید بازی را ادامه دهید."
                        } else {
                            "Your current local match progress is saved automatically so you can resume anytime."
                        }
                    } else {
                        appStrings.leaveTableBody
                    },
                    leaveLabel = appStrings.leaveButton,
                    stayLabel = appStrings.stayButton,
                    onLeave = {
                        showLeaveConfirm = false
                        onExitToHub()
                    },
                    onStay = { showLeaveConfirm = false },
                )
            }
        }
    }
}
