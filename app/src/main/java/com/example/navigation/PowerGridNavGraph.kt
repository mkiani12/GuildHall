package com.example.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.GuildHallRoutes
import com.example.core.achievements.EndGameAchievementPopupDialog
import com.example.core.missions.MissionEvent
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.registry.GameCatalog
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.ui.screens.PowerGridMatchScreen
import com.example.games.powergrid.ui.screens.PowerGridNearbyLobbyScreen
import com.example.games.powergrid.ui.screens.PowerGridSetupScreen
import com.example.games.powergrid.ui.screens.PowerGridTutorialScreen
import com.example.games.powergrid.viewmodel.PowerGridSessionViewModel
import com.example.hub.RoomChatModalSheet

/** Registers navigation destinations for Power Grid (Pass & Play, Nearby P2P, and Online Cloud). */
fun NavGraphBuilder.powerGridNavGraph(
    ctx: GuildHallNavContext,
    powerGridViewModel: PowerGridSessionViewModel,
) {
    val viewModel = ctx.viewModel

    composable(GuildHallRoutes.POWERGRID_TUTORIAL) {
        PowerGridTutorialScreen(
            onBack = ctx::popBack,
            onStartSetup = {
                viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.POWERGRID_ID))
                val popped = ctx.navController.popBackStack(
                    GuildHallRoutes.POWERGRID_PASS_AND_PLAY,
                    inclusive = false,
                )
                if (!popped) ctx.navigateSingleTop(GuildHallRoutes.POWERGRID_PASS_AND_PLAY)
            },
        )
    }

    composable(GuildHallRoutes.POWERGRID_PASS_AND_PLAY) {
        val powerGridUiState by powerGridViewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { powerGridViewModel.refreshSavedLocalMatch() }
        PowerGridSetupScreen(
            uiState = powerGridUiState,
            onSelectMapPack = powerGridViewModel::selectMapPack,
            onSelectMap = powerGridViewModel::selectMap,
            onToggleModule = powerGridViewModel::toggleModule,
            onSelectAllModules = powerGridViewModel::selectAllModules,
            onClearModules = powerGridViewModel::clearModules,
            onSetFabledCardId = powerGridViewModel::setFabledCardId,
            onSetPlayerCount = powerGridViewModel::setPlayerCount,
            onUpdateSeatName = powerGridViewModel::updateSeatName,
            onToggleSeatBot = powerGridViewModel::toggleSeatBot,
            onCycleSeatBotDifficulty = powerGridViewModel::cycleSeatBotDifficulty,
            onSetSeatBotLevel = powerGridViewModel::setSeatBotLevel,
            onStartMatch = {
                powerGridViewModel.startPassAndPlayMatch()
                ctx.navigateSingleTop(GuildHallRoutes.POWERGRID_MATCH)
            },
            onOpenTutorial = { ctx.navigateSingleTop(GuildHallRoutes.POWERGRID_TUTORIAL) },
            onBack = ctx::popBack,
            onResumeSavedMatch = {
                if (powerGridViewModel.resumeSavedLocalMatch()) {
                    ctx.navigateSingleTop(GuildHallRoutes.POWERGRID_MATCH)
                }
            },
            onDiscardSavedMatch = powerGridViewModel::discardSavedLocalMatch,
        )
    }

    composable(GuildHallRoutes.POWERGRID_NEARBY) {
        val powerGridUiState by powerGridViewModel.uiState.collectAsStateWithLifecycle()
        val nearbyState by powerGridViewModel.nearbyState.collectAsStateWithLifecycle()
        PowerGridNearbyLobbyScreen(
            uiState = powerGridUiState,
            nearbyState = nearbyState,
            onBack = ctx::popBack,
            onHostTable = powerGridViewModel::hostNearbyTable,
            onScanTables = powerGridViewModel::scanNearbyTables,
            onConnectTable = powerGridViewModel::connectToNearbyTable,
            onStopNearby = powerGridViewModel::stopNearbySession,
            onSelectMapPack = powerGridViewModel::selectMapPack,
            onSelectMap = powerGridViewModel::selectMap,
            onToggleModule = powerGridViewModel::toggleModule,
            onSelectAllModules = powerGridViewModel::selectAllModules,
            onClearModules = powerGridViewModel::clearModules,
            onSetFabledCardId = powerGridViewModel::setFabledCardId,
            onSetPlayerCount = powerGridViewModel::setPlayerCount,
            onSetSeatBotLevel = powerGridViewModel::setSeatBotLevel,
            onSetVoiceEnabled = powerGridViewModel::setNearbyVoiceChatEnabled,
            onStartNearbyMatch = {
                powerGridViewModel.startNearbyMatchAsHost()
                if (powerGridViewModel.uiState.value.matchState != null) {
                    ctx.navigateSingleTop(GuildHallRoutes.POWERGRID_MATCH)
                }
            },
        )
    }

    composable(GuildHallRoutes.POWERGRID_MATCH) {
        val uiState by ctx.uiState
        val powerGridUiState by powerGridViewModel.uiState.collectAsStateWithLifecycle()
        val nearbyState by powerGridViewModel.nearbyState.collectAsStateWithLifecycle()
        val room = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.POWERGRID_ID }
        val currentUid = ctx.currentFirebaseUid()
        var showPowerGridChat by remember { mutableStateOf(false) }
        val isHost = when {
            powerGridUiState.isOnline -> currentUid.isNotBlank() && room?.hostUid == currentUid
            powerGridUiState.isNearby -> nearbyState.role == NearbyRole.HOST
            else -> true
        }
        PowerGridMatchScreen(
            uiState = powerGridUiState,
            viewModel = powerGridViewModel,
            onBack = {
                if (powerGridUiState.matchState?.phase == PowerGridPhase.GAME_OVER) {
                    powerGridViewModel.leaveMatch()
                }
                ctx.popBack()
            },
            onExitToHub = { ctx.exitGameToHub(GameCatalog.POWERGRID_ID, powerGridViewModel::leaveMatch) },
            soundEnabled = uiState.soundEnabled,
            onToggleSound = { ctx.viewModel.toggleSoundEnabled() },
            showRoomChat = powerGridUiState.isOnline && room != null,
            unreadChatCount = uiState.roomChatState.unreadCount,
            onOpenOnlineChat = if (powerGridUiState.isOnline && room != null) {
                {
                    showPowerGridChat = true
                    ctx.viewModel.setRoomChatOpen(true)
                }
            } else {
                null
            },
            isCurrentUserHost = isHost,
            onTerminateHostMatch = { ctx.terminateHostGameToHub(powerGridViewModel::leaveMatch) },
            onLeaveKeepOpen = if (powerGridUiState.isOnline) {
                { ctx.leaveGameKeepOpenToHub(powerGridViewModel::leaveMatch) }
            } else {
                null
            },
            nearbyState = nearbyState,
            onReconnectNearby = powerGridViewModel::reconnectToNearbyMatch,
        )
        if (showPowerGridChat && room != null) {
            RoomChatModalSheet(
                roomCode = room.roomCode,
                currentUid = currentUid,
                chatState = uiState.roomChatState,
                onSendMessage = ctx.viewModel::sendRoomChatMessage,
                onClearError = ctx.viewModel::clearRoomChatError,
                onDismiss = {
                    showPowerGridChat = false
                    ctx.viewModel.setRoomChatOpen(false)
                },
            )
        }
        if (powerGridUiState.matchState?.phase == PowerGridPhase.GAME_OVER &&
            uiState.pendingEndGameAwards.isNotEmpty()
        ) {
            EndGameAchievementPopupDialog(
                awards = uiState.pendingEndGameAwards,
                onDismiss = ctx.viewModel::dismissEndGameAwards,
            )
        }
    }
}
