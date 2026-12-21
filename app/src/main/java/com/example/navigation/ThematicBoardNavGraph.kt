package com.example.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.GuildHallRoutes
import com.example.core.achievements.EndGameAchievementPopupDialog
import com.example.core.missions.MissionEvent
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.preparation.GamePreparationOverlay
import com.example.core.registry.GameCatalog
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.ui.screens.DowNearbyLobbyScreen
import com.example.games.deadofwinter.ui.screens.DowPassAndPlayLobbyScreen
import com.example.games.deadofwinter.ui.screens.DowTutorialScreen
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.ui.screens.MarsInteractiveTutorialScreen
import com.example.games.mars.ui.screens.MarsMatchWorkspaceScreen
import com.example.games.mars.ui.screens.MarsNearbyLobbyScreen
import com.example.games.mars.ui.screens.MarsPassAndPlaySetupScreen
import com.example.games.mars.viewmodel.MarsSessionViewModel

/**
 * Registers navigation destinations for Terraforming Mars and Dead of Winter.
 */
fun NavGraphBuilder.thematicBoardNavGraph(
    ctx: GuildHallNavContext,
    marsViewModel: MarsSessionViewModel,
    dowViewModel: DowSessionViewModel,
) {
    val viewModel = ctx.viewModel

    composable(GuildHallRoutes.MARS_TUTORIAL) {
        MarsInteractiveTutorialScreen(
            onComplete = {
                viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.MARS_ID))
                ctx.popBack()
            },
            onBack = ctx::popBack,
        )
    }

    composable(GuildHallRoutes.MARS_PASS_AND_PLAY) {
        val marsUiState by marsViewModel.uiState.collectAsStateWithLifecycle()
        MarsPassAndPlaySetupScreen(
            uiState = marsUiState,
            viewModel = marsViewModel,
            savedLocalMatch = marsUiState.savedLocalMatch,
            onResumeSavedMatch = { ctx.resumeSavedLocalMatchAndOpen(GameCatalog.MARS_ID) },
            onStartMatch = { ctx.navigateSingleTop(GuildHallRoutes.MARS_MATCH) },
            onBack = ctx::popBack,
        )
    }

    composable(GuildHallRoutes.MARS_NEARBY) {
        val marsUiState by marsViewModel.uiState.collectAsStateWithLifecycle()
        val marsNearbyState by marsViewModel.nearbyState.collectAsStateWithLifecycle()
        MarsNearbyLobbyScreen(
            uiState = marsUiState,
            nearbyState = marsNearbyState,
            viewModel = marsViewModel,
            onBack = ctx::popBack,
        )
    }

    composable(GuildHallRoutes.MARS_MATCH) {
        val uiState by ctx.uiState
        val marsUiState by marsViewModel.uiState.collectAsStateWithLifecycle()
        val marsNearbyState by marsViewModel.nearbyState.collectAsStateWithLifecycle()
        val isPersian by ctx.isPersian
        val marsRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.MARS_ID }
        val currentUid = ctx.currentFirebaseUidOrNull()

        MarsMatchWorkspaceScreen(
            uiState = marsUiState,
            viewModel = marsViewModel,
            nearbyState = marsNearbyState,
            activeOnlineHostUid = marsRoom?.hostUid,
            currentOnlineUid = currentUid,
            savedLocalMatch = marsUiState.savedLocalMatch,
            isReconnectingOnline = uiState.isReconnectingOnlineMatch,
            soundEnabled = uiState.soundEnabled,
            onToggleSound = viewModel::toggleSoundEnabled,
            roomChatState = uiState.roomChatState,
            onSendRoomChat = viewModel::sendRoomChatMessage,
            onSetRoomChatOpen = viewModel::setRoomChatOpen,
            onClearRoomChatError = viewModel::clearRoomChatError,
            pendingEndGameAwards = uiState.pendingEndGameAwards,
            onDismissEndGameAwards = viewModel::dismissEndGameAwards,
            onResumeSavedMatch = { marsViewModel.resumeSavedLocalMatch() },
            onRestartLocalMatch = { marsViewModel.restartLocalMatch() },
            onExitToHub = { ctx.exitGameToHub(GameCatalog.MARS_ID, marsViewModel::leaveMatch) },
            onTerminateMatchAsHost = { ctx.terminateHostGameToHub(marsViewModel::leaveMatch) },
        )
        marsUiState.activePreparation?.let { prep ->
            val isPassPlay = prep.mode == MarsPlayMode.PASS_AND_PLAY.name
            GamePreparationOverlay(
                state = prep,
                localSeatId = if (isPassPlay) null else marsUiState.localPlayerId,
                isPassAndPlay = isPassPlay,
                isHostOrLocal = isPassPlay || marsNearbyState.role == NearbyRole.HOST,
                isPersian = isPersian,
                onRollDie = marsViewModel::rollPreparationDie,
                onRollAllRemaining = if (isPassPlay) marsViewModel::rollAllPendingPreparationDice else null,
                onPickColor = marsViewModel::pickPreparationColor,
                onLaunchMatch = marsViewModel::launchPreparedMatch,
                onCancel = marsViewModel::cancelPreparation,
            )
        }
    }

    composable(GuildHallRoutes.DOW_TUTORIAL) {
        val isPersian by ctx.isPersian
        val dowStrings = remember(isPersian) { DowStrings(isPersian) }
        DowTutorialScreen(
            strings = dowStrings,
            onFinishTutorial = {
                viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.DEAD_OF_WINTER_ID))
                ctx.popBack()
            },
            onBack = ctx::popBack,
        )
    }

    composable(GuildHallRoutes.DOW_PASS_AND_PLAY) {
        val isPersian by ctx.isPersian
        val dowUiState by dowViewModel.uiState.collectAsStateWithLifecycle()
        val dowStrings = remember(isPersian) { DowStrings(isPersian) }
        DowPassAndPlayLobbyScreen(
            uiState = dowUiState,
            strings = dowStrings,
            viewModel = dowViewModel,
            onBack = ctx::popBack,
            onStartMatch = { ctx.navigateSingleTop(GuildHallRoutes.DOW_MATCH) },
        )
    }

    composable(GuildHallRoutes.DOW_NEARBY) {
        val isPersian by ctx.isPersian
        val dowUiState by dowViewModel.uiState.collectAsStateWithLifecycle()
        val dowNearbyState by dowViewModel.nearbyState.collectAsStateWithLifecycle()
        val dowStrings = remember(isPersian) { DowStrings(isPersian) }
        DowNearbyLobbyScreen(
            uiState = dowUiState,
            nearbyState = dowNearbyState,
            strings = dowStrings,
            viewModel = dowViewModel,
            onBack = ctx::popBack,
            onStartMatch = { ctx.navigateSingleTop(GuildHallRoutes.DOW_MATCH) },
        )
    }

    composable(GuildHallRoutes.DOW_MATCH) {
        val uiState by ctx.uiState
        val isPersian by ctx.isPersian
        val dowUiState by dowViewModel.uiState.collectAsStateWithLifecycle()
        val dowNearbyState by dowViewModel.nearbyState.collectAsStateWithLifecycle()
        val dowStrings = remember(isPersian) { DowStrings(isPersian) }
        val dowRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.DEAD_OF_WINTER_ID }
        val currentUid = ctx.currentFirebaseUidOrNull()

        DowMatchWorkspaceScreen(
            uiState = dowUiState,
            nearbyState = dowNearbyState,
            strings = dowStrings,
            viewModel = dowViewModel,
            activeOnlineHostUid = dowRoom?.hostUid,
            currentOnlineUid = currentUid,
            soundEnabled = uiState.soundEnabled,
            onToggleSound = viewModel::toggleSoundEnabled,
            roomChatState = uiState.roomChatState,
            onSendRoomChat = viewModel::sendRoomChatMessage,
            onSetRoomChatOpen = viewModel::setRoomChatOpen,
            onClearRoomChatError = viewModel::clearRoomChatError,
            onExitToHub = { ctx.exitGameToHub(GameCatalog.DEAD_OF_WINTER_ID, dowViewModel::exitMatchToHub) },
            onTerminateMatchAsHost = { ctx.terminateHostGameToHub(dowViewModel::exitMatchToHub) },
        )
        dowUiState.activePreparation?.let { prep ->
            val isPassPlay = prep.mode == GameMode.PASS_AND_PLAY.name
            GamePreparationOverlay(
                state = prep,
                localSeatId = if (isPassPlay) null else dowUiState.localPlayerId,
                isPassAndPlay = isPassPlay,
                isHostOrLocal = isPassPlay || dowNearbyState.role == NearbyRole.HOST,
                isPersian = isPersian,
                onRollDie = dowViewModel::rollPreparationDie,
                onRollAllRemaining = if (isPassPlay) dowViewModel::rollAllPendingPreparationDice else null,
                onPickColor = dowViewModel::pickPreparationColor,
                onLaunchMatch = dowViewModel::launchPreparedMatch,
                onCancel = dowViewModel::cancelPreparation,
            )
        }
        if (dowUiState.gameState?.phaseEnum() == DowPhase.GAME_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
            EndGameAchievementPopupDialog(
                awards = uiState.pendingEndGameAwards,
                onDismiss = viewModel::dismissEndGameAwards,
            )
        }
    }
}
