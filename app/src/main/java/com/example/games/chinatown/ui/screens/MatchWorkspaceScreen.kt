package com.example.games.chinatown.ui.screens

import com.example.core.theme.ChinatownPalette
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.achievements.EndGameAchievementPopupDialog
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import com.example.core.achievements.UnlockedBadgeAward
import com.example.core.audio.BoardSfx
import com.example.core.audio.LocalSoundManager
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.registry.GameCatalog
import com.example.core.storage.SavedLocalMatchSummary
import com.example.core.profile.BotChipTag
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.theme.ParchmentSurface
import com.example.core.theme.RicePaperBackground
import com.example.core.theme.clanColor
import com.example.core.ui.GameImmersiveFullscreenEffect
import com.example.core.ui.GuildInGameMenuSheet
import com.example.core.ui.GuildMenuActionItem
import com.example.core.ui.GuildTopHudMenuButton
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.core.ui.LeaveTableConfirmDialog
import com.example.core.ui.MatchRecoveryOverlay
import com.example.games.chinatown.engine.ChinatownBoardLayout
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerState
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeStatus
import com.example.games.chinatown.ui.components.BusinessEmblemIcon
import com.example.games.chinatown.ui.components.ChinatownBoardCanvas
import com.example.games.chinatown.ui.components.ConsoleDetent
import com.example.games.chinatown.ui.components.EndGameVictoryOverlay
import com.example.games.chinatown.ui.components.MatchConsolePane
import com.example.games.chinatown.ui.components.ParchmentTradeDeskModal
import com.example.games.chinatown.ui.components.PlayerTurnDashboard
import com.example.games.chinatown.ui.components.RulesReferenceBottomSheet
import com.example.games.chinatown.viewmodel.SessionUiState
import com.example.games.chinatown.viewmodel.TradeDraft
import com.example.hub.RoomChatModalSheet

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
    GameImmersiveFullscreenEffect()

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

    var selectedConsoleTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Hand, 1 = Trade, 2 = Log, 3 = Clans
    var consoleDetent by rememberSaveable { mutableStateOf(ConsoleDetent.SPLIT) }
    var lastSeenLedgerSize by remember(gameState.sessionId) { mutableIntStateOf(gameState.ledger.size) }
    var showTradeDeskModal by remember { mutableStateOf(false) }
    var showMatchMenu by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    var showRoomChat by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showVictoryOverlay by rememberSaveable(gameState.sessionId) { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(showRoomChat) {
        if (hasOnlineRoomChat) onSetRoomChatOpen(showRoomChat)
    }
    DisposableEffect(Unit) {
        onDispose {
            if (hasOnlineRoomChat) onSetRoomChatOpen(false)
        }
    }

    // Auto-switch to Trade Desk tab when entering Phase 3, close modal when leaving Trade,
    // and trigger celebratory pentatonic fanfare on Year-End Income or Final Standings.
    LaunchedEffect(phase) {
        selectedConsoleTab = when (phase) {
            GamePhase.TRADE -> 1
            else -> 0
        }
        if (phase != GamePhase.TRADE) {
            showTradeDeskModal = false
        }
        if (phase == GamePhase.GAME_OVER) {
            showVictoryOverlay = true
            consoleDetent = ConsoleDetent.SPLIT
        }
        if (phase == GamePhase.INCOME || phase == GamePhase.GAME_OVER) {
            soundManager?.play(BoardSfx.MILESTONE_FANFARE)
        }
    }

    LaunchedEffect(selectedConsoleTab, gameState.ledger.size) {
        if (selectedConsoleTab == 2) {
            lastSeenLedgerSize = gameState.ledger.size
        }
    }

    LaunchedEffect(uiState.bannerMessage) {
        val msg = uiState.bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearBanner()
    }

    BackHandler {
        when {
            phase == GamePhase.GAME_OVER && !showVictoryOverlay -> {
                haptics.cardTap()
                showVictoryOverlay = true
            }
            consoleDetent == ConsoleDetent.EXPANDED -> {
                haptics.cardTap()
                consoleDetent = ConsoleDetent.SPLIT
            }
            uiState.focusedBlockId != null -> {
                haptics.blockZoomOut()
                onFocusBlock(null)
            }
            else -> showExitConfirm = true
        }
    }

    // Live badge counts for the bottom console Tab Selector
    val incomingOfferCount = gameState.tradeOffers.count {
        it.status == TradeStatus.PENDING.name && it.toPlayerId == viewingPlayer.id
    }
    val totalPendingOfferCount = gameState.tradeOffers.count {
        it.status == TradeStatus.PENDING.name &&
            (it.toPlayerId == viewingPlayer.id || it.fromPlayerId == viewingPlayer.id)
    }
    val quota = ChinatownEngine.quotaFor(gameState.players.size, gameState.year)
    val handBadgeCount = when (phase) {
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
    val unreadLedgerCount = if (selectedConsoleTab == 2) 0 else {
        (gameState.ledger.size - lastSeenLedgerSize).coerceAtLeast(0)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.displayCutout,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (phase) {
                GamePhase.GAME_OVER -> {
                    // Render the finished Year 6 Chinatown board underneath the celebratory overlay
                    // so players see their empire glowing behind the fireworks and can inspect it anytime.
                    Column(modifier = Modifier.fillMaxSize()) {
                        MatchTopHud(
                            gameState = gameState,
                            viewingPlayer = viewingPlayer,
                            soundEnabled = soundEnabled,
                            canReplaceWithBot = false,
                            showChatButton = hasOnlineRoomChat,
                            unreadChatCount = uiState.roomChatState.unreadCount,
                            onToggleSound = onToggleSound,
                            onOpenChat = {
                                haptics.cardTap()
                                showRoomChat = true
                            },
                            onSwitchPassAndPlayPlayer = onSwitchPassAndPlayPlayer,
                            onReplacePlayerWithBot = onReplacePlayerWithBot,
                            friendUids = friendUids,
                            pendingFriendUids = pendingFriendUids,
                            blockedUids = blockedUids,
                            onSendFriendRequest = onSendFriendRequest,
                            onViewPlayerProfile = onViewPlayerProfile,
                            onShowRules = {
                                haptics.cardTap()
                                showRules = true
                            },
                            onRequestExit = {
                                haptics.cardTap()
                                showExitConfirm = true
                            },
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(10.dp),
                        ) {
                            ChinatownBoardCanvas(
                                gameState = gameState,
                                viewingPlayerId = viewingPlayer.id,
                                focusedBlockId = uiState.focusedBlockId,
                                selectedKeepLots = emptySet(),
                                selectedShopToBuild = null,
                                inspectedLotId = uiState.inspectedLotId,
                                onFocusBlock = onFocusBlock,
                                onLotTapped = onLotTapped,
                                modifier = Modifier.fillMaxSize(),
                            )

                            // Floating pill to re-open the Victory Overlay while inspecting the final board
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
                                        .height(50.dp)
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

                    // Animated End-of-Game Victory Overlay with Fireworks & Confetti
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
                        // Top Vintage Lacquer HUD & Player Turn Dashboard (no locale switcher here!)
                        MatchTopHud(
                            gameState = gameState,
                            viewingPlayer = viewingPlayer,
                            soundEnabled = soundEnabled,
                            canReplaceWithBot = canReplaceWithBot,
                            showChatButton = hasOnlineRoomChat,
                            unreadChatCount = uiState.roomChatState.unreadCount,
                            onToggleSound = onToggleSound,
                            onOpenChat = {
                                haptics.cardTap()
                                showRoomChat = true
                            },
                            onSwitchPassAndPlayPlayer = onSwitchPassAndPlayPlayer,
                            onReplacePlayerWithBot = onReplacePlayerWithBot,
                            friendUids = friendUids,
                            pendingFriendUids = pendingFriendUids,
                            blockedUids = blockedUids,
                            onSendFriendRequest = onSendFriendRequest,
                            onViewPlayerProfile = onViewPlayerProfile,
                            onShowRules = {
                                haptics.cardTap()
                                showRules = true
                            },
                            onOpenMatchMenu = {
                                haptics.cardTap()
                                showMatchMenu = true
                            },
                            onRequestExit = {
                                haptics.cardTap()
                                showExitConfirm = true
                            },
                        )

                        // Adaptive Workspace with smooth slide-in, expansion, and fade animations
                        // when toggling between Default Split and Full-Screen Console modes.
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            val isWide = maxWidth >= 720.dp
                            val isConsoleFullScreen = consoleDetent == ConsoleDetent.EXPANDED
                            val outerPadH = if (isWide) 10.dp else 8.dp
                            val outerPadV = if (isWide) 10.dp else 6.dp
                            val splitGap = if (isWide) 12.dp else 6.dp
                            val innerWidth = (maxWidth - outerPadH * 2).coerceAtLeast(0.dp)
                            val innerHeight = (maxHeight - outerPadV * 2).coerceAtLeast(0.dp)

                            val peekConsoleHeight = 112.dp.coerceAtMost(innerHeight)
                            val splitConsoleHeight = ((innerHeight - splitGap) * 0.56f)
                                .coerceIn(
                                    minimumValue = 272.dp.coerceAtMost(innerHeight * 0.66f),
                                    maximumValue = (innerHeight * 0.64f).coerceAtLeast(0.dp),
                                )
                            val splitBoardWidth = ((innerWidth - splitGap) * 0.58f).coerceAtLeast(0.dp)
                            val splitConsoleWidth = ((innerWidth - splitGap) * 0.42f).coerceAtLeast(0.dp)

                            val targetConsoleHeight = when (consoleDetent) {
                                ConsoleDetent.PEEK -> peekConsoleHeight
                                ConsoleDetent.SPLIT -> splitConsoleHeight
                                ConsoleDetent.EXPANDED -> innerHeight
                            }
                            val targetBoardHeight = when (consoleDetent) {
                                ConsoleDetent.PEEK -> (innerHeight - peekConsoleHeight - splitGap).coerceAtLeast(0.dp)
                                ConsoleDetent.SPLIT -> (innerHeight - splitConsoleHeight - splitGap).coerceAtLeast(0.dp)
                                ConsoleDetent.EXPANDED -> (innerHeight - splitConsoleHeight - splitGap).coerceAtLeast(0.dp)
                            }

                            val consoleSpringSpec = spring<Dp>(
                                dampingRatio = 0.88f,
                                stiffness = Spring.StiffnessMediumLow,
                            )
                            val animatedConsoleHeight by animateDpAsState(
                                targetValue = targetConsoleHeight,
                                animationSpec = consoleSpringSpec,
                                label = "consoleHeight",
                            )
                            val animatedBoardHeight by animateDpAsState(
                                targetValue = targetBoardHeight,
                                animationSpec = consoleSpringSpec,
                                label = "boardHeight",
                            )
                            val animatedConsoleWidth by animateDpAsState(
                                targetValue = if (isConsoleFullScreen) innerWidth else splitConsoleWidth,
                                animationSpec = consoleSpringSpec,
                                label = "consoleWidth",
                            )
                            val boardAlpha by animateFloatAsState(
                                targetValue = if (isConsoleFullScreen) 0f else 1f,
                                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                label = "boardAlpha",
                            )
                            val boardScale by animateFloatAsState(
                                targetValue = if (isConsoleFullScreen) 0.96f else 1f,
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                label = "boardScale",
                            )
                            val boardSlideOffset by animateDpAsState(
                                targetValue = if (isConsoleFullScreen) (-14).dp else 0.dp,
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                label = "boardSlideOffset",
                            )
                            val fullScreenScrimAlpha by animateFloatAsState(
                                targetValue = if (isConsoleFullScreen) 1f else 0f,
                                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                                label = "fullScreenScrimAlpha",
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = outerPadH, vertical = outerPadV)
                            ) {
                                // Board layer smoothly resizes between Map Focus (Peek) and Balanced Split
                                Box(
                                    modifier = (if (isWide) {
                                        Modifier
                                            .align(Alignment.CenterStart)
                                            .width(splitBoardWidth)
                                            .fillMaxHeight()
                                    } else {
                                        Modifier
                                            .align(Alignment.TopCenter)
                                            .fillMaxWidth()
                                            .height(animatedBoardHeight)
                                    }).graphicsLayer {
                                        alpha = boardAlpha
                                        scaleX = boardScale
                                        scaleY = boardScale
                                        if (isWide) {
                                            translationX = boardSlideOffset.toPx()
                                        } else {
                                            translationY = boardSlideOffset.toPx()
                                        }
                                    }
                                ) {
                                    ChinatownBoardCanvas(
                                        gameState = gameState,
                                        viewingPlayerId = viewingPlayer.id,
                                        focusedBlockId = uiState.focusedBlockId,
                                        selectedKeepLots = uiState.selectedKeepLots,
                                        selectedShopToBuild = uiState.selectedShopToBuild,
                                        inspectedLotId = uiState.inspectedLotId,
                                        onFocusBlock = onFocusBlock,
                                        onLotTapped = onLotTapped,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }

                                // Subtle scrim behind Full-Screen console
                                if (fullScreenScrimAlpha > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(MaterialTheme.colorScheme.background.copy(alpha = fullScreenScrimAlpha * 0.94f))
                                    )
                                }

                                // Draggable 3-Detent Tabletop Tools & Inventory Console
                                MatchConsolePane(
                                    gameState = gameState,
                                    viewingPlayer = viewingPlayer,
                                    uiState = uiState,
                                    selectedTab = selectedConsoleTab,
                                    consoleDetent = consoleDetent,
                                    isWide = isWide,
                                    handBadgeCount = handBadgeCount,
                                    incomingOfferCount = incomingOfferCount,
                                    totalPendingOfferCount = totalPendingOfferCount,
                                    unreadLedgerCount = unreadLedgerCount,
                                    onChangeDetent = { nextDetent -> consoleDetent = nextDetent },
                                    onSelectTab = { selectedConsoleTab = it },
                                    onToggleKeepLot = onToggleKeepLot,
                                    onConfirmKeepLots = onConfirmKeepLots,
                                    onDrawShops = onDrawShops,
                                    onSelectShopToBuild = onSelectShopToBuild,
                                    onFocusLotBlock = { lotId ->
                                        ChinatownBoardLayout.lotById[lotId]?.let { spec ->
                                            onFocusBlock(spec.blockId)
                                        }
                                    },
                                    onUpdateTradeDraft = onUpdateTradeDraft,
                                    onSendTradeOffer = onSendTradeOffer,
                                    onRespondTradeOffer = onRespondTradeOffer,
                                    onCounterTradeOffer = { offer ->
                                        onCounterTradeOffer(offer)
                                        selectedConsoleTab = 1
                                        if (!isConsoleFullScreen) {
                                            showTradeDeskModal = true
                                        }
                                    },
                                    onOpenTradeDeskModal = { showTradeDeskModal = true },
                                    onToggleDoneTrading = onToggleDoneTrading,
                                    onToggleDoneBuilding = onToggleDoneBuilding,
                                    onUndoLastBuild = onUndoLastBuild,
                                    onUndoAllBuilds = onUndoAllBuilds,
                                    onSwitchPassAndPlayPlayer = onSwitchPassAndPlayPlayer,
                                    modifier = if (isWide) {
                                        Modifier
                                            .align(Alignment.CenterEnd)
                                            .width(animatedConsoleWidth)
                                            .fillMaxHeight()
                                    } else {
                                        Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(animatedConsoleHeight)
                                    },
                                )
                            }
                        }
                    }

                    // Nearby Local Wi-Fi/BT Guest Disconnected Reconnect Banner (reclaims exact seat)
                    val showNearbyGuestReconnect = gameState.modeEnum() == GameMode.NEARBY_LOCAL &&
                        nearbyState.role == NearbyRole.GUEST &&
                        nearbyState.hostEndpointId == null &&
                        phase != GamePhase.GAME_OVER
                    if (showNearbyGuestReconnect) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MahoganyInk.copy(alpha = 0.95f),
                            border = BorderStroke(1.5.dp, BurnishedGoldBright),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 12.dp, vertical = 62.dp)
                                .widthIn(max = 460.dp)
                                .testTag("chinatown_nearby_reconnect_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WifiOff,
                                    contentDescription = strings.nearbyLostConnectionTitle,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(20.dp),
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
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = IvoryCardSurface,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = strings.nearbyReconnectBtn,
                                            modifier = Modifier.size(16.dp),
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

                    val isOnlineBotReplaced = gameState.modeEnum() == GameMode.ONLINE &&
                        viewingPlayer.isBot &&
                        viewingPlayer.replacedByBotFromHuman &&
                        phase != GamePhase.GAME_OVER
                    if (isOnlineBotReplaced) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MahoganyInk.copy(alpha = 0.95f),
                            border = BorderStroke(1.5.dp, BurnishedGoldBright),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 12.dp, vertical = 62.dp)
                                .widthIn(max = 460.dp)
                                .testTag("chinatown_reclaim_seat_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SmartToy,
                                    contentDescription = strings.smartBotControlLabel,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(20.dp),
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

                    // Year-End Income Ledger Modal Overlay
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
                        title = if (strings.isPersian) "میز مذاکره و معامله" else "Open Trade Desk",
                        subtitle = if (strings.isPersian) "ساخت یا بررسی پیشنهادهای مبادله" else "Create or review active trade offers",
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

    if (showRules) {
        RulesReferenceBottomSheet(onDismiss = { showRules = false })
    }

    if (showRoomChat && hasOnlineRoomChat) {
        val roomCode = uiState.activeOnlineRoomCode ?: ""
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
private fun MatchTopHud(
    gameState: GameState,
    viewingPlayer: PlayerState,
    soundEnabled: Boolean,
    canReplaceWithBot: Boolean,
    showChatButton: Boolean,
    unreadChatCount: Int,
    onToggleSound: () -> Unit,
    onOpenChat: () -> Unit,
    onSwitchPassAndPlayPlayer: (String) -> Unit,
    onReplacePlayerWithBot: (String) -> Unit,
    friendUids: Set<String> = emptySet(),
    pendingFriendUids: Set<String> = emptySet(),
    blockedUids: Set<String> = emptySet(),
    onSendFriendRequest: (uid: String, name: String, avatarId: Int) -> Unit = { _, _, _ -> },
    onViewPlayerProfile: (String) -> Unit = {},
    onShowRules: () -> Unit,
    onOpenMatchMenu: () -> Unit = onShowRules,
    onRequestExit: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val phase = gameState.phaseEnum()
    Surface(
        color = MahoganyInk,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = LacquerRed,
                    ) {
                        Text(
                            text = strings.yearBadge(gameState.year),
                            style = MaterialTheme.typography.labelMedium,
                            color = IvoryCardSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = strings.phaseTitle(phase),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (showChatButton) {
                        IconButton(
                            onClick = onOpenChat,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("match_room_chat_button"),
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadChatCount > 0) {
                                        Badge(
                                            containerColor = LacquerRed,
                                            contentColor = IvoryCardSurface,
                                        ) {
                                            Text(strings.digits(unreadChatCount))
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = strings.roomChatButtonLabel,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    GuildTopHudMenuButton(
                        onClick = onOpenMatchMenu,
                        size = 42.dp,
                        badgeCount = if (showChatButton) unreadChatCount else 0,
                        tint = BurnishedGoldBright,
                        containerColor = MahoganyInk.copy(alpha = 0.85f),
                        testTag = "guild_match_menu_btn",
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Multi-Player Pixel Avatar & Total Cash Turn Dashboard
            PlayerTurnDashboard(
                gameState = gameState,
                viewingPlayer = viewingPlayer,
                onSwitchPassAndPlayPlayer = onSwitchPassAndPlayPlayer,
                canReplaceWithBot = canReplaceWithBot,
                onReplacePlayerWithBot = onReplacePlayerWithBot,
                friendUids = friendUids,
                pendingFriendUids = pendingFriendUids,
                blockedUids = blockedUids,
                onSendFriendRequest = onSendFriendRequest,
                onViewPlayerProfile = onViewPlayerProfile,
            )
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
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = cardBg,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            border = BorderStroke(2.dp, BurnishedGold),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PixelAvatarMedallion(
                    avatarId = player.avatarId,
                    ringColor = clanColor(player.colorIndex),
                    size = 72.dp,
                    isActive = true,
                )
                Text(
                    text = "${strings.yearBadge(year)} · ${strings.phaseTitle(phase)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
                Text(
                    text = "${strings.handDeviceTo} ${player.name}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = strings.keepHiddenHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onReveal,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LacquerRed,
                        contentColor = IvoryCardSurface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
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
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = cardBg,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            border = BorderStroke(2.dp, BurnishedGold),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = goldAccent, modifier = Modifier.size(28.dp))
                    Column {
                        Text(
                            text = String.format(strings.yearIncomeLedgerTitle, strings.digits(gameState.year)),
                            style = MaterialTheme.typography.headlineMedium,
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
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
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
                                        size = 30.dp,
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
                        .height(52.dp)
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
