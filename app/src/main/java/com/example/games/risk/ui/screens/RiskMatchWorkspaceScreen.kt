package com.example.games.risk.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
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
import com.example.core.ui.GameImmersiveFullscreenEffect
import com.example.core.ui.GuildInGameMenuSheet
import com.example.core.ui.GuildMenuActionItem
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.core.ui.LeaveTableConfirmDialog
import com.example.core.ui.MatchRecoveryOverlay
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.components.RiskBattleAnimationEvent
import com.example.games.risk.ui.components.RiskBattleAnimationOverlay
import com.example.games.risk.ui.components.RiskCollapsibleHistoryLog
import com.example.games.risk.ui.components.RiskCommandersRosterSheet
import com.example.games.risk.ui.components.RiskObjectivesBoardSheet
import com.example.games.risk.ui.components.RiskPrivacyCurtainOverlay
import com.example.games.risk.ui.components.RiskReclaimSeatBanner
import com.example.games.risk.ui.components.RiskReconnectCountdownStrip
import com.example.games.risk.ui.components.RiskRewardRevealOverlay
import com.example.games.risk.ui.components.RiskRulesAndContinentsDialog
import com.example.games.risk.ui.components.RiskSecretMissionDialog
import com.example.games.risk.ui.components.RiskSideCommandDock
import com.example.games.risk.ui.components.RiskTopWarHud
import com.example.games.risk.ui.components.RiskVictoryCeremonyOverlay
import com.example.games.risk.ui.components.RiskWarCardsSheet
import com.example.games.risk.ui.components.RiskWorldMapCanvas
import com.example.games.risk.ui.riskFactionColor
import com.example.games.risk.viewmodel.RiskUiState
import com.example.hub.RoomChatModalSheet
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Full-screen edge-to-edge Risk: Global Conquest Landscape Match Workspace.
 * Automatically locks to comfortable horizontal landscape while in an active match (restoring
 * normal orientation upon exit), featuring:
 * - Slim single-row Top War HUD with safe-area & cutout insets
 * - Full-bleed Classic Vintage Risk Parchment World Map with live on-map Attack & Defense FX
 * - Collapsible Right-Hand Tactical Command Dock with edge pull-tab toggle & auto-expand on combat/occupy
 * - Non-blocking Tumbling Dice Duel Card & expandable War Chronicle overlay drawer
 */
@Composable
fun RiskMatchWorkspaceScreen(
    uiState: RiskUiState,
    soundEnabled: Boolean,
    roomChatState: RoomChatUiState,
    canHostKickPlayers: Boolean = false,
    onToggleSound: () -> Unit,
    onTerritoryTapped: (String) -> Unit,
    onSetDeployBatch: (Int) -> Unit,
    onUndoLastReinforce: () -> Unit,
    onUndoAllReinforce: () -> Unit,
    onConfirmReinforce: () -> Unit,
    onDismissBattleAnimation: () -> Unit,
    onSelectAttackDice: (Int) -> Unit,
    onRollAttack: () -> Unit,
    onAutoBlitz: (Int) -> Unit,
    onAutoBlitzWithRounds: (stopAtArmies: Int, maxRounds: Int?) -> Unit = { stopAt, _ -> onAutoBlitz(stopAt) },
    onConfirmOccupy: (Int) -> Unit,
    onEndAttack: () -> Unit,
    onConfirmFortify: (Int) -> Unit,
    onSkipFortify: () -> Unit,
    onToggleCardSelection: (String) -> Unit,
    onAutoPickCardSet: () -> Unit,
    onConfirmTradeCards: () -> Unit,
    onSetCardsSheetOpen: (Boolean) -> Unit,
    onSetMissionDialogOpen: (Boolean) -> Unit,
    onSetObjectivesSheetOpen: (Boolean) -> Unit = {},
    onClaimObjective: (String) -> Unit = {},
    onDismissRevealedObjective: () -> Unit = {},
    onSkipStartingManeuver: () -> Unit = {},
    onSetRulesDialogOpen: (Boolean) -> Unit,
    onSetCommandersSheetOpen: (Boolean) -> Unit = {},
    onKickPlayerToBot: (String) -> Unit = {},
    onReclaimLocalSeat: () -> Unit = {},
    onToggleBattleLog: () -> Unit,
    onToggleMapAutoZoom: () -> Unit = {},
    onToggleOtherPlayersDiceRolls: () -> Unit = {},
    onToggleMapFlagsLayer: () -> Unit = {},
    onRevealPrivacyCurtain: () -> Unit,
    onClearSelection: () -> Unit,
    onSendRoomChat: (String) -> Unit,
    onSetRoomChatOpen: (Boolean) -> Unit,
    onClearRoomChatError: () -> Unit,
    onRematchPassAndPlay: () -> Unit,
    nearbyState: NearbyConnectionUiState = NearbyConnectionUiState(),
    onReconnectNearby: () -> Unit = {},
    friendUids: Set<String> = emptySet(),
    pendingFriendUids: Set<String> = emptySet(),
    blockedUids: Set<String> = emptySet(),
    onSendFriendRequest: (uid: String, name: String, avatarId: Int) -> Unit = { _, _, _ -> },
    onViewPlayerProfile: (String) -> Unit = {},
    savedLocalMatch: SavedLocalMatchSummary? = uiState.savedLocalMatch,
    isReconnectingOnline: Boolean = false,
    onResumeSavedMatch: () -> Unit = {},
    onRestartLocalMatch: () -> Unit = onRematchPassAndPlay,
    onExitToHub: () -> Unit,
    onTerminateMatchAsHost: () -> Unit = onExitToHub,
) {
    // Engage immersive sticky full-screen (hiding Android status & navigation bars) while in match
    GameImmersiveFullscreenEffect()

    val context = LocalContext.current
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { RiskStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    val state = uiState.gameState
    // The live-map preparation dock owns the right edge until the draft completes.
    val isPreparationActive = uiState.activePreparation != null
    var showExitConfirm by remember { mutableStateOf(false) }
    var showMatchMenu by rememberSaveable { mutableStateOf(false) }

    // Auto-lock Risk match to horizontal landscape; cleanly restore when leaving match workspace
    DisposableEffect(context) {
        val activity = context.findActivity()
        val previousOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            activity?.requestedOrientation = previousOrientation
        }
    }

    BackHandler {
        when {
            showMatchMenu -> showMatchMenu = false
            state == null || state.phaseEnum() == RiskPhase.GAME_OVER -> onExitToHub()
            else -> showExitConfirm = true
        }
    }

    if (state == null) {
        val riskTitle = remember(strings.isPersian) {
            GameCatalog.gameById(GameCatalog.RISK_ID)?.title(strings.isPersian) ?: "Risk: Global Conquest"
        }
        MatchRecoveryOverlay(
            gameId = GameCatalog.RISK_ID,
            gameTitle = riskTitle,
            savedLocalMatch = savedLocalMatch,
            isReconnectingOnline = isReconnectingOnline,
            isPersian = strings.isPersian,
            onResumeSavedMatch = onResumeSavedMatch,
            onRestartNewMatch = onRestartLocalMatch,
            onExitToHub = onExitToHub,
        )
        return
    }

    val currentOnlineUid = remember { runCatching { Firebase.auth.currentUser?.uid }.getOrNull() }
    val isOnlineMatch = state.modeEnum() == GameMode.ONLINE && uiState.activeOnlineRoomCode != null
    val activePlayer = state.activePlayer()
    val viewingPlayer = state.playerById(uiState.viewingPlayerId) ?: activePlayer
    val phase = state.phaseEnum()

    val canLocalAct = activePlayer != null &&
        !activePlayer.isBot &&
        uiState.privacyCurtainForPlayerId == null &&
        when (state.modeEnum()) {
            GameMode.PASS_AND_PLAY -> true
            GameMode.NEARBY_LOCAL -> activePlayer.id == uiState.localPlayerId
            GameMode.ONLINE -> activePlayer.id == currentOnlineUid
        }

    var isCommandDockExpanded by rememberSaveable { mutableStateOf(true) }
    // Two-stage combat choreography: 3D dice tumble & show values in center FIRST while the map
    // remains on the pre-battle snapshot, then hand off to resolvedMapBattleEvent once the dice
    // simulation finishes so the map updates to the battle outcome alongside cannon & shield FX.
    var resolvedMapBattleEvent by remember(state.sessionId) { mutableStateOf<RiskBattleAnimationEvent?>(null) }
    // Last battle event observed from state. Kept so an event that is cleared before the center dice
    // overlay hands it off (e.g. onAppForegrounded -> dismissBattleAnimation, or any external
    // dismissal) can still drive the on-map cannon/shield resolution instead of vanishing.
    var lastActiveBattleEvent by remember(state.sessionId) { mutableStateOf<RiskBattleAnimationEvent?>(null) }

    val activeBattle = uiState.activeBattleAnimation
    val isLocalAttackersBattle = activeBattle != null && when (state.modeEnum()) {
        GameMode.PASS_AND_PLAY -> state.playerById(activeBattle.report.attackerId)?.isBot == false
        GameMode.NEARBY_LOCAL -> activeBattle.report.attackerId == uiState.localPlayerId
        GameMode.ONLINE -> activeBattle.report.attackerId == currentOnlineUid
    }
    val shouldShowDiceOverlay = activeBattle != null &&
        (isLocalAttackersBattle || uiState.showOtherPlayersDiceRolls)
    // Latched dice event: once the center overlay starts tumbling it must be allowed to finish its
    // stage-1 choreography and hand off to the map, even if the ViewModel clears the state-driven
    // activeBattleAnimation mid-roll (turn handoff, bot pacing, ON_RESUME dismissal, prep handoff).
    var latchedDiceBattleEvent by remember(state.sessionId) { mutableStateOf<RiskBattleAnimationEvent?>(null) }

    LaunchedEffect(activeBattle?.eventId, shouldShowDiceOverlay) {
        val current = activeBattle
        if (current != null) {
            lastActiveBattleEvent = current
            if (shouldShowDiceOverlay) {
                latchedDiceBattleEvent = current
            } else {
                // Rival dice display is off: skip the center tray and go straight to the map salvo.
                latchedDiceBattleEvent = null
                resolvedMapBattleEvent = current
                onDismissBattleAnimation()
            }
        } else if (latchedDiceBattleEvent == null) {
            // State-driven event vanished before the overlay ever started: promote the last seen
            // event so the map attack animation still plays for its full choreography.
            val orphaned = lastActiveBattleEvent
            if (orphaned != null && resolvedMapBattleEvent?.eventId != orphaned.eventId) {
                resolvedMapBattleEvent = orphaned
            }
        }
    }

    val diceBattleEvent = if (shouldShowDiceOverlay) activeBattle else latchedDiceBattleEvent
    val pendingDiceBattleEvent = diceBattleEvent?.takeIf {
        resolvedMapBattleEvent?.eventId != it.eventId
    }
    val isDiceSimulationPending = pendingDiceBattleEvent != null

    val displayState = pendingDiceBattleEvent?.preBattleState ?: state
    val displayPhase = displayState.phaseEnum()
    val displayActivePlayer = displayState.activePlayer()
    val displayViewingPlayer = displayState.playerById(uiState.viewingPlayerId) ?: displayActivePlayer
    val displayUiState = if (pendingDiceBattleEvent != null) {
        uiState.copy(
            gameState = displayState,
            selectedOriginId = pendingDiceBattleEvent.report.fromTerritoryId,
            selectedTargetId = pendingDiceBattleEvent.report.toTerritoryId,
            lastConqueredTerritoryId = null,
        )
    } else {
        uiState
    }

    // Auto-expand the side command dock whenever tactical input is immediately needed
    LaunchedEffect(displayPhase, displayUiState.selectedTargetId, displayActivePlayer?.cards?.size, displayState.troopLimitPerPlayer) {
        val mustTrade = displayActivePlayer != null && RiskEngine.mustForceCardTrade(displayState, displayActivePlayer)
        if (displayPhase == RiskPhase.OCCUPY || displayPhase == RiskPhase.SETUP_CAPITALS || displayPhase == RiskPhase.PLACE_AIRFIELD || displayUiState.selectedTargetId != null || mustTrade) {
            isCommandDockExpanded = true
        }
    }

    val prepActiveHumanId = uiState.activePreparation?.let { prep ->
        prep.activePickerSeatId?.takeIf { id -> state.playerById(id)?.isBot == false }
    }
    val prepSelfSeatId = uiState.activePreparation
        ?.takeIf { it.mode == GameMode.PASS_AND_PLAY.name }
        ?.passAndPlaySelfSeatId()
    val singleHumanId = remember(state.players) {
        val activeHumans = state.players.filter { !it.isBot && !it.isEliminated }
        if (activeHumans.size == 1) activeHumans.first().id else null
    }
    val localSeatId = when (state.modeEnum()) {
        GameMode.ONLINE -> currentOnlineUid
        GameMode.NEARBY_LOCAL -> uiState.localPlayerId
        GameMode.PASS_AND_PLAY -> prepSelfSeatId
            ?: prepActiveHumanId
            ?: uiState.viewingPlayerId?.takeIf { id -> state.playerById(id)?.isBot == false }
            ?: singleHumanId
            ?: activePlayer?.id
    }
    val localHumanPlayerId = when (state.modeEnum()) {
        GameMode.PASS_AND_PLAY -> prepSelfSeatId
            ?: prepActiveHumanId
            ?: singleHumanId
            ?: viewingPlayer?.takeIf { !it.isBot }?.id
        else -> localSeatId?.takeIf { id -> state.playerById(id)?.isBot == false }
    }
    val hudViewingPlayer = localHumanPlayerId?.let { state.playerById(it) } ?: displayViewingPlayer
    // In pass-and-play the HUD follows the active human picker (or the commander who just picked
    // and locked a color) so the chosen color stays visible through the draft and at launch.
    val preferSelfHud = isPreparationActive ||
        (state.modeEnum() == GameMode.PASS_AND_PLAY && singleHumanId != null)
    val localSeat = state.playerById(localSeatId)
    val localSeatNeedsReclaim = state.modeEnum() != GameMode.PASS_AND_PLAY &&
        localSeat != null &&
        !localSeat.isEliminated &&
        localSeat.isBot &&
        (localSeat.originalHumanSeat || localSeat.replacedByBotReason != null)
    val hostSeatId = when (state.modeEnum()) {
        GameMode.ONLINE -> uiState.activeOnlineHostUid
        GameMode.NEARBY_LOCAL -> state.players.firstOrNull()?.id
        GameMode.PASS_AND_PLAY -> state.players.firstOrNull()?.id
    }
    val disconnectedPlayers = remember(state.players) {
        state.players.filter { !it.isEliminated && !it.isBot && it.disconnectedAtEpochMs != null }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("risk_match_workspace"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Slim Single-Row Landscape Top War HUD
            RiskTopWarHud(
                state = displayState,
                strings = strings,
                viewingPlayer = hudViewingPlayer,
                soundEnabled = soundEnabled,
                isOnlineMatch = isOnlineMatch,
                unreadChatCount = roomChatState.unreadCount,
                compactLandscape = true,
                isBattleLogExpanded = uiState.showBattleLogSheet,
                showOtherPlayersDiceRolls = uiState.showOtherPlayersDiceRolls,
                onToggleOtherPlayersDiceRolls = onToggleOtherPlayersDiceRolls,
                onToggleSound = onToggleSound,
                onOpenCards = { onSetCardsSheetOpen(true) },
                onOpenMission = { onSetMissionDialogOpen(true) },
                onOpenRules = { onSetRulesDialogOpen(true) },
                onOpenBattleLog = onToggleBattleLog,
                onOpenRoomChat = { onSetRoomChatOpen(true) },
                onOpenCommanders = { onSetCommandersSheetOpen(true) },
                onOpenObjectives = { onSetObjectivesSheetOpen(true) },
                onOpenMatchMenu = { showMatchMenu = true },
                headerPlayerOverride = if (preferSelfHud) {
                    hudViewingPlayer ?: displayActivePlayer
                } else {
                    null
                },
                onExitMatch = {
                    if (displayPhase == RiskPhase.GAME_OVER) {
                        onExitToHub()
                    } else {
                        showExitConfirm = true
                    }
                },
            )

            // 2. Main Horizontal War Table: Full-Height World Map + Collapsible Right Command Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    RiskWorldMapCanvas(
                        state = displayState,
                        strings = strings,
                        selectedOriginId = displayUiState.selectedOriginId,
                        selectedTargetId = displayUiState.selectedTargetId,
                        lastConqueredTerritoryId = displayUiState.lastConqueredTerritoryId,
                        activeBattleAnimation = resolvedMapBattleEvent,
                        activeTerritoryCharge = displayUiState.activeTerritoryCharge,
                        activeEnemyTurnCharges = displayUiState.activeEnemyTurnCharges,
                        autoZoomEnabled = uiState.mapAutoZoomEnabled,
                        onToggleAutoZoom = onToggleMapAutoZoom,
                        showOtherPlayersDiceRolls = uiState.showOtherPlayersDiceRolls,
                        onToggleOtherPlayersDiceRolls = onToggleOtherPlayersDiceRolls,
                        showOwnerFlagsLayer = uiState.showOwnerFlagsLayer,
                        onToggleOwnerFlagsLayer = onToggleMapFlagsLayer,
                        onTerritoryTapped = onTerritoryTapped,
                        highlightPlayerId = hudViewingPlayer?.id,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Expandable War Chronicle Overlay Drawer (only takes screen space when opened!)
                    if (uiState.showBattleLogSheet) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 12.dp, vertical = 44.dp)
                                .widthIn(max = 460.dp)
                                .fillMaxWidth(),
                        ) {
                            RiskCollapsibleHistoryLog(
                                entries = state.battleLog,
                                expanded = true,
                                strings = strings,
                                onToggleExpanded = onToggleBattleLog,
                            )
                        }
                    }

                    // Live 1:30 Reconnect Countdown Strip when any human commander is temporarily disconnected
                    if (disconnectedPlayers.isNotEmpty() && phase != RiskPhase.GAME_OVER) {
                        RiskReconnectCountdownStrip(
                            disconnectedPlayers = disconnectedPlayers,
                            strings = strings,
                            onOpenRoster = { onSetCommandersSheetOpen(true) },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 42.dp),
                        )
                    }

                    // Returning human commander seat-reclaim banner (when a Bot took over their seat)
                    if (localSeatNeedsReclaim && phase != RiskPhase.GAME_OVER) {
                        RiskReclaimSeatBanner(
                            strings = strings,
                            onReclaimSeat = onReclaimLocalSeat,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }

                    // Nearby Local Wi-Fi/BT Guest Disconnected Reconnect Banner (reclaims exact seat)
                    val showNearbyGuestReconnect = state.modeEnum() == GameMode.NEARBY_LOCAL &&
                        nearbyState.role == NearbyRole.GUEST &&
                        nearbyState.hostEndpointId == null &&
                        phase != RiskPhase.GAME_OVER
                    if (showNearbyGuestReconnect) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MahoganyInk.copy(alpha = 0.95f),
                            border = BorderStroke(1.5.dp, BurnishedGoldBright),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 12.dp, vertical = 44.dp)
                                .widthIn(max = 460.dp)
                                .testTag("risk_nearby_reconnect_banner"),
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
                                        text = if (nearbyState.reconnecting) strings.nearbyReconnectingLabel else strings.nearbyLostConnectionSubtitle,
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
                                    modifier = Modifier.testTag("risk_nearby_reconnect_btn"),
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

                    // Center-of-Board 3D Tumbling Dice Overlay: tumbles & reveals rolled dice values FIRST,
                    // then hands off to RiskWorldMapCanvas to reveal the battle outcome with cannons & shields.
                    RiskBattleAnimationOverlay(
                        event = diceBattleEvent,
                        strings = strings,
                        onDiceResolved = { resolved -> resolvedMapBattleEvent = resolved },
                        onDismiss = {
                            latchedDiceBattleEvent = null
                            onDismissBattleAnimation()
                        },
                        modifier = Modifier.align(Alignment.Center),
                    )

                    // Gilded Edge Pull-Tab to re-open the Right Command Dock when collapsed
                    if (!isCommandDockExpanded && displayPhase != RiskPhase.GAME_OVER && !isPreparationActive) {
                        val indicatorColor = (hudViewingPlayer ?: displayActivePlayer)
                            ?.let { riskFactionColor(it.colorIndex) } ?: BurnishedGold
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                isCommandDockExpanded = true
                            },
                            shape = RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp),
                            color = MahoganyInk.copy(alpha = 0.92f),
                            border = BorderStroke(1.4.dp, BurnishedGoldBright),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .offset(y = (-56).dp)
                                .displayCutoutPadding()
                                .navigationBarsPadding()
                                .testTag("risk_dock_expand_btn"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (displayPhase == RiskPhase.ATTACK) LacquerRed else indicatorColor),
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronLeft,
                                    contentDescription = if (strings.isPersian) "باز کردن پنل فرماندهی" else "Expand Command Dock",
                                    tint = IvoryCardSurface,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }

                // Collapsible Right-Hand Tactical Command Dock
                if (displayPhase != RiskPhase.GAME_OVER && !isPreparationActive) {
                    AnimatedVisibility(
                        visible = isCommandDockExpanded,
                        enter = slideInHorizontally(
                            initialOffsetX = { it },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ) + expandHorizontally(expandFrom = Alignment.End),
                        exit = slideOutHorizontally(
                            targetOffsetX = { it },
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        ) + shrinkHorizontally(shrinkTowards = Alignment.End),
                    ) {
                        RiskSideCommandDock(
                            uiState = displayUiState,
                            state = displayState,
                            strings = strings,
                            canLocalAct = canLocalAct && !isDiceSimulationPending,
                            onCollapseDock = {
                                haptics.cardTap()
                                isCommandDockExpanded = false
                            },
                            onSetDeployBatch = onSetDeployBatch,
                            onUndoLastReinforce = onUndoLastReinforce,
                            onUndoAllReinforce = onUndoAllReinforce,
                            onConfirmReinforce = onConfirmReinforce,
                            onOpenCards = { onSetCardsSheetOpen(true) },
                            onSelectAttackDice = onSelectAttackDice,
                            onRollAttack = onRollAttack,
                            onAutoBlitz = onAutoBlitz,
                            onAutoBlitzWithRounds = onAutoBlitzWithRounds,
                            onConfirmOccupy = onConfirmOccupy,
                            onEndAttack = onEndAttack,
                            onConfirmFortify = onConfirmFortify,
                            onSkipFortify = onSkipFortify,
                            onClearSelection = onClearSelection,
                            onOpenObjectives = { onSetObjectivesSheetOpen(true) },
                            onSkipStartingManeuver = onSkipStartingManeuver,
                        )
                    }
                }
            }
        }

        // Pass-and-Play Privacy Curtain
        val curtainPlayer = uiState.privacyCurtainForPlayerId?.let { state.playerById(it) }
        if (curtainPlayer != null && displayPhase != RiskPhase.GAME_OVER) {
            RiskPrivacyCurtainOverlay(
                player = curtainPlayer,
                strings = strings,
                onReveal = onRevealPrivacyCurtain,
            )
        }

        // Hidden Reward 3D Card-Flip Reveal Overlay (Revised Edition 2008)
        val revealedObj = uiState.newlyRevealedObjective
        if (revealedObj != null && state.isRevisedMode() && displayPhase != RiskPhase.GAME_OVER && curtainPlayer == null) {
            RiskRewardRevealOverlay(
                state = state,
                objective = revealedObj,
                strings = strings,
                onDismiss = onDismissRevealedObjective,
            )
        }

        // Global Victory Ceremony Overlay (waits until decisive dice simulation finishes)
        if (displayPhase == RiskPhase.GAME_OVER) {
            RiskVictoryCeremonyOverlay(
                state = state,
                strings = strings,
                canRematch = state.modeEnum() == GameMode.PASS_AND_PLAY,
                onRematch = onRematchPassAndPlay,
                onExitToHub = onExitToHub,
            )
        }
    }

    // War Cards Trade Drawer (Classic 3-card sets OR Revised 2★–10★ Star Cards)
    if (uiState.showCardsSheet && viewingPlayer != null) {
        val canTrade = canLocalAct && (phase == RiskPhase.REINFORCE || (!state.isRevisedMode() && phase == RiskPhase.ATTACK && viewingPlayer.cards.size >= 6))
        RiskWarCardsSheet(
            state = state,
            player = viewingPlayer,
            selectedCardIds = uiState.selectedCardIds,
            strings = strings,
            canTradeNow = canTrade,
            onToggleCard = onToggleCardSelection,
            onAutoPickSet = onAutoPickCardSet,
            onConfirmTrade = onConfirmTradeCards,
            onDismiss = { onSetCardsSheetOpen(false) },
        )
    }

    // Command Room Objectives & Hidden Rewards Sheet (Revised Edition 2008)
    val objectivesViewer = localHumanPlayerId?.let { state.playerById(it) } ?: viewingPlayer
    if (uiState.showObjectivesSheet && objectivesViewer != null && state.isRevisedMode()) {
        RiskObjectivesBoardSheet(
            state = state,
            viewingPlayer = objectivesViewer,
            canLocalAct = canLocalAct,
            strings = strings,
            onClaimObjective = onClaimObjective,
            onDismiss = { onSetObjectivesSheetOpen(false) },
        )
    }

    // Secret Mission Dossier Dialog
    if (uiState.showMissionDialog && viewingPlayer != null) {
        RiskSecretMissionDialog(
            state = state,
            player = viewingPlayer,
            strings = strings,
            onDismiss = { onSetMissionDialogOpen(false) },
        )
    }

    // Continent Bonuses & Field Manual Rules Dialog
    if (uiState.showRulesDialog) {
        RiskRulesAndContinentsDialog(
            strings = strings,
            onDismiss = { onSetRulesDialogOpen(false) },
        )
    }

    // Commanders Roster Sheet (live 1:30 reconnect countdowns, Host Kick-to-Bot, Seat Reclaim, & Online Add Friend)
    if (uiState.showCommandersSheet) {
        RiskCommandersRosterSheet(
            state = state,
            strings = strings,
            localPlayerId = localHumanPlayerId ?: localSeatId,
            hostPlayerId = hostSeatId,
            canHostKick = canHostKickPlayers,
            isOnlineMatch = state.modeEnum() == GameMode.ONLINE,
            friendUids = friendUids,
            pendingFriendUids = pendingFriendUids,
            blockedUids = blockedUids,
            onSendFriendRequest = onSendFriendRequest,
            onViewPlayerProfile = onViewPlayerProfile,
            onKickPlayerToBot = onKickPlayerToBot,
            onReclaimLocalSeat = onReclaimLocalSeat,
            onDismiss = { onSetCommandersSheetOpen(false) },
        )
    }

    // Online Room Chat Modal Sheet
    val onlineCode = uiState.activeOnlineRoomCode
    if (state.modeEnum() == GameMode.ONLINE && roomChatState.isChatOpen && onlineCode != null) {
        RoomChatModalSheet(
            roomCode = onlineCode,
            currentUid = currentOnlineUid ?: "",
            chatState = roomChatState,
            onSendMessage = onSendRoomChat,
            onClearError = onClearRoomChatError,
            onDismiss = { onSetRoomChatOpen(false) },
        )
    }

    if (showMatchMenu) {
        val riskTitle = remember(strings.isPersian) {
            GameCatalog.gameById(GameCatalog.RISK_ID)?.title(strings.isPersian) ?: "Risk: Global Conquest"
        }
        val modeLabel = when (state.modeEnum()) {
            GameMode.PASS_AND_PLAY -> appStrings.modeLabelPassAndPlay
            GameMode.NEARBY_LOCAL -> appStrings.modeLabelNearbyLocal
            GameMode.ONLINE -> appStrings.modeLabelOnline
        }
        val riskTools = buildList {
            add(
                GuildMenuActionItem(
                    id = "risk_cards",
                    title = strings.cardsLabel,
                    subtitle = if (strings.isPersian) "کارت‌های نبرد و تعویض ست" else "Territory cards & set trade-in",
                    icon = Icons.Default.Style,
                    badgeText = strings.digits(hudViewingPlayer?.cards?.size ?: 0),
                    accent = BurnishedGold,
                    onClick = { onSetCardsSheetOpen(true) },
                ),
            )
            if (state.isRevisedMode()) {
                add(
                    GuildMenuActionItem(
                        id = "risk_objectives",
                        title = strings.objectivesLabel,
                        subtitle = if (strings.isPersian) "مأموریت‌های تاکتیکی و پیشرفت" else "Revised tactical objectives board",
                        icon = Icons.Default.EmojiEvents,
                        accent = ImperialJade,
                        onClick = { onSetObjectivesSheetOpen(true) },
                    ),
                )
            } else if (state.victoryModeEnum() == RiskVictoryMode.SECRET_MISSIONS) {
                add(
                    GuildMenuActionItem(
                        id = "risk_mission",
                        title = strings.missionLabel,
                        subtitle = if (strings.isPersian) "پرونده مأموریت محرمانه" else "View secret mission dossier",
                        icon = Icons.Default.MilitaryTech,
                        accent = BurnishedGold,
                        onClick = { onSetMissionDialogOpen(true) },
                    ),
                )
            }
            add(
                GuildMenuActionItem(
                    id = "risk_commanders",
                    title = strings.commandersRosterBtn,
                    subtitle = if (strings.isPersian) "فهرست فرماندهان، اتصال و ربات‌ها" else "Commanders roster & standings",
                    icon = Icons.Default.Groups,
                    badgeText = strings.digits(state.players.count { !it.isEliminated }),
                    accent = BurnishedGold,
                    onClick = { onSetCommandersSheetOpen(true) },
                ),
            )
            add(
                GuildMenuActionItem(
                    id = "risk_battle_log",
                    title = strings.battleLogLabel,
                    subtitle = if (strings.isPersian) "تاریخچه نبردها و فتوحات" else "Expand or hide war chronicle log",
                    icon = Icons.Default.History,
                    badgeText = strings.digits(state.battleLog.size),
                    accent = BurnishedGold,
                    onClick = onToggleBattleLog,
                ),
            )
            add(
                GuildMenuActionItem(
                    id = "risk_rival_dice",
                    title = if (strings.isPersian) "نمایش تاس سایر بازیکنان" else "Show Rival Dice Rolls",
                    subtitle = if (strings.isPersian) "انیمیشن نبرد ربات‌ها و رقبا" else "Watch animated combat dice for bots & rivals",
                    icon = Icons.Default.Casino,
                    accent = if (uiState.showOtherPlayersDiceRolls) ImperialJade else BurnishedGold,
                    isToggle = true,
                    checked = uiState.showOtherPlayersDiceRolls,
                    onClick = onToggleOtherPlayersDiceRolls,
                ),
            )
        }
        GuildInGameMenuSheet(
            gameTitle = riskTitle,
            statusLabel = "${strings.turnLabel} ${strings.digits(state.turnNumber)} · ${strings.phaseLabel(state.phaseEnum())}",
            modeLabel = modeLabel,
            soundEnabled = soundEnabled,
            onToggleSound = onToggleSound,
            onOpenRules = { onSetRulesDialogOpen(true) },
            onLeaveTable = {
                if (displayPhase == RiskPhase.GAME_OVER) onExitToHub() else showExitConfirm = true
            },
            onDismiss = { showMatchMenu = false },
            showRoomChat = isOnlineMatch,
            unreadChatCount = roomChatState.unreadCount,
            onOpenRoomChat = { onSetRoomChatOpen(true) },
            gameActions = riskTools,
        )
    }

    if (showExitConfirm) {
        val isOnlineHost = state.modeEnum() == GameMode.ONLINE &&
            !uiState.activeOnlineHostUid.isNullOrBlank() &&
            uiState.activeOnlineHostUid == currentOnlineUid &&
            phase != RiskPhase.GAME_OVER
        val isNearbyHost = state.modeEnum() == GameMode.NEARBY_LOCAL &&
            nearbyState.role == NearbyRole.HOST &&
            phase != RiskPhase.GAME_OVER

        when {
            isOnlineHost -> HostLeaveOrTerminateDialog(
                isPersian = appStrings.isPersian,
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
                isPersian = appStrings.isPersian,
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
                        showExitConfirm = false
                        onExitToHub()
                    },
                    onStay = { showExitConfirm = false },
                    restartLabel = if (isLocalResumable) {
                        if (appStrings.isPersian) "شروع مجدد بازی" else "Restart Match"
                    } else null,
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
