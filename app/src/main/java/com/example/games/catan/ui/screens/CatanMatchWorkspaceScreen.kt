package com.example.games.catan.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.CatanPalette
import com.example.core.ui.GameImmersiveFullscreenEffect
import com.example.core.ui.GuildInGameMenuSheet
import com.example.core.ui.GuildMenuActionItem
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.core.ui.LeaveTableConfirmDialog
import com.example.games.catan.engine.CatanEngine
import com.example.games.catan.model.CatanCosts
import com.example.games.catan.model.CatanDevCardType
import com.example.games.catan.model.CatanHarbor
import com.example.games.catan.model.CatanPhase
import com.example.games.catan.model.CatanResource
import com.example.games.catan.model.CatanTradeOffer
import com.example.games.catan.ui.CatanStrings
import com.example.games.catan.ui.components.CatanActiveTradeBanner
import com.example.games.catan.ui.components.CatanBoardTransform
import com.example.games.catan.ui.components.CatanBuildCostsDialog
import com.example.games.catan.ui.components.CatanDevCardRevealDialog
import com.example.games.catan.ui.components.CatanDevCardsDialog
import com.example.games.catan.ui.components.CatanDevResourcePickerDialog
import com.example.games.catan.ui.components.CatanDiceRollOverlay
import com.example.games.catan.ui.components.CatanDiscardSevenDialog
import com.example.games.catan.ui.components.CatanGoldHarvestDialog
import com.example.games.catan.ui.components.CatanHarvestFlightOverlay
import com.example.games.catan.ui.components.CatanIslandCanvas
import com.example.games.catan.ui.components.CatanLandscapeTopHud
import com.example.games.catan.ui.components.CatanMatchLogDialog
import com.example.games.catan.ui.components.CatanPassDeviceCurtain
import com.example.games.catan.ui.components.CatanPinConfirmBar
import com.example.games.catan.ui.components.CatanResourceHandStrip
import com.example.games.catan.ui.components.CatanRightCommandRail
import com.example.games.catan.ui.components.CatanRulesDialog
import com.example.games.catan.ui.components.CatanStealVictimDialog
import com.example.games.catan.ui.components.CatanTableEffectsOverlay
import com.example.games.catan.ui.components.CatanTacticalAnalyticsDialog
import com.example.games.catan.ui.components.CatanTradeDrawer
import com.example.games.catan.ui.components.CatanVictoryOverlay
import com.example.games.catan.viewmodel.CatanBuildTool
import com.example.games.catan.viewmodel.CatanTradeTab
import com.example.games.catan.viewmodel.CatanUiState

private tailrec fun Context.findCatanActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findCatanActivity()
    else -> null
}

@Composable
fun CatanMatchWorkspaceScreen(
    uiState: CatanUiState,
    soundEnabled: Boolean,
    unreadChatCount: Int,
    onToggleSound: () -> Unit,
    onOpenOnlineChat: () -> Unit,
    onVertexTapped: (Int) -> Unit,
    onEdgeTapped: (Int) -> Unit,
    onHexTapped: (Int) -> Unit,
    onRollDice: () -> Unit,
    onEndTurn: () -> Unit,
    onSelectBuildTool: (CatanBuildTool) -> Unit,
    onBuyDevCard: () -> Unit,
    onOpenTradeDrawer: () -> Unit,
    onCloseTradeDrawer: () -> Unit,
    onSelectTradeTab: (CatanTradeTab) -> Unit,
    onSelectTradeTarget: (String?) -> Unit,
    onAdjustOffering: (CatanResource, Int) -> Unit,
    onAdjustRequesting: (CatanResource, Int) -> Unit,
    onSubmitPlayerTrade: () -> Unit,
    onSelectMaritimeGive: (CatanResource) -> Unit,
    onSelectMaritimeReceive: (CatanResource) -> Unit,
    onExecuteMaritimeTrade: () -> Unit,
    onRespondTrade: (String, Boolean) -> Unit,
    onFinalizeTrade: (String) -> Unit,
    onCancelTrade: () -> Unit,
    onSetShowDevCards: (Boolean) -> Unit,
    onPlayKnight: () -> Unit,
    onPlayRoadBuilding: () -> Unit,
    onOpenDevPrompt: (CatanDevCardType?) -> Unit,
    onPlayYearOfPlenty: (CatanResource, CatanResource) -> Unit,
    onPlayMonopoly: (CatanResource) -> Unit,
    onDismissDevReveal: () -> Unit,
    onConfirmDiscard: (Map<CatanResource, Int>) -> Unit,
    onStealVictim: (String) -> Unit,
    onDismissHandoff: () -> Unit,
    onSetShowLogs: (Boolean) -> Unit,
    onSetShowRules: (Boolean) -> Unit,
    onSetShowBuildCosts: (Boolean) -> Unit,
    onClearError: () -> Unit,
    onPlayAgain: () -> Unit,
    onLeaveTable: () -> Unit,
    onHarborTapped: ((CatanHarbor) -> Unit)? = null,
    onConfirmBoardPin: () -> Unit = {},
    onCancelBoardPin: () -> Unit = {},
    onUndoSetup: () -> Unit = {},
    onClaimGoldResources: (Map<CatanResource, Int>) -> Unit = {},
    onOpenCounterTrade: (String, CatanTradeOffer) -> Unit = { _, _ -> },
    onTogglePipHeatmap: () -> Unit = {},
    onSetShowTacticalStats: (Boolean) -> Unit = {},
    isCurrentUserHost: Boolean = false,
    onTerminateHostMatch: (() -> Unit)? = null,
    onLeaveKeepOpen: (() -> Unit)? = null,
) {
    val appStrings = LocalAppStrings.current
    val isPersian = appStrings.isPersian
    val context = LocalContext.current
    val haptics = rememberBoardHaptics()

    // Full-screen immersive gameplay + sensor landscape lock matching GuildHall standards
    GameImmersiveFullscreenEffect()
    DisposableEffect(context) {
        val activity = context.findCatanActivity()
        val previousOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            activity?.requestedOrientation = previousOrientation
        }
    }

    val state = uiState.matchState

    var dockExpanded by rememberSaveable { mutableStateOf(true) }
    var showMatchMenu by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var boardTransform by remember { mutableStateOf(CatanBoardTransform()) }

    BackHandler {
        when {
            uiState.pendingBoardPin != null -> onCancelBoardPin()
            uiState.tradeDraft.open -> onCloseTradeDrawer()
            uiState.showTacticalStatsSheet -> onSetShowTacticalStats(false)
            uiState.showDevCardsSheet -> onSetShowDevCards(false)
            uiState.pendingDevPrompt != null -> onOpenDevPrompt(null)
            uiState.showBuildCostsDialog -> onSetShowBuildCosts(false)
            uiState.showLogsDialog -> onSetShowLogs(false)
            uiState.showRulesDialog -> onSetShowRules(false)
            showMatchMenu -> showMatchMenu = false
            else -> showLeaveConfirm = true
        }
    }

    if (state == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CatanPalette.OceanDeep),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (isPersian) "در حال بارگذاری نقشه جزیره کاتان..." else "Charting the Island of Catan...",
                style = MaterialTheme.typography.titleMedium,
                color = CatanPalette.CompassGold,
            )
        }
        return
    }

    val viewingPlayer = state.playerById(uiState.viewingPlayerId ?: "")
        ?: state.players.firstOrNull { !it.isBot }
        ?: state.players.first()

    val isMyTurn = !state.activePlayer.effectiveBot() &&
        (uiState.isPassAndPlay || state.activePlayer.id == viewingPlayer.id)

    // Compute live highlighted legal targets on the island for direct tap-on-board construction
    val legalVertices = remember(state, viewingPlayer.id, isMyTurn, uiState.selectedBuildTool) {
        if (!isMyTurn) emptySet()
        else when (state.phase) {
            CatanPhase.SETUP_SETTLEMENT_1, CatanPhase.SETUP_SETTLEMENT_2 ->
                CatanEngine.legalSetupSettlementVertices(state)
            CatanPhase.MAIN_TURN -> when (uiState.selectedBuildTool) {
                CatanBuildTool.SETTLEMENT ->
                    if (viewingPlayer.hasResources(CatanCosts.SETTLEMENT)) CatanEngine.legalSettlementVertices(state, viewingPlayer.id) else emptySet()
                CatanBuildTool.CITY ->
                    if (viewingPlayer.hasResources(CatanCosts.CITY)) CatanEngine.legalCityVertices(state, viewingPlayer.id) else emptySet()
                CatanBuildTool.NONE -> buildSet {
                    if (viewingPlayer.hasResources(CatanCosts.SETTLEMENT)) addAll(CatanEngine.legalSettlementVertices(state, viewingPlayer.id))
                    if (viewingPlayer.hasResources(CatanCosts.CITY)) addAll(CatanEngine.legalCityVertices(state, viewingPlayer.id))
                }
                CatanBuildTool.ROAD -> emptySet()
            }
            else -> emptySet()
        }
    }

    val legalEdges = remember(state, viewingPlayer.id, isMyTurn, uiState.selectedBuildTool) {
        if (!isMyTurn) emptySet()
        else when (state.phase) {
            CatanPhase.SETUP_ROAD_1, CatanPhase.SETUP_ROAD_2 ->
                CatanEngine.legalSetupRoadEdges(state)
            CatanPhase.ROAD_BUILDING_FREE ->
                CatanEngine.legalRoadEdges(state, viewingPlayer.id)
            CatanPhase.MAIN_TURN ->
                if ((uiState.selectedBuildTool == CatanBuildTool.ROAD || uiState.selectedBuildTool == CatanBuildTool.NONE) &&
                    viewingPlayer.hasResources(CatanCosts.ROAD)
                ) {
                    CatanEngine.legalRoadEdges(state, viewingPlayer.id)
                } else emptySet()
            else -> emptySet()
        }
    }

    val legalRobberHexes = remember(state, viewingPlayer.id, isMyTurn) {
        if (isMyTurn && state.phase == CatanPhase.MOVE_ROBBER) {
            CatanEngine.legalRobberHexIds(state, viewingPlayer.id)
        } else emptySet()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CatanPalette.OceanDeep)
            .testTag("catan_match_workspace"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CatanLandscapeTopHud(
                state = state,
                isPersian = isPersian,
                isOnline = uiState.isOnline,
                unreadChatCount = unreadChatCount,
                onBack = { showLeaveConfirm = true },
                onOpenOnlineChat = onOpenOnlineChat,
                onOpenMenu = { showMatchMenu = true },
                soundEnabled = soundEnabled,
                onToggleSound = onToggleSound,
                onOpenLogs = { onSetShowLogs(true) },
                onOpenRules = { onSetShowRules(true) },
                showPipHeatmap = uiState.showPipHeatmap,
                onTogglePipHeatmap = onTogglePipHeatmap,
                onOpenAnalytics = { onSetShowTacticalStats(true) },
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .displayCutoutPadding(),
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Left/Center Primary Island Stage
                    Box(
                        modifier = Modifier
                            .weight(if (dockExpanded) 0.68f else 1f)
                            .fillMaxHeight(),
                    ) {
                        CatanIslandCanvas(
                            state = state,
                            legalVertices = legalVertices,
                            legalEdges = legalEdges,
                            legalRobberHexes = legalRobberHexes,
                            onVertexTapped = onVertexTapped,
                            onEdgeTapped = onEdgeTapped,
                            onHexTapped = onHexTapped,
                            viewingPlayerId = viewingPlayer.id,
                            onHarborTapped = { harbor ->
                                if (isMyTurn && state.phase == CatanPhase.MAIN_TURN) {
                                    if (onHarborTapped != null) {
                                        onHarborTapped(harbor)
                                    } else {
                                        onOpenTradeDrawer()
                                    }
                                }
                            },
                            isPersian = isPersian,
                            showPipHeatmap = uiState.showPipHeatmap,
                            pendingPin = uiState.pendingBoardPin,
                            onBoardTransformChanged = { boardTransform = it },
                            modifier = Modifier.fillMaxSize(),
                        )

                        // Hex-to-hand flying resource tokens on dice harvest
                        if (state.phase != CatanPhase.GAME_OVER) {
                            CatanHarvestFlightOverlay(
                                state = state,
                                viewingPlayerId = viewingPlayer.id,
                                boardTransform = boardTransform,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        // Floating Resource Popups, Robber Raid & Knight Charge Banners, and Maritime Bot Banter
                        if (state.phase != CatanPhase.GAME_OVER) {
                            CatanTableEffectsOverlay(
                                state = state,
                                isPersian = isPersian,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        // Dual tactile tumbling Dice Roll overlay
                        if (state.phase != CatanPhase.GAME_OVER) {
                            CatanDiceRollOverlay(
                                state = state,
                                isPersian = isPersian,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }

                        // Floating Active Trade Offer Banner
                        state.activeTrade?.let { trade ->
                            CatanActiveTradeBanner(
                                state = state,
                                trade = trade,
                                viewingPlayerId = viewingPlayer.id,
                                isPassAndPlay = uiState.isPassAndPlay,
                                isPersian = isPersian,
                                onRespond = onRespondTrade,
                                onFinalize = onFinalizeTrade,
                                onCancel = onCancelTrade,
                                onCounterOffer = onOpenCounterTrade,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .widthIn(max = 480.dp),
                            )
                        }

                        // Floating Tap Confirmation Pin Bar (sits above Resource Hand Strip)
                        CatanPinConfirmBar(
                            state = state,
                            pendingPin = uiState.pendingBoardPin,
                            selectedBuildTool = uiState.selectedBuildTool,
                            isPersian = isPersian,
                            onConfirm = onConfirmBoardPin,
                            onCancel = onCancelBoardPin,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 64.dp),
                        )

                        // Bottom Resource Hand Strip (tap to open Trade Desk on main turn)
                        CatanResourceHandStrip(
                            state = state,
                            player = viewingPlayer,
                            isPersian = isPersian,
                            onOpenTrade = if (isMyTurn && state.phase == CatanPhase.MAIN_TURN) onOpenTradeDrawer else null,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )

                        // Slim Collapsible Command Rail Handle (matching Monopoly & Dead of Winter)
                        if (!uiState.tradeDraft.open) {
                            Surface(
                                shape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp),
                                color = CatanPalette.RailSurface.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, CatanPalette.CompassGold.copy(alpha = 0.68f)),
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .navigationBarsPadding(),
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics.cardTap()
                                        dockExpanded = !dockExpanded
                                    },
                                    modifier = Modifier.testTag("catan_dock_toggle_btn"),
                                ) {
                                    Icon(
                                        imageVector = if (dockExpanded) Icons.Default.ChevronRight else Icons.Default.ChevronLeft,
                                        contentDescription = if (dockExpanded) "Collapse Rail" else "Expand Rail",
                                        tint = CatanPalette.CompassGold,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Collapsible Right Command & Scoreboard Rail
                    AnimatedVisibility(
                        visible = dockExpanded,
                        modifier = if (dockExpanded) Modifier.weight(0.32f) else Modifier,
                    ) {
                        CatanRightCommandRail(
                            state = state,
                            viewingPlayer = viewingPlayer,
                            isMyTurn = isMyTurn,
                            selectedBuildTool = uiState.selectedBuildTool,
                            isPersian = isPersian,
                            onRollDice = onRollDice,
                            onEndTurn = onEndTurn,
                            onSelectBuildTool = onSelectBuildTool,
                            onBuyDevCard = onBuyDevCard,
                            onOpenTradeDrawer = onOpenTradeDrawer,
                            onOpenDevCards = { onSetShowDevCards(true) },
                            onUndoSetup = onUndoSetup,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Slide-Out Gilded Trade & Maritime Bank Drawer
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.tradeDraft.open,
                    enter = slideInHorizontally(initialOffsetX = { it }),
                    exit = slideOutHorizontally(targetOffsetX = { it }),
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    val tradeActor = uiState.tradeDraft.counterActorId
                        ?.let { state.playerById(it) }
                        ?: viewingPlayer
                    CatanTradeDrawer(
                        state = state,
                        actor = tradeActor,
                        draft = uiState.tradeDraft,
                        isPersian = isPersian,
                        onClose = onCloseTradeDrawer,
                        onSelectTab = onSelectTradeTab,
                        onSelectTarget = onSelectTradeTarget,
                        onAdjustOffering = onAdjustOffering,
                        onAdjustRequesting = onAdjustRequesting,
                        onSubmitPlayerTrade = onSubmitPlayerTrade,
                        onSelectMaritimeGive = onSelectMaritimeGive,
                        onSelectMaritimeReceive = onSelectMaritimeReceive,
                        onExecuteMaritimeTrade = onExecuteMaritimeTrade,
                    )
                }

                // Transient Error Toast Pill
                val errorMsg = if (isPersian) uiState.lastErrorFa else uiState.lastErrorEn
                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            onClearError()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = CatanPalette.DangerCrimson,
                        border = BorderStroke(1.dp, CatanPalette.CompassGold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                    ) {
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.labelLarge,
                            color = CatanPalette.WarmIvory,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        // Full-Screen Pass-and-Play Privacy Handoff Curtain
        if (uiState.handoffPlayerName != null) {
            val nextPlayer = state.players.firstOrNull { it.name == uiState.handoffPlayerName }
                ?: state.activePlayer
            CatanPassDeviceCurtain(
                nextPlayer = nextPlayer,
                isPersian = isPersian,
                onReady = onDismissHandoff,
            )
        }
    }

    // Mandatory 7-Roll Discard Dialog (for local human needing to discard)
    if (state.phase == CatanPhase.DISCARD_SEVEN && uiState.handoffPlayerName == null) {
        val targetDiscardId = if (uiState.isPassAndPlay) {
            state.pendingDiscardPlayerIds.firstOrNull { id -> state.playerById(id)?.effectiveBot() != true }
        } else {
            state.pendingDiscardPlayerIds.firstOrNull { it == viewingPlayer.id }
        }
        val discardPlayer = targetDiscardId?.let { state.playerById(it) }
        if (discardPlayer != null) {
            CatanDiscardSevenDialog(
                player = discardPlayer,
                isPersian = isPersian,
                onConfirmDiscard = onConfirmDiscard,
            )
        }
    }

    // Steal Victim Picker Dialog
    if (state.phase == CatanPhase.STEAL_CARD && isMyTurn && state.pendingStealVictimIds.isNotEmpty()) {
        CatanStealVictimDialog(
            state = state,
            victimIds = state.pendingStealVictimIds,
            isPersian = isPersian,
            onSelectVictim = onStealVictim,
        )
    }

    // Vintage Parlor Development Card Reveal Dialog
    val reveal = state.lastDevCardReveal
    if (reveal != null && reveal.seq > uiState.dismissedDevRevealSeq && uiState.handoffPlayerName == null) {
        val visibleToViewer = !reveal.isPurchase || reveal.playerId == viewingPlayer.id || uiState.isPassAndPlay
        if (visibleToViewer) {
            val actorName = state.playerById(reveal.playerId)?.name ?: ""
            CatanDevCardRevealDialog(
                reveal = reveal,
                actorName = actorName,
                isPersian = isPersian,
                onDismiss = onDismissDevReveal,
            )
        }
    }

    // Development Cards Hand Sheet
    if (uiState.showDevCardsSheet) {
        CatanDevCardsDialog(
            state = state,
            player = viewingPlayer,
            isPersian = isPersian,
            onPlayKnight = onPlayKnight,
            onPlayRoadBuilding = onPlayRoadBuilding,
            onOpenYearOfPlenty = { onOpenDevPrompt(CatanDevCardType.YEAR_OF_PLENTY) },
            onOpenMonopoly = { onOpenDevPrompt(CatanDevCardType.MONOPOLY) },
            onDismiss = { onSetShowDevCards(false) },
        )
    }

    // Year of Plenty / Monopoly Resource Picker
    uiState.pendingDevPrompt?.let { cardType ->
        CatanDevResourcePickerDialog(
            cardType = cardType,
            isPersian = isPersian,
            onConfirmYearOfPlenty = onPlayYearOfPlenty,
            onConfirmMonopoly = onPlayMonopoly,
            onDismiss = { onOpenDevPrompt(null) },
        )
    }

    // Gold River Resource Picker Dialog (when a Gold River hex rolls for a local human)
    if (state.phase == CatanPhase.GOLD_HARVEST_CHOICE && uiState.handoffPlayerName == null) {
        val targetGoldId = if (uiState.isPassAndPlay) {
            state.pendingGoldPicks.keys.firstOrNull { id -> state.playerById(id)?.effectiveBot() != true }
        } else {
            state.pendingGoldPicks.keys.firstOrNull { it == viewingPlayer.id }
        }
        val goldPlayer = targetGoldId?.let { state.playerById(it) }
        val goldCount = targetGoldId?.let { state.pendingGoldPicks[it] } ?: 0
        if (goldPlayer != null && goldCount > 0) {
            CatanGoldHarvestDialog(
                state = state,
                player = goldPlayer,
                requiredPicks = goldCount,
                isPersian = isPersian,
                onConfirm = onClaimGoldResources,
            )
        }
    }

    // Tactical Analytics Sheet (Production Forecast + Dice Roll Histogram)
    if (uiState.showTacticalStatsSheet) {
        CatanTacticalAnalyticsDialog(
            state = state,
            viewingPlayer = viewingPlayer,
            isPersian = isPersian,
            onDismiss = { onSetShowTacticalStats(false) },
        )
    }

    if (uiState.showBuildCostsDialog) {
        CatanBuildCostsDialog(isPersian = isPersian, onDismiss = { onSetShowBuildCosts(false) })
    }

    if (uiState.showRulesDialog) {
        CatanRulesDialog(isPersian = isPersian, onDismiss = { onSetShowRules(false) })
    }

    if (uiState.showLogsDialog) {
        CatanMatchLogDialog(state = state, isPersian = isPersian, onDismiss = { onSetShowLogs(false) })
    }

    if (state.phase == CatanPhase.GAME_OVER) {
        CatanVictoryOverlay(
            state = state,
            isPersian = isPersian,
            onPlayAgain = onPlayAgain,
            onExitToHub = onLeaveTable,
        )
    }

    // Canonical Unified GuildHall In-Game Match Menu Sheet
    if (showMatchMenu) {
        GuildInGameMenuSheet(
            gameTitle = CatanStrings.title(isPersian),
            statusLabel = if (isPersian) "نوبت ${state.turnNumber} · هدف ${state.rules.targetVictoryPoints}" else "Turn ${state.turnNumber} · Goal ${state.rules.targetVictoryPoints} VP",
            modeLabel = when {
                uiState.isOnline -> if (isPersian) "آنلاین ابری" else "Online Cloud"
                uiState.isNearby -> if (isPersian) "شبکه محلی" else "Nearby P2P"
                else -> if (isPersian) "نوبتی روی دستگاه" else "Pass & Play"
            },
            soundEnabled = soundEnabled,
            onToggleSound = onToggleSound,
            onOpenRules = {
                showMatchMenu = false
                onSetShowRules(true)
            },
            onLeaveTable = {
                showMatchMenu = false
                showLeaveConfirm = true
            },
            onDismiss = { showMatchMenu = false },
            showRoomChat = uiState.isOnline,
            unreadChatCount = unreadChatCount,
            onOpenRoomChat = {
                showMatchMenu = false
                onOpenOnlineChat()
            },
            gameActions = listOf(
                GuildMenuActionItem(
                    id = "catan_build_costs",
                    title = CatanStrings.buildCosts(isPersian),
                    subtitle = if (isPersian) "هزینه ساخت جاده، آبادی، شهر و کارت پیشرفت" else "Resource costs for Roads, Settlements, Cities & Dev Cards",
                    icon = Icons.Default.Build,
                    onClick = {
                        showMatchMenu = false
                        onSetShowBuildCosts(true)
                    },
                ),
                GuildMenuActionItem(
                    id = "catan_chronicle",
                    title = CatanStrings.matchLog(isPersian),
                    subtitle = if (isPersian) "مشاهده تاریخچه حرکات و برداشت‌ها" else "Inspect recent turns, harvests, and trades",
                    icon = Icons.Default.History,
                    onClick = {
                        showMatchMenu = false
                        onSetShowLogs(true)
                    },
                ),
            ),
        )
    }

    if (showLeaveConfirm) {
        if (isCurrentUserHost && (uiState.isOnline || uiState.isNearby) && onTerminateHostMatch != null) {
            HostLeaveOrTerminateDialog(
                isPersian = isPersian,
                isOnline = uiState.isOnline,
                onTerminateGame = {
                    showLeaveConfirm = false
                    onTerminateHostMatch()
                },
                onLeaveKeepOpen = if (uiState.isOnline && onLeaveKeepOpen != null) {
                    {
                        showLeaveConfirm = false
                        onLeaveKeepOpen()
                    }
                } else {
                    null
                },
                onStay = { showLeaveConfirm = false },
            )
        } else {
            LeaveTableConfirmDialog(
                title = if (isPersian) "خروج از جزیره کاتان؟" else "Leave Catan Table?",
                body = if (uiState.isPassAndPlay) {
                    if (isPersian) "پیشرفت بازی محلی شما به‌طور خودکار ذخیره شده است." else "Your local match progress is auto-saved so you can resume later."
                } else {
                    if (isPersian) "آیا مطمئنید می‌خواهید میز را ترک کنید؟" else "Are you sure you want to leave this match?"
                },
                leaveLabel = if (isPersian) "خروج از میز" else "Leave Table",
                stayLabel = CatanStrings.cancel(isPersian),
                onLeave = {
                    showLeaveConfirm = false
                    onLeaveTable()
                },
                onStay = { showLeaveConfirm = false },
            )
        }
    }
}
