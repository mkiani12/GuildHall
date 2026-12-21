package com.example.games.mars.ui.screens

import com.example.core.theme.MarsPalette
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.widthIn
import com.example.core.ui.GuildEdgeToEdgeDialog
import androidx.compose.ui.zIndex
import com.example.core.achievements.EndGameAchievementPopupDialog
import com.example.core.achievements.UnlockedBadgeAward
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.registry.GameCatalog
import com.example.core.storage.SavedLocalMatchSummary
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.GameImmersiveFullscreenEffect
import com.example.core.ui.GuildInGameMenuSheet
import com.example.core.ui.GuildMenuActionItem
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.core.ui.LeaveTableConfirmDialog
import com.example.core.ui.MatchRecoveryOverlay
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.hub.RoomChatModalSheet
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsPromptOptionCatalog
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsAward
import com.example.games.mars.model.MarsHexSpace
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPendingPrompt
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsPromptKind
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.components.MarsCommandDeckPanel
import com.example.games.mars.ui.components.MarsConsoleDetent
import com.example.games.mars.ui.components.MarsCorpSelectionOverlay
import com.example.games.mars.ui.components.MarsEndgameCeremonyOverlay
import com.example.games.mars.ui.components.MarsGlobalParametersDialog
import com.example.games.mars.ui.components.MarsHexInspectorCard
import com.example.games.mars.ui.components.MarsPaymentAllocatorDialog
import com.example.games.mars.ui.components.MarsPhaseTrackerDetailDialog
import com.example.games.mars.ui.components.MarsPrivacyCurtainOverlay
import com.example.games.mars.ui.components.MarsProjectDeckDialog
import com.example.games.mars.ui.components.MarsResearchPhaseOverlay
import com.example.games.mars.ui.components.MarsResourceLegendDialog
import com.example.games.mars.ui.components.MarsRivalsDetailDialog
import com.example.games.mars.ui.components.MarsSpaceTabletopBackdrop
import com.example.games.mars.ui.components.MarsTabletopDeckStack
import com.example.games.mars.ui.components.MarsTelemetryHud
import com.example.games.mars.ui.components.MarsTelemetryLogDialog
import com.example.games.mars.ui.components.MarsTurnTrackerStage
import com.example.games.mars.ui.components.TharsisHexBoardCanvas
import com.example.games.mars.ui.theme.MarsTokens
import com.example.games.mars.viewmodel.MarsSessionViewModel
import com.example.games.mars.viewmodel.MarsUiState
import kotlinx.coroutines.delay

/**
 * Primary Terraforming Mars Command Workspace.
 * Unified with the global GuildHall Light/Dark tabletop theme & shared leave/host dialogs,
 * while preserving the photorealistic Tharsis Mars Hex Board and authentic project cards.
 */
@Composable
fun MarsMatchWorkspaceScreen(
    uiState: MarsUiState,
    viewModel: MarsSessionViewModel,
    nearbyState: NearbyConnectionUiState = NearbyConnectionUiState(),
    activeOnlineHostUid: String? = null,
    currentOnlineUid: String? = null,
    savedLocalMatch: SavedLocalMatchSummary? = uiState.savedLocalMatch,
    isReconnectingOnline: Boolean = false,
    soundEnabled: Boolean = true,
    onToggleSound: (() -> Unit)? = null,
    roomChatState: RoomChatUiState = RoomChatUiState(),
    onSendRoomChat: (String) -> Unit = {},
    onSetRoomChatOpen: (Boolean) -> Unit = {},
    onClearRoomChatError: () -> Unit = {},
    pendingEndGameAwards: List<UnlockedBadgeAward> = emptyList(),
    onDismissEndGameAwards: () -> Unit = {},
    onResumeSavedMatch: () -> Unit = { viewModel.resumeSavedLocalMatch() },
    onRestartLocalMatch: () -> Unit = { viewModel.restartLocalMatch() },
    onExitToHub: () -> Unit,
    onTerminateMatchAsHost: () -> Unit = onExitToHub,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { MarsStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    GameImmersiveFullscreenEffect()
    val state = uiState.matchState

    var selectedHexInfo by remember { mutableStateOf<MarsHexSpace?>(null) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var showMatchMenu by remember { mutableStateOf(false) }
    var showResourceLegend by remember { mutableStateOf(false) }
    var showPhaseTrackerDialog by remember { mutableStateOf(false) }
    var showProjectDeckDialog by remember { mutableStateOf(false) }
    var showGlobalTracksDialog by remember { mutableStateOf(false) }
    var consoleDetent by rememberSaveable { mutableStateOf(MarsConsoleDetent.SPLIT) }
    var detentBeforeHexPrompt by remember { mutableStateOf<MarsConsoleDetent?>(null) }
    var prevGeneration by remember { mutableIntStateOf(state?.generation ?: 1) }
    var phaseTransitionStage by remember { mutableStateOf<MarsTurnTrackerStage?>(null) }
    var isPeekingMapInResearch by remember { mutableStateOf(false) }

    LaunchedEffect(state?.phase, state?.generation, uiState.viewingPlayerId) {
        isPeekingMapInResearch = false
    }

    LaunchedEffect(state?.generation) {
        val currentGen = state?.generation
        if (currentGen != null && currentGen > prevGeneration) {
            prevGeneration = currentGen
            phaseTransitionStage = MarsTurnTrackerStage.PRODUCTION
            delay(950L)
            phaseTransitionStage = MarsTurnTrackerStage.SOLAR
            delay(950L)
            phaseTransitionStage = null
        } else if (currentGen != null && currentGen < prevGeneration) {
            prevGeneration = currentGen
            phaseTransitionStage = null
        }
    }

    LaunchedEffect(state?.phase) {
        if (state?.phase == MarsPhase.MARS_GAME_OVER) {
            consoleDetent = MarsConsoleDetent.SPLIT
        }
    }

    BackHandler {
        when {
            showMatchMenu -> {
                haptics.cardTap()
                showMatchMenu = false
            }
            isPeekingMapInResearch -> {
                haptics.cardTap()
                isPeekingMapInResearch = false
            }
            state == null || state.phase == MarsPhase.MARS_GAME_OVER -> onExitToHub()
            consoleDetent == MarsConsoleDetent.EXPANDED -> {
                haptics.cardTap()
                consoleDetent = MarsConsoleDetent.SPLIT
            }
            selectedHexInfo != null -> {
                haptics.cardTap()
                selectedHexInfo = null
            }
            else -> showLeaveConfirm = true
        }
    }

    if (state == null) {
        val marsTitle = remember(strings.isPersian) {
            GameCatalog.gameById(GameCatalog.MARS_ID)?.title(strings.isPersian) ?: "Terraforming Mars"
        }
        MatchRecoveryOverlay(
            gameId = GameCatalog.MARS_ID,
            gameTitle = marsTitle,
            savedLocalMatch = savedLocalMatch,
            isReconnectingOnline = isReconnectingOnline,
            isPersian = strings.isPersian,
            onResumeSavedMatch = onResumeSavedMatch,
            onRestartNewMatch = onRestartLocalMatch,
            onExitToHub = onExitToHub,
        )
        return
    }

    val viewingPlayer = state.playerById(uiState.viewingPlayerId ?: "")
        ?: state.activePlayer
        ?: state.players.first()
    val isMyTurn = state.activePlayer?.id == viewingPlayer.id && !viewingPlayer.isBot
    val isResearchOverlayEligible =
        (state.phase == MarsPhase.MARS_RESEARCH_DRAFT &&
            viewingPlayer.draftSubmittedPickId == null &&
            viewingPlayer.draftPackIds.isNotEmpty() &&
            !viewingPlayer.isBot) ||
            (state.phase == MarsPhase.MARS_RESEARCH_BUY &&
                !viewingPlayer.researchConfirmed &&
                !viewingPlayer.isBot)
    val activeResearchPeek = isResearchOverlayEligible && isPeekingMapInResearch
    var hoistedDraftPickId by remember(viewingPlayer.id, state.generation, state.phase, viewingPlayer.draftPackIds) {
        mutableStateOf<String?>(null)
    }
    var hoistedBuySelection by remember(viewingPlayer.id, state.generation, state.phase, viewingPlayer.offeredCardIds) {
        mutableStateOf<Set<String>>(emptySet())
    }
    val activePrompt = state.pendingPrompt?.takeIf { it.playerId == viewingPlayer.id }
    val validHighlightHexes = remember(activePrompt) {
        if (activePrompt != null && activePrompt.kind in setOf(
                MarsPromptKind.PLACE_TILE,
                MarsPromptKind.PLACE_OCEAN,
                MarsPromptKind.LAND_CLAIM,
            )
        ) {
            activePrompt.validHexIds.toSet()
        } else emptySet()
    }
    val hasHexPlacementPrompt = activePrompt != null && validHighlightHexes.isNotEmpty()

    LaunchedEffect(hasHexPlacementPrompt) {
        if (hasHexPlacementPrompt) {
            if (detentBeforeHexPrompt == null) {
                detentBeforeHexPrompt = consoleDetent
            }
            consoleDetent = MarsConsoleDetent.PEEK
        } else if (detentBeforeHexPrompt != null) {
            consoleDetent = detentBeforeHexPrompt ?: MarsConsoleDetent.SPLIT
            detentBeforeHexPrompt = null
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .testTag("mars_match_workspace"),
        ) {
            MarsSpaceTabletopBackdrop(scrimAlpha = 0.34f)

            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Dedicated Tactile Copper Martian Telemetry HUD (Global + Phase Tracker + Individual Progress)
                MarsTelemetryHud(
                    state = state,
                    viewingPlayer = viewingPlayer,
                    strings = strings,
                    onBack = { showLeaveConfirm = true },
                    onOpenOpponents = { viewModel.setOpponentsSheetVisible(true) },
                    onOpenLog = { viewModel.setLogSheetVisible(true) },
                    onOpenRules = { viewModel.setRulesSheetVisible(true) },
                    onOpenMenu = { showMatchMenu = true },
                    phaseOverrideStage = phaseTransitionStage,
                    onOpenPhaseTracker = {
                        haptics.cardTap()
                        showPhaseTrackerDialog = true
                    },
                    onOpenProjectDeck = {
                        haptics.cardTap()
                        showProjectDeckDialog = true
                    },
                    onOpenGlobalTracks = {
                        haptics.cardTap()
                        showGlobalTracksDialog = true
                    },
                    soundEnabled = soundEnabled,
                    onToggleSound = onToggleSound,
                    showRoomChat = state.mode == MarsPlayMode.ONLINE && uiState.activeOnlineRoomCode != null,
                    unreadChatCount = roomChatState.unreadCount,
                    onOpenRoomChat = { onSetRoomChatOpen(true) },
                    modifier = Modifier.zIndex(2f),
                )

                val showNearbyGuestReconnect = state.mode == MarsPlayMode.NEARBY_LOCAL &&
                    nearbyState.role == NearbyRole.GUEST &&
                    nearbyState.hostEndpointId == null &&
                    state.phase != MarsPhase.MARS_GAME_OVER
                if (showNearbyGuestReconnect) {
                    Surface(
                        color = MahoganyInk.copy(alpha = 0.94f),
                        border = BorderStroke(1.2.dp, BurnishedGoldBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(2f)
                            .testTag("mars_nearby_reconnect_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.WifiOff,
                                contentDescription = appStrings.nearbyLostConnectionTitle,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (nearbyState.reconnecting) appStrings.nearbyReconnectingLabel else appStrings.nearbyLostConnectionTitle,
                                color = IvoryCardSurface,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    viewModel.reconnectToNearbyMatch()
                                },
                                enabled = !nearbyState.reconnecting,
                                colors = ButtonDefaults.buttonColors(containerColor = ImperialJade, contentColor = IvoryCardSurface),
                                modifier = Modifier.testTag("mars_nearby_reconnect_btn"),
                            ) {
                                if (nearbyState.reconnecting) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = IvoryCardSurface)
                                } else {
                                    Icon(Icons.Default.Refresh, contentDescription = appStrings.nearbyReconnectBtn, modifier = Modifier.size(15.dp))
                                    Text(" ${appStrings.nearbyReconnectBtn}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                val isNetworkBotReplaced = (state.mode == MarsPlayMode.ONLINE || state.mode == MarsPlayMode.NEARBY_LOCAL) &&
                    viewingPlayer.isBot && viewingPlayer.replacedByBotFromHuman && state.phase != MarsPhase.MARS_GAME_OVER
                if (isNetworkBotReplaced) {
                    Surface(
                        color = MahoganyInk.copy(alpha = 0.95f),
                        border = BorderStroke(1.2.dp, BurnishedGoldBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(2f)
                            .testTag("mars_reclaim_seat_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.SmartToy,
                                contentDescription = if (strings.isPersian) "کنترل ربات" else "Smart Bot Control",
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (strings.isPersian) "ربات هوشمند موقتاً هدایت شرکت شما را بر عهده دارد." else "Mars Smart Bot is temporarily piloting your corporation.",
                                color = IvoryCardSurface,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    viewModel.reclaimLocalSeat()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = MahoganyInk),
                                modifier = Modifier.testTag("mars_reclaim_seat_btn"),
                            ) {
                                Text(
                                    text = if (strings.isPersian) "بازپس‌گیری کنترل" else "Reclaim Seat",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }

                // 2. Contextual Action Guidance / Error / Hex Placement Strip
                uiState.bannerMessage?.let { msg ->
                    Surface(
                        color = MarsTokens.CardEventRed.copy(alpha = 0.94f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(2f)
                            .clickable { viewModel.clearBanner() },
                    ) {
                        Text(
                            text = msg,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                } ?: if (hasHexPlacementPrompt) {
                    Surface(
                        color = MarsTokens.CopperPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(2f)
                            .testTag("mars_hex_prompt_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Place, contentDescription = null, tint = MarsPalette.Amber_FF140B06, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (strings.isPersian) activePrompt.titleFa else activePrompt.titleEn,
                                fontFamily = MarsTokens.displayFont(strings.isPersian),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MarsPalette.Amber_FF140B06,
                                modifier = Modifier.weight(1f),
                            )
                            if (activePrompt.remainingCount > 1) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MarsPalette.Amber_FF140B06.copy(alpha = 0.2f),
                                ) {
                                    Text(
                                        text = "×${activePrompt.remainingCount}",
                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MarsPalette.Amber_FF140B06,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    MarsContextualTurnStrip(
                        state = state,
                        isMyTurn = isMyTurn,
                        isPersian = strings.isPersian,
                    )
                }

                // 3. Adaptive Chinatown-Style 3-Detent Workspace (Peek / Balanced Split / Full-Screen Console)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clipToBounds()
                        .zIndex(0f),
                ) {
                    val isWide = maxWidth >= 720.dp
                    val isConsoleFullScreen = consoleDetent == MarsConsoleDetent.EXPANDED
                    val outerPadH = if (isWide) 10.dp else 6.dp
                    val outerPadV = if (isWide) 8.dp else 4.dp
                    val splitGap = if (isWide) 10.dp else 6.dp
                    val innerWidth = (maxWidth - outerPadH * 2).coerceAtLeast(0.dp)
                    val innerHeight = (maxHeight - outerPadV * 2).coerceAtLeast(0.dp)

                    val peekConsoleHeight = 112.dp.coerceAtMost(innerHeight)
                    val splitConsoleHeight = ((innerHeight - splitGap) * 0.56f)
                        .coerceIn(
                            minimumValue = 286.dp.coerceAtMost(innerHeight * 0.66f),
                            maximumValue = (innerHeight * 0.64f).coerceAtLeast(0.dp),
                        )
                    val splitBoardWidth = ((innerWidth - splitGap) * 0.56f).coerceAtLeast(0.dp)
                    val splitConsoleWidth = ((innerWidth - splitGap) * 0.44f).coerceAtLeast(0.dp)

                    val targetConsoleHeight = when (consoleDetent) {
                        MarsConsoleDetent.PEEK -> peekConsoleHeight
                        MarsConsoleDetent.SPLIT -> splitConsoleHeight
                        MarsConsoleDetent.EXPANDED -> innerHeight
                    }
                    val targetBoardHeight = when (consoleDetent) {
                        MarsConsoleDetent.PEEK -> (innerHeight - peekConsoleHeight - splitGap).coerceAtLeast(0.dp)
                        MarsConsoleDetent.SPLIT -> (innerHeight - splitConsoleHeight - splitGap).coerceAtLeast(0.dp)
                        MarsConsoleDetent.EXPANDED -> (innerHeight - splitConsoleHeight - splitGap).coerceAtLeast(0.dp)
                    }

                    val consoleSpringSpec = spring<Dp>(
                        dampingRatio = 0.88f,
                        stiffness = Spring.StiffnessMediumLow,
                    )
                    val animatedConsoleHeight by animateDpAsState(
                        targetValue = targetConsoleHeight,
                        animationSpec = consoleSpringSpec,
                        label = "marsConsoleHeight",
                    )
                    val animatedBoardHeight by animateDpAsState(
                        targetValue = targetBoardHeight,
                        animationSpec = consoleSpringSpec,
                        label = "marsBoardHeight",
                    )
                    val animatedConsoleWidth by animateDpAsState(
                        targetValue = if (isConsoleFullScreen) innerWidth else splitConsoleWidth,
                        animationSpec = consoleSpringSpec,
                        label = "marsConsoleWidth",
                    )
                    val boardAlpha by animateFloatAsState(
                        targetValue = if (isConsoleFullScreen) 0f else 1f,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        label = "marsBoardAlpha",
                    )
                    val boardScale by animateFloatAsState(
                        targetValue = if (isConsoleFullScreen) 0.96f else 1f,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "marsBoardScale",
                    )
                    val boardSlideOffset by animateDpAsState(
                        targetValue = if (isConsoleFullScreen) (-14).dp else 0.dp,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "marsBoardSlideOffset",
                    )
                    val fullScreenScrimAlpha by animateFloatAsState(
                        targetValue = if (isConsoleFullScreen) 1f else 0f,
                        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                        label = "marsFullScreenScrimAlpha",
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = outerPadH, vertical = outerPadV),
                    ) {
                        // Board layer smoothly resizes between Map Focus (Peek) and Balanced Split
                        val boardShape = RoundedCornerShape(16.dp)
                        TharsisBoardViewport(
                            state = state,
                            validHighlightHexes = validHighlightHexes,
                            selectedHexInfo = selectedHexInfo,
                            strings = strings,
                            onHexTapped = { hex ->
                                haptics.cardTap()
                                if (hex.id in validHighlightHexes) {
                                    viewModel.selectHexForPrompt(viewingPlayer.id, hex.id)
                                    selectedHexInfo = null
                                } else {
                                    selectedHexInfo = hex
                                }
                            },
                            onDismissHexInspector = { selectedHexInfo = null },
                            onOpenDeck = {
                                haptics.cardTap()
                                showProjectDeckDialog = true
                            },
                            modifier = (when {
                                activeResearchPeek -> Modifier.fillMaxSize()
                                isWide -> Modifier
                                    .align(Alignment.CenterStart)
                                    .width(splitBoardWidth)
                                    .fillMaxHeight()
                                else -> Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(animatedBoardHeight)
                            })
                                .zIndex(0f)
                                .graphicsLayer {
                                    alpha = if (activeResearchPeek) 1f else boardAlpha
                                    scaleX = if (activeResearchPeek) 1f else boardScale
                                    scaleY = if (activeResearchPeek) 1f else boardScale
                                    clip = true
                                    shape = boardShape
                                    if (!activeResearchPeek) {
                                        if (isWide) {
                                            translationX = boardSlideOffset.toPx()
                                        } else {
                                            translationY = boardSlideOffset.toPx()
                                        }
                                    }
                                },
                        )

                        // Subtle scrim behind Full-Screen console
                        if (!activeResearchPeek && fullScreenScrimAlpha > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(1f)
                                    .background(MaterialTheme.colorScheme.background.copy(alpha = fullScreenScrimAlpha * 0.94f)),
                            )
                        }

                        // Draggable 3-Detent Mars Command Deck Console (hidden while peeking map during Research)
                        if (!activeResearchPeek) {
                            MarsCommandDeckPanel(
                                state = state,
                                uiState = uiState,
                                player = viewingPlayer,
                                isMyTurn = isMyTurn,
                                strings = strings,
                                viewModel = viewModel,
                                consoleDetent = consoleDetent,
                                isWide = isWide,
                                onChangeDetent = { nextDetent -> consoleDetent = nextDetent },
                                onOpenResourceLegend = { showResourceLegend = true },
                                modifier = (if (isWide) {
                                    Modifier
                                        .align(Alignment.CenterEnd)
                                        .width(animatedConsoleWidth)
                                        .fillMaxHeight()
                                } else {
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(animatedConsoleHeight)
                                }).zIndex(2f),
                            )
                        }
                    }
                }
            }

            // 4. Fullscreen Phase Overlays
            if (state.phase == MarsPhase.MARS_CORP_SELECT && !viewingPlayer.setupConfirmed && !viewingPlayer.isBot) {
                MarsCorpSelectionOverlay(
                    player = viewingPlayer,
                    strings = strings,
                    onConfirm = { corpId, kept, preludes ->
                        haptics.cardTap()
                        viewModel.confirmCorpSelection(viewingPlayer.id, corpId, kept, preludes)
                    },
                )
            } else if (isResearchOverlayEligible) {
                if (isPeekingMapInResearch) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        border = BorderStroke(1.5.dp, BurnishedGoldBright),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .testTag("mars_research_map_peek_bar"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.peekingMapHint,
                                fontFamily = MarsTokens.bodyFont(strings.isPersian),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            BeveledLacquerCtaButton(
                                onClick = {
                                    haptics.cardTap()
                                    isPeekingMapInResearch = false
                                },
                                cornerRadius = 12.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mars_research_return_from_map_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Style,
                                    contentDescription = null,
                                    tint = IvoryCardSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (state.phase == MarsPhase.MARS_RESEARCH_DRAFT) {
                                        strings.returnToResearchDraftBtn
                                    } else {
                                        strings.returnToResearchBuyBtn(hoistedBuySelection.size)
                                    },
                                    fontFamily = MarsTokens.displayFont(strings.isPersian),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = IvoryCardSurface,
                                )
                            }
                        }
                    }
                } else {
                    MarsResearchPhaseOverlay(
                        state = state,
                        player = viewingPlayer,
                        strings = strings,
                        onPickDraft = { cid ->
                            haptics.cardTap()
                            viewModel.pickDraftCard(viewingPlayer.id, cid)
                        },
                        onConfirmBuy = { cids ->
                            haptics.cardTap()
                            viewModel.confirmResearchBuy(viewingPlayer.id, cids)
                        },
                        phaseOverrideStage = phaseTransitionStage,
                        onViewMap = {
                            haptics.cardTap()
                            selectedHexInfo = null
                            isPeekingMapInResearch = true
                        },
                        selectedDraftCardId = hoistedDraftPickId,
                        onSelectedDraftCardIdChange = { hoistedDraftPickId = it },
                        selectedBuyCardIds = hoistedBuySelection,
                        onSelectedBuyCardIdsChange = { hoistedBuySelection = it },
                    )
                }
            } else if (state.phase == MarsPhase.MARS_GAME_OVER) {
                MarsEndgameCeremonyOverlay(
                    state = state,
                    strings = strings,
                    onPlayAgain = { viewModel.startLocalMatch() },
                    onExitHub = {
                        viewModel.leaveMatch()
                        onExitToHub()
                    },
                )
            }

            // 5. Pass & Play Privacy Curtain
            uiState.privacyCurtainForPlayerId?.let { nextPid ->
                state.playerById(nextPid)?.let { nextPlayer ->
                    MarsPrivacyCurtainOverlay(
                        nextPlayer = nextPlayer,
                        strings = strings,
                        onReveal = { viewModel.dismissPrivacyCurtain() },
                    )
                }
            }
        }
    }

    // 6. Modal Dialogs
    uiState.paymentDialogCardId?.let { cid ->
        MarsCardCatalog.get(cid)?.let { cardSpec ->
            MarsPaymentAllocatorDialog(
                state = state,
                player = viewingPlayer,
                card = cardSpec,
                strings = strings,
                onConfirm = { payment ->
                    haptics.cardTap()
                    viewModel.playCard(viewingPlayer.id, cid, payment)
                },
                onDismiss = { viewModel.openPaymentDialog(null) },
            )
        }
    }

    if (activePrompt != null && validHighlightHexes.isEmpty()) {
        MarsNonHexPromptDialog(
            state = state,
            player = viewingPlayer,
            prompt = activePrompt,
            strings = strings,
            viewModel = viewModel,
        )
    }

    if (showResourceLegend) {
        MarsResourceLegendDialog(
            player = viewingPlayer,
            plantCost = MarsRulesEngine.plantCostForGreenery(viewingPlayer),
            steelValue = MarsRulesEngine.steelValue(viewingPlayer),
            titaniumValue = MarsRulesEngine.titaniumValue(viewingPlayer),
            isPersian = strings.isPersian,
            onDismiss = { showResourceLegend = false },
        )
    }

    if (showGlobalTracksDialog) {
        MarsGlobalParametersDialog(
            state = state,
            viewingPlayer = viewingPlayer,
            strings = strings,
            onDismiss = { showGlobalTracksDialog = false },
        )
    }

    if (uiState.showRulesSheet) {
        MarsRulesCodexDialog(
            strings = strings,
            onDismiss = { viewModel.setRulesSheetVisible(false) },
        )
    }

    if (uiState.showLogSheet) {
        MarsTelemetryLogDialog(
            state = state,
            viewingPlayerId = viewingPlayer.id,
            strings = strings,
            onDismiss = { viewModel.setLogSheetVisible(false) },
        )
    }

    if (uiState.showOpponentsSheet) {
        val canHostKick = (state.mode == MarsPlayMode.NEARBY_LOCAL && nearbyState.role == NearbyRole.HOST) ||
            (state.mode == MarsPlayMode.ONLINE && !activeOnlineHostUid.isNullOrBlank() && activeOnlineHostUid == currentOnlineUid)
        MarsRivalsDetailDialog(
            state = state,
            viewingPlayerId = viewingPlayer.id,
            strings = strings,
            canHostKick = canHostKick,
            onKickPlayerToBot = { pid -> viewModel.kickPlayerAndReplaceWithBot(pid) },
            onDismiss = { viewModel.setOpponentsSheetVisible(false) },
        )
    }

    if (state.mode == MarsPlayMode.ONLINE && roomChatState.isChatOpen && uiState.activeOnlineRoomCode != null) {
        RoomChatModalSheet(
            roomCode = uiState.activeOnlineRoomCode,
            currentUid = currentOnlineUid ?: viewingPlayer.id,
            chatState = roomChatState,
            onSendMessage = onSendRoomChat,
            onClearError = onClearRoomChatError,
            onDismiss = { onSetRoomChatOpen(false) },
        )
    }

    if (state.phase == MarsPhase.MARS_GAME_OVER && pendingEndGameAwards.isNotEmpty()) {
        EndGameAchievementPopupDialog(
            awards = pendingEndGameAwards,
            onDismiss = onDismissEndGameAwards,
        )
    }

    if (showPhaseTrackerDialog) {
        MarsPhaseTrackerDetailDialog(
            state = state,
            viewingPlayer = viewingPlayer,
            strings = strings,
            overrideStage = phaseTransitionStage,
            onDismiss = { showPhaseTrackerDialog = false },
        )
    }

    if (showProjectDeckDialog) {
        MarsProjectDeckDialog(
            state = state,
            viewingPlayer = viewingPlayer,
            strings = strings,
            onPlayFlipSound = { viewModel.playDeckFlipSound() },
            onDismiss = { showProjectDeckDialog = false },
        )
    }

    if (showMatchMenu) {
        val marsModeLabel = when (state.mode) {
            MarsPlayMode.SOLO_14_GEN -> if (strings.isPersian) "تک‌نفره" else "Solo"
            MarsPlayMode.PASS_AND_PLAY -> appStrings.modeLabelPassAndPlay
            MarsPlayMode.NEARBY_LOCAL -> appStrings.modeLabelNearbyLocal
            MarsPlayMode.ONLINE -> appStrings.modeLabelOnline
        }
        val genStatusLabel = if (strings.isPersian) {
            "نسل ${appStrings.digits(state.generation)} · ${strings.phaseLabel(state.phase)}"
        } else {
            "Gen ${state.generation} · ${strings.phaseLabel(state.phase)}"
        }
        GuildInGameMenuSheet(
            gameTitle = strings.title,
            statusLabel = genStatusLabel,
            modeLabel = marsModeLabel,
            soundEnabled = soundEnabled,
            onToggleSound = { onToggleSound?.invoke() },
            onOpenRules = { viewModel.setRulesSheetVisible(true) },
            onLeaveTable = { showLeaveConfirm = true },
            onDismiss = { showMatchMenu = false },
            showRoomChat = state.mode == MarsPlayMode.ONLINE && uiState.activeOnlineRoomCode != null,
            unreadChatCount = roomChatState.unreadCount,
            onOpenRoomChat = { onSetRoomChatOpen(true) },
            gameActions = listOf(
                GuildMenuActionItem(
                    id = "mars_rivals",
                    title = strings.rivalsTitle,
                    subtitle = if (strings.isPersian) "رتبه‌بندی شرکت‌ها و جزئیات امتیاز VP" else "Corporation standings & live VP breakdown",
                    icon = Icons.Default.Groups,
                    badgeText = "${state.players.size}",
                    accent = BurnishedGold,
                    onClick = { viewModel.setOpponentsSheetVisible(true) },
                ),
                GuildMenuActionItem(
                    id = "mars_log",
                    title = strings.logTitle,
                    subtitle = if (strings.isPersian) "گزارش رخدادها و کارت‌های بازی‌شده" else "Telemetry chronicle & played projects",
                    icon = Icons.Default.History,
                    accent = MarsTokens.CopperPrimary,
                    onClick = { viewModel.setLogSheetVisible(true) },
                ),
                GuildMenuActionItem(
                    id = "mars_project_deck",
                    title = strings.deckTitle,
                    subtitle = if (strings.isPersian) "مرور دسته کارت‌های پروژه و دیسکارد" else "Browse project draw deck & discard pile",
                    icon = Icons.Default.Style,
                    badgeText = "${state.deckIds.size}",
                    accent = MarsTokens.TrackCopperLight,
                    onClick = { showProjectDeckDialog = true },
                ),
                GuildMenuActionItem(
                    id = "mars_phase_tracker",
                    title = if (strings.isPersian) "ردیاب چرخه نسل" else "Generation Phase Tracker",
                    subtitle = if (strings.isPersian) "پژوهش، اقدام، تولید و مرحله خورشیدی" else "Research, Action, Production & Solar order",
                    icon = Icons.Default.Air,
                    accent = ImperialJade,
                    onClick = { showPhaseTrackerDialog = true },
                ),
                GuildMenuActionItem(
                    id = "mars_global_tracks",
                    title = if (strings.isPersian) "شاخص‌های جهانی مریخ" else "Global Terraforming Tracks",
                    subtitle = "${state.temperature}°C · ${state.oxygen}% O₂ · ${state.oceansPlaced}/9",
                    icon = Icons.Default.Thermostat,
                    accent = MarsTokens.OceanCerulean,
                    onClick = { showGlobalTracksDialog = true },
                ),
                GuildMenuActionItem(
                    id = "mars_resource_legend",
                    title = if (strings.isPersian) "راهنمای منابع و تبدیل‌ها" else "Resource & Conversion Guide",
                    subtitle = if (strings.isPersian) "ارزش فولاد، تیتانیوم، گیاه و گرما" else "Steel, Titanium, Plant & Heat exchange rates",
                    icon = Icons.Default.WaterDrop,
                    accent = BurnishedGoldBright,
                    onClick = { showResourceLegend = true },
                ),
            ),
        )
    }

    if (showLeaveConfirm) {
        val isOnlineHost = state.mode == MarsPlayMode.ONLINE &&
            !activeOnlineHostUid.isNullOrBlank() &&
            activeOnlineHostUid == currentOnlineUid &&
            state.phase != MarsPhase.MARS_GAME_OVER
        val isNearbyHost = state.mode == MarsPlayMode.NEARBY_LOCAL &&
            nearbyState.role == NearbyRole.HOST &&
            state.phase != MarsPhase.MARS_GAME_OVER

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
                val isLocalResumable = state.mode == MarsPlayMode.PASS_AND_PLAY || state.mode == MarsPlayMode.SOLO_14_GEN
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
                    restartLabel = if (isLocalResumable) {
                        if (appStrings.isPersian) "شروع مجدد بازی" else "Restart Match"
                    } else null,
                    onRestart = if (isLocalResumable) {
                        {
                            showLeaveConfirm = false
                            onRestartLocalMatch()
                        }
                    } else null,
                )
            }
        }
    }
}

@Composable
private fun TharsisBoardViewport(
    state: MarsMatchState,
    validHighlightHexes: Set<String>,
    selectedHexInfo: MarsHexSpace?,
    strings: MarsStringBundle,
    onHexTapped: (MarsHexSpace) -> Unit,
    onDismissHexInspector: () -> Unit,
    onOpenDeck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewportShape = RoundedCornerShape(16.dp)
    BoxWithConstraints(
        modifier = modifier
            .clip(viewportShape)
            .border(1.dp, MarsTokens.CopperPrimary.copy(alpha = 0.48f), viewportShape),
    ) {
        val compactDeckStack = maxHeight < 260.dp
        TharsisHexBoardCanvas(
            hexes = state.hexes,
            players = state.players,
            validHighlightHexIds = validHighlightHexes,
            selectedHexId = selectedHexInfo?.id,
            isPersian = strings.isPersian,
            onHexTapped = onHexTapped,
        )

        AnimatedVisibility(
            visible = selectedHexInfo == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp),
        ) {
            MarsTabletopDeckStack(
                deckCount = state.deckIds.size,
                discardCount = state.discardIds.size,
                strings = strings,
                onClick = onOpenDeck,
                compact = compactDeckStack,
            )
        }

        selectedHexInfo?.let { hex ->
            MarsHexInspectorCard(
                hex = hex,
                players = state.players,
                isPersian = strings.isPersian,
                onDismiss = onDismissHexInspector,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 52.dp),
            )
        }
    }
}

@Composable
private fun MarsContextualTurnStrip(
    state: MarsMatchState,
    isMyTurn: Boolean,
    isPersian: Boolean,
) {
    val active = state.activePlayer
    val text = when {
        state.phase == MarsPhase.MARS_PRELUDE && isMyTurn ->
            if (isPersian) "فاز پیش‌درآمد: کارت‌های پیش‌درآمد خود را بازی کنید"
            else "Prelude Phase — Play your selected Prelude cards below"
        state.phase == MarsPhase.MARS_FINAL_GREENERY && isMyTurn ->
            if (isPersian) "مرحله فضای سبز پایانی: گیاهان باقی‌مانده را تبدیل کنید یا پایان بزنید"
            else "Final Greenery Phase: Convert remaining Plants or tap Done Greenery"
        isMyTurn && state.phase == MarsPhase.MARS_ACTION ->
            if (isPersian) "نوبت شماست — کارت بازی کنید، پروژه بسازید، گیاه/گرما تبدیل کنید یا عبور بزنید"
            else "Your Turn — Play a card, run a Project, convert Plants/Heat, or Pass Gen"
        active != null && active.isBot ->
            if (isPersian) "${active.name} در حال اجرای تصمیم‌های شرکتی..."
            else "${active.name} is planning corporate actions..."
        else ->
            if (isPersian) "در انتظار نوبت ${active?.name.orEmpty()}..."
            else "Waiting for ${active?.name.orEmpty()}..."
    }
    Surface(
        color = if (isMyTurn) {
            ImperialJade.copy(alpha = 0.18f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(2f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (isMyTurn) MarsTokens.uiJadeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun MarsNonHexPromptDialog(
    state: MarsMatchState,
    player: MarsPlayerState,
    prompt: MarsPendingPrompt,
    strings: MarsStringBundle,
    viewModel: MarsSessionViewModel,
) {
    var sellSelection by remember(prompt) { mutableStateOf(setOf<String>()) }

    GuildEdgeToEdgeDialog(onDismissRequest = { if (prompt.optional) viewModel.skipOptionalPrompt(player.id) }) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, BurnishedGold),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 16.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (strings.isPersian) prompt.titleFa else prompt.titleEn,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                when (prompt.kind) {
                    MarsPromptKind.CHOOSE_TARGET_PLAYER_RESOURCE,
                    MarsPromptKind.CHOOSE_TARGET_PLAYER_PRODUCTION -> {
                        val rivals = state.players.filter { it.id != player.id }
                        rivals.forEach { rival ->
                            val resType = prompt.targetResourceType ?: MarsResourceType.PLANTS
                            val curVal = if (prompt.kind == MarsPromptKind.CHOOSE_TARGET_PLAYER_RESOURCE) {
                                rival.resources[resType]
                            } else rival.production[resType]
                            OutlinedButton(
                                onClick = { viewModel.selectTargetPlayerForPrompt(player.id, rival.id) },
                                border = BorderStroke(1.2.dp, BurnishedGold),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "${rival.name} (${resType.name}: $curVal)",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    MarsPromptKind.COPY_BUILDING_PRODUCTION,
                    MarsPromptKind.CHOOSE_CARD_FOR_RESOURCE,
                    MarsPromptKind.SELECT_CARD_TO_DISCARD_FOR_DRAW -> {
                        prompt.candidateCardIds.forEach { cid ->
                            val spec = MarsCardCatalog.get(cid)
                            OutlinedButton(
                                onClick = { viewModel.selectCardForPrompt(player.id, cid) },
                                border = BorderStroke(1.2.dp, BurnishedGold),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = spec?.name(strings.isPersian) ?: cid,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    MarsPromptKind.SELL_PATENTS -> {
                        LazyColumn(
                            modifier = Modifier.height(220.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(items = prompt.candidateCardIds, key = { "sell_$it" }) { cid ->
                                val spec = MarsCardCatalog.get(cid)
                                val checked = cid in sellSelection
                                Surface(
                                    onClick = {
                                        sellSelection = if (checked) sellSelection - cid else sellSelection + cid
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (checked) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (checked) LacquerRed else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "${if (checked) "✓ " else ""}${spec?.name(strings.isPersian) ?: cid}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (checked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(11.dp),
                                    )
                                }
                            }
                        }
                        BeveledLacquerCtaButton(
                            onClick = { viewModel.resolveSellPatents(player.id, sellSelection.toList()) },
                            enabled = sellSelection.isNotEmpty(),
                            shimmer = false,
                            cornerRadius = 12.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (strings.isPersian) {
                                    "فروش ${sellSelection.size} کارت برای +${sellSelection.size} مگااعتبار"
                                } else {
                                    "Sell ${sellSelection.size} Card(s) for +${sellSelection.size} M€"
                                },
                                color = IvoryCardSurface,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }

                    MarsPromptKind.ELECTRO_CATAPULT_SELL -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { viewModel.resolveElectroCatapult(player.id, MarsResourceType.PLANTS) },
                                enabled = player.resources.plants >= 1,
                                colors = ButtonDefaults.buttonColors(containerColor = ImperialJade, contentColor = IvoryCardSurface),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text(
                                    text = if (strings.isPersian) "۱ گیاه ← ۷ M€" else "1 Plant → 7 M€",
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Button(
                                onClick = { viewModel.resolveElectroCatapult(player.id, MarsResourceType.STEEL) },
                                enabled = player.resources.steel >= 1,
                                colors = ButtonDefaults.buttonColors(containerColor = MarsTokens.ResSteel, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text(
                                    text = if (strings.isPersian) "۱ فولاد ← ۷ M€" else "1 Steel → 7 M€",
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    MarsPromptKind.PLAY_CARD_FROM_PRELUDE,
                    MarsPromptKind.CHOOSE_VALLEY_TRUST_PRELUDE -> {
                        val isSponsor = prompt.sourceCardId == "p11_eccentric_sponsor"
                        val isValleyTrust = prompt.kind == MarsPromptKind.CHOOSE_VALLEY_TRUST_PRELUDE
                        LazyColumn(
                            modifier = Modifier.height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(prompt.candidateCardIds, key = { it }) { cid ->
                                val spec = MarsCardCatalog.get(cid)
                                val effCost = if (spec != null) {
                                    if (isValleyTrust) spec.cost
                                    else (MarsRulesEngine.effectiveCardCost(player, spec) - if (isSponsor) 25 else 0).coerceAtLeast(0)
                                } else 0
                                Surface(
                                    onClick = { viewModel.selectCardForPrompt(player.id, cid) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.2.dp, BurnishedGold),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mars_prelude_prompt_card_$cid"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = spec?.name(strings.isPersian) ?: cid,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "$effCost M€",
                                                fontFamily = MarsTokens.telemetryMonoFont(),
                                                fontWeight = FontWeight.Black,
                                                fontSize = 12.sp,
                                                color = MarsTokens.uiAccentGold,
                                            )
                                        }
                                        if (spec != null) {
                                            Text(
                                                text = spec.summary(strings.isPersian),
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    MarsPromptKind.CHOOSE_FREE_AWARD -> {
                        MarsAward.entries
                            .filter { it !in state.fundedAwards }
                            .forEach { award ->
                                val metric = MarsRulesEngine.awardScoreForPlayer(state, player, award)
                                OutlinedButton(
                                    onClick = { viewModel.selectAwardForPrompt(player.id, award) },
                                    border = BorderStroke(1.2.dp, MarsTokens.CardPreludePink),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mars_vitor_award_${award.name.lowercase()}"),
                                ) {
                                    Text(
                                        text = "${strings.awardTitle(award)} · ($metric) · 0 M€",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                    }

                    MarsPromptKind.CHOOSE_ROBINSON_PRODUCTION -> {
                        MarsRulesEngine.lowestProductionTracks(player).forEach { track ->
                            val curProd = player.production[track]
                            OutlinedButton(
                                onClick = { viewModel.selectProductionForPrompt(player.id, track) },
                                border = BorderStroke(1.2.dp, BurnishedGold),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mars_robinson_track_${track.name.lowercase()}"),
                            ) {
                                Text(
                                    text = "${MarsTokens.resourceShortLabel(track, strings.isPersian)}: $curProd → ${curProd + 1}",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    MarsPromptKind.CHOOSE_OPTION -> {
                        prompt.candidateCardIds.forEach { optionKey ->
                            val label = MarsPromptOptionCatalog.label(optionKey, strings.isPersian)
                            OutlinedButton(
                                onClick = { viewModel.resolveOptionPrompt(player.id, optionKey) },
                                border = BorderStroke(1.2.dp, BurnishedGold),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mars_option_$optionKey"),
                            ) {
                                Text(
                                    text = label,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    MarsPromptKind.CHOOSE_KEEP_CARDS -> {
                        var picked by remember(prompt.candidateCardIds) { mutableStateOf<Set<String>>(emptySet()) }
                        val targetCount = prompt.remainingCount.coerceAtMost(prompt.candidateCardIds.size)
                        LazyColumn(
                            modifier = Modifier.height(240.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(prompt.candidateCardIds, key = { it }) { cid ->
                                val spec = MarsCardCatalog.get(cid)
                                val isSel = cid in picked
                                Surface(
                                    onClick = {
                                        picked = if (isSel) {
                                            picked - cid
                                        } else if (picked.size < targetCount) {
                                            picked + cid
                                        } else {
                                            (picked.drop(1) + cid).toSet()
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) BurnishedGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (isSel) BurnishedGold else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Checkbox(checked = isSel, onCheckedChange = null)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = spec?.name(strings.isPersian) ?: cid,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (spec != null) {
                                                Text(
                                                    text = spec.summary(strings.isPersian),
                                                    fontSize = 10.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        BeveledLacquerCtaButton(
                            onClick = { viewModel.resolveKeepCardsPrompt(player.id, picked.toList()) },
                            enabled = picked.size == targetCount,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "${strings.confirmSelectionBtn} (${picked.size}/$targetCount)",
                                color = IvoryCardSurface,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    MarsPromptKind.CHOOSE_REFRESH_ACTION_CARD -> {
                        prompt.candidateCardIds.forEach { cid ->
                            val spec = MarsCardCatalog.get(cid)
                            OutlinedButton(
                                onClick = { viewModel.resolveRefreshActionPrompt(player.id, cid) },
                                border = BorderStroke(1.2.dp, MarsTokens.CardActiveBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mars_refresh_card_$cid"),
                            ) {
                                Text(
                                    text = spec?.name(strings.isPersian) ?: cid,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    else -> Unit
                }

                if (prompt.optional) {
                    OutlinedButton(
                        onClick = { viewModel.skipOptionalPrompt(player.id) },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(strings.skipBtn, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
