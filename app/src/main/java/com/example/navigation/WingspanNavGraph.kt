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
import com.example.games.wingspan.model.GamePhase
import com.example.games.wingspan.ui.screens.WingspanMatchScreen
import com.example.games.wingspan.ui.screens.WingspanNearbyLobbyScreen
import com.example.games.wingspan.ui.screens.WingspanSetupScreen
import com.example.games.wingspan.ui.screens.WingspanTutorialScreen
import com.example.games.wingspan.viewmodel.WingspanSessionViewModel
import com.example.hub.RoomChatModalSheet

/** Registers navigation destinations for Wingspan (Pass & Play, Nearby P2P, and Online Cloud). */
fun NavGraphBuilder.wingspanNavGraph(
    ctx: GuildHallNavContext,
    wingspanViewModel: WingspanSessionViewModel,
) {
    val viewModel = ctx.viewModel

    composable(GuildHallRoutes.WINGSPAN_TUTORIAL) {
        WingspanTutorialScreen(
            onBack = ctx::popBack,
            onStartSetup = {
                viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.WINGSPAN_ID))
                val poppedToSetup = ctx.navController.popBackStack(
                    GuildHallRoutes.WINGSPAN_PASS_AND_PLAY,
                    inclusive = false,
                )
                if (!poppedToSetup) {
                    ctx.navigateSingleTop(GuildHallRoutes.WINGSPAN_PASS_AND_PLAY)
                }
            },
        )
    }

    composable(GuildHallRoutes.WINGSPAN_PASS_AND_PLAY) {
        val wingspanUiState by wingspanViewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) {
            wingspanViewModel.refreshSavedLocalMatch()
        }
        WingspanSetupScreen(
            uiState = wingspanUiState,
            onToggleExpansion = wingspanViewModel::toggleExpansion,
            onSelectAllExpansions = wingspanViewModel::selectAllExpansions,
            onClearExpansions = { wingspanViewModel.setExpansions(emptySet()) },
            onSetPlayerCount = wingspanViewModel::setPlayerCount,
            onUpdateSeatName = wingspanViewModel::updateSeatName,
            onToggleSeatBot = wingspanViewModel::toggleSeatBot,
            onCycleBotDifficulty = wingspanViewModel::cycleSeatBotDifficulty,
            onSetSeatBotLevel = wingspanViewModel::setSeatBotLevel,
            onStartMatch = {
                wingspanViewModel.startMatch()
                ctx.navigateSingleTop(GuildHallRoutes.WINGSPAN_MATCH)
            },
            onOpenTutorial = { ctx.navigateSingleTop(GuildHallRoutes.WINGSPAN_TUTORIAL) },
            onBack = ctx::popBack,
            onResumeSavedMatch = {
                if (wingspanViewModel.resumeSavedLocalMatch()) {
                    ctx.navigateSingleTop(GuildHallRoutes.WINGSPAN_MATCH)
                }
            },
            onDiscardSavedMatch = wingspanViewModel::discardSavedLocalMatch,
        )
    }

    composable(GuildHallRoutes.WINGSPAN_NEARBY) {
        val wingspanUiState by wingspanViewModel.uiState.collectAsStateWithLifecycle()
        val wingspanNearbyState by wingspanViewModel.nearbyState.collectAsStateWithLifecycle()
        WingspanNearbyLobbyScreen(
            uiState = wingspanUiState,
            nearbyState = wingspanNearbyState,
            onBack = ctx::popBack,
            onHostTable = wingspanViewModel::hostNearbyTable,
            onScanTables = wingspanViewModel::scanNearbyTables,
            onConnectTable = wingspanViewModel::connectToNearbyTable,
            onStopNearby = wingspanViewModel::stopNearbySession,
            onSetPlayerCount = wingspanViewModel::setPlayerCount,
            onToggleExpansion = wingspanViewModel::toggleExpansion,
            onSelectAllExpansions = wingspanViewModel::selectAllExpansions,
            onClearExpansions = { wingspanViewModel.setExpansions(emptySet()) },
            onSetVoiceEnabled = wingspanViewModel::setNearbyVoiceChatEnabled,
            onStartNearbyMatch = {
                wingspanViewModel.startNearbyMatchAsHost()
                if (wingspanViewModel.uiState.value.matchState != null) {
                    ctx.navigateSingleTop(GuildHallRoutes.WINGSPAN_MATCH)
                }
            },
        )
    }

    composable(GuildHallRoutes.WINGSPAN_MATCH) {
        val uiState by ctx.uiState
        val wingspanUiState by wingspanViewModel.uiState.collectAsStateWithLifecycle()
        val wingspanNearbyState by wingspanViewModel.nearbyState.collectAsStateWithLifecycle()
        val wingspanRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.WINGSPAN_ID }
        val currentUid = ctx.currentFirebaseUid()
        var showWingspanChat by remember { mutableStateOf(false) }
        val isHostOfWingspan = when {
            wingspanUiState.isOnline -> currentUid.isNotBlank() && wingspanRoom?.hostUid == currentUid
            wingspanUiState.isNearby -> wingspanNearbyState.role == NearbyRole.HOST
            else -> true
        }

        WingspanMatchScreen(
            uiState = wingspanUiState,
            viewModel = wingspanViewModel,
            onBack = ctx::popBack,
            onExitToHub = { ctx.exitGameToHub(GameCatalog.WINGSPAN_ID, wingspanViewModel::leaveMatch) },
            soundEnabled = uiState.soundEnabled,
            onToggleSound = { ctx.viewModel.toggleSoundEnabled() },
            showRoomChat = wingspanUiState.isOnline && wingspanRoom != null,
            unreadChatCount = uiState.roomChatState.unreadCount,
            onOpenOnlineChat = if (wingspanUiState.isOnline && wingspanRoom != null) {
                {
                    showWingspanChat = true
                    ctx.viewModel.setRoomChatOpen(true)
                }
            } else {
                null
            },
            isCurrentUserHost = isHostOfWingspan,
            onTerminateHostMatch = { ctx.terminateHostGameToHub(wingspanViewModel::leaveMatch) },
            onLeaveKeepOpen = if (wingspanUiState.isOnline) {
                { ctx.leaveGameKeepOpenToHub(wingspanViewModel::leaveMatch) }
            } else {
                null
            },
        )
        if (showWingspanChat && wingspanRoom != null) {
            RoomChatModalSheet(
                roomCode = wingspanRoom.roomCode,
                currentUid = currentUid,
                chatState = uiState.roomChatState,
                onSendMessage = ctx.viewModel::sendRoomChatMessage,
                onClearError = ctx.viewModel::clearRoomChatError,
                onDismiss = {
                    showWingspanChat = false
                    ctx.viewModel.setRoomChatOpen(false)
                },
            )
        }
        if (wingspanUiState.matchState?.phase == GamePhase.GAME_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
            EndGameAchievementPopupDialog(
                awards = uiState.pendingEndGameAwards,
                onDismiss = ctx.viewModel::dismissEndGameAwards,
            )
        }
    }
}
