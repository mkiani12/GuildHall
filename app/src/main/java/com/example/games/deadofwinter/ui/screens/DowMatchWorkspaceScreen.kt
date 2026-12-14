package com.example.games.deadofwinter.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.ui.GameImmersiveFullscreenEffect
import kotlinx.coroutines.delay
import com.example.games.deadofwinter.ui.components.DowStoryObjectiveDialog
import com.example.games.deadofwinter.ui.components.DowAbilityDicePickerDialog
import com.example.games.deadofwinter.ui.components.DowCardRequestDialog
import com.example.core.ui.GuildInGameMenuSheet
import com.example.core.ui.GuildMenuActionItem
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.core.ui.LeaveTableConfirmDialog
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.games.chinatown.model.GameMode
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowBetrayalEngine
import com.example.games.deadofwinter.engine.DowDiceSystem
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowActionFocusPulse
import com.example.games.deadofwinter.ui.components.DowBotActionTicker
import com.example.games.deadofwinter.ui.components.DowArchiveDialog
import com.example.games.deadofwinter.ui.components.DowArchiveTab
import com.example.games.deadofwinter.ui.components.DowBetrayerDockChip
import com.example.games.deadofwinter.ui.components.DowBetrayerSecretPanel
import com.example.games.deadofwinter.ui.components.DowBiteSpreadDialog
import com.example.games.deadofwinter.ui.components.DowBotActionStageBanner
import com.example.games.deadofwinter.ui.components.DowColonyPhaseReportDialog
import com.example.games.deadofwinter.ui.components.DowColonyPhaseSequenceOverlay
import com.example.games.deadofwinter.ui.components.DowCommandDeckPanel
import com.example.games.deadofwinter.ui.components.DowCrisisBoardOverlay
import com.example.games.deadofwinter.ui.components.DowCrisisResolutionLogSheet
import com.example.games.deadofwinter.ui.components.DowCrossroadsDeckDrawer
import com.example.games.deadofwinter.ui.components.DowCrossroadsEventModal
import com.example.games.deadofwinter.ui.components.DowDeckTab
import com.example.games.deadofwinter.ui.components.DowExileVotingOverlay
import com.example.games.deadofwinter.ui.components.DowExposureRollStrip
import com.example.games.deadofwinter.ui.components.DowHelpTip
import com.example.games.deadofwinter.ui.components.DowLocationInspectorDialog
import com.example.games.deadofwinter.ui.components.DowPanicOverlay
import com.example.games.deadofwinter.ui.components.DowPrivacyCurtainDialog
import com.example.games.deadofwinter.ui.components.DowMotionEaseOut
import com.example.games.deadofwinter.ui.components.DowRivalsLauncherButton
import com.example.games.deadofwinter.ui.components.DowRivalsSheet
import com.example.games.deadofwinter.ui.components.DowScavengerDrawModal
import com.example.games.deadofwinter.ui.components.DowSearchDialog
import com.example.games.deadofwinter.ui.components.DowStarvationPenaltyOverlay
import com.example.games.deadofwinter.ui.components.DowTabletopBoardAtlas
import com.example.games.deadofwinter.ui.components.DowTopTelemetryHud
import com.example.games.deadofwinter.ui.components.DowVictoryOverlay
import com.example.games.deadofwinter.viewmodel.DowActionFocus
import com.example.games.deadofwinter.viewmodel.DowBotPacing
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import com.example.hub.RoomChatModalSheet

private enum class DowBoardViewMode { COLONY_HUB, OUTER_LOCATIONS, TABLETOP_BOARD }

/**
 * Redesigned Dead of Winter Match Workspace Screen:
 * - Adaptive layout (stacked on phones, side-by-side Board Atlas + Command Deck on tablets/foldables)
 * - Unified GuildHall Light/Dark chrome, top telemetry HUD, Online Room Chat, Rules Codex,
 *   and canonical [HostLeaveOrTerminateDialog] / [LeaveTableConfirmDialog].
 * - Physical Dead of Winter Colony Board, 6 Illustrated Outer Locations, Action Dice Tray,
 *   Survivor/Item/Crisis/Crossroads physical cards, and Pass-and-Play privacy handover.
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
    GameImmersiveFullscreenEffect()
    val appStrings = LocalAppStrings.current
    // The engine commits atomically; the board follows its immutable colony checkpoints.
    val state = if (uiState.animationsEnabled) {
        uiState.colonyPhaseSequence?.let { seq ->
            seq.report.frames.getOrNull(seq.step.index)
        } ?: uiState.gameState
    } else {
        uiState.gameState
    }

    var showLeaveConfirm by rememberSaveable { mutableStateOf(false) }
    var showMatchMenu by rememberSaveable { mutableStateOf(false) }
    var showCrisisResolutionLog by rememberSaveable { mutableStateOf(false) }
    var showArchive by rememberSaveable { mutableStateOf(false) }
    var showRivalsSheet by rememberSaveable { mutableStateOf(false) }
    var showStoryObjective by rememberSaveable { mutableStateOf(false) }
    var showCrossroadsDrawer by rememberSaveable { mutableStateOf(false) }
    var showBetrayerPanel by rememberSaveable { mutableStateOf(false) }
    var manualCrisisOverlayOpen by rememberSaveable { mutableStateOf(false) }
    var manualExileOverlayOpen by rememberSaveable { mutableStateOf(false) }
    var manualPanicOverlayOpen by rememberSaveable { mutableStateOf(false) }
    var boardViewMode by rememberSaveable { mutableStateOf(DowBoardViewMode.COLONY_HUB) }
    var commandDeckTab by rememberSaveable { mutableStateOf(DowDeckTab.SURVIVORS) }
    var inspectedLocationId by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = !showLeaveConfirm) {
        when {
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
            inspectedLocationId != null -> inspectedLocationId = null
            showCrossroadsDrawer -> showCrossroadsDrawer = false
            showArchive -> showArchive = false
            boardViewMode == DowBoardViewMode.OUTER_LOCATIONS -> boardViewMode = DowBoardViewMode.COLONY_HUB
            boardViewMode == DowBoardViewMode.TABLETOP_BOARD -> boardViewMode = DowBoardViewMode.COLONY_HUB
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
    val canAccessBetrayer = remember(state, viewer?.id) {
        DowBetrayalEngine.canAccessBetrayerPanel(state, viewer?.id)
    }

    // Automatically conceal the Betrayer Secret Panel whenever the active Pass-and-Play viewer changes.
    LaunchedEffect(viewer?.id, canAccessBetrayer) {
        if (!canAccessBetrayer) showBetrayerPanel = false
    }

    // Dismiss the public Rivals dossier during a pass-and-play handover so it does not re-open
    // by itself once the next player takes the device.
    LaunchedEffect(uiState.privacyCurtainForPlayerId) {
        if (uiState.privacyCurtainForPlayerId != null) showRivalsSheet = false
    }

    // A criterion match auto-unfolds the parchment event modal, even if the review drawer was open.
    LaunchedEffect(state.activeCrossroads?.cardId) {
        if (state.activeCrossroads != null) showCrossroadsDrawer = false
    }

    // Ensure a living survivor is auto-selected so Move/Search/Attack work on the very first tap.
    LaunchedEffect(viewer?.id, state.revision, uiState.selectedSurvivorId) {
        val currentValid = viewer?.survivorById(uiState.selectedSurvivorId)?.isAlive() == true
        if (!currentValid) {
            viewer?.livingSurvivors()?.firstOrNull()?.let { firstAlive ->
                viewModel.selectSurvivor(firstAlive.instanceId)
            }
        }
    }

    val isOnlineMode = state.modeEnum() == GameMode.ONLINE
    val isOnlineHost = isOnlineMode &&
        !activeOnlineHostUid.isNullOrBlank() &&
        activeOnlineHostUid == currentOnlineUid &&
        !state.isOver()
    val isNearbyHost = state.modeEnum() == GameMode.NEARBY_LOCAL &&
        nearbyState.role == NearbyRole.HOST &&
        !state.isOver()
    val canHostKick = isOnlineHost || isNearbyHost

    val density = LocalDensity.current
    var topHudHeightPx by remember { mutableIntStateOf(0) }
    val overlayTopPadding = if (boardViewMode == DowBoardViewMode.TABLETOP_BOARD) {
        56.dp
    } else if (topHudHeightPx > 0) {
        with(density) { topHudHeightPx.toDp() } + 6.dp
    } else {
        96.dp
    }

    // Auto-dismiss transient toast messages so floating overlays never linger permanently.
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

    val narrationBlockedByModal = state.activeCrossroads?.playerId == viewer?.id ||
        state.activePanic != null ||
        state.pendingSearch?.playerId == viewer?.id ||
        state.pendingExile != null ||
        inspectedLocationId != null ||
        manualCrisisOverlayOpen ||
        manualPanicOverlayOpen ||
        manualExileOverlayOpen ||
        showCrossroadsDrawer ||
        showRivalsSheet ||
        showBetrayerPanel ||
        uiState.colonyReport != null ||
        uiState.starvationPenaltyReport != null ||
        uiState.crisisBoardOverlayRound != null ||
        uiState.lastExileVerdict != null ||
        uiState.moraleTargetedExilePrompt != null ||
        showMatchMenu || showStoryObjective || showArchive || showCrisisResolutionLog

    TabletopAtmosphereBackground(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dow_match_workspace"),
    ) {
        if (boardViewMode == DowBoardViewMode.TABLETOP_BOARD) {
            // Board mode is the standalone table: the whole board, the embedded command deck
            // (hand, survivors, dice, every action) and the focus camera. Dialog flows
            // (crossroads, crisis, panic, privacy curtain) still render above it.
            DowTabletopBoardScreen(
                state = state,
                viewer = viewer,
                uiState = uiState,
                isMyTurn = isMyTurn,
                canHostKick = canHostKick,
                selectedSurvivorId = selectedSurvivor?.instanceId,
                selectedLocationId = uiState.selectedLocationId,
                strings = strings,
                viewModel = viewModel,
                onInspectLocation = { locId ->
                    viewModel.selectLocation(locId)
                    inspectedLocationId = locId
                },
                onSelectSurvivor = viewModel::selectSurvivor,
                onOpenColony = { boardViewMode = DowBoardViewMode.COLONY_HUB },
                onOpenCrisis = { manualCrisisOverlayOpen = true },
                onOpenObjective = { showStoryObjective = true },
                onCleanWaste = viewModel::cleanWaste,
                onBarricadeDoor = { doorIdx -> viewModel.barricade(doorIdx) },
                onAttackColony = viewModel::attackZombie,
                onExit = { boardViewMode = DowBoardViewMode.COLONY_HUB },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Unified GuildHall Top Telemetry HUD (measured so floating toasts dock cleanly below it)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { topHudHeightPx = it.height },
            ) {
                DowTopTelemetryHud(
                    state = state,
                    strings = strings,
                    soundEnabled = soundEnabled,
                    showChatButton = isOnlineMode && uiState.activeOnlineRoomCode != null,
                    unreadChatCount = roomChatState.unreadCount,
                    onBackPressed = { showLeaveConfirm = true },
                    onToggleSound = onToggleSound,
                    onOpenChat = { onSetRoomChatOpen(true) },
                    onOpenArchive = { showArchive = true },
                    onOpenMatchMenu = { showMatchMenu = true },
                    onTapCrisis = { manualCrisisOverlayOpen = true },
                    onOpenCrisisLog = { showCrisisResolutionLog = true },
                )
            }

            val selectedDieVal = viewer?.unusedDice?.getOrNull(uiState.selectedDieIndex)
            val isAtlasBoard = boardViewMode == DowBoardViewMode.OUTER_LOCATIONS

            // 2a. Focused Turn Guidance Strip — always clarifies whose turn it is & the clearest next action
            if (!isAtlasBoard) {
                DowTurnGuidanceStrip(
                    state = state,
                    activePlayer = activePlayer,
                    selectedSurvivor = selectedSurvivor,
                    isMyTurn = isMyTurn,
                    unusedDiceCount = viewer?.unusedDice?.size ?: 0,
                    selectedDieValue = selectedDieVal,
                    strings = strings,
                    onOpenPanic = { manualPanicOverlayOpen = true },
                    onInspectSelectedLocation = { locId ->
                        viewModel.selectLocation(locId)
                        inspectedLocationId = locId
                    },
                    onResolveColonyPhase = viewModel::resolveColonyPhase,
                )
            }

            // 2b. GuildHall Tabletop Mode Switcher (Colony Hub | 6 Outer Locations | Crossroads Deck Drawer)
            // Locked layout: the chips size to their full labels and the strip scrolls sideways
            // if it ever runs out of room, so no tab name can ever be truncated. The trailing
            // utility icons sit outside the scroll strip and always stay visible.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = boardViewMode == DowBoardViewMode.COLONY_HUB,
                        onClick = { boardViewMode = DowBoardViewMode.COLONY_HUB },
                        leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = {
                            Text(
                                text = strings.colony,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        modifier = Modifier.testTag("dow_mode_colony_hub_tab"),
                    )
                    FilterChip(
                        selected = boardViewMode == DowBoardViewMode.OUTER_LOCATIONS,
                        onClick = { boardViewMode = DowBoardViewMode.OUTER_LOCATIONS },
                        leadingIcon = { Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = {
                            Text(
                                text = strings.outskirts,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        modifier = Modifier.testTag("dow_mode_outer_map_tab"),
                    )
                    FilterChip(
                        selected = boardViewMode == DowBoardViewMode.TABLETOP_BOARD,
                        onClick = { boardViewMode = DowBoardViewMode.TABLETOP_BOARD },
                        leadingIcon = { Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = {
                            Text(
                                text = strings.board,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        modifier = Modifier.testTag("dow_mode_board_tab"),
                    )
                    FilterChip(
                        selected = showCrossroadsDrawer || state.activeCrossroads != null,
                        onClick = { showCrossroadsDrawer = true },
                        leadingIcon = { Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = {
                            Text(
                                text = "${strings.crossroads} (${strings.digit(state.crossroadsDeck.size)})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        modifier = Modifier.testTag("dow_mode_crossroads_tab"),
                    )
                }
                DowHelpTip(
                    textEn = "Colony shows the shared board. Outskirts opens the six search sites. Board is the physical-card table: pinch or double-tap to zoom a location dossier, tap its zones to inspect or select survivors. Crossroads opens the sealed watch deck and its resolved chronicle — the watch card itself is drawn and triggered automatically every turn.",
                    textFa = "کلنی تخته مشترک را نشان می‌دهد. حومه شش مکان جست‌وجو را باز می‌کند. تخته، میز کارت‌های فیزیکی است: با پینچ یا دوبار ضربه بزرگ‌نمایی کنید و برای بررسی مکان یا انتخاب بازمانده روی بخش‌های کارت ضربه بزنید. چهارراه دسته کارت مهروموم و تاریخچه آن را باز می‌کند — کارت نگهبان هر نوبت خودکار کشیده و فعال می‌شود.",
                    strings = strings,
                    compact = true,
                    testTag = "dow_board_help_tip",
                )
                if (canAccessBetrayer) {
                    DowBetrayerDockChip(
                        state = state,
                        viewerId = viewer?.id,
                        strings = strings,
                        onClick = { showBetrayerPanel = true },
                    )
                }
                DowRivalsLauncherButton(
                    strings = strings,
                    onClick = { showRivalsSheet = true },
                )
            }

            // 3. Adaptive Main Colony Hub / Outer Locations Atlas + Command Deck
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val isWide = maxWidth >= 720.dp
                val botBeat = uiState.activeBotBeat
                val botActionLoc = botBeat?.highlightedLocationIds()?.firstOrNull()
                    ?: uiState.actionFocus?.locationId?.takeIf { uiState.animationsEnabled }
                val botActionLabel = botBeat?.let {
                    strings.t(it.headlineEn, it.headlineFa)
                } ?: uiState.actionFocus?.takeIf { uiState.animationsEnabled }?.let {
                    strings.t(it.labelEn, it.labelFa)
                }

                val primaryBoardContent: @Composable (Modifier) -> Unit = { boardMod ->
                    AnimatedContent(
                        targetState = boardViewMode,
                        transitionSpec = {
                            val toOuter = targetState == DowBoardViewMode.OUTER_LOCATIONS
                            val enter = slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { w ->
                                if (toOuter) w / 10 else -w / 10
                            } + fadeIn(tween(210))
                            val exit = slideOutHorizontally(tween(190, easing = FastOutSlowInEasing)) { w ->
                                if (toOuter) -w / 12 else w / 12
                            } + fadeOut(tween(150))
                            (enter togetherWith exit).using(SizeTransform(clip = false))
                        },
                        modifier = boardMod,
                        label = "dow_board_view_switch",
                    ) { mode ->
                        if (mode == DowBoardViewMode.COLONY_HUB) {
                            DowColonyHubScreen(
                                focusedSurvivorId = uiState.actionFocus?.survivorId.takeIf { uiState.animationsEnabled },
                                state = state,
                                viewer = viewer,
                                selectedSurvivor = selectedSurvivor,
                                isMyTurn = isMyTurn,
                                selectedDieIndex = uiState.selectedDieIndex,
                                selectedDieValue = selectedDieVal,
                                strings = strings,
                                onSelectSurvivor = viewModel::selectSurvivor,
                                onInspectLocation = { locId ->
                                    viewModel.selectLocation(locId)
                                    inspectedLocationId = locId
                                },
                                onOpenStoryObjective = { showStoryObjective = true },
                                onOpenOuterLocations = { boardViewMode = DowBoardViewMode.OUTER_LOCATIONS },
                                onOpenCrossroadsDrawer = { showCrossroadsDrawer = true },
                                onOpenCrisisTab = { manualCrisisOverlayOpen = true },
                                onCleanWaste = viewModel::cleanWaste,
                                onBarricadeColony = { doorIdx -> viewModel.barricade(doorIdx) },
                                onAttackColonyZombie = viewModel::attackZombie,
                                onSpendFood = viewModel::spendFood,
                                onUseAbility = viewModel::useAbility,
                                onBuildImprovement = viewModel::buildImprovement,
                                onContainRaxxon = viewModel::containRaxxon,
                                onEndTurn = viewModel::endTurn,
                                onResolveColonyPhase = viewModel::resolveColonyPhase,
                                onOpenExileCouncil = {
                                    manualExileOverlayOpen = true
                                    viewModel.setManualExileOverlayOpen(true)
                                },
                                onToggleRest = viewModel::toggleSurvivorRest,
                                onOpenPanicDeck = { manualPanicOverlayOpen = true },
                                onPlayFoodCard = { itemId -> viewModel.playItem(itemId) },
                                onSearchAtLocation = { survId, noise -> viewModel.searchWithSurvivor(survId, noise) },
                                onDrawScavengerGear = { survId -> viewModel.drawScavengerGear(survId) },
                                compactDrawersByDefault = true,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            DowTabletopBoardAtlas(
                                state = state,
                                selectedSurvivorId = uiState.actionFocus?.survivorId.takeIf { uiState.animationsEnabled } ?: selectedSurvivor?.instanceId,
                                selectedLocationId = inspectedLocationId ?: uiState.actionFocus?.locationId.takeIf { uiState.animationsEnabled } ?: uiState.selectedLocationId,
                                strings = strings,
                                onSelectLocation = { locId ->
                                    viewModel.selectLocation(locId)
                                    inspectedLocationId = locId
                                },
                                onSelectSurvivor = viewModel::selectSurvivor,
                                onOpenCrisis = { manualCrisisOverlayOpen = true },
                                highlightedLocationIds = uiState.activeBotBeat?.highlightedLocationIds().orEmpty(),
                                viewer = viewer,
                                isMyTurn = isMyTurn,
                                selectedDieIndex = uiState.selectedDieIndex,
                                selectedCardIds = uiState.selectedCardIds,
                                canHostKick = canHostKick,
                                canAccessBetrayer = canAccessBetrayer,
                                animationsEnabled = uiState.animationsEnabled,
                                botActionLocationId = botActionLoc,
                                botActionLabel = botActionLabel,
                                onSelectDie = viewModel::selectDie,
                                onToggleCard = viewModel::toggleCardSelection,
                                onMoveSelected = viewModel::moveSelected,
                                onAttackZombie = viewModel::attackZombie,
                                onAttackBandit = viewModel::attackBandit,
                                onSearch = { noise -> viewModel.search(noise) },
                                onBarricade = { doorIdx -> viewModel.barricade(doorIdx) },
                                onCleanWaste = viewModel::cleanWaste,
                                onSpendFood = viewModel::spendFood,
                                onUseAbility = viewModel::useAbility,
                                onToggleRest = viewModel::toggleSurvivorRest,
                                onDrawScavengerGear = viewModel::drawScavengerGear,
                                onBuildImprovement = viewModel::buildImprovement,
                                onContainRaxxon = viewModel::containRaxxon,
                                onPlayItem = { itemId, targetSurvivorId ->
                                    viewModel.playItem(
                                        itemId = itemId,
                                        targetSurvivorId = targetSurvivorId,
                                        locationId = selectedSurvivor?.locationId,
                                    )
                                },
                                onAddCardsToCrisis = viewModel::addCardsToCrisis,
                                onAddSelectedToCrisis = viewModel::addSelectedCardsToCrisis,
                                onOpenPanic = { manualPanicOverlayOpen = true },
                                onOpenStoryObjective = { showStoryObjective = true },
                                onOpenExileCouncil = {
                                    manualExileOverlayOpen = true
                                    viewModel.setManualExileOverlayOpen(true)
                                },
                                onOpenBetrayerPanel = { if (canAccessBetrayer) showBetrayerPanel = true },
                                onKickPlayer = viewModel::kickPlayerAndReplaceWithBot,
                                onEndTurn = viewModel::endTurn,
                                onResolveColonyPhase = viewModel::resolveColonyPhase,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                if (isAtlasBoard) {
                    primaryBoardContent(Modifier.fillMaxSize())
                } else if (isWide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        primaryBoardContent(
                            Modifier
                                .weight(1.22f)
                                .fillMaxHeight(),
                        )
                        DowCommandDeckPanel(
                            state = state,
                            viewer = viewer,
                            isMyTurn = isMyTurn,
                            selectedSurvivorId = selectedSurvivor?.instanceId,
                            selectedDieIndex = uiState.selectedDieIndex,
                            selectedCardIds = uiState.selectedCardIds,
                            canHostKick = canHostKick,
                            strings = strings,
                            onSelectDie = viewModel::selectDie,
                            onSelectSurvivor = viewModel::selectSurvivor,
                            onToggleCard = viewModel::toggleCardSelection,
                            onAttackZombie = viewModel::attackZombie,
                            onSearch = { noise -> viewModel.search(noise) },
                            onBarricade = { viewModel.barricade() },
                            onCleanWaste = viewModel::cleanWaste,
                            onUseAbility = viewModel::useAbility,
                            onPlayItem = { itemId, targetSurvivorId ->
                                viewModel.playItem(
                                    itemId = itemId,
                                    targetSurvivorId = targetSurvivorId,
                                    locationId = selectedSurvivor?.locationId,
                                )
                            },
                            onAddSelectedToCrisis = viewModel::addSelectedCardsToCrisis,
                            onSpendFood = viewModel::spendFood,
                            onBuildImprovement = viewModel::buildImprovement,
                            onContainRaxxon = viewModel::containRaxxon,
                            onVoteToExile = { viewModel.voteToExile(it) },
                            onKickPlayer = viewModel::kickPlayerAndReplaceWithBot,
                            onEndTurn = viewModel::endTurn,
                            onResolveColonyPhase = viewModel::resolveColonyPhase,
                            externalTab = commandDeckTab,
                            onTabSelected = { commandDeckTab = it },
                            onOpenCrisisOverlay = { manualCrisisOverlayOpen = true },
                            onOpenBetrayerPanel = { if (canAccessBetrayer) showBetrayerPanel = true },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                } else {
                    // The board and the free-resize deck share one Box. The board is always
                    // composed at full size underneath, so dragging the deck never squeezes or
                    // reflows it; the deck simply slides over it from the thin header bar to full.
                    val compactDeck: @Composable (Modifier) -> Unit = { deckModifier ->
                        DowCommandDeckPanel(
                            state = state,
                            viewer = viewer,
                            isMyTurn = isMyTurn,
                            selectedSurvivorId = selectedSurvivor?.instanceId,
                            selectedDieIndex = uiState.selectedDieIndex,
                            selectedCardIds = uiState.selectedCardIds,
                            canHostKick = canHostKick,
                            strings = strings,
                            onSelectDie = viewModel::selectDie,
                            onSelectSurvivor = viewModel::selectSurvivor,
                            onToggleCard = viewModel::toggleCardSelection,
                            onAttackZombie = viewModel::attackZombie,
                            onSearch = { noise -> viewModel.search(noise) },
                            onBarricade = { viewModel.barricade() },
                            onCleanWaste = viewModel::cleanWaste,
                            onUseAbility = viewModel::useAbility,
                            onPlayItem = { itemId, targetSurvivorId ->
                                viewModel.playItem(
                                    itemId = itemId,
                                    targetSurvivorId = targetSurvivorId,
                                    locationId = selectedSurvivor?.locationId,
                                )
                            },
                            onAddSelectedToCrisis = viewModel::addSelectedCardsToCrisis,
                            onSpendFood = viewModel::spendFood,
                            onBuildImprovement = viewModel::buildImprovement,
                            onContainRaxxon = viewModel::containRaxxon,
                            onVoteToExile = { viewModel.voteToExile(it) },
                            onKickPlayer = viewModel::kickPlayerAndReplaceWithBot,
                            onEndTurn = viewModel::endTurn,
                            onResolveColonyPhase = viewModel::resolveColonyPhase,
                            externalTab = commandDeckTab,
                            onTabSelected = { commandDeckTab = it },
                            swipeResizable = true,
                            onOpenCrisisOverlay = { manualCrisisOverlayOpen = true },
                            onOpenBetrayerPanel = { if (canAccessBetrayer) showBetrayerPanel = true },
                            modifier = deckModifier,
                        )
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        primaryBoardContent(Modifier.fillMaxSize())
                        compactDeck(Modifier.fillMaxSize())
                    }
                }
            }
        }

        // One narration surface at a time. Modals own the screen while they are up, and the
        // bot ticker takes precedence over the focus camera so two cards never stack on top
        // of each other at the top of the board.
        LaunchedEffect(narrationBlockedByModal) {
            if (narrationBlockedByModal) viewModel.clearBotActionNotices()
        }
        val inspectionPaused = inspectedLocationId != null || manualCrisisOverlayOpen ||
            manualPanicOverlayOpen || manualExileOverlayOpen || showCrossroadsDrawer ||
            showRivalsSheet || showBetrayerPanel || showMatchMenu || showStoryObjective ||
            showArchive || showCrisisResolutionLog || showLeaveConfirm
        DisposableEffect(inspectionPaused) {
            viewModel.setPresentationPaused(inspectionPaused)
            onDispose { viewModel.setPresentationPaused(false) }
        }
        val tickerVisible = uiState.animationsEnabled && uiState.botActionNotices.isNotEmpty() &&
            !narrationBlockedByModal &&
            uiState.privacyCurtainForPlayerId == null

        // Risk-like zoom/pulse focus on the location & survivor affected by the latest action.
        // Own actions are tagged by the VM; the portrait workspace keeps ignoring them (the
        // board camera animates them instead), so its blocking pulse never eats your next tap.
        val focus = uiState.actionFocus
        var lastFocus by remember { mutableStateOf<DowActionFocus?>(null) }
        LaunchedEffect(focus) {
            if (focus != null) lastFocus = focus
        }
        LaunchedEffect(focus?.sequence, boardViewMode) {
            val own = uiState.actionFocus
            if (own != null && own.ownAction && boardViewMode != DowBoardViewMode.TABLETOP_BOARD) {
                viewModel.dismissActionFocus(own.sequence)
            }
        }
        AnimatedVisibility(
            visible = focus != null && !focus.ownAction && uiState.animationsEnabled &&
                state.settings.actionFocusEnabled && !state.isOver() &&
                uiState.privacyCurtainForPlayerId == null &&
                !narrationBlockedByModal && !tickerVisible,
            enter = fadeIn(tween(durationMillis = 160, easing = DowMotionEaseOut)),
            exit = fadeOut(tween(durationMillis = 120, easing = DowMotionEaseOut)),
        ) {
            // Keep the last focus composed while the exit fade runs.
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

        // Solo-vs-bots pass-and-play: every bot action leaves a tick note behind so a
        // lone human can follow what happened without watching the board the whole time.
        val botNotice = uiState.botActionNotices.firstOrNull()
        if (botNotice != null && tickerVisible) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = overlayTopPadding)
                    .zIndex(41f),
                contentAlignment = Alignment.TopCenter,
            ) {
                DowBotActionTicker(
                    notice = botNotice,
                    queuedCount = (uiState.botActionNotices.size - 1).coerceAtLeast(0),
                    strings = strings,
                    // Auto-advance only after the pacing beat for this action, so the ticker
                    // never outruns the board and the focus pulse.
                    autoAdvanceMs = uiState.botActionNoticeBeatsMs.firstOrNull()
                        ?: DowBotPacing.BASE_BEAT_MS,
                    onDismiss = viewModel::dismissBotActionNotice,
                )
            }
        }
        }

        // Floating Notification & Toast Layer — rendered above the workspace / tabletop board
        // in the root Box so showing or dismissing any banner, bot beat, or exposure roll
        // NEVER shifts or reflows the underlying screen.
        val isDarkTheme = LocalIsDarkTheme.current
        val showWorkspaceOverlays = boardViewMode != DowBoardViewMode.TABLETOP_BOARD &&
            !narrationBlockedByModal &&
            uiState.privacyCurtainForPlayerId == null
        val botStageVisible = showWorkspaceOverlays && (
            uiState.activeBotBeat != null ||
                (uiState.isBotThinking && activePlayer?.isBot == true)
            )
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(top = overlayTopPadding)
                .zIndex(45f)
                .testTag("dow_floating_notification_layer"),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Floating Action / Validation Toast Banner (available across all 3 DoW modes)
            AnimatedVisibility(
                visible = uiState.bannerMessage != null,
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
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .testTag("dow_banner_bar"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDarkTheme) {
                            DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.96f)
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
                        },
                        border = BorderStroke(1.3.dp, DeadOfWinterPalette.BiohazardCrimson),
                        shadowElevation = 10.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = DeadOfWinterPalette.BiohazardCrimson,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = message,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isDarkTheme) {
                                    DeadOfWinterPalette.SnowdriftPaper
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = viewModel::dismissBanner,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("dow_banner_dismiss_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings.close,
                                    tint = if (isDarkTheme) {
                                        DeadOfWinterPalette.GlacierIce
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 2. Floating Compact Frosted Bot Action Stage Banner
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
                    onToggleAnimations = viewModel::setAnimationsEnabled,
                )
            }

            // 3. Floating Exposure / Action Die Roll Toast Pill
            AnimatedVisibility(
                visible = showWorkspaceOverlays && rollToastVisible && uiState.lastRolls.isNotEmpty(),
                enter = fadeIn(tween(150, easing = DowMotionEaseOut)) +
                    slideInVertically(tween(180, easing = DowMotionEaseOut)) { -it / 2 },
                exit = fadeOut(tween(140, easing = DowMotionEaseOut)) +
                    slideOutVertically(tween(150, easing = DowMotionEaseOut)) { -it / 2 },
            ) {
                DowExposureRollStrip(
                    rolls = uiState.lastRolls,
                    strings = strings,
                    onDismiss = { rollToastVisible = false },
                    modifier = Modifier.padding(horizontal = 10.dp),
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Interactive Tabletop Dialogs & Shared GuildHall Overlays
    // -------------------------------------------------------------------------

    val activeLocId = inspectedLocationId
    if (activeLocId != null && uiState.privacyCurtainForPlayerId == null && !state.isOver()) {
        DowLocationInspectorDialog(
            state = state,
            locationId = activeLocId,
            viewer = viewer,
            selectedSurvivor = selectedSurvivor,
            isMyTurn = isMyTurn,
            selectedDieValue = viewer?.unusedDice?.getOrNull(uiState.selectedDieIndex),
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
    if (pendingBite != null && uiState.privacyCurtainForPlayerId == null && biteActorId == viewer?.id) {
        DowBiteSpreadDialog(
            pendingBite = pendingBite,
            state = state,
            strings = strings,
            onChoose = viewModel::chooseBiteSpread,
        )
    }

    if (showCrossroadsDrawer && uiState.privacyCurtainForPlayerId == null && !state.isOver()) {
        // Private read: only the active human player's view may unfold the armed watch card.
        val activeId = state.activePlayer()?.id
        val canReadWatchCard = viewer != null && !viewer.isBot && activeId != null && activeId == viewer.id
        DowCrossroadsDeckDrawer(
            state = state,
            selectedSurvivorId = selectedSurvivor?.instanceId,
            canReadWatchCard = canReadWatchCard,
            strings = strings,
            onOpenTriggeredModal = { showCrossroadsDrawer = false },
            onDismiss = { showCrossroadsDrawer = false },
        )
    }

    val activeCrossroads = state.activeCrossroads
    val crossroadsCard = state.activeCrossroadsCard()
    if (activeCrossroads != null && crossroadsCard != null && uiState.privacyCurtainForPlayerId == null &&
        uiState.colonyReport == null && !showCrossroadsDrawer && viewer != null && !viewer.isBot &&
        activeCrossroads.playerId == viewer.id
    ) {
        DowCrossroadsEventModal(
            card = crossroadsCard,
            triggeredByAction = activeCrossroads.triggeredByAction,
            strings = strings,
            onChooseOption = viewModel::resolveCrossroads,
        )
    }

    val pendingSearch = state.pendingSearch
    if (pendingSearch != null && uiState.privacyCurtainForPlayerId == null && pendingSearch.playerId == viewer?.id) {
        DowSearchDialog(
            pendingSearch = pendingSearch,
            state = state,
            strings = strings,
            onKeepCard = viewModel::resolveSearch,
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
    val showExileOverlay = uiState.colonyReport == null && uiState.starvationPenaltyReport == null && !state.isOver() && uiState.privacyCurtainForPlayerId == null && (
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

    // Step-by-Step Animated Colony Phase Storyboard (Food -> Waste -> Crisis -> Zombies -> Round Advance).
    // Board mode presents this on the table itself (camera + chapter rail), never as a dialog.
    val onBoardTable = boardViewMode == DowBoardViewMode.TABLETOP_BOARD
    val colonySequence = uiState.colonyPhaseSequence
    if (colonySequence != null && !onBoardTable && uiState.privacyCurtainForPlayerId == null && !state.isOver()) {
        DowColonyPhaseSequenceOverlay(
            sequence = colonySequence,
            strings = strings,
            onNextStep = viewModel::advanceColonyPhaseStep,
            onSkipAll = viewModel::skipColonyPhaseSequence,
            onSwitchToCompactSummary = { viewModel.setAnimationsEnabled(false) },
        )
    }

    // End-of-Round Starvation Penalty Overlay (legacy fallback when outside storyboard/compact summary)
    val starvationReport = uiState.starvationPenaltyReport
    if (starvationReport != null && colonySequence == null && !onBoardTable &&
        uiState.privacyCurtainForPlayerId == null && !state.isOver()
    ) {
        DowStarvationPenaltyOverlay(
            state = state,
            report = starvationReport,
            strings = strings,
            onAcknowledge = viewModel::dismissStarvationPenalty,
        )
    }

    // Compact Colony Phase Summary Dialog (shown when Bot & Colony Animations are opted out)
    val colonyReport = uiState.colonyReport
    if (colonyReport != null && colonySequence == null && starvationReport == null && !onBoardTable &&
        uiState.privacyCurtainForPlayerId == null && !state.isOver()
    ) {
        DowColonyPhaseReportDialog(
            report = colonyReport,
            strings = strings,
            onDismiss = viewModel::dismissColonyReport,
        )
    }

    // Parchment Panic Deck Overlay — auto-opens when Colony noise exceeds threshold
    if ((state.activePanic != null || manualPanicOverlayOpen) &&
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

    // Start-of-Round Parchment Crisis Board Overlay (auto-opens at round start or on-demand)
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

    // Classified Secret Sabotage Panel — strictly gated to the active Betrayer only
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
            onOpenExileTab = { commandDeckTab = DowDeckTab.TABLE },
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
                    subtitle = strings.t(
                        "Read the scenario and the shared objective",
                        "خواندن داستان و هدف مشترک میز",
                    ),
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
                    id = "dow_crossroads",
                    title = strings.crossroads,
                    subtitle = strings.t("Open the wax-sealed Crossroads watch deck", "گشودن دسته کارت‌های دوراهی"),
                    icon = Icons.Default.Explore,
                    badgeText = strings.digit(state.crossroadsDeck.size),
                    accent = DeadOfWinterPalette.CrossroadsHeaderAmber,
                    onClick = { showCrossroadsDrawer = true },
                ),
            )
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
            add(
                GuildMenuActionItem(
                    id = "dow_animations_toggle",
                    title = strings.t("Bot & Colony Animations", "انیمیشن ربات‌ها و مرحله کلنی"),
                    subtitle = if (uiState.animationsEnabled) {
                        strings.t(
                            "On — watch bot actions & step-by-step Colony Phase",
                            "فعال — نمایش انیمیشن ربات‌ها و مرحله کلنی گام‌به‌گام",
                        )
                    } else {
                        strings.t(
                            "Off — fast bot turns & compact Colony summary",
                            "خاموش — نوبت سریع ربات‌ها و خلاصه کوتاه کلنی",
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

    if (showStoryObjective) {
        DowStoryObjectiveDialog(
            state = state,
            strings = strings,
            onDismiss = { showStoryObjective = false },
        )
    }

    // Multi-die ability picker (James Meyers): choose one or more unspent action dice.
    val pickerSurvivor = uiState.abilityDicePickerSurvivorId?.let { viewer?.survivorById(it) }
    val pickerDef = pickerSurvivor?.let { DowContent.survivorById(it.cardId) }
    if (pickerSurvivor != null && pickerDef != null && uiState.privacyCurtainForPlayerId == null) {
        val pickerDice = viewer?.let { DowDiceSystem.legacyDice(it) }
            .orEmpty()
            .filter { !it.spent }
            .map { it.rank }
        DowAbilityDicePickerDialog(
            survivorName = if (strings.isPersian) pickerDef.nameFa else pickerDef.name,
            dice = pickerDice,
            selectedIndices = uiState.abilityDicePickerIndices,
            strings = strings,
            onToggleDie = viewModel::toggleAbilityDie,
            onConfirm = viewModel::confirmAbilityDice,
            onDismiss = viewModel::dismissAbilityDicePicker,
        )
    }

    // Formal card request addressed to the viewer: the target picks the card or declines.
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

    if (showRivalsSheet && uiState.privacyCurtainForPlayerId == null) {
        DowRivalsSheet(
            state = state,
            viewingPlayerId = viewer?.id,
            strings = strings,
            onDismiss = { showRivalsSheet = false },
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

    // Shared GuildHall Leave / Host Terminate Dialogs (CONTRIBUTING.md compliant)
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

/**
 * Compact, plain-language Turn Guidance Strip displayed below the Dead of Winter top HUD.
 * Keeps every player oriented on whose turn it is, which survivor is selected, and the clearest next step.
 */
@Composable
private fun DowTurnGuidanceStrip(
    state: DowGameState,
    activePlayer: DowPlayerState?,
    selectedSurvivor: DowSurvivorState?,
    isMyTurn: Boolean,
    unusedDiceCount: Int,
    selectedDieValue: Int?,
    strings: DowStrings,
    onOpenPanic: () -> Unit,
    onInspectSelectedLocation: (String) -> Unit,
    onResolveColonyPhase: () -> Unit,
) {
    val isPanic = state.activePanic != null
    val isColonyPhase = state.phaseEnum() == DowPhase.COLONY_PHASE
    val survName = selectedSurvivor?.let { surv ->
        state.survivorCard(surv.cardId)?.let { if (strings.isPersian) it.nameFa else it.name }
    }
    val locDef = selectedSurvivor?.let { DowBoard.locationById(it.locationId) }
    val locName = locDef?.let { if (strings.isPersian) it.nameFa else it.nameEn }

    val (accent, icon, message, actionLabel, onAction) = when {
        isPanic -> Quintet(
            DeadOfWinterPalette.BiohazardCrimson,
            Icons.Default.Warning,
            strings.t(
                "Colony Panic triggered! Resolve the panic card before continuing.",
                "وحشت کلنی فعال شد! قبل از ادامه کارت وحشت را حل کنید.",
            ),
            strings.t("Resolve", "حل بحران"),
            onOpenPanic,
        )
        isColonyPhase -> Quintet(
            BurnishedGold,
            Icons.Default.HourglassTop,
            strings.t(
                "Colony Phase: Feed survivors, check crisis, and clear waste.",
                "فاز کلنی: تأمین غذا، بررسی بحران و پاکسازی زباله.",
            ),
            strings.t("Resolve", "اجرا"),
            onResolveColonyPhase,
        )
        !isMyTurn -> Quintet(
            DeadOfWinterPalette.GlacierIceDeep,
            Icons.Default.HourglassTop,
            strings.t(
                "Waiting for ${activePlayer?.name ?: "next player"} to finish their turn.",
                "منتظر پایان نوبت ${activePlayer?.name ?: "بازیکن بعدی"}.",
            ),
            null,
            null,
        )
        unusedDiceCount == 0 -> Quintet(
            ImperialJade,
            Icons.Default.Shield,
            strings.t(
                "All Action Dice spent — contribute to Crisis or tap End Turn.",
                "همه تاس‌های اقدام مصرف شدند — به بحران کمک کنید یا نوبت را پایان دهید.",
            ),
            null,
            null,
        )
        selectedDieValue == null -> Quintet(
            BurnishedGold,
            Icons.Default.Casino,
            if (survName != null && locName != null) {
                strings.t(
                    "Step 1: Pick an Action Die below · $survName @ $locName",
                    "گام ۱: یک تاس اقدام انتخاب کنید · $survName در $locName",
                )
            } else {
                strings.t(
                    "Step 1: Tap an Action Die below to arm an action.",
                    "گام ۱: برای شروع اقدام، یک تاس در پایین انتخاب کنید.",
                )
            },
            locName,
            selectedSurvivor?.locationId?.let { locId -> { onInspectSelectedLocation(locId) } },
        )
        else -> Quintet(
            ImperialJade,
            Icons.Default.Casino,
            if (survName != null && locName != null) {
                strings.t(
                    "Die ${strings.digit(selectedDieValue)} armed · $survName @ $locName",
                    "تاس ${strings.digit(selectedDieValue)} آماده · $survName در $locName",
                )
            } else {
                strings.t(
                    "Action Die ${strings.digit(selectedDieValue)} armed — choose an action.",
                    "تاس اقدام ${strings.digit(selectedDieValue)} آماده است — اقدام را انتخاب کنید.",
                )
            },
            locName,
            selectedSurvivor?.locationId?.let { locId -> { onInspectSelectedLocation(locId) } },
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .testTag("dow_turn_guidance_strip"),
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 36.dp)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (accent == BurnishedGold) BurnishedGoldBright else accent,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (actionLabel != null && onAction != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .clickable(onClick = onAction)
                        .testTag("dow_turn_guidance_action"),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isPanic) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

private data class Quintet<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E,
)

