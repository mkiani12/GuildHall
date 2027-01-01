package com.example.games.powergrid.ui.screens

import android.animation.ValueAnimator
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.GuildInGameMenuSheet
import com.example.core.ui.GuildMenuActionItem
import com.example.core.ui.GuildTopHudIconButton
import com.example.core.ui.GuildTopHudMenuButton
import com.example.core.ui.GameImmersiveFullscreenEffect
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.core.ui.LeaveTableConfirmDialog
import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.debug.PowerGridDebug
import com.example.games.powergrid.engine.PowerGridBotAi
import com.example.games.powergrid.engine.PowerGridBuildOption
import com.example.games.powergrid.engine.PowerGridDisconnectSupport
import com.example.games.powergrid.engine.PowerGridMapGraph
import com.example.games.powergrid.engine.PowerGridNetwork
import com.example.games.powergrid.model.PowerGridAction
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.ui.PowerGridStrings
import com.example.games.powergrid.ui.components.PowerGridAuctionPanel
import com.example.games.powergrid.ui.components.PowerGridBoardCanvas
import com.example.games.powergrid.ui.components.PowerGridGermanyBoardCanvas
import com.example.games.powergrid.ui.components.PowerGridBuildPanel
import com.example.games.powergrid.ui.components.PowerGridBureaucracyPanel
import com.example.games.powergrid.ui.components.PowerGridDebugPanelDialog
import com.example.games.powergrid.ui.components.PowerGridEndGameDialog
import com.example.games.powergrid.ui.components.PowerGridFabledBanner
import com.example.games.powergrid.ui.components.PowerGridFuelDialog
import com.example.games.powergrid.ui.components.PowerGridHandoffOverlay
import com.example.games.powergrid.ui.components.PowerGridLogDialog
import com.example.games.powergrid.ui.components.PowerGridLogPanel
import com.example.games.powergrid.ui.components.PowerGridMapLegendPanel
import com.example.games.powergrid.ui.components.PowerGridNetworkSummary
import com.example.games.powergrid.ui.components.PowerGridOnBoardResourceTrack
import com.example.games.powergrid.ui.components.PowerGridOperatingNotePanel
import com.example.games.powergrid.ui.components.PowerGridOwnPlantsPanel
import com.example.games.powergrid.ui.components.PowerGridPanelSurface
import com.example.games.powergrid.ui.components.PowerGridPlantMarketRow
import com.example.games.powergrid.ui.components.PowerGridPlayerStrip
import com.example.games.powergrid.ui.components.PowerGridRulesDialog
import com.example.games.powergrid.ui.components.PowerGridSectionLabel
import com.example.games.powergrid.ui.theme.PowerGridTokens
import com.example.games.powergrid.viewmodel.PowerGridSessionViewModel
import com.example.games.powergrid.viewmodel.PowerGridUiState
import kotlinx.coroutines.delay

@Composable
fun PowerGridMatchScreen(
    uiState: PowerGridUiState,
    viewModel: PowerGridSessionViewModel,
    onBack: () -> Unit,
    onExitToHub: () -> Unit,
    soundEnabled: Boolean = true,
    onToggleSound: (() -> Unit)? = null,
    showRoomChat: Boolean = false,
    unreadChatCount: Int = 0,
    onOpenOnlineChat: (() -> Unit)? = null,
    isCurrentUserHost: Boolean = true,
    onTerminateHostMatch: (() -> Unit)? = null,
    onLeaveKeepOpen: (() -> Unit)? = null,
    nearbyState: NearbyConnectionUiState? = null,
    onReconnectNearby: (() -> Unit)? = null,
    animationsEnabled: Boolean = true,
) {
    val appStrings = LocalAppStrings.current
    val isPersian = appStrings.isPersian
    val strings = remember(isPersian) { PowerGridStrings(isPersian) }
    val haptics = rememberBoardHaptics()
    val systemMotionEnabled = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ValueAnimator.areAnimatorsEnabled() else true
    }
    val motionEnabled = animationsEnabled && systemMotionEnabled
    GameImmersiveFullscreenEffect()
    val state = uiState.matchState

    if (state == null) {
        Box(
            modifier = Modifier.fillMaxSize().background(PowerGridTokens.uiBackground),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = PowerGridTokens.accentGold, modifier = Modifier.size(42.dp))
                Text(
                    text = strings.t("No active grid.", "شبکه فعالی وجود ندارد."),
                    color = PowerGridTokens.uiTextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                )
                OutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(strings.back, fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val activeId = remember(state) { PowerGridBotAi.currentActorId(state) }
    val activePlayer = activeId?.let { state.playerById(it) }
    val viewerId = remember(state, uiState.isPassAndPlay, uiState.localPlayerId) {
        if (uiState.isPassAndPlay) {
            activeId?.takeIf { id -> state.playerById(id)?.isBot == false }
                ?: state.players.firstOrNull { !it.isBot }?.id
                ?: uiState.localPlayerId
        } else {
            uiState.localPlayerId
        }
    }
    val viewer = state.playerById(viewerId) ?: state.players.firstOrNull()
    val canControl = activePlayer != null && !activePlayer.isBot &&
        uiState.handoffPlayerName == null &&
        (uiState.isPassAndPlay || activeId == uiState.localPlayerId)
    val isGameOver = state.phase == PowerGridPhase.GAME_OVER

    var showMenu by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var showFuelDialog by remember { mutableStateOf(false) }
    var showEndDialog by remember { mutableStateOf(isGameOver) }
    var showDebugPanel by remember { mutableStateOf(false) }
    var debugInitialTab by remember { mutableStateOf("STATE") }
    val debugTabRequest by PowerGridDebug.panelTabRequest.collectAsStateWithLifecycle()
    val debugIssues by PowerGridDebug.issues.collectAsStateWithLifecycle()
    LaunchedEffect(debugTabRequest) {
        val requested = debugTabRequest ?: return@LaunchedEffect
        if (PowerGridDebug.isDebugBuild) {
            debugInitialTab = requested
            showDebugPanel = true
        }
        PowerGridDebug.clearPanelRequest()
    }
    var selectedPlantId by remember { mutableStateOf<String?>(null) }
    var selectedCityId by remember { mutableStateOf<String?>(null) }
    var startNewNetwork by remember { mutableStateOf(false) }
    var phaseBanner by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.round, state.step, state.phase, motionEnabled) {
        if (motionEnabled) {
            phaseBanner = "${strings.roundStep(state.round, state.step)} · ${strings.phaseLabel(state.phase)}"
            delay(1350L)
            phaseBanner = null
        } else {
            phaseBanner = null
        }
    }

    LaunchedEffect(state.phase, state.round, state.actionCounter) {
        if (state.phase != PowerGridPhase.BUILD_NETWORK) {
            selectedCityId = null
            startNewNetwork = false
        }
        if (state.phase != PowerGridPhase.AUCTION) selectedPlantId = null
        if (state.phase == PowerGridPhase.GAME_OVER) showEndDialog = true
    }
    LaunchedEffect(uiState.lastError, uiState.lastMessage) {
        if (uiState.lastError != null) {
            delay(4200L)
            viewModel.clearFeedback()
        } else if (uiState.lastMessage != null) {
            delay(2600L)
            viewModel.clearFeedback()
        }
    }
    LaunchedEffect(state.matchId) {
        showEndDialog = state.phase == PowerGridPhase.GAME_OVER
        selectedCityId = null
        selectedPlantId = null
        startNewNetwork = false
    }

    val previewOption: PowerGridBuildOption? = remember(
        state.actionCounter,
        state.phase,
        selectedCityId,
        startNewNetwork,
        viewerId,
    ) {
        if (state.phase == PowerGridPhase.BUILD_NETWORK && selectedCityId != null && viewer != null) {
            val normal = PowerGridNetwork.buildOption(state, viewer, selectedCityId!!, startNewNetwork = false)
            val newGrid = PowerGridNetwork.buildOption(state, viewer, selectedCityId!!, startNewNetwork = true)
            when {
                startNewNetwork -> newGrid
                normal.legal -> normal
                newGrid.legal && newGrid.newNetwork -> newGrid
                else -> normal
            }
        } else {
            null
        }
    }

    var disconnectClockMs by remember(uiState.disconnectedRecords) { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(uiState.disconnectedRecords) {
        if (uiState.disconnectedRecords.isEmpty()) return@LaunchedEffect
        while (true) {
            disconnectClockMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val disconnectedSeconds = remember(uiState.disconnectedRecords, disconnectClockMs) {
        uiState.disconnectedRecords.mapNotNull { (playerId, _) ->
            val remaining = PowerGridDisconnectSupport.disconnectRemainingSeconds(uiState.disconnectedRecords, playerId, disconnectClockMs)
            if (remaining == null) null else playerId to remaining
        }.toMap()
    }
    val modeLabel = when {
        uiState.isOnline -> strings.t("Online Cloud", "آنلاین ابری")
        uiState.isNearby -> strings.nearbySubtitle
        else -> strings.passAndPlaySubtitle
    }
    val phaseLabel = strings.phaseLabel(state.phase)
    val topCash = viewer?.money ?: 0
    val topCities = viewer?.cityCount ?: 0
    val accent = PowerGridTokens.accentGold

    BackHandler {
        if (isGameOver) onBack() else showLeaveConfirm = true
    }

    Box(modifier = Modifier.fillMaxSize().background(PowerGridTokens.uiBackground)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top HUD
            Surface(
                modifier = Modifier.fillMaxWidth().statusBarsPadding(),
                color = PowerGridTokens.uiSurface,
                border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                tonalElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GuildTopHudIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back,
                        onClick = {
                            haptics.cardTap()
                            if (isGameOver) onBack() else showLeaveConfirm = true
                        },
                        testTag = "powergrid_back_btn",
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "${strings.appTitle} · ${strings.map(state.map)}",
                            color = PowerGridTokens.uiTextPrimary,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = strings.roundStep(state.round, state.step),
                                color = PowerGridTokens.accentGold,
                                fontFamily = PowerGridTokens.monoFont(),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            AnimatedContent(
                                targetState = state.phase,
                                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
                                label = "powergrid_phase_chip",
                            ) { phase ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = PowerGridTokens.Copper.copy(alpha = 0.18f),
                                    border = BorderStroke(0.8.dp, PowerGridTokens.warningText.copy(alpha = 0.55f)),
                                ) {
                                    Text(
                                        text = strings.phaseLabel(phase),
                                        color = PowerGridTokens.warningText,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = strings.money(topCash),
                            color = PowerGridTokens.accentGold,
                            fontFamily = PowerGridTokens.monoFont(),
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                        )
                        Text(
                            text = strings.t("$topCities cities", "${strings.digits(topCities)} شهر"),
                            color = PowerGridTokens.uiTextMuted,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (showRoomChat && onOpenOnlineChat != null) {
                        GuildTopHudIconButton(
                            icon = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = strings.t("Room Chat", "گفتگوی اتاق"),
                            onClick = onOpenOnlineChat,
                            badgeText = if (unreadChatCount > 0) strings.digits(unreadChatCount) else null,
                            testTag = "powergrid_chat_btn",
                        )
                    }
                    if (PowerGridDebug.isDebugBuild) {
                        GuildTopHudIconButton(
                            icon = Icons.Default.BugReport,
                            contentDescription = strings.t("Debug Console", "کنسول دیباگ"),
                            onClick = {
                                haptics.cardTap()
                                PowerGridDebug.setEnabled(true)
                                debugInitialTab = "STATE"
                                showDebugPanel = true
                            },
                            badgeText = if (debugIssues.isNotEmpty()) "${debugIssues.size}" else null,
                            testTag = "powergrid_debug_btn",
                        )
                    }
                    GuildTopHudMenuButton(
                        onClick = {
                            haptics.cardTap()
                            showMenu = true
                        },
                    )
                }
            }

            if (PowerGridDebug.isDebugBuild && (uiState.debugAutoplayRunning || uiState.debugAutoplayStatus != null)) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("powergrid_debug_autoplay_banner"),
                    shape = RoundedCornerShape(12.dp),
                    color = PowerGridTokens.uiSurfaceAlt,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.debugAutoplayRunning) PowerGridTokens.GridGreenBright else PowerGridTokens.accentGold.copy(alpha = 0.65f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (uiState.debugAutoplayRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = PowerGridTokens.GridGreenBright,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.BugReport,
                                contentDescription = null,
                                tint = PowerGridTokens.accentGold,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = uiState.debugAutoplayStatus ?: strings.t("Debug Autoplay", "اجرای خودکار دیباگ"),
                            color = PowerGridTokens.uiTextPrimary,
                            fontFamily = PowerGridTokens.monoFont(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (uiState.debugAutoplayRunning) {
                            OutlinedButton(
                                onClick = { viewModel.stopDebugAutoplay() },
                                border = BorderStroke(1.dp, PowerGridTokens.dangerText),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("powergrid_debug_banner_stop_btn"),
                            ) {
                                Text(
                                    text = strings.t("Stop", "توقف"),
                                    color = PowerGridTokens.dangerText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = phaseBanner != null,
                enter = slideInVertically(initialOffsetY = { -it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut(),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp).testTag("powergrid_phase_banner"),
                    shape = RoundedCornerShape(12.dp),
                    color = PowerGridTokens.Copper.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, PowerGridTokens.accentGold.copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = phaseBanner.orEmpty(),
                        color = PowerGridTokens.accentGold,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }

            AnimatedVisibility(
                visible = uiState.lastError != null || uiState.lastMessage != null,
                enter = slideInVertically(initialOffsetY = { -it / 3 }) + fadeIn(),
                exit = fadeOut(),
            ) {
                val error = uiState.lastError
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp).testTag("powergrid_feedback_banner"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (error != null) PowerGridTokens.dangerText.copy(alpha = 0.18f) else PowerGridTokens.positiveText.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, if (error != null) PowerGridTokens.dangerText else PowerGridTokens.positiveText),
                ) {
                    Text(
                        text = error ?: uiState.lastMessage.orEmpty(),
                        color = if (error != null) PowerGridTokens.dangerText else PowerGridTokens.positiveText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }

            if (disconnectedSeconds.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = PowerGridTokens.Brass.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, PowerGridTokens.Brass.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = disconnectedSeconds.entries.joinToString(" · ") { (id, seconds) ->
                            "${state.playerById(id)?.name ?: id}: ${strings.reconnectGraceLabel} ${strings.digits(seconds)}s"
                        },
                        color = PowerGridTokens.accentGold,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            if (uiState.isNearby && nearbyState?.role == NearbyRole.GUEST && nearbyState.hostEndpointId == null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("powergrid_nearby_reconnect_banner"),
                    shape = RoundedCornerShape(12.dp),
                    color = PowerGridTokens.dangerText.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, PowerGridTokens.dangerText.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = appStrings.nearbyLostConnectionTitle,
                            tint = PowerGridTokens.dangerText,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = appStrings.nearbyLostConnectionTitle,
                                color = PowerGridTokens.uiTextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Text(
                                text = if (nearbyState.reconnecting) appStrings.searchingHostHint else appStrings.tapRejoinSeatHint,
                                color = PowerGridTokens.uiTextMuted,
                                fontSize = 9.sp,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onReconnectNearby?.invoke()
                            },
                            enabled = !nearbyState.reconnecting && onReconnectNearby != null,
                            border = BorderStroke(1.dp, PowerGridTokens.accentGold.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("powergrid_nearby_reconnect_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = PowerGridTokens.accentGold,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = " ${appStrings.nearbyReconnectBtn}",
                                color = PowerGridTokens.accentGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                }
            }

            // Responsive workspace
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                val wide = maxWidth >= 700.dp
                val boardBlock: @Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(PowerGridTokens.uiSurface)
                            .padding(3.dp),
                    ) {
                        val cityClickHandler: ((String) -> Unit)? =
                            if (state.phase == PowerGridPhase.BUILD_NETWORK && canControl) {
                                { cityId ->
                                    haptics.blockZoomIn()
                                    selectedCityId = cityId
                                    startNewNetwork = false
                                }
                            } else {
                                null
                            }
                        val embeddedResourceTrack: @Composable () -> Unit = {
                            PowerGridOnBoardResourceTrack(
                                state = state,
                                strings = strings,
                                activePlayer = activePlayer,
                                canControlFuelBuy = state.phase == PowerGridPhase.BUY_RESOURCES && canControl && activePlayer != null,
                                onConfirmPurchase = { purchases, marketChoice ->
                                    if (activePlayer != null) {
                                        viewModel.performAction(
                                            PowerGridAction.BuyResources(
                                                playerId = activePlayer.id,
                                                purchases = purchases,
                                                marketChoice = marketChoice,
                                            ),
                                        )
                                    }
                                },
                                onSkipBuy = {
                                    if (activePlayer != null) {
                                        viewModel.performAction(PowerGridAction.SkipBuy(activePlayer.id))
                                    }
                                },
                            )
                        }
                        if (state.map == PowerGridMap.GERMANY || state.map == PowerGridMap.USA) {
                            PowerGridGermanyBoardCanvas(
                                state = state,
                                strings = strings,
                                viewerPlayerId = viewerId,
                                selectedCityId = selectedCityId,
                                previewOption = previewOption,
                                animationsEnabled = motionEnabled,
                                onCityClick = cityClickHandler,
                                onBoardBottomContent = embeddedResourceTrack,
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                PowerGridBoardCanvas(
                                    state = state,
                                    strings = strings,
                                    viewerPlayerId = viewerId,
                                    selectedCityId = selectedCityId,
                                    previewOption = previewOption,
                                    animationsEnabled = motionEnabled,
                                    onCityClick = cityClickHandler,
                                )
                                embeddedResourceTrack()
                            }
                        }
                    }
                    // Quick-action build dock adjacent to the map so the confirm button and the
                    // route draw-in animation stay visible together on phone-width layouts.
                    if (state.phase == PowerGridPhase.BUILD_NETWORK && canControl && activePlayer != null &&
                        selectedCityId != null && previewOption != null
                    ) {
                        val option = previewOption
                        val requiresNewNetwork = option.newNetwork
                        val canBuild = option.legal && option.cost <= activePlayer.money &&
                            (!requiresNewNetwork || startNewNetwork)
                        val dockGraph = remember(state.map) { PowerGridMapGraph.forMap(state.map) }
                        val routeNames = remember(option) {
                            option.pathCityIds.mapNotNull { id -> dockGraph.cityById[id]?.name }
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .testTag("powergrid_city_dock"),
                            shape = RoundedCornerShape(14.dp),
                            color = PowerGridTokens.uiSurface,
                            border = BorderStroke(
                                1.dp,
                                if (option.legal) PowerGridTokens.GridGreenBright.copy(alpha = 0.55f) else PowerGridTokens.dangerText.copy(alpha = 0.5f),
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = "${option.cityName} · " + if (option.legal) {
                                                strings.money(option.cost)
                                            } else {
                                                strings.t("Unavailable", "ناموجود")
                                            },
                                            color = PowerGridTokens.uiTextPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (option.legal) {
                                                if (routeNames.size >= 2) routeNames.joinToString(" → ") else strings.inspectorPathLabel
                                            } else {
                                                option.reason ?: strings.t("Cannot build here.", "ساخت در اینجا ممکن نیست.")
                                            },
                                            color = if (option.legal) PowerGridTokens.warningText else PowerGridTokens.dangerText,
                                            fontSize = 9.sp,
                                            lineHeight = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            haptics.cardTap()
                                            selectedCityId = null
                                            startNewNetwork = false
                                        },
                                        modifier = Modifier.size(48.dp).testTag("powergrid_city_dock_close"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = strings.t("Close", "بستن"),
                                            tint = PowerGridTokens.uiTextMuted,
                                        )
                                    }
                                    if (option.legal) {
                                        BeveledLacquerCtaButton(
                                            onClick = {
                                                haptics.tilePlace()
                                                viewModel.performAction(
                                                    PowerGridAction.BuildCity(
                                                        playerId = activePlayer.id,
                                                        cityId = selectedCityId!!,
                                                        startNewNetwork = startNewNetwork,
                                                    ),
                                                )
                                                selectedCityId = null
                                                startNewNetwork = false
                                            },
                                            enabled = canBuild,
                                            cornerRadius = 12.dp,
                                            contentPaddingHorizontal = 10.dp,
                                            contentPaddingVertical = 8.dp,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .widthIn(min = 84.dp)
                                                .testTag("powergrid_city_dock_build_btn"),
                                        ) {
                                            Text(
                                                text = strings.buildHereLabel,
                                                color = PowerGridTokens.WarmIvory,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 10.5.sp,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                if (option.legal && requiresNewNetwork) {
                                    OutlinedButton(
                                        onClick = {
                                            haptics.cardTap()
                                            startNewNetwork = !startNewNetwork
                                        },
                                        border = BorderStroke(1.dp, PowerGridTokens.warningText.copy(alpha = 0.7f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("powergrid_city_dock_new_network"),
                                    ) {
                                        Text(
                                            text = if (startNewNetwork) "✓ ${strings.startNewGridLabel}" else strings.startNewGridLabel,
                                            color = PowerGridTokens.warningText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    PowerGridMapLegendPanel(strings = strings)
                    PowerGridFabledBanner(state = state, strings = strings)
                    PowerGridPlayerStrip(
                        state = state,
                        strings = strings,
                        viewerPlayerId = viewerId,
                        disconnectedRecords = disconnectedSeconds,
                    )
                    if (viewer != null) {
                        PowerGridNetworkSummary(state = state, player = viewer, strings = strings)
                    }
                }
                val controlsBlock: @Composable () -> Unit = {
                    PowerGridOperatingNotePanel(state = state, strings = strings)
                    when (state.phase) {
                        PowerGridPhase.AUCTION -> {
                            val discardPlayer = state.pendingDiscardPlayerId?.let { state.playerById(it) }
                            if (discardPlayer != null && canControl && discardPlayer.id == activeId) {
                                PowerGridPanelSurface(
                                    accent = PowerGridTokens.accentGold,
                                    modifier = Modifier.testTag("powergrid_discard_plant_panel"),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PowerGridSectionLabel(
                                            text = strings.t("Retire a Power Plant", "حذف یک نیروگاه"),
                                            trailing = discardPlayer.name,
                                        )
                                        Text(
                                            text = strings.t(
                                                "Plant limit exceeded. Pick one plant to discard (compatible fuel transfers automatically).",
                                                "سقف نیروگاه پر شد. یک نیروگاه را برای حذف انتخاب کنید (سوخت سازگار منتقل می‌شود).",
                                            ),
                                            color = PowerGridTokens.uiTextMuted,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        discardPlayer.plants.forEach { owned ->
                                            val spec = PowerGridPlantCatalog.plantById(owned.plantId)
                                            OutlinedButton(
                                                onClick = {
                                                    haptics.cardTap()
                                                    viewModel.performAction(PowerGridAction.DiscardPlant(discardPlayer.id, owned.plantId))
                                                },
                                                border = BorderStroke(1.dp, PowerGridTokens.dangerText.copy(alpha = 0.7f)),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("powergrid_discard_plant_${owned.plantId}"),
                                            ) {
                                                Text(
                                                    text = strings.t(
                                                        "Discard #${spec?.number ?: owned.plantId} (powers ${spec?.production ?: 0})",
                                                        "حذف نیروگاه #${spec?.number ?: owned.plantId} (توان ${spec?.production ?: 0})",
                                                    ),
                                                    color = PowerGridTokens.dangerText,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            PowerGridPlantMarketRow(
                                state = state,
                                strings = strings,
                                selectedPlantId = selectedPlantId,
                                onPlantClick = if (canControl && state.auction == null && state.pendingDiscardPlayerId == null && activeId != null) {
                                    { plantId ->
                                        haptics.tradeProposed()
                                        selectedPlantId = plantId
                                        viewModel.performAction(PowerGridAction.StartAuction(activeId, plantId))
                                    }
                                } else {
                                    null
                                },
                            )
                            PowerGridAuctionPanel(
                                state = state,
                                strings = strings,
                                canControlActivePlayer = canControl && state.pendingDiscardPlayerId == null,
                                onAction = viewModel::performAction,
                                animationsEnabled = motionEnabled,
                            )
                        }
                        PowerGridPhase.BUY_RESOURCES -> {
                            if (canControl && activePlayer != null) {
                                PowerGridPanelSurface(accent = PowerGridTokens.SkyBlue) {
                                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                        PowerGridSectionLabel(
                                            text = strings.fuelMarketTitle,
                                            trailing = activePlayer.name,
                                        )
                                        Text(
                                            text = strings.fuelMarketHint,
                                            color = PowerGridTokens.uiTextMuted,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    haptics.cardTap()
                                                    showFuelDialog = true
                                                },
                                                border = BorderStroke(1.1.dp, PowerGridTokens.SkyBlueBright.copy(alpha = 0.7f)),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("powergrid_open_fuel_btn"),
                                            ) {
                                                Text(strings.buyFuelLabel, color = PowerGridTokens.uiTextPrimary, fontWeight = FontWeight.Black)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    haptics.cardTap()
                                                    viewModel.performAction(PowerGridAction.SkipBuy(activePlayer.id))
                                                },
                                                border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("powergrid_skip_fuel_btn"),
                                            ) {
                                                Text(strings.skipLabel, color = PowerGridTokens.uiTextMuted, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            } else {
                                PowerGridWaitingPanel(activePlayer, strings, uiState.isBotThinking)
                            }
                        }
                        PowerGridPhase.BUILD_NETWORK -> {
                            if (canControl && activePlayer != null && viewer != null) {
                                PowerGridBuildPanel(
                                    state = state,
                                    player = activePlayer,
                                    strings = strings,
                                    selectedCityId = selectedCityId,
                                    previewOption = previewOption,
                                    startNewNetwork = startNewNetwork,
                                    onToggleNewNetwork = { startNewNetwork = !startNewNetwork },
                                    onSelectCity = { cityId ->
                                        selectedCityId = cityId
                                        startNewNetwork = false
                                    },
                                    onBuild = {
                                        if (selectedCityId != null) {
                                            viewModel.performAction(
                                                PowerGridAction.BuildCity(
                                                    playerId = activePlayer.id,
                                                    cityId = selectedCityId!!,
                                                    startNewNetwork = startNewNetwork,
                                                ),
                                            )
                                            selectedCityId = null
                                            startNewNetwork = false
                                        }
                                    },
                                    onEndTurn = {
                                        selectedCityId = null
                                        startNewNetwork = false
                                        viewModel.performAction(PowerGridAction.EndBuildTurn(activePlayer.id))
                                    },
                                )
                            } else {
                                PowerGridWaitingPanel(activePlayer, strings, uiState.isBotThinking)
                            }
                        }
                        PowerGridPhase.BUREAUCRACY -> {
                            if (canControl && activePlayer != null) {
                                PowerGridBureaucracyPanel(
                                    state = state,
                                    player = activePlayer,
                                    strings = strings,
                                    onCollect = { viewModel.performAction(PowerGridAction.ResolveBureaucracy(activePlayer.id)) },
                                    onProduce = { plantIds, fuelMix, poweredCitiesOverride ->
                                        viewModel.performAction(
                                            PowerGridAction.ProduceElectricity(
                                                playerId = activePlayer.id,
                                                activatedPlantIds = plantIds,
                                                fuelBurnByPlant = fuelMix,
                                                poweredCitiesOverride = poweredCitiesOverride,
                                            ),
                                        )
                                    },
                                    animationsEnabled = motionEnabled,
                                )
                            } else {
                                PowerGridWaitingPanel(activePlayer, strings, uiState.isBotThinking)
                            }
                        }
                        PowerGridPhase.GAME_OVER -> {
                            PowerGridPanelSurface(accent = PowerGridTokens.accentGold) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PowerGridSectionLabel(strings.finalStandingsTitle)
                                    Text(
                                        text = strings.t("Final scoring complete. Open the standings to see the champion.", "امتیازدهی نهایی کامل شد. برای دیدن قهرمان نتایج را باز کنید."),
                                        color = PowerGridTokens.uiTextMuted,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    OutlinedButton(
                                        onClick = { showEndDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("powergrid_open_standings_btn"),
                                    ) {
                                        Text(strings.finalStandingsTitle, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    if (viewer != null) {
                        val canUseTools = canControl && !isGameOver &&
                            (state.phase == PowerGridPhase.BUY_RESOURCES || state.phase == PowerGridPhase.BUILD_NETWORK)
                        PowerGridOwnPlantsPanel(
                            state = state,
                            player = viewer,
                            strings = strings,
                            canUseTools = canUseTools,
                            onAction = viewModel::performAction,
                        )
                    }
                    PowerGridLogPanel(state = state, strings = strings)
                }

                if (wide) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1.05f).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            boardBlock()
                        }
                        Column(
                            modifier = Modifier.weight(0.95f).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            controlsBlock()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        boardBlock()
                        controlsBlock()
                    }
                }
            }
        }

        if (showMenu) {
            GuildInGameMenuSheet(
                gameTitle = strings.appTitle,
                statusLabel = "${strings.roundStep(state.round, state.step)} · $phaseLabel",
                modeLabel = modeLabel,
                soundEnabled = soundEnabled,
                onToggleSound = { onToggleSound?.invoke() },
                onOpenRules = { showRules = true },
                onLeaveTable = {
                    showMenu = false
                    showLeaveConfirm = true
                },
                onDismiss = { showMenu = false },
                showRoomChat = showRoomChat,
                unreadChatCount = unreadChatCount,
                onOpenRoomChat = onOpenOnlineChat,
                gameActions = listOf(
                    GuildMenuActionItem(
                        id = "grid_log",
                        title = strings.logTitle,
                        subtitle = strings.t("Review the full auction, fuel and network history.", "تاریخ کامل مزایده، سوخت و شبکه را ببینید."),
                        icon = Icons.Default.History,
                        testTag = "powergrid_menu_log_btn",
                        onClick = {
                            showMenu = false
                            showLog = true
                        },
                    ),
                    GuildMenuActionItem(
                        id = "grid_map_rule",
                        title = strings.mapRuleLabel,
                        subtitle = "${strings.map(state.map)} · ${strings.mapSubtitle(state.map)}",
                        icon = Icons.Default.Info,
                        testTag = "powergrid_menu_map_rule_btn",
                        onClick = {
                            showMenu = false
                            showRules = true
                        },
                    ),
                ),
            )
        }
    }

    if (showRules) {
        PowerGridRulesDialog(
            isPersian = isPersian,
            onDismiss = { showRules = false },
            mapTitle = strings.map(state.map),
            mapRule = strings.mapSubtitle(state.map),
        )
    }
    if (showLog) {
        PowerGridLogDialog(state = state, strings = strings, onDismiss = { showLog = false })
    }
    if (showFuelDialog && activePlayer != null) {
        PowerGridFuelDialog(
            state = state,
            player = activePlayer,
            strings = strings,
            onConfirm = { purchases, marketChoice ->
                showFuelDialog = false
                viewModel.performAction(PowerGridAction.BuyResources(activePlayer.id, purchases, marketChoice))
            },
            onSkip = {
                showFuelDialog = false
                viewModel.performAction(PowerGridAction.SkipBuy(activePlayer.id))
            },
            onDismiss = { showFuelDialog = false },
        )
    }
    if (showEndDialog && isGameOver) {
        PowerGridEndGameDialog(
            state = state,
            strings = strings,
            onPlayAgain = {
                showEndDialog = false
                if (uiState.isPassAndPlay) viewModel.startPassAndPlayMatch() else onExitToHub()
            },
            onReturnToHub = {
                showEndDialog = false
                onExitToHub()
            },
            onDismiss = { showEndDialog = false },
        )
    }
    if (showLeaveConfirm) {
        val hostLeaving = (uiState.isOnline || uiState.isNearby) && isCurrentUserHost
        if (hostLeaving) {
            HostLeaveOrTerminateDialog(
                isPersian = isPersian,
                isOnline = uiState.isOnline,
                isLobby = false,
                onTerminateGame = {
                    showLeaveConfirm = false
                    onTerminateHostMatch?.invoke() ?: onExitToHub()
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
                title = strings.t("Leave Power Grid?", "شبکه برق را ترک می‌کنید؟"),
                body = if (uiState.isPassAndPlay) {
                    strings.t(
                        "Your match is auto-saved. Resume it any time from the GuildHall launcher.",
                        "مسابقه شما به‌طور خودکار ذخیره می‌شود و می‌توانید هر زمان از لانچر ادامه دهید.",
                    )
                } else {
                    strings.t(
                        "Your network will remain on the table. You can rejoin from the lobby if the room stays open.",
                        "شبکه شما روی میز باقی می‌ماند. اگر اتاق باز بماند می‌توانید دوباره بپیوندید.",
                    )
                },
                leaveLabel = strings.t("Leave Table", "ترک میز"),
                stayLabel = strings.t("Stay", "ماندن"),
                onLeave = {
                    showLeaveConfirm = false
                    onExitToHub()
                },
                onStay = { showLeaveConfirm = false },
            )
        }
    }

    if (uiState.handoffPlayerName != null) {
        PowerGridHandoffOverlay(
            playerName = uiState.handoffPlayerName!!,
            strings = strings,
            onContinue = viewModel::dismissHandoff,
        )
    }

    if (PowerGridDebug.isDebugBuild && showDebugPanel) {
        PowerGridDebugPanelDialog(
            uiState = uiState,
            viewModel = viewModel,
            initialTab = debugInitialTab,
            onClose = { showDebugPanel = false },
        )
    }
}

@Composable
private fun PowerGridWaitingPanel(
    activePlayer: com.example.games.powergrid.model.PowerGridPlayer?,
    strings: PowerGridStrings,
    botThinking: Boolean,
) {
    PowerGridPanelSurface(accent = PowerGridTokens.Brass) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (botThinking) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = PowerGridTokens.accentGold)
            } else {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = PowerGridTokens.accentGold, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (botThinking) strings.botThinking else strings.waitingFor,
                    color = PowerGridTokens.uiTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                )
                Text(
                    text = activePlayer?.name.orEmpty(),
                    color = PowerGridTokens.uiTextMuted,
                    fontSize = 10.sp,
                )
            }
        }
    }
}
