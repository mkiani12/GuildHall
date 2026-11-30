package com.example.games.risk.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.core.i18n.LocalAppStrings
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.viewmodel.RoomChatUiState
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.components.RiskBattleAnimationOverlay
import com.example.games.risk.ui.components.RiskBottomCommandDock
import com.example.games.risk.ui.components.RiskCollapsibleHistoryLog
import com.example.games.risk.ui.components.RiskPrivacyCurtainOverlay
import com.example.games.risk.ui.components.RiskRulesAndContinentsDialog
import com.example.games.risk.ui.components.RiskSecretMissionDialog
import com.example.games.risk.ui.components.RiskTopWarHud
import com.example.games.risk.ui.components.RiskVictoryCeremonyOverlay
import com.example.games.risk.ui.components.RiskWarCardsSheet
import com.example.games.risk.ui.components.RiskWorldMapCanvas
import com.example.games.risk.viewmodel.RiskUiState
import com.example.hub.RoomChatModalSheet
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Full-screen edge-to-edge Risk: Global Conquest Match Workspace.
 * Unites the pan-and-zoom 42-territory World Map, Top War-Room HUD, Contextual Bottom Command Dock,
 * War Cards Trade Drawer, Secret Mission Dossier, Rules & Continents Reference, Battle Log,
 * Pass-and-Play Privacy Curtain, Online Room Chat Modal, and Global Victory Ceremony.
 */
@Composable
fun RiskMatchWorkspaceScreen(
    uiState: RiskUiState,
    soundEnabled: Boolean,
    roomChatState: RoomChatUiState,
    onToggleSound: () -> Unit,
    onTerritoryTapped: (String) -> Unit,
    onSetDeployBatch: (Int) -> Unit,
    onUndoLastReinforce: () -> Unit,
    onUndoAllReinforce: () -> Unit,
    onConfirmReinforce: () -> Unit,
    onDismissBattleAnimation: () -> Unit,
    onSelectAttackDice: (Int) -> Unit,
    onRollAttack: () -> Unit,
    onRollManualDice: (List<Int>, List<Int>) -> Unit,
    onAutoBlitz: (Int) -> Unit,
    onConfirmOccupy: (Int) -> Unit,
    onEndAttack: () -> Unit,
    onConfirmFortify: (Int) -> Unit,
    onSkipFortify: () -> Unit,
    onToggleCardSelection: (String) -> Unit,
    onAutoPickCardSet: () -> Unit,
    onConfirmTradeCards: () -> Unit,
    onSetCardsSheetOpen: (Boolean) -> Unit,
    onSetMissionDialogOpen: (Boolean) -> Unit,
    onSetRulesDialogOpen: (Boolean) -> Unit,
    onToggleBattleLog: () -> Unit,
    onRevealPrivacyCurtain: () -> Unit,
    onClearSelection: () -> Unit,
    onSendRoomChat: (String) -> Unit,
    onSetRoomChatOpen: (Boolean) -> Unit,
    onClearRoomChatError: () -> Unit,
    onRematchPassAndPlay: () -> Unit,
    onExitToHub: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { RiskStringBundle(appStrings.isPersian) }
    val state = uiState.gameState

    BackHandler(onBack = onExitToHub)

    if (state == null) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(strings.waitingForCommander, style = MaterialTheme.typography.titleMedium)
            }
        }
        return
    }

    val currentOnlineUid = remember { runCatching { Firebase.auth.currentUser?.uid }.getOrNull() }
    val isOnlineMatch = state.modeEnum() == GameMode.ONLINE && uiState.activeOnlineRoomCode != null
    val activePlayer = state.activePlayer()
    val viewingPlayer = state.playerById(uiState.viewingPlayerId) ?: activePlayer

    val canLocalAct = activePlayer != null &&
        !activePlayer.isBot &&
        uiState.privacyCurtainForPlayerId == null &&
        when (state.modeEnum()) {
            GameMode.PASS_AND_PLAY -> true
            GameMode.NEARBY_LOCAL -> activePlayer.id == uiState.localPlayerId
            GameMode.ONLINE -> activePlayer.id == currentOnlineUid
        }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("risk_match_workspace"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            RiskTopWarHud(
                state = state,
                strings = strings,
                viewingPlayer = viewingPlayer,
                soundEnabled = soundEnabled,
                isOnlineMatch = isOnlineMatch,
                unreadChatCount = roomChatState.unreadCount,
                onToggleSound = onToggleSound,
                onOpenCards = { onSetCardsSheetOpen(true) },
                onOpenMission = { onSetMissionDialogOpen(true) },
                onOpenRules = { onSetRulesDialogOpen(true) },
                onOpenBattleLog = onToggleBattleLog,
                onOpenRoomChat = { onSetRoomChatOpen(true) },
                onExitMatch = onExitToHub,
            )

            RiskCollapsibleHistoryLog(
                entries = state.battleLog,
                expanded = uiState.showBattleLogSheet,
                strings = strings,
                onToggleExpanded = onToggleBattleLog,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                RiskWorldMapCanvas(
                    state = state,
                    strings = strings,
                    selectedOriginId = uiState.selectedOriginId,
                    selectedTargetId = uiState.selectedTargetId,
                    lastConqueredTerritoryId = uiState.lastConqueredTerritoryId,
                    onTerritoryTapped = onTerritoryTapped,
                    modifier = Modifier.fillMaxSize(),
                )

                RiskBattleAnimationOverlay(
                    event = uiState.activeBattleAnimation,
                    strings = strings,
                    onDismiss = onDismissBattleAnimation,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            if (state.phaseEnum() != RiskPhase.GAME_OVER) {
                RiskBottomCommandDock(
                    uiState = uiState,
                    state = state,
                    strings = strings,
                    canLocalAct = canLocalAct,
                    allowManualDiceInput = !isOnlineMatch,
                    onSetDeployBatch = onSetDeployBatch,
                    onUndoLastReinforce = onUndoLastReinforce,
                    onUndoAllReinforce = onUndoAllReinforce,
                    onConfirmReinforce = onConfirmReinforce,
                    onOpenCards = { onSetCardsSheetOpen(true) },
                    onSelectAttackDice = onSelectAttackDice,
                    onRollAttack = onRollAttack,
                    onRollManualDice = onRollManualDice,
                    onAutoBlitz = onAutoBlitz,
                    onConfirmOccupy = onConfirmOccupy,
                    onEndAttack = onEndAttack,
                    onConfirmFortify = onConfirmFortify,
                    onSkipFortify = onSkipFortify,
                    onClearSelection = onClearSelection,
                )
            }
        }

        // Pass-and-Play Privacy Curtain
        val curtainPlayer = uiState.privacyCurtainForPlayerId?.let { state.playerById(it) }
        if (curtainPlayer != null && state.phaseEnum() != RiskPhase.GAME_OVER) {
            RiskPrivacyCurtainOverlay(
                player = curtainPlayer,
                strings = strings,
                onReveal = onRevealPrivacyCurtain,
            )
        }

        // Global Victory Ceremony Overlay
        if (state.phaseEnum() == RiskPhase.GAME_OVER) {
            RiskVictoryCeremonyOverlay(
                state = state,
                strings = strings,
                canRematch = state.modeEnum() == GameMode.PASS_AND_PLAY,
                onRematch = onRematchPassAndPlay,
                onExitToHub = onExitToHub,
            )
        }
    }

    // War Cards Trade Drawer
    if (uiState.showCardsSheet && viewingPlayer != null) {
        val phase = state.phaseEnum()
        val canTrade = canLocalAct && (phase == RiskPhase.REINFORCE || (phase == RiskPhase.ATTACK && viewingPlayer.cards.size >= 6))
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

    // Online Room Chat Modal Sheet (reused from GuildHall hub!)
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
}
