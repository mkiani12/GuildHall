package com.example.games.mars.ui.screens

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.theme.BurnishedGold
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.core.ui.LeaveTableConfirmDialog
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsRulesEngine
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
import com.example.games.mars.ui.components.MarsHexInspectorCard
import com.example.games.mars.ui.components.MarsPaymentAllocatorDialog
import com.example.games.mars.ui.components.MarsPhaseTrackerDetailDialog
import com.example.games.mars.ui.components.MarsPrivacyCurtainOverlay
import com.example.games.mars.ui.components.MarsProjectDeckDialog
import com.example.games.mars.ui.components.MarsResearchPhaseOverlay
import com.example.games.mars.ui.components.MarsResourceLegendDialog
import com.example.games.mars.ui.components.MarsSpaceTabletopBackdrop
import com.example.games.mars.ui.components.MarsTabletopDeckStack
import com.example.games.mars.ui.components.MarsTelemetryHud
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
    onExitToHub: () -> Unit,
    onTerminateMatchAsHost: () -> Unit = onExitToHub,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { MarsStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    val state = uiState.matchState

    var selectedHexInfo by remember { mutableStateOf<MarsHexSpace?>(null) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var showResourceLegend by remember { mutableStateOf(false) }
    var showPhaseTrackerDialog by remember { mutableStateOf(false) }
    var showProjectDeckDialog by remember { mutableStateOf(false) }
    var consoleDetent by rememberSaveable { mutableStateOf(MarsConsoleDetent.SPLIT) }
    var detentBeforeHexPrompt by remember { mutableStateOf<MarsConsoleDetent?>(null) }
    var prevGeneration by remember { mutableIntStateOf(state?.generation ?: 1) }
    var phaseTransitionStage by remember { mutableStateOf<MarsTurnTrackerStage?>(null) }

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
        TabletopAtmosphereBackground(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (strings.isPersian) "در حال بارگذاری اطلس تارسیس..." else "Initializing Tharsis Telemetry...",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        return
    }

    val viewingPlayer = state.playerById(uiState.viewingPlayerId ?: "")
        ?: state.activePlayer
        ?: state.players.first()
    val isMyTurn = state.activePlayer?.id == viewingPlayer.id && !viewingPlayer.isBot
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
                    phaseOverrideStage = phaseTransitionStage,
                    onOpenPhaseTracker = {
                        haptics.cardTap()
                        showPhaseTrackerDialog = true
                    },
                    onOpenProjectDeck = {
                        haptics.cardTap()
                        showProjectDeckDialog = true
                    },
                )

                // 2. Contextual Action Guidance / Error / Hex Placement Strip
                uiState.bannerMessage?.let { msg ->
                    Surface(
                        color = MarsTokens.CardEventRed.copy(alpha = 0.94f),
                        modifier = Modifier
                            .fillMaxWidth()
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
                } ?: if (hasHexPlacementPrompt && activePrompt != null) {
                    Surface(
                        color = MarsTokens.CopperPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mars_hex_prompt_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Place, contentDescription = null, tint = Color(0xFF140B06), modifier = Modifier.size(16.dp))
                            Text(
                                text = if (strings.isPersian) activePrompt.titleFa else activePrompt.titleEn,
                                fontFamily = MarsTokens.displayFont(strings.isPersian),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF140B06),
                                modifier = Modifier.weight(1f),
                            )
                            if (activePrompt.remainingCount > 1) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF140B06).copy(alpha = 0.2f),
                                ) {
                                    Text(
                                        text = "×${activePrompt.remainingCount}",
                                        fontFamily = MarsTokens.TelemetryMono,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF140B06),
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
                        .fillMaxWidth(),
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
                            },
                        )

                        // Subtle scrim behind Full-Screen console
                        if (fullScreenScrimAlpha > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background.copy(alpha = fullScreenScrimAlpha * 0.94f)),
                            )
                        }

                        // Draggable 3-Detent Mars Command Deck Console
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

            // 4. Fullscreen Phase Overlays
            if (state.phase == MarsPhase.MARS_CORP_SELECT && !viewingPlayer.setupConfirmed && !viewingPlayer.isBot) {
                MarsCorpSelectionOverlay(
                    player = viewingPlayer,
                    strings = strings,
                    onConfirm = { corpId, kept ->
                        haptics.cardTap()
                        viewModel.confirmCorpSelection(viewingPlayer.id, corpId, kept)
                    },
                )
            } else if (
                (state.phase == MarsPhase.MARS_RESEARCH_DRAFT && viewingPlayer.draftSubmittedPickId == null && viewingPlayer.draftPackIds.isNotEmpty() && !viewingPlayer.isBot) ||
                (state.phase == MarsPhase.MARS_RESEARCH_BUY && !viewingPlayer.researchConfirmed && !viewingPlayer.isBot)
            ) {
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
                )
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

    if (uiState.showRulesSheet) {
        MarsRulesCodexDialog(
            strings = strings,
            onDismiss = { viewModel.setRulesSheetVisible(false) },
        )
    }

    if (uiState.showLogSheet) {
        MarsTelemetryLogDialog(
            logs = state.turnLog,
            strings = strings,
            onDismiss = { viewModel.setLogSheetVisible(false) },
        )
    }

    if (uiState.showOpponentsSheet) {
        MarsRivalsDialog(
            state = state,
            strings = strings,
            onDismiss = { viewModel.setOpponentsSheetVisible(false) },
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
            else -> LeaveTableConfirmDialog(
                title = appStrings.leaveTableTitle,
                body = appStrings.leaveTableBody,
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
    Box(modifier = modifier) {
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
                    .padding(8.dp),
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
        modifier = Modifier.fillMaxWidth(),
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

    Dialog(onDismissRequest = { if (prompt.optional) viewModel.skipOptionalPrompt(player.id) }) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, BurnishedGold),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth(),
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
                            items(prompt.candidateCardIds) { cid ->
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
                                text = "Sell ${sellSelection.size} Card(s) for +${sellSelection.size} M€",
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
                                modifier = Modifier.weight(1f).height(46.dp),
                            ) {
                                Text("1 Plant → 7 M€", fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = { viewModel.resolveElectroCatapult(player.id, MarsResourceType.STEEL) },
                                enabled = player.resources.steel >= 1,
                                colors = ButtonDefaults.buttonColors(containerColor = MarsTokens.ResSteel, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(46.dp),
                            ) {
                                Text("1 Steel → 7 M€", fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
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

@Composable
private fun MarsTelemetryLogDialog(
    logs: List<String>,
    strings: MarsStringBundle,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, BurnishedGold),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.logTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                LazyColumn(
                    modifier = Modifier.height(310.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(logs.reversed()) { entry ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = entry,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
                BeveledLacquerCtaButton(
                    onClick = onDismiss,
                    shimmer = false,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (strings.isPersian) "بستن" else "Close",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun MarsRivalsDialog(
    state: MarsMatchState,
    strings: MarsStringBundle,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, BurnishedGold),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.rivalsTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                LazyColumn(
                    modifier = Modifier.height(330.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.players) { p ->
                        val corp = MarsCorpCatalog.get(p.corporationId)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.2.dp, Color(p.colorHex).copy(alpha = 0.8f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(p.colorHex)),
                                        )
                                        Text(
                                            text = "${p.name} · ${corp.name(strings.isPersian)}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        border = BorderStroke(0.8.dp, BurnishedGold),
                                    ) {
                                        Text(
                                            text = "TR ${p.tr}",
                                            fontFamily = MarsTokens.TelemetryMono,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MarsTokens.uiAccentGold,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "M€ ${p.resources.mc} (${p.production.mc}) · Steel ${p.resources.steel} (+${p.production.steel}) · Ti ${p.resources.titanium} (+${p.production.titanium})",
                                    fontFamily = MarsTokens.TelemetryMono,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Plants ${p.resources.plants} (+${p.production.plants}) · Power ${p.resources.energy} (+${p.production.energy}) · Heat ${p.resources.heat} (+${p.production.heat}) · Hand ${p.handCardIds.size}",
                                    fontFamily = MarsTokens.TelemetryMono,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                BeveledLacquerCtaButton(
                    onClick = onDismiss,
                    shimmer = false,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (strings.isPersian) "بستن" else "Close",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                    )
                }
            }
        }
    }
}
