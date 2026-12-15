package com.example.games.chinatown.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.achievements.EndGameAchievementPopupDialog
import com.example.core.audio.BoardSfx
import com.example.core.audio.LocalSoundManager
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.profile.BotChipTag
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.registry.GameCatalog
import com.example.core.storage.SavedLocalMatchSummary
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ChinatownPalette
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.theme.ParchmentSurface
import com.example.core.theme.clanColor
import com.example.core.ui.GameImmersiveFullscreenEffect
import com.example.core.ui.GuildInGameMenuSheet
import com.example.core.ui.GuildMenuActionItem
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.core.ui.LeaveTableConfirmDialog
import com.example.core.ui.MatchRecoveryOverlay
import com.example.games.chinatown.engine.ChinatownBoardLayout
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.engine.ChinatownMapVision
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerState
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeStatus
import com.example.games.chinatown.ui.components.BusinessEmblemIcon
import com.example.games.chinatown.ui.components.ChinatownCollapsedDockPullTab
import com.example.games.chinatown.ui.components.ChinatownDockTab
import com.example.games.chinatown.ui.components.ChinatownExpandedDockEdgeHandle
import com.example.games.chinatown.ui.components.ChinatownLandscapeCommandDock
import com.example.games.chinatown.ui.components.ChinatownLandscapeMapCanvas
import com.example.games.chinatown.ui.components.ChinatownLandscapeTopHud
import com.example.games.chinatown.ui.components.EndGameVictoryOverlay
import com.example.games.chinatown.ui.components.ParchmentTradeDeskModal
import com.example.games.chinatown.ui.components.RulesReferenceBottomSheet
import com.example.games.chinatown.viewmodel.SessionUiState
import com.example.games.chinatown.viewmodel.TradeDraft
import com.example.hub.RoomChatModalSheet
import kotlinx.coroutines.delay

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Fullscreen Horizontal Landscape Chinatown 1965 Match Workspace (benchmarked on Risk & Dead of Winter):
 * - Auto-locks to immersive fullscreen horizontal landscape (`SCREEN_ORIENTATION_SENSOR_LANDSCAPE`)
 * - Slim single-row Top Telemetry HUD with Year 1–6 stepper, live phase, wealth & clan status chips
 * - Full-bleed illustrated 1965 Manhattan Chinatown street map with live on-map chain payouts,
 *   build income deltas, adjacency sparks, and glowing trade arcs
 * - Collapsible right command dock with outer-edge seam handle, single-scroll LazyColumn,
 *   and built-in Slide-Over Trade Panel synced live with tap-on-map lot picking
 * - Compact top-left map-only toast notifications (zero layout reflow, never overlaps menus or dock)
 */
@Composable
fun MatchWorkspaceScreen(
    uiState: SessionUiState,
    soundEnabled: Boolean,
    canReplaceWithBot: Boolean,
    onToggleSound: () -> Unit,
    onFocusBlock: (Int?) -> Unit,
    onLotTapped: (Int) -> Unit,
    onToggleKeepLot: (Int) -> Unit,
    onConfirmKeepLots: () -> Unit,
    onDrawShops: () -> Unit,
    onSelectShopToBuild: (String?) -> Unit,
    onUpdateTradeDraft: ((TradeDraft) -> TradeDraft) -> Unit,
    onSendTradeOffer: () -> Unit,
    onRespondTradeOffer: (String, Boolean) -> Unit,
    onCounterTradeOffer: (TradeOffer) -> Unit,
    onToggleDoneTrading: (Boolean) -> Unit,
    onToggleDoneBuilding: (Boolean) -> Unit,
    onUndoLastBuild: () -> Unit = {},
    onUndoAllBuilds: () -> Unit = {},
    onAdvanceIncome: () -> Unit,
    onRevealPrivacyCurtain: () -> Unit,
    onSwitchPassAndPlayPlayer: (String) -> Unit,
    onReplacePlayerWithBot: (String) -> Unit,
    onDismissEndGameAwards: () -> Unit,
    onReplayEndGameAwards: () -> Unit,
    onClearBanner: () -> Unit,
    onRematchPassAndPlay: () -> Unit,
    onSendRoomChat: (String) -> Unit = {},
    onSetRoomChatOpen: (Boolean) -> Unit = {},
    onClearRoomChatError: () -> Unit = {},
    nearbyState: NearbyConnectionUiState = NearbyConnectionUiState(),
    onReconnectNearby: () -> Unit = {},
    onReclaimOnlineSeat: () -> Unit = {},
    friendUids: Set<String> = emptySet(),
    pendingFriendUids: Set<String> = emptySet(),
    blockedUids: Set<String> = emptySet(),
    onSendFriendRequest: (uid: String, name: String, avatarId: Int) -> Unit = { _, _, _ -> },
    onViewPlayerProfile: (String) -> Unit = {},
    savedLocalMatch: SavedLocalMatchSummary? = uiState.savedLocalMatch,
    isReconnectingOnline: Boolean = uiState.isReconnectingOnlineMatch,
    onResumeSavedMatch: () -> Unit = {},
    onRestartLocalMatch: () -> Unit = onRematchPassAndPlay,
    onExitToHub: () -> Unit,
    onTerminateMatchAsHost: () -> Unit = onExitToHub,
) {
    // Engage immersive sticky fullscreen & lock horizontal landscape matching Risk's tabletop UX
    GameImmersiveFullscreenEffect()
    val context = LocalContext.current
    DisposableEffect(context) {
        val activity = context.findActivity()
        val previousOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            activity?.requestedOrientation = previousOrientation
        }
    }

    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val soundManager = LocalSoundManager.current
    val gameState = uiState.gameState
    if (gameState == null) {
        BackHandler { onExitToHub() }
        val chinatownTitle = remember(strings.isPersian) {
            GameCatalog.gameById(GameCatalog.CHINATOWN_ID)?.title(strings.isPersian) ?: "Chinatown 1965"
        }
        MatchRecoveryOverlay(
            gameId = GameCatalog.CHINATOWN_ID,
            gameTitle = chinatownTitle,
            savedLocalMatch = savedLocalMatch,
            isReconnectingOnline = isReconnectingOnline,
            isPersian = strings.isPersian,
            onResumeSavedMatch = onResumeSavedMatch,
            onRestartNewMatch = onRestartLocalMatch,
            onExitToHub = onExitToHub,
        )
        return
    }

    val viewingPlayer = gameState.playerById(uiState.viewingPlayerId ?: "") ?: gameState.players.first()
    val phase = gameState.phaseEnum()
    val hasOnlineRoomChat = gameState.modeEnum() == GameMode.ONLINE && !uiState.activeOnlineRoomCode.isNullOrBlank()

    var isDockExpanded by rememberSaveable { mutableStateOf(true) }
    var selectedDockTab by rememberSaveable { mutableStateOf(ChinatownDockTab.PLAY) }
    var lastSeenLedgerSize by remember(gameState.sessionId) { mutableIntStateOf(gameState.ledger.size) }
    var dismissedInspectedLotId by remember { mutableStateOf<Int?>(null) }
    var showTradeDeskModal by remember { mutableStateOf(false) }
    var showLogsModal by remember { mutableStateOf(false) }
    var showMatchMenu by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    var showRoomChat by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showVictoryOverlay by rememberSaveable(gameState.sessionId) { mutableStateOf(true) }

    // Reset local quick-bar dismiss whenever a fresh lot is inspected
    LaunchedEffect(uiState.inspectedLotId) {
        if (uiState.inspectedLotId != dismissedInspectedLotId) {
            dismissedInspectedLotId = null
        }
    }
    val effectiveInspectedLotId = uiState.inspectedLotId?.takeUnless { it == dismissedInspectedLotId }

    LaunchedEffect(showRoomChat) {
        if (hasOnlineRoomChat) onSetRoomChatOpen(showRoomChat)
    }
    DisposableEffect(Unit) {
        onDispose {
            if (hasOnlineRoomChat) onSetRoomChatOpen(false)
        }
    }

    // Auto-route dock tab on phase transitions + celebratory fanfare
    LaunchedEffect(phase) {
        selectedDockTab = when (phase) {
            GamePhase.TRADE -> ChinatownDockTab.TRADE
            else -> ChinatownDockTab.PLAY
        }
        if (phase != GamePhase.TRADE) {
            showTradeDeskModal = false
        }
        if (phase == GamePhase.GAME_OVER) {
            showVictoryOverlay = true
        }
        if (phase == GamePhase.INCOME || phase == GamePhase.GAME_OVER) {
            soundManager?.play(BoardSfx.MILESTONE_FANFARE)
        }
    }

    LaunchedEffect(showLogsModal, gameState.ledger.size) {
        if (showLogsModal) {
            lastSeenLedgerSize = gameState.ledger.size
        }
    }

    // Auto-dismiss compact top-left map toast after 4.2s
    LaunchedEffect(uiState.bannerMessage) {
        if (!uiState.bannerMessage.isNullOrBlank()) {
            delay(4200L)
            onClearBanner()
        }
    }

    BackHandler {
        when {
            showMatchMenu -> showMatchMenu = false
            showLogsModal -> showLogsModal = false
            showRules -> showRules = false
            showRoomChat -> showRoomChat = false
            showTradeDeskModal -> showTradeDeskModal = false
            phase == GamePhase.GAME_OVER && !showVictoryOverlay -> {
                haptics.cardTap()
                showVictoryOverlay = true
            }
            uiState.focusedBlockId != null -> {
                haptics.blockZoomOut()
                onFocusBlock(null)
            }
            else -> showExitConfirm = true
        }
    }

    // Helper: route map taps into live Slide-Over Trade picking when negotiating
    val isLiveMapTradePicking = phase == GamePhase.TRADE &&
        isDockExpanded &&
        selectedDockTab == ChinatownDockTab.TRADE &&
        !viewingPlayer.doneTrading

    // Live on-map strategic vision model (chains, build payout deltas, synergy sparks, trade arcs)
    val vision = remember(
        gameState.boardLots,
        gameState.players,
        gameState.tradeOffers,
        gameState.phase,
        viewingPlayer.id,
        uiState.selectedShopToBuild,
        uiState.tradeDraft,
        isLiveMapTradePicking,
    ) {
        ChinatownMapVision.evaluate(
            gameState = gameState,
            viewingPlayerId = viewingPlayer.id,
            selectedShopToBuild = uiState.selectedShopToBuild,
            tradeDraft = uiState.tradeDraft,
            isTradePanelActive = isLiveMapTradePicking,
        )
    }

    // Live badge counts for dock tabs & collapsed pull-tab
    val incomingOfferCount = gameState.tradeOffers.count {
        it.status == TradeStatus.PENDING.name && it.toPlayerId == viewingPlayer.id
    }
    val quota = ChinatownEngine.quotaFor(gameState.players.size, gameState.year)
    val playBadgeCount = when (phase) {
        GamePhase.DEAL_LOTS -> if (viewingPlayer.lotSelectionDone) 0 else {
            (minOf(quota.keepLots, viewingPlayer.dealtLotIds.size) - uiState.selectedKeepLots.size).coerceAtLeast(1)
        }
        GamePhase.DRAW_SHOPS -> if (viewingPlayer.shopsDrawnThisYear) 0 else quota.drawShops
        GamePhase.BUILD -> if (viewingPlayer.doneBuilding) 0 else {
            val vacant = ChinatownEngine.ownedLotsForPlayer(gameState, viewingPlayer.id).count { it.businessType == null }
            minOf(vacant, viewingPlayer.shopHand.size)
        }
        else -> 0
    }
    val unreadLedgerCount = if (showLogsModal) 0 else {
        (gameState.ledger.size - lastSeenLedgerSize).coerceAtLeast(0)
    }
    val collapsedBadgeCount = if (phase == GamePhase.TRADE && incomingOfferCount > 0) incomingOfferCount else playBadgeCount

    val handleQuickTradeLot: (Int) -> Unit = { lotId ->
        val lot = gameState.boardLots[lotId.toString()]
        if (lot != null && phase == GamePhase.TRADE && !viewingPlayer.doneTrading) {
            isDockExpanded = true
            selectedDockTab = ChinatownDockTab.TRADE
            val defaultPartnerId = gameState.players.firstOrNull { it.id != viewingPlayer.id }?.id.orEmpty()
            when (lot.ownerId) {
                viewingPlayer.id -> {
                    onUpdateTradeDraft { draft ->
                        val nextOffered = draft.offeredLots.toMutableSet()
                        if (!nextOffered.add(lotId)) nextOffered.remove(lotId)
                        draft.copy(
                            partnerId = draft.partnerId.ifBlank { defaultPartnerId },
                            offeredLots = nextOffered,
                        )
                    }
                }
                null -> Unit
                else -> {
                    val rivalId = lot.ownerId
                    onUpdateTradeDraft { draft ->
                        if (draft.partnerId == rivalId || draft.partnerId.isBlank()) {
                            val nextReq = draft.requestedLots.toMutableSet()
                            if (!nextReq.add(lotId)) nextReq.remove(lotId)
                            draft.copy(partnerId = rivalId, requestedLots = nextReq)
                        } else {
                            // Switched to a different rival on the map: preserve our Give side, pivot Receive side cleanly
                            draft.copy(
                                partnerId = rivalId,
                                requestedCash = 0,
                                requestedLots = setOf(lotId),
                                requestedShops = emptyList(),
                                counteringOfferId = null,
                            )
                        }
                    }
                }
            }
        }
    }

    val handleMapLotTapped: (Int) -> Unit = { lotId ->
        dismissedInspectedLotId = null
        val lot = gameState.boardLots[lotId.toString()]
        if (isLiveMapTradePicking && lot?.ownerId != null) {
            handleQuickTradeLot(lotId)
            onLotTapped(lotId)
        } else {
            onLotTapped(lotId)
        }
    }

    // Main fullscreen container
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MahoganyInk),
    ) {
        when (phase) {
            GamePhase.GAME_OVER -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    ChinatownLandscapeTopHud(
                        gameState = gameState,
                        viewingPlayer = viewingPlayer,
                        soundEnabled = soundEnabled,
                        showChatButton = hasOnlineRoomChat,
                        unreadChatCount = uiState.roomChatState.unreadCount,
                        unreadLedgerCount = unreadLedgerCount,
                        onBackPressed = { showExitConfirm = true },
                        onSwitchPassAndPlayPlayer = onSwitchPassAndPlayPlayer,
                        onOpenClansTab = {},
                        onOpenLogs = { showLogsModal = true },
                        onShowRules = { showRules = true },
                        onOpenChat = { showRoomChat = true },
                        onToggleSound = onToggleSound,
                        onOpenMatchMenu = { showMatchMenu = true },
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clipToBounds(),
                    ) {
                        ChinatownLandscapeMapCanvas(
                            gameState = gameState,
                            viewingPlayerId = viewingPlayer.id,
                            focusedBlockId = uiState.focusedBlockId,
                            selectedKeepLots = emptySet(),
                            selectedShopToBuild = null,
                            inspectedLotId = effectiveInspectedLotId,
                            tradeDraft = TradeDraft(),
                            isTradePanelActive = false,
                            vision = vision,
                            onFocusBlock = onFocusBlock,
                            onLotTapped = { lotId ->
                                dismissedInspectedLotId = null
                                onLotTapped(lotId)
                            },
                            onDismissInspectedLot = { dismissedInspectedLotId = uiState.inspectedLotId },
                            onQuickTradeWithLot = {},
                            modifier = Modifier.fillMaxSize(),
                        )

                        androidx.compose.animation.AnimatedVisibility(
                            visible = !showVictoryOverlay,
                            enter = fadeIn(tween(220)) + slideInVertically { it / 2 },
                            exit = fadeOut(tween(180)) + slideOutVertically { it / 2 },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp),
                        ) {
                            Button(
                                onClick = {
                                    haptics.milestoneConfirm()
                                    showVictoryOverlay = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                                border = BorderStroke(1.5.dp, BurnishedGoldBright),
                                shape = RoundedCornerShape(999.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("reopen_victory_overlay_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = BurnishedGoldBright,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = strings.victoryShowOverlayButton,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryCardSurface,
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showVictoryOverlay,
                    enter = fadeIn(tween(280)),
                    exit = fadeOut(tween(220)),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    EndGameVictoryOverlay(
                        gameState = gameState,
                        matchAwards = uiState.lastMatchEarnedAwards,
                        onReplayBadges = onReplayEndGameAwards,
                        onInspectBoard = { showVictoryOverlay = false },
                        onRematch = if (gameState.modeEnum() == GameMode.PASS_AND_PLAY) onRematchPassAndPlay else null,
                        onExitToHub = onExitToHub,
                    )
                }
            }

            else -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 1. Slim Single-Row Landscape Telemetry Top HUD
                    ChinatownLandscapeTopHud(
                        gameState = gameState,
                        viewingPlayer = viewingPlayer,
                        soundEnabled = soundEnabled,
                        showChatButton = hasOnlineRoomChat,
                        unreadChatCount = uiState.roomChatState.unreadCount,
                        unreadLedgerCount = unreadLedgerCount,
                        onBackPressed = { showExitConfirm = true },
                        onSwitchPassAndPlayPlayer = onSwitchPassAndPlayPlayer,
                        onOpenClansTab = {
                            isDockExpanded = true
                            selectedDockTab = ChinatownDockTab.CLANS
                        },
                        onOpenLogs = { showLogsModal = true },
                        onShowRules = { showRules = true },
                        onOpenChat = { showRoomChat = true },
                        onToggleSound = onToggleSound,
                        onOpenMatchMenu = { showMatchMenu = true },
                    )

                    // 2. Full-Height Landscape Map + Collapsible Right Command Dock
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        val adaptiveDockWidth = when {
                            maxWidth >= 780.dp -> 304.dp
                            maxWidth >= 620.dp -> 264.dp
                            else -> 224.dp
                        }

                        Row(modifier = Modifier.fillMaxSize()) {
                            // LEFT: Full-bleed Illustrated 1965 Chinatown Map + Map-Scoped Overlays
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clipToBounds(),
                            ) {
                                ChinatownLandscapeMapCanvas(
                                    gameState = gameState,
                                    viewingPlayerId = viewingPlayer.id,
                                    focusedBlockId = uiState.focusedBlockId,
                                    selectedKeepLots = uiState.selectedKeepLots,
                                    selectedShopToBuild = uiState.selectedShopToBuild,
                                    inspectedLotId = effectiveInspectedLotId,
                                    tradeDraft = uiState.tradeDraft,
                                    isTradePanelActive = isLiveMapTradePicking,
                                    vision = vision,
                                    onFocusBlock = onFocusBlock,
                                    onLotTapped = handleMapLotTapped,
                                    onDismissInspectedLot = {
                                        dismissedInspectedLotId = uiState.inspectedLotId
                                    },
                                    onQuickTradeWithLot = handleQuickTradeLot,
                                    modifier = Modifier.fillMaxSize(),
                                )

                                // Compact Top-Left Map-Only Toast Notification (never covers HUD, dock, or menus!)
                                val anyModalOrMenuOpen = showMatchMenu || showLogsModal || showRules || showRoomChat ||
                                    showTradeDeskModal || showExitConfirm ||
                                    phase == GamePhase.INCOME || uiState.privacyCurtainForPlayerId != null
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = !uiState.bannerMessage.isNullOrBlank() && !anyModalOrMenuOpen,
                                    enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
                                    exit = fadeOut(tween(160)) + slideOutVertically { -it / 2 },
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(start = 10.dp, top = 8.dp, end = 12.dp)
                                        .widthIn(max = 280.dp),
                                ) {
                                    Surface(
                                        onClick = {
                                            haptics.cardTap()
                                            onClearBanner()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MahoganyInk.copy(alpha = 0.94f),
                                        border = BorderStroke(1.2.dp, BurnishedGoldBright),
                                        shadowElevation = 8.dp,
                                        modifier = Modifier.testTag("chinatown_banner_bar"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.NotificationsActive,
                                                contentDescription = null,
                                                tint = BurnishedGoldBright,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Text(
                                                text = uiState.bannerMessage.orEmpty(),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = IvoryCardSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = strings.closeLabel,
                                                tint = BurnishedGoldBright.copy(alpha = 0.8f),
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }

                                // Nearby Local Wi-Fi/BT Guest Disconnected Reconnect Banner
                                val showNearbyGuestReconnect = gameState.modeEnum() == GameMode.NEARBY_LOCAL &&
                                    nearbyState.role == NearbyRole.GUEST &&
                                    nearbyState.hostEndpointId == null
                                if (showNearbyGuestReconnect) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MahoganyInk.copy(alpha = 0.95f),
                                        border = BorderStroke(1.5.dp, BurnishedGoldBright),
                                        shadowElevation = 8.dp,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .widthIn(max = 420.dp)
                                            .testTag("chinatown_nearby_reconnect_banner"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.WifiOff,
                                                contentDescription = strings.nearbyLostConnectionTitle,
                                                tint = BurnishedGoldBright,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = strings.nearbyLostConnectionTitle,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = IvoryCardSurface,
                                                )
                                                Text(
                                                    text = if (nearbyState.reconnecting) strings.searchingHostHint else strings.tapRejoinSeatHint,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = BurnishedGoldBright,
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    haptics.cardTap()
                                                    onReconnectNearby()
                                                },
                                                enabled = !nearbyState.reconnecting,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = ImperialJade,
                                                    contentColor = IvoryCardSurface,
                                                ),
                                                modifier = Modifier.testTag("chinatown_nearby_reconnect_btn"),
                                            ) {
                                                if (nearbyState.reconnecting) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(15.dp),
                                                        strokeWidth = 2.dp,
                                                        color = IvoryCardSurface,
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Default.Refresh,
                                                        contentDescription = strings.nearbyReconnectBtn,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                    Text(
                                                        text = " ${strings.nearbyReconnectBtn}",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Online Bot-Replaced Seat Reclaim Banner
                                val isOnlineBotReplaced = gameState.modeEnum() == GameMode.ONLINE &&
                                    viewingPlayer.isBot &&
                                    viewingPlayer.replacedByBotFromHuman
                                if (isOnlineBotReplaced) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MahoganyInk.copy(alpha = 0.95f),
                                        border = BorderStroke(1.5.dp, BurnishedGoldBright),
                                        shadowElevation = 8.dp,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .widthIn(max = 420.dp)
                                            .testTag("chinatown_reclaim_seat_banner"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SmartToy,
                                                contentDescription = strings.smartBotControlLabel,
                                                tint = BurnishedGoldBright,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = strings.botPilotingFamilyBody,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = IvoryCardSurface,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Button(
                                                onClick = {
                                                    haptics.cardTap()
                                                    onReclaimOnlineSeat()
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = BurnishedGold,
                                                    contentColor = MahoganyInk,
                                                ),
                                                modifier = Modifier.testTag("chinatown_reclaim_seat_btn"),
                                            ) {
                                                Text(
                                                    text = strings.reclaimSeatLabel,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                )
                                            }
                                        }
                                    }
                                }

                                // Outer-Edge Seam Collapse/Expand Handle (takes 0dp interior space inside dock!)
                                if (isDockExpanded) {
                                    ChinatownExpandedDockEdgeHandle(
                                        onCollapse = {
                                            haptics.cardTap()
                                            isDockExpanded = false
                                        },
                                        modifier = Modifier.align(Alignment.CenterEnd),
                                    )
                                } else {
                                    ChinatownCollapsedDockPullTab(
                                        activeClanColor = clanColor(viewingPlayer.colorIndex),
                                        badgeCount = collapsedBadgeCount,
                                        hasUrgentOffer = incomingOfferCount > 0,
                                        onExpand = {
                                            haptics.cardTap()
                                            isDockExpanded = true
                                        },
                                        modifier = Modifier.align(Alignment.CenterEnd),
                                    )
                                }
                            }

                            // RIGHT: Collapsible Unified Single-Scroll Command Dock
                            AnimatedVisibility(
                                visible = isDockExpanded,
                                enter = slideInHorizontally(
                                    animationSpec = tween(220),
                                    initialOffsetX = { it },
                                ) + fadeIn(tween(180)),
                                exit = slideOutHorizontally(
                                    animationSpec = tween(180),
                                    targetOffsetX = { it },
                                ) + fadeOut(tween(140)),
                            ) {
                                ChinatownLandscapeCommandDock(
                                    gameState = gameState,
                                    viewingPlayer = viewingPlayer,
                                    uiState = uiState,
                                    vision = vision,
                                    selectedTab = selectedDockTab,
                                    playBadgeCount = playBadgeCount,
                                    incomingOfferCount = incomingOfferCount,
                                    canReplaceWithBot = canReplaceWithBot,
                                    friendUids = friendUids,
                                    pendingFriendUids = pendingFriendUids,
                                    blockedUids = blockedUids,
                                    onSelectTab = { selectedDockTab = it },
                                    onToggleKeepLot = onToggleKeepLot,
                                    onConfirmKeepLots = onConfirmKeepLots,
                                    onDrawShops = onDrawShops,
                                    onSelectShopToBuild = onSelectShopToBuild,
                                    onFocusLotOnMap = { lotId ->
                                        dismissedInspectedLotId = null
                                        ChinatownBoardLayout.lotById[lotId]?.let { spec ->
                                            onFocusBlock(spec.blockId)
                                        }
                                        onLotTapped(lotId)
                                    },
                                    onUpdateTradeDraft = onUpdateTradeDraft,
                                    onSendTradeOffer = onSendTradeOffer,
                                    onRespondTradeOffer = onRespondTradeOffer,
                                    onCounterTradeOffer = { offer ->
                                        onCounterTradeOffer(offer)
                                        selectedDockTab = ChinatownDockTab.TRADE
                                        isDockExpanded = true
                                    },
                                    onOpenTradeDeskModal = { showTradeDeskModal = true },
                                    onToggleDoneTrading = onToggleDoneTrading,
                                    onToggleDoneBuilding = onToggleDoneBuilding,
                                    onUndoLastBuild = onUndoLastBuild,
                                    onUndoAllBuilds = onUndoAllBuilds,
                                    onAdvanceIncome = onAdvanceIncome,
                                    onSwitchPassAndPlayPlayer = onSwitchPassAndPlayPlayer,
                                    onReplacePlayerWithBot = onReplacePlayerWithBot,
                                    onSendFriendRequest = onSendFriendRequest,
                                    onViewPlayerProfile = onViewPlayerProfile,
                                    modifier = Modifier.width(adaptiveDockWidth),
                                )
                            }
                        }
                    }
                }

                // Year-End Income Ledger Modal Overlay (landscape-constrained)
                if (phase == GamePhase.INCOME) {
                    YearEndIncomeOverlay(
                        gameState = gameState,
                        onAdvance = {
                            haptics.milestoneConfirm()
                            onAdvanceIncome()
                        },
                    )
                }

                // Pass-and-Play Privacy Hand-Off Curtain
                uiState.privacyCurtainForPlayerId?.let { nextPlayerId ->
                    val nextPlayer = gameState.playerById(nextPlayerId)
                    if (nextPlayer != null && !nextPlayer.isBot && phase != GamePhase.INCOME) {
                        PrivacyCurtainOverlay(
                            player = nextPlayer,
                            phase = phase,
                            year = gameState.year,
                            onReveal = {
                                haptics.milestoneConfirm()
                                onRevealPrivacyCurtain()
                            },
                        )
                    }
                }
            }
        }
    }

    if (showTradeDeskModal && phase == GamePhase.TRADE && uiState.privacyCurtainForPlayerId == null) {
        ParchmentTradeDeskModal(
            gameState = gameState,
            viewingPlayer = viewingPlayer,
            tradeDraft = uiState.tradeDraft,
            onUpdateDraft = onUpdateTradeDraft,
            onSendOffer = onSendTradeOffer,
            onRespondOffer = onRespondTradeOffer,
            onCounterOffer = onCounterTradeOffer,
            onToggleDoneTrading = onToggleDoneTrading,
            onSwitchPassAndPlayPlayer = onSwitchPassAndPlayPlayer,
            onDismiss = { showTradeDeskModal = false },
        )
    }

    if (showMatchMenu) {
        val chinatownTitle = remember(strings.isPersian) {
            GameCatalog.gameById(GameCatalog.CHINATOWN_ID)?.title(strings.isPersian) ?: "Chinatown 1965"
        }
        val modeLabel = when (gameState.modeEnum()) {
            GameMode.PASS_AND_PLAY -> strings.modeLabelPassAndPlay
            GameMode.NEARBY_LOCAL -> strings.modeLabelNearbyLocal
            GameMode.ONLINE -> strings.modeLabelOnline
        }
        val chinatownTools = buildList {
            if (phase == GamePhase.TRADE) {
                add(
                    GuildMenuActionItem(
                        id = "chinatown_trade_desk",
                        title = if (strings.isPersian) "میز مذاکره و معامله" else "Open Full Trade Desk",
                        subtitle = if (strings.isPersian) "میز بزرگ کشیدن و رها کردن برای مبادله" else "Full drag-and-drop parchment trade table",
                        icon = Icons.Default.SwapHoriz,
                        accent = BurnishedGold,
                        onClick = { showTradeDeskModal = true },
                    ),
                )
            }
        }
        GuildInGameMenuSheet(
            gameTitle = chinatownTitle,
            statusLabel = "${strings.yearBadge(gameState.year)} · ${strings.phaseTitle(phase)}",
            modeLabel = modeLabel,
            soundEnabled = soundEnabled,
            onToggleSound = onToggleSound,
            onOpenRules = { showRules = true },
            onLeaveTable = { showExitConfirm = true },
            onDismiss = { showMatchMenu = false },
            showRoomChat = hasOnlineRoomChat,
            unreadChatCount = uiState.roomChatState.unreadCount,
            onOpenRoomChat = { showRoomChat = true },
            gameActions = chinatownTools,
        )
    }

    if (showLogsModal) {
        ChinatownLedgerModal(
            gameState = gameState,
            onDismiss = { showLogsModal = false },
        )
    }

    if (showRules) {
        RulesReferenceBottomSheet(onDismiss = { showRules = false })
    }

    if (showRoomChat && hasOnlineRoomChat) {
        val roomCode = uiState.activeOnlineRoomCode
        RoomChatModalSheet(
            roomCode = roomCode,
            currentUid = viewingPlayer.id,
            chatState = uiState.roomChatState,
            onSendMessage = onSendRoomChat,
            onClearError = onClearRoomChatError,
            onDismiss = { showRoomChat = false },
        )
    }

    if (phase == GamePhase.GAME_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
        EndGameAchievementPopupDialog(
            awards = uiState.pendingEndGameAwards,
            onDismiss = onDismissEndGameAwards,
        )
    }

    if (showExitConfirm) {
        val isOnlineHost = gameState.modeEnum() == GameMode.ONLINE &&
            uiState.activeOnlineRoom?.hostUid == viewingPlayer.id &&
            phase != GamePhase.GAME_OVER
        val isNearbyHost = gameState.modeEnum() == GameMode.NEARBY_LOCAL &&
            nearbyState.role == NearbyRole.HOST &&
            phase != GamePhase.GAME_OVER

        when {
            isOnlineHost -> HostLeaveOrTerminateDialog(
                isPersian = strings.isPersian,
                isOnline = true,
                isLobby = false,
                onTerminateGame = {
                    showExitConfirm = false
                    onTerminateMatchAsHost()
                },
                onLeaveKeepOpen = {
                    showExitConfirm = false
                    onExitToHub()
                },
                onStay = { showExitConfirm = false },
            )
            isNearbyHost -> HostLeaveOrTerminateDialog(
                isPersian = strings.isPersian,
                isOnline = false,
                isLobby = false,
                onTerminateGame = {
                    showExitConfirm = false
                    onExitToHub()
                },
                onLeaveKeepOpen = null,
                onStay = { showExitConfirm = false },
            )
            else -> {
                val isLocalResumable = gameState.modeEnum() == GameMode.PASS_AND_PLAY
                LeaveTableConfirmDialog(
                    title = strings.leaveTableTitle,
                    body = if (isLocalResumable) {
                        strings.leaveTableLocalResumableBody
                    } else {
                        strings.leaveTableBody
                    },
                    leaveLabel = strings.leaveButton,
                    stayLabel = strings.stayButton,
                    onLeave = {
                        showExitConfirm = false
                        onExitToHub()
                    },
                    onStay = { showExitConfirm = false },
                    restartLabel = if (isLocalResumable) strings.restartMatchLabel else null,
                    onRestart = if (isLocalResumable) {
                        {
                            showExitConfirm = false
                            onRestartLocalMatch()
                        }
                    } else null,
                )
            }
        }
    }
}

@Composable
private fun PrivacyCurtainOverlay(
    player: PlayerState,
    phase: GamePhase,
    year: Int,
    onReveal: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val cardBg = if (isDark) ChinatownPalette.Mahogany_FF231815 else IvoryCardSurface
    val accent = if (isDark) BurnishedGoldBright else LacquerRed
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MahoganyInk.copy(alpha = 0.96f))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = cardBg,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            border = BorderStroke(2.dp, BurnishedGold),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PixelAvatarMedallion(
                    avatarId = player.avatarId,
                    ringColor = clanColor(player.colorIndex),
                    size = 62.dp,
                    isActive = true,
                )
                Text(
                    text = "${strings.yearBadge(year)} · ${strings.phaseTitle(phase)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
                Text(
                    text = "${strings.handDeviceTo} ${player.name}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = strings.keepHiddenHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onReveal,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LacquerRed,
                        contentColor = IvoryCardSurface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reveal_privacy_curtain_button"),
                ) {
                    Text(String.format(strings.revealHandButton, player.name), color = IvoryCardSurface)
                }
            }
        }
    }
}

@Composable
private fun YearEndIncomeOverlay(
    gameState: GameState,
    onAdvance: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val cardBg = if (isDark) ChinatownPalette.Mahogany_FF211714 else IvoryCardSurface
    val rowBg = if (isDark) ChinatownPalette.Mahogany_FF2D201B else ParchmentSurface
    val rowBorder = if (isDark) BurnishedGold.copy(alpha = 0.28f) else HairlineSepia
    val accent = if (isDark) BurnishedGoldBright else LacquerRed
    val jadeAccent = if (isDark) ChinatownPalette.Emerald_FF7BE0B8 else ImperialJade
    val goldAccent = if (isDark) BurnishedGoldBright else BurnishedGold

    val chains = remember(gameState.boardLots) {
        ChinatownEngine.computeAllBusinessChains(gameState.boardLots)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MahoganyInk.copy(alpha = 0.85f))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = cardBg,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            border = BorderStroke(2.dp, BurnishedGold),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = goldAccent, modifier = Modifier.size(26.dp))
                    Column {
                        Text(
                            text = String.format(strings.yearIncomeLedgerTitle, strings.digits(gameState.year)),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                        )
                        Text(
                            text = strings.allBusinessesPaidOut,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(color = rowBorder)

                gameState.players.forEach { player ->
                    val playerChains = chains.filter { it.ownerId == player.id }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = rowBg,
                        border = BorderStroke(1.dp, rowBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PixelAvatarMedallion(
                                        avatarId = player.avatarId,
                                        ringColor = clanColor(player.colorIndex),
                                        size = 28.dp,
                                        isBot = player.isBot,
                                    )
                                    Text(
                                        text = player.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (player.isBot) BotChipTag()
                                }
                                Text(
                                    text = "+${strings.formatUsd(player.lastRoundIncome)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = jadeAccent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (playerChains.isEmpty()) {
                                Text(
                                    text = strings.noOperatingBusinesses,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                playerChains.forEach { chain ->
                                    val biz = BusinessType.fromNameSafe(chain.businessType)
                                    val statusLabel = if (chain.complete) strings.completeStar
                                    else "${strings.digits(chain.lotIds.size)}/${strings.digits(biz?.maxSize ?: 0)}"
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (biz != null) {
                                            BusinessEmblemIcon(biz, Color(biz.colorHex), size = 14.dp)
                                        }
                                        Text(
                                            text = "${biz?.let { strings.businessName(it) } ?: chain.businessType} ($statusLabel): ${strings.formatUsd(chain.payout)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${strings.newFortuneLabel}: ${strings.formatUsd(player.cash)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = goldAccent,
                            )
                        }
                    }
                }

                Button(
                    onClick = onAdvance,
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("advance_after_income_button"),
                ) {
                    Text(
                        if (gameState.year >= ChinatownEngine.TOTAL_YEARS) strings.viewFinalStandings
                        else String.format(strings.advanceToYear, strings.digits(gameState.year + 1))
                    )
                }
            }
        }
    }
}

@Composable
private fun ChinatownLedgerModal(
    gameState: GameState,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ChinatownPalette.Mahogany_FF211714,
            border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.85f)),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth(0.74f)
                .widthIn(min = 320.dp, max = 560.dp)
                .heightIn(max = 360.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("chinatown_ledger_modal"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MahoganyInk)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (strings.isPersian) "گزارش بازی محله چینی‌ها" else "Chinatown Ledger Log",
                        style = TextStyle(
                            fontSize = 14.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        color = BurnishedGoldBright,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LacquerRed.copy(alpha = 0.45f),
                        border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.5f)),
                        modifier = Modifier.height(20.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 7.dp),
                        ) {
                            Text(
                                text = strings.digits(gameState.ledger.size),
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = IvoryCardSurface,
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = ChinatownPalette.Mahogany_FF2A1D19,
                        border = BorderStroke(0.9.dp, BurnishedGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("chinatown_ledger_modal_close_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.closeLabel,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
                HorizontalDivider(color = BurnishedGold.copy(alpha = 0.45f), thickness = 1.dp)

                // Chronological Entries (newest first)
                if (gameState.ledger.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.noLedgerEntries,
                            fontSize = 12.sp,
                            color = IvoryCardSurface.copy(alpha = 0.72f),
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        items(gameState.ledger.asReversed(), key = { "modal_ledger_${it.id}" }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ChinatownPalette.Mahogany_FF261A17,
                                border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = LacquerRed.copy(alpha = 0.38f),
                                        border = BorderStroke(0.6.dp, BurnishedGold.copy(alpha = 0.4f)),
                                    ) {
                                        Text(
                                            text = if (strings.isPersian) "س${strings.digits(entry.year)}" else "Y${entry.year}",
                                            style = TextStyle(
                                                fontSize = 9.5.sp,
                                                lineHeight = 11.sp,
                                                fontWeight = FontWeight.Black,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                            color = BurnishedGoldBright,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                    Text(
                                        text = entry.summary,
                                        fontSize = 11.5.sp,
                                        color = IvoryCardSurface.copy(alpha = 0.94f),
                                        lineHeight = 15.sp,
                                        modifier = Modifier.weight(1f),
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
